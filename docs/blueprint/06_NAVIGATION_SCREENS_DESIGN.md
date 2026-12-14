# 06 — Navigation Map, Screen Inventory and Design System

## 1. Navigation model

- Five primary destinations in a bottom navigation bar (§6). In Arabic the order mirrors automatically (RTL).
- **Quick Add** is the centre item, styled as a raised gold action. Tapping it opens the *Quick Add hub* as a modal bottom sheet over the current tab, so the user returns to where they were. Every other major module is reachable from **More** (§6 "all major modules accessible").
- Deep links (internal only) let insights, calendar items and dashboard cards open the exact source record (§8 traceability).
- Back-stack rule: each tab keeps its own back stack. Locking clears all stacks.

```mermaid
flowchart TB
  START([App start]) --> LOCK[S-02 Lock screen<br/>PIN · Biometric]
  START -. first run .-> ONB[S-01 Onboarding<br/>language · base currency · PIN · biometric · accounts · opening balances]
  ONB --> TABS
  LOCK --> TABS

  subgraph TABS["Bottom navigation"]
    D[1 · Dashboard S-10]
    A[2 · Analytics S-20]
    Q((3 · Quick Add<br/>hub S-30))
    C[4 · Financial Calendar S-40]
    M[5 · More S-50]
  end

  D --> D1[S-11 Dashboard card settings]
  D --> D2[Card drill-down → source records]

  A --> A1[S-21 Income statement]
  A --> A2[S-22 Cash-flow statement]
  A --> A3[S-23 Balance sheet / Net worth trend]
  A --> A4[S-24 Spending & income by category]
  A --> A5[S-25 Portfolio performance<br/>investments & digital assets]
  A --> A6[S-26 Budget vs actual]
  A --> A7[S-27 Insights list]
  A --> A8[S-28 FX exposure]

  Q --> Q1[S-31 Income]
  Q --> Q2[S-32 Expense]
  Q --> Q3[S-33 Transfer / FX exchange]
  Q --> Q4[S-34 Work session]
  Q --> Q5[S-35 Debt]
  Q --> Q6[S-36 Investment / digital asset]
  Q --> Q7[S-37 Income advance]

  C --> C1[S-41 Day agenda]
  C --> C2[S-42 Scheduled item editor]
  C --> C3[S-43 Confirm occurrence → pre-filled Quick Add]

  M --> M1[S-51 Accounts] --> M1a[S-52 Account ledger]
  M --> M2[S-53 Transactions] --> M2a[S-54 Transaction detail · Edit · Delete with undo]
  M2a -. Advanced view only .-> M2b[S-74 Edit history & accounting lines]
  M --> M3[S-55 Work & Employers] --> M3a[S-56 Employer detail · pay rates · sessions]
  M --> M4[S-57 Income Advance Bridge]
  M --> M5[S-58 Debts] --> M5a[S-59 Debt detail · schedule]
  M --> M6[S-60 Portfolio<br/>Investments · Digital assets tabs] --> M6a[S-61 Holding detail · lots · prices · wallets]
  M --> M7[S-62 Budgets]
  M --> M8[S-63 Goals & Allocations]
  M --> M9[S-64 Forecast scenarios]
  M --> M10[S-65 Currencies, Assets & Prices]
  M --> M11[S-66 Chart of Accounts / Categories]
  M --> M12[S-67 Reports & Export]
  M --> M13[S-70 Backup & Restore]
  M --> M14[S-80 Security]
  M --> M15[S-85 Settings]
  M --> M16[S-90 Privacy & AI]
  M --> M17[S-95 Help · About · Licenses]
```

## 2. Screen inventory

Priority: **M** = MVP (must ship in v1) · **S** = should ship in v1 · **O** = optional/later. Phase numbers refer to `11_…`.

