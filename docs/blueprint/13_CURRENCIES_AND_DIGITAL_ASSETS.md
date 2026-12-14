# 13 — Fiat Currencies and Digital Assets

Source: owner decision D-04 (2026-12-14). Support IQD and USD, plus digital assets such as BTC and ETH. Keep fiat currencies and digital assets separate. Use the right decimal precision for each asset. Support historical and current valuation.

## 1. Separation model

| Aspect | Fiat currency | Digital asset |
|---|---|---|
| Catalogue table | `currency` (ISO 4217) | `asset` with `asset_class = DIGITAL` |
| Examples (seeded) | **IQD** (active, default book currency), **USD** (active); EUR and others available but inactive | **BTC**, **ETH** (active); **USDT** available (stablecoin, see §6); any user-defined token |
| Role in the ledger | *Unit of account*: `journal_line.currency_code`, `book_amount_minor`, Money type | *Holding*: `journal_line.asset_id` + `quantity_atomic`. Never used as a transaction currency or book currency. |
| Amount type in code | `Money(amountMinor: Long, currency)` | `AssetQuantity(atomic: BigInteger, asset)`. A separate type, so mixing it with `Money` is a compile error. |
| Storage of amounts | `INTEGER` minor units | `TEXT` canonical integer of atomic units (satoshi, wei). Parsed to `BigInteger`. |
| Value conversion | FX rate (`fx_rate`), by date | Price (`asset_price`) in a quote currency (default USD), by timestamp, then the FX rate to book currency |
| Account group | `1100` Cash and Cash Equivalents | `1400` Digital Assets (separate group; not cash, not traditional investments) |
| Cost tracking | None (monetary) | Lots (FIFO default / AVG), exactly like investments |
| Counts toward Available Cash | Yes (cash, bank and wallet accounts) | **No by default.** Per-account opt-in, only with a fresh price (§5). |

Traditional investments (stocks, funds, gold, sukuk) use the same `asset` table with other `asset_class` values and the same lot engine. They stay in group `1300`.

## 2. Precision

| Asset | Atomic unit | Decimals | Why it must not be a `Long` minor amount |
|---|---|---|---|
| IQD | dinar | **0** (whole dinars, owner decision; *Rev 3*) | — (Long is fine) |
| USD | cent | 2 | — |
| BTC | satoshi | **8** (protocol) | Fits in Long (total supply 2.1 × 10¹⁵ sat), but stored the same way as other assets for uniformity |
| ETH | wei | **18** (protocol) | A Long holds at most 9.22 ETH in wei (2⁶³−1 = 9.22 × 10¹⁸), so overflow is certain |
| USDT | — | **6** default tracking precision (ERC-20/TRC-20 = 6; BEP-20 = 18) | Network-dependent. The user can set the tracking precision before first use |
| User-defined token | — | 0–18, set at creation, locked after first use | — |

Rules:

- **Input validation:** a quantity with more decimals than the asset's precision is rejected, not rounded. "0.000000001 BTC" is invalid because it is smaller than one satoshi.
- **Value calculation:** `value = quantity × price × fx` as an **exact** `BigDecimal` product (no `MathContext`, no intermediate rounding), then rounded **once**, `HALF_EVEN`, to the book currency exponent (`05_…` §5, D-19). *(Rev 2)*
- **Prices** are canonical decimal TEXT with up to 18 fractional digits (≤ 38 significant), because low-priced tokens have prices like 0.00001234 (`05_…` §5.0).
- **Display:** quantities are truncated toward zero, never rounded up (`05_…` §5.2 R-7).
- **Lot relief:** partial lot sales and moves relieve cost with the proportional rule R-8. Emptying a lot relieves all of its remaining cost. When one operation relieves cost for several destinations (moved quantity plus fee), the total relief is split by quantity with R-4.
- **Aggregation:** SQL never sums `quantity_atomic`; that is done in Kotlin with `BigInteger`. A per-account quantity cache, `asset_balance_cache.quantity_atomic TEXT`, is maintained transactionally and verified by a rebuild test.

## 3. Prices and valuation (historical and current)

`asset_price(asset_id, quote_currency, price TEXT, observed_at INTEGER (UTC ms), kind, source)`

