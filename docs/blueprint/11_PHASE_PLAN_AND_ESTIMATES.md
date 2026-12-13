# 11 — Phase Plan, Development Estimates and Risks

> The addendum says "use the approved project phases", but those phases are defined in the master prompt, which is not in the repository. This plan is a **proposal**. If the master prompt defines different phases, they take precedence and this plan will be re-mapped (see `docs/spec/README.md`).

## 1. Phase plan

Every phase ends with:

1. a CI-built installable APK containing only verified features;
2. an updated `TEST_REPORT.md` with real results;
3. updated traceability;
4. a product-owner review/approval gate.

| Phase | Name | Scope | Exit criteria (all must be evidenced) |
|---|---|---|---|
| **P0** | Blueprint | This document set + governance files | Product-owner approval of P0 and decisions D-01…D-12 |
| **P1** | Foundation and toolchain | Gradle multi-module + version catalog · Detekt (Float/Double ban), dependency-guard · GitHub Actions (JVM tests, Android build, emulator smoke) · design system (tokens, typography, components) · i18n (AR/EN runtime switch, digits setting, bidi helpers) · navigation shell with 5 destinations and empty states · `:core:money` complete | CI green; debug APK installs on the emulator and shows the shell in AR-RTL and EN-LTR; money tests pass |
| **P2** | Ledger and reporting core (pure Kotlin) | CoA model + seed · posting engine + posting matrix · workflows W-01…W-20 · settlements · lots FIFO/AVG · reversal builder · trial balance, balance sheet, income statement, cash-flow classifier · net worth (book/market) · available cash · allocations · forecast engine | Property tests (≥ 10,000 random sequences) for INV-01…12 + INV-ADV pass; golden G-01…G-05 match hand-computed values |
| **P3** | Secure persistence | Room schema + SQLCipher · triggers · DAOs · `PostingService` · balance cache · migration infra · key hierarchy (DEK, K_dev, Argon2id K_pin, K_bio) · LockManager · lock/PIN/biometric screens · FLAG_SECURE · backup-rules off · release log stripping | TSEC-01…TSEC-12 pass in CI (emulator); trigger tests pass; manual biometric check on the owner's device |
| **P4** | Core app flows | Onboarding · accounts + CoA screens · Quick Add: Income, Expense, Transfer/FX · journal + entry detail (void, edit-by-reversal) · Dashboard with real cards (NW, Available Cash, Allocated, Recent, Month accrual vs cash) · hide balances · card configuration · settings | UI tests + screenshot suite (EN/AR); dashboard-equals-reporting tests; empty-DB test |
| **P5** | Work, advances, calendar | Employers, pay rates · work sessions (planned/completed) · wage payments + settlement allocation + overpayment handling · income advances + **Income Advance Bridge** · schedules/occurrences · Financial Calendar · notifications without amounts | G-01 reproduced through the UI; W-04…W-08 UI tests; calendar tests |
| **P6** | Debts, investments, FX | Debts (borrow/lend/installments/interest/write-off) · investments (instruments, lots, buy/sell/dividend, prices, valuation, performance with 3 separate columns) · currencies and rates screen · FX conversion · FX exposure | G-02, G-03, G-04 reproduced through the UI; precision tests |
| **P7** | Analytics, planning, reports | Analytics hub · statements (income, cash flow, balance sheet/NW trend, categories) · interactive charts · budgets · goals and allocations · forecast scenarios · deterministic insights · PDF/CSV export via SAF | G-05; insight source-citation tests; forecast-never-actual tests |
| **P8** | Backup and Google Drive | `.mfbk` format · local backups/outbox · SAF export/import · Recovery Key UX · restore pipeline (staging, integrity, conflicts, snapshot, atomic swap) · Drive auth + REST client + upload verification + version history + retention · scheduled backup | TBK-01…TBK-12 pass; real Drive round trip on the owner's device; restore onto a second device or after a data clear |
| **P9** | Optional AI (can be dropped) | Provider adapter, data preview, suggestion pipeline, privacy settings | AI-off-by-default test; unverifiable-figure rejection tests; confirmation-required tests |
| **P10** | Hardening and release | Performance (50k lines) · accessibility pass · security review · full regression · release signing · emulator install on API 26 + 36 · owner device install · documentation: user guide AR/EN, database documentation, release instructions, backup-restoration instructions | §10 delivery checklist complete with evidence; APK SHA-256 recorded |

### Dependency order

```mermaid
flowchart LR
  P0 --> P1 --> P2 --> P3 --> P4 --> P5 --> P6 --> P7 --> P10
  P3 --> P8 --> P10
  P7 -.optional.-> P9 -.-> P10
```

