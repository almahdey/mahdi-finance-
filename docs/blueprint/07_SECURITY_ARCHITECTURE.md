# 07 — Security Architecture

Addendum §4. Two of its sentences drive this design:

- "Do not assume biometric authentication is encryption." A biometric match only releases a Keystore key inside secure hardware; that key then *decrypts* the database key.
- "Do not assume PIN protection alone secures database contents." The PIN is not a UI gate. It is an input to a key-derivation function, and the database cannot be opened without it (or without the biometric key).

## 1. Key hierarchy (recommended Model B — decision D-01)

```mermaid
flowchart TB
  PIN[/User PIN/] -->|Argon2id salt, m, t, p| KPIN[K_pin 256-bit<br/>derived in memory only]
  BIO[/Biometric match<br/>BIOMETRIC_STRONG/] -->|BiometricPrompt + CryptoObject| KBIO[K_bio — Keystore AES-256-GCM<br/>auth-required per use<br/>invalidated on new enrollment<br/>StrongBox if available]
  KDEV[K_dev — Keystore AES-256-GCM<br/>no user auth · unlockedDeviceRequired API 28+<br/>device-bound, non-exportable]

  DEK[(DEK — 256-bit random<br/>SQLCipher raw key)]
  KPIN -->|AES-GCM wrap| WPIN[W_pin = Enc_K_pin DEK]
  WPIN -->|AES-GCM wrap| WPIN2[W_pin' = Enc_K_dev W_pin<br/>file: keys/dek.pin]
  KBIO -->|AES-GCM wrap| WBIO[W_bio = Enc_K_bio DEK<br/>file: keys/dek.bio]
  DEK --> DB[(mahdi.db<br/>SQLCipher AES-256 page encryption + HMAC)]

  RK[/Recovery Key — 160-bit<br/>shown once to the user/] -->|HKDF-SHA256| BMK[BMK — Backup Master Key]
  BMK -->|stored encrypted inside DB<br/>setting table| DB
  BMK -->|wraps per-archive key| ARCH[(.mfbk archives)]
```

