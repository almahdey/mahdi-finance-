# REQUIREMENTS_TRACEABILITY.md

Source: `docs/spec/ADDENDUM_v1.0.md` (section numbers in the "§" column). The master prompt is missing; its requirements will be added when it is supplied.

**Status legend**

| Status | Meaning |
|---|---|
| DESIGNED | Covered by the Phase 0 blueprint; no code yet |
| IMPLEMENTED | Code exists; tests not yet passing in CI |
| VERIFIED | Referenced tests pass in a recorded CI run / device checklist (see TEST_REPORT.md) |
| DONE | Documentation-only requirement satisfied, with the file as evidence |
| PENDING | Awaiting a product-owner action |
| BLOCKED | Cannot proceed; reason stated |

> As of 2026-12-13 (Phase 0) **no product requirement is IMPLEMENTED or VERIFIED.** No application code exists yet.

Abbreviations for design references: `ARCH`=01, `ERD`=02, `COA`=03, `WF`=04, `POS`=05, `UI`=06, `SEC`=07, `BK`=08, `INT`=09, `TST`=10, `PLAN`=11 (files in `docs/blueprint/`).

## 1. Product configuration (§1)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-PLT-01 | Native Android APK | 1, 10 | ARCH §4 | `:app` Kotlin/Compose | TST §7 release verification | P1/P10 | DESIGNED |
| REQ-UI-01 | Dark premium: charcoal/graphite backgrounds, restrained gold accents, wealth-management identity | 1 | UI §3.1 | `:core:designsystem` theme tokens | Contrast unit test; screenshot suite | P1 | DESIGNED |
| REQ-UI-02 | Clear financial typography | 1 | UI §3.2 | Plex Sans Arabic/Plex Sans, tabular figures | Screenshot suite (EN/AR, font 1.0/1.3) | P1 | DESIGNED |
| REQ-UI-03 | Interactive financial charts | 1 | UI §3.3 | Vico wrappers (tooltips, zoom, drill-down, table view) | Compose UI tests on chart interactions | P7 | DESIGNED |
| REQ-UI-04 | Minimal visual clutter | 1 | UI §3.1 gold rule, configurable cards | Design review checklist | Owner review at P4/P7 gates (manual) | P4 | DESIGNED |
| REQ-I18N-01 | Arabic and English | 1 | ARCH §6, UI §3.4 | `strings.xml` (ar, en); bilingual seeded names | Lint: missing translations = error; screenshot suite | P1 | DESIGNED |
| REQ-I18N-02 | Complete RTL/LTR support | 1 | UI §3.4 | Compose layout direction, bidi isolates, mirrored icons | Screenshot suite AR-RTL; mixed-direction amount goldens | P1+ | DESIGNED |
| REQ-I18N-03 | Runtime language switching without losing data | 1 | ARCH §6, UI §3.4 | `AppCompatDelegate.setApplicationLocales` | UI test: switch mid-Quick-Add preserves draft and DB | P1/P4 | DESIGNED |
| REQ-STO-01 | Local-first | 1 | ARCH P8 | SQLCipher local DB | TBK-10 (no network → full function) | P3 | DESIGNED |
| REQ-STO-02 | Full offline functionality for core features | 1 | ARCH P8 | No network deps outside `:core:drive`/`:core:ai` | Lint rule; airplane-mode UI suite | P3+ | DESIGNED |
| REQ-STO-03 | Optional Google Drive integration | 1, 5 | BK §4 | `:core:drive` | TBK-10 | P8 | DESIGNED |

