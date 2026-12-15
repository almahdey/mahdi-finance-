# CASH FLOW: design proposal, Phase 1 (for approval)

**Design and planning only.** No application code, database schema, financial logic, dependency
or build setting was changed. All pictures in `mockups/png/` are **mockups with illustrative
data**, generated from `mockups/*.py` and rendered by Chromium. They are not screenshots of
implemented screens.

## Executive summary

**Product.** CASH FLOW becomes a personal money command center built on one idea from its name:
money flows.

**Signature.** A gold **Now line** separates *recorded* money (lit teal water) from *expected* money
(dotted blue mist). The line appears on Home, Forecast and Activity, and in the logo and the
wordmark.

**Home** answers the first question in one number: money available to spend now (8,785,200 د.ع).
Around it:
- what is left after the next 30 days of bills;
- what is excluded because it is yours but not received (unpaid USD wages, work refunds, a loan);
- a liquidity river on a zero baseline;
- account "pools" that fill with their balance;
- net worth by how soon it becomes cash.

**Navigation.** An arc of five destinations (Investing, Activity, **Home**, Forecast, Planning)
around a gold Quick Add hub at bottom-centre. It is reachable with one thumb, and a standard bar
takes over automatically at large font sizes.

**Forecast** is a primary destination:
- conservative, realistic and optimistic paths;
- a user-set safety floor;
- warnings that name a cause, a date and a fix;
- a what-if simulator that never changes the recorded plan;
- sources and confidence stated as counts.

**Financial correctness first.** The proposal documents the root cause of the **multi-currency wage
defect** (D1) and designs the fix: a USD entitlement settled with IQD shows entitlement, received
amount, rate, covered, remaining and exchange difference, with no false overpayment and no double
counting. The existing double-entry engine, the 81 golden vectors, encryption and backup are kept;
the engine gains targeted additions, not a rewrite.

**Iraq Stock Exchange.** Prices are never invented.
- **v1:** a bundled company directory plus your own prices and dividends, each dated and sourced.
- **v2:** import of the official daily bulletin file.
- A live feed only with written permission. There is no official public API, and the ISX terms
  allow personal use only.

