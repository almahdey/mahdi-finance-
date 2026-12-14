# 03 — Chart of Accounts (CoA)

## 1. Rules

1. Five account types and their normal balances:
   - ASSET: debit
   - LIABILITY: credit
   - EQUITY: credit
   - INCOME: credit
   - EXPENSE: debit
2. **Group accounts** (`is_placeholder = 1`) are for reporting only and never receive postings.
3. **Leaf balance-sheet accounts are single-currency.** "Cash — USD" and "Cash — IQD" are separate accounts. This makes FX exposure explicit and keeps balances exact per currency.
4. **Income and expense accounts are multi-currency.** Lines keep their transaction currency; reports aggregate in book currency using each line's frozen `book_amount_minor`.
5. **Sub-ledger accounts are created automatically.** Creating an employer creates `1210-xx Employment Receivable — <Employer>`, `2120-xx Income Advance — <Employer>` and `4110-xx Wage Income — <Employer>`. The same applies to lenders/borrowers and investment holdings.
6. The user can add, rename and archive accounts. System accounts (`is_system = 1`) cannot be deleted. Any account with postings can be archived but not deleted.
7. Codes are stable identifiers for reports and backups. Names are bilingual for seeded accounts.

## 2. Seed chart (default for a new book)

`P` = placeholder/group · `S` = system (cannot delete) · `L` = counts as liquid for Available Cash (user-changeable) · `R` = restricted by default · `*` = created per entity (employer / counterparty / holding / currency / asset-location)

### 1000 ASSETS

| Code | English | العربية | Flags | Subtype |
|---|---|---|---|---|
| 1000 | Assets | الأصول | P S | — |
| 1100 | Cash and Cash Equivalents | النقد وما يعادله | P S | — |
| 1110-* | Cash on Hand — {currency} | نقد في اليد — {العملة} | S L * | CASH |
| 1120-* | Bank Account — {name} | حساب مصرفي — {الاسم} | L * | BANK |
| 1130-* | Mobile Wallet — {name} | محفظة إلكترونية — {الاسم} | L * | WALLET |
| 1140-* | Term Deposit — {name} | وديعة لأجل — {الاسم} | R * | TERM_DEPOSIT |
| 1200 | Receivables | الذمم المدينة | P S | — |
| 1210-* | Employment Receivable — {employer} | مستحقات العمل — {صاحب العمل} | S * | RECEIVABLE_EMPLOYMENT |
| 1220-* | Loans Receivable — {person} | قروض ممنوحة — {الشخص} | * | RECEIVABLE_LOAN |
| 1230 | Other Receivables and Refundable Deposits | ذمم مدينة أخرى وتأمينات مستردة | | RECEIVABLE_OTHER |
| 1300 | Investments | الاستثمارات | P S | — |
| 1310-* | Stocks — {holding} | أسهم — {الأصل} | * | INVESTMENT |
| 1320-* | Funds and ETFs — {holding} | صناديق — {الأصل} | * | INVESTMENT |
| 1340-* | Precious Metals — {holding} | معادن ثمينة — {الأصل} | * | INVESTMENT |
| 1350-* | Bonds and Sukuk — {holding} | سندات وصكوك — {الأصل} | * | INVESTMENT |
| 1390-* | Other Investments — {holding} | استثمارات أخرى — {الأصل} | * | INVESTMENT |
| 1400 | Digital Assets | الأصول الرقمية | P S | — (separate from cash and from traditional investments — D-04) |
| 1410-* | {asset} — {location}, e.g. BTC — Exchange, ETH — Hardware wallet | {الأصل} — {المكان} | * (not liquid by default; opt-in) | DIGITAL_ASSET |
| 1500 | Personal Fixed Assets | الأصول الشخصية الثابتة | P | — |
| 1510-* | Real Estate — {name} | عقار — {الاسم} | * | FIXED_ASSET |
| 1520-* | Vehicles — {name} | مركبة — {الاسم} | * | FIXED_ASSET |

### 2000 LIABILITIES

| Code | English | العربية | Flags | Subtype |
|---|---|---|---|---|
| 2000 | Liabilities | الالتزامات | P S | — |
| 2100 | Short-term Liabilities | التزامات قصيرة الأجل | P S | — |
| 2110-* | Credit Card — {name} | بطاقة ائتمان — {الاسم} | * | CREDIT_CARD |
| 2120-* | Income Advance Liability — {source} | سلفة على الدخل — {الجهة} | S * | ADVANCE_LIABILITY |
| 2130 | Bills Payable | فواتير مستحقة الدفع | | PAYABLE |
| 2140-* | Personal Loans Payable — {person} | قروض شخصية مستحقة — {الشخص} | * | LOAN_PAYABLE |
| 2200 | Long-term Liabilities | التزامات طويلة الأجل | P S | — |
| 2210-* | Bank Loan — {name} | قرض مصرفي — {الاسم} | * | LOAN_PAYABLE |
| 2220-* | Mortgage — {name} | رهن عقاري — {الاسم} | * | LOAN_PAYABLE |

