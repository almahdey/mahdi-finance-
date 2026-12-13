# MAHDI FINANCE — Phase 0 Engineering Blueprint (Overview)

| Item | Value |
|---|---|
| Phase | 0 — Blueprint (no implementation) |
| Status | **Awaiting product-owner approval** |
| Date | 2026-12-13 |
| Requirements source | `docs/spec/ADDENDUM_v1.0.md` (master prompt missing — see `docs/spec/README.md`) |

## 1. Deliverables (Addendum §9)

| # | Deliverable required by §9 | Document |
|---|---|---|
| 1 | System architecture | [01_SYSTEM_ARCHITECTURE.md](01_SYSTEM_ARCHITECTURE.md) |
| 2 | ER diagram | [02_DATA_MODEL_ERD.md](02_DATA_MODEL_ERD.md) |
| 3 | Chart of accounts | [03_CHART_OF_ACCOUNTS.md](03_CHART_OF_ACCOUNTS.md) |
| 4 | Accounting workflows | [04_ACCOUNTING_WORKFLOWS.md](04_ACCOUNTING_WORKFLOWS.md) |
| 4a | Financial position definitions, precision, FX (§3, §7) | [05_FINANCIAL_POSITION_PRECISION_FX.md](05_FINANCIAL_POSITION_PRECISION_FX.md) |
| 5–6 | Navigation map and screen inventory (+ design system) | [06_NAVIGATION_SCREENS_DESIGN.md](06_NAVIGATION_SCREENS_DESIGN.md) |
| 7 | Security architecture | [07_SECURITY_ARCHITECTURE.md](07_SECURITY_ARCHITECTURE.md) |
| 8 | Google Drive architecture | [08_BACKUP_AND_GOOGLE_DRIVE.md](08_BACKUP_AND_GOOGLE_DRIVE.md) |
| 8a | Financial intelligence rules (§8) | [09_FINANCIAL_INTELLIGENCE.md](09_FINANCIAL_INTELLIGENCE.md) |
| 9 | Test strategy | [10_TEST_STRATEGY.md](10_TEST_STRATEGY.md) |
| 10 | Development estimates (+ phase plan, risks) | [11_PHASE_PLAN_AND_ESTIMATES.md](11_PHASE_PLAN_AND_ESTIMATES.md) |
| — | Governance files | `/PROJECT_STATUS.md`, `/TECHNICAL_DECISIONS.md`, `/TEST_REPORT.md`, `/REQUIREMENTS_TRACEABILITY.md` |

## 2. Summary of the architecture

- **Native Android**, Kotlin, Jetpack Compose, Material 3 with a custom dark theme. Single activity.
- **Pure-Kotlin financial core** (`:core:money`, `:core:ledger`, `:core:reporting`, `:core:backup-format`). It has no Android, network or AI dependency. This is how §8's "engine operates independently of AI" is enforced: the JVM build fails if any of these modules depends on Android or on an AI client.
- **One write path.** Every journal entry goes through `PostingService`, which runs: validate → insert draft → post. A database trigger refuses to post an unbalanced entry. Posted entries are immutable; corrections are made by reversal.
- **Money** is stored as `Long` minor units with a per-currency exponent. Arithmetic is `Long`/`BigDecimal`. Float and Double are banned from money code by a static check in CI.
- **Accounting basis:** accrual. Work performed creates a receivable. A payment settles the receivable. An advance is a liability. Expected or planned income never posts. Cash flow is a separate report derived from journal lines that touch cash accounts.
- **Valuation** (investment prices, FX revaluation) is computed, not posted. Unrealized gains therefore can never mix with realized gains or cash returns.
- **Security:** SQLCipher database with a random 256-bit key (DEK). The DEK is wrapped twice: once by a PIN-derived key (Argon2id) and once by a biometric-bound Android Keystore key used through `BiometricPrompt` with a `CryptoObject`. A locked app cannot read the database because the key is not in memory.
- **Backups:** an encrypted `.mfbk` archive under a separate backup key derived from a user-held Recovery Key. Backups go to the Drive `appDataFolder` (OAuth through `AuthorizationClient`). Manual export goes to any user-visible location, including Drive, through the Storage Access Framework. Restore is staged and verified before anything is replaced, a pre-restore snapshot is taken first, and a newer local database is never silently overwritten.

## 3. Assumptions (made because the master prompt is missing)

Each assumption below is something I inferred. Confirm or correct it.

| ID | Assumption | Impact if wrong |
|---|---|---|
| A-01 | Single user, single device as the source of truth. Multi-device sync is **not** in scope; Drive is backup, not sync. | Sync needs a CRDT or merge design — a large change. |
| A-02 | Primary market is Iraq: IQD plus USD are common, and Arabic is the default language. | Only the defaults in the currency/CoA seed change. |
| A-03 | Modules in scope: accounts, transactions, work sessions and employers, income advances, debts (borrowed and lent), investments, budgets, goals and allocations, financial calendar, reports and analytics, backup. Taken from §6 and §7. | Missing master-prompt modules would be added to the traceability matrix. |
| A-04 | Distribution is a sideloaded APK. Play Store publication is optional. Target SDK still follows Play policy (API 36). | — |
| A-05 | No server component. Optional external AI is the only planned outbound integration besides Drive. | — |
| A-06 | No receipt photos/attachments in v1 (they need an encrypted blob store). | Adds about 5–8 days. |

