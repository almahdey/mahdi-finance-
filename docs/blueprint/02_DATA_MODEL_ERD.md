# 02 — Data Model and ER Diagram

Storage: one SQLCipher-encrypted SQLite database (`mahdi.db`) accessed through Room. All money columns are `INTEGER` minor units. Rates, prices and quantities are `TEXT` canonical decimal strings, parsed to `BigDecimal`. `REAL` is never used. All IDs are `INTEGER PRIMARY KEY` (rowid), with an additional `uuid TEXT UNIQUE` on user-facing records for stable references in backups and AI source citations.

## 1. ER diagram — ledger core

```mermaid
erDiagram
  CURRENCY ||--o{ ACCOUNT : "denominates"
  CURRENCY ||--o{ FX_RATE : "base/quote"
  ACCOUNT ||--o{ ACCOUNT : "parent of"
  COUNTERPARTY ||--o{ ACCOUNT : "sub-ledger for"
  JOURNAL_ENTRY ||--|{ JOURNAL_LINE : "has 2..n"
  JOURNAL_ENTRY |o--o| JOURNAL_ENTRY : "reverses"
  ACCOUNT ||--o{ JOURNAL_LINE : "posted to"
  CURRENCY ||--o{ JOURNAL_LINE : "transaction currency"
  FX_RATE |o--o{ JOURNAL_LINE : "applied rate"
  JOURNAL_LINE ||--o{ SETTLEMENT : "open item (debit side)"
  JOURNAL_LINE ||--o{ SETTLEMENT : "settling line"
  ACCOUNT ||--|| ACCOUNT_BALANCE_CACHE : "cached balance per currency"
  TXN ||--|{ TXN_VERSION : "versions (edit history)"
  TXN_VERSION ||--|| JOURNAL_ENTRY : "posted as"
  TXN ||--o{ JOURNAL_ENTRY : "all entries incl. hidden corrections"
  ASSET |o--o{ JOURNAL_LINE : "quantity of"

  TXN {
    int id PK
    text uuid
    text user_type "EXPENSE INCOME TRANSFER WORK ADVANCE DEBT INVESTMENT ..."
    int current_version
    int created_at
    int updated_at
    int deleted_at "nullable"
  }
  TXN_VERSION {
    int id PK
    int txn_id FK
    int version
    text form_snapshot_json "exact user form fields"
    int entry_id FK
    int reversal_entry_id FK "nullable"
    text reason "CREATE EDIT DELETE UNDO CASCADE"
    text diff_json
    int changed_at
  }

  CURRENCY {
    text code PK "ISO 4217 e.g. IQD"
    int exponent "recording-unit digits: IQD 0 (whole dinars), USD 2"
    text symbol
    text name_en
    text name_ar
    int is_active
    int locked "1 once used; exponent immutable"
  }
  FX_RATE {
    int id PK
    text base_code FK "1 unit of quote = rate x base"
    text quote_code FK
    text rate "canonical decimal, >0, <=18 dp (05 §5)"
    text rate_date "ISO date"
    text source "MANUAL | TRANSACTION | IMPORT"
    int created_at
  }
  ACCOUNT {
    int id PK
    text uuid
    text code "e.g. 1120-03"
    text name_en
    text name_ar
    text type "ASSET LIABILITY EQUITY INCOME EXPENSE"
    text subtype "CASH BANK WALLET RECEIVABLE_EMPLOYMENT ..."
    int parent_id FK
    text currency_code FK "required for balance-sheet leaf accounts"
    int counterparty_id FK "nullable"
    int is_liquid "counts toward Available Cash"
    int is_restricted "excluded from Available Cash"
    int is_placeholder "group node: no postings"
    int is_system "seeded, cannot delete"
    int archived
  }
  COUNTERPARTY {
    int id PK
    text uuid
    text name
    text kind "EMPLOYER PERSON INSTITUTION BROKER MERCHANT"
    text note
  }
  JOURNAL_ENTRY {
    int id PK
    text uuid
    int entry_no "gapless per year"
    text entry_date "business date"
    text kind "INCOME EXPENSE TRANSFER WORK_ACCRUAL WAGE_SETTLEMENT ADVANCE_RECEIPT ..."
    text description
    text status "DRAFT POSTED"
    int reversal_of_id FK
    text source_type "WORK_SESSION ADVANCE DEBT ASSET_TRADE SCHEDULE AI_SUGGESTION ..."
    int source_id
    int txn_id FK "logical transaction"
    int is_system_correction "1 = hidden mirror created by an edit"

    int created_at
    int posted_at
  }
  JOURNAL_LINE {
    int id PK
    int entry_id FK
    int line_no
    int account_id FK
    text side "D or C"
    int amount_minor "in transaction currency, > 0"
    text currency_code FK
    text rate "rate used to book currency"
    int fx_rate_id FK "nullable (rate typed by user)"
    int book_amount_minor "in book currency, >= 0"
    int asset_id FK "asset lines only"
    text quantity_atomic "integer string in atomic units e.g. satoshi, wei"
    int lot_id FK "asset lines only"
    text memo
  }
  SETTLEMENT {
    int id PK
    int open_line_id FK "receivable/advance/loan line"
    int settling_line_id FK
    int amount_minor "transaction currency"
    int book_amount_minor "carrying value relieved"
  }
  ACCOUNT_BALANCE_CACHE {
    int account_id PK
    text currency_code PK
    int debit_minor
    int credit_minor
    int debit_book_minor
    int credit_book_minor
  }
```

