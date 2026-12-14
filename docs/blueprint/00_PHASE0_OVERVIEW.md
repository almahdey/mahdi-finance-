# MAHDI FINANCE — Phase 0 Engineering Blueprint (Overview)

| Item | Value |
|---|---|
| Phase | 0 — Blueprint (no implementation) |
| Revision | **1 (2026-12-14)** — owner decisions on D-03, D-04, D-06, D-08, UX. Change report: [PHASE0_REVISION_1.md](PHASE0_REVISION_1.md) |
| Status | **Awaiting product-owner approval of Revision 1** |
| Requirements sources | `docs/spec/ADDENDUM_v1.0.md` · `docs/spec/MASTER_PROMPT.md` (pushed 2026-12-14; **same text as the addendum** — see §6) · `docs/spec/OWNER_DECISIONS_2026-12-14.md` |

## 1. Deliverables (Addendum §9) and additions

| # | Deliverable | Document |
|---|---|---|
| 1 | System architecture | [01_SYSTEM_ARCHITECTURE.md](01_SYSTEM_ARCHITECTURE.md) |
| 2 | ER diagram | [02_DATA_MODEL_ERD.md](02_DATA_MODEL_ERD.md) |
| 3 | Chart of accounts | [03_CHART_OF_ACCOUNTS.md](03_CHART_OF_ACCOUNTS.md) |
| 4 | Accounting workflows | [04_ACCOUNTING_WORKFLOWS.md](04_ACCOUNTING_WORKFLOWS.md) |
| 4a | Financial position, precision, FX (§3, §7) | [05_FINANCIAL_POSITION_PRECISION_FX.md](05_FINANCIAL_POSITION_PRECISION_FX.md) |
| 5–6 | Navigation map, screen inventory, design system | [06_NAVIGATION_SCREENS_DESIGN.md](06_NAVIGATION_SCREENS_DESIGN.md) |
| 7 | Security architecture | [07_SECURITY_ARCHITECTURE.md](07_SECURITY_ARCHITECTURE.md) |
| 8 | Google Drive architecture | [08_BACKUP_AND_GOOGLE_DRIVE.md](08_BACKUP_AND_GOOGLE_DRIVE.md) |
| 8a | Financial intelligence rules (§8) | [09_FINANCIAL_INTELLIGENCE.md](09_FINANCIAL_INTELLIGENCE.md) |
| 9 | Test strategy | [10_TEST_STRATEGY.md](10_TEST_STRATEGY.md) |
| 10 | Development estimates, phase plan, risks | [11_PHASE_PLAN_AND_ESTIMATES.md](11_PHASE_PLAN_AND_ESTIMATES.md) |
| **new** | UX and interaction design (owner decision #5) | [12_UX_INTERACTION_DESIGN.md](12_UX_INTERACTION_DESIGN.md) |
| **new** | Fiat currencies and digital assets (D-04) | [13_CURRENCIES_AND_DIGITAL_ASSETS.md](13_CURRENCIES_AND_DIGITAL_ASSETS.md) |
| **new** | Backup recovery options and risks (D-03) | [14_BACKUP_RECOVERY_OPTIONS.md](14_BACKUP_RECOVERY_OPTIONS.md) |
| — | Governance | `/PROJECT_STATUS.md`, `/TECHNICAL_DECISIONS.md`, `/TEST_REPORT.md`, `/REQUIREMENTS_TRACEABILITY.md` |

## 2. Architecture summary (Revision 1)

- **Platform:** native Android, Kotlin, Jetpack Compose. `minSdk 36`, `compileSdk 37`, `targetSdk 37`. Reference device: Galaxy S25 Ultra on Android 17.
- **Financial core:** pure-Kotlin modules (money, ledger, reporting, backup format), independent of Android and AI.
- **Accounting basis:** accrual double-entry with a separate cash-flow report. One write path; posted entries immutable.
- **Edit (D-06):** the user just edits and saves. A `txn`/`txn_version` layer creates hidden mirror entries, replays lots and writes the audit trail internally.
- **Money and assets:**
  - `Money` = `Long` minor units for fiat (IQD 3 decimals, USD 2).
  - `AssetQuantity` = `BigInteger` atomic units for digital assets (BTC 8, ETH 18), held in a separate catalogue and account group.
  - Asset prices are timestamped, so valuation works both now and historically.
- **Security:** SQLCipher + DEK wrapped by PIN (Argon2id) and a biometric-bound Keystore key; the vault is locked when the app is locked. Backups use a separate random BMK, reachable on a new phone through **recovery methods chosen per D-03** (no mandatory Recovery Key).
- **UX as an engineering priority:**
  - command-center dashboard;
  - amount-first Quick Add (2–3 taps);
  - motion and haptics;
  - measurable performance budgets on the S25 Ultra;
  - usability gates (SUS ≥ 80).

## 3. Assumptions (unchanged unless noted)

| ID | Assumption | Impact if wrong |
|---|---|---|
| A-01 | Single user, single device as source of truth; Drive is backup, not sync | Sync would need a merge design |
| A-02 | Primary market Iraq: IQD + USD, Arabic default | Seed defaults only |
| A-03 | Modules: accounts, transactions, work/employers, income advances, debts, investments **and digital assets**, budgets, goals/allocations, calendar, reports/analytics, backup | Master-prompt modules may add more |
| A-04 | **Revised:** personal-use, sideloaded APK on the owner's Android 16+ device (minSdk 36). Play publication optional. | Wider distribution would need a lower minSdk (R-14) |
| A-05 | No server. Outbound integrations: Drive, optional price feed, optional AI | — |
| A-06 | No receipt photos/attachments in v1 | +5–8 days |
| A-07 | **New:** no on-chain or exchange API sync for digital assets in v1 (manual/CSV) | See Q-06 |

## 4. Decision register D-01 … D-18

| ID | Decision | Status (2026-12-14) | Summary |
|---|---|---|---|
| D-01 | Key model: vault cryptographically locked when the app is locked (Model B) | **Proposed — awaiting approval** (unchanged) | DEK only via PIN (Argon2id) or strong biometric |
| D-02 | Scheduled backup: archive at session end, background upload | **Proposed — awaiting approval** (unchanged) | Required by D-01 |
| D-03 | Backup recovery method | **Revised → OPEN.** Mandatory Recovery Key **removed** per owner. Options A–D analysed with risks in `14_…`; **Option B recommended (backup password + Block Store, Recovery Key optional)**; **not adopted** until Q-01…Q-03 are answered and the Block Store spike passes | |
| D-04 | Currencies, digital assets, FX method | **ACCEPTED (owner, 2026-12-14), scope expanded:** IQD + USD active; BTC + ETH active as separate digital assets with per-asset precision, timestamped prices, current and historical valuation (`13_…`). The FX method (spot for pooled cash; historical carrying for open items) is kept. | Sub-items Q-04, Q-05/D-14 open |
| D-05 | Cost method FIFO default, AVG optional; also for digital assets | **Proposed — awaiting approval** | |
| D-06 | Editing posted transactions | **ACCEPTED as revised (owner):** natural edit/save; reversal, versioning, lot replay and audit happen internally and are invisible by default (`04_…` W-20, `12_…` §4) | |
| D-07 | Manual Drive export via Storage Access Framework | **Proposed — awaiting approval** (unchanged) | |
| D-08 | SDK levels | **ACCEPTED (owner) — security-library verification done (see §5); no blocker found.** minSdk 36, compileSdk 37, targetSdk 37; AGP 9.5.x, Gradle ≥ 9.6 | One remaining check (Room integration route) is a P3 spike, non-blocking |
| D-09 | Chart time axis direction in Arabic | **OPEN** — owner preference needed (Q-07) | |
| D-10 | Digits setting independent of language | **Proposed — awaiting approval** | |
| D-11 | Build/emulator tests in GitHub Actions | **Proposed — awaiting approval** | Still required: this container has no Android SDK/KVM |
| D-12 | External AI optional, last phase, suggestion-only | **Proposed — awaiting approval** | |
| D-13 | Digital-asset accounting: lots; swap = disposal + acquisition at fair value; network fee = disposal; rewards = income at fair value | **New — Proposed** | `13_…` §4 |
| D-14 | Price/rate data: manual + trade-derived by default; optional opt-in online feed | **New — OPEN** (Q-05: allow? which provider?) | |
| D-15 | "Advanced view" (accounting details) toggle, default off | **New — Proposed** | `12_…` U1 |
| D-16 | Biometrics via `androidx.biometric` 1.4.0 stable (not the bare framework class) | **New — Proposed** | Vendor workarounds |
| D-17 | Argon2id via `argon2kt` 1.6.0 (16 KB-aligned, verified), BouncyCastle fallback | **New — Proposed** | |
| D-18 | Room ↔ SQLCipher route chosen by P3 spike (`SupportOpenHelperFactory` or `SQLCipherDriver`) | **New — Proposed** | Both verified present in the AAR |

## 5. D-08 verification results (security-library compatibility)

| Library / item | Check | Result |
|---|---|---|
| Android 17 API level | developer.android.com | **API 37** ✔ |
| AGP for compileSdk 37 | AGP release notes | "Maximum API level that AGP 9.5 supports is API level 37" ✔ (Gradle ≥ 9.6.0, JDK 17) |
| SQLCipher `net.zetetic:sqlcipher-android` 4.21.0 | AAR inspected | minSdk 23 ≤ 36 ✔; `.so` LOAD alignment 16384 on arm64-v8a, armeabi-v7a, x86, x86_64 ✔; `SupportOpenHelperFactory` and `driver.SQLCipherDriver` present ✔; app must call `System.loadLibrary("sqlcipher")` |
| Argon2 `argon2kt` 1.6.0 | AAR inspected | minSdk 21 ✔; all `.so` 16 KB-aligned ✔ |
| BouncyCastle 1.87 (fallback KDF) | JAR inspected | `Argon2BytesGenerator` present ✔ |
| androidx.biometric | Release notes | **1.4.0 stable (2026-12-02)** ✔ |
| Room | Release notes | **2.8.5 stable** ✔; custom open-helper support not stated → P3 spike (D-18) |
| Android Keystore on Android 17 | Behavior changes | Per-app key limit 50,000 (we use < 10) ✔ |
| Screen-capture protection at target 37 | Behavior changes | `FLAG_SECURE` is the required mechanism ✔ (our default) |
| Google Play 16 KB requirement | page-sizes guide | Apps targeting 35+ must support 16 KB pages; updates without it blocked from 2027-02-01 — our native libs comply ✔ |
| **Not verifiable here** | — | Block Store documentation (404s); Drive scope classification; `sha256Checksum` field; Play services artifacts on Google Maven (blocked) |

**Consequence of D-08 to note:** the app will install only on Android 16+ devices (R-14).

## 6. Master prompt comparison (owner item #6)

**What was done**

- `docs/spec/MASTER_PROMPT.md` arrived in owner commit `9c0b553` (2026-12-14) and was merged into this branch.
- It was compared line by line with `ADDENDUM_v1.0.md`, after normalising formatting.
- Each of its clauses was then checked against the traceability matrix (`REQUIREMENTS_TRACEABILITY.md` §0).

**Findings (facts)**

| # | Finding | Action taken |
|---|---|---|
| F-1 | The file's requirement text is **identical** to Addendum v1.0. The only difference is the provenance note on our copy. | No new requirement IDs from this file |
| F-2 | Every normative clause of the file maps to an existing REQ ID. No gap was found. | Clause audit recorded |
| F-3 | Revision 1 changes the *design* behind 23 existing requirements (digital assets, seamless edit, recovery slots, minSdk 36). | References and planned verification updated |
| F-4 | **Conflict found and fixed:** INV-05 allowed only fee line 5920 in a transfer, but W-24 (BTC between own wallets) needs a network-fee line and the gain/loss on the fee quantity. A literal implementation would have rejected a valid entry. | INV-05 widened, fee quantity only (`04_…`) |
| F-5 | Interpretations recorded (not conflicts): "Android BiometricPrompt" is met by the `androidx.biometric` wrapper (D-16). "Keys protected by Android Keystore" applies on-device; recovery slots that must open on a new phone cannot be Keystore-bound (D-03). Digital assets are "investment assets" for §2 and are not "cash equivalents" for §7 (Q-04). | Noted in the matrix |
| F-6 | The file still refers to "the original MAHDI FINANCE master prompt" and "the approved project phases". Neither is defined in any document in the repository. | REQ-GOV-01 stays **BLOCKED** → Q-09 / Q-10 |

## 7. Questions requiring the owner's decision

| ID | Question | Recommendation | Ref |
|---|---|---|---|
| Q-01 | Backup recovery option A / B / C / D | **B** (backup password + Block Store; Recovery Key optional) | `14_…` §4 |
| Q-02 | Accept that with Block Store, Google account + old screen lock can restore backups without the app PIN? | Accept with theft protection on; otherwise Option D | `14_…` §2 M3 |
| Q-03 | Backup-password reminder: off / every 6 months | Every 6 months, dismissible | `14_…` §2 M2 |
| Q-04 | Should stablecoins (USDT) count toward Available Cash by default? | No; per-account opt-in | `13_…` §6 |
| Q-05 | Allow an opt-in online price/rate feed? Provider? | Allow, opt-in; provider chosen at P6 with privacy review | D-14 |
| Q-06 | On-chain/exchange auto-sync in v1? | No (manual/CSV) | A-07 |
| Q-07 | Chart time axis in Arabic: right→left or left→right? | Your preference | D-09 |
| Q-08 | Confirm the minSdk 36 consequence: no install on phones below Android 16 (e.g. family members' phones) | Accept for personal use | R-14 |
| Q-09 | Is there an earlier, longer master prompt (the one the addendum "supplements")? If yes, add it as `docs/spec/MASTER_PROMPT_ORIGINAL.md` | If none exists, say so; the addendum and your decisions become the full specification | §6 F-6 |
| Q-10 | No source defines "the approved project phases": approve the proposed P0–P10 plan as those phases | Approve | `11_…` |

## 8. Approval

Implementation starts only after you approve Revision 1. Items that can be approved now are D-01, D-02, D-05, D-07, D-10–D-13 and D-15–D-18. The open items (D-03, D-09, D-14, Q-04…Q-06, Q-08) can be answered now, or deferred to the phase that needs them (P6 for D-14, Q-04 and Q-05; P8 for D-03), at your choice.
