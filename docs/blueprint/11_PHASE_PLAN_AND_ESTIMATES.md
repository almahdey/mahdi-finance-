# 11 — Phase Plan, Development Estimates and Risks

> **Revision 1 (2026-12-14).** Updated for the owner decisions on D-03, D-04, D-06, D-08 and UX.
>
> The addendum says "use the approved project phases". `docs/spec/MASTER_PROMPT.md`, pushed on 2026-12-14, contains the same addendum text and **defines no phases** (`docs/spec/README.md`). This plan therefore remains a **proposal**. It becomes "the approved project phases" when you approve it (Q-10), unless an earlier master prompt that defines phases is supplied (Q-09).

## 1. Phase plan

Every phase ends with:

1. a CI-built installable APK containing only verified features;
2. an updated `TEST_REPORT.md` with real results;
3. updated traceability;
4. a product-owner review/approval gate on the owner's **Galaxy S25 Ultra (Android 17)**.

| Phase | Name | Scope | Exit criteria (all must be evidenced) |
|---|---|---|---|
| **P0** | Blueprint | This document set + governance files (Revision 1) | Owner approval of Revision 1 and the open questions in `00_…` §5 |
| **P1** | Foundation, toolchain and UX system | Gradle multi-module (AGP 9.5.x, Gradle ≥ 9.6, minSdk 36 / compile+target 37) · Detekt (Float/Double ban), dependency-guard · GitHub Actions (JVM tests, Android build, emulators API 36/37, 16 KB alignment check) · **Dark Premium design system + motion system + haptics** · i18n (AR/EN, digits, bidi) · navigation shell (5 destinations, predictive back, edge-to-edge, adaptive layout) · Baseline Profile + Macrobenchmark harness · `:core:money` + `AssetQuantity` types | CI green; APK installs on the S25 Ultra; shell in AR-RTL and EN-LTR; startup budget measured |
| **P2** | Ledger and reporting core (pure Kotlin) | CoA + posting matrix · workflows W-01…W-26 (incl. digital assets) · settlements · lots FIFO/AVG with BigInteger quantities · **txn/version engine for seamless edit + lot replay** · statements · net worth (book/market) · available cash · allocations · forecast | Property tests (≥ 10,000 sequences) for INV-01…15 + INV-ADV; golden G-01…G-08 match hand calculations |
| **P3** | Secure persistence | Room 2.8 + SQLCipher (spike: `openHelperFactory` vs `SQLCipherDriver`) · triggers · DAOs · `PostingService` · caches · migrations · key hierarchy · lock/PIN/biometric (fingerprint Class 3 on S25 Ultra) · FLAG_SECURE · release log stripping | TSEC-01…12 pass in CI; S25 Ultra biometric/StrongBox checks recorded |
| **P4** | Core app flows | Onboarding (≤ 2 min) · accounts · **Quick Add with keypad, smart defaults, templates** · transactions list/detail with **seamless edit + undo** · command-center dashboard (customizable grid, presets, live updates) · hide balances · settings incl. Advanced view | UX step-count tests; dashboard-equals-reporting tests; usability session #1 (SUS recorded) |
| **P5** | Work, advances, calendar | Employers, pay rates, quick shift logging · payments with automatic settlement + advance offset · Income Advance Bridge · schedules · Financial Calendar · notifications without amounts | G-01 via UI; usability session #2 |
| **P6** | Debts, portfolio, currencies and digital assets | Debts · investments and **digital assets** (separate tabs; buy/sell/swap/transfer-with-fee/receive; precision per asset; timestamped prices; current + historical valuation) · currencies/assets/prices screen · optional price feed (if D-14 approved) | G-02, G-03, G-04, G-07, G-08 via UI; precision tests |
| **P7** | Analytics, planning, reports | Analytics hub with interactive charts (scrub haptics, drill-down) · statements · budgets · goals/allocations · forecast scenarios · deterministic insights · global search · exports | Insight source-citation tests; search benchmark; usability session #3 |
| **P8** | Backup and Google Drive | **Block Store verification spike first (TBK-16)** · `.mfbk` with recovery key slots · recovery methods per D-03 · local/outbox/SAF · restore pipeline · Drive auth + REST + verification + versions + retention · scheduled backup | TBK-01…16 pass; real Drive round trip and restore on a second device or after data clear |
| **P9** | Optional AI (can be dropped) | Provider adapter, data preview, suggestion pipeline, privacy settings | AI-off-by-default, unverifiable-figure rejection and confirmation-required tests |
| **P10** | Hardening and release | Performance budgets on the S25 Ultra · accessibility · security review · full regression · release signing · install verification · documentation (user guide AR/EN, DB docs, release and backup-restoration instructions) · usability session #4 | §10 delivery checklist complete with evidence; APK SHA-256 recorded |

```mermaid
flowchart LR
  P0 --> P1 --> P2 --> P3 --> P4 --> P5 --> P6 --> P7 --> P10
  P3 --> P8 --> P10
  P7 -.optional.-> P9 -.-> P10
```

P2 (pure Kotlin) can be developed and tested **inside this container**. Everything Android-specific needs CI (D-11).

## 2. Development estimates (re-estimated)

Unit: **engineering days for one experienced Android/Kotlin developer**, including tests and documentation. These are ranges, not commitments.

