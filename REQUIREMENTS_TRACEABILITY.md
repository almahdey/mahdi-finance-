# REQUIREMENTS_TRACEABILITY.md

**Sources**

| Source | Requirement prefixes |
|---|---|
| `docs/spec/ADDENDUM_v1.0.md` (section numbers in the "§" column) | REQ-PLT, UI, I18N, STO, ACC, PRC, SEC, DRV, NAV, POS, INT, GOV, DEL |
| `docs/spec/MASTER_PROMPT.md` — **same text as the addendum** (`docs/spec/README.md`) | none new; clause audit in §0 |
| `docs/spec/OWNER_DECISIONS_2026-12-14.md` | REQ-OWN (§11) and REQ-UX (§12) |

**Status legend**

| Status | Meaning |
|---|---|
| DESIGNED | Covered by the Phase 0 blueprint; no code yet |
| IMPLEMENTED | Code exists; tests not yet passing in CI |
| VERIFIED | Referenced tests pass in a recorded CI run / device checklist (see TEST_REPORT.md) |
| DONE | Documentation-only or verification-only requirement satisfied, with the file as evidence |
| PENDING | Awaiting a product-owner action |
| BLOCKED | Cannot proceed; reason stated |

> As of 2026-12-14 (Phase 0 Revision 1) **no product requirement is IMPLEMENTED or VERIFIED.** No application code exists yet.

**Abbreviations** for design references (files in `docs/blueprint/`):

| Short | Doc | Short | Doc | Short | Doc |
|---|---|---|---|---|---|
| `ARCH` | 01 | `UI` | 06 | `PLAN` | 11 |
| `ERD` | 02 | `SEC` | 07 | `UX` | 12 |
| `COA` | 03 | `BK` | 08 | `DA` | 13 |
| `WF` | 04 | `INT` | 09 | `REC` | 14 |
| `POS` | 05 | `TST` | 10 | | |

*(Rev 1)* marks a row whose design or verification changed in Revision 1.

## 0. Master prompt clause audit (2026-12-14)

The audit took every normative sentence and bullet in `docs/spec/MASTER_PROMPT.md` and looked up its REQ ID.

| § | Clauses in the file | Mapped to | Unmapped |
|---|---|---|---|
| 1 Product configuration | Product name; native APK; 7 design bullets; 4 language bullets; 5 security bullets; 3 storage bullets | PLT-01 (name and APK), UI-01…04, I18N-01…03, SEC-01/02/05/06/10, STO-01…03 | 0 |
| 2 Accounting | Accrual + cash flow; 2 wage entries; no double recognition; expected income; 3 advance entries; bridge; advance not income / not duplicated; investment purchase; sale; unrealized distinct; transfers; balance | ACC-01…15 | 0 |
| 3 Precision | No Float/Double; minor units; decimal conventions; historical rates; no re-valuation; original currency + rate; base currency | PRC-01…07 | 0 |
| 4 Security | 12 sentences | SEC-01…12 | 0 |
| 5 Google Drive | App Data Folder; OAuth; not required; 11 bullets; manual export; never overwrite newer; never delete on failure; key-recovery documentation | DRV-01…18 | 0 |
| 6 UI | 5 destinations; 7 Quick Add types; modules reachable; real data; hide balances; configure cards | NAV-01…06 | 0 |
| 7 Financial position | NW; Available Cash; Allocated; Forecast; "do not combine" | POS-01…05 | 0 |
| 8 Intelligence | 6 sentences | INT-01…06 | 0 |
| 9 Governance | Approved phases; 10 deliverables; approval; 4 files; mapping; no false claims | GOV-01…06 | 0 |
| 10 Final delivery | APK; 6 deliverables; verify build/install; no fabricated reports; "begin with Phase 0" | DEL-01…09, GOV-03 | 0 |

**Result:** no gaps. Two items remain open: REQ-GOV-01 (no source defines the phases) and the earlier "original master prompt" the file mentions (Q-09).

**Conflict found during the audit and fixed:** INV-05 versus W-24 (fee on a digital-asset transfer). See ACC-14.

**Interpretations recorded:**
- SEC-01 is met by `androidx.biometric`.
- SEC-06 applies to on-device keys only.
- ACC-11 treats digital assets as investment assets.
- POS-02 does not treat digital assets as cash equivalents.

