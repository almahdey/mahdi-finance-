# TECHNICAL_DECISIONS.md

Architecture decision log. Each entry has a status:

| Status | Meaning |
|---|---|
| **Mandated** | Required by the addendum; not open for change |
| **Proposed** | Phase 0 recommendation awaiting product-owner approval |
| **Accepted** | Approved |
| **Open** | Needs an owner answer before it can be proposed for acceptance |
| **Conditionally accepted** | Approved in principle; a named owner approval is still pending |
| **Engineering default** | Implementation detail the owner did not need to approve; reversible under change control |
| **Superseded** | Replaced by a later entry (kept for history) |

`D-xx` entries are the decisions listed for approval in `docs/blueprint/00_PHASE0_OVERVIEW.md` §4.

**Revision 1 (2026-12-14):** owner decisions on D-03, D-04, D-06, D-08 and UX (`docs/spec/OWNER_DECISIONS_2026-12-14.md`). Entries changed by Revision 1 are marked *(Rev 1)*.

**Revision 2 (2026-12-14):** the owner's gate decisions (`docs/spec/OWNER_DECISIONS_2026-12-14_GATES.md`). Each is recorded **individually**: governance in TD-050…055, the 26 B-11 items in the B-11 table below, and the conditional items as TD-046…049.

**Revision 3 (2026-12-14):** the owner delegated the choice of precision and FX model and decided that IQD is recorded in **whole dinars** (message 4 in `docs/spec/OWNER_DECISIONS_2026-12-14_GATES.md`). D-19 is resolved by TD-046 (rev 3), TD-047 (rev 3), TD-056 and TD-057.

## D-xx status summary *(Rev 2)*

