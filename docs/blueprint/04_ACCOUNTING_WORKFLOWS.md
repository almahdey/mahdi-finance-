# 04 — Accounting Workflows

Basis: **accrual double-entry**, with a **separate cash-flow report** (Addendum §2).
Book currency in all examples: **IQD**, recorded in **whole dinars** (exponent 0, so 1,000 IQD is stored as `1000`). USD is stored in cents. Rounding and allocation follow `05_…` §5. *(Rev 3)*
Notation: `Dr` = debit, `Cr` = credit; `[USD 126.00 @1,310 → 165,060]` = transaction amount, rate, book amount.

## 0. Global invariants (each one is an automated test, see `10_TEST_STRATEGY.md`)

| ID | Invariant |
|---|---|
| INV-01 | Every POSTED entry balances in book currency: Σ Dr `book_amount` = Σ Cr `book_amount` (exact integer equality). |
| INV-02 | Every single-currency entry also balances in its transaction currency. |
| INV-03 | The trial balance at any date sums to zero. |
| INV-04 | Assets − Liabilities = Equity(book) = Opening Balance Equity + Σ Income − Σ Expense. |
| INV-05 | A TRANSFER or DIGITAL_TRANSFER entry contains no income/expense line on the moved amount/quantity. Allowed exceptions only: an explicit fee line (5920 fiat, 5925 network fee) and, when a fee is paid in a digital asset, the realized gain/loss (4331/5931) on the **fee quantity only** (W-24). *(Rev 1: widened for W-24.)* |
| INV-06 | Each COMPLETED work session has exactly one net accrual (accrual minus reversals); PLANNED and CANCELLED sessions have none. |
| INV-07 | Expected items (planned sessions, scheduled occurrences, forecasts) have no journal lines until confirmed. |
| INV-08 | Allocations (goals and budgets) change no account balance. |
| INV-09 | Each investment account's book balance equals the remaining book cost of its open lots. |
| INV-10 | Realized gain/loss on a sale = net proceeds (book) − carrying value relieved (book). |
| INV-11 | Cash-flow net change = change in cash-class balances (book) + FX effect line. |
| INV-12 | Net Worth (market) = Net Worth (book) + unrealized investment result + unrealized FX result. |
| INV-ADV | An ADVANCE_RECEIPT changes Net Worth by exactly 0 and touches no income account. |
| INV-13…15 | Edit/version invariants (see W-20). |

---

## W-01 Opening balances

| Situation | Entry |
|---|---|
| Bank A holds 5,000,000 at start | Dr 1120-A Bank A 5,000,000 / Cr 3100 Opening Balance Equity 5,000,000 |
| Credit card already owes 200,000 | Dr 3100 Opening Balance Equity 200,000 / Cr 2110-C Credit Card 200,000 |
| Holds USD 1,000 cash, rate 1,310 | Dr 1110-USD [USD 1,000.00 @1,310 → 1,310,000] / Cr 3100 1,310,000 |

Opening balances are never income. They do not appear in the income statement or the cash-flow statement; they form the opening cash.

## W-02 Income earned and received at the same time

Use this for freelance income paid on delivery, a gift, or a salary under "simplified salary mode" where the pay date falls inside the earning period.

`Dr 1120-A Bank A 400,000 / Cr 4200 Freelance Income 400,000`

**Double-count guard:** if the income account is `4110-*` (wages from employer X) **and X has an open employment receivable**, the posting engine rejects the entry with `POSSIBLE_DOUBLE_RECOGNITION`. The UI then offers "Record as wage payment (W-05)". Posting it as new income anyway requires an explicit override with a reason, and the entry is flagged in reports.

## W-03 Expense

| Paid by | Entry |
|---|---|
| Cash/bank | Dr 5300 Food 75,000 / Cr 1110-IQD Cash 75,000 |
| Credit card | Dr 5300 Food 150,000 / Cr 2110-C Credit Card 150,000 |
| Bill recorded now, paid later | Dr 5200 Utilities 90,000 / Cr 2130 Bills Payable 90,000 → later Dr 2130 / Cr Bank (TRANSFER-like, no P&L) |

## W-04 Work session completed (earned, unpaid) — §2 required

Session: Employer A, 8 h × 25,000/h = 200,000.

`Dr 1210-A Employment Receivable — A 200,000 / Cr 4110-A Wage Income — A 200,000`