## 1. Product configuration (§1)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-PLT-01 | Native Android APK | 1, 10 | ARCH §4 *(Rev 1: minSdk 36 / target 37)* | `:app` Kotlin/Compose | TST §7 release verification | P1/P10 | DESIGNED |
| REQ-UI-01 | Dark premium: charcoal/graphite backgrounds, restrained gold accents, wealth-management identity | 1 | UI §3.1; UX §5 | `:core:designsystem` theme tokens | Contrast unit test; screenshot suite | P1 | DESIGNED |
| REQ-UI-02 | Clear financial typography | 1 | UI §3.2 | Plex Sans Arabic/Plex Sans, tabular figures | Screenshot suite (EN/AR, font 1.0/1.3) | P1 | DESIGNED |
| REQ-UI-03 | Interactive financial charts | 1 | UI §3.3; UX §3.4 | Vico wrappers (tooltips, zoom, drill-down, table view) | Compose UI tests on chart interactions | P7 | DESIGNED |
| REQ-UI-04 | Minimal visual clutter | 1 | UI §3.1 gold rule, configurable cards; UX U1 | Design review checklist | Owner review at P4/P7 gates (manual) | P4 | DESIGNED |
| REQ-I18N-01 | Arabic and English | 1 | ARCH §6, UI §3.4 | `strings.xml` (ar, en); bilingual seeded names | Lint: missing translations = error; screenshot suite | P1 | DESIGNED |
| REQ-I18N-02 | Complete RTL/LTR support | 1 | UI §3.4 | Compose layout direction, bidi isolates, mirrored icons | Screenshot suite AR-RTL; mixed-direction amount goldens | P1+ | DESIGNED |
| REQ-I18N-03 | Runtime language switching without losing data | 1 | ARCH §6, UI §3.4 | `AppCompatDelegate.setApplicationLocales` | UI test: switch mid-Quick-Add preserves draft and DB | P1/P4 | DESIGNED |
| REQ-STO-01 | Local-first | 1 | ARCH P8 | SQLCipher local DB | TBK-10 (no network → full function) | P3 | DESIGNED |
| REQ-STO-02 | Full offline functionality for core features | 1 | ARCH P8 | No network deps outside `:core:drive`/`:core:ai`/`:core:prices` (opt-in) | Lint rule; airplane-mode UI suite | P3+ | DESIGNED |
| REQ-STO-03 | Optional Google Drive integration | 1, 5 | BK §4 | `:core:drive` | TBK-10 | P8 | DESIGNED |