| Phase | Rev 0 | **Rev 1** | Why it changed |
|---|---|---|---|
| P1 Foundation + UX system | 6–9 | **8–12** | Motion/haptics system, Baseline Profile/Macrobenchmark harness, adaptive layout |
| P2 Ledger and reporting core | 12–16 | **16–22** | Digital-asset workflows and BigInteger lots (+2–3); txn/version engine with lot replay (+2–3) |
| P3 Secure persistence | 10–14 | **9–13** | minSdk 36 removes legacy code paths (−1); Room/SQLCipher spike stays |
| P4 Core app flows | 12–16 | **15–20** | Smart Quick Add (keypad, defaults, templates), seamless edit UI, command-center dashboard |
| P5 Work, advances, calendar | 12–16 | **13–17** | Quick shift logging; one-tap payment recording |
| P6 Debts, portfolio, digital assets | 12–16 | **15–21** | Digital-asset UI flows, price model, optional feed |
| P7 Analytics, planning, reports | 12–17 | **14–19** | Interactive chart polish, global search |
| P8 Backup and Drive | 12–16 | **14–19** | Recovery slots, multiple methods, Block Store spike |
| P10 Hardening and release | 8–12 | **9–13** | Usability and performance validation on the device; fewer API levels to test |
| **Subtotal (without AI)** | 96–132 | **113–156** | |
| Contingency (20%) | 19–26 | **23–31** | |
| **Total (without AI)** | 115–158 | **136–187** | ≈ **6.5–8.9 months** for one full-time developer (21 working days/month) |
| P9 Optional AI | 6–9 | 6–9 | unchanged |

**On AI-assisted execution:** code generation is not the bottleneck. These are:

- CI round-trips for Android builds (impossible in this container);
- your review at each gate;
- device testing on the S25 Ultra.

P1 will measure real cycle time, and P2–P10 will be re-estimated at the P1 gate. No compressed calendar figure is invented before that.

## 3. Product-owner actions required

| When | Action |
|---|---|
| Now | Approve Revision 1; answer the open questions in `00_…` §7 (Q-01…Q-10) |
| Now | Confirm whether an earlier, longer master prompt exists (Q-09). The pushed `MASTER_PROMPT.md` is the addendum text. |
| P1 | Approve GitHub Actions use. For release signing, either create a keystore yourself and add it as Actions secrets, or approve one generated for you. **Losing the signing key means future updates cannot install over the app.** |
| P8 | Google Cloud project, OAuth consent screen, Android OAuth client (package name + signing SHA-1); add your account as a test user. Run the Block Store spike (TBK-16) on the S25 Ultra and a second device. |
| Each phase gate | Install the CI APK on the S25 Ultra; run the short manual checklist and the usability tasks |

## 4. Risk register

| ID | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| R-01 | This container cannot build Android code (no Android SDK; `dl.google.com`/`maven.google.com` blocked — verified) | Certain | Medium | Build and test in GitHub Actions (D-11); pure-Kotlin core tested locally |
| R-02 | No KVM here, so no emulator | Certain | Medium | Emulators in GitHub Actions; owner device for L8 |
| R-03 | Drive OAuth setup/verification friction; `drive.appdata` classification unverified | Medium | Medium | Verify at P8 start; testing mode with the owner as test user; SAF export needs no OAuth |
| R-04 | SQLCipher native libraries increase APK size | High | Low | ABI split (arm64-v8a only is sufficient for the S25 Ultra) or accept a larger APK; measured in P3 |
| R-05 | Argon2id memory pressure | Low (S25 Ultra) | Medium | Calibration; heavy parameters only for rare backup-password operations; Android 17 RAM-based memory limits respected |
| R-06 | Biometric differences: Samsung face unlock expected not Class 3 | High | Low | Fingerprint for vault unlock; UI explains; PIN always available |
| R-07 | Multi-currency and digital-asset edge cases produce wrong book amounts | Medium | High | Golden G-03/G-07/G-08 reviewed by owner; property tests |
| R-08 | Arabic/RTL rendering defects in amounts and charts | High | Medium | Bidi isolates; screenshot tests in both directions |
| R-09 | Data loss during restore | Low | Critical | Staged restore, snapshots, atomic swap, TBK-06 |
| R-10 | An earlier master prompt (referenced by the addendum) may exist, with requirements not yet traced | Medium | Medium | Q-09; if supplied, compare before P1, then apply change control |
| R-11 | Chart library maturity (latest Vico on Maven is a pre-release) | Medium | Low | Pin last stable; fallback to custom Compose Canvas charts |
| R-12 | Owner availability for device tests delays gates | Medium | Medium | Short checklists; batched device tests |
| R-13 | **Block Store behaviour unverified** (E2EE, restore paths incl. Samsung Smart Switch) | Medium | High (recovery) | Not adopted until the TBK-16 spike passes; Option B keeps a second method |
| R-14 | **minSdk 36 limits the audience** to Android 16+ devices (a small share of phones in Iraq in 2026) | Certain | Low for personal use / High for distribution | Owner decision; lowering minSdk later is possible but costs backport work and tests |
| R-15 | Room 2.8 support for `openHelperFactory` with SQLCipher not confirmed from release notes | Low | Medium | Both SQLCipher routes exist (`SupportOpenHelperFactory`, `SQLCipherDriver` — verified in the AAR); P3 spike |
| R-16 | Ambitious UX targets increase scope and polish time | Medium | Medium | Budgets are measurable; usability gates prioritise fixes; included in the re-estimate |
| R-17 | Digital-asset price data quality (stale/wrong manual prices) | Medium | Medium | Timestamps, staleness flags, trade-derived prices, optional feed (D-14) |

## 5. Change control

After P0 approval, any change to an approved decision is recorded in `TECHNICAL_DECISIONS.md` (new entry, old one marked superseded) and reflected in the traceability matrix before it is implemented.
