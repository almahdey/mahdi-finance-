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

## 5. Monetary precision model (§3) — one model for every value *(Rev 2, B-7)*

**Principle.** Every stored money value is an **integer count of the currency's minor unit**. The minor-unit exponent comes from `currency.exponent` (ISO 4217): IQD 3 (1 fils = 0.001 IQD), USD 2 (1 cent). "IQD to three decimals" and "IQD as `Long` minor units" are the same thing: a `Long` count of fils. There is no second representation.

| Value | Kotlin type | SQLite storage | Precision | Rounding rule |
|---|---|---|---|---|
| Journal amount (transaction currency) | `Money(amountMinor: Long, currency)` | `journal_line.amount_minor INTEGER` | Currency exponent (IQD 3, USD 2) | None. User input with more decimals than the exponent is a validation error, never rounded silently |
| Functional (book) value, IQD | `Money(Long, IQD)` | `journal_line.book_amount_minor INTEGER` (fils) | 1 fils | `HALF_EVEN`, **exactly once**, when the value is created; frozen afterwards |
| Digital-asset quantity | `AssetQuantity(atomic: BigInteger)` | `quantity_atomic TEXT` | Asset decimals (BTC 8, ETH 18) | None; exact integers |
| FX rate / asset price | `BigDecimal` (exact) | `TEXT`, canonical decimal | ≤ 10 fractional digits, ≤ 30 significant digits | Entered rates stored exactly. A deal-derived rate (IQD paid ÷ foreign received) is stored to 10 decimals `HALF_EVEN` and is **informational only** |
| Intermediate results | `BigDecimal` multiply (exact, no `MathContext`); `BigInteger` rational division | Never stored | Unbounded | No intermediate rounding. The only division is carrying relief (§6a), done as an exact rational and rounded once |
| Display | Formatted string | Never stored | Preference: IQD 0 decimals (default), USD 2, BTC 8, ETH 6 (full precision in details) | `HALF_EVEN` applied to the exact stored value. A total is **round(exact sum)**, never a sum of rounded lines |

**Authoritative value.** `book_amount_minor` is authoritative; `rate` is metadata. When both legs of a deal are known, the book value is the actual IQD amount paid or received, not `amount × rate`.

**Conversion formula.** `book_minor = HALF_EVEN( amount_minor × rate × 10^(book_exp − amount_exp) )`, computed exactly, then rounded once.

**Overflow.** `Long` holds ±9.22 × 10¹⁸ fils, about 9.2 × 10¹⁵ IQD. Additions use `Math.addExact`, which throws on overflow and never wraps. Products are never computed in `Long`.

**Rounding residue in multi-line conversions.** If converting each line separately leaves a book difference of a few fils, the engine adds a `ROUNDING` line to 4400/5940. Its size is bounded by ⌈(lines − 1)/2⌉ fils.

**SQL aggregation.** `SUM()` is allowed on INTEGER columns only. `AVG()` and `total()` are forbidden on money, because they return floating point.

**Parsing user input.** Locale-aware: Arabic-Indic or Western digits, `٫` or `.` as the decimal separator. Input goes straight to `BigDecimal`, then is validated against the exponent.

**No Float/Double.** A Detekt rule and a CI grep forbid `Float` and `Double` in `:core:money`, `:core:ledger`, `:core:reporting` and `:core:data`. The only exception is the chart adapter, which converts already-computed values to pixels and never feeds them back.

### 5.1 Numerical examples (recomputed with exact rational arithmetic)

| # | Case | Computation | Stored | Displayed |
|---|---|---|---|---|
| P-1 | USD 126.00 at 1,310 | 12,600 cents × 1,310 × 10 = 165,060,000 (exact) | 165,060,000 fils | 165,060 IQD |
| P-2 | USD 0.01 at 1,309.6667 | 1 × 1,309.6667 × 10 = 13,096.667 → `HALF_EVEN` | 13,097 fils | 13 IQD |
| P-3 | Tie: USD 0.05 at 1,310.05 | 5 × 1,310.05 × 10 = 65,502.5 → tie goes to the even neighbour | 65,502 fils | 66 IQD (display rounds the exact 65.502) |
| P-4 | Deal: USD 333.33 bought for 440,000 IQD | Book = the actual IQD paid | 440,000,000 fils; rate 1,320.0132001320 (informational) | 440,000 IQD |
| P-5 | ETH 0.07 at USD 3,000, rate 1,300 | 7×10¹⁶ wei × 3,000 × 1,300 × 1,000 ÷ 10¹⁸ = 273,000,000 (exact) | Valuation only | 273,000 IQD |
| P-6 | Report lines 10.600 + 20.600 + 30.600 IQD | Lines display 11, 21, 31 (they add to 63); exact total 61.800 | Unchanged | Total **62** (round of the exact sum) |