## 2. ER diagram — sub-ledgers and planning

```mermaid
erDiagram
  COUNTERPARTY ||--o{ PAY_RATE : "employer rates"
  COUNTERPARTY ||--o{ WORK_SESSION : "work for"
  PAY_RATE ||--o{ WORK_SESSION : "priced by"
  WORK_SESSION |o--o| JOURNAL_ENTRY : "accrual entry"
  COUNTERPARTY ||--o{ INCOME_ADVANCE : "advance from"
  INCOME_ADVANCE ||--|| JOURNAL_ENTRY : "receipt entry"
  COUNTERPARTY ||--o{ DEBT : "with"
  DEBT ||--o{ DEBT_INSTALLMENT : "schedule"
  DEBT ||--|| ACCOUNT : "liability/receivable account"
  ASSET ||--o{ INVESTMENT_LOT : "lots"
  ASSET ||--o{ ASSET_PRICE : "prices"
  ACCOUNT ||--o{ INVESTMENT_LOT : "lots held in"
  ASSET ||--o{ ASSET_BALANCE_CACHE : "quantity per account"
  INVESTMENT_LOT ||--o{ LOT_DISPOSAL : "sold via"
  SCHEDULE_RULE ||--o{ SCHEDULED_OCCURRENCE : "generates"
  SCHEDULED_OCCURRENCE |o--o| JOURNAL_ENTRY : "confirmed as"
  GOAL ||--o{ ALLOCATION : "funded by"
  BUDGET ||--o{ BUDGET_LINE : "limits"
  BUDGET ||--o{ ALLOCATION : "envelope"
  ACCOUNT ||--o{ ALLOCATION : "earmarked from"
  FORECAST_SCENARIO ||--o{ FORECAST_ASSUMPTION : "parameters"
  SUGGESTION |o--o| JOURNAL_ENTRY : "applied as"

  PAY_RATE {
    int id PK
    int counterparty_id FK
    text basis "HOURLY DAILY PER_SESSION MONTHLY"
    int amount_minor
    text currency_code
    text overtime_multiplier "decimal"
    text effective_from
    text effective_to
  }
  WORK_SESSION {
    int id PK
    text uuid
    int counterparty_id FK
    int pay_rate_id FK
    int start_at
    int end_at
    int break_minutes
    text quantity "hours/days decimal"
    int rate_amount_minor "snapshot of rate"
    int gross_minor
    text currency_code
    text status "PLANNED COMPLETED CANCELLED"
    int accrual_entry_id FK "set only when COMPLETED"
  }
  INCOME_ADVANCE {
    int id PK
    text uuid
    int counterparty_id FK
    int liability_account_id FK
    int receipt_entry_id FK
    int amount_minor
    text currency_code
    text settlement_method "OFFSET_WAGES REPAY_CASH"
    text expected_settlement_date
  }
  DEBT {
    int id PK
    text direction "BORROWED LENT"
    int counterparty_id FK
    int account_id FK
    int principal_minor
    text currency_code
    text interest_rate "annual decimal, nullable"
    text interest_method "NONE SIMPLE AMORTIZING"
    text start_date
    text due_date
  }
  DEBT_INSTALLMENT {
    int id PK
    int debt_id FK
    text due_date
    int principal_minor
    int interest_minor
    int settled_entry_id FK
  }
  ASSET {
    int id PK
    text symbol "BTC ETH USDT AAPL ..."
    text name
    text asset_class "DIGITAL STOCK FUND ETF BOND GOLD OTHER"
    int decimals "atomic precision: BTC 8, ETH 18"
    text network "nullable, digital assets"
    text peg_currency "nullable, stablecoins"
    text quote_currency "default USD"
    text cost_method "FIFO AVERAGE"
    int locked "decimals immutable once used"
  }
  INVESTMENT_LOT {
    int id PK
    int asset_id FK
    int account_id FK "wallet or broker location"
    int open_line_id FK
    text acquired_date
    text quantity_atomic
    text remaining_quantity_atomic
    int cost_minor "quote currency incl. fees"
    int cost_book_minor
    int remaining_cost_book_minor
  }
  LOT_DISPOSAL {
    int id PK
    int lot_id FK
    int sell_entry_id FK
    text quantity_atomic
    int cost_relieved_minor
    int cost_relieved_book_minor
  }
  ASSET_PRICE {
    int id PK
    int asset_id FK
    text quote_currency
    text price "decimal per whole unit"
    int observed_at "UTC ms"
    text kind "SPOT DAILY_CLOSE TRADE"
    text source "MANUAL TRADE FEED IMPORT"
  }
  ASSET_BALANCE_CACHE {
    int account_id PK
    int asset_id PK
    text quantity_atomic
  }
  SCHEDULE_RULE {
    int id PK
    text kind "BILL SALARY_EXPECTED INSTALLMENT ADVANCE_REPAYMENT TRANSFER CUSTOM"
    text rrule "RFC 5545 subset"
    text template_json "accounts, amount, currency"
    int is_inflow
    int active
  }
  SCHEDULED_OCCURRENCE {
    int id PK
    int rule_id FK
    text due_date
    int amount_minor
    text currency_code
    text status "PENDING CONFIRMED SKIPPED"
    int posted_entry_id FK
  }
  GOAL {
    int id PK
    text name
    int target_minor
    text currency_code
    text target_date
    text status
  }
  BUDGET {
    int id PK
    text name
    text period "MONTHLY CUSTOM"
    text start_date
  }
  BUDGET_LINE {
    int id PK
    int budget_id FK
    int expense_account_id FK
    int limit_minor
    text currency_code
  }
  ALLOCATION {
    int id PK
    int goal_id FK
    int budget_id FK
    int source_account_id FK
    int amount_minor
    text currency_code
    int created_at
    int released_at
  }
  FORECAST_SCENARIO {
    int id PK
    text name "BASE CONSERVATIVE OPTIMISTIC custom"
    int horizon_days
  }
  FORECAST_ASSUMPTION {
    int id PK
    int scenario_id FK
    text key "INCOME_REALIZATION EXPENSE_FACTOR RECEIVABLE_DELAY_DAYS ..."
    text value
  }
  SUGGESTION {
    int id PK
    text origin "RULE AI"
    text kind
    text payload_json
    text source_refs_json
    text assumptions_json
    text status "PROPOSED ACCEPTED REJECTED EXPIRED"
    int applied_entry_id FK
  }
```

