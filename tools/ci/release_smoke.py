#!/usr/bin/env python3
"""End-to-end smoke test of the shipped (minified, R8) release APK on an emulator.

Instrumented tests run against the debug build; this drives the real release APK through
UI Automator so that anything R8 removed or renamed shows up as a crash or a missing screen:
first-run setup without a PIN (Keystore-wrapped key, SQLCipher, Room, seed) -> Home -> the four
destinations -> app lock turned on (Argon2id PIN wrap) -> Backup -> generated passphrase saved
(native Argon2id 256 MiB, slot JSON). Compose test tags are exposed as resource ids.

Usage: release_smoke.py <release.apk>      Exit status 0 only if every step was observed.
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.mahdi.finance"


def adb(*args, check=True, timeout=120):
    r = subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout)
    if check and r.returncode != 0:
        raise RuntimeError(f"adb {' '.join(args)}: {r.stderr.strip()}")
    return r.stdout


def crash_log():
    return adb("logcat", "-d", "-b", "crash", check=False).strip()


def fail(msg):
    print(f"RELEASE SMOKE: FAIL - {msg}")
    log = crash_log()
    if log:
        print("--- crash buffer ---")
        print("\n".join(log.splitlines()[:60]))
    sys.exit(1)


def dump():
    for _ in range(4):
        out = adb("exec-out", "uiautomator", "dump", "/dev/tty", check=False, timeout=60)
        i, j = out.find("<?xml"), out.rfind("</hierarchy>")
        if i >= 0 and j > i:
            try:
                return ET.fromstring(out[i:j + len("</hierarchy>")])
            except ET.ParseError:
                pass
        time.sleep(1)
    return None


def nodes():
    root = dump()
    return [] if root is None else list(root.iter("node"))


def center(n):
    x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(text, exact=True):
    for n in nodes():
        t = n.get("text") or n.get("content-desc") or ""
        if (t == text) if exact else (text in t):
            return n
    return None


def find_id(tag):
    for n in nodes():
        if n.get("resource-id") == tag:
            return n
    return None


def wait_id(tag, timeout):
    end = time.time() + timeout
    while time.time() < end:
        n = find_id(tag)
        if n is not None:
            return n
        if crash_log():
            fail(f"crash while waiting for #{tag}")
        time.sleep(2)
    fail(f"#{tag} did not appear within {timeout}s; on screen: {visible_texts()[:40]}")


def visible_texts():
    return [t for t in ((n.get("text") or n.get("content-desc") or "").strip() for n in nodes()) if t]


def wait(text, timeout, exact=True):
    end = time.time() + timeout
    while time.time() < end:
        n = find(text, exact)
        if n is not None:
            return n
        if crash_log():
            fail(f"crash while waiting for '{text}'")
        time.sleep(2)
    fail(f"'{text}' did not appear within {timeout}s; on screen: {visible_texts()[:40]}")


def screen():
    m = re.search(r"(\d+)x(\d+)\s*$", adb("shell", "wm", "size").strip())
    return (int(m.group(1)), int(m.group(2))) if m else (1080, 1920)


def scroll_until(text, tries=8):
    w, h = screen()
    for _ in range(tries):
        n = find(text)
        if n is not None:
            return n
        adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4), str(w // 2), str(h // 4), "400")
        time.sleep(1.2)
    return wait(text, 10)


def scroll_until_id(tag, tries=8):
    w, h = screen()
    for _ in range(tries):
        n = find_id(tag)
        if n is not None:
            return n
        adb("shell", "input", "swipe", str(w // 2), str(h * 3 // 4), str(w // 2), str(h // 4), "400")
        time.sleep(1.2)
    return wait_id(tag, 10)


def tap(n):
    x, y = center(n)
    adb("shell", "input", "tap", str(x), str(y))


def main():
    apk = sys.argv[1]
    adb("uninstall", PKG, check=False)
    adb("logcat", "-c", check=False)
    adb("logcat", "-b", "crash", "-c", check=False)
    adb("install", "-r", apk, timeout=300)
    pkg = adb("shell", "dumpsys", "package", PKG)
    perms, inside, indent = [], False, 0
    for line in pkg.splitlines():
        if line.strip() == "requested permissions:":
            inside, indent = True, len(line) - len(line.lstrip())
            continue
        if inside:
            if line.strip() and len(line) - len(line.lstrip()) > indent:
                perms.append(line.strip().split(":")[0])
            else:
                break
    if any(p.endswith((".INTERNET", ".ACCESS_NETWORK_STATE")) for p in perms):
        fail(f"network permission requested: {perms}")
    flags = " ".join(re.findall(r"(?:pkgFlags|flags)=\[([^\]]*)\]", pkg))
    if "ALLOW_BACKUP" in flags:
        fail("android:allowBackup is enabled")
    print(f"step: installed; permissions {perms}; no ALLOW_BACKUP")
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    print("step: launched")

    tap(wait_id("setup_start", 60))
    wait_id("available", 180)
    print("step: setup complete without a PIN, Home shown (Keystore key, SQLCipher, Room, seed)")

    for tab, screen_id in (("nav_plan", "planning"), ("nav_activity", "activity"), ("nav_wealth", "wealth"), ("nav_home", "available")):
        tap(wait_id(tab, 30))
        wait_id(screen_id, 30)
    print("step: Planning, Activity, Wealth and Home shown")

    tap(wait_id("open_more", 30))
    wait_id("more", 30)
    tap(scroll_until_id("more_security"))
    tap(wait_id("sw_lock", 30))
    wait_id("pin_flow", 30)
    for _ in range(2):
        key = wait_id("pin_1", 30)
        for _ in range(6):
            tap(key)
            time.sleep(0.3)
        time.sleep(1.5)
    wait_id("change_pin", 120)
    print("step: app lock turned on (Argon2id PIN wrap)")
    adb("shell", "input", "keyevent", "4")  # back to More
    wait_id("more", 30)

    tap(scroll_until_id("more_backup"))
    tap(wait("Set up passphrase", 30))
    wait("Generated (recommended)", 30)
    words = []
    for n in nodes():
        m = re.fullmatch(r"([1-6])\. ([a-z-]+)", n.get("text") or "")
        if m:
            words.append((int(m.group(1)), m.group(2)))
    words = [w for _, w in sorted(set(words))]
    if len(words) != 6:
        fail(f"expected 6 generated words, found {len(words)}")
    field = scroll_until("Type the passphrase again to confirm")  # below the words on a small screen
    tap(field)
    time.sleep(0.5)
    adb("shell", "input", "text", "%s".join(words))
    time.sleep(0.5)
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method", check=False):
        adb("shell", "input", "keyevent", "4")  # BACK closes the keyboard first, not the dialog
        time.sleep(0.8)
    tap(wait("Save", 30))
    wait("Passphrase saved and verified.", 240)
    print("step: backup passphrase saved (native Argon2id 256 MiB, slot verified)")

    if crash_log():
        fail("crash buffer not empty")
    pid = adb("shell", "pidof", PKG, check=False).strip()
    if not pid:
        fail("app process is not running")
    print("RELEASE SMOKE: PASS")


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # noqa: BLE001 - any error is a failed smoke test
        fail(repr(e))