| ID | Screen | Purpose and key content | Data source | Pri | Phase |
|---|---|---|---|---|---|
| S-01 | Onboarding | Language, digits, base currency, PIN creation, biometric opt-in, first accounts, opening balances (W-01) | — | M | 4 |
| S-02 | Lock | PIN pad (custom, no IME), biometric prompt, attempts/backoff | security | M | 3 |
| S-03 | PIN change / recovery info | Change PIN; explains what happens if the PIN is forgotten | security | M | 3 |
| S-10 | Dashboard | Configurable cards: Net Worth · Available Cash (with breakdown) · Allocated Funds · Forecast (labelled) · Receivables · Advance Bridge · Upcoming 7 days · Month income/expense (accrual) · Month cash flow · Budgets · Investments · Debts · Recent entries. Hide-balances toggle. Real empty states. | reporting | M | 4 (cards added per phase) |
| S-11 | Dashboard card settings | Show/hide, reorder, per-card options | `dashboard_card` | M | 4 |
| S-20 | Analytics hub | Period selector, report tiles | reporting | M | 7 |
| S-21 | Income statement | Accrual, by period, drill to lines | journal | M | 7 |
| S-22 | Cash-flow statement | Direct method, operating/investing/financing/FX, non-cash disclosures | journal | M | 7 |
| S-23 | Balance sheet / Net worth trend | Book vs market, decomposition, interactive chart | reporting | M | 7 |
| S-24 | Category analysis | Spending and income by account, trends, interactive charts | journal | M | 7 |
| S-25 | Portfolio performance | Investments and digital assets in separate sections; cash returns, realized and unrealized in separate columns | lots, prices | M | 6 |
| S-26 | Budget vs actual | Limits vs posted expenses | budgets | S | 7 |
| S-27 | Insights | Deterministic rule results with source links | reporting | S | 7 |
| S-28 | FX exposure | Holdings by currency, unrealized FX | reporting | S | 7 |
| S-30 | Quick Add hub | 7 types (§6) + "repeat recent" templates | — | M | 4–6 |
| S-31 | Income form | Amount, currency, rate, account, category, date. Double-count guard (W-02) | ledger | M | 4 |
| S-32 | Expense form | Paid from cash/bank/card/bill payable | ledger | M | 4 |
| S-33 | Transfer / FX exchange form | Same or cross-currency, optional fee (W-13/W-14) | ledger | M | 4 |
| S-34 | Work session form | Employer, rate, start/end/break → gross. Status planned/completed. Batch entry. | work | M | 5 |
| S-35 | Debt form | Borrow/lend/repay/collect, interest split | debts | M | 6 |
| S-36 | Investment / digital-asset form | Buy, sell, dividend; for digital assets also swap, own-wallet transfer with network fee, receive (reward/payment). Enter by fiat amount or quantity; precision per asset; realized result preview | assets | M | 6 |
| S-37 | Income advance form | Source, amount, settlement method, expected date. Explicit note "not income · net worth effect 0" | advances | M | 5 |
| S-40 | Financial calendar | Month grid + agenda. Markers: work (planned/completed/paid), bills, installments, advance repayment, expected salary, goals. Forecast overlay toggle. | schedules, work, journal | M | 5 |
| S-41 | Day agenda | Items for a day, actions (complete session, confirm bill) | as above | M | 5 |
| S-42 | Scheduled item editor | Recurrence rule, template | schedules | M | 5 |
| S-43 | Confirm occurrence | Opens a pre-filled form; nothing posts without confirmation | schedules | M | 5 |
| S-50 | More | Grouped module list | — | M | 4 |
| S-51 / S-52 | Accounts / account ledger | Balances per account and currency; running balance | journal | M | 4 |
| S-53 / S-54 | Transactions / transaction detail | Logical transactions (current versions), filters, swipe actions; original currency and rate shown. **Edit → change → Save** and delete with Undo (D-06, `12_…` §4). No accounting terms in default mode. | txn | M | 4 |
| S-74 | Edit history and accounting lines (**Advanced view only**) | Versions with field diffs, journal lines Dr/Cr, hidden correction entries, audit entries | txn_version, journal, audit | S | 4 |
| S-55 / S-56 | Work & employers | Employers, pay rates, sessions, unpaid list, "record payment" | work | M | 5 |
| S-57 | **Income Advance Bridge** | Per source: advance outstanding, earned unpaid, coverage, uncovered gap, expected (forecast style), actions: settle with offset / repay / record work | advances | M | 5 |
| S-58 / S-59 | Debts | Borrowed/lent, schedule, outstanding, interest | debts | M | 6 |
| S-60 / S-61 | Portfolio (Investments · Digital assets) | Separate tabs. Holdings per location (exchange/wallet/broker), lots, price entry with timestamp, current and historical valuation, stale-price flags | assets | M | 6 |
| S-62 | Budgets | Monthly limits per category | budgets | S | 7 |
| S-63 | Goals & allocations | Targets, allocate/release, progress | goals | M | 7 |
| S-64 | Forecast scenarios | Edit assumptions, compare scenarios | forecast | S | 7 |
| S-65 | Currencies, assets and prices | Fiat currencies (IQD, USD, …) and digital assets (BTC, ETH, …) in separate lists; precision; FX-rate and price history; staleness; optional price-feed switch (D-14) | fx, asset_price | M | 6 |
| S-66 | Chart of accounts | Tree, add/rename/archive, bilingual names | accounts | M | 4 |
| S-67 | Reports & export | PDF/CSV export of statements (plaintext warning), SAF destination | reporting | S | 7 |
| S-70 | Backup & restore | Status, last verified backup, recovery-methods status (D-03), manual backup, schedule, Drive connect/disconnect, version list | backup | M | 8 |
| S-71 | Restore preview | Archive metadata, counts, date, conflict analysis | backup | M | 8 |
| S-72 | Restore confirmation | Typed confirmation when local is newer; snapshot notice | backup | M | 8 |
| S-73 | Recovery methods setup | **P4 (D-20):** backup passphrase, either generated as 6 words (default) or custom per `14_…` §8.3, with re-entry and an immediate test-unwrap. **P8 (D-03):** Block Store toggle (if verified), optional Recovery Key (one-time display + re-entry check) | backup | M | 4/8 |
| S-80 | Security | Biometric on/off, auto-lock timer, lock on screen-off, screenshots allowed, change PIN, rotate DB key | security | M | 3 |
| S-85 | Settings | Language, digits, reporting currency, display decimals, available-cash horizon, chart direction, **Advanced view** (accounting details, default off), animations | settings | M | 4 |
| S-90 | Privacy & AI | What leaves the device (Drive backups encrypted; AI off by default), AI provider config, data preview | settings | M (privacy) / O (AI) | 9 |
| S-95 | Help / About / Licenses | User guide, open-source licenses | — | M | 10 |