## 2. Accounting (§2)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-ACC-01 | Accrual double-entry with separate cash-flow reporting | 2 | WF §0, WF cash-flow rules | `:core:ledger` PostingEngine; `:core:reporting` CashFlowClassifier | INV-11 property test; G-01 cash-flow statement | P2 | DESIGNED |
| REQ-ACC-02 | Work performed, unpaid: Dr Employment Receivable / Cr Wage Income | 2 | WF W-04 | `RecordWorkSession` + template | W-04 unit test; INV-06 | P2/P5 | DESIGNED |
| REQ-ACC-03 | Employer pays: Dr Cash/Bank / Cr Employment Receivable | 2 | WF W-05 | `SettleWages` + settlement rows | W-05 unit test; G-01 | P2/P5 | DESIGNED |
| REQ-ACC-04 | Income not recognized twice | 2 | WF W-02 guard, W-05 | Double-count guard in PostingEngine | Rejection test `PossibleDoubleRecognition`; INV-06 | P2 | DESIGNED |
| REQ-ACC-05 | Expected income creates no earned income and no available cash | 2 | WF W-04 states, W-18; POS §2 | PLANNED sessions/occurrences never post; AC excludes inflows | INV-07; AC property test; G-05 | P2 | DESIGNED |
| REQ-ACC-06 | Advance received: Dr Cash / Cr Income Advance Liability | 2 | WF W-06 | `ReceiveAdvance` | W-06 unit test; INV-ADV | P2/P5 | DESIGNED |
| REQ-ACC-07 | Earned wages received: Dr Cash / Cr Employment Receivable (incl. net-of-advance case) | 2 | WF W-05, W-07 | `SettleWages` with optional offset | W-07 unit test; G-01 | P2/P5 | DESIGNED |
| REQ-ACC-08 | Advance repaid: Dr Advance Liability / Cr Cash | 2 | WF W-08 | `RepayAdvance` | W-08 unit test | P2/P5 | DESIGNED |
| REQ-ACC-09 | Separate Income Advance Bridge interface | 2 | WF bridge calc; UI S-57 | `AdvanceBridgeCalculator`, screen S-57 | Bridge calc unit tests; UI test S-57 | P5 | DESIGNED |
| REQ-ACC-10 | Advance never earned income, never duplicated in net worth | 2 | WF W-06, POS §1 | Posting matrix; NW calculator | INV-ADV property test; G-01 | P2 | DESIGNED |
| REQ-ACC-11 | Investment purchase: Dr Investment / Cr Cash | 2 | WF W-09 | `BuyInvestment` + lot creation | W-09 unit test; INV-09 | P2/P6 | DESIGNED |
| REQ-ACC-12 | Sale removes carrying value; realized gain/loss recognized separately | 2 | WF W-10 | Lot matcher FIFO/AVG; `SellInvestment` | INV-10; G-02 (36,440 / 31,175) | P2/P6 | DESIGNED |
| REQ-ACC-13 | Unrealized valuation distinct from cash returns and realized gains | 2 | WF W-11, W-12; ARCH P5 | Valuation in `:core:reporting`, never posted | Test: valuation changes create no journal rows; S-25 three-column test; INV-12 | P2/P6 | DESIGNED |
| REQ-ACC-14 | Transfers between owned accounts create no income/expense | 2 | WF W-13; COA §5 | Posting matrix | INV-05; rejection test | P2 | DESIGNED |
| REQ-ACC-15 | Every journal entry balances | 2 | WF INV-01; ERD §4.2 trigger T1 | Engine validation + DB trigger | INV-01 property test; raw-SQL trigger test | P2/P3 | DESIGNED |

## 3. Precision and currency (§3)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-PRC-01 | No Float/Double for money | 3 | POS §5; ARCH P4 | Detekt rule + CI grep | Rule fixture test; CI static gate | P1 | DESIGNED |
| REQ-PRC-02 | Decimal or integer minor units with currency precision | 3 | POS §5; ERD | `Money(Long, Currency)` | `:core:money` unit tests | P1 | DESIGNED |
| REQ-PRC-03 | Different currency decimal conventions | 3 | COA §3; POS §5 | `currency.exponent` 0–4 | Property tests with exponents 0/2/3 | P1/P2 | DESIGNED |
| REQ-PRC-04 | Store historical exchange rates | 3 | POS §6; ERD `fx_rate` | Append-only `fx_rate` | DAO test: no overwrite; lookup ≤ date | P3/P6 | DESIGNED |
| REQ-PRC-05 | No recalculation of historical values with today's rate | 3 | POS §6; WF W-20 | Frozen `book_amount_minor`; reversals copy book amounts | Rate-freeze test (TST §3) | P2 | DESIGNED |
| REQ-PRC-06 | Preserve original currency and applied rate | 3 | ERD `journal_line` | `amount_minor`, `currency_code`, `rate`, `fx_rate_id` | Entry-detail UI test; round-trip DAO test | P2/P3 | DESIGNED |
| REQ-PRC-07 | User-defined base currency | 3 | COA §4 | Book currency at onboarding; reporting currency switch; guarded book-currency change | Re-translation test uses historical rates; missing-rate block test | P4/P6 | DESIGNED |

