# PROJECT_STATUS.md

| Field | Value |
|---|---|
| Project | MAHDI FINANCE (native Android personal finance) |
| Current phase | **Phase 0 — Engineering blueprint, Revision 2** |
| Phase status | **Revision 2 delivered. Owner gate decisions recorded; one owner approval pending (D-19 final)** |
| Implementation started | **No** (by rule: not before Phase 0 approval). The repository contains no application code. |
| Target device / SDK | Galaxy S25 Ultra, Android 17 · minSdk 36 · compileSdk 37 · targetSdk 37 |
| Last updated | 2026-12-14 |

## Phase gates

| Phase | Name | Status |
|---|---|---|
| P0 | Blueprint | Revision 2 delivered; Phase 1 gates in `00_…` §8 |
| P1 | Foundation and toolchain | Not started — **not ready** (D-19 final approval; repository privacy) |
| P2 | Ledger and reporting core | Not started |
| P3 | Secure persistence | Not started |
| P4 | Core app flows (+ passphrase export/import, D-20) | Not started |
| P5 | Work, advances, calendar | Not started |
| P6 | Debts, investments, digital assets, FX | Not started |
| P7 | Analytics, planning, reports | Not started |
| P8 | Backup and Google Drive | Not started |
| P9 | Optional AI | Not started (optional) |
| P10 | Hardening and release | Not started |

Estimate (Revision 2): **139–194 working days** including contingency (P9 not included); phases approved (Q-10). The basis is in `docs/blueprint/11_…` §2.

## History

| Date | Event |
|---|---|
| 2026-12-13 | Phase 0 delivered (commit `b52470e`) |
| 2026-12-14 | Owner decisions D-03, D-04, D-06, D-08, UX; `MASTER_PROMPT.md` pushed by owner (`9c0b553`) |
| 2026-12-14 | Phase 0 Revision 1 delivered — change report `docs/blueprint/PHASE0_REVISION_1.md` |
| 2026-12-14 | Owner gate decisions (`docs/spec/OWNER_DECISIONS_2026-12-14_GATES.md`): Q-09 closed; Q-10, B-1…B-5, B-8, B-9 approved; B-7, B-10, B-11, P4 conditionally approved |
| 2026-12-14 | Phase 0 Revision 2: conditions documented (precision model and FX policy, trigger guarantee, P4 key path and recovery design, benchmark protocol); decisions recorded individually |

## Delivered in Phase 0 (current revision)

- **Specification sources:**
  - `docs/spec/ADDENDUM_v1.0.md`
  - `docs/spec/MASTER_PROMPT.md` (same text as the addendum)
  - `docs/spec/OWNER_DECISIONS_2026-12-14.md`
  - `docs/spec/OWNER_DECISIONS_2026-12-14_GATES.md` (Rev 2)
- **Blueprint:** `docs/blueprint/00`–`14`, comprising:
  - architecture, ERD, chart of accounts and accounting workflows;
  - financial position, precision and FX;
  - navigation, screens and design; security; backup and Drive;
  - intelligence rules; test strategy; phase plan, estimates and risks;
  - **new:** UX and interaction design (12), currencies and digital assets (13), backup recovery options (14).
- **Governance files:**
  - this file;
  - `TECHNICAL_DECISIONS.md` (TD-001…TD-055; D-01…D-20 status; the 26 B-11 items individually);
  - `TEST_REPORT.md` (E-01…E-24);
  - `REQUIREMENTS_TRACEABILITY.md` (141 requirements).

## Feature status

No feature is implemented. Of the 141 requirements:

- 125 DESIGNED
- 7 DONE (documentation or verification only)
- 4 PENDING: REQ-GOV-03, REQ-OWN-25, REQ-OWN-26 (D-19 final approval), REQ-OWN-33 (repository privacy)
- 5 standing rules

None is IMPLEMENTED or VERIFIED.

## Blockers and open items

| # | Item | Owner | Blocks |
|---|---|---|---|
| B-01 | Final approval of D-19: precision model (`05_…` §5) and FX policy (`05_…` §6a) | Product owner | **Phase 1** (`:core:money` implements it) |
| B-02 | Make the repository private (B-2). The API change was refused (HTTP 403, proxy) | Product owner (GitHub Settings) | **Phase 1** (approved decision not yet applied) |
| B-03 | Create `main` from the approved Phase 0 commit (B-3); owner sets it as default and protects it | Assistant after B-01; then owner | Phase 1 branch |
| B-04 | Release signing key offline + Actions secrets (B-4) | Product owner | End of P1 |
| B-05 | Android SDK and emulator unavailable in this container | Environment | Resolved by GitHub Actions (D-11) |
| B-06 | Deferred by owner: D-02, D-03 additions and Q-01…Q-03 (P8); D-09 / Q-07 (P7); D-14 / Q-05 (P6); Q-04 (P2/P6) | Product owner | Those phases only |
| B-07 | Google Cloud OAuth client for Drive; Block Store device spike (TBK-16) | Product owner | P8 only |

## Next actions after B-01 and B-02

1. Push `main` from the approved Phase 0 commit.
2. Open the P1 branch and its PR. Scope: `11_…` §1 P1:
   - Gradle skeleton (AGP 9.5.x, minSdk 36 / target 37);
   - CI workflow (API 36/37 emulators, 16 KB check);
   - design system and motion tokens;
   - i18n;
   - navigation shell;
   - benchmark harness (`12_…` §6.4);
   - `:core:money` with `Money` and `AssetQuantity`, with the P-1…P-7 tests.
3. At the P1 gate, re-estimate P2–P10 using measured cycle time.