## 2. Accounting (§2)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-ACC-01 | Accrual double-entry with separate cash-flow reporting | 2 | WF §0, WF cash-flow rules | `:core:ledger` PostingEngine; `:core:reporting` CashFlowClassifier | INV-11 property test; G-01 cash-flow statement | P2 | DESIGNED |
| REQ-ACC-02 | Work performed, unpaid: Dr Employment Receivable / Cr Wage Income | 2 | WF W-04 | `RecordWorkSession` + template | W-04 unit test; INV-06 | P2/P5 | DESIGNED |
| REQ-ACC-03 | Employer pays: Dr Cash/Bank / Cr Employment Receivable | 2 | WF W-05 | `SettleWages` + settlement rows | W-05 unit test; G-01 | P2/P5 | DESIGNED |
| REQ-ACC-04 | Income not recognized twice | 2 | WF W-02 guard, W-05; DA W-26 | Double-count guard in PostingEngine | Rejection test `PossibleDoubleRecognition`; INV-06 | P2 | DESIGNED |
| REQ-ACC-05 | Expected income creates no earned income and no available cash | 2 | WF W-04 states, W-18; POS §2 | PLANNED sessions/occurrences never post; AC excludes inflows | INV-07; AC property test; G-05 | P2 | DESIGNED |
| REQ-ACC-06 | Advance received: Dr Cash / Cr Income Advance Liability | 2 | WF W-06 | `ReceiveAdvance` | W-06 unit test; INV-ADV | P2/P5 | DESIGNED |
| REQ-ACC-07 | Earned wages received: Dr Cash / Cr Employment Receivable (incl. net-of-advance case) | 2 | WF W-05, W-07 | `SettleWages` with optional offset | W-07 unit test; G-01 | P2/P5 | DESIGNED |
| REQ-ACC-08 | Advance repaid: Dr Advance Liability / Cr Cash | 2 | WF W-08 | `RepayAdvance` | W-08 unit test | P2/P5 | DESIGNED |
| REQ-ACC-09 | Separate Income Advance Bridge interface | 2 | WF bridge calc; UI S-57 | `AdvanceBridgeCalculator`, screen S-57 | Bridge calc unit tests; UI test S-57 | P5 | DESIGNED |
| REQ-ACC-10 | Advance never earned income, never duplicated in net worth | 2 | WF W-06, POS §1 | Posting matrix; NW calculator | INV-ADV property test; G-01 | P2 | DESIGNED |
| REQ-ACC-11 | Investment purchase: Dr Investment / Cr Cash | 2 | WF W-09; *(Rev 1)* DA W-21 (digital assets are investment assets, group 1400) | `BuyInvestment` / `BuyDigitalAsset` + lot creation | W-09, W-21 unit tests; INV-09 | P2/P6 | DESIGNED |
| REQ-ACC-12 | Sale removes carrying value; realized gain/loss recognized separately | 2 | WF W-10; *(Rev 1)* DA W-22 (sell), W-23 (swap = disposal), W-24/W-25 (fee or spend = disposal) | Lot matcher FIFO/AVG on `quantity_atomic` | INV-10; G-02 (36,440 / 31,175); G-07 (20,034 / 10,672) | P2/P6 | DESIGNED |
| REQ-ACC-13 | Unrealized valuation distinct from cash returns and realized gains | 2 | WF W-11, W-12; ARCH P5; *(Rev 1)* DA §3 valuation example | Valuation in `:core:reporting` from `asset_price`, never posted | Test: valuation changes create no journal rows; S-25 three-column test; INV-12 | P2/P6 | DESIGNED |
| REQ-ACC-14 | Transfers between owned accounts create no income/expense | 2 | WF W-13; COA §5; *(Rev 1)* DA W-24; INV-05 widened to allow the fee line and the gain/loss on the **fee quantity only** | Posting matrix | INV-05; rejection test (income line on moved quantity rejected) | P2 | DESIGNED |
| REQ-ACC-15 | Every journal entry balances | 2 | WF INV-01; ERD §4.2 trigger T1; *(Rev 1)* INV-13 (each hidden edit reversal/replacement balances) | Engine validation + DB trigger | INV-01 property test; raw-SQL trigger test; G-06 | P2/P3 | DESIGNED |

## 3. Precision and currency (§3)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-PRC-01 | No Float/Double for money | 3 | POS §5; ARCH P4 | Detekt rule + CI grep | Rule fixture test; CI static gate | P1 | DESIGNED |
| REQ-PRC-02 | Decimal or integer minor units with currency precision | 3 | POS §5; ERD; *(Rev 1)* DA §2 | `Money(Long, Currency)` for fiat; `AssetQuantity(BigInteger atomic)` for digital assets | `:core:money` unit tests; overflow tests at 18 decimals | P1 | DESIGNED |
| REQ-PRC-03 | Different currency decimal conventions | 3 | COA §3; POS §5; *(Rev 1)* DA §2 | `currency.exponent` 0–4 (IQD 3, USD 2); `asset.decimals` 0–18 (BTC 8, ETH 18) | Property tests with exponents 0/2/3 and decimals 8/18 | P1/P2 | DESIGNED |
| REQ-PRC-04 | Store historical exchange rates | 3 | POS §6; ERD `fx_rate`; *(Rev 1)* `asset_price` (timestamped) | Append-only `fx_rate` and `asset_price` | DAO test: no overwrite; lookup ≤ date / ≤ timestamp | P3/P6 | DESIGNED |
| REQ-PRC-05 | No recalculation of historical values with today's rate | 3 | POS §6; *(Rev 1)* WF W-20 (hidden mirror reversal copies frozen book amounts) | Frozen `book_amount_minor`; reversals copy book amounts | Rate-freeze test (TST §3); edit test: old period unchanged after rate change | P2 | DESIGNED |
| REQ-PRC-06 | Preserve original currency and applied rate | 3 | ERD `journal_line` | `amount_minor`, `currency_code`, `rate`, `fx_rate_id` | Entry-detail UI test; round-trip DAO test | P2/P3 | DESIGNED |
| REQ-PRC-07 | User-defined base currency | 3 | COA §4 | Book currency at onboarding; reporting currency switch; guarded book-currency change | Re-translation test uses historical rates; missing-rate block test | P4/P6 | DESIGNED |