Carrying relief with a non-terminating ratio (P-7) is in §6a.

## 6. Exchange rates (§3)

| Requirement | Design |
|---|---|
| Store historical rates | `fx_rate` keeps every rate with `rate_date` and `source` (MANUAL, TRANSACTION, IMPORT). Rates are never overwritten, only added. A correction is a new row with a later `created_at`, and the latest one for that date wins. |
| Don't recalculate history with today's rate | Each `journal_line` freezes `rate` + `book_amount_minor` at posting time. Reports sum `book_amount_minor`. |
| Preserve original currency and rate | `journal_line.amount_minor` + `currency_code` + `rate` (+ `fx_rate_id`). Shown in transaction details as "USD 126.00 @ 1,310 = IQD 165,060". |
| User-defined base currency | Book currency chosen at onboarding. Reporting currency can be switched at any time (translation only). Changing the book currency is a guarded re-translation using **historical** rates per line date (`03_…` §4). |
| Rate lookup rule | rate(ccy, d) = the latest rate with `rate_date ≤ d`. If the gap exceeds a staleness threshold (default 7 days), the result is flagged in the UI. If no rate exists, the metric is shown as incomplete. |
| Rate direction | Stored as "1 unit of quote currency = `rate` units of base currency", for example base IQD, quote USD, rate 1310. Inverse rates are derived with BigDecimal at 20-digit precision and are never stored. |
| Online rate sources | **Default: none.** Rates are manual or captured from transactions, which matches offline-first. CSV import is planned. An optional, **opt-in** online feed for FX rates and asset prices (D-14, provider undecided — Q-05) sends only public symbols and is documented in privacy settings. |

**Clarification — valuation vs. history:** valuing a USD balance at today's rate for Net Worth is **not** a recalculation of history. The transaction keeps its original book value (shown in the income statement and journal). The current balance is *valued* at the as-of rate, and the difference is reported as unrealized FX. If foreign holdings were never revalued, Net Worth would be wrong whenever rates move, so both views are kept, clearly labelled.

## 6a. FX management-accounting policy (D-19, owner B-7)

**Status of this policy.** This is MAHDI FINANCE's internal **management-accounting policy for personal finance**. It uses IAS 21 concepts: transaction-date rates, and the split between realized and unrealized differences. It is **not** a claim of IAS 21 compliance; that would need a separate standards review. One known difference: IAS 21 recognizes exchange differences on monetary items in profit or loss at each reporting date, whereas this policy shows unrealized differences for display only.

| # | Rule |
|---|---|
| FX-1 | Each journal line freezes the original currency and amount, the rate, and the book value in fils (§5) |
| FX-2 | **Rate source.** Conversions use the actual deal amounts. Everything else uses the latest stored rate with `rate_date ≤ transaction date`. A missing rate blocks posting with a plain-language prompt |
| FX-3 | Foreign-currency income and expenses are recognized at the transaction-date rate |
| FX-4 | **Foreign-currency cash, bank and wallet accounts** are carried at a **weighted-average book value per account**. An outflow relieves `HALF_EVEN(book_balance × amount_out ÷ foreign_balance)`, computed as an exact rational and rounded once. An outflow that empties the account relieves the **entire remaining book value** |
| FX-5 | The difference between the relieved book value and the transaction-date value of the other side is **realized FX**: 4400 gain, 5940 loss, on an explicit line |
| FX-6 | A same-currency transfer between own accounts moves the relieved book value unchanged, with no FX line. This satisfies REQ-ACC-14 |
| FX-7 | Open items (receivables, advances, loans) are relieved at their historical carrying value (W-15). The realized difference goes to 4400/5940 |
| FX-8 | **Unrealized FX** = foreign balance × as-of rate − book value. It is computed for display, Net Worth (market) and reports, and **never posted** (TD-009) |
| FX-9 | Editing or deleting an earlier foreign-currency transaction replays the later reliefs of that account (D-06 cascade, INV-15) |
| FX-10 | Cash-flow statement: 4400/5940 lines that sit beside cash lines are shown as "Effect of exchange-rate changes" (`04_…` cash-flow rules) |