| `kind` | Meaning | Used for |
|---|---|---|
| `SPOT` | A price observed at an instant | Current valuation |
| `DAILY_CLOSE` | Close of a UTC day | Historical valuation, net-worth trend |
| `TRADE` | Price implied by the user's own buy, sell or swap (recorded automatically) | Free history, available even fully offline |

| Valuation | Rule |
|---|---|
| **Current** | Latest `SPOT`/`TRADE` price, timestamp shown ("BTC $96,120 · 14:05 · manual"). Considered **stale** after a configurable age (default 24 h for digital assets, 7 days for other assets). Stale values are shown with a warning; they stay in Net Worth but are **excluded from Available Cash**. |
| **Historical at date d** | `DAILY_CLOSE` for d, else the latest price ≤ end of d (carried forward, marked "carried"). With no price at all, the value falls back to **cost**, marked "valued at cost". |
| **Book value** | Never changes with price. Remaining lot cost in book currency, frozen at acquisition (§3 of the addendum). |
| **Unrealized result** | Current or historical market value − book value. Computed, **never posted** (TD-009). |

**Price sources (decision D-14):**

- **Default, offline:** manual entry plus automatic `TRADE` prices.
- **Optional online price feed:** off by default; enabling it is a privacy decision recorded in S-90. It would send only public asset symbols (no amounts, no identity) and fetch spot and daily-close prices for held assets, including a historical backfill.
- **Not decided:** which provider. This is a clarification item, Q-05.
- AI never supplies prices (§8).

## 4. Accounting workflows for digital assets

Book currency IQD; rates USD→IQD as stated. Lines show `[quantity asset | value-currency amount → book]`.

Fiat legs follow the FX policy in `05_…` §6a. A USD outflow relieves the paying account's weighted-average book value. These examples assume that value equals the day's rate, so no FX line appears; otherwise the difference posts to 4400/5940. *(Rev 2)*

### W-21 Buy with fiat

Buy 0.01000000 BTC at USD 95,000 plus a USD 2.00 fee. Rate 1,320. Fees are capitalized into cost.

```
Dr 1410-BTC-EX  BTC — Exchange   [0.01000000 BTC | USD 952.00 → 1,256,640]
    Cr 1120-USD Bank USD                         [USD 952.00 → 1,256,640]
```

This creates lot L1: 1,000,000 sat, book cost 1,256,640.

### W-22 Sell for fiat

Sell 0.00400000 BTC at USD 100,000, fee USD 1.00 → net USD 399.00. Rate 1,310 → 522,690. FIFO carrying value = 40% of L1 = 502,656.

```
Dr 1120-USD Bank USD                         [USD 399.00 → 522,690]
    Cr 1410-BTC-EX  BTC — Exchange           [0.00400000 BTC → 502,656 carrying]
    Cr 4331 Realized gains — digital assets  [20,034]
```

### W-23 Swap one digital asset for another

Swap 0.00200000 BTC for 0.07 ETH when BTC is USD 100,000. Fair value of what was given = USD 200.00 at 1,310 = 262,000. The swap is a **disposal** of BTC plus an **acquisition** of ETH at fair value.

```
Dr 1410-ETH-EX  ETH — Exchange               [0.070000000000000000 ETH | USD 200.00 → 262,000]
    Cr 1410-BTC-EX  BTC — Exchange           [0.00200000 BTC → 251,328 carrying]
    Cr 4331 Realized gains — digital assets  [10,672]
```

### W-24 Transfer between own wallets, with a network fee

Move 0.003 BTC from the exchange to a hardware wallet. The network fee is 0.00002 BTC (fair value USD 2.00 at 1,310 = 2,620).

```
Dr 1410-BTC-HW  BTC — Hardware wallet        [0.00300000 BTC → 376,992 carrying moved]
Dr 5925 Network fees                         [2,620  fair value of fee]
    Cr 1410-BTC-EX  BTC — Exchange           [0.00302000 BTC → 379,505 carrying]
    Cr 4331 Realized gains — digital assets  [107  fee FV − fee carrying 2,513]
```

*(Rev 3)* Relief for 302,000 sat of the 400,000-sat lot (cost 502,656) = 379,505.28 → **379,505** (R-8, vector RL-05). It is split by quantity into 376,992 moved + 2,513 fee (R-4, AL-06). Check: 376,992 + 2,620 = 379,612 = 379,505 + 107 ✓. The exchange lot keeps 98,000 sat at a cost of 123,151.

