# 01 — System Architecture

## 1. Architectural principles

| # | Principle | Requirement served | How it is enforced |
|---|---|---|---|
| P1 | The financial core is pure Kotlin/JVM: no Android, network or AI imports. | §8 "engine independent of AI"; testability | Gradle module type `kotlin("jvm")`; dependency-guard check in CI. |
| P2 | One write path to the ledger: `PostingService`. | §2 "every entry must balance" | DAOs for journal tables are `internal` to `:core:data`. A DB trigger rejects unbalanced posting. |
| P3 | Posted journal entries are immutable; corrections are reversals. | Audit trail, §8 source traceability | DB triggers block UPDATE/DELETE of posted lines. |
| P4 | Money is `Long` minor units plus a currency, never Float/Double. | §3 | Detekt `ForbiddenImport`/custom rule plus a CI grep in money/ledger/reporting/data modules. |
| P5 | Valuation (prices, FX revaluation) is computed, not posted. | §2 "unrealized distinct" | Valuation code lives in `:core:reporting`; it has no write access. |
| P6 | Forecast is a separate type (`ForecastAmount`), not `Money`, so it cannot be rendered in an actual-cash slot. | §7 "never presented as actual" | Type system: UI cards for actual metrics accept `ActualMetric` only. |
| P7 | The data at rest is ciphertext. The key exists in memory only while the app is unlocked. | §4 | Key hierarchy in `07_SECURITY_ARCHITECTURE.md`. |
| P8 | Offline-first: no feature except Drive, the optional price feed and optional AI needs the network. | §1 | No `INTERNET` usage outside `:core:drive`, `:core:prices` and `:core:ai` (lint rule). |
| P9 | Never destroy local data on failure. | §5 | Staged restore, pre-restore snapshot, atomic swap (`08_…`). |

## 2. Layered view

```mermaid
flowchart TB
  subgraph UI["Presentation — :app (Compose, ViewModels, UDF)"]
    NAV[Navigation shell<br/>5 destinations]
    SCR[Feature screens<br/>dashboard · analytics · quick add · calendar · more/*]
    LOCKUI[Lock / PIN / Biometric screens]
  end

  subgraph DOMAIN["Domain — use cases (in :app, depend only on interfaces)"]
    UC[Use cases<br/>PostIncome · RecordWorkSession · SettleWages · ReceiveAdvance · BuyInvestment · …]
  end

  subgraph CORE["Pure Kotlin core (JVM modules)"]
    MONEY[:core:money<br/>Money · Currency · FxRate · rounding]
    LEDGER[:core:ledger<br/>PostingEngine · Validators · Workflow templates · Lot matching]
    REPORT[:core:reporting<br/>Balances · Net worth · Available cash · Cash-flow classifier · Forecast · Insight rules]
    BFMT[:core:backup-format<br/>.mfbk container · chunked AES-GCM · manifest]
  end

  subgraph ANDROID["Android infrastructure modules"]
    DATA[:core:data<br/>Room + SQLCipher · DAOs · triggers · migrations · repositories]
    SEC[:core:security<br/>Keystore · Argon2id PIN · BiometricPrompt · LockManager]
    DRIVE[:core:drive<br/>AuthorizationClient · Drive REST v3 · resumable upload]
    BK[:core:backup<br/>BackupService · RestoreService · WorkManager jobs · SAF export]
    DS[:core:designsystem<br/>Theme · typography · components · chart wrappers · i18n/bidi formatting]
    AI[:core:ai optional<br/>disabled by default · suggestion-only]
  end

  NAV --> SCR --> UC
  LOCKUI --> SEC
  UC --> LEDGER
  UC --> REPORT
  UC --> DATA
  LEDGER --> MONEY
  REPORT --> MONEY
  DATA --> MONEY
  DATA -. key .-> SEC
  BK --> BFMT
  BK --> DATA
  BK --> DRIVE
  BK -. backup key .-> SEC
  AI -. proposes .-> UC
```

**Dependency rules** (checked by a Gradle dependency-guard task):