## 4. Security (§1, §4)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-SEC-01 | Biometric authentication via BiometricPrompt | 1, 4 | SEC §1, §2.2 | `BiometricUnlock` with CryptoObject + K_bio | TSEC-08; manual device check | P3 | DESIGNED |
| REQ-SEC-02 | Independent application PIN | 1, 4 | SEC §2 | `PinManager`, custom keypad | TSEC-03, TSEC-11 | P3 | DESIGNED |
| REQ-SEC-03 | PIN never stored in plaintext | 4 | SEC §2.2 | Only salt/params + wrapped DEK stored | Storage inspection test (no PIN bytes in app files) | P3 | DESIGNED |
| REQ-SEC-04 | Secure password hashing: salt + work factor | 4 | SEC §5 | Argon2id (argon2kt), calibrated | TSEC-10 | P3 | DESIGNED |
| REQ-SEC-05 | Local DB encrypted with SQLCipher + Room | 1, 4 | SEC §1; ERD | `net.zetetic:sqlcipher-android` + Room | TSEC-01, TSEC-02 | P3 | DESIGNED |
| REQ-SEC-06 | Encryption keys protected by Android Keystore | 1, 4 | SEC §1 | K_dev, K_bio in Keystore | Keystore integration tests; TSEC-02 | P3 | DESIGNED |
| REQ-SEC-07 | Backups use a separate backup key | 4 | SEC §1; BK §2 | Recovery Key → BMK → per-archive key | TBK-04; key-separation test (DEK ≠ archive key) | P8 | DESIGNED |
| REQ-SEC-08 | Biometric not treated as encryption | 4 | SEC §6 | Biometric unlock requires TEE-released key to decrypt DEK | Test: callback success without CryptoObject cannot open DB | P3 | DESIGNED |
| REQ-SEC-09 | PIN gate not the sole protection of contents | 4 | SEC §1, §6 | DB key wrapped; locked state = no key in memory | TSEC-04; TSEC-01 | P3 | DESIGNED |
| REQ-SEC-10 | Configurable automatic locking | 1, 4 | SEC §2.3 | `LockManager` timeouts | TSEC-05 | P3 | DESIGNED |
| REQ-SEC-11 | Sensitive content hidden in recent-app previews | 4 | SEC §3 | FLAG_SECURE / `setRecentsScreenshotEnabled(false)` | TSEC-06 | P3 | DESIGNED |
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
| REQ-DRV-08 | Backup metadata | 5 | BK §2 header/manifest; `backup_record` | Header, encrypted manifest, appProperties | Format tests; metadata-has-no-financial-data test | P8 | DESIGNED |
| REQ-DRV-09 | Version history | 5 | BK §4 | List + retention | TBK-09; UI test S-70 | P8 | DESIGNED |
| REQ-DRV-10 | Restore preview | 5 | BK §5.1 | Manifest decrypt → S-71 | UI test S-71 | P8 | DESIGNED |
| REQ-DRV-11 | Restore confirmation | 5 | BK §5.2 | S-72 typed confirmation for C2/C4 | TBK-05 | P8 | DESIGNED |
| REQ-DRV-12 | Conflict detection | 5 | BK §5.2 | lineage/install/generation compare | TBK-05 | P8 | DESIGNED |
| REQ-DRV-13 | Safe restoration | 5 | BK §5.3 | Staging, snapshot, atomic swap | TBK-06 | P8 | DESIGNED |
| REQ-DRV-14 | Integrity checks | 5 | BK §8 | GCM, checksums, PRAGMA checks, ledger checks | TBK-02, TBK-03 | P8 | DESIGNED |
| REQ-DRV-15 | Manual export to user-accessible Drive files | 5 | BK §6 (D-07) | SAF export | UI test; device check selecting Drive | P8 | DESIGNED |
| REQ-DRV-16 | Never overwrite a newer local DB silently | 5 | BK §5.2 case C2 | Typed confirmation + snapshot | TBK-05 | P8 | DESIGNED |
| REQ-DRV-17 | Never delete local records when backup/restore fails | 5 | BK §5.3 | Copy-only steps before swap | TBK-02, TBK-06 | P8 | DESIGNED |
| REQ-DRV-18 | Document backup-key recovery and loss scenarios | 5 | BK §7 (K1–K10) | User doc "Backup & Recovery" (AR/EN) | Doc review at P10 | P0/P10 | DESIGNED (scenarios documented in BK §7; user-facing doc pending P10) |