- The moved quantity produces **no gain or income**, consistent with "transfers between owned accounts create no income or expense".
- Lots move with their **original acquisition date and cost**.
- The fee is a real cost, paid by disposing of a small quantity of BTC.

### W-25 Pay an expense with a digital asset

This is a disposal at fair value plus an expense at fair value:

`Dr 5xxx Expense [FV] / Cr 1410-x [qty → carrying] / Cr 4331 or Dr 5931 [FV − carrying]`

### W-26 Receive a digital asset as income or as payment of a receivable

| Case | Entry |
|---|---|
| Staking reward or airdrop: 0.0005 ETH at USD 3,000, rate 1,310 | Dr 1410-ETH [0.0005 ETH → 1,965] / Cr 4340 Digital-asset rewards 1,965. New lot, cost 1,965. |
| Employer B pays a USD 500.00 receivable (accrued at 1,310 = 655,000) with 500 USDT (fair value USD 500.00 at 1,320 = 660,000) | Dr 1410-USDT [500.000000 USDT → 660,000] / Cr 1210-B [USD 500.00 → 655,000 carrying] / Cr 4400 Realized FX gain 5,000 |

The second case settles the receivable; wage income is **not** recognized again (REQ-ACC-04).

### Valuation example (computed, not posted)

Day 4: BTC USD 90,000, ETH USD 3,000, rate 1,300.

**Scope:** the holdings left after W-21…W-24 only. The two W-26 cases are standalone illustrations and are **not** included. Had the 0.0005 ETH reward been included, ETH would be 0.0705, with book 263,965, market value 274,950 and unrealized +10,985.

| Holding | Quantity | Book (cost) | Market value | Unrealized |
|---|---|---|---|---|
| BTC (exchange 0.00098 + hardware 0.003) | 0.00398 | 500,143 (123,151 + 376,992) | 465,660 | **−34,483** |
| ETH | 0.07 | 262,000 | 273,000 | **+11,000** |

Performance report columns stay separate: **Cash returns** (4340 rewards) | **Realized** (4331/5931) | **Unrealized** (computed).

## 5. Net worth, Available Cash, cash flow

| Metric | Digital-asset rule |
|---|---|
| Net Worth (market) | Included at current/historical market value. Missing price → cost, flagged. |
| Net Worth (book) | Included at remaining lot cost. |
| Available Cash | **Excluded by default** (volatile, not fiat). Per-account opt-in "Count as spendable", e.g. USDT on an exchange. Opted-in accounts count at the current price **only if the price is not stale**, and a configurable haircut (default 0%) can be applied. |
| Cash-flow statement | Buying or selling digital assets → Investing. Rewards received in kind are non-cash (disclosed). Network fees paid in kind are non-cash (disclosed). |

## 6. Stablecoins (USDT, USDC)

They are treated as **digital assets**, not fiat. The peg is not guaranteed and depeg events have happened.

- `asset.peg_currency = USD` is informational. It is used for a default price of 1.00 only when the user chooses so; it is never assumed silently.
- Whether USDT should count toward Available Cash by default is clarification item **Q-04**. Recommendation: no, with an opt-in per account.

## 7. Out of scope (v1), pending confirmation

- **On-chain synchronisation** (reading balances or transactions from addresses or exchange APIs). Entries are manual or imported from CSV. Auto-sync would need network access, address privacy and API keys; it is clarification item **Q-06**.
- Tax-lot reporting for any specific jurisdiction.
- DeFi positions, NFTs, derivatives, margin.

## 8. Schema changes (see `02_…`)

- **New table `asset`:** id, symbol, name, asset_class (DIGITAL, STOCK, FUND, ETF, BOND, GOLD, OTHER), decimals, network (nullable), peg_currency (nullable), quote_currency (default USD), cost_method, is_active, locked.
- **`instrument` is renamed `asset`.** The lot engine is unchanged; lots reference `(asset_id, account_id)`.
- **`journal_line`:** `quantity TEXT` becomes `asset_id` + `quantity_atomic TEXT`.
- **New table `asset_price`** replaces `price_snapshot`, adding timestamp, kind and source.
- **New table `asset_balance_cache(account_id, asset_id, quantity_atomic TEXT)`**, rebuildable from the journal.
