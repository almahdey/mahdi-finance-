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
| L8 Manual device | Scripted checklist with screenshots/video | **Owner's Galaxy S25 Ultra, Android 17** (reference device) | Biometric hardware (fingerprint Class 3, face not), StrongBox, real Drive consent, Block Store spike, install/upgrade, performance budgets |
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

Generator: random sequences of 1–500 operations drawn from all Quick Add types, with random currencies (exponents 0/2; *Rev 3*: IQD 0), rates, dates, partial settlements, reversals and investment lots. *(Rev 1)* Also: seamless edits and deletes of earlier transactions (D-06), digital-asset buys, sells, swaps and fee transfers (decimals 8/18). After every sequence:

- INV-01…INV-15 hold, plus INV-ADV.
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
| G-06 | Seamless edit: edit and delete of a paid work session (automatic settlement re-linking, overpayment question), plus undo. Expected statements identical to "as if entered correctly the first time" (INV-13). |
| G-07 | Digital assets (`13_…` §4): buy BTC, sell (gain 20,034), swap to ETH (gain 10,672), own-wallet transfer with network fee (fee gain 107; *Rev 3*), valuation of the W-21…W-24 holdings (BTC −34,483, ETH +11,000); then, asserted separately, ETH reward (income 1,965) and USDT receivable settlement (FX gain 5,000). |
| G-08 | Edit cascade: edit the first BTC purchase price after the later sale and swap → realized gains of both re-computed automatically; INV-09/10/15 hold. |
| G-09 | *(Rev 2)* FX weighted-average story (`05_…` §6a, E1–E7): realized FX +18,500 (loss 4,000; gains 12,000 and 10,500); same-currency transfer 393,000 with no FX; unrealized at 1,340 of Cash +21,000 and Bank +9,000 (not posted); USD Cash ends at 0 USD and 0 IQD. |

## 2.4 Seamless edit tests (D-06)

| Test | Expectation |
|---|---|
| Edit every user field of every transaction type (amount, date, account, category, currency, rate, type change) | One `txn_version` added; mirror + new entry posted; INV-13/14 hold |
| Delete + Undo | Net effect zero; history has 3 versions; reports equal the original |
| Edit causing an impossible later disposal | Save blocked with a plain-language message; no DB change |
| Crash injected between mirror and new entry | Transaction rolled back; no partial state |
| Default UI | No Dr/Cr, codes or correction entries visible (UI test scans the semantics tree) |

## 2.5 Digital-asset tests

- Quantities at full precision: ETH 18 decimals, values above `Long` range (e.g. 10,000 ETH = 10²² wei) round-trip exactly; BTC rejects sub-satoshi input.
- `Money` and `AssetQuantity` cannot be mixed (compile-time; verified by a negative-compilation test fixture).
- Price lookup: current vs historical, staleness flags, carried-forward marking, cost fallback.
- Available Cash excludes digital assets by default; an opted-in account is counted only with a non-stale price.
- Property tests include digital-asset operations (buy/sell/swap/transfer-with-fee/receive) in the random sequences.

## 3. Precision tests

- *(Rev 3)* **Golden vectors:** `:core:money` and `:core:ledger` tests load `docs/blueprint/vectors/money_fx_v1.json` (81 vectors: rounding, parsing, rates, conversion, allocation, relief, valuation, display, overflow, FX pool sequences) and must reproduce every one exactly. CI also runs the reference oracle `tools/money_oracle/verify_money_vectors.py` (vectors + 20,000 random cross-checks).
- Conversion rounding HALF_EVEN table tests (…5 boundaries) for exponents 0 and 2.
- Largest-remainder split: parts always sum to the whole (property test).
- Parsing in both digit systems and both decimal separators.
- Static: a build fails if `Float`/`Double` appear in money modules (test the rule with a fixture).
- Historical rate freeze: changing today's rate leaves all past `book_amount` values and past reports identical.
- The precision examples P-1…P-9 of `05_…` §5.3 are table tests with exact expected dinars and cents.
- *(Rev 2)* FX reconciliation tests **TFX-01…TFX-08** (`05_…` §6a): an independent rational reference, carrying conservation, closed-position identity, trial balance, display isolation, overflow and replay determinism. They are part of the P2 exit criteria.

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
| TSEC-10 | Argon2id known-answer vectors (RFC 9106 §5.3, Argon2id); `argon2kt` and the BouncyCastle fallback must produce identical output for the same inputs (D-17); parameter calibration bounds | L5 (+ L1 for BouncyCastle on JVM) |
| TSEC-11 | PIN change re-wraps the DEK; the old PIN no longer works; data intact | L5 |
| TSEC-12 | DB key rotation (`rekey`) preserves data | L5 |