## 4. Security (§1, §4)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-SEC-01 | Biometric authentication via BiometricPrompt | 1, 4 | SEC §1, §2.2, §2.5; *(Rev 1)* D-16 | `androidx.biometric` 1.4.0 `BiometricPrompt` with CryptoObject + K_bio (BIOMETRIC_STRONG) | TSEC-08; manual device check (S25 Ultra fingerprint) | P3 | DESIGNED |
| REQ-SEC-02 | Independent application PIN | 1, 4 | SEC §2 | `PinManager`, custom keypad | TSEC-03, TSEC-11 | P3 | DESIGNED |
| REQ-SEC-03 | PIN never stored in plaintext | 4 | SEC §2.2 | Only salt/params + wrapped DEK stored | Storage inspection test (no PIN bytes in app files) | P3 | DESIGNED |
| REQ-SEC-04 | Secure password hashing: salt + work factor | 4 | SEC §5; *(Rev 1)* D-17 | Argon2id (argon2kt; BouncyCastle fallback), calibrated | TSEC-10 (RFC 9106 vectors, cross-implementation check) | P3 | DESIGNED |
| REQ-SEC-05 | Local DB encrypted with SQLCipher + Room | 1, 4 | SEC §1; ERD; *(Rev 1)* ARCH §4, D-18 | `net.zetetic:sqlcipher-android` 4.21.0 + Room 2.8.5; route by P3 spike | TSEC-01, TSEC-02; spike report | P3 | DESIGNED |
| REQ-SEC-06 | Encryption keys protected by Android Keystore | 1, 4 | SEC §1 | K_dev, K_bio in Keystore (on-device). Backup recovery slots open on a new phone, so they are protected by the user's recovery method instead (REC §1) | Keystore integration tests; TSEC-02 | P3 | DESIGNED |
| REQ-SEC-07 | Backups use a separate backup key | 4 | SEC §1; BK §2; *(Rev 1)* REC (random BMK + key slots) | Random BMK → per-archive key; BMK wrapped per recovery method (method choice: D-03 open) | TBK-04; key-separation test (DEK ≠ archive key); TBK-13…15 | P8 | DESIGNED |
| REQ-SEC-08 | Biometric not treated as encryption | 4 | SEC §6 | Biometric unlock requires TEE-released key to decrypt DEK | Test: callback success without CryptoObject cannot open DB | P3 | DESIGNED |
| REQ-SEC-09 | PIN gate not the sole protection of contents | 4 | SEC §1, §6 | DB key wrapped; locked state = no key in memory | TSEC-04; TSEC-01 | P3 | DESIGNED |
| REQ-SEC-10 | Configurable automatic locking | 1, 4 | SEC §2.3 | `LockManager` timeouts | TSEC-05 | P3 | DESIGNED |
| REQ-SEC-11 | Sensitive content hidden in recent-app previews | 4 | SEC §3; *(Rev 1)* Android 17 note | `FLAG_SECURE` (required at target 37) + `setRecentsScreenshotEnabled(false)` | TSEC-06 on API 37 emulator and S25 Ultra | P3 | DESIGNED |
| REQ-SEC-12 | Secure error handling | 4 | SEC §3; ARCH §6 | Typed errors, R8 log stripping, no stack traces in UI | TSEC-09; error-mapping unit tests | P3 | DESIGNED |

