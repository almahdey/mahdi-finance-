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

## 5. Monetary precision (§3)

| Rule | Implementation |
|---|---|
| Digital-asset quantities | `AssetQuantity(atomic: BigInteger, asset)` stored as an integer string of atomic units (BTC 8, ETH 18 decimals). It is a separate type from `Money`. See `13_…` §2. |
| No Float/Double for money | `Money(amountMinor: Long, currency: CurrencyCode)`. Detekt rule forbids `Float`, `Double`, `toFloat()`, `toDouble()` and `kotlin.math` in `:core:money`, `:core:ledger`, `:core:reporting`, `:core:data`. A CI grep double-checks. The only allowed boundary is the chart adapter in `:core:designsystem`, which converts already-computed values to `Float` for pixel positions. Those values are never fed back or stored. |
| Exact arithmetic | Long addition/subtraction uses `Math.addExact` (overflow throws). Multiplication by rates/quantities goes through `BigDecimal` with an explicit `MathContext.DECIMAL128` and an explicit final scale. |
| Currency-specific precision | `currency.exponent` (ISO 4217: IQD 3, KWD 3, USD 2, JPY 0). Immutable once used. Display decimals are a separate preference. |
| Rounding | Conversions: `HALF_EVEN` (banker's rounding) to the target exponent. Splits (e.g. an amount divided across sessions or installments): largest-remainder method, so parts always sum exactly to the whole. |
| Rounding residue in multi-line conversions | If converting each line separately creates a 1-minor-unit book imbalance, the engine adds a rounding line to 4400/5940 marked `ROUNDING` (rare; tested). |
| Parsing user input | Locale-aware parsing (Arabic-Indic and Western digits, `٫` and `.` decimal separators) straight to `BigDecimal`, then validated against the currency exponent. Too many decimals is a validation error, not silently rounded. |
| SQL aggregation | `SUM()` on INTEGER columns only. `AVG()` and `total()` are forbidden on money (they return floating point). |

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