| Session state | Journal effect |
|---|---|
| PLANNED | **None.** Appears only in the calendar and in Forecast Cash. (§2: "expected income without completed work must not create earned income or available cash") |
| COMPLETED | One accrual entry (above). `work_session.accrual_entry_id` set. |
| CANCELLED from PLANNED | None. |
| CANCELLED after COMPLETED | Handled as a delete (W-20). If payments are linked, the user answers one plain-language question about the paid amount (advance / bonus / refund). |
| Amount edited after COMPLETED | Seamless edit (W-20): mirror + new accrual. Settlements are re-linked automatically. |

## W-05 Employer pays earned wages — §2 required

Employer A pays 1,000,000 into Bank A for 5 completed sessions.

`Dr 1120-A Bank A 1,000,000 / Cr 1210-A Employment Receivable — A 1,000,000`

A `settlement` row links the payment line to each session's receivable line. FIFO by session date is the default, and the user can pick specific sessions. **Wage Income is untouched**, so income is recognized exactly once (at W-04).

- **Partial payment:** settles the oldest sessions first; the remainder stays open.
- **Overpayment** (payment > open receivable for that employer): the excess **is never auto-classified as income**. The user must choose one of:
  - (a) advance for future work → Cr 2120-A
  - (b) bonus actually earned → Cr 4120
  - (c) error/refundable → Cr 1230 or 2130
- **Never paid:** write off with Dr 5950 Bad Debts / Cr 1210-A. Income is not reversed, because the work was performed; non-collection is a loss.

## W-06 Income advance received — §2 required

1 April: Employer A advances 300,000 cash before the work is done.

`Dr 1110-IQD Cash 300,000 / Cr 2120-A Income Advance Liability — A 300,000`

| Metric | Effect |
|---|---|
| Income | 0 (never income — INV-ADV) |
| Assets | +300,000 |
| Liabilities | +300,000 |
| Net Worth | **0** (not duplicated) |
| Available Cash | +300,000 cash, minus the repayment if it is a near-term cash commitment (see `05_…` §2) |
| Cash flow | Financing inflow +300,000 |

## W-07 Wage payment settled net of the advance (offset)

This is the common real-world case. Employer A owes 1,000,000 for work done (W-04 × 5) and deducts the 300,000 advance, so it transfers 700,000.

```
Dr 1120-A  Bank A                               700,000
Dr 2120-A  Income Advance Liability — A          300,000
    Cr 1210-A  Employment Receivable — A                   1,000,000
```

This compound entry is mathematically identical to the two separate §2 entries, combined:

- "earned wages received": Dr Cash 1,000,000 / Cr Receivable 1,000,000
- "advance repaid": Dr Advance Liability 300,000 / Cr Cash 300,000

Two settlement rows record it: payment line → receivable lines (700,000), and advance line ↔ receivable lines (300,000, type OFFSET).

## W-08 Advance repaid in cash (separately) — §2 required

`Dr 2120-A Income Advance Liability — A 300,000 / Cr 1110-IQD Cash 300,000` → Financing outflow 300,000. Income is unaffected.

### Worked scenario: one month with Employer A (opening balances zero)

| Date | Event | Entry | Cash+Bank | Receivable | Advance liab. | Wage income (cum.) | Net worth |
|---|---|---|---|---|---|---|---|
| 1 Apr | Advance received | W-06 | 300,000 | 0 | 300,000 | 0 | **0** |
| 2–6 Apr | 5 sessions completed | W-04 ×5 | 300,000 | 1,000,000 | 300,000 | 1,000,000 | 1,000,000 |
| 10 Apr | Net payment 700,000 | W-07 | 1,000,000 | 0 | 0 | 1,000,000 | 1,000,000 |

**Statements for April**

| Income statement (accrual) | |
|---|---|
| Wage income — A | 1,000,000 |
| **Surplus** | **1,000,000** |

| Cash-flow statement (direct, actual cash) | |
|---|---|
| Operating: wages collected from A | +700,000 |
| Financing: income advance received | +300,000 |
| **Net change in cash** | **+1,000,000** |
| *Non-cash disclosure: advance of 300,000 offset against wages receivable* | |

Checks: the net cash change of 1,000,000 equals the change in Cash + Bank (INV-11); net worth equals surplus (INV-04); the advance never reached income (INV-ADV).

### Income Advance Bridge — calculations (§2 required interface)

Per source (employer/person) and in total:

| Measure | Formula | April 3 example |
|---|---|---|
| A — Advance outstanding | Liability 2120-X balance | 300,000 |
| R — Earned, unpaid | Receivable 1210-X balance | 400,000 (2 sessions) |
| Covered by earned work | min(A, R) | 300,000 |
| Uncovered advance | max(0, A − R) | 0 |
| E — Expected, not yet earned (**forecast, separate**) | Σ planned sessions × rate | 600,000 (3 planned) |
| Status | COVERED if R ≥ A; PARTIAL if 0 < R < A; UNCOVERED if R = 0 | COVERED |
| Net-worth effect of the advance | always 0 (displayed explicitly) | 0 |

E is displayed in the forecast style (see `06_…`). It is never added to A or R, and it never counts as cover.

## W-09 Investment purchase — §2 required

Buy 10 units of Fund F at USD 12.50 plus a USD 1.00 fee, from Bank-USD; rate 1,310. Fees are capitalized into cost.

`Dr 1320-F Fund F [USD 126.00 @1,310 → 165,060] / Cr 1120-USD Bank USD [USD 126.00 @1,310 → 165,060]`

This creates Lot 1: quantity 10, cost USD 126.00, book 165,060.

A later buy of 10 units at USD 14.00 + 1.00 fee, rate 1,320, creates Lot 2: USD 141.00, book 186,120.

## W-10 Investment sale — realized gain/loss — §2 required

Sell 15 units at USD 15.00, fee USD 1.00, so net proceeds are USD 224.00. Rate on sale date 1,315 → book 294,560.

**FIFO relief:** Lot 1 fully (USD 126.00 / 165,060) plus 5/10 of Lot 2 (USD 70.50 / 93,060) = **USD 196.50 / 258,120 carrying value**.

```
Dr 1120-USD Bank USD            [USD 224.00 @1,315 → 294,560]
    Cr 1320-F Fund F            [USD 196.50 carrying → 258,120]
    Cr 4330 Realized Gains      [IQD 36,440 → 36,440]
```

Book check: 294,560 = 258,120 + 36,440 ✓ (INV-01, INV-10). This is a multi-currency entry, so INV-02 does not apply.

Remaining position: Lot 2, 5 units, USD 70.50, book 93,060, which equals the Fund F book balance (INV-09).

If the result is negative, the difference goes to Dr 5930 Realized Losses instead.

**Weighted-average alternative** (per-holding setting): average book cost 351,180 / 20 = 17,559 per unit. Relief for 15 units = 263,385, so the gain = 294,560 − 263,385 = 31,175. Remaining book cost = 87,795.

Optional analytics (not posted): split the realized result into price and FX components.

- Price: USD (224.00 − 196.50) × 1,315 = 36,162.5
- FX: 196.50 × 1,315 − 258,120 = 277.5
- Sum: 36,440 ✓

## W-11 Investment cash returns (dividends and interest)

`Dr 1120-USD Bank USD [USD 2.00 @1,305 → 2,610] / Cr 4310 Dividends [USD 2.00 @1,305 → 2,610]`

These are cash returns, reported separately from realized gains (4330) and from unrealized valuation (W-12).

## W-12 Unrealized valuation — **no journal entry** — §2 required

On 30 April the price is USD 16.00 and the rate 1,300. Market value = 5 × 16.00 = USD 80.00 → 104,000.

Unrealized result = 104,000 − 93,060 = **+10,940** (in USD terms: 80.00 − 70.50 = +9.50).

This figure is computed by `:core:reporting` from `asset_price` + `fx_rate` and shown on its own line ("Unrealized"). It never goes through income, never mixes with W-10 realized gains or W-11 cash returns, and is never posted.

The investment performance report therefore has three separate columns: **Cash returns | Realized | Unrealized**.

## W-13 Transfer between owned accounts — §2 required

| Case | Entry | P&L effect |
|---|---|---|
| Same currency | Dr 1130-W Wallet 1,000,000 / Cr 1120-A Bank A 1,000,000 | None |
| With fee charged by the bank | Dr 1130-W 1,000,000; Dr 5920 Fees 5,000 / Cr 1120-A 1,005,000 | Only the explicit fee (a real cost) |
| Credit card repayment | Dr 2110-C Credit Card 150,000 / Cr 1120-A 150,000 | None (the expense was recognized at purchase) |

INV-05 is enforced by the posting matrix in `03_…` §5.

## W-14 Currency exchange (FX conversion)

