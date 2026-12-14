# 05 — Financial Position Definitions, Precision and FX

Covers Addendum §3 (precision) and §7 (financial position). The four §7 metrics are **separate types** in code (`NetWorth`, `AvailableCash`, `AllocatedFunds`, `ForecastCash`). No function returns their sum, and no UI card accepts more than one of them.

## 1. Net Worth

```
NetWorth(t) = Σ_assets MV(a, t) − Σ_liabilities MV(l, t)
```

Market value MV per account kind, at as-of date t, in reporting currency:

| Account kind | MV(t) |
|---|---|
| Monetary (cash, bank, wallet, receivables, deposits, all liabilities) | balance_in_own_currency × rate(ccy→reporting, ≤ t) |
| Investment holdings and **digital assets** | Σ remaining quantity × price(≤ t) × rate(price ccy→reporting, ≤ t). Digital assets use timestamped prices: current = latest SPOT/TRADE (stale after 24 h, flagged); historical = DAILY_CLOSE (`13_…` §3). With no price on record: **cost**, flagged "valued at cost" |
| Personal fixed assets | Latest manual valuation ≤ t; otherwise cost, flagged |

Displayed with its decomposition (INV-12):

```
Net Worth (market)            = Net Worth (book)                      e.g. 12,450,000
                              + Unrealized investment result                + 10,940
                              + Unrealized FX result (monetary items)        −6,000
```

**Missing data rule:** if a currency has no rate ≤ t, the metric is shown as **incomplete** ("Missing rate: USD since 2026-11-30"), with the affected amount listed. It never silently assumes rate = 1 or uses a future rate.

The income advance appears once as cash (asset) and once as a liability, so its net effect is 0, which satisfies "never duplicated in net worth". Allocations do not appear at all.

## 2. Available Cash — explicit calculation rules

```
AvailableCash(t) = LiquidBalances(t) − ActiveAllocations(t) − NearTermCommitments(t, t+H)
```

| Term | Rule | User setting |
|---|---|---|
| LiquidBalances | Σ MV of accounts with `is_liquid = 1` and `is_restricted = 0`. Default liquid: CASH, BANK, WALLET (fiat only). Excluded: TERM_DEPOSIT, investments, receivables, and **digital assets** (opt-in per account, counted only with a non-stale price; `13_…` §5). | Toggle per account |
| ActiveAllocations | Σ allocations with `released_at IS NULL`, converted at rate(t) | — |
| NearTermCommitments | Σ of the items below, converted at rate(t) | Horizon H: 7 / 14 / **30 (default)** days / end of month |
| ↳ Scheduled outflows | PENDING occurrences with `is_inflow = 0` and due date ≤ t + H, **including overdue** | — |
| ↳ Debt installments | Unsettled installments due ≤ t + H | — |
| ↳ Credit card balances | Outstanding card balances (treated as due within the horizon) | Toggle, default ON |
| ↳ Income advances to be repaid in cash | Outstanding advances with `settlement_method = REPAY_CASH` and expected date ≤ t + H, **or no date (conservative)** | — |
| ↳ Bills payable | 2130 balance | — |

**Excluded, by design:**

- **No inflows of any kind** — expected salary, planned work, receivables. Those belong to Forecast Cash. This is how §2 is enforced: "expected income must not create available cash".
- Advances with `settlement_method = OFFSET_WAGES`. They will reduce a future wage receipt, not current cash, so subtracting them would double-count against a receipt that Available Cash already ignores.

**Result may be negative.** It is shown as negative with a warning, never clamped to 0.

**Worked example (t = 3 April, H = 30):**

| Line | Amount |
|---|---|
| Cash IQD 300,000 + Bank A 2,000,000 | 2,300,000 |
| − Allocation: Goal "Car" | −500,000 |
| − Rent due 15 April (scheduled) | −750,000 |
| − Credit card balance | −150,000 |
| − Advance from A, method OFFSET_WAGES | 0 (excluded; see rule above) |
| **Available Cash** | **900,000** |
| *Not included: receivable 400,000; planned sessions 600,000 → see Forecast* | |

## 3. Restricted or Allocated Funds

```
AllocatedFunds(t)  = Σ active allocations (by goal, by budget envelope)
RestrictedFunds(t) = Σ MV of liquid-type accounts flagged is_restricted (e.g. locked savings)
```