No average rate is ever stored. The account's state is the pair (foreign balance in minor units, book balance in fils), so there is nothing to drift.

### Worked example G-09 (book IQD; accounts USD Cash and USD Bank)

| # | Event | Entry | USD Cash afterwards (USD / book) |
|---|---|---|---|
| E1 | Buy USD 1,000.00 with IQD, deal 1,320 | Dr USD Cash 1,320,000.000 / Cr IQD Cash 1,320,000.000 | 1,000.00 / 1,320,000.000 |
| E2 | Receive USD 1,000.00 income at 1,300 | Dr USD Cash 1,300,000.000 / Cr Income 1,300,000.000 | 2,000.00 / 2,620,000.000 |
| E3 | Pay a USD 400.00 expense, rate 1,300 | Dr Expense 520,000.000; Dr 5940 4,000.000 / Cr USD Cash 524,000.000 | 1,600.00 / 2,096,000.000 |
| E4 | Sell USD 600.00 for IQD, deal 1,330 | Dr IQD Cash 798,000.000 / Cr USD Cash 786,000.000; Cr 4400 12,000.000 | 1,000.00 / 1,310,000.000 |
| E5 | Move USD 300.00 Cash → Bank | Dr USD Bank 393,000.000 / Cr USD Cash 393,000.000 (no FX) | 700.00 / 917,000.000 |
| E6 | Valuation at 1,340 (not posted) | Unrealized: Cash 938,000 − 917,000 = **+21,000**; Bank 402,000 − 393,000 = **+9,000** | unchanged |
| E7 | Pay a USD 700.00 expense, rate 1,325 (empties Cash) | Dr Expense 927,500.000 / Cr USD Cash 917,000.000 (all remaining); Cr 4400 10,500.000 | 0.00 / **0.000** |

Realized FX on USD Cash = −4,000 + 12,000 + 10,500 = **+18,500**.

The rejected alternative (spot rate on both sides) leaves USD Cash at 0 USD with a phantom book value of **−24,500**, and records no FX in profit or loss. The two methods differ by exactly 18,500: the −24,500 residual plus 6,000 of extra Bank book value (399,000 versus 393,000).

### P-7 — relief with a non-terminating ratio

A USD account receives 1,000.00 at 1,320 (1,320,000.000) and 700.00 at 1,305 (913,500.000). It now holds 170,000 cents with a book value of 2,233,500,000 fils.

| Step | Computation | Result |
|---|---|---|
| Pay USD 333.33 of expense, rate 1,300 | Relief = 2,233,500,000 × 33,333 ÷ 170,000 = 437,936,797.0588… | **437,936,797 fils**. Expense 433,329,000; FX loss 4,607,797 fils (4,607.797 IQD) |
| Pay the remaining USD 1,366.67, rate 1,310 (empties the account) | Relieve everything left: 2,233,500,000 − 437,936,797 | **1,795,563,203 fils**. Value 1,790,337,700; FX loss 5,225,503 fils |
| Reconciliation | Σ reliefs = 2,233,500,000 = Σ inflow book. Σ realized FX = −9,833,300 fils = Σ outflow values − Σ inflow book | Exact; the account ends at 0 / 0 |

### Reconciliation tests (`10_…` §3)

| Test | Assertion |
|---|---|
| TFX-01 | For random amounts, exponents (0/2/3/8/18) and rates up to 10 decimals, the stored book value equals an independent `BigInteger`-rational `HALF_EVEN` reference |
| TFX-02 | Every POSTED entry balances in book currency to the fils. Single-currency entries also balance in their own currency (trigger T1) |
| TFX-03 | Carrying conservation per foreign account: book balance = Σ inflow book − Σ reliefs; a foreign balance of 0 implies a book balance of exactly 0 |
| TFX-04 | Closed position: Σ realized FX = Σ outflow values − Σ inflow book (G-09: +18,500; P-7: −9,833.300) |
| TFX-05 | Trial balance: Σ of all book balances = 0 at any date; Book Net Worth = equity + Σ(income − expense) |
| TFX-06 | Display never changes stored values; report totals = round(exact sum) (P-6) |
| TFX-07 | Overflow: 10¹² IQD, 10,000 ETH (10²² wei) and prices up to 10⁷ USD give exact results; any `Long` overflow throws |
| TFX-08 | Replay determinism: editing E2 and replaying gives byte-identical results to entering the corrected history from scratch |
