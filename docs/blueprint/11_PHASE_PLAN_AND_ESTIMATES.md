# 11 — Phase Plan, Development Estimates and Risks

> **Revision 2 (2026-12-14).** This plan is **approved by the owner as "the approved project phases"** (Q-10, option B). Option B moves a minimal encrypted export/import to **P4** (D-20). Estimates are updated for D-19 and D-20.

## 1. Phase plan

Every phase ends with:

1. a CI-built installable APK containing only verified features;
2. an updated `TEST_REPORT.md` with real results;
3. updated traceability;
4. a product-owner review/approval gate on the owner's **Galaxy S25 Ultra (Android 17)**.

| Phase | Name | Scope | Exit criteria (all must be evidenced) |
|---|---|---|---|
| **P0** | Blueprint | This document set + governance files (Revision 2) | Mandatory gates of `00_…` §8 resolved |
| **P1** | Foundation, toolchain and UX system | Gradle multi-module (AGP 9.5.x, Gradle ≥ 9.6, minSdk 36 / compile+target 37) · Detekt (Float/Double ban), dependency-guard · GitHub Actions (JVM tests, Android build, emulators API 36/37, 16 KB alignment check) · **Dark Premium design system + motion system + haptics** · i18n (AR/EN, digits, bidi) · navigation shell (5 destinations, predictive back, edge-to-edge, adaptive layout) · Baseline Profile + Macrobenchmark harness, `benchmark` variant and seeded-dataset generator (`12_…` §6.4) · `:core:money` + `AssetQuantity` types per the D-19 precision model, **passing all golden vectors** in `vectors/money_fx_v1.json`; CI job for the reference oracle | CI green; APK installs on the S25 Ultra; shell in AR-RTL and EN-LTR; cold-start budget measured under the §6.4 protocol |
| **P2** | Ledger and reporting core (pure Kotlin) | CoA + posting matrix · workflows W-01…W-26 (incl. digital assets) · settlements · lots FIFO/AVG with BigInteger quantities · **txn/version engine for seamless edit + lot replay** · **FX weighted-average book value and realized FX (D-19)** · statements · net worth (book/market) · available cash · allocations · forecast | Property tests (≥ 10,000 sequences) for INV-01…15 + INV-ADV; TFX-01…08; golden G-01…G-09 match hand calculations |
| **P3** | Secure persistence | Room 2.8 + SQLCipher (spike: `openHelperFactory` vs `SQLCipherDriver`) · triggers · DAOs · `PostingService` · caches · migrations · key hierarchy · lock/PIN/biometric (fingerprint Class 3 on S25 Ultra) · FLAG_SECURE · release log stripping | TSEC-01…12 and TDB-01…12 pass in CI; S25 Ultra biometric/StrongBox checks recorded; initialization component timings recorded (`12_…` §6.2) |
| **P4** | Core app flows | Onboarding (≤ 2 min) · accounts · **Quick Add with keypad, smart defaults, templates** · transactions list/detail with **seamless edit + undo** · command-center dashboard (customizable grid, presets, live updates) · hide balances · settings incl. Advanced view · **encrypted export/import with passphrase slot (D-20, `14_…` §8): 6-word generator, Argon2id device benchmark, staged restore, SAF export (D-07)** | UX step-count tests; dashboard-equals-reporting tests; **TBK-17…23 pass (recovery claimed only after TBK-18/19)**; Argon2id parameters recorded; usability session #1 (SUS recorded as supplementary) |
| **P5** | Work, advances, calendar | Employers, pay rates, quick shift logging · payments with automatic settlement + advance offset · Income Advance Bridge · schedules · Financial Calendar · notifications without amounts | G-01 via UI; usability session #2 |
| **P6** | Debts, portfolio, currencies and digital assets | Debts · investments and **digital assets** (separate tabs; buy/sell/swap/transfer-with-fee/receive; precision per asset; timestamped prices; current + historical valuation) · currencies/assets/prices screen · optional price feed (if D-14 approved) | G-02, G-03, G-04, G-07, G-08 via UI; precision tests |
| **P7** | Analytics, planning, reports | Analytics hub with interactive charts (scrub haptics, drill-down) · statements · budgets · goals/allocations · forecast scenarios · deterministic insights · global search · exports | Insight source-citation tests; search benchmark; usability session #3 |
| **P8** | Backup and Google Drive | **Block Store verification spike first (TBK-16)** · additional recovery methods per D-03 (reusing the P4 `.mfbk` format and restore pipeline) · local outbox · Drive auth + REST + verification + versions + retention · scheduled backup (D-02) | TBK-01…16 pass; real Drive round trip and restore on a second device or after data clear |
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