## 4. Decisions that need your approval

These are real forks with consequences. Each has a recommendation; details are in `TECHNICAL_DECISIONS.md`.

| ID | Decision | Recommendation | Alternative and cost |
|---|---|---|---|
| D-01 | **Key model** — is the database cryptographically locked when the app is locked? | **Yes (Model B).** The DEK is only unwrappable with the PIN or biometric. | Model A: a background-usable key, with PIN/biometric as a UI gate only. More convenient, much weaker. §4 explicitly warns against relying on that. |
| D-02 | **Scheduled backup under Model B** | Create the encrypted archive when the session ends (lock/exit) if a backup is due. WorkManager uploads it later in the background. | A true background backup needs Model A. |
| D-03 | **Backup key recovery** | A generated **Recovery Key** of 160 bits, shown once. | A user-chosen passphrase is weaker: archives on Drive can be brute-forced offline. |
| D-04 | **FX method** | Each line stores its original amount, currency, rate and book amount. Cash lines use the spot rate on both sides. Open items (receivables, advances, loans) are relieved at historical carrying value, so realized FX gain/loss appears on settlement. Unrealized FX is computed for reports only. | Full average-cost tracking per currency account: more complex, little benefit for personal finance. |
| D-05 | **Investment cost method** | FIFO lots by default; weighted-average selectable per holding. | — |
| D-06 | **Editing posted transactions** | Edit = automatic reversal + replacement entry (audit trail kept, invisible complexity in the UI). | In-place edit breaks auditability. Not recommended. |
| D-07 | **Manual "user-accessible Drive" export** | Storage Access Framework (the user picks Drive or any other location). Needs no extra OAuth scope. | Add the `drive.file` scope and upload into a visible folder. |
| D-08 | **minSdk** | 26 (Android 8.0), for maximum reach on budget devices. Stronger protections apply on newer API levels. | 28 or 30 simplifies the security code but drops older phones. |
| D-09 | **Chart time axis in Arabic (RTL)** | Open question: should time flow right→left in Arabic? | Product-owner preference. |
| D-10 | **Digits** | Separate setting: Western (0-9) or Arabic-Indic (٠-٩), independent of language. | — |
| D-11 | **Build and verification environment** | Build the APK and run emulator tests in **GitHub Actions**. This container cannot download the Android SDK (`dl.google.com` and `maven.google.com` are blocked) and has no KVM. | Allow those hosts in this environment. That allows builds but still not emulator tests. |
| D-12 | **External AI** | The last phase, optional, disabled by default. It may produce suggestions only, never writes. | Drop it from v1 entirely. |

## 5. Facts verified during Phase 0 vs. items still to verify

**Verified** (2026-12-13, from Maven Central and developer.android.com):

- `net.zetetic:sqlcipher-android` latest release 4.21.0 (Maven Central, updated 2026-12-01).
- `com.lambdapioneer.argon2kt:argon2kt` 1.6.0 (Argon2 for Android).
- `com.google.apis:google-api-services-drive` v3-rev20261206-2.9.3 and `google-api-client-android` 2.9.4 exist. Our recommendation is plain REST over OkHttp instead.
- Kotlin 2.5.0, Hilt 2.61, kotlinx-coroutines 1.11.0, Kotest 6.2.7, OkHttp 5.5.1, Roborazzi 1.82.0 are on Maven Central.
- `androidx.security:security-crypto` (EncryptedSharedPreferences/EncryptedFile/MasterKey) is **deprecated**: "Deprecated all APIs in favour of existing platform APIs and direct use of Android Keystore" (1.1.0-alpha07, 2025-04-09). We therefore use the Keystore directly.
- Google Identity `AuthorizationClient` is the recommended way to request Drive scopes. Calling `authorize()` again returns a token "without any user interaction" once access is granted, and `revokeAccess()` exists.
- Google Play: since 2026-08-31, new apps and updates must target **API 36**.
- This container: JDK 21 and Gradle 8.14.3 present. No Android SDK, no KVM. `dl.google.com` (Android SDK + Google Maven) is blocked.

**To verify at the start of the phase that uses them** (the official pages were unreachable from this environment):

- Google's sensitivity classification of the `drive.appdata` scope (believed "non-sensitive/recommended"). This affects whether OAuth verification is needed.
- The SQLCipher-for-Android Room factory class (believed `net.zetetic.database.sqlcipher.SupportOpenHelperFactory`), its minSdk, and whether `System.loadLibrary("sqlcipher")` is required.
- The Drive v3 `File.sha256Checksum` field (believed present alongside `md5Checksum`). Upload verification falls back to `md5Checksum` if it is not.
- Exact stable versions of AndroidX (Room, Compose BOM, Biometric, WorkManager, Navigation) and Vico (Maven Central shows `3.4.0-next.2` as the newest, which is a pre-release; a stable version will be pinned).

## 6. Approval

Implementation starts only after you approve this Phase 0 package and answer the decisions in §4 (or accept the recommendations). Once approved, Phase 1 starts, as defined in `11_PHASE_PLAN_AND_ESTIMATES.md`.