## 5. Google Drive, backup and restore (§5)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-DRV-01 | Backup to Drive App Data Folder | 5 | BK §4 | REST client, `parents=[appDataFolder]` | MockWebServer tests; device round trip | P8 | DESIGNED |
| REQ-DRV-02 | Explicit OAuth authorization | 5 | BK §4 | `AuthorizationClient`, user-initiated | Device check: consent shown on connect | P8 | DESIGNED |
| REQ-DRV-03 | App does not require Drive | 5 | BK §4 | Drive optional | TBK-10 | P8 | DESIGNED |
| REQ-DRV-04 | Manual backup | 5 | BK §3.1 | BackupService | TBK-01 | P8 | DESIGNED |
| REQ-DRV-05 | Scheduled backup | 5 | BK §3.2 (D-02) | Session-end archive + UploadWorker | TBK-11 | P8 | DESIGNED |
| REQ-DRV-06 | Encrypted archive creation | 5 | BK §2 | `.mfbk` chunked AES-256-GCM | TBK-12; format unit tests | P8 | DESIGNED |
| REQ-DRV-07 | Upload verification | 5 | BK §4 | Size + checksum compare | TBK-08 | P8 | DESIGNED |
| REQ-DRV-08 | Backup metadata | 5 | BK §2 header/manifest; `backup_record`; *(Rev 1)* `recovery_slots[]` in header | Header, encrypted manifest, appProperties | Format tests; metadata-has-no-financial-data test | P8 | DESIGNED |
| REQ-DRV-09 | Version history | 5 | BK §4 | List + retention | TBK-09; UI test S-70 | P8 | DESIGNED |
| REQ-DRV-10 | Restore preview | 5 | BK §5.1 | Manifest decrypt → S-71 | UI test S-71 | P8 | DESIGNED |
| REQ-DRV-11 | Restore confirmation | 5 | BK §5.2 | S-72 typed confirmation for C2/C4 | TBK-05 | P8 | DESIGNED |
| REQ-DRV-12 | Conflict detection | 5 | BK §5.2 | lineage/install/generation compare | TBK-05 | P8 | DESIGNED |
| REQ-DRV-13 | Safe restoration | 5 | BK §5.3 | Staging, snapshot, atomic swap | TBK-06 | P8 | DESIGNED |
| REQ-DRV-14 | Integrity checks | 5 | BK §8 | GCM, checksums, PRAGMA checks, ledger checks | TBK-02, TBK-03 | P8 | DESIGNED |
| REQ-DRV-15 | Manual export to user-accessible Drive files | 5 | BK §6 (D-07) | SAF export | UI test; device check selecting Drive | P8 | DESIGNED |
| REQ-DRV-16 | Never overwrite a newer local DB silently | 5 | BK §5.2 case C2 | Typed confirmation + snapshot | TBK-05 | P8 | DESIGNED |
| REQ-DRV-17 | Never delete local records when backup/restore fails | 5 | BK §5.3 | Copy-only steps before swap | TBK-02, TBK-06 | P8 | DESIGNED |
| REQ-DRV-18 | Document backup-key recovery and loss scenarios | 5 | *(Rev 1)* BK §7 (K1, K1b, K2–K11); REC §2–§5 | User doc "Backup & Recovery" (AR/EN) | Doc review at P10 | P0/P10 | DESIGNED (scenarios documented; user-facing doc pending P10) |

## 6. Navigation and UI (§6)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-NAV-01 | Five primary destinations: Dashboard, Analytics, Quick Add, Financial Calendar, More | 6 | UI §1; UX §3.5 | Bottom navigation | UI test: 5 items, order, RTL mirroring | P1 | DESIGNED |
| REQ-NAV-02 | Quick Add: Income, Expense, Transfer, Work session, Debt, Investment, Income advance | 6 | UI S-30…S-37; *(Rev 1)* UX §3.1 (keypad-first sheet; Investment covers digital assets) | Quick Add hub + 7 forms | One UI test per type posting a valid entry; step-count tests (UX-01) | P4–P6 | DESIGNED |
| REQ-NAV-03 | All major modules accessible through navigation | 6 | UI §1 map | More menu + deep links | UI test: each module reachable ≤ 2 taps from a tab | P4 | DESIGNED |
| REQ-NAV-04 | Dashboard shows actual DB-derived data | 6 | UI §2.1 | Cards bound to `:core:reporting` | Empty-DB test; dashboard-equals-reporting test; no sample data in release (Gradle check) | P4 | DESIGNED |
| REQ-NAV-05 | Hide balances | 6 | UI §2.1 | App-wide mask | UI/screenshot tests with mask on | P4 | DESIGNED |
| REQ-NAV-06 | Configure dashboard cards | 6 | UI S-11; *(Rev 1)* UX §3.2 (grid: reorder, resize, presets) | `dashboard_card` table | UI test: hide/reorder/resize persists (UX-05) | P4 | DESIGNED |