- Displayed as their own card and broken down by goal and budget. They are **not** assets or liabilities: no journal entry, and Net Worth is unchanged (INV-08).
- **Over-allocation check:** if Σ allocations > LiquidBalances, a warning appears ("Allocated 2.8M but only 2.3M liquid"). It is not a hard block.

## 4. Forecast Cash — scenario projection

```
Forecast(s, d) = LiquidBalances(t)
               + Σ expected inflows due ≤ d × realization_factor(s, kind)
               − Σ scheduled outflows due ≤ d × expense_factor(s)
               − Σ debt installments and REPAY_CASH advances due ≤ d
```

Inflows include receivable collections (the earned, unpaid balance, expected after `receivable_delay_days(s)`), planned work sessions, and expected salary occurrences.

| Scenario | Income realization | Receivable delay | Expense factor |
|---|---|---|---|
| Conservative | planned work 50%, expected salary 90%, receivables 100% | +15 days | 1.10 |
| Base (default) | 90%, 100%, 100% | +0 | 1.00 |
| Optimistic | 100%, 100%, 100% | 0 | 0.95 |

These assumptions are editable and stored in `forecast_assumption`.

**Presentation rules (§7 "never presented as current actual cash"):**

- Its own type `ForecastCash`, and its own card titled "Forecast · Base scenario · to 30 Apr".
- Dashed line, a distinct hue, and the "FORECAST / توقع" label on every surface, including chart tooltips.
- Never placed in the hero slot, never summed with actual metrics, never exported as a balance.
- Each forecast lists its assumptions and source items. This is a §8 requirement too.

## 5. Monetary precision model (§3) — one model for every value *(Rev 3, owner 2026-12-14: IQD in whole dinars)*

**Owner decision.** IQD is recorded in **whole dinars**; USD supports cents. There is no fractional IQD unit. The precision rules below were chosen under the technical responsibility the owner delegated.

**Principle.** Every stored money value is an **integer count of the currency's recording unit**, held in a `Long`. The unit is `currency.exponent`: **IQD 0 (1 dinar)**, USD 2 (1 cent), EUR 2. Each value is created by exact arithmetic and **rounded once**, `HALF_EVEN`, at the moment it is stored. After that it never changes. IQD's exponent deliberately differs from ISO 4217 (which lists 3); the exponent is a per-currency setting that is locked after first use.

### 5.0 What is stored, and how

| Value | Kotlin type | SQLite storage | Unit / precision | Rule |
|---|---|---|---|---|
| Journal amount (transaction currency) | `Money(minor: Long, currency)` | `journal_line.amount_minor INTEGER` | IQD 1 dinar · USD 1 cent | Entered exactly. Input with more decimals than the exponent is **rejected, never rounded** (PA-04, PA-07) |
| Book (functional) value | `Money(Long, IQD)` | `journal_line.book_amount_minor INTEGER` | 1 dinar | Rounded **once** when created, frozen afterwards; authoritative over `rate` |
| FX rate / asset price | `Rate` (exact `BigDecimal`) | `TEXT`, canonical plain decimal | ≤ 18 fractional digits, ≤ 38 significant digits, > 0 | Stored exactly as entered, with trailing zeros stripped (RT-01…07). Never rounded for storage |
| Digital-asset quantity | `AssetQuantity(atomic: BigInteger)` | `quantity_atomic TEXT` (canonical integer) | Asset decimals: BTC 8 (satoshi), ETH 18 (wei), token 0–18 | Exact integers; input beyond the asset's decimals is rejected (PA-11) |
| Intermediate results | `Exact` rational (`BigInteger` numerator/denominator) | Never stored | Unbounded | No intermediate rounding anywhere; one final rounding |
| Display | Formatted string | Never stored | Money: IQD 0 decimals (= stored value), USD 2. Quantities: BTC 8, ETH 6 in lists (full in details) | Stored values display exactly. Converted values follow §5.2 R-6; quantities follow R-7 |

### 5.1 Rate convention

`rate(F→B)` is **units of B per 1 whole unit of F**. For example, `rate(USD→IQD) = 1310` means 1 USD = 1,310 IQD.

