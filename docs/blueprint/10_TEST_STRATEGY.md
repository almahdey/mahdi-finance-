# 10 — Test Strategy

Goal: every requirement in `REQUIREMENTS_TRACEABILITY.md` has at least one automated test or, where automation is impossible (e.g. real fingerprint hardware), a scripted manual test with recorded evidence. Results go to `TEST_REPORT.md`. A requirement is never marked verified without a passing, referenced test run.

## 1. Test pyramid and where each layer runs

| Layer | Tooling | Runs in | Scope |
|---|---|---|---|
| L1 Pure unit | JUnit 5 + Kotest assertions | **This container** (JVM) and CI | `:core:money`, `:core:ledger`, `:core:reporting`, `:core:backup-format` |
| L2 Property-based | Kotest property testing | Container + CI | Ledger invariants over random operation sequences |
| L3 Golden scenarios | JUnit 5, hand-computed expected statements | Container + CI | End-to-end accounting stories (doc 04 examples are tests) |
| L4 DB (JVM) | Room with the bundled SQLite driver, or Robolectric | CI | DAOs, triggers, migrations, cache rebuild consistency |
| L5 Instrumented | AndroidX Test on emulator (GitHub Actions, KVM) | CI | SQLCipher encryption, Keystore, lock lifecycle, restore swap |
| L6 UI | Compose UI tests + Roborazzi screenshots (EN-LTR, AR-RTL, font 1.0/1.3) | CI | Quick Add flows, dashboard, navigation, hide balances |
| L7 Drive client | MockWebServer | CI | Upload/verify/list/delete, errors 401/403/5xx, resumable resume |
| L8 Manual device | Scripted checklist with screenshots/video | Product owner's phone(s) | Biometric hardware, real Drive consent, install/upgrade, OEM behaviour |
| L9 Static | Detekt (Float/Double ban, logging ban), Lint (no `AVG/total` on money, no destructive migration), dependency-guard, Gradle dependency verification | Container + CI | Architectural rules |

**Environment constraint (verified 2026-12-13):** this container has no Android SDK (blocked host `dl.google.com`) and no `/dev/kvm`. L1–L3 and L9-JVM run here; L4–L7 run in GitHub Actions; L8 needs the product owner's device.

## 2. Accounting tests (critical)

### 2.1 Workflow unit tests

One test class per workflow W-01 … W-20 asserting:

- exact lines (account, side, amount, currency, book amount);
- balance (INV-01, INV-02);
- rejection cases.

Examples of required rejection tests:

| Test | Expectation |
|---|---|
| Transfer touching an income/expense account (other than a fee) | `IllegalAccountForKind` |
| Wage income for employer with an open receivable (no override) | `PossibleDoubleRecognition` |
| Advance receipt with an income account | `IllegalAccountForKind` |
| Unbalanced draft | `Unbalanced` (engine) **and** `LEDGER_UNBALANCED` (DB trigger, bypassing the engine) |
| Update/delete of a posted line via raw SQL | `LEDGER_IMMUTABLE` |
| Planned work session | No journal rows exist |
| Overpayment without a classification | Rejected; never auto-income |
| Amount with more decimals than the currency exponent | Validation error, not rounding |

### 2.2 Property-based invariants

Generator: random sequences of 1–500 operations drawn from all Quick Add types, with random currencies (exponents 0/2/3), rates, dates, partial settlements, reversals and investment lots. After every sequence:

- INV-01…INV-12 hold, plus INV-ADV.
- Net worth change from any ADVANCE_RECEIPT = 0.
- Σ (income − expense) over all time = Book NW − Opening Balance Equity.
- Cash-flow net = Δ cash-class balances.
- Rebuilt balance cache = incremental cache; rebuilt lots = stored lots.
- No `Long` overflow within realistic bounds (amounts ≤ 10¹⁴ minor units).

### 2.3 Golden scenarios

Each is a script plus hand-computed expected statements, reviewed by the product owner:

| ID | Story |
|---|---|
| G-01 | The April Employer A month from doc 04 (advance → 5 sessions → net payment). Expected income statement, cash flow, bridge values. |
| G-02 | The Fund F investment story (2 buys, FIFO sale, dividend, valuation). Expected realized 36,440, unrealized 10,940; AVG variant 31,175. |
| G-03 | Multi-currency household: IQD salary, USD savings, money-changer exchanges, a USD expense, rate changes → book vs market NW with unrealized FX. |
| G-04 | Debts: borrow, installments with interest, lend, partial collection, write-off. |
| G-05 | Available Cash example from doc 05 (= 900,000) and Forecast scenarios. |
| G-06 | Corrections: void and edit of a paid work session with payment reallocation. |

## 3. Precision tests

- Conversion rounding HALF_EVEN table tests (…5 boundaries) for exponents 0, 2, 3.
- Largest-remainder split: parts always sum to the whole (property test).
- Parsing in both digit systems and both decimal separators.
- Static: a build fails if `Float`/`Double` appear in money modules (test the rule with a fixture).
- Historical rate freeze: changing today's rate leaves all past `book_amount` values and past reports identical.

