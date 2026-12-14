# TECHNICAL_DECISIONS.md

Architecture decision log. Each entry has a status:

| Status | Meaning |
|---|---|
| **Mandated** | Required by the addendum; not open for change |
| **Proposed** | Phase 0 recommendation awaiting product-owner approval |
| **Accepted** | Approved |
| **Open** | Needs an owner answer before it can be proposed for acceptance |
| **Superseded** | Replaced by a later entry (kept for history) |

`D-xx` entries are the decisions listed for approval in `docs/blueprint/00_PHASE0_OVERVIEW.md` §4.

**Revision 1 (2026-12-14):** owner decisions on D-03, D-04, D-06, D-08 and UX (`docs/spec/OWNER_DECISIONS_2026-12-14.md`). Entries changed by Revision 1 are marked *(Rev 1)*.

## D-xx status summary

| D | Topic | Status | TD entries |
|---|---|---|---|
| D-01 | Key model B (vault locked when app locked) | Proposed | TD-014 |
| D-02 | Scheduled backup at session end + background upload | Proposed | TD-017 |
| D-03 | Backup recovery method | **Open** — mandatory Recovery Key removed by owner; Option B recommended, not adopted (Q-01…Q-03) | TD-018 (superseded), TD-033 |
| D-04 | IQD + USD + digital assets (BTC, ETH); FX method | **Accepted** (owner) | TD-010, TD-035, TD-036 |
| D-05 | FIFO default, AVG optional (also digital assets) | Proposed | TD-011 |
| D-06 | Seamless edit with hidden reversal and audit | **Accepted** (owner) | TD-006, TD-039 |
| D-07 | Manual export via SAF | Proposed | TD-020 |
| D-08 | minSdk 36 / compileSdk 37 / targetSdk 37 | **Accepted** (owner); library compatibility verified | TD-022 (superseded), TD-034 |
| D-09 | Chart time axis direction in Arabic | **Open** (Q-07) | TD-026 |
| D-10 | Digits independent of language | Proposed | TD-026 |
| D-11 | CI builds/emulators on GitHub Actions | Proposed | TD-027 |
| D-12 | External AI optional, last phase | Proposed | TD-028 |
| D-13 | Digital-asset accounting policy | Proposed (new) | TD-037 |
| D-14 | Price/rate sources; opt-in online feed | **Open** (Q-05) (new) | TD-038 |
| D-15 | Advanced view toggle, default off | Proposed (new) | TD-040 |
| D-16 | `androidx.biometric` 1.4.0 | Proposed (new) | TD-041 |
| D-17 | Argon2id: argon2kt + BouncyCastle fallback | Proposed (new) | TD-042 |
| D-18 | Room↔SQLCipher integration route by spike | Proposed (new) | TD-043 |

## Decision log