| D | Topic | Status | TD entries |
|---|---|---|---|
| D-01 | Key model B (vault locked when app locked) | **Accepted** (B-5) | TD-014 |
| D-02 | Scheduled backup at session end + background upload | Proposed — **deferred to P8** (B-6) | TD-017 |
| D-03 | Backup recovery methods | **Passphrase baseline accepted for P4 (D-20).** Block Store and optional Recovery Key: **Open — deferred to P8** (Q-01…Q-03) | TD-018 (superseded), TD-033, TD-048 |
| D-04 | IQD + USD + digital assets (BTC, ETH) | **Accepted** (owner). FX method replaced by D-19 | TD-035, TD-036; TD-010 superseded |
| D-05 | FIFO default, AVG optional (also digital assets) | **Accepted** (B-8) | TD-011 |
| D-06 | Seamless edit with hidden reversal and audit | **Accepted** (owner) | TD-006, TD-039 |
| D-07 | Manual export via SAF | **Accepted** (B-11 #20); delivered in P4 | TD-020 |
| D-08 | minSdk 36 / compileSdk 37 / targetSdk 37 | **Accepted** (owner); library compatibility verified | TD-022 (superseded), TD-034 |
| D-09 | Chart time axis direction in Arabic | **Open — deferred to P7** (Q-07) | TD-026 |
| D-10 | Digits independent of language | Engineering default | TD-026 |
| D-11 | CI builds/emulators on GitHub Actions | **Accepted** (B-1) | TD-027 |
| D-12 | External AI optional, last phase | **Accepted** (B-11 #21) | TD-028 |
| D-13 | Digital-asset accounting policy | **Accepted** (B-8) | TD-037 |
| D-14 | Price/rate sources; opt-in online feed | **Open — deferred to P6** (Q-05) | TD-038 |
| D-15 | Advanced view toggle, default off | Engineering default (implements D-06) | TD-040 |
| D-16 | `androidx.biometric` 1.4.0 | **Accepted** (B-11 #13) | TD-041 |
| D-17 | Argon2id: argon2kt + BouncyCastle fallback | **Accepted** (B-11 #12) | TD-042, TD-015 |
| D-18 | Room↔SQLCipher integration route by spike | **Accepted** (B-11 #14) | TD-043 |
| **D-19** | FX management-accounting policy + monetary precision model *(new, Rev 2; Rev 3)* | **Accepted** (owner B-7 principle; model chosen by engineering under the owner's delegation; IQD in whole dinars) | TD-046, TD-047, TD-056, TD-057 |
| **D-20** | P4 passphrase export/import and recovery *(new, Rev 2)* | **Accepted** (owner P4 conditions incorporated). Argon2id `t` is finalized by the P4 device benchmark | TD-048 |

## B-11 — the 26 decisions, recorded individually *(Rev 2)*

Owner, 2026-12-14: "approve the 26 proposed decisions in principle". Items 5 and 11 were subject to clarifications, which are now documented. No scope beyond these proposals is added.

| # | Decision | Record | Status |
|---|---|---|---|
| 1 | Kotlin, Compose, Material 3, single activity, Hilt | TD-001, TD-023 | Accepted |
| 2 | Financial core as pure-Kotlin modules, no Android/AI dependency | TD-002 | Accepted |
| 3 | Money as Long minor units; rates/prices as decimal TEXT; crypto quantities as atomic-unit TEXT; HALF_EVEN | TD-003, TD-004 (precision detail TD-047; IQD unit TD-056) | Accepted |
| 4 | Book currency fixed at onboarding; guarded re-translation; reporting currency switchable | TD-005 | Accepted |
| 5 | DB triggers enforce balanced posting and immutability | TD-007 | Accepted — **clarification documented**: entries are born DRAFT; intermediate writes allowed; T1 checks balance at DRAFT→POSTED in the same transaction; posted rows immutable; 16/16 cases verified on the documented SQL (`02_…` §4.2, E-22) |
| 6 | Categories are CoA accounts | TD-008 | Accepted |
| 7 | Unrealized gains/losses computed, never posted | TD-009 | Accepted |
| 8 | Direct-method cash flow, actual cash only | TD-012 | Accepted |
| 9 | Available Cash: no expected inflows; minus allocations and commitments ≤ 30 days (adjustable) | TD-013 | Accepted |
| 10 | No automatic posting of scheduled/expected items | TD-031 | Accepted |
| 11 | Random BMK; one key slot per recovery method in the header | TD-033 | Accepted — **clarification documented**: passphrase → Argon2id → KEK → BMK → file key; inputs are only the file and the passphrase; no Keystore, Block Store or original device; tested by TBK-17…19 (`14_…` §8.1) |
| 12 | Argon2id via argon2kt + BouncyCastle; PIN 64 MiB/t=3 (floor 19 MiB/t=2); backup 256 MiB/t=4 | TD-015, TD-042 | Accepted (backup t per P4 benchmark rule) |
| 13 | `androidx.biometric` 1.4.0, BIOMETRIC_STRONG, bound to the DB key | TD-041 | Accepted |
| 14 | Room↔SQLCipher route decided by P3 spike | TD-043 | Accepted |
| 15 | Android Keystore directly; no `security-crypto` | TD-016 | Accepted |
| 16 | No auto-wipe; increasing back-off | TD-032 | Accepted |
| 17 | No analytics or crash-reporting services | TD-029 | Accepted |
| 18 | Drive via `AuthorizationClient`, `drive.appdata` only | TD-019 | Accepted |
| 19 | Restore = full replacement after snapshot; no merge | TD-021 | Accepted |
| 20 | Manual export via SAF, delivered with the P4 export | TD-020 | Accepted |
| 21 | External AI optional, off by default, last phase (P9) | TD-028 | Accepted |
| 22 | No blockchain/exchange sync in v1 (manual + CSV) | A-07 / Q-06 | Accepted |
| 23 | Personal sideloaded APK; Android 16+ only | A-04 / Q-08 | Accepted |
| 24 | No receipt photos/attachments in v1 | A-06 | Accepted |
| 25 | v1 module list | A-03 | Accepted |
| 26 | No server; network only for Drive, optional price feed, optional AI | A-05 | Accepted |

## Decision log

| ID | Decision | Status | Rationale (short) | Alternatives rejected | Ref |
|---|---|---|---|---|---|
| TD-001 | Kotlin + Jetpack Compose + Material 3 (custom dark theme), single activity | Mandated (native Android) / **Accepted** (owner 2026-12-14, B-11 #1) | Modern native toolkit; first-class RTL; Compose screenshot testing | Flutter/React Native: not "native" per §1 | 01 §4 |
| TD-002 | Financial core as pure-Kotlin JVM modules (`:core:money`, `:core:ledger`, `:core:reporting`, `:core:backup-format`) | **Accepted** (owner 2026-12-14, B-11 #2) | Enforces §8 AI-independence; fast tests runnable without the Android SDK | Logic in ViewModels/DAOs: untestable, coupled | 01 §3 |
| TD-003 | Money = `Long` count of the currency's recording unit + currency (*Rev 3*: IQD whole dinars, USD cents); exact rationals for intermediates; HALF_EVEN once; `addExact` | Mandated (§3) / **Accepted** (owner 2026-12-14, B-11 #3). Precision specifics: TD-047 | Exact, fast, SQL-summable | BigDecimal-in-DB as TEXT for amounts: no SQL SUM | 05 §5 |
| TD-004 | Rates and prices stored as canonical decimal TEXT (*Rev 3*: ≤ 18 fractional, ≤ 38 significant digits, exact, never rounded for storage); asset quantities as integer atomic units in TEXT (`quantity_atomic`, BigInteger) *(Rev 1)* | **Accepted** (owner 2026-12-14, B-11 #3) | ETH at 18 decimals overflows Long above 9.22 ETH; never summed in SQL | Scaled Long: overflow risk | 02 §7, 13 §2 |
| TD-005 | Each journal line freezes `rate` + `book_amount_minor`; book currency fixed at onboarding; reporting currency switchable; book-currency change = guarded re-translation with historical rates | **Accepted** (owner 2026-12-14, B-11 #4) | Satisfies §3 (no re-valuing history) and "user-defined base currency" together | Single amount column: loses original currency | 03 §4, 05 §6 |
| TD-006 | Posted entries immutable; edit = reversal + replacement (**D-06**). *(Rev 1)* Reversal is now hidden from the user (see TD-039) | **Accepted** (owner, 2026-12-14) | Audit trail; §8 source traceability; simpler invariants | In-place edit | 04 W-20 |
| TD-007 | DB triggers enforce balance on posting and immutability | **Accepted** (owner 2026-12-14, B-11 #5). Clarification documented: DRAFT→POSTED guarantee, verified (02 §4.2, E-22) | Last line of defence against bugs and bad migrations | Engine-only validation | 02 §4.2 |
| TD-008 | Income/expense categories are accounts in the CoA | **Accepted** (owner 2026-12-14, B-11 #6) | One taxonomy; reports = account balances | Separate category table: can drift from ledger | 02 §7 |
| TD-009 | Unrealized valuation (prices, FX) computed in reporting, never posted | **Accepted** (owner 2026-12-14, B-11 #7) | §2 "unrealized distinct"; no revaluation/reversal entries | Posted mark-to-market entries | 04 W-12 |
| TD-010 | FX method: spot rate on both sides for pooled cash; open items relieved at historical carrying value → realized FX at settlement (**D-04**) | **Superseded** by TD-046 (owner B-7, 2026-12-14). Spot-on-both-sides leaves phantom book balances on emptied accounts (05 §6a G-09) | Correct (IAS 21-like) and simple; exact book balance | Average-cost carrying for every currency account | 04 W-14/W-15 |
| TD-011 | Investment cost: FIFO lots default; weighted average per holding (**D-05**); applies to digital assets too *(Rev 1)* | **Accepted** (owner 2026-12-14, B-8) | FIFO is lot-exact and auditable | AVG only | 04 W-10 |
| TD-012 | Cash-flow: direct method from cash-class lines; strict actual cash; non-cash offsets disclosed; documented policy classifications | **Accepted** (owner 2026-12-14, B-11 #8) | IAS 7-consistent; reconciles exactly to cash | Indirect method: less intuitive for personal finance | 04 cash-flow rules |
| TD-013 | Available Cash excludes all inflows; subtracts allocations and commitments within horizon H (default 30 days); excludes OFFSET_WAGES advances; excludes digital assets unless opted in per account *(Rev 1)* | **Accepted** (owner 2026-12-14, B-11 #9). Stablecoin part: Q-04 deferred (TD-045) | §2 + §7 explicit rules; avoids double subtraction | Including receivables: contradicts §2 | 05 §2 |
| TD-014 | **Security Model B**: DEK unwrappable only with PIN (Argon2id) or biometric-bound Keystore key (**D-01**) | **Accepted** (owner 2026-12-14, B-5) | §4 "PIN alone / biometric is not encryption"; locked app = no key in memory | Model A: background-usable key, PIN as UI gate | 07 §1 |
| TD-015 | Argon2id via `argon2kt` 1.6.0; 64 MiB/t=3/p=1 calibrated, floor 19 MiB/t=2 (app PIN). Backup password (M2): 256 MiB/t=4 *(Rev 1)* | **Accepted** (owner 2026-12-14, B-11 #12). Backup-passphrase t final after the P4 device benchmark (TD-048) | Memory-hard KDF; OWASP-aligned | PBKDF2: GPU-friendly | 07 §5 |
| TD-016 | Use Android Keystore directly; do **not** use `androidx.security:security-crypto` | **Accepted** (owner 2026-12-14, B-11 #15) | Library deprecated by Google in 2025 (verified on developer.android.com, 1.1.0-alpha07 / beta01 notes) | EncryptedSharedPreferences | 07 §1 |
| TD-017 | Scheduled backup = archive at session end when due + background upload (**D-02**) | Proposed — **deferred to P8** (B-6) | Compatible with Model B; no plaintext key in background | Background DB access (needs Model A) | 08 §3.2 |
| TD-018 | Backup encryption root = generated 160-bit Recovery Key (**D-03**) | **Superseded** by TD-033 (owner rejected a mandatory Recovery Key, 2026-12-14) | Drive archives must resist offline brute force | User passphrase | 07 §1, 08 §7 |
| TD-019 | Drive via `AuthorizationClient` (verified as recommended) + minimal REST v3 on OkHttp; scope `drive.appdata` only | **Accepted** (owner 2026-12-14, B-11 #18). Implemented in P8 | Explicit OAuth; small dependency surface; MockWebServer-testable | `google-api-client` stack; GoogleSignIn | 08 §4 |
| TD-020 | Manual "user-accessible Drive" export via Storage Access Framework (**D-07**) | **Accepted** (owner 2026-12-14, B-11 #20). Delivered with the P4 export (TD-048) | No extra OAuth scope; any destination | `drive.file` scope upload | 08 §6 |
| TD-021 | Restore = full replacement with pre-restore snapshot; no record merge | **Accepted** (owner 2026-12-14, B-11 #19). Follows from TD-050 | Assumption A-01 (no sync); safety | Merge: a sync problem | 08 §5 |
| TD-022 | minSdk 26 (**D-08**); targetSdk/compileSdk 36 | **Superseded** by TD-034 (owner, 2026-12-14) | Reach on budget devices; Play requires API 36 since 2026-08-31 (verified) | minSdk 28/30 | 00 §4 |
| TD-023 | DI with Hilt | **Accepted** (owner 2026-12-14, B-11 #1) | Compile-time checked; standard | Koin / manual DI | 01 §4 |
| TD-024 | Charts with Vico (pin last stable); fallback Compose Canvas | Engineering default (no approval requested) | Compose-native, interactive | MPAndroidChart (View-based) | 06 §3.3 |
| TD-025 | Fonts: IBM Plex Sans Arabic + IBM Plex Sans (OFL), tabular figures | Engineering default (no approval requested) | Matched Arabic/Latin family; professional tone | System fonts: inconsistent Arabic rendering across OEMs | 06 §3.2 |
| TD-026 | Digits setting independent of language (**D-10**); RTL chart time-axis direction (**D-09**, open) | D-10: Engineering default (no approval requested). D-09: **Open — deferred to P7** | Iraqi usage of both digit systems | — | 06 §3.4 |
| TD-027 | Android builds and emulator tests in GitHub Actions (**D-11**) | **Accepted** (owner 2026-12-14, B-1) | This container lacks the Android SDK and KVM (verified) | Allow `dl.google.com` here (still no emulator) | 11 §4 R-01 |
| TD-028 | External AI optional, last phase, suggestion-only (**D-12**) | Mandated (§8 constraints) / **Accepted** (owner 2026-12-14, B-11 #21) | Core value does not depend on AI | — | 09 |
| TD-029 | No telemetry or third-party crash SDKs | **Accepted** (owner 2026-12-14, B-11 #17) | Financial privacy; offline-first | Firebase Crashlytics | 01 §7 |
| TD-030 | Feature code as packages in `:app` initially; split modules only when justified | Engineering default (no approval requested) | Less Gradle overhead for one developer | 15+ feature modules from day 1 | 01 §3 |
| TD-031 | No auto-posting of scheduled or expected items in v1 | **Accepted** (owner 2026-12-14, B-11 #10) | §2 "expected income must not create earned income"; user control | Auto-post recurring bills | 04 W-18 |
| TD-032 | No auto-wipe after failed PIN attempts by default | **Accepted** (owner 2026-12-14, B-11 #16) | Data-loss risk outweighs benefit; exponential backoff instead | Wipe after N failures | 07 §2.2 |
| TD-033 | Backup root = **random 256-bit BMK** (not derived from any user secret). Each enabled recovery method stores a key slot in the archive header (LUKS-like): M1 Recovery Key (optional), M2 backup password (Argon2id 256 MiB/t=4), M3 Google Block Store (unverified), M5 passkey PRF (future). M4 server-side escrow rejected | **Accepted** (owner 2026-12-14, B-11 #11). Clarification documented: the passphrase path needs no original device, Keystore or Block Store (14 §8.1, TD-048). Methods M1/M3: **Open — D-03 at P8** | Methods can be added or removed without re-encrypting old archives; no mandatory secret to store | Single Recovery Key root (TD-018); escrow next to the backups (M4) | 14, 07 §1, 08 §2 |
| TD-034 | `minSdk 36`, `compileSdk 37`, `targetSdk 37`; AGP 9.5.x, Gradle ≥ 9.6.0, JDK 17. Consequences: FLAG_SECURE for capture protection; resizability required; edge-to-edge; 16 KB native alignment | **Accepted** (owner D-08) | Owner device S25 Ultra on Android 17. SQLCipher 4.21.0 and argon2kt 1.6.0 checked: minSdk ≤ 36 and 16 KB-aligned `.so` (TEST_REPORT E-14, E-15) | minSdk 26 (TD-022) | 01 §4 |
| TD-035 | Fiat and digital assets are separate types and tables. Fiat: `currency` + `Money(Long minor)`, IQD 0 (whole dinars, *Rev 3*) / USD 2 decimals. Digital: `asset` (class DIGITAL) + `AssetQuantity(BigInteger atomic)`, BTC 8 / ETH 18 decimals. CoA group 1400, accounts `1410-{asset}-{location}` | **Accepted** (owner D-04) | Different precision, volatility and liquidity; prevents mixing in Available Cash | Treat BTC as a currency code in `currency` | 13 §1–2, 02, 03 |
| TD-036 | Asset prices are timestamped rows (`asset_price`: SPOT, DAILY_CLOSE, TRADE; source recorded). Current value uses the latest price; historical value uses the price at or before the date. Stale after 24 h (digital) / 7 days (others). Valuation computed, never posted | **Accepted** (with D-04) | Owner asked for current and historical valuation; §8 forbids invented prices | Daily-only snapshot table | 13 §3, 05 |
| TD-037 | Digital-asset accounting (**D-13**): lots; swap = disposal + acquisition at fair value; network fee paid in kind = disposal + expense 5925; rewards = income 4340 at fair value; own-wallet transfer moves lots with original cost/date | **Accepted** (owner 2026-12-14, B-8) | Consistent with the investment rules of §2; INV-05 widened only for the fee quantity | Treat swaps as non-taxable "like-kind" (hides gains) | 13 §4, 04 |
| TD-038 | Price/rate data (**D-14**): manual entry and trade-derived prices by default; optional opt-in online feed in `:core:prices` (provider to be chosen; privacy review) | **Open — deferred to P6** (Q-05) | Offline-first (§1); no invented prices (§8) | Mandatory online feed | 13 §3, 01 |
| TD-039 | Seamless edit (**D-06**): `txn` (stable identity) + `txn_version` (form snapshot). Save of an edit = one DB transaction: hidden mirror reversal on the original date, a new entry, re-linking of settlements, lot replay (cascade) and an audit row. New invariants INV-13…15 | **Accepted** (owner D-06) | User sees "edit → save"; ledger stays append-only and auditable | Visible reversal entries; in-place update | 04 W-20, 12 §4 |
| TD-040 | "Advanced view" toggle shows journal lines, codes and edit history; **off by default** (**D-15**) | Engineering default (no approval requested); implements D-06 | Owner: no accounting details for the normal user | Always show | 12 §1 U1 |
| TD-041 | Biometrics via `androidx.biometric` 1.4.0 stable (`BiometricPrompt` + `CryptoObject`, BIOMETRIC_STRONG) (**D-16**) | **Accepted** (owner 2026-12-14, B-11 #13) | Vendor workarounds; stable release 2026-12-02 (E-17) | Framework `android.hardware.biometrics.BiometricPrompt` directly | 07 §2.5 |
| TD-042 | Argon2id via `argon2kt` 1.6.0 with BouncyCastle 1.87 `Argon2BytesGenerator` as tested fallback (**D-17**) | **Accepted** (owner 2026-12-14, B-11 #12) | Single-maintainer native library risk; BouncyCastle presence verified (E-16); both must give identical output on the RFC 9106 vectors | argon2kt only | 07 §5 |
| TD-043 | Room ↔ SQLCipher route (**D-18**): `SupportOpenHelperFactory` (classic) or `SQLCipherDriver` (`androidx.sqlite` driver API), decided by a P3 spike on Room 2.8.5. App calls `System.loadLibrary("sqlcipher")` | **Accepted** (owner 2026-12-14, B-11 #14) | Both classes verified in the 4.21.0 AAR (E-14); Room release notes silent on custom open helpers | — | 01 §4, R-15 |
| TD-044 | Usability is an engineering requirement (owner #5): measurable step targets; performance budgets on the S25 Ultra in three layers (UI latency, initialization, end-to-end); SUS recorded as supplementary owner feedback, not a gate *(Rev 2)*; motion with reduce-motion support; customizable dashboard | **Accepted** (owner B-10, 2026-12-14, conditions incorporated): targets kept; three measurement layers; SUS supplementary (TD-049) | Makes "easy and modern" testable | Subjective review only | 12 |
| TD-045 | Stablecoins (USDT, USDC) are digital assets, not fiat; peg never assumed silently; Available Cash inclusion only by per-account opt-in | Proposed — **Q-04 deferred to P2/P6** | Depeg risk; §7 "cash equivalents" | Treat USDT as USD | 13 §6 |
| TD-046 | **FX management-accounting policy (D-19)** *(Rev 2)*. Weighted-average IQD book value per foreign-currency cash/bank/wallet account. Outflow relief = HALF_EVEN(book × out ÷ balance); emptying the account relieves all remaining book value. The difference to the spot value of the counter-side is realized FX (4400 / 5940). Same-currency own transfers carry book value with no FX. Open items are relieved at historical carrying value. Unrealized FX is display-only. Edits replay later reliefs. **Labelled a management-accounting policy; no IAS 21 compliance is claimed** without a separate standards review | **Accepted** (owner B-7 principle; final model under owner delegation, Rev 3). *Rev 3* adds FX-4b (crossing zero) | Removes the phantom residual and recognizes FX results (G-09: +18,500 realized; spot method leaves −24,500 book on 0 USD) | Spot rate both sides (TD-010); FIFO currency lots (more state, no benefit for personal cash) | 05 §6a, 04 W-14/W-15 |
| TD-047 | **Monetary precision model (D-19)** *(Rev 3)*. Every stored money value is a `Long` count of the currency's **recording unit**: IQD = 1 dinar (exponent 0, owner decision), USD = 1 cent. Rates/prices are exact canonical decimals (≤ 18 dp). Quantities are `BigInteger` atomic units. Intermediates are exact rationals with no intermediate rounding. `HALF_EVEN` (symmetric) is applied **once** per stored or displayed value. Largest-remainder allocation for splits and grouped conversions (entries balance without `ROUNDING` lines). Proportional relief R-8 for pools and lots, with full relief on emptying. Converted displays add up (R-6). Quantity display truncates (R-7). Input never rounds (R-9). Overflow throws (R-10) | **Accepted** (owner delegation, 2026-12-14) | Exact, deterministic, SQL-summable. Error ≤ 0.5 dinar per value (< 1.5 dinars when split; < USD 0.0012). Validated by 81 golden vectors + 200,000 random cross-checks (E-26). Alternatives rejected in `05_…` §5.4 | `BigDecimal` TEXT amounts (no SQL SUM); `MathContext.DECIMAL128` (intermediate rounding) | 05 §5 |
| TD-048 | **P4 passphrase export/import (D-20)** *(Rev 2)*: `.mfbk` v1 with a passphrase slot only. Default: generated **6 words** from a uniform 7,776-word list (77.55 bits, `SecureRandom`, rejection sampling). Custom passphrases: ≥ 20 characters, not in the common-password list, estimator used only to reject, "strength not verifiable" acknowledgement. Argon2id v1.3, m = 256 MiB, t = 4 (benchmark rule: native median 1–3 s on the S25 Ultra, t ≥ 3, m fixed), p = 1, 16-byte salt; parameters stored in the slot. Staged restore with full validation before an atomic swap; a wrong passphrase writes nothing. Block Store and Recovery Key stay with D-03 at P8 | **Accepted** (owner P4, conditions incorporated). Gate: TBK-17…23; recovery is claimed only after TBK-18/19 pass | Meets Q-10: tested recovery in P4 with no dependency on Block Store or Keystore | 4-word default (51.7 bits); estimator-only acceptance | 14 §8, 08 §6, 10 §5 |
| TD-049 | **UX benchmark protocol (B-10)** *(Rev 2)*. Layers: A, UI latency (input → frame); B, initialization (start/unlock → fully drawn, with diagnostic sections for KDF, Keystore, DB open, first query); C, end-to-end (step count gate; scripted time recorded; human time supplementary). S25 Ultra `benchmark` build (R8, Baseline Profile); seeded 50k dataset with hash; fixed device state and thermal wait; 1 warm-up + 10 iterations; gate = median; P90 reported. Macrobenchmark over ADB, with an on-device trace fallback | **Accepted** (owner B-10, conditions incorporated) | Reproducible numbers that separate UI work from crypto/DB cost | Single mixed "time to dashboard" figure; SUS as a gate | 12 §6, §7 |
| TD-050 | Single device as source of truth; no multi-device sync in v1 (assumption A-01) | **Accepted** (owner B-9) | No merge or conflict engine needed; restore = replacement (TD-021) | Multi-device sync | 00 §3 |
| TD-051 | Repository visibility: **private** | **Accepted** (owner B-2). **Not yet applied:** the change via API was refused (HTTP 403, proxy); owner action in GitHub Settings | Financial project, private by default | Public | — |
| TD-052 | Branch model: `main` created from the approved Phase 0 commit; one branch and one PR per phase; the owner merges at each gate | **Accepted** (owner B-3) | Clear gate evidence; reversible history | Trunk-based pushes | 11 §1 |
| TD-053 | Release signing key generated and held offline by the owner; provided to CI as encrypted Actions secrets | **Accepted** (owner B-4). Needed by the end of P1 | Owner controls update continuity | Key generated by the assistant | 11 §3 |
| TD-054 | Phase plan P0–P10 approved as "the approved project phases"; option B moves the minimal encrypted export/import (passphrase slot, staged restore) to **P4** | **Accepted** (owner Q-10) | A recovery path exists from the first usable release | Export only at P8 | 11 §1 |
| TD-055 | Specification authority: the Addendum v1.0, owner decisions and approved engineering specifications. Q-09 closed | **Accepted** (owner, 2026-12-14) | — | — | docs/spec/README.md |
| TD-056 | **IQD recording unit = whole dinar** (`currency.exponent = 0`). No fractional IQD unit anywhere: inputs with dinar fractions are rejected; book values are whole dinars. Deliberate deviation from ISO 4217 (exponent 3). The exponent is locked after first use; a future sub-unit would be a single ×10^k migration | **Accepted** (owner, 2026-12-14) | Matches the units actually used in Iraq; book values equal what the user sees | IQD exponent 3 (fils) | 05 §5, 03 §3 |
| TD-057 | **Golden vectors as the shared acceptance contract** for money code: `docs/blueprint/vectors/money_fx_v1.json` (81 vectors). A standard-library reference oracle (`tools/money_oracle/verify_money_vectors.py`, exact rationals) verifies them, together with random cross-checks against an independent decimal method. P1/P2 Kotlin tests load the same file; CI runs the oracle | **Accepted** (engineering) | One source of truth for numbers across the spec, the Kotlin code and CI; the oracle detected all 4 seeded wrong answers (E-26) | Hand-written per-module test tables | 05 §5.4, 10 §3 |