- `:core:money` depends on nothing but the Kotlin stdlib.
- `:core:ledger` and `:core:reporting` depend only on `:core:money`.
- `:core:ai` may depend on read-only reporting snapshots and the `SuggestionSink` interface. It must never depend on `:core:data` write APIs or on `PostingService`.
- Feature UI code never imports DAO classes.

## 3. Module list

| Module | Type | Responsibility | Testable in this container? |
|---|---|---|---|
| `:core:money` | JVM | `Money(amountMinor: Long, currency: CurrencyCode)`, `Currency(exponent)`, `DecimalRate`, conversion with explicit `RoundingMode.HALF_EVEN`, largest-remainder allocation; *(Rev 3)* IQD exponent 0; conformance = `vectors/money_fx_v1.json` (`05_…` §5) | **Yes** |
| `:core:ledger` | JVM | `JournalEntryDraft`, `PostingEngine.validate()`, workflow templates (W-01…W-26), lot matching FIFO/AVG incl. digital assets (BigInteger quantities), settlement matching, edit/version engine with lot replay (W-20) | **Yes** |
| `:core:reporting` | JVM | Trial balance, balance sheet, income statement (accrual), cash-flow statement (direct method), net worth (book + market), available cash, allocations, forecast scenarios, deterministic insight rules | **Yes** |
| `:core:backup-format` | JVM | `.mfbk` read/write, header/manifest, chunked AES-256-GCM, integrity checks (javax.crypto) | **Yes** |
| `:core:data` | Android lib | Room entities and DAOs, SQLCipher open helper, triggers, migrations, repositories, `PostingService` (transaction boundary), `data_generation` counter | Needs Android SDK (CI) |
| `:core:security` | Android lib | `KeyManager` (DEK, wrapping), `PinManager` (Argon2id), `BiometricUnlock` (CryptoObject), `LockManager` (auto-lock), `SecureWindow` (FLAG_SECURE) | CI + device |
| `:core:drive` | Android lib | OAuth via `AuthorizationClient`, minimal Drive v3 REST client (list/create resumable/get/delete) on OkHttp | CI (MockWebServer) + device |
| `:core:prices` (optional) | Android lib | Opt-in online price feed for held assets (D-14); off by default; writes `asset_price` only | CI (MockWebServer) |
| `:core:backup` | Android lib | Backup/restore orchestration, outbox, WorkManager, SAF export/import, retention | CI + device |
| `:core:designsystem` | Android lib | Dark-premium theme, typography (IBM Plex Sans Arabic + IBM Plex Sans, tabular figures), components, Vico chart wrappers, number/date/bidi formatting | CI (screenshot tests) |
| `:core:ai` | Android lib, optional | Provider adapter, prompt builder from read-only snapshots, response → `Suggestion` parsing | CI |
| `:app` | Android app | Navigation, feature screens and ViewModels, use cases, DI (Hilt), onboarding, settings | CI + device |

> Feature screens start as packages inside `:app` (`feature.dashboard`, `feature.work`, …). They are split into Gradle modules only if build time or ownership needs it. This avoids paying for 15 modules up front.

## 4. Technology stack (revised 2026-12-14 for D-08)

**Platform levels (D-08, accepted conditionally):** `minSdk 36` (Android 16), `compileSdk 37` and `targetSdk 37` (Android 17 = API level 37, verified on developer.android.com). Reference device: the owner's Samsung Galaxy S25 Ultra on Android 17.