## 3. ER diagram — system tables

```mermaid
erDiagram
  META {
    text key PK "schema_version install_id lineage_id data_generation book_currency"
    text value
  }
  SETTING {
    text key PK "available_cash_horizon_days auto_lock_seconds hide_balances ai_enabled ..."
    text value
  }
  DASHBOARD_CARD {
    int id PK
    text card_type
    int position
    int visible
    text config_json
  }
  BACKUP_RECORD {
    int id PK
    text location "LOCAL_OUTBOX DRIVE_APPDATA EXPORT"
    text remote_file_id
    text sha256
    int size_bytes
    int data_generation
    int schema_version
    text status "CREATED UPLOADING UPLOADED VERIFIED FAILED PRUNED"
    text error_code
    int created_at
  }
  RECOVERY_SLOT {
    int id PK
    text method "PASSWORD RECOVERY_KEY BLOCKSTORE PASSKEY_PRF"
    text params_json "kdf params, salt"
    text wrapped_bmk "base64; absent for BLOCKSTORE"
    int created_at
    int disabled_at
  }
  AUDIT_LOG {
    int id PK
    int at
    text action "POST REVERSE RESTORE PIN_CHANGE AI_ACCEPT ..."
    text entity
    int entity_id
    text detail_json "no secrets"
  }
```

## 4. Integrity rules

### 4.1 Column constraints (CHECK)

| Table | Constraint |
|---|---|
| `journal_line` | `amount_minor > 0`; `book_amount_minor >= 0`; `side IN ('D','C')`; if `currency_code = book currency` then `amount_minor = book_amount_minor` (enforced in the trigger, because book currency lives in `meta`) |
| `account` | Placeholder accounts cannot receive lines (trigger). Balance-sheet leaf accounts must have `currency_code`. |
| `currency` | `exponent BETWEEN 0 AND 4`. `exponent` immutable when `locked = 1` (trigger). |
| `fx_rate` | `rate` matches the decimal regex and is > 0; `UNIQUE(base_code, quote_code, rate_date, source)` |
| `work_session` | `status = 'COMPLETED'` ⇔ `accrual_entry_id IS NOT NULL` (trigger) |
| `allocation` | `amount_minor > 0`. Allocations **never** reference journal tables. |

