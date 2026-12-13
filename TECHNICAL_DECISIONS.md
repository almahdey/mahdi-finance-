# TECHNICAL_DECISIONS.md

Architecture decision log. Each entry has a status:

| Status | Meaning |
|---|---|
| **Mandated** | Required by the addendum; not open for change |
| **Proposed** | Phase 0 recommendation awaiting product-owner approval |
| **Accepted** | Approved |
| **Superseded** | Replaced by a later entry |

`D-xx` entries are the decisions listed for approval in `docs/blueprint/00_PHASE0_OVERVIEW.md` §4.

| ID | Decision | Status | Rationale (short) | Alternatives rejected | Ref |
|---|---|---|---|---|---|
| TD-001 | Kotlin + Jetpack Compose + Material 3 (custom dark theme), single activity | Mandated (native Android) / Proposed (stack) | Modern native toolkit; first-class RTL; Compose screenshot testing | Flutter/React Native: not "native" per §1 | 01 §4 |
| TD-002 | Financial core as pure-Kotlin JVM modules (`:core:money`, `:core:ledger`, `:core:reporting`, `:core:backup-format`) | Proposed | Enforces §8 AI-independence; fast tests runnable without the Android SDK | Logic in ViewModels/DAOs: untestable, coupled | 01 §3 |
| TD-003 | Money = `Long` minor units + currency; BigDecimal for rates/quantities; HALF_EVEN; `addExact` | Mandated (§3) / Proposed (specifics) | Exact, fast, SQL-summable | BigDecimal-in-DB as TEXT for amounts: no SQL SUM | 05 §5 |
| TD-004 | Rates, prices, quantities stored as canonical decimal TEXT | Proposed | Crypto quantities overflow Long at 18 decimals; never summed in SQL | Scaled Long: overflow risk | 02 §7 |
| TD-005 | Each journal line freezes `rate` + `book_amount_minor`; book currency fixed at onboarding; reporting currency switchable; book-currency change = guarded re-translation with historical rates | Proposed | Satisfies §3 (no re-valuing history) and "user-defined base currency" together | Single amount column: loses original currency | 03 §4, 05 §6 |
| TD-006 | Posted entries immutable; edit = reversal + replacement (**D-06**) | Proposed | Audit trail; §8 source traceability; simpler invariants | In-place edit | 04 W-20 |
| TD-007 | DB triggers enforce balance on posting and immutability | Proposed | Last line of defence against bugs and bad migrations | Engine-only validation | 02 §4.2 |
| TD-008 | Income/expense categories are accounts in the CoA | Proposed | One taxonomy; reports = account balances | Separate category table: can drift from ledger | 02 §7 |
| TD-009 | Unrealized valuation (prices, FX) computed in reporting, never posted | Proposed | §2 "unrealized distinct"; no revaluation/reversal entries | Posted mark-to-market entries | 04 W-12 |
| TD-010 | FX method: spot rate on both sides for pooled cash; open items relieved at historical carrying value → realized FX at settlement (**D-04**) | Proposed | Correct (IAS 21-like) and simple; exact book balance | Average-cost carrying for every currency account | 04 W-14/W-15 |
| TD-011 | Investment cost: FIFO lots default; weighted average per holding (**D-05**) | Proposed | FIFO is lot-exact and auditable | AVG only | 04 W-10 |
| TD-012 | Cash-flow: direct method from cash-class lines; strict actual cash; non-cash offsets disclosed; documented policy classifications | Proposed | IAS 7-consistent; reconciles exactly to cash | Indirect method: less intuitive for personal finance | 04 cash-flow rules |
| TD-013 | Available Cash excludes all inflows; subtracts allocations and commitments within horizon H (default 30 days); excludes OFFSET_WAGES advances | Proposed | §2 + §7 explicit rules; avoids double subtraction | Including receivables: contradicts §2 | 05 §2 |
| TD-014 | **Security Model B**: DEK unwrappable only with PIN (Argon2id) or biometric-bound Keystore key (**D-01**) | Proposed | §4 "PIN alone / biometric is not encryption"; locked app = no key in memory | Model A: background-usable key, PIN as UI gate | 07 §1 |
| TD-015 | Argon2id via `argon2kt` 1.6.0; 64 MiB/t=3/p=1 calibrated, floor 19 MiB/t=2 | Proposed | Memory-hard KDF; OWASP-aligned | PBKDF2: GPU-friendly | 07 §5 |
| TD-016 | Use Android Keystore directly; do **not** use `androidx.security:security-crypto` | Proposed | Library deprecated by Google in 2025 (verified on developer.android.com, 1.1.0-alpha07 / beta01 notes) | EncryptedSharedPreferences | 07 §1 |
| TD-017 | Scheduled backup = archive at session end when due + background upload (**D-02**) | Proposed | Compatible with Model B; no plaintext key in background | Background DB access (needs Model A) | 08 §3.2 |
| TD-018 | Backup encryption root = generated 160-bit Recovery Key (**D-03**) | Proposed | Drive archives must resist offline brute force | User passphrase | 07 §1, 08 §7 |
| TD-019 | Drive via `AuthorizationClient` (verified as recommended) + minimal REST v3 on OkHttp; scope `drive.appdata` only | Proposed | Explicit OAuth; small dependency surface; MockWebServer-testable | `google-api-client` stack; GoogleSignIn | 08 §4 |
| TD-020 | Manual "user-accessible Drive" export via Storage Access Framework (**D-07**) | Proposed | No extra OAuth scope; any destination | `drive.file` scope upload | 08 §6 |
| TD-021 | Restore = full replacement with pre-restore snapshot; no record merge | Proposed | Assumption A-01 (no sync); safety | Merge: a sync problem | 08 §5 |
| TD-022 | minSdk 26 (**D-08**); targetSdk/compileSdk 36 | Proposed | Reach on budget devices; Play requires API 36 since 2026-08-31 (verified) | minSdk 28/30 | 00 §4 |
| TD-023 | DI with Hilt | Proposed | Compile-time checked; standard | Koin / manual DI | 01 §4 |
| TD-024 | Charts with Vico (pin last stable); fallback Compose Canvas | Proposed | Compose-native, interactive | MPAndroidChart (View-based) | 06 §3.3 |
| TD-025 | Fonts: IBM Plex Sans Arabic + IBM Plex Sans (OFL), tabular figures | Proposed | Matched Arabic/Latin family; professional tone | System fonts: inconsistent Arabic rendering across OEMs | 06 §3.2 |
| TD-026 | Digits setting independent of language (**D-10**); RTL chart time-axis direction (**D-09**, open) | Proposed / Open | Iraqi usage of both digit systems | — | 06 §3.4 |
| TD-027 | Android builds and emulator tests in GitHub Actions (**D-11**) | Proposed | This container lacks the Android SDK and KVM (verified) | Allow `dl.google.com` here (still no emulator) | 11 §4 R-01 |
| TD-028 | External AI optional, last phase, suggestion-only (**D-12**) | Mandated (§8 constraints) / Proposed (phasing) | Core value does not depend on AI | — | 09 |
| TD-029 | No telemetry or third-party crash SDKs | Proposed | Financial privacy; offline-first | Firebase Crashlytics | 01 §7 |
| TD-030 | Feature code as packages in `:app` initially; split modules only when justified | Proposed | Less Gradle overhead for one developer | 15+ feature modules from day 1 | 01 §3 |
| TD-031 | No auto-posting of scheduled or expected items in v1 | Proposed | §2 "expected income must not create earned income"; user control | Auto-post recurring bills | 04 W-18 |
| TD-032 | No auto-wipe after failed PIN attempts by default | Proposed | Data-loss risk outweighs benefit; exponential backoff instead | Wipe after N failures | 07 §2.2 |