## 6. Navigation and UI (§6)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-NAV-01 | Five primary destinations: Dashboard, Analytics, Quick Add, Financial Calendar, More | 6 | UI §1 | Bottom navigation | UI test: 5 items, order, RTL mirroring | P1 | DESIGNED |
| REQ-NAV-02 | Quick Add: Income, Expense, Transfer, Work session, Debt, Investment, Income advance | 6 | UI S-30…S-37 | Quick Add hub + 7 forms | One UI test per type posting a valid entry | P4–P6 | DESIGNED |
| REQ-NAV-03 | All major modules accessible through navigation | 6 | UI §1 map | More menu + deep links | UI test: each module reachable ≤ 2 taps from a tab | P4 | DESIGNED |
| REQ-NAV-04 | Dashboard shows actual DB-derived data | 6 | UI §2.1 | Cards bound to `:core:reporting` | Empty-DB test; dashboard-equals-reporting test; no sample data in release (Gradle check) | P4 | DESIGNED |
| REQ-NAV-05 | Hide balances | 6 | UI §2.1 | App-wide mask | UI/screenshot tests with mask on | P4 | DESIGNED |
| REQ-NAV-06 | Configure dashboard cards | 6 | UI S-11 | `dashboard_card` table | UI test: hide/reorder persists | P4 | DESIGNED |

## 7. Financial position (§7)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-POS-01 | Net Worth = Total Assets − Total Liabilities | 7 | POS §1 | `NetWorthCalculator` (book + market) | INV-04, INV-12; G-03 | P2 | DESIGNED |
| REQ-POS-02 | Available Cash with explicit calculation rules | 7 | POS §2 | `AvailableCashCalculator` | G-05 (= 900,000); property test: no inflows counted | P2 | DESIGNED |
| REQ-POS-03 | Restricted/allocated funds, not assets/liabilities | 7 | POS §3; WF W-19 | `allocation` table, no journal | INV-08 | P2/P7 | DESIGNED |
| REQ-POS-04 | Forecast is scenario-based, never presented as actual | 7 | POS §4; ARCH P6 | `ForecastCash` type, dashed/labelled UI | Type-level separation; UI test "forecast never in actual slot" | P2/P7 | DESIGNED |
| REQ-POS-05 | The metrics are displayed separately, never combined | 7 | POS intro | Separate types and cards | Compile-time (no combining API); UI test | P4 | DESIGNED |

## 8. Financial intelligence (§8)

| REQ ID | Requirement | § | Design reference | Planned implementation | Planned verification | Phase | Status |
|---|---|---|---|---|---|---|---|
| REQ-INT-01 | Calculation engine independent of AI | 8 | ARCH P1; INT | Pure-Kotlin modules; dependency-guard | Dependency-guard CI check | P1/P2 | DESIGNED |
| REQ-INT-02 | AI must not invent data, balances, prices or history | 8 | INT §2 | Closed snapshot + strict schema + figure validation | Rejection tests for unverifiable figures | P9 | DESIGNED |
| REQ-INT-03 | Recommendations cite source records or explicit assumptions | 8 | INT §1 | `Insight.sources` non-empty (enforced) | Construction test; UI drill-down test | P7 | DESIGNED |
| REQ-INT-04 | AI actions need user confirmation before modifying data | 8 | INT §2 | `suggestion` → confirm → PostingService | Test: no journal change without confirm | P9 | DESIGNED |
| REQ-INT-05 | Deterministic local reports without external API | 8 | INT §1; ARCH P8 | `:core:reporting` offline | Airplane-mode report tests | P7 | DESIGNED |
| REQ-INT-06 | External AI optional, off by default, documented in privacy settings | 8 | INT §2; UI S-90 | `ai_enabled=false` default; S-90 text | Default-off test; privacy screen review | P9 | DESIGNED |