### 4a. Ledger trigger tests *(Rev 2, B-11 item 5; `02_…` §4.2)*

These are raw-SQL tests against SQLCipher (L5). The same SQL also runs on JVM SQLite (L4). The 12 cases were pre-verified in SQLite 3.53.1 (TEST_REPORT E-22).

| ID | Case | Expected |
|---|---|---|
| TDB-01 | DRAFT entry with intermediate unbalanced lines, then a line edit, all in one transaction | Allowed |
| TDB-02 | Balanced DRAFT → POSTED | Committed |
| TDB-03 | Multi-currency entry with an FX line (book balanced, currencies differ) | Posted |
| TDB-04 | Insert an entry directly as POSTED | `LEDGER_POST_VIA_DRAFT_ONLY` |
| TDB-05 | Post with book debits ≠ credits | `LEDGER_UNBALANCED`; transaction rolled back |
| TDB-06 | Post with a single line | `LEDGER_UNBALANCED` |
| TDB-07 | Single-currency entry balanced in book but not in its own currency | `LEDGER_UNBALANCED` |
| TDB-08 | Update or delete a line of a POSTED entry | Rejected |
| TDB-09 | Insert a line into a POSTED entry; move a DRAFT line into it | Rejected |
| TDB-10 | POSTED → DRAFT; delete a POSTED entry | Rejected |
| TDB-11 | Book-currency line with `amount_minor ≠ book_amount_minor` | `LEDGER_BOOK_CCY_MISMATCH` |
| TDB-12 | After every rejected case and rollback | 0 DRAFT rows; reports (POSTED-only) unchanged |

## 5. Backup and restore tests

| ID | Test |
|---|---|
| TBK-01 | Round trip: backup → restore on a clean install → identical table contents (hash per table) and INV checks pass |
| TBK-02 | Tamper: flip one byte in each region (header, manifest, payload, final chunk) → rejected; live data untouched |
| TBK-03 | Truncation and chunk reordering → rejected |
| TBK-04 | Wrong recovery secret (backup password or, if enabled, Recovery Key) → clean failure; no partial data written |
| TBK-05 | Conflict cases C0–C4 produce the correct UI path; C2/C4 require typed confirmation |
| TBK-06 | Fault injection: kill the process at each restore step → on restart, live DB is intact (or the restored DB is complete), never partial |
| TBK-07 | Older schema archive restores through migrations |
| TBK-08 | Upload verification: checksum mismatch → remote deleted, retried, not marked verified |
| TBK-09 | Retention never prunes before a new verified upload; never prunes another install's archives silently |
| TBK-10 | Drive disconnected / no network → app fully functional; outbox keeps archives |
| TBK-11 | Scheduled backup: due at session end → archive created → worker uploads with the app closed |
| TBK-12 | Archive contains no plaintext financial strings (grep test on the archive) |
| TBK-13 | Recovery slots: an archive opens with **each** enabled method independently; it fails cleanly with a wrong password or key |
| TBK-14 | *(Rev 2)* Custom-passphrase gate: rejects < 20 characters, digit-only strings and entries in the bundled common/breached list. The estimator can only reject. The UI requires the "strength not verifiable" acknowledgement |
| TBK-15 | Changing a method re-wraps retained archives on request; old secret no longer opens re-wrapped archives |
| TBK-16 | **Block Store spike (device, before any M3 code):** store/retrieve; E2EE availability flag; behaviour after (a) Google restore to a second device, (b) "set up as new", (c) Samsung Smart Switch — results decide D-03 M3 |

**P4 passphrase export/import gate (D-20, `14_…` §8).** Recovery is reported as working only after TBK-18 and TBK-19 pass and are recorded in TEST_REPORT.