| Conversion | Formula |
|---|---|
| Foreign → book | `book_minor = HALF_EVEN( amount_minor × rate × 10^(e_B − e_F) )`. For USD→IQD that is `cents × rate ÷ 100` |
| Book → foreign (reports in USD) | `amount_minor ÷ rate × 10^(e_F − e_B)` as an exact rational, rounded once. **Inverse rates are never stored** |
| Asset valuation | `HALF_EVEN( quantity_atomic ÷ 10^decimals × price × fx × 10^e_target )`, one exact product |
| Cross rate (no direct rate) | The exact product of the two stored rates, for example EUR→USD 1.0843 × USD→IQD 1,310 = 1,420.433 exactly (CV-08) |

### 5.2 Calculation rules (each with golden vectors)

| Rule | Definition | Vectors |
|---|---|---|
| **R-1 Rounding** | `HALF_EVEN`, symmetric around zero, applied **once** per stored or displayed value. It is computed from the exact rational `n/d`: `q, r = divmod(|n|, d)`, then `q + 1` if `2r > d`, or if `2r = d` and `q` is odd | RD-01…10 |
| **R-2 Conversion** | §5.1 formula, computed as an exact product (never `Double`, never a `MathContext`) | CV-01…12 |
| **R-3 Quantity × price amounts** | Hours × pay rate, units × unit price, interest = principal × rate × time: exact, then rounded once to the transaction currency | QA-01, QA-02 |
| **R-4 Allocation** | Splitting a total across lines uses the **largest-remainder method**. Each line gets the floor of its exact share; the remaining units go to the largest fractional parts, ties to the lower line index. The parts always add up to the total, and each part is within 1 unit of its exact share | AL-01…06 |
| **R-5 Entry book values** | Lines in IQD: book = amount. Lines that carry existing value (foreign cash relief, lot relief, transfers, settlements at carrying value) use R-8. Lines valued at a rate are grouped by (side, currency, rate); each group's total is rounded once, then split by R-4. Any difference between valued and carried sides is posted as realized FX or gain/loss (§6a). **Result: every entry balances exactly, and no `ROUNDING` line is ever needed** | AL-01, AL-02; TFX-02 |
| **R-6 Converted displays** | Values shown in another currency are computed exactly per line. Column total = `HALF_EVEN(exact sum)`, and the lines are allocated by R-4, so a displayed column always adds up to its displayed total | DS-01 |
| **R-7 Quantity display** | **Truncated toward zero** to the display digits, with an "≈" marker when digits are hidden. This never shows more than is held; full precision is shown in details and in edit fields | DQ-01…03 |
| **R-8 Proportional relief** | `relief(book, out, balance) = book` if `out = balance`, otherwise `HALF_EVEN(book × out ÷ balance)`. One primitive serves foreign-cash pools (§6a), FIFO lots, and average-cost holdings. Emptying always relieves everything that remains, so no residue can persist | RL-01…07 |
| **R-9 Parsing** | Western, Arabic-Indic and Extended Arabic-Indic digits. `.` or `٫` as the decimal separator; `,` or `٬` for grouping in the integer part. No sign, no exponent, at most one separator. Excess decimals → `PRECISION` error. Values beyond `Long` → `OVERFLOW` | PA-01…19 |
| **R-10 Overflow** | Money is a `Long` (±9.22 × 10¹⁸ dinars or cents). `Math.addExact`/`longValueExact` throw on overflow and never wrap. Products are never computed in `Long`. Quantities are `BigInteger`, so 10,000 ETH = 10²² wei is exact | OV-01, OV-02, CV-12, VA-03 |
| **R-11 SQL** | `SUM()` on INTEGER money columns only. `AVG()` and `total()` are forbidden on money (they return floating point). Quantities are summed in Kotlin | Lint rule (`10_…` §3) |
| **R-12 No floating point** | A Detekt rule and a CI grep forbid `Float`/`Double` in `:core:money`, `:core:ledger`, `:core:reporting` and `:core:data`. The only exception is the chart adapter, which converts finished values to pixels | Rule fixture test |

### 5.3 Numerical examples

