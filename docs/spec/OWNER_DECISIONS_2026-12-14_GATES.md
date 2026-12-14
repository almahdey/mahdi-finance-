# Owner decisions — Phase 0 approval gates (2026-12-14)

The product owner's decision messages that followed Phase 0 Revision 1. They are copied **verbatim** and are not edited.

How they are applied: `TECHNICAL_DECISIONS.md` (D-xx summary, the B-11 table and TD-046…055, one record per decision) and `docs/blueprint/00_PHASE0_OVERVIEW.md` §4 and §7.

Code references used in these messages:

| Code | Meaning |
|---|---|
| B-1 … B-13 | Review items from the Phase 0 final review |
| Message 4 | Resolves D-19: model chosen by engineering under delegation; IQD recorded in whole dinars (TD-047, TD-056) |
| Item 1 … 26 | The 26 individual decisions listed under B-11, recorded one by one in `TECHNICAL_DECISIONS.md` (B-11 table) |

## Message 1 — Close specification search

> MAHDI FINANCE — CLOSE SPECIFICATION SEARCH
>
> The Master Prompt search is no longer a project priority.
>
> 1. Perform one final, limited search within the current repository.
> 2. If an original Master Prompt exists and is identical to the current Addendum, confirm that briefly and use the existing Addendum as the authoritative specification.
> 3. If no original Master Prompt exists, make no issue of it. Treat the current Addendum, approved decisions, and engineering specifications as the authoritative project specification.
> 4. Do not ask me to search other repositories, devices, chats, or external locations.
> 5. Do not create another report, issue, or investigation about the missing Master Prompt.
> 6. Close Q-09 as resolved using the rule above and update its status only when the next authorized documentation update occurs.
>
> Communication Rules
>
> - No progress narration.
> - No intermediate updates.
> - No explanations of routine operations.
> - No unnecessary questions.
> - Report only completed work, blockers, and decisions requiring my approval.
> - Keep all communication in concise English.
> - Minimize token consumption without compromising engineering quality.
>
> Project Priority
>
> Our objective is to build MAHDI FINANCE, not endlessly refine its paperwork.
>
> Stop spending time on the Master Prompt search. Focus on resolving the remaining essential engineering decisions and preparing the project for implementation.
>
> Do not start Phase 1 until the remaining mandatory approval gates are resolved. Do not interpret this instruction as approval of unrelated pending decisions.

## Message 2 — Owner decisions

> MAHDI FINANCE — OWNER DECISIONS
>
> Apply the following decisions:
>
> Approved
>
> - Q-10: Approve roadmap option B. Move minimal encrypted export/import to P4.
> - B-1: Approve GitHub Actions CI.
> - B-2: Approve making the repository private.
> - B-3: Approve creating "main" from the approved Phase 0 commit, with one branch and PR per phase. Owner merges at each phase gate.
> - B-4: Approve owner-controlled release signing key, stored offline and configured as a CI secret.
> - B-5: Approve D-01 Model B.
> - B-8: Approve FIFO by default, with optional weighted average per holding, and explicit digital-asset accounting rules.
> - B-9: Approve single-device operation with no multi-device sync in V1.
>
> Conditional Approval
>
> - B-7: The proposed FX method is acceptable in principle, but document its exact accounting treatment with numerical examples before marking it approved.
> - Q-10: P4 encrypted export/import must have a tested recovery mechanism. Do not depend on an unverified Google Block Store implementation.
>
> Not Yet Approved
>
> - B-10: Show me the actual numerical UX targets before requesting approval.
> - B-11: Do not treat this batch as one decision. List its individual decisions and assumptions in a compact table, identifying only items that materially affect architecture, security, accounting, cost, or scope.
>
> Backup Requirements
>
> Since encrypted export/import moves to P4:
>
> - Resolve the minimum recovery-passphrase design before implementing P4.
> - The backup must be restorable on a clean installation and a different device.
> - Test recovery without access to the original device's Android Keystore.
> - Never claim successful recovery until an actual restore test passes.
>
> Execution Rules
>
> - Q-09 is closed. Do not reopen or discuss the missing original Master Prompt.
> - Do not generate another broad review report.
> - Update the decision log only after the remaining decisions are resolved.
> - Do not start Phase 1 until the mandatory gates are resolved.
> - Keep communication concise. No progress narration or intermediate updates.
> - Report only completed actions, blockers, and decisions requiring my approval.

