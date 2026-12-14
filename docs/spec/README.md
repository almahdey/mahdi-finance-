# Specification sources

| File | Status | Authority |
|---|---|---|
| `ADDENDUM_v1.0.md` | Present (verbatim copy, 2026-12-13) | Overrides conflicting master-prompt decisions |
| `MASTER_PROMPT.md` | Present since 2026-12-14 (owner commit `9c0b553`) — **its content is the Addendum v1.0, not a separate master prompt** (see below) | Same as the addendum |
| `OWNER_DECISIONS_2026-12-14.md` | Present (verbatim) | **Highest** for the items it decides (D-03, D-04, D-06, D-08, UX). It overrides both files above where it differs, e.g. it removes the mandatory Recovery Key |
| `OWNER_DECISIONS_2026-12-14_GATES.md` | Present (verbatim) | **Highest** for the gate decisions it records (Q-09 closed, Q-10, B-1…B-11, P4 recovery design) |

## Comparison of `MASTER_PROMPT.md` with the addendum (2026-12-14)

**Method.** Both files were normalised: Markdown markers removed, blank lines dropped, whitespace trimmed. They were then compared line by line with Python `difflib`.

| Measure | `ADDENDUM_v1.0.md` | `MASTER_PROMPT.md` |
|---|---|---|
| Non-empty normalised lines | 168 | 163 |
| SHA-256 (raw file) | `d842f61f…` | `801a4d1c…` |

**Result.** The two files differ in only one place: the 6-line provenance note that was added to the top of the addendum copy at Phase 0. Every requirement sentence, from §1 to §10, is identical, including "BEGIN WITH PHASE 0 ONLY".

**What this means**

1. `MASTER_PROMPT.md` adds **no new requirement**. The clause-by-clause audit in `REQUIREMENTS_TRACEABILITY.md` §0 confirms that all of its clauses were already traced.
2. Line 5 of the file reads: "This document supplements and overrides … the original MAHDI FINANCE master prompt". So the text itself points to an **earlier, separate document**, and that document is still not in the repository.
3. "Use the approved project phases" (§9) still has no phase definition in any source. The phase plan in `docs/blueprint/11_PHASE_PLAN_AND_ESTIMATES.md` was therefore proposed in Phase 0. It was **approved by the owner on 2026-12-14 (Q-10)**.

**Q-09: closed by the owner (2026-12-14).** The authoritative specification is the Addendum v1.0, the owner decisions above, and the approved engineering specifications in `docs/blueprint/`. Q-10 approved the phase plan in `11_…`, which therefore defines "the approved project phases".

The owner's file is kept exactly as committed. It has not been edited or reformatted.
