package com.mahdi.finance.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class BalanceRow(val accountId: Long, val amount: Long, val book: Long)

data class AccountTotalRow(val accountId: Long, val book: Long)

data class DayTotalRow(val day: String, val income: Long, val expense: Long)

data class DayNetRow(val day: String, val book: Long)

data class AccountDayRow(val accountId: Long, val day: String, val book: Long)

@Dao
interface RefDao {
    @Query("SELECT value FROM meta WHERE key = :key")
    suspend fun meta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(m: MetaEntity)

    @Query("SELECT value FROM setting WHERE key = :key")
    suspend fun setting(key: String): String?

    @Query("SELECT * FROM setting")
    fun settings(): Flow<List<SettingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(s: SettingEntity)

    @Query("SELECT * FROM currency ORDER BY is_active DESC, code")
    fun currencies(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currency WHERE is_active = 1 ORDER BY code")
    suspend fun activeCurrencies(): List<CurrencyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCurrency(c: CurrencyEntity)

    @Query("UPDATE currency SET is_active = :active WHERE code = :code")
    suspend fun setCurrencyActive(code: String, active: Boolean)

    @Query("UPDATE currency SET locked = 1 WHERE code = :code")
    suspend fun lockCurrency(code: String)

    @Insert
    suspend fun insertRate(r: FxRateEntity): Long

    /** Latest rate per foreign currency (by rate date, then insertion). */
    @Query(
        """SELECT r.* FROM fx_rate r WHERE r.id = (
             SELECT r2.id FROM fx_rate r2 WHERE r2.quote_code = r.quote_code AND r2.base_code = r.base_code
             ORDER BY r2.rate_date DESC, r2.id DESC LIMIT 1)""",
    )
    fun latestRates(): Flow<List<FxRateEntity>>

    @Query("SELECT * FROM fx_rate WHERE quote_code = :quote ORDER BY rate_date DESC, id DESC LIMIT 1")
    suspend fun latestRate(quote: String): FxRateEntity?

    @Query("SELECT * FROM fx_rate ORDER BY rate_date DESC, id DESC LIMIT 200")
    fun rateHistory(): Flow<List<FxRateEntity>>

    @Insert
    suspend fun audit(a: AuditLogEntity): Long
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM account ORDER BY code")
    fun all(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM account ORDER BY code")
    suspend fun allNow(): List<AccountEntity>

    @Query("SELECT * FROM account WHERE id = :id")
    suspend fun byId(id: Long): AccountEntity?

    @Query("SELECT * FROM account WHERE code = :code")
    suspend fun byCode(code: String): AccountEntity?

    @Query("SELECT code FROM account WHERE code LIKE :prefix || '-%'")
    suspend fun codesWithPrefix(prefix: String): List<String>

    @Insert
    suspend fun insert(a: AccountEntity): Long

    @Update
    suspend fun update(a: AccountEntity)

    @Query("SELECT * FROM counterparty WHERE archived = 0 ORDER BY name")
    fun counterparties(): Flow<List<CounterpartyEntity>>

    @Query("SELECT * FROM counterparty WHERE id = :id")
    suspend fun counterparty(id: Long): CounterpartyEntity?

    @Insert
    suspend fun insertCounterparty(c: CounterpartyEntity): Long

    @Update
    suspend fun updateCounterparty(c: CounterpartyEntity)

    @Query("SELECT * FROM account WHERE counterparty_id = :cp")
    suspend fun accountsOf(cp: Long): List<AccountEntity>
}

@Dao
interface LedgerDao {
    @Insert
    suspend fun insertEntry(e: JournalEntryEntity): Long

    @Insert
    suspend fun insertLines(lines: List<JournalLineEntity>)

    /** DRAFT → POSTED: trigger T1 checks the balance here. */
    @Query("UPDATE journal_entry SET status = 'POSTED', posted_at = :at WHERE id = :id AND status = 'DRAFT'")
    suspend fun markPosted(id: Long, at: Long): Int

    @Query("SELECT COALESCE(MAX(entry_no), 0) + 1 FROM journal_entry WHERE substr(entry_date, 1, 4) = :year")
    suspend fun nextEntryNo(year: String): Long

    @Query("SELECT * FROM journal_entry WHERE id = :id")
    suspend fun entry(id: Long): JournalEntryEntity?

    @Query("SELECT * FROM journal_line WHERE entry_id = :entryId ORDER BY line_no")
    suspend fun lines(entryId: Long): List<JournalLineEntity>

    @Query("SELECT * FROM journal_entry WHERE txn_id = :txnId ORDER BY id")
    suspend fun entriesOfTxn(txnId: Long): List<JournalEntryEntity>

    @Query("SELECT COUNT(*) FROM journal_entry WHERE status = 'DRAFT'")
    suspend fun draftCount(): Int

    @Query(
        """SELECT l.account_id AS accountId,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.amount_minor ELSE -l.amount_minor END), 0) AS amount,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           WHERE e.status = 'POSTED' GROUP BY l.account_id""",
    )
    fun balances(): Flow<List<BalanceRow>>

    @Query(
        """SELECT l.account_id AS accountId,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.amount_minor ELSE -l.amount_minor END), 0) AS amount,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           WHERE e.status = 'POSTED' GROUP BY l.account_id""",
    )
    suspend fun balancesNow(): List<BalanceRow>

    /** Book movement per income/expense account in [from, to] (debit-positive). */
    @Query(
        """SELECT l.account_id AS accountId,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           JOIN account a ON a.id = l.account_id
           WHERE e.status = 'POSTED' AND a.type IN ('INCOME', 'EXPENSE')
             AND e.entry_date >= :from AND e.entry_date <= :to
           GROUP BY l.account_id""",
    )
    fun pnl(from: String, to: String): Flow<List<AccountTotalRow>>

    /** Daily income and expense (book) in [from, to]; realized FX (4400/5940) is included as income/expense. */
    @Query(
        """SELECT e.entry_date AS day,
             COALESCE(SUM(CASE WHEN a.type = 'INCOME' THEN (CASE l.side WHEN 'C' THEN l.book_amount_minor ELSE -l.book_amount_minor END) ELSE 0 END), 0) AS income,
             COALESCE(SUM(CASE WHEN a.type = 'EXPENSE' THEN (CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END) ELSE 0 END), 0) AS expense
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           JOIN account a ON a.id = l.account_id
           WHERE e.status = 'POSTED' AND a.type IN ('INCOME', 'EXPENSE')
             AND e.entry_date >= :from AND e.entry_date <= :to
           GROUP BY e.entry_date ORDER BY e.entry_date""",
    )
    fun daily(from: String, to: String): Flow<List<DayTotalRow>>

    /**
     * Net change of everything owned minus owed (book, debit-positive over asset and liability
     * accounts) per day. Its running sum is net worth at recorded values; read-only, for trends.
     */
    @Query(
        """SELECT e.entry_date AS day,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           JOIN account a ON a.id = l.account_id
           WHERE e.status = 'POSTED' AND a.type IN ('ASSET', 'LIABILITY')
           GROUP BY e.entry_date ORDER BY e.entry_date""",
    )
    fun netByDay(): Flow<List<DayNetRow>>

    /** Date of the last posted movement on each account (a value's "as of" date). Read-only. */
    @Query(
        """SELECT l.account_id AS accountId, MAX(e.entry_date) AS day, 0 AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           WHERE e.status = 'POSTED'
           GROUP BY l.account_id""",
    )
    fun lastMovement(): Flow<List<AccountDayRow>>

    /** Book movement per income/expense account per day since [from] (debit-positive). */
    @Query(
        """SELECT l.account_id AS accountId, e.entry_date AS day,
             COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) AS book
           FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id
           JOIN account a ON a.id = l.account_id
           WHERE e.status = 'POSTED' AND a.type IN ('INCOME', 'EXPENSE') AND e.entry_date >= :from
           GROUP BY l.account_id, e.entry_date""",
    )
    fun pnlByDay(from: String): Flow<List<AccountDayRow>>

    @Query(
        """SELECT e.* FROM journal_entry e JOIN journal_line l ON l.entry_id = e.id
           WHERE l.account_id = :accountId AND e.status = 'POSTED'
           GROUP BY e.id ORDER BY e.entry_date DESC, e.id DESC LIMIT 300""",
    )
    fun entriesForAccount(accountId: Long): Flow<List<JournalEntryEntity>>
}

@Dao
interface TxnDao {
    @Insert
    suspend fun insert(t: TxnEntity): Long

    @Update
    suspend fun update(t: TxnEntity)

    @Query("SELECT * FROM txn WHERE id = :id")
    suspend fun byId(id: Long): TxnEntity?

    @Insert
    suspend fun insertVersion(v: TxnVersionEntity): Long

    @Query("UPDATE txn_version SET reversal_entry_id = :reversal WHERE txn_id = :txnId AND version = :version")
    suspend fun setReversal(txnId: Long, version: Int, reversal: Long)

    @Query("SELECT * FROM txn_version WHERE txn_id = :txnId ORDER BY version")
    suspend fun versions(txnId: Long): List<TxnVersionEntity>

    @Query("SELECT * FROM txn_version WHERE txn_id = :txnId AND version = :version")
    suspend fun version(txnId: Long, version: Int): TxnVersionEntity?

    @Query(
        """SELECT * FROM txn WHERE deleted_at IS NULL
           AND (:q = '' OR title LIKE '%' || :q || '%' OR note LIKE '%' || :q || '%')
           AND (:type = '' OR user_type = :type)
           ORDER BY txn_date DESC, id DESC LIMIT :limit""",
    )
    fun list(q: String, type: String, limit: Int): Flow<List<TxnEntity>>

    @Query(
        """SELECT * FROM txn WHERE deleted_at IS NULL AND (account_id = :accountId OR counter_account_id = :accountId)
           ORDER BY txn_date DESC, id DESC LIMIT 300""",
    )
    fun forAccount(accountId: Long): Flow<List<TxnEntity>>

    @Query("SELECT * FROM txn WHERE deleted_at IS NULL AND txn_date >= :from AND txn_date <= :to ORDER BY txn_date, id")
    fun between(from: String, to: String): Flow<List<TxnEntity>>
}

@Dao
interface WorkDao {
    @Insert
    suspend fun insertSession(s: WorkSessionEntity): Long

    @Update
    suspend fun updateSession(s: WorkSessionEntity)

    @Query("SELECT * FROM work_session WHERE id = :id")
    suspend fun session(id: Long): WorkSessionEntity?

    @Query("SELECT * FROM work_session WHERE txn_id = :txnId")
    suspend fun sessionByTxn(txnId: Long): WorkSessionEntity?

    @Query("SELECT * FROM work_session WHERE status <> 'CANCELLED' ORDER BY work_date DESC, id DESC LIMIT 500")
    fun sessions(): Flow<List<WorkSessionEntity>>

    @Query("SELECT * FROM work_session WHERE work_date >= :from AND work_date <= :to AND status <> 'CANCELLED' ORDER BY work_date")
    fun sessionsBetween(from: String, to: String): Flow<List<WorkSessionEntity>>

    @Insert
    suspend fun insertAdvance(a: IncomeAdvanceEntity): Long

    @Update
    suspend fun updateAdvance(a: IncomeAdvanceEntity)

    @Query("SELECT * FROM income_advance WHERE txn_id = :txnId")
    suspend fun advanceByTxn(txnId: Long): IncomeAdvanceEntity?

    @Query("SELECT * FROM income_advance ORDER BY received_date DESC")
    fun advances(): Flow<List<IncomeAdvanceEntity>>

    @Insert
    suspend fun insertDebt(d: DebtEntity): Long

    @Query("SELECT * FROM debt ORDER BY start_date DESC")
    fun debts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debt WHERE id = :id")
    suspend fun debt(id: Long): DebtEntity?
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM goal ORDER BY created_at")
    fun goals(): Flow<List<GoalEntity>>

    @Insert
    suspend fun insertGoal(g: GoalEntity): Long

    @Update
    suspend fun updateGoal(g: GoalEntity)

    @Query("SELECT * FROM goal WHERE id = :id")
    suspend fun goal(id: Long): GoalEntity?

    @Query("SELECT * FROM allocation WHERE released_at IS NULL")
    fun activeAllocations(): Flow<List<AllocationEntity>>

    @Query("SELECT * FROM allocation WHERE released_at IS NULL AND source_account_id = :accountId")
    suspend fun activeAllocationsFrom(accountId: Long): List<AllocationEntity>

    @Insert
    suspend fun insertAllocation(a: AllocationEntity): Long

    @Query("UPDATE allocation SET released_at = :at WHERE id = :id")
    suspend fun releaseAllocation(id: Long, at: Long)

    @Query("UPDATE allocation SET released_at = :at WHERE goal_id = :goalId AND released_at IS NULL")
    suspend fun releaseGoal(goalId: Long, at: Long)

    @Query("SELECT * FROM budget WHERE active = 1")
    fun budgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budget WHERE expense_account_id = :accountId LIMIT 1")
    suspend fun budgetFor(accountId: Long): BudgetEntity?

    @Query("SELECT * FROM budget WHERE id = :id")
    suspend fun budget(id: Long): BudgetEntity?

    @Insert
    suspend fun insertBudget(b: BudgetEntity): Long

    @Update
    suspend fun updateBudget(b: BudgetEntity)

    @Query("SELECT * FROM asset ORDER BY symbol")
    fun assets(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM asset WHERE id = :id")
    suspend fun asset(id: Long): AssetEntity?

    @Insert
    suspend fun insertAsset(a: AssetEntity): Long

    @Query("SELECT * FROM investment_lot WHERE asset_id = :assetId ORDER BY acquired_date, id")
    suspend fun lots(assetId: Long): List<InvestmentLotEntity>

    @Query("SELECT * FROM investment_lot ORDER BY acquired_date, id")
    fun allLots(): Flow<List<InvestmentLotEntity>>

    @Insert
    suspend fun insertLot(l: InvestmentLotEntity): Long

    @Update
    suspend fun updateLot(l: InvestmentLotEntity)

    @Insert
    suspend fun insertPrice(p: AssetPriceEntity): Long

    @Query(
        """SELECT p.* FROM asset_price p WHERE p.id = (
             SELECT p2.id FROM asset_price p2 WHERE p2.asset_id = p.asset_id ORDER BY p2.observed_at DESC, p2.id DESC LIMIT 1)""",
    )
    fun latestPrices(): Flow<List<AssetPriceEntity>>
}