### 4.2 Balance guarantee and triggers (the last line of defence) *(Rev 2, B-11 item 5)*

**How a balanced entry is guaranteed when a transaction completes.** SQLite cannot defer a multi-row check to commit time, so the guarantee uses a **status transition** instead.

1. `PostingService` (the only write path) opens **one** SQLite transaction (Room `withTransaction`).
2. It inserts `journal_entry` with `status = 'DRAFT'`, then inserts the lines. While the entry is a DRAFT, intermediate states are legitimate: one line, unbalanced lines, edited lines. **No trigger checks balance at this stage.**
3. It runs `UPDATE journal_entry SET status = 'POSTED'`. Trigger T1 checks the balance at this moment.
4. It commits. If anything fails (validation, trigger abort, process death), the whole transaction rolls back and **no DRAFT or partial rows survive**. A seamless edit (mirror reversal, new entry, relinks, lot replay) is a single transaction of this kind.
5. Reports and balance caches read **POSTED rows only**. At every unlock, a consistency job asserts that there are 0 DRAFT entries. Finding any is an integrity alert; by construction it should be impossible.

```sql
-- T0: entries are born DRAFT; nobody can insert an already-posted entry
CREATE TRIGGER trg_entry_insert_draft_only
BEFORE INSERT ON journal_entry WHEN NEW.status <> 'DRAFT'
BEGIN SELECT RAISE(ABORT, 'LEDGER_POST_VIA_DRAFT_ONLY'); END;

-- T1: DRAFT→POSTED only if ≥ 2 lines, balanced in book currency (dinars), and,
--     when all lines share one currency, balanced in that currency too
CREATE TRIGGER trg_entry_post_balanced
BEFORE UPDATE OF status ON journal_entry
WHEN NEW.status = 'POSTED' AND OLD.status = 'DRAFT'
BEGIN
  SELECT RAISE(ABORT, 'LEDGER_UNBALANCED') WHERE
     (SELECT COALESCE(SUM(CASE side WHEN 'D' THEN book_amount_minor ELSE -book_amount_minor END), 0)
        FROM journal_line WHERE entry_id = NEW.id) <> 0
  OR (SELECT COUNT(*) FROM journal_line WHERE entry_id = NEW.id) < 2
  OR ((SELECT COUNT(DISTINCT currency_code) FROM journal_line WHERE entry_id = NEW.id) = 1
      AND (SELECT SUM(CASE side WHEN 'D' THEN amount_minor ELSE -amount_minor END)
             FROM journal_line WHERE entry_id = NEW.id) <> 0);
END;

-- T2: posted entries are immutable (no update, no un-posting, no delete)
CREATE TRIGGER trg_entry_immutable BEFORE UPDATE ON journal_entry WHEN OLD.status = 'POSTED'
BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END;
CREATE TRIGGER trg_entry_no_delete BEFORE DELETE ON journal_entry WHEN OLD.status = 'POSTED'
BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END;

-- T3: lines of posted entries cannot be changed, deleted, added, or moved in
CREATE TRIGGER trg_line_no_update BEFORE UPDATE ON journal_line
WHEN (SELECT status FROM journal_entry WHERE id = OLD.entry_id) = 'POSTED'
  OR (SELECT status FROM journal_entry WHERE id = NEW.entry_id) = 'POSTED'
BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END;
CREATE TRIGGER trg_line_no_delete BEFORE DELETE ON journal_line
WHEN (SELECT status FROM journal_entry WHERE id = OLD.entry_id) = 'POSTED'
BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END;
CREATE TRIGGER trg_line_no_insert_into_posted BEFORE INSERT ON journal_line
WHEN (SELECT status FROM journal_entry WHERE id = NEW.entry_id) = 'POSTED'
BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END;

-- T4: a line in the book currency carries identical amount and book value (§4.1),
--     on insert and on any later update of a DRAFT line
CREATE TRIGGER trg_line_book_ccy_identity BEFORE INSERT ON journal_line
WHEN NEW.currency_code = (SELECT value FROM meta WHERE key = 'book_currency')
 AND NEW.amount_minor <> NEW.book_amount_minor
BEGIN SELECT RAISE(ABORT, 'LEDGER_BOOK_CCY_MISMATCH'); END;
CREATE TRIGGER trg_line_book_ccy_identity_upd BEFORE UPDATE ON journal_line
WHEN NEW.currency_code = (SELECT value FROM meta WHERE key = 'book_currency')
 AND NEW.amount_minor <> NEW.book_amount_minor
BEGIN SELECT RAISE(ABORT, 'LEDGER_BOOK_CCY_MISMATCH'); END;
```

