# PROJECT_STATUS.md

| Field | Value |
|---|---|
| Project | MAHDI FINANCE (native Android personal finance) |
| Current phase | **Phase 0 — Engineering blueprint, Revision 1** |
| Phase status | **Revision 1 delivered — awaiting product-owner approval** |
| Implementation started | **No** (by rule: not before Phase 0 approval). The repository contains no application code. |
| Target device / SDK | Galaxy S25 Ultra, Android 17 · minSdk 36 · compileSdk 37 · targetSdk 37 |
| Last updated | 2026-12-14 |

## Phase gates

| Phase | Name | Status |
|---|---|---|
| P0 | Blueprint | Revision 1 delivered, awaiting approval |
| P1 | Foundation and toolchain | Not started |
| P2 | Ledger and reporting core | Not started |
| P3 | Secure persistence | Not started |
| P4 | Core app flows | Not started |
| P5 | Work, advances, calendar | Not started |
| P6 | Debts, investments, digital assets, FX | Not started |
| P7 | Analytics, planning, reports | Not started |
| P8 | Backup and Google Drive | Not started |
| P9 | Optional AI | Not started (optional) |
| P10 | Hardening and release | Not started |

Estimate (Revision 1): **136–187 working days** including contingency (P9 not included). The basis is in `docs/blueprint/11_…` §2.

## History

| Date | Event |
|---|---|
| 2026-12-13 | Phase 0 delivered (commit `b52470e`) |
| 2026-12-14 | Owner decisions D-03, D-04, D-06, D-08, UX; `MASTER_PROMPT.md` pushed by owner (`9c0b553`) |
| 2026-12-14 | Phase 0 Revision 1 delivered — change report `docs/blueprint/PHASE0_REVISION_1.md` |

## Delivered in Phase 0 (current revision)

- **Specification sources:**
  - `docs/spec/ADDENDUM_v1.0.md`
  - `docs/spec/MASTER_PROMPT.md` (same text as the addendum)
  - `docs/spec/OWNER_DECISIONS_2026-12-14.md`
- **Blueprint:** `docs/blueprint/00`–`14`, comprising:
  - architecture, ERD, chart of accounts and accounting workflows;
  - financial position, precision and FX;
  - navigation, screens and design; security; backup and Drive;
  - intelligence rules; test strategy; phase plan, estimates and risks;
  - **new:** UX and interaction design (12), currencies and digital assets (13), backup recovery options (14).
- **Governance files:**
  - this file;
  - `TECHNICAL_DECISIONS.md` (TD-001…TD-045; D-01…D-18 status summary);
  - `TEST_REPORT.md` (E-01…E-21);
  - `REQUIREMENTS_TRACEABILITY.md` (121 requirements).

## Feature status

No feature is implemented. Of the 121 requirements:

- 110 DESIGNED
- 5 DONE (documentation or verification only)
- 3 PENDING/BLOCKED
- 3 standing rules

None is IMPLEMENTED or VERIFIED.

## Blockers and open items

| # | Item | Owner | Blocks |
|---|---|---|---|
| B-01 | Approval of Revision 1. Decisions awaiting approval: D-01, D-02, D-05, D-07, D-10–D-13, D-15–D-18 | Product owner | All implementation |
| B-02 | Q-09: does an earlier master prompt exist? The pushed `MASTER_PROMPT.md` is the addendum text. Q-10: approve the proposed phases | Product owner | REQ-GOV-01 |
| B-03 | D-03 recovery option (Q-01…Q-03) | Product owner | P8 design freeze (not P1) |
| B-04 | D-09 chart direction (Q-07); D-14 price feed (Q-05); Q-04 stablecoins; Q-06 on-chain sync; Q-08 minSdk 36 consequence | Product owner | P6/P7 details (not P1) |
| B-05 | Android SDK and emulator unavailable in this container | Environment | Local Android builds; resolved by GitHub Actions (D-11) |
| B-06 | Google Cloud OAuth client for Drive; Block Store device spike (TBK-16) | Product owner | P8 only |

## Next actions after approval

1. Record approved decisions as **Accepted** in `TECHNICAL_DECISIONS.md`.
2. Start P1:
   - Gradle skeleton (AGP 9.5.x, minSdk 36 / target 37);
   - CI workflow (API 36/37 emulators, 16 KB check);
   - design system and motion tokens;
   - i18n;
   - navigation shell;
   - `:core:money` with `Money` and `AssetQuantity`, plus tests.
3. At the P1 gate, re-estimate P2–P10 using measured cycle time.