Total: 53 screens — 46 M, 7 S (S-26, S-27, S-28, S-62, S-64, S-67, S-74); the AI part of S-90 is optional.

> Interaction details (step targets, smart defaults, gestures, motion, performance budgets, plain-language vocabulary) are specified in `12_UX_INTERACTION_DESIGN.md`. That document takes precedence for any interaction question.

### 2.1 Dashboard rule (§6 "actual database-derived information")

- Every card value comes from `:core:reporting` over the live database. No hard-coded or sample figures exist in production code. Preview/sample data is allowed only in `@Preview` and debug builds, behind a `DebugSampleData` module that is not in the release variant (enforced by a Gradle check).
- With no data, cards show an empty state ("Add your first account") instead of zeros that look like real balances.
- **Hide balances:** an eye toggle masks all amounts as `••••` app-wide (including charts' axes and tooltips) until it is toggled off. Optional "start hidden" setting.

## 3. Design system — "Dark Premium"

### 3.1 Colour tokens (initial — validated for contrast in Phase 1)

| Token | Hex | Use |
|---|---|---|
| `bg` | `#0E0F11` | App background (charcoal) |
| `surface1` | `#16181B` | Cards |
| `surface2` | `#1E2125` | Elevated cards, sheets |
| `surface3` | `#262A2F` | Graphite: inputs, selected states |
| `outline` | `#33383F` | Dividers, borders |
| `textPrimary` | `#ECEDEE` | Primary text (contrast ≈ 16:1 on bg) |
| `textSecondary` | `#A3A8AF` | Labels |
| `textTertiary` | `#6B7178` | Hints only; never for essential information |
| `gold` | `#C9A45C` | **Restrained accent**: active nav item, Quick Add, key figure underline, focus (≈ 8:1 on bg) |
| `goldBright` | `#E2C27D` | Pressed/hover, used sparingly |
| `goldDim` | `#8C7340` | Inactive accent lines |
| `positive` | `#4FB286` | Gains/inflows (always with a + sign or arrow too) |
| `negative` | `#E0645C` | Losses/outflows (always with a − sign or arrow too) |
| `warning` | `#E08A3C` | Stale rate, over-allocation (deliberately distinct from gold) |
| `forecast` | `#7FA7D9` | Forecast series, dashed, always labelled |

Gold rule: at most **one** gold element per viewport is emphasised (the primary action or the hero figure). Gold is never used for gain/loss semantics.

### 3.2 Typography

- **IBM Plex Sans Arabic** (Arabic) + **IBM Plex Sans** (Latin), both SIL OFL, bundled. One family across scripts gives consistent weight and metrics.
- Amounts use **tabular lining figures** so columns align. The hero figure is 32–36 sp SemiBold; card figures 20–22 sp; body 14–16 sp.
- Currency: code or symbol is placed after the number in Arabic and before it in English, following CLDR patterns. The number is always wrapped in a direction isolate.

### 3.3 Charts

- Vico (Compose). Interactive: tap/scrub tooltips, period zoom, legend toggle, drill-down to source records.
- Series palette and contrast are validated in Phase 1 against the dark background. Gold is reserved for the primary series; forecast is dashed `forecast`.
- Masked when hide-balances is on. Accessible alternative: every chart offers a "view as table" toggle.
- **RTL time axis:** open question D-09 for the product owner. Default proposal: mirror the time axis in Arabic (time flows right→left) with a setting to keep left→right.

### 3.4 Language and direction

- Runtime switch in Settings or Android per-app language settings. The activity is recreated; the database, ViewModels-backed drafts and the lock state are preserved. A Quick Add draft in progress survives the switch (tested).
- Every screen is screenshot-tested in **EN-LTR** and **AR-RTL**, at font scale 1.0 and 1.3.
- Icons with direction (back, chevrons, trend arrows on time axes) are mirrored. Semantic icons (charts going up = gain) are not.
- Digits setting (D-10): Western or Arabic-Indic, independent of language.