| Key | Generated | Stored | Purpose | Lifetime |
|---|---|---|---|---|
| DEK | `SecureRandom`, 32 bytes, at first setup | Only wrapped (W_pin', W_bio). In memory while unlocked. | SQLCipher database key (raw key, no SQLCipher PBKDF2 needed) | Until rotated (`PRAGMA rekey`) |
| K_pin | Argon2id(PIN, salt) on every PIN unlock | Never stored | Wraps the DEK | Seconds |
| K_dev | Android Keystore, non-exportable | Keystore | Outer wrap of W_pin so the file is useless off-device | App install |
| K_bio | Android Keystore, `setUserAuthenticationRequired(true)`, strong biometric only, `setInvalidatedByBiometricEnrollment(true)` | Keystore | Wraps the DEK; usable only right after a successful biometric match (CryptoObject) | Until biometric enrollment changes |
| Recovery Key (RK) | `SecureRandom`, 20 bytes → 32 Crockford Base32 characters plus a check group | **Only with the user** (paper/password manager) | Root of backup encryption | User-controlled; rotatable |
| BMK | HKDF-SHA256(RK, salt = lineage_id, info = "mahdi-backup-v1") | Inside the encrypted DB, so it is usable only when unlocked | Wraps each archive's random file key | Until RK rotation |

**Separation (§4 "separate backup encryption key"):** backups never use the DEK. Leaking a backup archive does not expose the device DB key, and vice versa.

## 2. Flows

### 2.1 First setup

1. Generate the DEK and create the database with SQLCipher (`SupportOpenHelperFactory(dekBytes)` — the exact class is to be verified in Phase 3).
2. PIN entry (twice) → calibrate Argon2id parameters on this device (target 300–700 ms) → derive K_pin → W_pin → wrap with K_dev → `keys/dek.pin`. Store salt and parameters in `keys/pin.params`. These are not secret.
3. Optional biometric → create K_bio → BiometricPrompt(CryptoObject(cipher ENCRYPT)) → W_bio → `keys/dek.bio`.
4. The Recovery Key is created later, when the user first enables backup (S-73).

### 2.2 Unlock

| Path | Steps |
|---|---|
| Biometric | `BiometricPrompt.authenticate(CryptoObject(cipher DECRYPT with K_bio, IV from file))` → the TEE releases the key for that one operation → decrypt W_bio → DEK → open DB. A hooked callback without a real match yields no usable cipher, so the DB stays closed. |
| PIN | Custom keypad (no IME) → char array → Argon2id → K_pin → decrypt W_pin' with K_dev → decrypt W_pin with K_pin. A GCM tag failure means a wrong PIN, so no separate PIN hash is stored or needed. Then open DB. Wipe the char array and K_pin. |

**Attempt limiting:**

- Failures 1–4: no delay.
- 5th failure: 30 s delay.
- Each later failure doubles the delay: 1 min, 2 min, 4 min … capped at 1 h.
- The counter and the last-failure time live in `keys/pin.state`, written with a commit-before-check pattern so that killing the app does not reset them.
- After 10 consecutive failures biometric unlock is disabled until a successful PIN entry.
- **No auto-wipe by default.** Wiping destroys data on a mistyped PIN. It is an optional setting, off by default, with a warning.

### 2.3 Lock

Triggers:

- App in background longer than the timeout: Immediate / 30 s (**default**) / 1 / 5 / 15 min.
- Screen off (default on).
- Manual lock button.
- Cold start (always).

Sequence:

1. If a backup is due, write the encrypted archive to the outbox (see `08_…`).
2. Close the DB.
3. Zero the DEK bytes.
4. Clear ViewModels and back stacks.
5. Show S-02.

The JVM cannot guarantee that memory is wiped (GC copies, immutable Strings). We therefore avoid Strings for secrets (char/byte arrays only) and keep secrets' lifetime short. This is a stated residual risk, not a claim of perfect memory hygiene.

### 2.4 PIN change, biometric changes, key rotation

| Event | Handling |
|---|---|
| Change PIN | Unlock (old PIN or biometric) → new Argon2id salt → re-wrap the DEK → atomic file replace. The database is not re-encrypted. |
| New fingerprint/face enrolled on the device | K_bio is invalidated by Android → biometric unlock fails cleanly → PIN required → offer to re-enable biometric. |
| Rotate database key | Security screen → new DEK → `PRAGMA rekey` → re-wrap with K_pin and K_bio. Used after a suspected compromise. |
| Rotate Recovery Key | Generate a new RK → new BMK → new archives use it. Old archives still need the old RK. Offer to delete old Drive archives after the first verified new backup. |

## 3. Platform hardening

| Control | Implementation |
|---|---|
| Recent-apps preview protection | `FLAG_SECURE` on the activity window by default, so the recents thumbnail is blank and screenshots are blocked. If the user allows screenshots (setting), still hide recents previews via `setRecentsScreenshotEnabled(false)` on API 33+; on older APIs FLAG_SECURE stays on while backgrounded. |
| OS backup of app data | `android:allowBackup="false"` and `dataExtractionRules` excluding all domains. Wrapped keys are device-bound, so OS backup would produce an unusable copy; the DB is exported only through our own encrypted archive. |
| Network | `INTERNET` used only by `:core:drive` and `:core:ai`. Network Security Config: cleartext disabled, system CAs only. |
| Logging | R8 strips `android.util.Log` in release. Custom Lint/Detekt rule forbids logging `@Sensitive` types (Money, account names, PIN, keys). |
| Error handling | Typed errors → localized, generic messages. Stack traces never shown. Crash handler writes a local, sanitized report (exception class + frames, no messages) only on opt-in. |
| Tapjacking | `filterTouchesWhenObscured` on PIN pad, restore confirmation and key-display screens. |
| Clipboard | Recovery Key copy marks the clip sensitive (`EXTRA_IS_SENSITIVE`, API 33+) and clears it after 60 s. Amounts are not auto-copied. |
| Keyboard | Sensitive text fields set `IME_FLAG_NO_PERSONALIZED_LEARNING`; the PIN uses a custom keypad. |
| Exported components | None except the launcher activity. No content providers exported. FileProvider only for user-initiated exports. |
| Dependencies | Minimal list; versions pinned in a version catalog; Gradle dependency verification (checksums) enabled. |
| Root/emulator detection | **Not used as a security control** (unreliable, easy to bypass). Optional informational warning only. |
| Release signing | Signing key kept outside the repo (GitHub Actions secret or the owner's local keystore). APK signature scheme v2+v3. |

## 4. Threat model

| ID | Threat | Mitigation | Residual risk |
|---|---|---|---|
| T1 | Lost/stolen phone, screen locked | Android FBE + SQLCipher. DEK not in memory when the app is locked. | Low |
| T2 | Phone unlocked and handed to someone | App lock (auto-lock 30 s), PIN/biometric, hide-balances | Within the 30 s window the app may still be open → user can choose "Immediate" |
| T3 | Malicious app (no root) | App sandbox, no exported components, encrypted DB, FLAG_SECURE against screen capture | Accessibility-service malware with user-granted permission can read the screen — outside app control; documented |
| T4 | Forensic copy of storage | DB ciphertext; W_pin' needs device-bound K_dev; W_bio needs a biometric-gated key | Low |
| T5 | Rooted/compromised device while locked | An attacker with root can call K_dev and brute-force the PIN offline against W_pin: Argon2id at ~0.5 s per guess ⇒ 10⁶ 6-digit PINs ≈ 5.8 CPU-days. | **Medium.** Mitigation: offer 8+ digit or alphanumeric PIN (10⁸ ⇒ ~1.6 CPU-years). Disclosed honestly in Help. |
| T6 | Rooted device while unlocked | DEK is in memory | **High; out of scope** (no app can defend fully) |
| T7 | Drive account compromise | Archives are AES-256-GCM under a key derived from a 160-bit Recovery Key; no plaintext metadata of financial value | Low (attacker can delete backups → local copy and manual exports remain) |
| T8 | Backup file leaked | Same as T7 | Low |
| T9 | Network MITM | TLS only; Google APIs; no custom endpoints | Low |
| T10 | Screenshots/recents leakage | FLAG_SECURE default | Low |
| T11 | User forgets PIN | Biometric unlock → set new PIN; otherwise restore from backup with RK | Data since last backup lost if no biometric (documented) |
| T12 | User loses Recovery Key | Local data unaffected; generate a new RK while unlocked | Old backups permanently unreadable (by design; documented) |
| T13 | Optional AI provider receives data | Off by default; explicit data preview; aggregated data only; provider key stored encrypted in DB | Provider-side retention → documented in S-90 |

## 5. Argon2id parameters

- Baseline: memory 64 MiB, iterations 3, parallelism 1, salt 16 bytes, output 32 bytes.
- Calibration at setup: if the time exceeds 700 ms, lower memory in steps down to a floor of **19 MiB, t = 2**, which is the OWASP minimum recommendation for Argon2id. If the device is fast, increase iterations up to a 700 ms budget.
- Parameters are stored with the salt, so a device change after restore simply re-derives on the next PIN set.
- Library: `argon2kt` 1.6.0 (JNI over the reference implementation). A known-answer test vector check runs in CI.

## 6. What PIN vs. biometric each protect

| Question | Answer |
|---|---|
| Is biometric encryption? | No. It authorises the use of K_bio inside the TEE/StrongBox; K_bio decrypts the DEK; the DEK decrypts the database. |
| Can the app be opened without the PIN? | Only with a strong biometric enrolled on this device, after the PIN was set. |
| Does the PIN alone secure contents? | The PIN feeds Argon2id to derive a wrapping key. The contents are secured by SQLCipher + DEK + Keystore. The PIN is one of two ways to unwrap the DEK. |
| What if the attacker has the DB file only? | Useless without the DEK, which exists only wrapped by device-bound keys. |