| ID | Decision | Status | Rationale (short) | Alternatives rejected | Ref |
|---|---|---|---|---|---|
| TD-001 | Kotlin + Jetpack Compose + Material 3 (custom dark theme), single activity | Mandated (native Android) / Proposed (stack) | Modern native toolkit; first-class RTL; Compose screenshot testing | Flutter/React Native: not "native" per §1 | 01 §4 |
| TD-002 | Financial core as pure-Kotlin JVM modules (`:core:money`, `:core:ledger`, `:core:reporting`, `:core:backup-format`) | Proposed | Enforces §8 AI-independence; fast tests runnable without the Android SDK | Logic in ViewModels/DAOs: untestable, coupled | 01 §3 |
| TD-003 | Money = `Long` minor units + currency; BigDecimal for rates/quantities; HALF_EVEN; `addExact` | Mandated (§3) / Proposed (specifics) | Exact, fast, SQL-summable | BigDecimal-in-DB as TEXT for amounts: no SQL SUM | 05 §5 |
| TD-004 | Rates and prices stored as canonical decimal TEXT; asset quantities as integer atomic units in TEXT (`quantity_atomic`, BigInteger) *(Rev 1)* | Proposed | ETH at 18 decimals overflows Long above 9.22 ETH; never summed in SQL | Scaled Long: overflow risk | 02 §7, 13 §2 |
| TD-005 | Each journal line freezes `rate` + `book_amount_minor`; book currency fixed at onboarding; reporting currency switchable; book-currency change = guarded re-translation with historical rates | Proposed | Satisfies §3 (no re-valuing history) and "user-defined base currency" together | Single amount column: loses original currency | 03 §4, 05 §6 |
| TD-006 | Posted entries immutable; edit = reversal + replacement (**D-06**). *(Rev 1)* Reversal is now hidden from the user (see TD-039) | **Accepted** (owner, 2026-12-14) | Audit trail; §8 source traceability; simpler invariants | In-place edit | 04 W-20 |
| TD-007 | DB triggers enforce balance on posting and immutability | Proposed | Last line of defence against bugs and bad migrations | Engine-only validation | 02 §4.2 |
| TD-008 | Income/expense categories are accounts in the CoA | Proposed | One taxonomy; reports = account balances | Separate category table: can drift from ledger | 02 §7 |
| TD-009 | Unrealized valuation (prices, FX) computed in reporting, never posted | Proposed | §2 "unrealized distinct"; no revaluation/reversal entries | Posted mark-to-market entries | 04 W-12 |
| TD-010 | FX method: spot rate on both sides for pooled cash; open items relieved at historical carrying value → realized FX at settlement (**D-04**) | **Accepted** (with D-04, 2026-12-14) | Correct (IAS 21-like) and simple; exact book balance | Average-cost carrying for every currency account | 04 W-14/W-15 |
| TD-011 | Investment cost: FIFO lots default; weighted average per holding (**D-05**); applies to digital assets too *(Rev 1)* | Proposed | FIFO is lot-exact and auditable | AVG only | 04 W-10 |
| TD-012 | Cash-flow: direct method from cash-class lines; strict actual cash; non-cash offsets disclosed; documented policy classifications | Proposed | IAS 7-consistent; reconciles exactly to cash | Indirect method: less intuitive for personal finance | 04 cash-flow rules |
| TD-013 | Available Cash excludes all inflows; subtracts allocations and commitments within horizon H (default 30 days); excludes OFFSET_WAGES advances; excludes digital assets unless opted in per account *(Rev 1)* | Proposed | §2 + §7 explicit rules; avoids double subtraction | Including receivables: contradicts §2 | 05 §2 |
| TD-014 | **Security Model B**: DEK unwrappable only with PIN (Argon2id) or biometric-bound Keystore key (**D-01**) | Proposed | §4 "PIN alone / biometric is not encryption"; locked app = no key in memory | Model A: background-usable key, PIN as UI gate | 07 §1 |
| TD-015 | Argon2id via `argon2kt` 1.6.0; 64 MiB/t=3/p=1 calibrated, floor 19 MiB/t=2 (app PIN). Backup password (M2): 256 MiB/t=4 *(Rev 1)* | Proposed (see TD-042) | Memory-hard KDF; OWASP-aligned | PBKDF2: GPU-friendly | 07 §5 |
| TD-016 | Use Android Keystore directly; do **not** use `androidx.security:security-crypto` | Proposed | Library deprecated by Google in 2025 (verified on developer.android.com, 1.1.0-alpha07 / beta01 notes) | EncryptedSharedPreferences | 07 §1 |
| TD-017 | Scheduled backup = archive at session end when due + background upload (**D-02**) | Proposed | Compatible with Model B; no plaintext key in background | Background DB access (needs Model A) | 08 §3.2 |
| TD-018 | Backup encryption root = generated 160-bit Recovery Key (**D-03**) | **Superseded** by TD-033 (owner rejected a mandatory Recovery Key, 2026-12-14) | Drive archives must resist offline brute force | User passphrase | 07 §1, 08 §7 |
| TD-019 | Drive via `AuthorizationClient` (verified as recommended) + minimal REST v3 on OkHttp; scope `drive.appdata` only | Proposed | Explicit OAuth; small dependency surface; MockWebServer-testable | `google-api-client` stack; GoogleSignIn | 08 §4 |
| TD-020 | Manual "user-accessible Drive" export via Storage Access Framework (**D-07**) | Proposed | No extra OAuth scope; any destination | `drive.file` scope upload | 08 §6 |
| TD-021 | Restore = full replacement with pre-restore snapshot; no record merge | Proposed | Assumption A-01 (no sync); safety | Merge: a sync problem | 08 §5 |
| TD-022 | minSdk 26 (**D-08**); targetSdk/compileSdk 36 | **Superseded** by TD-034 (owner, 2026-12-14) | Reach on budget devices; Play requires API 36 since 2026-08-31 (verified) | minSdk 28/30 | 00 §4 |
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
| TD-033 | Backup root = **random 256-bit BMK** (not derived from any user secret). Each enabled recovery method stores a key slot in the archive header (LUKS-like): M1 Recovery Key (optional), M2 backup password (Argon2id 256 MiB/t=4), M3 Google Block Store (unverified), M5 passkey PRF (future). M4 server-side escrow rejected | Architecture: Proposed. **Method choice: Open (D-03, Q-01…Q-03)** | Methods can be added or removed without re-encrypting old archives; no mandatory secret to store | Single Recovery Key root (TD-018); escrow next to the backups (M4) | 14, 07 §1, 08 §2 |
| TD-034 | `minSdk 36`, `compileSdk 37`, `targetSdk 37`; AGP 9.5.x, Gradle ≥ 9.6.0, JDK 17. Consequences: FLAG_SECURE for capture protection; resizability required; edge-to-edge; 16 KB native alignment | **Accepted** (owner D-08) | Owner device S25 Ultra on Android 17. SQLCipher 4.21.0 and argon2kt 1.6.0 checked: minSdk ≤ 36 and 16 KB-aligned `.so` (TEST_REPORT E-14, E-15) | minSdk 26 (TD-022) | 01 §4 |
| TD-035 | Fiat and digital assets are separate types and tables. Fiat: `currency` + `Money(Long minor)`, IQD 3 / USD 2 decimals. Digital: `asset` (class DIGITAL) + `AssetQuantity(BigInteger atomic)`, BTC 8 / ETH 18 decimals. CoA group 1400, accounts `1410-{asset}-{location}` | **Accepted** (owner D-04) | Different precision, volatility and liquidity; prevents mixing in Available Cash | Treat BTC as a currency code in `currency` | 13 §1–2, 02, 03 |
| TD-036 | Asset prices are timestamped rows (`asset_price`: SPOT, DAILY_CLOSE, TRADE; source recorded). Current value uses the latest price; historical value uses the price at or before the date. Stale after 24 h (digital) / 7 days (others). Valuation computed, never posted | **Accepted** (with D-04) | Owner asked for current and historical valuation; §8 forbids invented prices | Daily-only snapshot table | 13 §3, 05 |
| TD-037 | Digital-asset accounting (**D-13**): lots; swap = disposal + acquisition at fair value; network fee paid in kind = disposal + expense 5925; rewards = income 4340 at fair value; own-wallet transfer moves lots with original cost/date | Proposed | Consistent with the investment rules of §2; INV-05 widened only for the fee quantity | Treat swaps as non-taxable "like-kind" (hides gains) | 13 §4, 04 |
| TD-038 | Price/rate data (**D-14**): manual entry and trade-derived prices by default; optional opt-in online feed in `:core:prices` (provider to be chosen; privacy review) | **Open** (Q-05) | Offline-first (§1); no invented prices (§8) | Mandatory online feed | 13 §3, 01 |
| TD-039 | Seamless edit (**D-06**): `txn` (stable identity) + `txn_version` (form snapshot). Save of an edit = one DB transaction: hidden mirror reversal on the original date, a new entry, re-linking of settlements, lot replay (cascade) and an audit row. New invariants INV-13…15 | **Accepted** (owner D-06) | User sees "edit → save"; ledger stays append-only and auditable | Visible reversal entries; in-place update | 04 W-20, 12 §4 |
| TD-040 | "Advanced view" toggle shows journal lines, codes and edit history; **off by default** (**D-15**) | Proposed | Owner: no accounting details for the normal user | Always show | 12 §1 U1 |
| TD-041 | Biometrics via `androidx.biometric` 1.4.0 stable (`BiometricPrompt` + `CryptoObject`, BIOMETRIC_STRONG) (**D-16**) | Proposed | Vendor workarounds; stable release 2026-12-02 (E-17) | Framework `android.hardware.biometrics.BiometricPrompt` directly | 07 §2.5 |
| TD-042 | Argon2id via `argon2kt` 1.6.0 with BouncyCastle 1.87 `Argon2BytesGenerator` as tested fallback (**D-17**) | Proposed | Single-maintainer native library risk; BouncyCastle presence verified (E-16); both must give identical output on the RFC 9106 vectors | argon2kt only | 07 §5 |
| TD-043 | Room ↔ SQLCipher route (**D-18**): `SupportOpenHelperFactory` (classic) or `SQLCipherDriver` (`androidx.sqlite` driver API), decided by a P3 spike on Room 2.8.5. App calls `System.loadLibrary("sqlcipher")` | Proposed | Both classes verified in the 4.21.0 AAR (E-14); Room release notes silent on custom open helpers | — | 01 §4, R-15 |
| TD-044 | Usability is an engineering requirement (owner #5): measurable step targets, performance budgets on the S25 Ultra, SUS ≥ 80 at phase gates, motion with reduce-motion support, customizable dashboard | Priority **Accepted** (owner); numeric targets Proposed | Makes "easy and modern" testable | Subjective review only | 12 |
| TD-045 | Stablecoins (USDT, USDC) are digital assets, not fiat; peg never assumed silently; Available Cash inclusion only by per-account opt-in | Proposed (Q-04 open) | Depeg risk; §7 "cash equivalents" | Treat USDT as USD | 13 §6 |