Column constraints: `amount_minor > 0`, `book_amount_minor >= 0`, `side IN ('D','C')`, `status IN ('DRAFT','POSTED')`.

**Verified (TEST_REPORT E-22).** A script extracted the SQL block above **from this file** and ran it in SQLite 3.53.1 against 16 cases (TDB-01…12 of `10_…` §4a, several with a/b variants). Result: **16/16 pass**. Every rejected case was also checked to leave the tables unchanged.

| Case | Outcome |
|---|---|
| Intermediate DRAFT writes, including unbalanced and edited lines | Allowed |
| Balanced post | Committed |
| Multi-currency entry with an FX line | Posted |
| Insert directly as POSTED | Rejected |
| Unbalanced book post; single-line post; single-currency imbalance | Rejected |
| Update, delete or insert into a posted entry's lines; move a draft line into a posted entry | Rejected |
| Un-post an entry; delete a posted entry | Rejected |
| Book-currency line with amount ≠ book value, on insert or on update of a DRAFT line | Rejected |
| After all rollbacks | 0 DRAFT rows remain |

The same tests become raw-SQL instrumented tests against SQLCipher in P3 (TDB-01…12).

- **Reversal = new entry.** "Unposting" never happens.

### 4.3 Derived states (computed, never stored as truth)

| Derived | Definition |
|---|---|
| Work session payment status | Sum of `settlement.amount_minor` against the session's receivable line: 0 → UNPAID, partial → PARTIALLY_PAID, equal → PAID |
| Advance outstanding | Credit line of the receipt − Σ settlements against it |
| Debt outstanding | Balance of the debt's account in its currency |
| Lot remaining | `remaining_quantity_atomic` and `remaining_cost_book_minor` are stored for speed but **rebuildable** from `lot_disposal`; a consistency test asserts equality |
| Asset quantity per account | `asset_balance_cache` is rebuildable from `journal_line.quantity_atomic` (BigInteger sum in Kotlin, never SQL) |
| Current state of a transaction | The `txn_version` with `version = txn.current_version`; hidden correction entries are excluded from lists, never from reports (INV-13) |
| Account balance | `account_balance_cache` is rebuildable from `journal_line`; a consistency test asserts equality |

## 5. Indexes (initial)

- `journal_line(account_id, currency_code)`, `journal_line(entry_id)`
- `journal_entry(entry_date)`, `journal_entry(source_type, source_id)`, `journal_entry(reversal_of_id)`
- `settlement(open_line_id)`, `settlement(settling_line_id)`
- `work_session(counterparty_id, start_at)`, `work_session(status)`
- `fx_rate(base_code, quote_code, rate_date DESC)`
- `asset_price(asset_id, observed_at DESC)`
- `txn(updated_at)`, `txn_version(txn_id, version)`
- FTS5 virtual table `txn_fts` (notes, category, account, counterparty names) for global search (`12_…` §3.3)
- `scheduled_occurrence(due_date, status)`

## 6. Migrations and schema export

- Room `exportSchema = true`. Schemas are committed under `core/data/schemas/`.
- Every schema change ships with an explicit `Migration` and a `MigrationTestHelper` test. No destructive fallback, ever (`fallbackToDestructiveMigration` is forbidden by a lint rule).
- The backup archive records `schema_version`. Restoring an older archive runs migrations on the **staging** copy before the swap.

## 7. Notes on design choices

- **Why `book_amount_minor` on every line?** It freezes the historical conversion (§3: "do not recalculate historical transaction values using today's rate"), while `amount_minor` + `currency_code` + `rate` preserve the original transaction (§3: "preserve original currency and applicable rate").
- **Why quantities and rates as TEXT?** Asset quantities are stored as **integer strings of atomic units** (satoshi, wei). ETH's 18 decimals overflow a `Long` above 9.22 ETH. Rates and prices need about 10–18 significant decimals. TEXT plus BigInteger/BigDecimal gives exactness; these values are never summed in SQL. See `13_…` §2.
- **Why `txn` + `txn_version`?** This is the seamless edit (D-06): the user edits a form snapshot while the journal stays append-only. See `04_…` W-20.
- **Why categories are accounts:** income/expense categories *are* income/expense accounts in the chart of accounts. "Spending by category" is then just account balances, with no parallel taxonomy that could drift.