| # | Case | Exact value | Stored | Rule |
|---|---|---|---|---|
| P-1 | USD 126.00 at 1,310 | 165,060 | **165,060** | R-2 |
| P-2 | USD 0.01 at 1,309.6667 | 13.096667 | **13** | R-1 |
| P-3 | USD 0.05 at 1,310 (tie) | 65.5 | **66** (even) | R-1 |
| P-3b | USD 0.15 at 1,310 (tie) | 196.5 | **196** (even) | R-1 |
| P-4 | Deal: USD 333.33 bought for IQD 440,000 | Book = IQD actually paid | **440,000**. Rate stored as entered or derived (1,320.013200132001320013, informational) | §6a FX-2 |
| P-5 | Three expense lines of USD 0.05, paid with one USD 0.15 line, at 1,310 | Lines 65.5 each; total 196.5 | Group total **196**, split **66 / 65 / 65**. Per-line rounding would give 198 against 196 — an unbalanced entry | R-4, R-5 |
| P-6 | Report in USD of IQD 250 / 500 / 750 at 1,310 | 0.190840… / 0.381679… / 0.572519… USD (total 1.145038…) | Shown **0.19 / 0.38 / 0.58**, total **1.15**. Per-line rounding would show a total of 1.14 against an exact 1.145 | R-6 |
| P-7 | Relief with a non-terminating ratio | See §6a | — | R-8 |
| P-8 | 7.25 h × USD 12.50/h | 90.625 | **USD 90.62** (even) | R-3 |
| P-9 | 0.01234567 BTC × USD 96,120.55 × 1,310 | 1,554,541.0936 | **IQD 1,554,541** (valuation) | §5.1 |

### 5.4 Why this model (decision record TD-047, rev 3)

| Alternative | Rejected because |
|---|---|
| `BigDecimal` amounts stored as TEXT | SQL cannot `SUM` them; slower; scale bugs (`1.0 ≠ 1.00` in `equals`) |
| `Double` anywhere in money paths | Binary fractions: 0.1 + 0.2 ≠ 0.3; nondeterministic totals |
| A fractional IQD sub-unit (fils) | Not used in practice; owner decision. Whole dinars keep book values in the unit people actually see |
| `HALF_UP` | Biased upward across thousands of conversions; `HALF_EVEN` is unbiased and was approved (B-11 item 3) |
| Rounding each line separately plus a `ROUNDING` line | Creates artificial P&L lines; R-4 makes entries balance by construction |
| Rates rounded to a fixed scale | Loses entered information; exact rates cost nothing because they are never summed |
| `Long` crypto quantities | ETH overflows above 9.22 ETH in wei |

**Accuracy bound.** A converted line differs from its exact value by at most 0.5 dinar (R-2), or less than 1.5 dinars when split across lines (R-4: under 0.5 from rounding the total, plus under 1 from the split). At 1,310 IQD per USD, that is less than USD 0.0012. Whole-dinar book values therefore add no error that is visible in any report. The FX pool (§6a) resets to exactly 0 whenever an account is emptied.

**Machine-checked.** The golden vectors are in [`vectors/money_fx_v1.json`](vectors/money_fx_v1.json). The reference oracle `tools/money_oracle/verify_money_vectors.py` recomputes them with exact rationals and cross-checks random cases against an independent decimal method (TEST_REPORT E-26). The P1/P2 Kotlin tests must load the **same file** and pass every vector.

**Future fils (not planned).** Because amounts are integers with a per-currency exponent, adding a sub-unit later would be one migration: multiply all IQD columns by 10^k and change the exponent. No logic would change.

## 6. Exchange rates (§3)

| Requirement | Design |
|---|---|
| Store historical rates | `fx_rate` keeps every rate with `rate_date` and `source` (MANUAL, TRANSACTION, IMPORT). Rates are never overwritten, only added. A correction is a new row with a later `created_at`, and the latest one for that date wins. |
| Don't recalculate history with today's rate | Each `journal_line` freezes `rate` + `book_amount_minor` at posting time. Reports sum `book_amount_minor`. |
| Preserve original currency and rate | `journal_line.amount_minor` + `currency_code` + `rate` (+ `fx_rate_id`). Shown in transaction details as "USD 126.00 @ 1,310 = IQD 165,060". |
| User-defined base currency | Book currency chosen at onboarding. Reporting currency can be switched at any time (translation only). Changing the book currency is a guarded re-translation using **historical** rates per line date (`03_…` §4). |
| Rate lookup rule | rate(ccy, d) = the latest rate with `rate_date ≤ d`. If the gap exceeds a staleness threshold (default 7 days), the result is flagged in the UI. If no rate exists, the metric is shown as incomplete. |
| Rate direction | *(Rev 3)* `rate(F→B)` = units of B per 1 whole unit of F, for example USD→IQD 1310 (§5.1). Conversion the other way divides by the rate as an exact rational, rounded once. Inverse rates are never stored. |
| Online rate sources | **Default: none.** Rates are manual or captured from transactions, which matches offline-first. CSV import is planned. An optional, **opt-in** online feed for FX rates and asset prices (D-14, provider undecided — Q-05) sends only public symbols and is documented in privacy settings. |