## 9. Governance (§9)

| REQ ID | Requirement | § | Evidence / plan | Status |
|---|---|---|---|---|
| REQ-GOV-01 | Use the approved project phases | 9 | Master prompt missing; phases proposed in PLAN §1 | **BLOCKED** — needs the master prompt or owner approval of the proposed phases |
| REQ-GOV-02 | Phase 0 deliverables before implementation | 9 | `docs/blueprint/00`–`11` | DONE (pending approval) |
| REQ-GOV-03 | Owner approves Phase 0 before implementation | 9 | PROJECT_STATUS.md gate | **PENDING** |
| REQ-GOV-04 | Maintain PROJECT_STATUS, TECHNICAL_DECISIONS, TEST_REPORT, REQUIREMENTS_TRACEABILITY | 9 | Files at repo root | DONE (initial versions) |
| REQ-GOV-05 | Every requirement mapped to implementation and verification test | 9 | This matrix; `traceabilityReport` task planned (TST §9) | DESIGNED |
| REQ-GOV-06 | No completion claims without verified implementation and tests | 9 | Status legend + TEST_REPORT rules | In force |

## 10. Final delivery (§10)

| REQ ID | Requirement | § | Planned deliverable | Phase | Status |
|---|---|---|---|---|---|
| REQ-DEL-01 | Genuinely installable APK | 10 | Signed release APK from CI | P10 | DESIGNED |
| REQ-DEL-02 | Source code | 10 | This repository | P1–P10 | DESIGNED |
| REQ-DEL-03 | Release instructions | 10 | `docs/release/RELEASE.md` | P10 | DESIGNED |
| REQ-DEL-04 | Database documentation | 10 | `docs/database/` (generated from Room schema + ERD) | P3/P10 | DESIGNED |
| REQ-DEL-05 | User documentation (AR/EN) | 10 | `docs/user/` | P10 | DESIGNED |
| REQ-DEL-06 | Test results | 10 | `TEST_REPORT.md` + CI artifacts | every phase | DESIGNED |
| REQ-DEL-07 | Backup restoration instructions | 10 | `docs/user/backup-restore.{ar,en}.md` | P8/P10 | DESIGNED |
| REQ-DEL-08 | Verify APK build and installation | 10 | TST §7 (CI emulator + owner device) | P10 | DESIGNED |
| REQ-DEL-09 | No fabricated completion reports | 10 | GOV-06 rules | all | In force |

## Summary

| Area | Requirements | DESIGNED | DONE | PENDING/BLOCKED | IMPLEMENTED | VERIFIED |
|---|---|---|---|---|---|---|
| Product configuration | 11 | 11 | 0 | 0 | 0 | 0 |
| Accounting | 15 | 15 | 0 | 0 | 0 | 0 |
| Precision | 7 | 7 | 0 | 0 | 0 | 0 |
| Security | 12 | 12 | 0 | 0 | 0 | 0 |
| Drive/backup | 18 | 18 | 0 | 0 | 0 | 0 |
| Navigation/UI | 6 | 6 | 0 | 0 | 0 | 0 |
| Financial position | 5 | 5 | 0 | 0 | 0 | 0 |
| Intelligence | 6 | 6 | 0 | 0 | 0 | 0 |
| Governance | 6 | 1 | 2 | 2 | — | — |
| Delivery | 9 | 8 | 0 | 0 | 0 | 0 |
| **Total** | **95** | **89** | **2** | **2** | **0** | **0** |

Governance GOV-06 and Delivery DEL-09 are standing rules ("in force") and are not counted as DESIGNED. They account for the remaining 2 of the 95.
