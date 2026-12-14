# TEST_REPORT.md

Rules (Addendum §9, §10):

- Only tests that actually ran are reported, with date, commit, environment and raw outcome.
- A failing or skipped test is reported as such.
- No feature is described as working without a passing test referenced here.

## Current state — Phase 0 Revision 3 (2026-12-14)

**No application code exists yet, so no product tests have been executed.** Every test suite in `docs/blueprint/10_TEST_STRATEGY.md` is in the state *Not started*.

| Suite | Layer | Status |
|---|---|---|
| Money and precision (`:core:money`) | L1 | Not started (P1) |
| Ledger workflows W-01…W-26 (incl. seamless edit W-20, digital assets W-21…W-26) | L1 | Not started (P2/P6) |
| Property invariants INV-01…INV-15, INV-ADV | L2 | Not started (P2) |
| Golden scenarios G-01…G-09 | L3 | Not started (P2/P5–P7) |
| Kotlin conformance to golden vectors `money_fx_v1.json`; precision examples P-1…P-9; FX reconciliation TFX-01…10 | L1/L2 | Not started (P1/P2). The model itself is verified by the reference oracle (E-26); that is not the Kotlin test |
| DB / triggers TDB-01…12 / migrations | L4/L5 | Not started (P3). The trigger SQL was pre-checked in plain SQLite (E-22); that is not the P3 test |
| Security TSEC-01…TSEC-12 | L5 | Not started (P3) |
| UI and screenshots (EN/AR) | L6 | Not started (P1+) |
| Drive client (MockWebServer) | L7 | Not started (P8) |
| Backup/restore TBK-17…23 (P4 passphrase export/import) | L1/L5/L8 | Not started (P4). **No recovery claim until TBK-18/19 pass** |
| Backup/restore TBK-01…16 (Drive, further recovery methods, Block Store spike) | L5/L7/L8 | Not started (P8) |
| UX: step counts; performance layers A/B/C under the `12_…` §6.4 protocol; usability (SUS supplementary) | L6/L8 | Not started (P1+) |
| Manual device checklist (S25 Ultra, Android 17) | L8 | Not started (each phase gate) |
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
| E-13 | Drive scope classification, Drive checksum fields, SQLCipher Room factory class | developers.google.com, zetetic.net | **Not verified** — hosts unreachable from this environment; re-check in P3/P8. *Update 2026-12-14:* the SQLCipher factory class is now verified from the AAR (E-14). |

## Revision 1 checks (2026-12-14) — D-08 security-library compatibility and master prompt

These checks cover libraries, documentation and repository contents. They are **not** product tests. Artifacts were downloaded from Maven Central, and their SHA-1 was compared with the `.sha1` file Maven Central publishes. All three matched.