**Clarification — valuation vs. history:** valuing a USD balance at today's rate for Net Worth is **not** a recalculation of history. The transaction keeps its original book value (shown in the income statement and journal). The current balance is *valued* at the as-of rate, and the difference is reported as unrealized FX. If foreign holdings were never revalued, Net Worth would be wrong whenever rates move, so both views are kept, clearly labelled.

## 6a. FX management-accounting policy (D-19, owner B-7)

**Status of this policy.** This is MAHDI FINANCE's internal **management-accounting policy for personal finance**. It uses IAS 21 concepts: transaction-date rates, and the split between realized and unrealized differences. It is **not** a claim of IAS 21 compliance; that would need a separate standards review. One known difference: IAS 21 recognizes exchange differences on monetary items in profit or loss at each reporting date, whereas this policy shows unrealized differences for display only.

| # | Rule |
|---|---|
| FX-1 | Each journal line freezes the original currency and amount, the rate, and the book value in **whole dinars** (§5) |
| FX-2 | **Rate source.** Conversions use the actual deal amounts. Everything else uses the latest stored rate with `rate_date ≤ transaction date`. A missing rate blocks posting with a plain-language prompt |
| FX-3 | Foreign-currency income and expenses are recognized at the transaction-date rate |
| FX-4 | **Foreign-currency cash, bank and wallet accounts** are carried at a **weighted-average book value per account**. An outflow relieves `HALF_EVEN(book_balance × amount_out ÷ foreign_balance)` (R-8), computed as an exact rational and rounded once. An outflow that empties the account relieves the **entire remaining book value** |
| FX-4b | *(Rev 3)* **Crossing zero (overdraft).** A movement that takes the balance through zero is split by R-4 into a closing part and an opening part. The closing part relieves the whole remaining book value, and its FX is realized. The opening part starts a new position at its transaction value. A negative balance is carried the same way, mirrored (vector PS-03) |
| FX-5 | The difference between the relieved book value and the transaction-date value of the other side is **realized FX**: 4400 gain, 5940 loss, on an explicit line |
| FX-6 | A same-currency transfer between own accounts moves the relieved book value unchanged, with no FX line. This satisfies REQ-ACC-14 |
| FX-7 | Open items (receivables, advances, loans) are relieved at their historical carrying value (W-15). The realized difference goes to 4400/5940 |
| FX-8 | **Unrealized FX** = foreign balance × as-of rate − book value. It is computed for display, Net Worth (market) and reports, and **never posted** (TD-009) |
| FX-9 | Editing or deleting an earlier foreign-currency transaction replays the later reliefs of that account (D-06 cascade, INV-15) |
| FX-10 | Cash-flow statement: 4400/5940 lines that sit beside cash lines are shown as "Effect of exchange-rate changes" (`04_…` cash-flow rules) |

No average rate is ever stored. The account's state is the pair (foreign balance in cents, book balance in dinars), so there is nothing to drift. Invariants (checked on random sequences, E-26):
- balance 0 ⇒ book 0;
- book has the sign of the balance;
- book change = Σ inflow values − Σ outflow values + Σ realized FX.

### Worked example G-09 (book IQD; accounts USD Cash and USD Bank)

| # | Event | Entry | USD Cash afterwards (USD / book) |
|---|---|---|---|
| E1 | Buy USD 1,000.00 with IQD, deal 1,320 | Dr USD Cash 1,320,000 / Cr IQD Cash 1,320,000 | 1,000.00 / 1,320,000 |
| E2 | Receive USD 1,000.00 income at 1,300 | Dr USD Cash 1,300,000 / Cr Income 1,300,000 | 2,000.00 / 2,620,000 |
| E3 | Pay a USD 400.00 expense, rate 1,300 | Dr Expense 520,000; Dr 5940 4,000 / Cr USD Cash 524,000 | 1,600.00 / 2,096,000 |
| E4 | Sell USD 600.00 for IQD, deal 1,330 | Dr IQD Cash 798,000 / Cr USD Cash 786,000; Cr 4400 12,000 | 1,000.00 / 1,310,000 |
| E5 | Move USD 300.00 Cash → Bank | Dr USD Bank 393,000 / Cr USD Cash 393,000 (no FX) | 700.00 / 917,000 |
| E6 | Valuation at 1,340 (not posted) | Unrealized: Cash 938,000 − 917,000 = **+21,000**; Bank 402,000 − 393,000 = **+9,000** | unchanged |
| E7 | Pay a USD 700.00 expense, rate 1,325 (empties Cash) | Dr Expense 927,500 / Cr USD Cash 917,000 (all remaining); Cr 4400 10,500 | 0.00 / **0** |