## 4. Security tests

| ID | Test | Layer |
|---|---|---|
| TSEC-01 | DB file contains no known plaintext marker (insert a unique string, grep the raw file) | L5 |
| TSEC-02 | Opening the DB with a wrong key fails; with no key fails | L5 |
| TSEC-03 | Wrong PIN → GCM failure → attempt counter increments; backoff schedule exact; survives process kill | L5 |
| TSEC-04 | Locked state: no DB handle; repositories throw `Locked`; ViewModels cleared | L5/L6 |
| TSEC-05 | Auto-lock timer options respected (fake clock) | L1 (LockManager is pure) + L5 |
| TSEC-06 | FLAG_SECURE set by default; setting toggles behave | L5 |
| TSEC-07 | `allowBackup=false`, no exported components (manifest test) | L4 |
| TSEC-08 | Biometric key invalidation path (enrollment change simulated via a Keystore test double) + manual on device | L5 + L8 |
| TSEC-09 | Release build contains no `Log` calls (bytecode check) | CI |
| TSEC-10 | Argon2id known-answer vector; parameter calibration bounds | L5 |
| TSEC-11 | PIN change re-wraps the DEK; the old PIN no longer works; data intact | L5 |
| TSEC-12 | DB key rotation (`rekey`) preserves data | L5 |

## 5. Backup and restore tests

| ID | Test |
|---|---|
| TBK-01 | Round trip: backup → restore on a clean install → identical table contents (hash per table) and INV checks pass |
| TBK-02 | Tamper: flip one byte in each region (header, manifest, payload, final chunk) → rejected; live data untouched |
| TBK-03 | Truncation and chunk reordering → rejected |
| TBK-04 | Wrong Recovery Key → clean failure |
| TBK-05 | Conflict cases C0–C4 produce the correct UI path; C2/C4 require typed confirmation |
| TBK-06 | Fault injection: kill the process at each restore step → on restart, live DB is intact (or the restored DB is complete), never partial |
| TBK-07 | Older schema archive restores through migrations |
| TBK-08 | Upload verification: checksum mismatch → remote deleted, retried, not marked verified |
| TBK-09 | Retention never prunes before a new verified upload; never prunes another install's archives silently |
| TBK-10 | Drive disconnected / no network → app fully functional; outbox keeps archives |
| TBK-11 | Scheduled backup: due at session end → archive created → worker uploads with the app closed |
| TBK-12 | Archive contains no plaintext financial strings (grep test on the archive) |

## 6. UI, localization and accessibility tests

- Screenshot suite: every M-priority screen × {EN-LTR, AR-RTL} × {font 1.0, 1.3} × {balances visible, hidden}.
- Language switch mid-flow preserves a Quick Add draft and the lock state.
- Arabic-Indic digits setting changes all formatted numbers, including charts.
- Mixed-direction amount rendering (negative USD inside Arabic sentence) — golden screenshots.
- Dashboard shows only DB-derived values: a test boots with an empty DB and asserts empty states (no numbers); a seeded DB asserts each card equals the `:core:reporting` result.
- Forecast never rendered in an actual-metric component (compile-time types + a UI test).
- Accessibility: TalkBack content descriptions on amounts, touch targets ≥ 48 dp, contrast check of theme tokens (unit test computing WCAG ratios).

## 7. Release verification (§10 "verify APK build and installation")

1. CI builds a **signed release APK** (`assembleRelease`) and prints the `apksigner verify --print-certs` output.
2. CI installs that exact APK on an emulator (API 26 and API 36 images): `adb install`, launch, onboarding smoke test, create entry, lock/unlock, backup to file, restore.
3. Product owner installs the same artifact (SHA-256 recorded in TEST_REPORT.md) on a physical device and completes checklist L8 (biometric, Drive connect, scheduled backup, restore on a second device or after clearing data).
4. Only after 1–3 pass with evidence is the release marked "verified" in PROJECT_STATUS.md.

## 8. CI pipeline (GitHub Actions — decision D-11)

```
on: push / pull_request
jobs:
  jvm-tests:        ./gradlew :core:*:test detekt                      (fast, ~3–5 min)
  android-build:    setup-java 21 → Android SDK on runner → assembleDebug lint testDebugUnitTest
  instrumented:     reactivecircus/android-emulator-runner (API 26, 36) → connectedDebugAndroidTest
  screenshots:      Roborazzi verify (EN/AR)
  release (tags):   assembleRelease (signing via secrets) → apksigner verify → emulator install smoke → upload APK + SHA-256 as artifact
```

## 9. Traceability conventions

- Requirement IDs: `REQ-<area>-<nn>` (see the matrix).
- Test names include the requirement ID: `fun REQ_ACC_04_advance_receipt_never_income()`.
- A Gradle task `traceabilityReport` scans test reports for REQ IDs and regenerates the "Test status" column of the matrix. Any REQ ID without a passing test is shown as **NOT VERIFIED**.