| Concern | Choice | Version / verification status |
|---|---|---|
| Build | Android Gradle Plugin **9.5.x** ("maximum API level that AGP 9.5 supports is API level 37" — verified; latest listed 9.5.3). AGP 9.5 requires **Gradle ≥ 9.6.0** and JDK 17+ (verified). The Gradle wrapper is downloaded from services.gradle.org. | AGP comes from Google Maven → CI only (blocked here) |
| Language | Kotlin (K2) | 2.5.0 on Maven Central (verified); pin at P1 for AGP 9.5 compatibility |
| UI | Jetpack Compose + Material 3 (custom Dark Premium theme, spring-based motion scheme) | Compose BOM pinned at P1 |
| Architecture | UDF: immutable `UiState` + events, `ViewModel` + `StateFlow` | — |
| DI | Hilt | 2.61 (verified) |
| Async | Kotlin coroutines + Flow | 1.11.0 (verified) |
| DB | Room **2.8.5** (latest stable, verified) + SQLCipher for Android `net.zetetic:sqlcipher-android` **4.21.0** | Inspected the AAR (TEST_REPORT E-14): minSdk 23; native libs **16 KB-aligned** on all ABIs; Room integration through `net.zetetic.database.sqlcipher.SupportOpenHelperFactory` **or** `net.zetetic.database.sqlcipher.driver.SQLCipherDriver` (implements `androidx.sqlite.SQLiteDriver`, raw `byte[]` key). The app must call `System.loadLibrary("sqlcipher")`, because the library does not. A P3 spike picks the route; the open question is whether `openHelperFactory` is still supported in Room 2.8. |
| Non-sensitive prefs | DataStore (language, theme, digits) | Pin at P1 |
| Sensitive settings | Stored **inside** the encrypted DB (`setting` table) | — |
| PIN / password KDF | Argon2id via `argon2kt` **1.6.0** | Inspected the AAR (E-15): minSdk 21; native libs **16 KB-aligned** on all ABIs. Fallback: BouncyCastle `Argon2BytesGenerator` (pure Java, bcprov 1.87, verified present) |
| Crypto | `javax.crypto` AES-256-GCM, HKDF-SHA256 (RFC 5869 test vectors) | Platform |
| Keystore | Android Keystore direct (Jetpack security-crypto deprecated — verified). Android 17 key-count limit 50,000 per app (verified); we use fewer than 10 keys. | Platform |
| Biometrics | `androidx.biometric` **1.4.0** (stable 2026-12-02, verified) `BiometricPrompt` + `CryptoObject`, BIOMETRIC_STRONG only | Chosen over the framework class for its OEM workarounds |
| Background | WorkManager | Pin at P1 |
| Drive | `play-services-auth` `AuthorizationClient` + OkHttp REST | OkHttp 5.5.1 (verified) |
| Backup recovery (D-03, open) | Optional Google Block Store (`play-services-auth-blockstore`) | **Unverified** — docs unreachable here; spike required (`14_…`) |
| Charts | Vico (Compose) | Stable version to pin (Maven shows pre-release 3.4.0-next.2) |
| Performance | Baseline Profiles, Macrobenchmark, JankStats, R8 full mode | Budgets in `12_…` §6 |
| Testing | JUnit 5, Kotest property testing, Robolectric, Compose UI tests, Roborazzi screenshots, MockWebServer, Room MigrationTestHelper | Versions verified on Maven Central where listed |
| Static analysis | Android Lint, Detekt (with forbidden Float/Double rule), dependency-guard | — |
| CI | GitHub Actions: build, test, emulator tests (API 36 and 37 images), signed release APK artifact | — |

**Android 17 target-SDK consequences built into the design** (verified on behavior-changes pages):

- `FLAG_SECURE` is the supported way to block screen capture. `setContentCaptureEnabled(false)` no longer disables content capture. This matches `07_…` §3.
- The resizability/orientation opt-out is gone at target 37, so layouts must be adaptive (`12_…` §3.5).
- Certificate Transparency and ECH are on by default for TLS. Google APIs are compatible.
- Native code loaded with `System.load()` must be read-only. We only use `System.loadLibrary` on APK-packaged libraries.
- Do not reflect on `MessageQueue`, and do not modify static final fields (neither is planned).
- RAM-based app memory limits apply to all apps. The Argon2id memory parameter stays ≤ 256 MiB, and only for rare backup-password operations.

## 5. Runtime structure

### 5.1 Application lifecycle and lock state machine

```mermaid
stateDiagram-v2
  [*] --> Locked : cold start (always)
  Locked --> Unlocking : PIN entered / biometric success
  Unlocking --> Unlocked : DEK unwrapped → DB opened
  Unlocking --> Locked : wrong PIN (attempt counter + backoff)
  Unlocked --> Locking : background timeout · screen off · manual lock
  Locking --> Locked : pending backup archive written (if due) → DB closed → DEK zeroed → UI state cleared
  Unlocked --> Unlocked : user activity
```