**Statement library.** Labelled and sourced (Qur'an, Nahj al-Balagha, al-Kafi, editorial), with a
verification method. A **verified sample of 40** is in `research/library_research.md`; reaching
1,000 is a reviewed content project.

**Plan.** About **240 engineering hours** in three releases:
- **R1:** Mon 4 Jan 2027;
- **R2:** Mon 18 Jan 2027;
- **R3:** Tue 2 Feb 2027.

All dates are Asia/Baghdad and assume approval today and a stable signing key; see `PROPOSAL.md`
§27.

## Contents

| File | What it is |
|---|---|
| `PROPOSAL.md` | The full proposal, sections 1–27, plus Appendix A (reviews and changes) |
| `mockups/png/00-brand.png` … `14-navigation.png` | 16 mockup boards: 36 phone screens (22 in Arabic, 14 in English) plus the brand board |
| `mockups/*.py`, `kit.css`, `render.cjs` | Generator for the mockups (sample data in `data.py`; numbers are computed, not typed) |
| `research/discovery.md` | Code inspection: root causes and constraints |
| `research/dir_*.md` | The three explored directions (ORBIT, OBSERVATORY, CURRENT) and the critique that selected CURRENT |
| `research/isx_research.md` | Iraq Stock Exchange data sources, licensing and delivery options, with cited URLs |
| `research/library_research.md` | Statement-library method, schema, the 40-entry sample, risks |
| `research/review_first_time_user.md`, `research/review_creative_director.md` | The two independent mockup reviews |

## Decisions requiring your approval

| # | Decision | Recommendation |
|---|---|---|
| D1 | Adopt the direction: liquidity river, gold Now line, account pools, arc navigation with automatic standard-bar fallback | Approve |
| D2 | Time direction in Arabic charts: past on the right, future on the left (the current app draws left-to-right) | Approve, and test with 5 users in week 1; one switch flips it if it fails |
| D3 | Name display: Latin "CASH FLOW" wordmark in both languages; Arabic line «مركز قيادة أموالك» | Approve |
| D4 | Keep the internal Android package id `com.mahdi.finance` (invisible to users) so updates keep data; revisit once before any store listing | Keep for now |
| D5 | Provide a **stable signing key** (secret renamed neutrally). Without it every update needs an uninstall, which loses data unless backed up. | Required, owner action |
| D6 | Allow screenshots by default (remove `FLAG_SECURE`), keeping "Block screenshots" as an option; this changes the security spec 07 §3 | Approve |
| D7 | Colour roles: retire green and red for in/out; teal = spendable, blue dotted = expected, coral = alerts only, gold = now and your action | Approve |
| D8 | Net worth values investments at your latest recorded price or valuation (labelled "includes estimates") instead of cost; reporting only, posting unchanged | Approve |
| D9 | ISX: v1 directory plus your own prices; v2 bulletin-file import. No internet permission (keeps the privacy promise). | Approve v1; decide v2 later |
| D10 | Add a separate display currency (IQD/USD) for totals; the accounting book currency stays fixed | Approve |
| D11 | Library: license one Qur'an English translation (Qarai recommended); name a scholar reviewer; allow network access to primary-text sites for verification; ship fewer verified items rather than 1,000 unverified | Approve the method; provide a reviewer |
| D12 | Changing an account's currency: direct only while the account has no records; otherwise a guided move to a new account (history never rewritten) | Approve |
| D13 | Receipt attachments: stored encrypted and included in backups (backups grow); size cap 2 MB per image after compression | Approve the cap |
| D14 | The wage exchange difference is recorded as a realised FX gain or loss (shown as «فرق سعر الصرف») | Approve |
| D15 | Simplifications in §23: Exchange merged into Transfer, Opening balance merged into New account, debts as people, advances inside Work, reimbursable as a toggle on Spend | Approve as a set |

## Agents, skills and tools actually used in this phase

**Agents** (independent subagents, each writing one report):
- three design-direction agents (ORBIT, OBSERVATORY, CURRENT);
- one critic, which compared them and recommended CURRENT narrowed;
- one Iraq Stock Exchange data-source researcher;
- one statement-library sourcing researcher;
- two mockup reviewers (a first-time non-accountant user; a critical creative director).

**Network limits during research.** The two research agents could not open the ISX or ISC sites
or the hadith pages directly in this environment. Their findings rest on search-engine extracts
and on Qur'an text cross-checked between two independent npm datasets, and each report says so.

**Skills.** The `frontend-design` skill's guidance (distinctive, non-template design) was invoked
earlier in this session and applied; the direction agents were told to load it if available,
which was not verified. The `dataviz` method (chart honesty, colour roles) informed the chart
rules. Its colour validator was **not** re-run on this proposal's palette; it was last run in the
previous redesign phase.

**Tools.**
- Python generator and Chromium (Playwright) rendering for the mockups.
- The app's own Phosphor icon paths and its bundled Readex Pro and Saira fonts.
- Code inspection of the repository (no changes).

## What is verified, and what is not

**Verified by computation in the generator:**
- every figure on the mockups from one sample book;
- the forecast numbers and the floor breach;
- the wage scenario arithmetic: 70 h × $25 = $1,750; 2,275,000 ÷ 1,300 = $1,750; FX −17,500.

**Verified by reading the code:** the root cause of D1 (`LedgerService.kt` WagePaymentForm,
`Workflows.wageSettlement`, `Forms.kt`).

**Not verified:**
- the exact back-navigation jump the owner saw: it needs a device repro (D2 in `PROPOSAL.md` §24);
- live ISX pages;
- the narrations in the library sample at verification level L2, read in a primary edition.