| Case | Entry |
|---|---|
| One leg is book currency: buy USD 1,000 for 1,320,000 IQD at a money changer | Dr 1110-USD [USD 1,000.00 @1,320 → 1,320,000] / Cr 1110-IQD 1,320,000. The deal rate is saved to `fx_rate` (source TRANSACTION). No gain or loss. |
| Neither leg is book currency: USD 500.00 → EUR 460.00; EUR rate 1,420; the USD account's weighted-average book value is 1,315 per USD *(Rev 2)* | Dr 1110-EUR [EUR 460.00 @1,420 → 653,200]; Dr 5940 FX Loss 4,300 / Cr 1120-USD [USD 500.00 → 657,500 relieved at average book value] |

## W-15 Foreign-currency receivable settled at a different rate (realized FX)

- Accrual on 5 March at 1,310: Dr 1210-B [USD 500.00 → 655,000] / Cr 4110-B [USD 500.00 → 655,000].
- Paid on 20 March at 1,320:

```
Dr 1120-USD Bank USD          [USD 500.00 @1,320 → 660,000]
    Cr 1210-B Receivable      [USD 500.00 carrying → 655,000]
    Cr 4400 Realized FX Gain  [IQD 5,000]
```

Rule — FX management-accounting policy (`05_…` §6a, D-19; supersedes the Phase 0 "spot rate on both sides" rule):

- **Open-item accounts** (receivables, advances, loans) are relieved at their historical carrying book value, so FX gain or loss is realized at settlement.
- **Foreign-currency cash, bank and wallet accounts** are carried at a weighted-average book value per account. Outflows relieve book value proportionally; an outflow that empties the account relieves all of it. The difference against the transaction-date value is realized FX (4400/5940). Unrealized FX on remaining balances is computed for display only, never posted.
- **Examples elsewhere in the blueprint** (W-09, W-10, W-21 and others) assume the paying foreign-currency account's average book rate equals the stated day rate, so no FX line appears. In real use, the difference posts as realized FX under this rule.

## W-16 Debt — borrowed

| Event | Entry |
|---|---|
| Borrow 2,000,000 from person X | Dr 1110-IQD Cash 2,000,000 / Cr 2140-X Loan Payable 2,000,000 |
| Installment 550,000 = 500,000 principal + 50,000 interest | Dr 2140-X 500,000; Dr 5910 Interest 50,000 / Cr 1120-A 550,000 |
| Interest-free loan (qard hasan) installment | Dr 2140-X / Cr Cash (principal only) |

## W-17 Debt — lent

| Event | Entry |
|---|---|
| Lend 1,000,000 to person Y | Dr 1220-Y Loan Receivable / Cr Cash 1,000,000 |
| Collect 400,000 | Dr Cash / Cr 1220-Y 400,000 |
| Write off the remaining 600,000 | Dr 5950 Bad Debts / Cr 1220-Y 600,000 |

## W-18 Scheduled and expected items

Recurring bills, expected salary dates, debt installments and advance repayments are `schedule_rule`s that generate `scheduled_occurrence`s with status PENDING.

- They appear in the Financial Calendar, in the commitments part of Available Cash (outflows only), and in Forecast Cash.
- **They post nothing.** The user taps *Confirm*, which opens the pre-filled Quick Add form, and the normal workflow posts the entry. Auto-posting is not offered in v1.

## W-19 Allocations to goals and budgets — **no journal entry**

Example: "Reserve 500,000 from Bank A for Goal: Car" creates an `allocation` row. The Bank A balance stays 5,000,000 and Net Worth is unchanged (INV-08). Available Cash decreases by 500,000 and Allocated Funds increases by 500,000 (see `05_…`). Releasing the allocation sets `released_at`.

## W-20 Seamless edit and delete (engine side of D-06, revised 2026-12-14)

The user experience is "Edit → change → Save" (`12_…` §4). Internally, posted journal entries remain immutable (TD-006, DB triggers), and everything below runs in **one database transaction**.

### Data model

- **`txn`** — the *logical transaction* the user sees: id, uuid, user-facing type, `current_version`, timestamps, `deleted_at`.
- **`txn_version`** — one row per saved state:
  - `form_snapshot_json`: the exact form fields the user entered. "Edit" re-opens the form from this, so the user never sees journal lines.
  - `entry_id`: the journal entry produced from that snapshot.
  - `reversal_entry_id`: the entry that cancelled it, if it was later edited or deleted.
  - `reason`: CREATE / EDIT / DELETE / UNDO / CASCADE.
  - `diff_json`: the human-readable field changes.
