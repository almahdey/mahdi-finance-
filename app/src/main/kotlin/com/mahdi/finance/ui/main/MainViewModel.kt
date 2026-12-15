package com.mahdi.finance.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mahdi.finance.Prefs
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.TxnForm
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.data.db.AllocationEntity
import com.mahdi.finance.data.db.AssetEntity
import com.mahdi.finance.data.db.AssetPriceEntity
import com.mahdi.finance.data.db.BudgetEntity
import com.mahdi.finance.data.db.CounterpartyEntity
import com.mahdi.finance.data.db.CurrencyEntity
import com.mahdi.finance.data.db.DebtEntity
import com.mahdi.finance.data.db.FxRateEntity
import com.mahdi.finance.data.db.GoalEntity
import com.mahdi.finance.data.db.IncomeAdvanceEntity
import com.mahdi.finance.data.db.InvestmentLotEntity
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.data.db.WorkSessionEntity
import com.mahdi.finance.data.toLedger
import com.mahdi.finance.ledger.AccountPosition
import com.mahdi.finance.ledger.AccountSubtype
import com.mahdi.finance.ledger.AvailableCash
import com.mahdi.finance.ledger.Balance
import com.mahdi.finance.ledger.LedgerException
import com.mahdi.finance.ledger.NetWorth
import com.mahdi.finance.ledger.PositionCalculator
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.MoneyException
import com.mahdi.finance.money.Rate
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.design.UndoBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Everything the screens need, derived from the database (dashboard rule 06 §2.1). */
data class LedgerUi(
    val ready: Boolean = false,
    val book: CurrencyUnit = CurrencyUnit.IQD,
    val accounts: List<AccountEntity> = emptyList(),
    val balances: Map<Long, Balance> = emptyMap(),
    val rates: Map<String, FxRateEntity> = emptyMap(),
    val currencies: List<CurrencyEntity> = emptyList(),
    val counterparties: List<CounterpartyEntity> = emptyList(),
    val allocations: List<AllocationEntity> = emptyList(),
    val advances: List<IncomeAdvanceEntity> = emptyList(),
) {
    val byId: Map<Long, AccountEntity> by lazy { accounts.associateBy { it.id } }
    val units: Map<String, CurrencyUnit> by lazy { currencies.associate { it.code to CurrencyUnit(it.code, it.exponent) } }
    val rateMap: Map<String, Rate> by lazy { rates.mapValues { Rate.parse(it.value.rate) } }

    fun unit(code: String?): CurrencyUnit = units[code ?: book.code] ?: runCatching { CurrencyUnit.of(code ?: book.code) }.getOrDefault(book)
    fun balance(id: Long): Balance = balances[id] ?: Balance.ZERO
    fun ccy(a: AccountEntity): CurrencyUnit = unit(a.currencyCode ?: book.code)

    val positions: List<AccountPosition> by lazy { accounts.map { AccountPosition(it.toLedger(), balance(it.id)) } }

    /** Money-holding accounts the user picks in forms (cash, bank, wallet, card). */
    val moneyAccounts: List<AccountEntity> by lazy {
        accounts.filter { !it.archived && it.subtype in setOf("CASH", "BANK", "WALLET", "CREDIT_CARD", "TERM_DEPOSIT") }
    }
    val payAccounts: List<AccountEntity> by lazy { moneyAccounts.filter { it.subtype != "TERM_DEPOSIT" } }
    val cashLike: List<AccountEntity> by lazy { moneyAccounts.filter { it.subtype in setOf("CASH", "BANK", "WALLET") } }
    val expenseCategories: List<AccountEntity> by lazy {
        accounts.filter { it.type == "EXPENSE" && !it.isPlaceholder && !it.archived && it.code !in setOf("5930", "5940", "5950", "5910") }
    }
    val incomeCategories: List<AccountEntity> by lazy {
        accounts.filter { it.type == "INCOME" && !it.isPlaceholder && !it.archived && !it.code.startsWith("4110") && it.code !in setOf("4330", "4400", "4310", "4320") }
    }

    val allocatedBook: Long by lazy {
        allocations.fold(0L) { acc, a ->
            val v = if (a.currencyCode == book.code) a.amountMinor
            else rateMap[a.currencyCode]?.let { Money.convert(a.amountMinor, unit(a.currencyCode), book, it) } ?: 0L
            Money.add(acc, v)
        }
    }

    /** Outstanding advances flagged REPAY_CASH count as near-term commitments (05 §2). */
    val cashRepayAdvances: Long by lazy {
        val byCp = advances.filter { it.settlementMethod == "REPAY_CASH" }.map { it.counterpartyId }.toSet()
        accounts.filter { it.subtype == AccountSubtype.ADVANCE_LIABILITY.name && it.counterpartyId in byCp }
            .sumOf { a ->
                val owed = -balance(a.id).amountMinor
                if (owed <= 0) 0L
                else if (a.currencyCode == book.code) owed
                else rateMap[a.currencyCode]?.let { Money.convert(owed, unit(a.currencyCode), book, it) } ?: -balance(a.id).bookMinor
            }
    }

    val netWorth: NetWorth by lazy { PositionCalculator.netWorth(positions, book, rateMap) }
    val availableCash: AvailableCash by lazy {
        PositionCalculator.availableCash(positions, book, rateMap, allocatedBook, 0, cashRepayAdvances)
    }

    fun name(a: AccountEntity?, arabic: Boolean): String = when {
        a == null -> ""
        arabic -> a.nameAr
        else -> a.nameEn
    }

    /** Everyday name for per-person accounts ("Ali owes you"); the stored name otherwise. */
    fun plainName(a: AccountEntity?, arabic: Boolean): String = when (a) {
        null -> ""
        else -> com.mahdi.finance.ui.design.Visuals.accountName(a, counterparties.firstOrNull { it.id == a.counterpartyId }?.name, arabic)
    }
}

