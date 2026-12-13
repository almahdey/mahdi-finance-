# TEST_REPORT.md

Rules (Addendum §9, §10):

- Only tests that actually ran are reported, with date, commit, environment and raw outcome.
- A failing or skipped test is reported as such.
- No feature is described as working without a passing test referenced here.

## Current state — Phase 0 (2026-12-13)

**No application code exists yet, so no product tests have been executed.** Every test suite in `docs/blueprint/10_TEST_STRATEGY.md` is in the state *Not started*.

| Suite | Layer | Status |
|---|---|---|
| Money and precision (`:core:money`) | L1 | Not started (P1) |
| Ledger workflows W-01…W-20 | L1 | Not started (P2) |
| Property invariants INV-01…INV-12, INV-ADV | L2 | Not started (P2) |
| Golden scenarios G-01…G-06 | L3 | Not started (P2/P5–P7) |
| DB / triggers / migrations | L4 | Not started (P3) |
| Security TSEC-01…TSEC-12 | L5 | Not started (P3) |
| UI and screenshots (EN/AR) | L6 | Not started (P1+) |
| Drive client (MockWebServer) | L7 | Not started (P8) |
| Backup/restore TBK-01…TBK-12 | L5/L7 | Not started (P8) |
| Manual device checklist | L8 | Not started (each phase gate) |
| Release build + install verification | §7 | Not started (P10) |

## Phase 0 environment checks (facts used by the blueprint)

These are checks of the build environment and dependency sources. They are **not** product tests.

| # | Check | Command / source | Result |
|---|---|---|---|
| E-01 | JDK available | `java -version` | OpenJDK 21.0.13.1 ✔ |
| E-02 | Gradle available | `/opt/gradle/bin/gradle` | Gradle 8.14.3 present ✔ |
| E-03 | Android SDK present | `$ANDROID_HOME`, `sdkmanager` | **Absent** ✘ |
| E-04 | Android SDK / Google Maven downloadable | HTTPS to `dl.google.com` (`maven.google.com` redirects there) | **Blocked by environment proxy (403)** ✘ |
| E-05 | Hardware virtualization for emulator | `/dev/kvm` | **Absent** ✘ |
| E-06 | Maven Central reachable | `repo1.maven.org` metadata | ✔ |
| E-07 | SQLCipher for Android version | Maven Central `net.zetetic:sqlcipher-android` | 4.21.0 (updated 2026-12-01) |
| E-08 | Argon2 library | Maven Central `com.lambdapioneer.argon2kt:argon2kt` | 1.6.0 |
| E-09 | Other libraries | Maven Central | Kotlin 2.5.0 · Hilt 2.61 · coroutines 1.11.0 · Kotest 6.2.7 · OkHttp 5.5.1 · Roborazzi 1.82.0 · Vico newest = 3.4.0-next.2 (pre-release) |
| E-10 | Jetpack security-crypto status | developer.android.com release notes | Deprecated ("Deprecated all APIs in favour of existing platform APIs and direct use of Android Keystore", 1.1.0-alpha07 2025-04-09) |
| E-11 | Recommended Drive authorization API | developer.android.com/identity/authorization | `AuthorizationClient` recommended; silent re-authorize; `revokeAccess()` available |
| E-12 | Google Play target API | developer.android.com target-sdk page | API 36 for new apps/updates since 2026-08-31 |
| E-13 | Drive scope classification, Drive checksum fields, SQLCipher Room factory class | developers.google.com, zetetic.net | **Not verified** — hosts unreachable from this environment; re-check in P3/P8 |

Conclusion: in this container, only the pure-Kotlin modules can be built and tested. Android builds, instrumented tests and APK installation verification require GitHub Actions (decision D-11) or the product owner's device.