## 7. Financial position (§7)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-POS-01 | Net Worth = Total Assets − Total Liabilities | 7 | POS §1; *(Rev 1)* DA §5 (digital assets at timestamped price; cost if no price, flagged) | `NetWorthCalculator` (book + market) | INV-04, INV-12; G-03; G-07 | P2 | DESIGNED |
| REQ-POS-02 | Available Cash with explicit calculation rules | 7 | POS §2; *(Rev 1)* DA §5 (digital assets excluded unless opted in; Q-04) | `AvailableCashCalculator` | G-05 (= 900,000); property test: no inflows counted; test: digital asset excluded by default | P2 | DESIGNED |
| REQ-POS-03 | Restricted/allocated funds, not assets/liabilities | 7 | POS §3; WF W-19 | `allocation` table, no journal | INV-08 | P2/P7 | DESIGNED |
| REQ-POS-04 | Forecast is scenario-based, never presented as actual | 7 | POS §4; ARCH P6 | `ForecastCash` type, dashed/labelled UI | Type-level separation; UI test "forecast never in actual slot" | P2/P7 | DESIGNED |
| REQ-POS-05 | The metrics are displayed separately, never combined | 7 | POS intro | Separate types and cards | Compile-time (no combining API); UI test | P4 | DESIGNED |

## 8. Financial intelligence (§8)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-INT-01 | Calculation engine independent of AI | 8 | ARCH P1; INT | Pure-Kotlin modules; dependency-guard | Dependency-guard CI check | P1/P2 | DESIGNED |
| REQ-INT-02 | AI must not invent data, balances, prices or history | 8 | INT §2; *(Rev 1)* DA §3 (every price row has a source: MANUAL, TRADE, FEED or IMPORT; never AI) | Closed snapshot + strict schema + figure validation | Rejection tests for unverifiable figures; `asset_price.source` non-null test | P9 | DESIGNED |
| REQ-INT-03 | Recommendations cite source records or explicit assumptions | 8 | INT §1 | `Insight.sources` non-empty (enforced) | Construction test; UI drill-down test | P7 | DESIGNED |
| REQ-INT-04 | AI actions need user confirmation before modifying data | 8 | INT §2 | `suggestion` → confirm → PostingService | Test: no journal change without confirm | P9 | DESIGNED |
| REQ-INT-05 | Deterministic local reports without external API | 8 | INT §1; ARCH P8 | `:core:reporting` offline (price feed optional) | Airplane-mode report tests | P7 | DESIGNED |
| REQ-INT-06 | External AI optional, off by default, documented in privacy settings | 8 | INT §2; UI S-90 | `ai_enabled=false` default; S-90 text | Default-off test; privacy screen review | P9 | DESIGNED |

## 9. Governance (§9)

| REQ ID | Requirement | § | Evidence / plan | Status |
|---|---|---|---|---|
| REQ-GOV-01 | Use the approved project phases | 9 | No source defines the phases (`MASTER_PROMPT.md` = addendum text). Phases proposed in PLAN §1 | **BLOCKED** — needs owner approval of the proposed phases (Q-10) or the earlier master prompt (Q-09) |
| REQ-GOV-02 | Phase 0 deliverables before implementation | 9 | `docs/blueprint/00`–`14` (Revision 1) | DONE (pending approval) |
| REQ-GOV-03 | Owner approves Phase 0 before implementation | 9 | PROJECT_STATUS.md gate | **PENDING** (Revision 1 awaiting approval) |
| REQ-GOV-04 | Maintain PROJECT_STATUS, TECHNICAL_DECISIONS, TEST_REPORT, REQUIREMENTS_TRACEABILITY | 9 | Files at repo root, updated for Revision 1 | DONE (current versions) |
| REQ-GOV-05 | Every requirement mapped to implementation and verification test | 9 | This matrix; `traceabilityReport` task planned (TST §9) | DESIGNED |
| REQ-GOV-06 | No completion claims without verified implementation and tests | 9 | Status legend + TEST_REPORT rules | In force |

## 10. Final delivery (§10)