| # | Check | Command / source | Result |
|---|---|---|---|
| E-14 | SQLCipher `net.zetetic:sqlcipher-android:4.21.0` AAR | Unzipped, then manifest read, ELF program headers parsed (scratchpad `elfcheck.py`), `classes.jar` listed | `minSdkVersion="23"` (≤ 36 ✔). `libsqlcipher.so` LOAD `p_align=16384` on arm64-v8a, armeabi-v7a, x86, x86_64 (16 KB ✔). Classes present: `net.zetetic.database.sqlcipher.SupportOpenHelperFactory`, `net.zetetic.database.sqlcipher.driver.SQLCipherDriver` ✔. POM deps: `androidx.sqlite` 2.7.0, kotlin-stdlib 2.2.10. No `System.loadLibrary` inside the library, so the app must call it. SHA-1 `48597a3a…` = Maven Central |
| E-15 | `com.lambdapioneer.argon2kt:argon2kt:1.6.0` AAR | Same method | `minSdkVersion="21"` ✔. `libargon2jni.so` and `libargon2native.so` LOAD `p_align=16384` on all 4 ABIs ✔. SHA-1 `7d9e4fb9…` = Maven Central |
| E-16 | BouncyCastle `bcprov-jdk18on:1.87` (Argon2 fallback) | `unzip -l`; manifest | `org.bouncycastle.crypto.generators.Argon2BytesGenerator` and `params.Argon2Parameters` present ✔. Bundle-Version 1.87. SHA-1 `3cf2bbc1…` = Maven Central |
| E-17 | Android 17 / toolchain facts | developer.android.com: release notes and behavior-change pages (via web-fetch) | Android 17 = **API 37** ✔. AGP 9.5 supports up to API 37 (latest 9.5.3; Gradle ≥ 9.6.0; JDK 17) ✔. `androidx.biometric` **1.4.0 stable** (2026-12-02) ✔. Room **2.8.5 stable** (2026-09-09); custom open-helper support not mentioned → P3 spike (D-18). Target-37 changes noted: `FLAG_SECURE` required for capture protection; resizability opt-out removed; Keystore limit 50,000 keys per app. Play: apps targeting 35+ must support 16 KB pages; non-compliant updates blocked from 2027-02-01 |
| E-18 | Google Block Store documentation | developers.google.com (5 URLs) via web-fetch | **Not verified**: host unreachable or 404. M3 stays UNVERIFIED; device spike TBK-16 required before adoption |
| E-19 | Master prompt | `git fetch`; GitHub contents API; normalised `difflib` comparison | Owner commit `9c0b553` added `docs/spec/MASTER_PROMPT.md` (6,797 bytes). Normalised text is **identical** to `ADDENDUM_v1.0.md` apart from our 6-line provenance note (168 vs 163 non-empty lines). Clause audit: 0 unmapped clauses (`REQUIREMENTS_TRACEABILITY.md` §0) |
| E-20 | Worked examples in docs 13 and 14 | Python `Decimal` recomputation (re-run 2026-12-14) | All W-21…W-26 figures match (20,034; 10,672; 376,992 / 2,620 / 379,505.28 / 106.72, balanced; 1,965; 660,000 / 5,000). Valuation: BTC 0.00398, book 500,142.72, MV 465,660, −34,482.72; ETH 273,000, +11,000. **Inconsistency found and fixed:** G-07 put the ETH reward before the valuation, but the valuation excluded it (with it, ETH would be +10,985). The scope is now stated in doc 13 and G-07. Brute-force table (doc 14 M2) recomputed: 8.3 min, 13.9 h, 6.2 d, 7.45 y, 44.7 y, 57,900 y — all match *(Rev 3: W-24 recomputed in whole dinars — relief 379,505, split 376,992 + 2,513, fee gain 107; valuation BTC book 500,143, unrealized −34,483; covered by E-26)* |
| E-21 | Mermaid diagrams after Revision 1 | Playwright + mermaid 11.17.2 render of every ```` ```mermaid ```` block in `docs/blueprint/*.md` | **12 diagrams, 0 failures** (docs 01 ×3, 02 ×3, 06, 07, 08 ×2, 11, 14) |

Conclusion: in this container, only the pure-Kotlin modules can be built and tested. Android builds, instrumented tests and APK installation verification require GitHub Actions (decision D-11) or the product owner's device.

## Revision 2 checks (2026-12-14) — owner gate clarifications

The checks ran in this container on the Revision 2 working tree (based on `7f34d0c`), before the Revision 2 commit. They verify **design statements**. They are not product tests.

| ID | Check | Method | Result |
|---|---|---|---|
| E-22 | Ledger triggers (B-11 #5): DRAFT→POSTED balance guarantee, immutability, book-currency identity | Python `sqlite3` (SQLite **3.53.1**). The ```` ```sql ```` block of `02_…` §4.2 is **extracted from the file** and executed; 16 cases (TDB-01…12 with a/b variants). Each rejected case is also checked to leave both tables unchanged | **16/16 PASS.** Intermediate unbalanced/edited DRAFT writes allowed; balanced and multi-currency posts committed; direct POSTED insert, unbalanced, single-line, single-currency-imbalance, posted-line update/delete/insert/move, un-post, posted delete and book-currency mismatch (insert and update) rejected; 0 DRAFT rows after rollbacks. 9 triggers created from the doc. **Not yet run on SQLCipher/Android** (TDB-01…12 in P3) |
| E-23 | Argon2id (P4 passphrase KDF, D-20) | BouncyCastle **1.87** `Argon2BytesGenerator`, JDK 21.0.13, 4 vCPU Intel Xeon @ 2.30 GHz (container). RFC 9106 §5.3 Argon2id test vector; 5 timed runs per configuration, two sessions | Test vector **MATCH** (both sessions). 256 MiB / t=4 / p=1: medians **1,082 ms** (runs 1082, 1096, 914, 1167, 1006) and **1,143 ms** (1196, 1142, 986, 1156, 1143). 64 MiB / t=3 / p=1: medians 153 ms and 183 ms. **Container reference only. The S25 Ultra benchmark (argon2kt + BouncyCastle) is a P4 task** |
| E-24 | Precision model and FX policy examples (D-19) | Python `fractions.Fraction` exact rational arithmetic with an independent HALF_EVEN; re-run 2026-12-14 | *(Superseded by E-26 for the IQD unit: these figures were in fils; G-09 is unchanged, P-7 is now in whole dinars.)* All figures in `05_…` §5.1 and §6a match. P-1 165,060,000 fils; P-2 13,097; P-3 65,502 (tie to even), shown as 66; P-4 rate 1,320.0132001320…; P-5 273,000,000; P-6 lines 11 / 21 / 31, total 62. G-09: E3 relief 524,000 (loss 4,000), E4 786,000 (gain 12,000), E5 393,000, E6 unrealized +21,000 / +9,000, E7 917,000 (gain 10,500), realized total **+18,500**. P-7: relief 437,936,797 (exact 437,936,797.0588…), losses 4,607,797 and 5,225,503, Σ −9,833,300 = Σ outflow values − Σ inflow book. 6 words = **77.549 bits**; average search time at 1,000 guesses/s ≈ 3.5 × 10¹² years |
| E-25 | Documentation integrity after Revision 2 | Playwright + mermaid 11.17.2 render of every ```` ```mermaid ```` block; relative-link existence check over all `*.md`; per-table column-count check | **12 diagrams, 0 failures; 0 broken links; 0 table column mismatches** |

## Revision 3 checks (2026-12-14) — precision and FX model, IQD in whole dinars

| ID | Check | Method | Result |
|---|---|---|---|
| E-26 | Precision and FX model (`05_…` §5, §6a) against golden vectors | `python3 tools/money_oracle/verify_money_vectors.py docs/blueprint/vectors/money_fx_v1.json`. Python 3 standard library: `fractions.Fraction` exact rationals. Expected values were produced separately with `decimal.Decimal` (precision 200). Random cross-checks: conversion (multiply/divide, exponent pairs 0/2/8/18, rates up to 18 dp) against `Decimal` at 120 digits; relief against integer-only `divmod` rounding; allocation invariants; entry balance; FX-pool sequences with zero crossings (conservation, sign, 0 balance ⇒ 0 book) | **81/81 vectors pass** (rounding 10, parsing 19, rates 7, conversion 12, quantity amounts 2, allocation 6, relief 7, valuation 9, report display 1, quantity display 3, overflow 2, pool sequences 3 incl. G-09, P-7, overdraft). Random: **20,000 cases (seed 20261214) and 200,000 cases (seed 7), 0 failures**. **Mutation check:** 4 deliberately wrong expectations (tie rounded down, per-line rounding, spot-both-sides FX total 0, silently rounded input) were **all detected**. This verifies the model and the vectors, **not** the Kotlin code, which is tested against the same file in P1/P2 |
| E-27 | Documentation integrity after Revision 3 | Mermaid 11.17.2 render (Playwright); relative-link check; table column check; search for leftover fractional-IQD values | **12 diagrams, 0 failures; 0 broken links; 0 table column mismatches; 0 leftover fractional-IQD values** (remaining mentions of fils are the explicit rejection and rationale) |