### 3000 EQUITY

| Code | English | العربية | Flags | Notes |
|---|---|---|---|---|
| 3000 | Equity (Net Worth) | حقوق الملكية (صافي الثروة) | P S | — |
| 3100 | Opening Balance Equity | رصيد الافتتاح | S | Counter-account for opening balances only |
| 3200 | Accumulated Surplus | الفائض المتراكم | S | Computed (Σ income − Σ expense); never posted manually |

There are no period-closing entries. Personal books do not need them, and the income statement is by date range. Equity in the balance sheet = 3100 + accumulated surplus. The identity *Assets − Liabilities = Equity (book)* is a test invariant.

### 4000 INCOME

| Code | English | العربية | Flags | Notes |
|---|---|---|---|---|
| 4000 | Income | الإيرادات | P S | |
| 4100 | Employment Income | دخل العمل | P S | |
| 4110-* | Wage Income — {employer} | أجور — {صاحب العمل} | S * | Credited **only** by work accrual (W-04) or an earned-and-paid-same-time salary (W-02) |
| 4120 | Overtime and Bonuses | عمل إضافي ومكافآت | | |
| 4200 | Business and Freelance Income | دخل الأعمال الحرة | | |
| 4300 | Investment Income | دخل الاستثمار | P S | |
| 4310 | Dividends | أرباح موزعة | S | Cash returns |
| 4320 | Interest Income | فوائد/عوائد دائنة | S | Cash returns |
| 4330 | Realized Gains on Investments | أرباح محققة من الاستثمار | S | Only from a sale (W-10) |
| 4331 | Realized Gains — Digital Assets | أرباح محققة — أصول رقمية | S | Sale, swap, spend, fee disposal (W-22…W-25) |
| 4340 | Digital-Asset Rewards (staking, airdrops) | مكافآت الأصول الرقمية | S | Received in kind at fair value (W-26) |
| 4400 | Realized FX Gains | أرباح فروقات عملة محققة | S | Only from settlement/conversion (W-14, W-15, W-26) |
| 4500 | Gifts and Support Received | هدايا ومساعدات مستلمة | | |
| 4900 | Other Income | إيرادات أخرى | | |

> **Not income, by construction:** income advances (2120), loan proceeds (2140/2210), transfers between owned accounts, unrealized gains (computed, never posted), and expected/planned income (never posted).

### 5000 EXPENSES

| Code | English | العربية |
|---|---|---|
| 5000 | Expenses (P S) | المصروفات |
| 5100 | Housing and Rent | السكن والإيجار |
| 5200 | Utilities (electricity, generator, water, internet, phone) | الخدمات (كهرباء، مولدة، ماء، إنترنت، هاتف) |
| 5300 | Food and Groceries | الطعام والمواد الغذائية |
| 5400 | Transport and Fuel | النقل والوقود |
| 5500 | Health and Medical | الصحة والعلاج |
| 5600 | Education | التعليم |
| 5700 | Family Support | إعالة الأسرة |
| 5750 | Religious Obligations (Khums, Zakat, Sadaqah) | الحقوق الشرعية (خمس، زكاة، صدقات) |
| 5800 | Personal and Clothing | مصاريف شخصية وملابس |
| 5850 | Leisure and Travel | ترفيه وسفر |
| 5900 | Financial Costs (P) | تكاليف مالية |
| 5910 | Interest Expense | فوائد مدينة |
| 5920 | Bank and Transfer Fees | رسوم مصرفية وتحويل |
| 5925 | Network (gas) Fees | رسوم الشبكة (الغاز) |
| 5930 | Realized Losses on Investments (S) | خسائر محققة من الاستثمار |
| 5931 | Realized Losses — Digital Assets (S) | خسائر محققة — أصول رقمية |
| 5940 | Realized FX Losses (S) | خسائر فروقات عملة محققة |
| 5950 | Bad Debts Written Off | ديون معدومة |
| 5990 | Other Expenses | مصروفات أخرى |

> "Generator" (مولدة) is listed under Utilities on purpose: private generator subscriptions are a standard household cost in Iraq (assumption A-02).

## 3. Currency seed

**Fiat currencies (D-04, accepted 2026-12-14):**

- Seeded active: **IQD** (exponent **0**: whole dinars, owner decision 2026-12-14) and **USD** (2). *(Rev 3)*
- Available to activate: EUR, SAR, AED, KWD (3), JOD (3), TRY, IRR, GBP, and more.