P2 (pure Kotlin) can be developed and tested **inside this container**. Everything Android-specific needs CI (decision D-11).

## 2. Development estimates

Unit: **engineering days for one experienced Android/Kotlin developer**, including tests and documentation for that phase. Ranges reflect uncertainty. They are not commitments.

| Phase | Low | High | Main uncertainty |
|---|---|---|---|
| P1 Foundation | 6 | 9 | CI emulator setup; font/bidi edge cases |
| P2 Ledger and reporting core | 12 | 16 | Multi-currency settlement and cash-flow classifier edge cases |
| P3 Secure persistence | 10 | 14 | SQLCipher + Room integration details; Keystore behaviour across API levels |
| P4 Core app flows | 12 | 16 | Number of form variants; dashboard performance |
| P5 Work, advances, calendar | 12 | 16 | Settlement allocation UX; recurrence rules |
| P6 Debts, investments, FX | 12 | 16 | Lot handling UX; interest schedules |
| P7 Analytics, planning, reports | 12 | 17 | Interactive charts in RTL; PDF rendering |
| P8 Backup and Drive | 12 | 16 | OAuth setup and verification; fault-injection testing |
| P10 Hardening and release | 8 | 12 | Device-specific issues found late |
| **Subtotal (without AI)** | **96** | **132** | |
| Contingency (20%) | 19 | 26 | Unknowns; master-prompt features not yet visible |
| **Total (without AI)** | **115** | **158** | ≈ 5.5–7.5 months for one full-time developer (21 working days/month) |
| P9 Optional AI | 6 | 9 | Provider choice |

**On AI-assisted execution:** when I implement the code in these sessions, code generation is not the bottleneck. These are:

- CI round-trips for Android builds (they cannot run in this container);
- your review at each phase gate;
- testing on your physical device for biometrics, Drive and installation.

I will not invent a compressed calendar figure. Instead, P1 will measure the actual cycle time, and the remaining phases will be re-estimated at the P1 gate with that data.

## 3. Product-owner actions required

| When | Action |
|---|---|
| Now | Approve P0 and decide D-01…D-12 (or accept the recommendations) |
| Now | Add the master prompt as `docs/spec/MASTER_PROMPT.md` |
| P1 | Approve GitHub Actions use on the repository. For release signing, either create a keystore yourself and add it as Actions secrets, or approve one generated for you. **Losing the signing key means future updates cannot install over the app.** |
| P8 | Create a Google Cloud project, OAuth consent screen and Android OAuth client (package name + signing certificate SHA-1). Step-by-step instructions will be provided. Add your account as a test user. |
| Each phase gate | Install the CI APK on your phone and run the short manual checklist |

## 4. Risk register

| ID | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| R-01 | This container cannot build Android code (no Android SDK; `dl.google.com`/`maven.google.com` blocked — verified) | Certain | Medium | Build and test in GitHub Actions (D-11); pure-Kotlin core tested locally. Optional: allow those hosts for this environment. |
| R-02 | No KVM here, so no emulator | Certain | Medium | Emulator tests in GitHub Actions; owner device for L8 |
| R-03 | Drive OAuth setup/verification friction; `drive.appdata` classification unverified | Medium | Medium | Verify at P8 start; keep in "testing" mode with the owner as test user for personal use; SAF export works with no OAuth at all |
| R-04 | SQLCipher native libraries increase APK size | High | Low | ABI splits (arm64-v8a, armeabi-v7a), or accept a larger universal APK; measured in P3 |
| R-05 | Argon2id memory pressure on low-RAM devices | Medium | Medium | Per-device calibration with an OWASP floor |
| R-06 | OEM biometric quirks | Medium | Low | PIN always available; CryptoObject only with BIOMETRIC_STRONG |
| R-07 | Multi-currency edge cases produce wrong book amounts | Medium | High | Golden scenario G-03 reviewed by owner; property tests with exponents 0/2/3 |
| R-08 | Arabic/RTL rendering defects in amounts and charts | High | Medium | Bidi isolates; screenshot tests in both directions |
| R-09 | Data loss during restore | Low | Critical | Staged restore, snapshots, atomic swap, fault-injection tests TBK-06 |
| R-10 | Missing master prompt hides requirements | Medium | Medium | Traceability matrix + change control once it is supplied |
| R-11 | Chart library maturity (latest Vico on Maven is a pre-release) | Medium | Low | Pin last stable; fallback: custom Compose Canvas charts for the 4 chart types needed |
| R-12 | Owner availability for device tests delays gates | Medium | Medium | Short checklists; batch device tests per phase |

## 5. Change control

After P0 approval, any change to an approved decision is recorded in `TECHNICAL_DECISIONS.md` (new entry, old one marked superseded) and reflected in the traceability matrix before it is implemented.