| ID | Test | Layer |
|---|---|---|
| TBK-17 | Keystore independence: a pure-JVM test (`:core:backup-format`, no Android classes) decrypts a P4 archive and validates it using **only the file and the passphrase** | L1 |
| TBK-18 | Cross-device: export on a CI emulator (API 36) → copy the file → import on a **separate fresh** emulator (API 37) with no shared state. Per-table hashes, trial balance and all account balances are identical | L5 |
| TBK-19 | Clean install: on the S25 Ultra, export → uninstall (which destroys the Keystore keys) → reinstall → import → balances identical; new PIN and biometric set. Repeated on a second device if available | L8 |
| TBK-20 | Wrong passphrase: the import fails at the GCM unwrap; SHA-256 of the live DB file, the `keys/` files and the staging directory are unchanged | L5 |
| TBK-21 | Corrupt or tampered archive (one byte in header, slot, manifest, payload or final chunk; truncation): rejected **before** any swap; live DB hash unchanged | L1 + L5 |
| TBK-22 | Crash injection at each step 1–6 of `14_…` §8.5: after restart, either the old DB or the new DB is complete; the pre-restore snapshot is intact | L5 |
| TBK-23 | Generator: the vendored word list has 7,776 unique entries and its pinned SHA-256; 10⁶ generated words pass a χ² uniformity test (α = 0.001); exactly 6 words per passphrase | L1 |

## 5a. UX tests (`12_…`)

| Test | Method | Target |
|---|---|---|
| Step counts per key task (REQ-UX-01) | Compose UI tests that count interactions | Targets in `12_…` §2 |
| Performance budgets (REQ-UX-03) | *(Rev 2)* Three layers, each with its own metric: UI latency (input → frame), initialization (start/unlock → fully drawn), end-to-end (step count gate). Run under the reproducible protocol of `12_…` §6.4 on the S25 Ultra `benchmark` build (authoritative: median of 10). The CI emulator is a regression signal only | `12_…` §6.1–6.3 |
| Reduce motion (REQ-UX-06) | UI tests at animator scale 0: no transition waits, all content reachable | Pass |
| Usability sessions (REQ-UX-04) | Protocol in `12_…` §7 | Objective gate: tasks completed unassisted; step targets met. SUS and human time on task are recorded as supplementary owner feedback, with no pass/fail threshold |
| Dashboard customization (REQ-UX-05) | Reorder/resize/add/remove persists across restarts and restores | Pass |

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
2. CI checks 16 KB alignment of the packaged native libraries (`zipalign -c -P 16 4` plus an ELF LOAD-alignment script), then installs that exact APK on emulators (**API 36 and API 37** images): `adb install`, launch, onboarding smoke test, create entry, lock/unlock, backup to file, restore.
3. Product owner installs the same artifact (SHA-256 recorded in TEST_REPORT.md) on the **Galaxy S25 Ultra (Android 17)** and completes checklist L8 (biometric, Drive connect, scheduled backup, restore on a second device or after clearing data, performance budgets).
4. Only after 1–3 pass with evidence is the release marked "verified" in PROJECT_STATUS.md.

## 8. CI pipeline (GitHub Actions — decision D-11)

```
on: push / pull_request
jobs:
  jvm-tests:        ./gradlew :core:*:test detekt                      (fast, ~3–5 min)
  android-build:    setup-java 21 → Android SDK on runner → assembleDebug lint testDebugUnitTest
  instrumented:     reactivecircus/android-emulator-runner (API 36, 37) → connectedDebugAndroidTest
  benchmarks:       macrobenchmark on emulator (indicative only; authoritative runs on the S25 Ultra)
  screenshots:      Roborazzi verify (EN/AR)
  release (tags):   assembleRelease (signing via secrets) → apksigner verify → emulator install smoke → upload APK + SHA-256 as artifact
```

## 9. Traceability conventions

- Requirement IDs: `REQ-<area>-<nn>` (see the matrix).
- Test names include the requirement ID: `fun REQ_ACC_04_advance_receipt_never_income()`.
- A Gradle task `traceabilityReport` scans test reports for REQ IDs and regenerates the "Test status" column of the matrix. Any REQ ID without a passing test is shown as **NOT VERIFIED**.