**Digital assets** (separate catalogue `asset`, see `13_…`):

- Seeded active: **BTC** (8 decimals) and **ETH** (18).
- Available: USDT (6 by default), plus user-defined tokens (0–18 decimals).
- Digital assets are never used as a transaction or book currency.

- The **recording exponent** is the unit amounts are recorded in. It is ISO 4217 by default, except **IQD = 0** (whole dinars, owner decision; no fils). It is locked after first use. *(Rev 3)*
- Display shows stored values exactly (IQD without decimals, USD with 2). Converted values follow `05_…` §5.2 R-6.

## 4. Book (base) currency

- Chosen at onboarding (default IQD), stored in `meta.book_currency`.
- **Reporting currency** can differ and can be changed at any time. Reports translate book amounts using rates as of the report date for balances, and each line's historical rate for flows (see `05_…` §4).
- **Changing the book currency itself** is a guarded maintenance operation:
  1. It re-translates every line's `book_amount_minor` using the **historical rate on that line's date**. Today's rate is never used.
  2. It is blocked with a list of missing historical rates until they are supplied.
  3. It runs on a staging copy and swaps atomically, like a restore.

## 5. Account-kind posting matrix (validator input)

The posting engine refuses entries whose `kind` touches an account subtype outside this matrix. This is how "transfers must not create income or expenses" is enforced structurally.

| Entry kind | Allowed debit subtypes | Allowed credit subtypes |
|---|---|---|
| TRANSFER | CASH, BANK, WALLET, TERM_DEPOSIT, CREDIT_CARD (payment) | CASH, BANK, WALLET, TERM_DEPOSIT, CREDIT_CARD (cash advance) |
| TRANSFER_FEE (an optional line within TRANSFER) | Expense 5920 only | — |
| WORK_ACCRUAL | RECEIVABLE_EMPLOYMENT | Income 4110-*/4120 |
| WAGE_SETTLEMENT | CASH, BANK, WALLET, ADVANCE_LIABILITY (offset); FX loss 5940 | RECEIVABLE_EMPLOYMENT; FX gain 4400 |
| ADVANCE_RECEIPT | CASH, BANK, WALLET | ADVANCE_LIABILITY |
| ADVANCE_REPAYMENT | ADVANCE_LIABILITY | CASH, BANK, WALLET |
| INCOME | CASH, BANK, WALLET, RECEIVABLE_OTHER | Income except 4110-* when an open employment receivable exists for that employer (double-count guard, W-02) |
| EXPENSE | Expense | CASH, BANK, WALLET, CREDIT_CARD, PAYABLE |
| INVEST_BUY | INVESTMENT | CASH, BANK, WALLET |
| INVEST_SELL | CASH, BANK, WALLET; loss 5930 | INVESTMENT; gain 4330 |
| INVEST_INCOME | CASH, BANK, WALLET | 4310, 4320 |
| DIGITAL_BUY / DIGITAL_SELL | DIGITAL_ASSET ; CASH/BANK/WALLET + 5931 | CASH/BANK/WALLET ; DIGITAL_ASSET + 4331 |
| DIGITAL_SWAP | DIGITAL_ASSET (received) ; 5931 | DIGITAL_ASSET (given) ; 4331 |
| DIGITAL_TRANSFER (own wallets) | DIGITAL_ASSET (same asset) ; 5925 fee ; 5931 | DIGITAL_ASSET (same asset) ; 4331 — **no income/expense on the moved quantity** |
| DIGITAL_SPEND | Expense ; 5931 | DIGITAL_ASSET ; 4331 |
| DIGITAL_RECEIVE | DIGITAL_ASSET | 4340 / Income / RECEIVABLE_EMPLOYMENT (settlement) ; 4400 |
| DEBT_BORROW / DEBT_REPAY | CASH/BANK/WALLET ; LOAN_PAYABLE + 5910 | LOAN_PAYABLE ; CASH/BANK/WALLET |
| DEBT_LEND / DEBT_COLLECT / DEBT_WRITEOFF | RECEIVABLE_LOAN ; CASH/BANK/WALLET ; 5950 | CASH/BANK/WALLET ; RECEIVABLE_LOAN ; RECEIVABLE_LOAN |
| FX_CONVERSION | CASH/BANK/WALLET (currency A); 5940 | CASH/BANK/WALLET (currency B); 4400 |
| OPENING_BALANCE | any balance-sheet account / 3100 | any balance-sheet account / 3100 |
| ADJUSTMENT | any (reason required, flagged in reports) | any |
| REVERSAL | mirror of the reversed entry | mirror |