- Every `journal_entry` carries `txn_id` and `is_system_correction` (1 for automatic reversals).

### Edit algorithm

1. Load `form_snapshot` of the current version → user edits → new snapshot.
2. Build the new draft with the **same workflow template** as creation (W-01…W-26) → validate.
3. Build the **exact mirror** of the current entry: same date as the original, same `amount_minor` and `book_amount_minor`. No re-conversion at today's rate (§3). Flag it `is_system_correction = 1`.
4. Post the mirror, then the new entry.
5. **Re-link dependants:**
   - **Settlements:** re-pointed to the new receivable/advance lines when the amounts allow. If a paid amount now exceeds the new amount, the UI asks the single plain-language question in `12_…` §4.
   - **Lots:** if the edited transaction touches an asset account, **replay** that `(asset, account)` from min(old date, new date). Every later disposal whose carrying value changes is reversed and re-posted automatically, with reason CASCADE. If a later disposal would exceed the available quantity, Save is blocked with a plain-language message.
   - **Receivable FX differences** (W-15) and scheduled-occurrence links are recomputed or re-linked.
6. Write the `txn_version` row, `audit_log` (old → new field values), and bump `data_generation`.
7. Commit. On any failure the transaction rolls back and nothing changes.

### Delete, undo and visibility

- **Delete:** steps 3–6 without a new entry; `txn.deleted_at` is set. **Undo** (10 s) creates a new version from the previous snapshot. It does not delete anything; it is another append.
- **Reports** sum all posted lines. An original plus its mirror nets to zero, so every report equals "current versions only". A property test asserts this (INV-13).
- **Lists** show `txn` rows (current versions). Correction entries are hidden unless **Advanced view** is on, which shows the versions, the journal lines and the audit history.
- **Date semantics:** the mirror is dated on the original date, so history is *corrected*, which is the natural meaning of "edit". "Reverse today" (leaving past reports unchanged) remains available only in Advanced view.

Additional invariants:

| ID | Invariant |
|---|---|
| INV-13 | For every report and every date, totals over all posted lines = totals over current `txn_version` entries only. |
| INV-14 | Each `txn` has exactly one non-reversed entry (or none if deleted). |
| INV-15 | After any edit with lot replay, INV-09 and INV-10 hold for every affected asset account. |

## W-21 … W-26 Digital assets

Buy, sell, swap, transfer with network fee, pay with crypto, and receive crypto as income or as payment of a receivable. These are specified with worked numbers in `13_CURRENCIES_AND_DIGITAL_ASSETS.md` §4. They use the same posting engine, lot engine and invariants (INV-01, INV-09, INV-10).

## Cash-flow statement — classification rules

1. **Cash class** = subtypes CASH, BANK, WALLET. For each entry, net cash movement C = Σ signed book amounts on cash-class lines.
2. Entries where only cash-class lines move (internal transfers) are **excluded**. Fee lines inside them are classified as Operating.
3. Matched non-cash offsets inside the same entry (settlement type OFFSET, as in W-07) are removed and listed under *Non-cash disclosures*.
4. Each remaining non-cash line is assigned to a category by its account. By balance, these lines sum exactly to C, so there is no proportional allocation and no rounding.

| Counter-account | Category |
|---|---|
| Income and expense (except 4330, 5930, 4400, 5940), RECEIVABLE_EMPLOYMENT, RECEIVABLE_OTHER, PAYABLE, CREDIT_CARD | Operating |
| INVESTMENT, DIGITAL_ASSET, 4330, 4331, 5930, 5931, 4310, 4320, RECEIVABLE_LOAN, TERM_DEPOSIT, FIXED_ASSET, 5950 (when written off from a loan) | Investing |
| In-kind lines with no cash leg (4340 rewards, 5925 network fees paid in crypto, crypto↔crypto swaps) | Non-cash (disclosed) |
| LOAN_PAYABLE, ADVANCE_LIABILITY | Financing |
| 4400, 5940 | Effect of exchange-rate changes |
| 3100 Opening Balance Equity | Not a flow (part of opening cash) |

Policy choices (documented, configurable later):

- Dividends and interest received → Investing.
- Interest paid → Operating.
- Credit-card repayments → Operating, because they pay for consumption.
