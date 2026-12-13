# Specification sources

| File | Status | Authority |
|---|---|---|
| `ADDENDUM_v1.0.md` | Present (verbatim copy) | Highest — overrides conflicting master-prompt decisions |
| `MASTER_PROMPT.md` | **Missing** | Base requirements, superseded where the addendum conflicts |

## Gap: the original master prompt is not in this repository

The addendum refers to "the original MAHDI FINANCE master prompt" and to
"the approved project phases". Neither was available when Phase 0 was written
(the repository was empty). Consequences:

1. The Phase 0 blueprint is derived from the addendum alone, plus explicitly
   labelled assumptions (see `docs/blueprint/00_PHASE0_OVERVIEW.md`, section
   "Assumptions").
2. The phase plan in `docs/blueprint/11_PHASE_PLAN_AND_ESTIMATES.md` is a
   **proposal**. If the master prompt defines different phases, those win and
   the plan will be re-mapped.
3. Any master-prompt feature not named in the addendum (for example specific
   report types or modules) is not yet in the traceability matrix.

**Action for the product owner:** add the master prompt as
`docs/spec/MASTER_PROMPT.md`. Phase 0 will then be re-checked against it and
the traceability matrix extended before implementation starts.