| Phase | Rev 0 | Rev 1 | **Rev 2** | Why it changed (Rev 2) |
|---|---|---|---|---|
| P1 Foundation + UX system | 6–9 | 8–12 | **8–12** | — (benchmark harness was already included) |
| P2 Ledger and reporting core | 12–16 | 16–22 | **17–24** | D-19: weighted-average FX relief and replay; TFX-01…08; G-09 |
| P3 Secure persistence | 10–14 | 9–13 | **9–13** | — |
| P4 Core app flows | 12–16 | 15–20 | **19–26** | D-20 moved from P8: archive writer/reader, passphrase slot, generator, Argon2id benchmark, staged restore, TBK-17…23 |
| P5 Work, advances, calendar | 12–16 | 13–17 | **13–17** | — |
| P6 Debts, portfolio, digital assets | 12–16 | 15–21 | **15–21** | — |
| P7 Analytics, planning, reports | 12–17 | 14–19 | **14–19** | — |
| P8 Backup and Drive | 12–16 | 14–19 | **12–17** | Format, passphrase method and restore pipeline now come from P4 |
| P10 Hardening and release | 8–12 | 9–13 | **9–13** | — |
| **Subtotal (without AI)** | 96–132 | 113–156 | **116–162** | |
| Contingency (20%) | 19–26 | 23–31 | **23–32** | |
| **Total (without AI)** | 115–158 | 136–187 | **139–194** | ≈ **6.6–9.2 months** for one full-time developer (21 working days/month) |
| P9 Optional AI | 6–9 | 6–9 | 6–9 | unchanged |

**On AI-assisted execution:** code generation is not the bottleneck. These are:

- CI round-trips for Android builds (impossible in this container);
- your review at each gate;
- device testing on the S25 Ultra.

P1 will measure real cycle time, and P2–P10 will be re-estimated at the P1 gate. No compressed calendar figure is invented before that.

## 3. Product-owner actions required *(Rev 2)*

| When | Action |
|---|---|
| Before P1 | Confirm that Phase 0 is approved, so that `main` can be created from the approved commit |
| Before P1 | Make the repository private (Settings → General → Danger Zone → Change visibility). The API route was refused (HTTP 403) |
| Before P1 | After `main` is pushed: set it as the default branch and protect it (Settings → Branches) |
| By the end of P1 | Create the release keystore offline and add it as GitHub Actions secrets (B-4). **Losing the signing key means future updates cannot install over the app** |
| P4 | Run the Argon2id benchmark and the TBK-19 reinstall restore on the S25 Ultra (and a second device if available) |
| P8 | Google Cloud project, OAuth consent screen, Android OAuth client (package name + signing SHA-1); add your account as a test user. Run the Block Store spike (TBK-16) on the S25 Ultra and a second device. Answer Q-01…Q-03 |
| Each phase gate | Install the CI APK on the S25 Ultra; run the benchmark protocol (`12_…` §6.4), the short manual checklist and the usability tasks; merge the phase PR |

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
| R-10 | ~~An earlier master prompt may exist~~ | — | — | **Closed (Rev 2):** Q-09 closed by the owner; the specification authority is TD-055 |
| R-11 | Chart library maturity (latest Vico on Maven is a pre-release) | Medium | Low | Pin last stable; fallback to custom Compose Canvas charts |
| R-12 | Owner availability for device tests delays gates | Medium | Medium | Short checklists; batched device tests |
| R-13 | **Block Store behaviour unverified** (E2EE, restore paths incl. Samsung Smart Switch) | Medium | High (recovery) | Not adopted until the TBK-16 spike passes; Option B keeps a second method |
| R-14 | **minSdk 36 limits the audience** to Android 16+ devices (a small share of phones in Iraq in 2026) | Certain | Low for personal use / High for distribution | Owner decision; lowering minSdk later is possible but costs backport work and tests |
| R-15 | Room 2.8 support for `openHelperFactory` with SQLCipher not confirmed from release notes | Low | Medium | Both SQLCipher routes exist (`SupportOpenHelperFactory`, `SQLCipherDriver` — verified in the AAR); P3 spike |
| R-16 | Ambitious UX targets increase scope and polish time | Medium | Medium | Budgets are measurable; usability gates prioritise fixes; included in the re-estimate |
| R-17 | Digital-asset price data quality (stale/wrong manual prices) | Medium | Medium | Timestamps, staleness flags, trade-derived prices, optional feed (D-14) |
| R-18 | FX policy mistaken for IFRS/IAS 21 compliance *(Rev 2)* | Low | Medium | Labelled a management-accounting policy in the docs and the Help text; a standards review is needed before any such claim |
| R-19 | Owner forgets the backup passphrase *(Rev 2)* | Medium | Critical (backups unrecoverable) | 6-word generated default with re-entry and test-unwrap; the local device keeps working; D-03 at P8 can add a second method |

## 5. Change control

After P0 approval, any change to an approved decision is recorded in `TECHNICAL_DECISIONS.md` (new entry, old one marked superseded) and reflected in the traceability matrix before it is implemented.