class MainViewModel(private val session: SessionManager, val prefs: Prefs) : ViewModel() {
    val db: MahdiDatabase = session.requireDb()
    val service: LedgerService = session.ledger()
    // The database is the source of truth; the preference only covers the moment before seeding.
    private val book = CurrencyUnit.of(session.bookCode ?: prefs.book).also { if (prefs.book != it.code) prefs.book = it.code }

    /**
     * Locking closes the database immediately, possibly under a running query. Data flows then
     * end quietly instead of crashing the app; while unlocked, every error still surfaces.
     */
    private fun <T> Flow<T>.guard(): Flow<T> = catch { e -> if (session.isUnlocked) throw e }

    /** A database flow for a screen, guarded against the database closing on lock. */
    fun <T> live(block: (MahdiDatabase) -> Flow<T>): Flow<T> = block(db).guard()

    /** Runs a one-shot read; returns null if the app locked meanwhile. */
    suspend fun <T> read(block: suspend (MahdiDatabase) -> T): T? = try {
        block(db)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        if (session.isUnlocked) throw e else null
    }

    private val base = combine(db.accounts().all().guard(), db.ledger().balances().guard(), db.ref().latestRates().guard(), db.ref().currencies().guard()) { a, b, r, c ->
        LedgerUi(
            ready = true,
            book = c.firstOrNull { it.code == book.code }?.let { CurrencyUnit(it.code, it.exponent) } ?: book,
            accounts = a,
            balances = b.associate { it.accountId to Balance(it.amount, it.book) },
            rates = r.associateBy { it.quoteCode },
            currencies = c,
        )
    }

    val ui: StateFlow<LedgerUi> = combine(base, db.accounts().counterparties().guard(), db.plan().activeAllocations().guard(), db.work().advances().guard()) { u, cp, al, adv ->
        u.copy(counterparties = cp, allocations = al, advances = adv)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LedgerUi())

    val sessions: StateFlow<List<WorkSessionEntity>> = db.work().sessions().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val debts: StateFlow<List<DebtEntity>> = db.work().debts().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val goals: StateFlow<List<GoalEntity>> = db.plan().goals().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val budgets: StateFlow<List<BudgetEntity>> = db.plan().budgets().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val assets: StateFlow<List<AssetEntity>> = db.plan().assets().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val lots: StateFlow<List<InvestmentLotEntity>> = db.plan().allLots().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val prices: StateFlow<List<AssetPriceEntity>> = db.plan().latestPrices().guard().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /** Income/expense per account per day for the last 13 months (trends, insights, budgets). */
    private val pnlRows = db.ledger().pnlByDay(LocalDate.now().minusMonths(13).withDayOfMonth(1).toString()).guard()

    /**
     * One derived view of the book for Home, Planning and Wealth, rebuilt off the main thread
     * whenever the ledger changes. Null until the first build.
     */
    val dashboard: StateFlow<Dashboard?> = combine(
        ui,
        combine(pnlRows, db.ledger().netByDay().guard()) { a, b -> a to b },
        combine(debts, sessions) { a, b -> a to b },
        combine(goals, budgets) { a, b -> a to b },
    ) { u, (p, n), (d, s), (g, b) ->
        if (!u.ready) null else Dashboard.build(u, p, n, d, s, g, b, LocalDate.now())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Short-lived message with an optional undo (shared by every screen of the session). */
    val undo = UndoBus()

    /** Runs a write; maps engine errors to a code the UI localizes. Never auto-retries. */
    fun write(onDone: () -> Unit = {}, onError: (String) -> Unit = {}, block: suspend LedgerService.() -> Unit) {
        viewModelScope.launch {
            try {
                service.block()
                onDone()
            } catch (e: LedgerException) {
                onError(e.code.name)
            } catch (e: MoneyException) {
                onError(e.error.name)
            } catch (e: IllegalArgumentException) {
                onError("INVALID")
            } catch (e: android.database.SQLException) {
                onError(e.message?.substringBefore(" (")?.takeIf { it.startsWith("LEDGER") } ?: "DB")
            } catch (e: IllegalStateException) {
                // The app locked during the write; the transaction was rolled back with the close.
                if (session.isUnlocked) onError("DB")
            }
        }
    }

    /** Records a new transaction and offers undo (undo = delete, which leaves a mirrored trail). */
    fun record(form: TxnForm, message: String, undoLabel: String, onDone: () -> Unit = {}, onError: (String) -> Unit = {}) {
        var id = 0L
        write({
            onDone()
            undo.show(message, undoLabel) { write { delete(id) } }
        }, onError) { id = create(form) }
    }

    /** Deletes with an undo that restores the same transaction. */
    fun deleteWithUndo(txnId: Long, message: String, undoLabel: String, onDone: () -> Unit = {}, onError: (String) -> Unit = {}) {
        write({
            onDone()
            undo.show(message, undoLabel) { write { undoDelete(txnId) } }
        }, onError) { delete(txnId) }
    }

    fun save(form: TxnForm, txnId: Long?, onDone: () -> Unit, onError: (String) -> Unit) =
        write(onDone, onError) { if (txnId == null) create(form) else edit(txnId, form) }

    fun today(): String = LocalDate.now().toString()

    val backup: BackupService by lazy { BackupService(session.appContext, session) }

    /** Leaving for the system file picker must not trip the background auto-lock. */
    fun holdLockForPicker() {
        session.externalUntil = android.os.SystemClock.elapsedRealtime() + 5 * 60_000L
    }

    fun releasePickerHold() {
        session.externalUntil = 0L
    }
}