- The DB handle exists only in the `Unlocked` state. Repositories expose `Flow`s that complete when the lock happens. The UI navigation graph swaps to the lock graph, and the ViewModel store is cleared.
- Process death means Locked by definition (the DEK lives only in memory).

### 5.2 Write transaction (the only way money moves)

```mermaid
sequenceDiagram
  participant UI as Quick Add screen
  participant VM as ViewModel
  participant UC as Use case (e.g. SettleWages)
  participant LE as :core:ledger PostingEngine
  participant PS as PostingService (:core:data)
  participant DB as SQLCipher DB
  UI->>VM: Confirm
  VM->>UC: execute(input)
  UC->>LE: buildDraft(template, input, rates)
  LE-->>UC: JournalEntryDraft (validated: balanced, accounts legal for kind)
  UC->>PS: post(draft, settlements, sideRecords)
  PS->>DB: BEGIN IMMEDIATE
  PS->>DB: INSERT journal_entry (status=DRAFT)
  PS->>DB: INSERT journal_line × n · settlement · source rows
  PS->>DB: UPDATE journal_entry SET status='POSTED'  (trigger re-checks balance)
  PS->>DB: UPDATE meta SET data_generation = data_generation + 1
  PS->>DB: INSERT audit_log
  PS->>DB: COMMIT
  DB-->>VM: Flow emissions → Dashboard recomputes
```

Validation happens twice, by design: in the pure engine (fast, with a clear error message) and in the DB trigger (the last line of defence against bugs and bad migrations).

### 5.3 Read path / derived metrics

- SQL does aggregation in **integer** arithmetic only (`SUM` over `INTEGER` columns). SQLite raises an "integer overflow" error rather than silently switching to floating point. `AVG()` and `total()` return floating point and are **forbidden** on money columns (Detekt/Lint rule on DAO query strings).
- Balances per account and currency come from SQL. `:core:reporting` applies rates and prices (BigDecimal) and returns typed results: `NetWorth`, `AvailableCash`, `AllocatedFunds`, `Forecast`.
- Every derived number carries `sources: List<SourceRef>` (entry IDs, rate IDs, price IDs, rule IDs). This powers drill-down and §8 traceability.

## 6. Cross-cutting concerns

| Concern | Design |
|---|---|
| Localization | Per-app language via `AppCompatDelegate.setApplicationLocales` (AR/EN). Compose `LayoutDirection` follows the locale. A language change recreates the activity; ViewModels and DB are untouched (data independent of locale). Account and category names are stored bilingually (`name_ar`, `name_en`) for seeded items; user-created items store one name. |
| Number formatting | ICU `NumberFormat` with locale and numbering system from the digits setting (`latn`/`arab`). Amounts render with tabular figures and are wrapped in Unicode directional isolates (FSI…PDI) so that `-1,250.00 USD` never re-orders inside Arabic text. |
| Dates | Gregorian by default; optional Hijri secondary display (ICU `islamic-umalqura`) on the calendar (open item). All timestamps stored as UTC epoch millis plus a `LocalDate` for accounting dates (entry date = business date in the user's zone). |
| Errors | Typed `DomainError` sealed hierarchy mapped to localized messages. No raw exception text in the UI. Release builds strip `Log.*` via R8 rules. No third-party crash SDK. |
| Logging | Debug builds only. A lint rule forbids logging `Money`, account names or any `Sensitive`-annotated type. |
| Performance | Balances are cached in a `account_balance_cache` table, maintained by the posting service in the same transaction and rebuildable from the journal (consistency test). Target: dashboard < 150 ms with 50k lines on a mid-range device. |
| Accessibility | TalkBack labels with full amounts ("one million two hundred thousand Iraqi dinars"), 48dp targets, contrast ≥ 4.5:1 for text, no color-only meaning (gain/loss also use a sign and icon). |

## 7. What is deliberately **not** in the architecture

- No cloud sync or server. Drive is backup only (A-01).
- No automatic posting of anything expected or scheduled. Scheduled items become journal entries only when the user confirms them.
- No AI on the write path. AI output is a `Suggestion` row; posting it requires user confirmation and goes through the same `PostingService` validation.
- No third-party analytics or crash-reporting SDKs. A finance app should not ship telemetry by default.