| REQ ID | Requirement | § | Planned deliverable | Phase | Status |
|---|---|---|---|---|---|
| REQ-DEL-01 | Genuinely installable APK | 10 | Signed release APK from CI (installs on Android 16+, minSdk 36) | P10 | DESIGNED |
| REQ-DEL-02 | Source code | 10 | This repository | P1–P10 | DESIGNED |
| REQ-DEL-03 | Release instructions | 10 | `docs/release/RELEASE.md` | P10 | DESIGNED |
| REQ-DEL-04 | Database documentation | 10 | `docs/database/` (generated from Room schema + ERD) | P3/P10 | DESIGNED |
| REQ-DEL-05 | User documentation (AR/EN) | 10 | `docs/user/` | P10 | DESIGNED |
| REQ-DEL-06 | Test results | 10 | `TEST_REPORT.md` + CI artifacts | every phase | DESIGNED |
| REQ-DEL-07 | Backup restoration instructions | 10 | `docs/user/backup-restore.{ar,en}.md` (per chosen recovery method) | P8/P10 | DESIGNED |
| REQ-DEL-08 | Verify APK build and installation | 10 | TST §7: CI emulators API 36/37, 16 KB alignment check, install on the owner's S25 Ultra (Android 17) *(Rev 1)* | P10 | DESIGNED |
| REQ-DEL-09 | No fabricated completion reports | 10 | GOV-06 rules | all | In force |

## 11. Owner decisions 2026-12-14 (REQ-OWN)

