# MAHDI FINANCE — Phase 0 Engineering Blueprint (Overview)

| Item | Value |
|---|---|
| Phase | 0 — Blueprint (no implementation) |
| Revision | **3 (2026-12-14)** — D-19 resolved: precision and FX model chosen under owner delegation; IQD in whole dinars. Rev 2: owner gate decisions. Rev 1: [PHASE0_REVISION_1.md](PHASE0_REVISION_1.md) |
| Status | **All decision gates resolved.** Before Phase 1: owner actions in §8 (repository privacy; confirmation that Phase 0 is approved) |
| Requirements sources | `docs/spec/ADDENDUM_v1.0.md` · `docs/spec/MASTER_PROMPT.md` (same text as the addendum, §6) · `docs/spec/OWNER_DECISIONS_2026-12-14.md` · `docs/spec/OWNER_DECISIONS_2026-12-14_GATES.md` |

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
  - `Money` = `Long` count of the recording unit: **IQD whole dinars**, USD cents. One precision model covers every value: exact intermediates, `HALF_EVEN` once, largest-remainder splits (`05_…` §5, D-19). The golden vectors `vectors/money_fx_v1.json` are the acceptance contract.
  - FX: weighted-average book value per foreign-currency account, with realized FX and display-only unrealized FX. This is a management-accounting policy (`05_…` §6a, D-19).
  - `AssetQuantity` = `BigInteger` atomic units for digital assets (BTC 8, ETH 18), held in a separate catalogue and account group.
  - Asset prices are timestamped, so valuation works both now and historically.
- **Security:** SQLCipher + DEK wrapped by PIN (Argon2id) and a biometric-bound Keystore key; the vault is locked when the app is locked. Backups use a separate random BMK. In **P4** it is reachable on any device through a **6-word passphrase** with no Keystore or Block Store involved (D-20, `14_…` §8). Further methods are added in P8 per D-03.
- **UX as an engineering priority:**
  - command-center dashboard;
  - amount-first Quick Add (2–3 taps);
  - motion and haptics;
  - measurable performance budgets on the S25 Ultra, in three layers (UI latency, initialization, end-to-end) under a reproducible protocol (`12_…` §6);
  - usability sessions with objective gates; SUS is supplementary owner feedback.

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

## 4. Decision register D-01 … D-20 *(Rev 2)*

Each record is in `TECHNICAL_DECISIONS.md`, including the 26 B-11 items individually.

| ID | Decision | Status (2026-12-14) |
|---|---|---|
| D-01 | Key model B: vault cryptographically locked when the app is locked | **Accepted** (B-5) |
| D-02 | Scheduled backup at session end, background upload | Proposed — **deferred to P8** |
| D-03 | Backup recovery methods | Passphrase baseline **accepted** for P4 (→ D-20). Block Store / optional Recovery Key: **open, deferred to P8** (Q-01…Q-03) |
| D-04 | IQD + USD; BTC + ETH as digital assets; timestamped prices | **Accepted** (owner). FX method → D-19 |
| D-05 | FIFO default, AVG optional per holding (incl. digital assets) | **Accepted** (B-8) |
| D-06 | Seamless edit; reversal, versioning, lot replay and audit internal | **Accepted** (owner) |
| D-07 | Manual export via Storage Access Framework | **Accepted** (B-11 #20); with the P4 export |
| D-08 | minSdk 36 / compileSdk 37 / targetSdk 37; AGP 9.5.x | **Accepted** (owner); libraries verified (§5) |
| D-09 | Chart time axis direction in Arabic | **Open — deferred to P7** (Q-07) |
| D-10 | Digits setting independent of language | Engineering default |
| D-11 | Build/emulator tests in GitHub Actions | **Accepted** (B-1) |
| D-12 | External AI optional, last phase, suggestion-only | **Accepted** (B-11 #21) |
| D-13 | Digital-asset accounting (lots; swap = disposal + acquisition; fee in kind = disposal; rewards = income) | **Accepted** (B-8) |
| D-14 | Price/rate data; optional opt-in online feed | **Open — deferred to P6** (Q-05) |
| D-15 | "Advanced view" toggle, default off | Engineering default (implements D-06) |
| D-16 | `androidx.biometric` 1.4.0 | **Accepted** (B-11 #13) |
| D-17 | Argon2id via `argon2kt` 1.6.0 + BouncyCastle fallback | **Accepted** (B-11 #12) |
| D-18 | Room ↔ SQLCipher route by P3 spike | **Accepted** (B-11 #14) |
| **D-19** | **FX management-accounting policy + monetary precision model** (`05_…` §5, §6a) | **Accepted** *(Rev 3)*: owner delegated the model choice; IQD in whole dinars; validated by 81 vectors + 200,000 random cases (E-26) |
| **D-20** | **P4 passphrase export/import** (`14_…` §8): 6 words, Argon2id 256 MiB benchmarked, staged restore, no Keystore or Block Store | **Accepted** (owner P4 conditions incorporated); Argon2id `t` set by the P4 device benchmark |

Clarifications that B-11 required (now documented):
- **Item 5:** balanced entries are guaranteed by the DRAFT→POSTED transition, verified on the documented SQL, 16/16 cases (`02_…` §4.2).
- **Item 11:** the passphrase key path needs no original device, Keystore or Block Store (`14_…` §8.1).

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
| F-6 | The file refers to "the original MAHDI FINANCE master prompt" and "the approved project phases". | **Closed (Rev 2):** Q-09 closed by the owner; phases approved (Q-10). REQ-GOV-01 done |

## 7. Owner questions — status *(Rev 2)*

| ID | Question | Status |
|---|---|---|
| Q-01 | Backup recovery option A / B / C / D | **Deferred to P8** (D-03). The P4 passphrase baseline is decided (D-20) |
| Q-02 | Accept that Block Store allows restore with Google account + old screen lock? | **Deferred to P8** (D-03) |
| Q-03 | Backup-passphrase reminder | **Deferred to P8** (D-03) |
| Q-04 | Stablecoins in Available Cash by default? | **Deferred to P2/P6**. Default meanwhile: excluded (TD-045) |
| Q-05 | Opt-in online price/rate feed; provider | **Deferred to P6** (D-14) |
| Q-06 | On-chain/exchange auto-sync in v1? | **Answered: no** (B-11 #22) |
| Q-07 | Chart time axis in Arabic | **Deferred to P7** (D-09) |
| Q-08 | Accept minSdk 36 consequence (Android 16+ only) | **Answered: accepted** (B-11 #23) |
| Q-09 | Earlier master prompt | **Closed** by the owner (`docs/spec/README.md`) |
| Q-10 | Approve P0–P10 as the approved phases | **Answered: approved, option B** (export/import in P4) |

## 8. Approval and Phase 1 readiness *(Rev 2)*

**Mandatory before Phase 1:**

| # | Item | Owner | Status |
|---|---|---|---|
| 1 | D-19: precision model and FX policy | Owner delegated the choice; documented and validated (Rev 3) | **Resolved** |
| 2 | Repository made private (B-2) | Owner action in GitHub Settings (the API change was refused by the proxy, HTTP 403) | **Pending** |
| 3 | Owner confirms that Phase 0 (this revision) is approved; `main` is then created from that commit (B-3) and set as default and protected | Owner confirms; assistant creates `main`; owner sets default/protection | **Pending** |

**Not blocking Phase 1:**
- the release signing key (B-4), needed by the end of P1;
- items deferred by the owner to later phases: D-02 and D-03 additions (P8), D-09 (P7), D-14 and Q-05 (P6), Q-04 (P2/P6).