Realized FX on USD Cash = −4,000 + 12,000 + 10,500 = **+18,500** (vector PS-01).

The rejected alternative (spot rate on both sides) leaves USD Cash at 0 USD with a phantom book value of **−24,500**, and records no FX in profit or loss. The two methods differ by exactly 18,500: the −24,500 residual plus 6,000 of extra Bank book value (399,000 versus 393,000).

### P-7 — relief with a non-terminating ratio (vector PS-02)

A USD account receives 1,000.00 at 1,320 (1,320,000) and 700.00 at 1,305 (913,500). It now holds 170,000 cents with a book value of 2,233,500 IQD.

| Step | Computation | Result |
|---|---|---|
| Pay USD 333.33 of expense, rate 1,300 | Relief = 2,233,500 × 33,333 ÷ 170,000 = 437,936.797… | **437,937**. Expense 433,329; FX loss **4,608** |
| Pay the remaining USD 1,366.67, rate 1,310 (empties the account) | Relieve everything left: 2,233,500 − 437,937 | **1,795,563**. Expense 1,790,337.7 → **1,790,338**; FX loss **5,225** |
| Reconciliation | Σ reliefs = 2,233,500 = Σ inflow book. Σ realized FX = **−9,833** = Σ outflow values (2,223,667) − Σ inflow book | Exact; the account ends at 0 / 0 |

### Overdraft crossing (vector PS-03)

A USD bank account holds 100.00 / 131,000.

1. **Pay USD 150.00 of expense at 1,320.** The expense value is 198,000. The closing 100.00 relieves 131,000 against a value of 132,000, so the FX gain is **1,000**. The opening −50.00 starts a short position at −66,000. Credit to the bank: 197,000. The account now stands at −50.00 / −66,000.
2. **Receive USD 80.00 of income at 1,300.** The value is 104,000, split 65,000 / 39,000. Closing the short position, carried at 66,000, with 65,000 gives an FX gain of **1,000**. The new position is 30.00 / 39,000.

### Reconciliation tests (`10_…` §3)

| Test | Assertion |
|---|---|
| TFX-01 | *(Rev 3)* All 81 golden vectors of `vectors/money_fx_v1.json` pass. For random amounts, exponent pairs (0/2/8/18) and rates up to 18 decimals, the stored value equals the independent rational reference in both directions |
| TFX-02 | Every POSTED entry balances in book currency to the dinar, by construction (R-5), with no `ROUNDING` line. Single-currency entries also balance in their own currency (trigger T1) |
| TFX-03 | Carrying conservation per foreign account: book balance = Σ inflow book − Σ reliefs; a foreign balance of 0 implies a book balance of exactly 0 |
| TFX-04 | Closed position: Σ realized FX = Σ outflow values − Σ inflow book (G-09: +18,500; P-7: −9,833; PS-03 crossing) |
| TFX-05 | Trial balance: Σ of all book balances = 0 at any date; Book Net Worth = equity + Σ(income − expense) |
| TFX-06 | Display never changes stored values. Converted columns add up to their totals (R-6, DS-01). Quantities are never displayed above the held amount (R-7) |
| TFX-07 | Overflow: 10¹² IQD, 10,000 ETH (10²² wei) and prices up to 10⁷ USD give exact results; any `Long` overflow throws |
| TFX-08 | Replay determinism: editing E2 and replaying gives byte-identical results to entering the corrected history from scratch |
| TFX-09 | *(Rev 3)* Accuracy bound: every valued line is within < 1.5 dinars of its exact value; allocations add up exactly; every part is within < 1 unit of its exact share |
| TFX-10 | *(Rev 3)* Input never rounds: every input with excess precision is rejected (PA-04, PA-07, PA-11, PA-19) |