| REQ ID | Requirement (owner's words, summarised) | Item | Design reference | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|
| REQ-OWN-01 | No mandatory random Recovery Key | D-03 | REC §2 M1 (optional); TD-033 | TBK-13 (restore with a non-M1 method) | P8 | DESIGNED |
| REQ-OWN-02 | Restore possible after phone loss without a daily security burden | D-03 | REC §4–§5; BK §7 | TBK-13…16; restore drill on a second device | P8 | **PENDING** — option choice Q-01…Q-03 |
| REQ-OWN-03 | Explain the impact and risks of each recovery option before adopting any | D-03 | REC §2 (per-method risks), §3 (comparison), brute-force table | Document review | P0 | DONE (`14_…`; no option adopted) |
| REQ-OWN-04 | Support IQD and USD | D-04 | COA §3 seed; DA §1 | Seed test; G-07 | P2/P4 | DESIGNED |
| REQ-OWN-05 | Support digital assets such as BTC and ETH | D-04 | DA §1, §4 (W-21…W-26) | G-07 golden scenario | P6 | DESIGNED |
| REQ-OWN-06 | Separate fiat currencies from digital assets | D-04 | DA §1; TD-035; COA 1400 | Type tests (no `Money` ↔ `AssetQuantity` mixing); AC exclusion test | P1/P6 | DESIGNED |
| REQ-OWN-07 | Appropriate decimal precision per asset | D-04 | DA §2 | TST §2.5: 10,000 ETH (10²² wei) round-trips exactly; sub-satoshi BTC input rejected | P1/P6 | DESIGNED |
| REQ-OWN-08 | Historical and current valuation | D-04 | DA §3; TD-036 | Valuation at date d uses price ≤ d; current uses latest; staleness flag test | P6/P7 | DESIGNED |
| REQ-OWN-09 | Edit = tap Edit, change, Save | D-06 | UX §4; WF W-20 | UI tests per edit case (UX-07); step count = 2 taps + change | P4–P6 | DESIGNED |
| REQ-OWN-10 | System performs reversals and the audit trail internally | D-06 | WF W-20; INV-13…15; TD-039 | G-06, G-08 (edit cascade); audit-row assertions | P2/P4 | DESIGNED |
| REQ-OWN-11 | No accounting details shown to the normal user | D-06 | UX U1, §8 glossary; TD-040 | UI test: no Dr/Cr/codes in default mode (UX-02) | P4 | DESIGNED |
| REQ-OWN-12 | minSdk 36, compileSdk 37, targetSdk 37 | D-08 | ARCH §4; TD-034 | Build check: manifest values; CI emulators API 36/37 | P1 | DESIGNED |
| REQ-OWN-13 | Verify security-library compatibility before adopting the SDK levels | D-08 | `00_…` §5 | TEST_REPORT E-14…E-17 | P0 | DONE (one non-blocking residual: Room route spike, D-18, P3) |
| REQ-OWN-14 | Usability is a top engineering priority: modern interactive Dark Premium, considered animation, fast navigation, minimum steps, customizable dashboard, "smart financial center" feel | UX | UX (whole doc) | Decomposed into REQ-UX-01…10 | P1–P10 | DESIGNED |
| REQ-OWN-15 | Compare the master prompt with Phase 0 and update gaps/conflicts | #6 | §0 of this file; `docs/spec/README.md` | — | P0 | DONE (no gaps; 1 conflict fixed; Q-09 raised) |
| REQ-OWN-16 | No code in this revision; Phase 1 only after the owner approves the revised Phase 0 | — | PROJECT_STATUS gate | Repository contains no source code | P0 | In force |

## 12. UX requirements (REQ-UX, from `12_UX_INTERACTION_DESIGN.md` §9)

| REQ ID | Requirement | Design reference | Planned verification | Phase | Status |
|---|---|---|---|---|---|
| REQ-UX-01 | Minimum-step targets (expense: 2 taps + digits; work shift: 3 taps; edit: 2 taps + change) | UX §2 | Step-count UI tests + usability sessions | P4–P6 | DESIGNED |
| REQ-UX-02 | Accounting details hidden by default; Advanced view toggle | UX U1; D-15 | UI test: no Dr/Cr/codes in default mode | P4 | DESIGNED |
| REQ-UX-03 | Performance budgets (cold start ≤ 600 ms, unlock→dashboard ≤ 700 ms, tab ≤ 100 ms, Quick Add ≤ 150 ms, 120 fps < 1% jank) | UX §6 | Macrobenchmark on S25 Ultra (authoritative) + CI (indicative) | P1, P4, P10 | DESIGNED |
| REQ-UX-04 | Usability protocol, SUS ≥ 80 | UX §7 | Recorded sessions | P4, P5, P7, P10 | DESIGNED |
| REQ-UX-05 | Customizable dashboard: reorder, resize, add/remove, presets | UX §3.2 | UI tests (persist across restart and restore) | P4/P7 | DESIGNED |
| REQ-UX-06 | Motion system with reduce-motion support | UX §5 | Screenshot/animation tests at animator scale 0 and 1 | P1 | DESIGNED |
| REQ-UX-07 | Seamless edit | UX §4 | UI tests per edit case; audit-log assertions | P4–P6 | DESIGNED |
| REQ-UX-08 | Undo for reversible actions instead of confirmation dialogs | UX U3 | UI tests | P4 | DESIGNED |
| REQ-UX-09 | Smart defaults deterministic and explainable | UX §3.1 | Unit tests of the frequency model; long-press "why" UI test | P4 | DESIGNED |
| REQ-UX-10 | Global search ≤ 100 ms on 50k rows | UX §3.3 | Benchmark test | P7 | DESIGNED |

## Summary

| Area | Requirements | DESIGNED | DONE | PENDING/BLOCKED | Standing rule | IMPLEMENTED | VERIFIED |
|---|---|---|---|---|---|---|---|
| Product configuration | 11 | 11 | 0 | 0 | 0 | 0 | 0 |
| Accounting | 15 | 15 | 0 | 0 | 0 | 0 | 0 |
| Precision | 7 | 7 | 0 | 0 | 0 | 0 | 0 |
| Security | 12 | 12 | 0 | 0 | 0 | 0 | 0 |
| Drive/backup | 18 | 18 | 0 | 0 | 0 | 0 | 0 |
| Navigation/UI | 6 | 6 | 0 | 0 | 0 | 0 | 0 |
| Financial position | 5 | 5 | 0 | 0 | 0 | 0 | 0 |
| Intelligence | 6 | 6 | 0 | 0 | 0 | 0 | 0 |
| Governance | 6 | 1 | 2 | 2 | 1 | — | — |
| Delivery | 9 | 8 | 0 | 0 | 1 | 0 | 0 |
| Owner decisions (REQ-OWN) | 16 | 11 | 3 | 1 | 1 | 0 | 0 |
| UX (REQ-UX) | 10 | 10 | 0 | 0 | 0 | 0 | 0 |
| **Total** | **121** | **110** | **5** | **3** | **3** | **0** | **0** |

Check: 110 + 5 + 3 + 3 = 121. The standing rules (GOV-06, DEL-09, OWN-16) are "in force" and are not counted as DESIGNED. Rows marked *(Rev 1)*: 23.