## Message 3 — Owner decisions (conditions)

> MAHDI FINANCE — OWNER DECISIONS
>
> Apply these decisions without starting implementation prematurely.
>
> 1. B-7 — Foreign Currency Accounting
>
> Approved conditionally.
>
> Approve weighted-average book cost per foreign-currency account, realized FX gains/losses, and display-only unrealized FX valuation.
>
> Before final approval, resolve this storage contradiction:
>
> - The proposed database stores IQD using Long minor units.
> - The FX specification requires IQD values rounded to three decimal places.
>
> Define one consistent precision model for:
>
> - Journal amounts.
> - Functional-currency values.
> - FX rates.
> - Intermediate calculations.
> - Display rounding.
>
> Provide numerical examples and reconciliation tests.
>
> Document this as the application's management-accounting policy. Do not claim full IAS 21 compliance without a separate standards review.
>
> 2. B-10 — UX Targets
>
> Approved conditionally.
>
> Keep the proposed interaction targets, but distinguish:
>
> - UI response latency.
> - Database and cryptographic initialization time.
> - End-to-end user task completion time.
>
> Define reproducible benchmarks on the actual S25 Ultra release build.
>
> Treat SUS as supplementary owner feedback, not an objective statistical measure.
>
> 3. B-11 — Technical Decisions
>
> Approve the 26 proposed decisions in principle, subject to the following clarifications:
>
> - Item 5: Demonstrate how balanced journal entries are guaranteed at transaction completion. SQLite triggers must not reject legitimate intermediate writes or permit unbalanced posted entries.
> - Item 11: Ensure the backup key architecture supports recovery without the original device or its Android Keystore.
>
> Record all other approved decisions individually, not as an undocumented blanket assumption.
>
> Do not change implementation scope beyond the listed proposals.
>
> 4. P4 — Backup and Recovery Design
>
> Approve the passphrase-based recovery architecture conditionally.
>
> Change the generated default from four random words to six randomly generated words.
>
> Requirements:
>
> - Approximately 77.5 bits of entropy from a uniform 7,776-word list.
> - Use Argon2id with a documented, benchmarked configuration.
> - Custom passphrases may be supported, but do not rely solely on a generic strength estimator as proof of entropy.
> - No dependency on Android Keystore or Google Block Store for the passphrase recovery path.
> - Restore must work on a clean installation and a different device.
> - Never replace existing data before validating the restored archive.
> - Wrong passphrases must fail without modifying existing data.
>
> Keep Block Store and optional Recovery Key decisions deferred to D-03 at P8.
>
> 5. Remaining Work
>
> Update the decision status only after the above clarifications are documented.
>
> Do not reopen Q-09.
>
> Do not start Phase 1 until all mandatory gates are resolved.
>
> Do not write progress updates or narrate routine work.
>
> Return only:
>
> - Final resolved decisions.
> - Remaining owner approvals, if any.
> - Whether Phase 1 is ready to begin.
>
> Keep the report concise.

## Message 4 — Precision and FX model (delegation; IQD in whole dinars)

> You have full technical responsibility for selecting the best financial precision and FX accounting model for MAHDI FINANCE.
>
> Use the actual supported currency units: IQD is recorded in whole dinars (no fils), while USD supports cents. Do not impose a fractional IQD unit.
>
> Choose and implement the most accurate, reliable, and maintainable approach for monetary storage, FX rates, intermediate calculations, rounding, and crypto quantities.
>
> Document your decisions, justify them briefly, and validate them with numerical test cases.
>
> Do not ask me to choose implementation details unless a genuine product-level decision is required.
