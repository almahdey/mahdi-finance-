package com.mahdi.finance.data

import androidx.room.withTransaction
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.data.db.AllocationEntity
import com.mahdi.finance.data.db.AssetPriceEntity
import com.mahdi.finance.data.db.BudgetEntity
import com.mahdi.finance.data.db.GoalEntity
import com.mahdi.finance.data.db.AssetEntity
import com.mahdi.finance.data.db.AuditLogEntity
import com.mahdi.finance.data.db.CounterpartyEntity
import com.mahdi.finance.data.db.CurrencyEntity
import com.mahdi.finance.data.db.DebtEntity
import com.mahdi.finance.data.db.IncomeAdvanceEntity
import com.mahdi.finance.data.db.InvestmentLotEntity
import com.mahdi.finance.data.db.JournalEntryEntity
import com.mahdi.finance.data.db.JournalLineEntity
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.data.db.MetaEntity
import com.mahdi.finance.data.db.SettingEntity
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.data.db.TxnVersionEntity
import com.mahdi.finance.data.db.WorkSessionEntity
import com.mahdi.finance.ledger.Account
import com.mahdi.finance.ledger.AccountSubtype
import com.mahdi.finance.ledger.AccountType
import com.mahdi.finance.ledger.Balance
import com.mahdi.finance.ledger.ChartOfAccounts
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.ledger.DraftEntry
import com.mahdi.finance.ledger.DraftLine
import com.mahdi.finance.ledger.EntryKind
import com.mahdi.finance.ledger.LedgerContext
import com.mahdi.finance.ledger.LedgerError
import com.mahdi.finance.ledger.LedgerException
import com.mahdi.finance.ledger.PostingValidator
import com.mahdi.finance.ledger.Side
import com.mahdi.finance.ledger.Workflows
import com.mahdi.finance.money.AssetUnit
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.DecimalText
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Rate
import kotlinx.serialization.json.Json
import java.math.BigInteger
import java.time.LocalDate
import java.util.UUID

fun AccountEntity.toLedger(): Account = Account(
    id = id, code = code, nameEn = nameEn, nameAr = nameAr,
    type = AccountType.valueOf(type), subtype = AccountSubtype.valueOf(subtype),
    currency = currencyCode, parentCode = parentCode, counterpartyId = counterpartyId,
    isLiquid = isLiquid, isRestricted = isRestricted, isPlaceholder = isPlaceholder,
    isSystem = isSystem, archived = archived,
)

/** Consistent read view of the posted ledger, taken inside the posting transaction. */
class SnapshotContext(
    override val book: CurrencyUnit,
    private val accounts: Map<Long, Account>,
    private val balances: Map<Long, Balance>,
    private val currencies: Map<String, CurrencyUnit>,
) : LedgerContext {
    private val byCode = accounts.values.associateBy { it.code }
    override fun account(id: Long): Account = accounts[id] ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "$id")
    override fun accountByCode(code: String): Account = byCode[code] ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, code)
    override fun balance(accountId: Long): Balance = balances[accountId] ?: Balance.ZERO
    override fun currency(code: String): CurrencyUnit = currencies[code] ?: CurrencyUnit.of(code)
    fun has(id: Long): Boolean = accounts.containsKey(id)
    fun accountsOf(counterpartyId: Long): List<Account> = accounts.values.filter { it.counterpartyId == counterpartyId }
}

/**
 * The only write path to the ledger (02 §4.2). Every operation is one SQLite transaction:
 * entries are inserted as DRAFT and promoted to POSTED (trigger T1 re-checks the balance).
 * Posted entries are never changed: edits and deletes post an exact mirror (W-20).
 */
class LedgerService(private val db: MahdiDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    private val json = Json { ignoreUnknownKeys = true; classDiscriminator = "form" }

    // ---------------------------------------------------------------- setup

    suspend fun isInitialized(): Boolean = db.ref().meta("book_currency") != null

    suspend fun bookCurrency(): CurrencyUnit {
        val code = db.ref().meta("book_currency") ?: "IQD"
        return currencyUnits()[code] ?: CurrencyUnit.of(code)
    }

    suspend fun currencyUnits(): Map<String, CurrencyUnit> =
        db.ref().activeCurrencies().associate { it.code to CurrencyUnit(it.code, it.exponent) }

    /** First-run seed: currencies, chart of accounts, a cash account in the book currency. */
    suspend fun seed(book: String) = db.withTransaction {
        if (db.ref().meta("book_currency") != null) return@withTransaction
        val now = clock()
        CURRENCY_NAMES.forEach { (code, names) ->
            val unit = CurrencyUnit.of(code)
            db.ref().putCurrency(
                CurrencyEntity(code, unit.exponent, names.first, names.second, names.third, code == book || code == "USD" || code == "IQD", false),
            )
        }
        db.ref().putMeta(MetaEntity("book_currency", book))
        db.ref().putMeta(MetaEntity("schema_version", "1"))
        db.ref().putMeta(MetaEntity("install_id", UUID.randomUUID().toString()))
        db.ref().putMeta(MetaEntity("lineage_id", UUID.randomUUID().toString()))
        db.ref().putMeta(MetaEntity("data_generation", "0"))
        ChartOfAccounts.SEED.forEach { s ->
            db.accounts().insert(
                AccountEntity(
                    uuid = UUID.randomUUID().toString(), code = s.code, nameEn = s.nameEn, nameAr = s.nameAr,
                    type = s.type.name, subtype = s.subtype.name, parentCode = s.parent, currencyCode = null,
                    counterpartyId = null, isLiquid = false, isRestricted = false, isPlaceholder = s.placeholder,
                    isSystem = s.system, archived = false, createdAt = now,
                ),
            )
        }
        createAccountInTx(Template.CASH, null, book, null)
        listOf("hide_balances" to "false", "lock_timeout_s" to "30", "horizon_days" to "30").forEach {
            db.ref().putSetting(SettingEntity(it.first, it.second))
        }
        db.ref().audit(AuditLogEntity(at = now, action = "SETUP", entity = "book", entityId = null, detailJson = "{\"book\":\"$book\"}"))
    }

    // ---------------------------------------------------------------- accounts

    private suspend fun nextCode(prefix: String): String {
        val used = db.accounts().codesWithPrefix(prefix).mapNotNull { it.substringAfter('-').toIntOrNull() }
        return "$prefix-%02d".format((used.maxOrNull() ?: 0) + 1)
    }

    private suspend fun createAccountInTx(t: Template, name: String?, currency: String?, counterpartyId: Long?): Long {
        val code = nextCode(t.prefix)
        val label = name ?: currency ?: ""
        return db.accounts().insert(
            AccountEntity(
                uuid = UUID.randomUUID().toString(), code = code,
                nameEn = if (label.isEmpty()) t.nameEn else "${t.nameEn} — $label",
                nameAr = if (label.isEmpty()) t.nameAr else "${t.nameAr} — $label",
                type = t.type.name, subtype = t.subtype.name, parentCode = t.parent,
                currencyCode = if (t.type.balanceSheet) currency else null, counterpartyId = counterpartyId,
                isLiquid = t.liquid, isRestricted = t.restricted, isPlaceholder = false, isSystem = false,
                archived = false, createdAt = clock(),
            ),
        )
    }

    /** Creates a user account (cash, bank, wallet, card, deposit, fixed asset); optional opening balance. */
    suspend fun createAccount(t: Template, name: String, currency: String, openingMinor: Long, openingRate: String?): Long =
        db.withTransaction {
            val id = createAccountInTx(t, name, currency, null)
            if (openingMinor > 0) createTxnInTx(OpeningForm(id, openingMinor, openingRate, LocalDate.now().toString(), null))
            id
        }

    /** Custom income or expense category (categories are accounts, 02 §7). */
    suspend fun createCategory(type: AccountType, nameEn: String, nameAr: String): Long = db.withTransaction {
        val parent = if (type == AccountType.INCOME) "4000" else "5000"
        val prefix = if (type == AccountType.INCOME) "4900" else "5990"
        db.accounts().insert(
            AccountEntity(
                uuid = UUID.randomUUID().toString(), code = nextCode(prefix), nameEn = nameEn, nameAr = nameAr,
                type = type.name, subtype = (if (type == AccountType.INCOME) AccountSubtype.INCOME else AccountSubtype.EXPENSE).name,
                parentCode = parent, currencyCode = null, counterpartyId = null, isLiquid = false, isRestricted = false,
                isPlaceholder = false, isSystem = false, archived = false, createdAt = clock(),
            ),
        )
    }

    suspend fun renameAccount(id: Long, nameEn: String, nameAr: String) = db.withTransaction {
        val a = db.accounts().byId(id) ?: return@withTransaction
        db.accounts().update(a.copy(nameEn = nameEn, nameAr = nameAr))
    }

    suspend fun setArchived(id: Long, archived: Boolean) = db.withTransaction {
        val a = db.accounts().byId(id) ?: return@withTransaction
        if (a.isSystem) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "system account")
        db.accounts().update(a.copy(archived = archived))
    }

    suspend fun setLiquid(id: Long, liquid: Boolean) = db.withTransaction {
        val a = db.accounts().byId(id) ?: return@withTransaction
        db.accounts().update(a.copy(isLiquid = liquid))
    }

    /** Employer/person. Employers get receivable, advance and wage-income sub-ledger accounts. */
    suspend fun createCounterparty(name: String, kind: String, defaultRateMinor: Long?, currency: String): Long = db.withTransaction {
        val id = db.accounts().insertCounterparty(
            CounterpartyEntity(
                uuid = UUID.randomUUID().toString(), name = name, kind = kind, defaultRateMinor = defaultRateMinor,
                defaultCurrency = currency, createdAt = clock(),
            ),
        )
        if (kind == "EMPLOYER") {
            createAccountInTx(Template.EMPLOYMENT_RECEIVABLE, name, currency, id)
            createAccountInTx(Template.ADVANCE_LIABILITY, name, currency, id)
            createAccountInTx(Template.WAGE_INCOME, name, null, id)
        }
        id
    }

    suspend fun updateCounterpartyRate(id: Long, rateMinor: Long) = db.withTransaction {
        val c = db.accounts().counterparty(id) ?: return@withTransaction
        db.accounts().updateCounterparty(c.copy(defaultRateMinor = rateMinor))
    }

    private suspend fun subAccount(counterpartyId: Long, t: Template, currency: String?): Long {
        db.accounts().accountsOf(counterpartyId)
            .firstOrNull { it.subtype == t.subtype.name && (currency == null || it.currencyCode == currency) && (t != Template.WAGE_INCOME || it.code.startsWith("4110")) }
            ?.let { return it.id }
        val cp = db.accounts().counterparty(counterpartyId) ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "counterparty")
        val label = if (currency != null && currency != cp.defaultCurrency) "${cp.name} ($currency)" else cp.name
        return createAccountInTx(t, label, currency, counterpartyId)
    }

    suspend fun createAsset(symbol: String, name: String, assetClass: String, decimals: Int, quoteCurrency: String): Long = db.withTransaction {
        val t = if (assetClass == "DIGITAL") Template.DIGITAL_ASSET else Template.INVESTMENT
        val accountId = createAccountInTx(t, "$symbol", quoteCurrency, null)
        db.plan().insertAsset(
            AssetEntity(symbol = symbol, name = name, assetClass = assetClass, decimals = decimals, quoteCurrency = quoteCurrency, costMethod = "FIFO", accountId = accountId, createdAt = clock()),
        )
    }

    // ---------------------------------------------------------------- posting

    private suspend fun snapshot(): SnapshotContext {
        val accounts = db.accounts().allNow().map { it.toLedger() }.associateBy { it.id }
        val balances = db.ledger().balancesNow().associate { it.accountId to Balance(it.amount, it.book) }
        val units = currencyUnits()
        return SnapshotContext(bookCurrency(), accounts, balances, units)
    }

    private suspend fun postDraft(d: DraftEntry, txnId: Long?, sourceType: String?, sourceId: Long?): Long {
        val now = clock()
        val no = db.ledger().nextEntryNo(d.date.year.toString())
        val id = db.ledger().insertEntry(
            JournalEntryEntity(
                uuid = UUID.randomUUID().toString(), entryNo = no, entryDate = d.date.toString(), kind = d.kind.name,
                description = d.description, status = "DRAFT", reversalOfId = d.reversalOfId, sourceType = sourceType,
                sourceId = sourceId, txnId = txnId, isSystemCorrection = d.isSystemCorrection, createdAt = now, postedAt = null,
            ),
        )
        db.ledger().insertLines(
            d.lines.mapIndexed { i, l ->
                JournalLineEntity(
                    entryId = id, lineNo = i + 1, accountId = l.accountId, side = l.side.name, amountMinor = l.amountMinor,
                    currencyCode = l.currency, rate = l.rate?.canonical, bookAmountMinor = l.bookAmountMinor, memo = l.memo,
                )
            },
        )
        check(db.ledger().markPosted(id, now) == 1) { "post failed" }
        d.lines.map { it.currency }.toSet().forEach { db.ref().lockCurrency(it) }
        return id
    }

    private suspend fun mirror(entryId: Long, txnId: Long): Long {
        val e = db.ledger().entry(entryId) ?: error("entry $entryId")
        val lines = db.ledger().lines(entryId)
        val draft = DraftEntry(
            kind = EntryKind.REVERSAL,
            date = LocalDate.parse(e.entryDate),
            description = "Correction of #${e.entryNo}",
            lines = lines.map {
                DraftLine(it.accountId, if (it.side == "D") Side.C else Side.D, it.amountMinor, it.currencyCode, it.rate?.let(Rate::parse), it.bookAmountMinor, it.memo)
            },
            reversalOfId = entryId,
            isSystemCorrection = true,
        )
        return postDraft(draft, txnId, "CORRECTION", entryId)
    }

    private fun rate(s: String?): Rate? = s?.takeIf { it.isNotBlank() }?.let(Rate::parse)

    private data class Built(val draft: DraftEntry, val summary: Summary)

    private data class Summary(val amount: Long, val currency: String, val accountId: Long?, val counterAccountId: Long?, val direction: Int)

    private suspend fun build(form: TxnForm, ctx: SnapshotContext): Built {
        val guard = PostingValidator.DoubleCountGuard { cp ->
            ctx.accountsOf(cp).any { it.subtype == AccountSubtype.RECEIVABLE_EMPLOYMENT && ctx.balance(it.id).amountMinor > 0 }
        }
        val w = Workflows(ctx, guard)
        val date = LocalDate.parse(form.date)
        val desc = form.note.orEmpty()
        fun acc(id: Long) = ctx.account(id)
        fun ccy(id: Long) = acc(id).currency ?: ctx.book.code
        return when (form) {
            is ExpenseForm -> Built(
                w.expense(acc(form.expenseAccountId), acc(form.payFromAccountId), form.amountMinor, rate(form.rate), date, desc),
                Summary(form.amountMinor, ccy(form.payFromAccountId), form.payFromAccountId, form.expenseAccountId, -1),
            )
            is IncomeForm -> Built(
                w.income(acc(form.depositAccountId), acc(form.incomeAccountId), form.amountMinor, rate(form.rate), date, desc),
                Summary(form.amountMinor, ccy(form.depositAccountId), form.depositAccountId, form.incomeAccountId, 1),
            )
            is TransferForm -> Built(
                w.transfer(acc(form.fromAccountId), acc(form.toAccountId), form.amountMinor, form.feeMinor, rate(form.rate), date, desc),
                Summary(form.amountMinor, ccy(form.fromAccountId), form.fromAccountId, form.toAccountId, 0),
            )
            is ExchangeForm -> Built(
                w.exchange(acc(form.fromAccountId), form.givenMinor, acc(form.toAccountId), form.receivedMinor, rate(form.receivedRate), null, date, desc),
                Summary(form.givenMinor, ccy(form.fromAccountId), form.fromAccountId, form.toAccountId, 0),
            )
            is OpeningForm -> Built(
                w.openingBalance(acc(form.accountId), form.amountMinor, rate(form.rate), date, desc.ifEmpty { "Opening balance" }),
                Summary(form.amountMinor, ccy(form.accountId), form.accountId, null, if (acc(form.accountId).type.debitNormal) 1 else -1),
            )
            is WorkForm -> {
                val recv = subAccount(form.counterpartyId, Template.EMPLOYMENT_RECEIVABLE, form.currency)
                val wage = subAccount(form.counterpartyId, Template.WAGE_INCOME, null)
                val gross = w.wageGross(form.workedMinutes, form.rateMinor)
                val c2 = snapshotIfNew(ctx, recv, wage)
                Built(
                    Workflows(c2).workAccrual(c2.account(recv), c2.account(wage), gross, rate(form.rate), date, desc),
                    Summary(gross, form.currency, recv, wage, 1),
                )
            }
            is WagePaymentForm -> {
                val cpCcy = form.depositAccountId?.let { ccy(it) } ?: ctx.book.code
                val recv = subAccount(form.counterpartyId, Template.EMPLOYMENT_RECEIVABLE, cpCcy)
                val adv = subAccount(form.counterpartyId, Template.ADVANCE_LIABILITY, cpCcy)
                val c2 = snapshotIfNew(ctx, recv, adv)
                Built(
                    Workflows(c2).wageSettlement(
                        c2.account(recv), form.depositAccountId?.let { c2.account(it) }, form.receivedMinor,
                        c2.account(adv), form.advanceOffsetMinor, form.excess?.let { Workflows.ExcessTreatment.valueOf(it) },
                        rate(form.rate), date, desc,
                    ),
                    Summary(form.receivedMinor, cpCcy, form.depositAccountId, recv, 0),
                )
            }
            is AdvanceForm -> {
                val adv = subAccount(form.counterpartyId, Template.ADVANCE_LIABILITY, ccy(form.depositAccountId))
                val c2 = snapshotIfNew(ctx, adv)
                Built(
                    Workflows(c2).advanceReceipt(c2.account(form.depositAccountId), c2.account(adv), form.amountMinor, rate(form.rate), date, desc),
                    Summary(form.amountMinor, ccy(form.depositAccountId), form.depositAccountId, adv, 0),
                )
            }
            is AdvanceRepayForm -> {
                val adv = subAccount(form.counterpartyId, Template.ADVANCE_LIABILITY, ccy(form.payFromAccountId))
                val c2 = snapshotIfNew(ctx, adv)
                Built(
                    Workflows(c2).advanceRepayment(c2.account(adv), c2.account(form.payFromAccountId), form.amountMinor, rate(form.rate), date, desc),
                    Summary(form.amountMinor, ccy(form.payFromAccountId), form.payFromAccountId, adv, 0),
                )
            }
            is DebtForm -> {
                val borrowing = form.action == "BORROW" || form.action == "REPAY"
                val t = if (borrowing) Template.LOAN_PAYABLE else Template.LOAN_RECEIVABLE
                val debtAcc = subAccount(form.counterpartyId, t, form.currency)
                val c2 = snapshotIfNew(ctx, debtAcc)
                val ww = Workflows(c2)
                val d = c2.account(debtAcc)
                val cash = form.cashAccountId?.let { c2.account(it) }
                fun needCash() = cash ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "cash")
                val r = rate(form.rate)
                val draft = when (form.action) {
                    "BORROW" -> ww.borrow(needCash(), d, form.principalMinor, r, date, desc)
                    "REPAY" -> ww.repayDebt(d, needCash(), form.principalMinor, form.interestMinor, r, date, desc)
                    "LEND" -> ww.lend(d, needCash(), form.principalMinor, r, date, desc)
                    "COLLECT" -> ww.collectDebt(d, needCash(), form.principalMinor, form.interestMinor, r, date, desc)
                    "WRITE_OFF" -> ww.writeOff(d, form.principalMinor, r, date, desc)
                    else -> throw LedgerException(LedgerError.KIND_NOT_ALLOWED, form.action)
                }
                val dir = when (form.action) { "BORROW", "COLLECT" -> 1; "WRITE_OFF" -> 0; else -> -1 }
                Built(draft, Summary(Money.add(form.principalMinor, form.interestMinor), form.currency, form.cashAccountId, debtAcc, dir))
            }
            is InvestForm -> {
                val asset = db.plan().asset(form.assetId) ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "asset")
                val holding = acc(asset.accountId)
                val cash = acc(form.cashAccountId)
                val r = rate(form.rate)
                if (form.action == "BUY") {
                    Built(
                        w.investBuy(holding, cash, form.cashMinor, r, date, desc),
                        Summary(form.cashMinor, ccy(form.cashAccountId), form.cashAccountId, holding.id, -1),
                    )
                } else {
                    val relief = fifoRelief(asset, form.quantity, apply = false)
                    Built(
                        w.investSell(holding, cash, form.cashMinor, relief.first, relief.second, r, date, desc),
                        Summary(form.cashMinor, ccy(form.cashAccountId), form.cashAccountId, holding.id, 1),
                    )
                }
            }
            is InvestIncomeForm -> {
                if (form.incomeCode != ChartOfAccounts.DIVIDENDS && form.incomeCode != ChartOfAccounts.INTEREST_INCOME) {
                    throw LedgerException(LedgerError.KIND_NOT_ALLOWED)
                }
                val inc = ctx.accountByCode(form.incomeCode)
                Built(
                    w.investIncome(acc(form.depositAccountId), inc, form.amountMinor, rate(form.rate), date, desc),
                    Summary(form.amountMinor, ccy(form.depositAccountId), form.depositAccountId, inc.id, 1),
                )
            }
        }
    }

    /** Re-snapshot when sub-ledger accounts were just created in this transaction. */
    private suspend fun snapshotIfNew(ctx: SnapshotContext, vararg ids: Long): SnapshotContext =
        if (ids.all { ctx.has(it) }) ctx else snapshot()

    /** FIFO lot relief for a sale of [quantity]: (cost relieved in quote currency, book relieved). */
    private suspend fun fifoRelief(asset: AssetEntity, quantity: String, apply: Boolean): Pair<Long, Long> {
        var q = DecimalText.parseQuantity(quantity, AssetUnit(asset.symbol.take(10).ifEmpty { "X" }, asset.decimals))
        if (q.signum() <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT)
        val lots = db.plan().lots(asset.id).filter { BigInteger(it.remainingQuantityAtomic).signum() > 0 }
        val total = lots.fold(BigInteger.ZERO) { a, l -> a + BigInteger(l.remainingQuantityAtomic) }
        if (q > total) throw LedgerException(LedgerError.INSUFFICIENT_QUANTITY)
        var cost = 0L
        var book = 0L
        for (lot in lots) {
            if (q.signum() == 0) break
            val rem = BigInteger(lot.remainingQuantityAtomic)
            val take = q.min(rem)
            val c = Money.relieve(lot.remainingCostMinor, take, rem)
            val b = Money.relieve(lot.remainingCostBookMinor, take, rem)
            cost = Money.add(cost, c)
            book = Money.add(book, b)
            if (apply) {
                db.plan().updateLot(
                    lot.copy(
                        remainingQuantityAtomic = (rem - take).toString(),
                        remainingCostMinor = lot.remainingCostMinor - c,
                        remainingCostBookMinor = lot.remainingCostBookMinor - b,
                    ),
                )
            }
            q -= take
        }
        return cost to book
    }

    private suspend fun sideEffects(form: TxnForm, txnId: Long, entryId: Long, reason: String) {
        val now = clock()
        when (form) {
            is WorkForm -> {
                val existing = db.work().sessionByTxn(txnId)
                val gross = Workflows(snapshot()).wageGross(form.workedMinutes, form.rateMinor)
                val row = WorkSessionEntity(
                    id = existing?.id ?: 0, uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                    counterpartyId = form.counterpartyId, workDate = form.date, startMinute = form.startMinute,
                    endMinute = form.endMinute, breakMinutes = form.breakMinutes, workedMinutes = form.workedMinutes,
                    rateAmountMinor = form.rateMinor, currencyCode = form.currency, grossMinor = gross,
                    status = "COMPLETED", txnId = txnId, note = form.note, createdAt = existing?.createdAt ?: now,
                )
                if (existing == null) db.work().insertSession(row) else db.work().updateSession(row)
            }
            is AdvanceForm -> {
                val existing = db.work().advanceByTxn(txnId)
                val row = IncomeAdvanceEntity(
                    id = existing?.id ?: 0, uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                    counterpartyId = form.counterpartyId, amountMinor = form.amountMinor,
                    currencyCode = (db.accounts().byId(form.depositAccountId)?.currencyCode) ?: bookCurrency().code,
                    settlementMethod = form.settlementMethod, expectedSettlementDate = form.expectedSettlementDate,
                    receivedDate = form.date, txnId = txnId, createdAt = existing?.createdAt ?: now,
                )
                if (existing == null) db.work().insertAdvance(row) else db.work().updateAdvance(row)
            }
            is DebtForm -> if (reason == "CREATE" && (form.action == "BORROW" || form.action == "LEND")) {
                val t = if (form.action == "BORROW") Template.LOAN_PAYABLE else Template.LOAN_RECEIVABLE
                db.work().insertDebt(
                    DebtEntity(
                        uuid = UUID.randomUUID().toString(), direction = if (form.action == "BORROW") "BORROWED" else "LENT",
                        counterpartyId = form.counterpartyId, accountId = subAccount(form.counterpartyId, t, form.currency),
                        principalMinor = form.principalMinor, currencyCode = form.currency, startDate = form.date,
                        dueDate = form.dueDate, note = form.note, createdAt = now,
                    ),
                )
            }
            is InvestForm -> {
                val asset = db.plan().asset(form.assetId)!!
                if (form.action == "BUY") {
                    val q = DecimalText.parseQuantity(form.quantity, AssetUnit(asset.symbol.take(10).ifEmpty { "X" }, asset.decimals))
                    val line = db.ledger().lines(entryId).first { it.accountId == asset.accountId }
                    db.plan().insertLot(
                        InvestmentLotEntity(
                            assetId = asset.id, acquiredDate = form.date, quantityAtomic = q.toString(), remainingQuantityAtomic = q.toString(),
                            costMinor = line.amountMinor, remainingCostMinor = line.amountMinor, costBookMinor = line.bookAmountMinor,
                            remainingCostBookMinor = line.bookAmountMinor, txnId = txnId,
                        ),
                    )
                } else {
                    fifoRelief(asset, form.quantity, apply = true)
                }
            }
            else -> Unit
        }
    }

    private suspend fun createTxnInTx(form: TxnForm): Long {
        val ctx = snapshot()
        val built = build(form, ctx)
        val now = clock()
        val txnId = db.txns().insert(
            TxnEntity(
                uuid = UUID.randomUUID().toString(), userType = form.type().name, currentVersion = 1, txnDate = form.date,
                title = form.note.orEmpty(), amountMinor = built.summary.amount, currencyCode = built.summary.currency,
                bookAmountMinor = bookOf(built.draft, built.summary), accountId = built.summary.accountId,
                counterAccountId = built.summary.counterAccountId, direction = built.summary.direction, note = form.note,
                createdAt = now, updatedAt = now, deletedAt = null,
            ),
        )
        val entryId = postDraft(built.draft, txnId, form.type().name, null)
        db.txns().insertVersion(TxnVersionEntity(txnId = txnId, version = 1, formSnapshotJson = encode(form), entryId = entryId, reversalEntryId = null, reason = "CREATE", changedAt = now))
        sideEffects(form, txnId, entryId, "CREATE")
        db.ref().audit(AuditLogEntity(at = now, action = "POST", entity = "txn", entityId = txnId, detailJson = "{\"type\":\"${form.type()}\",\"entry\":$entryId}"))
        bumpGeneration()
        return txnId
    }

    private fun bookOf(d: DraftEntry, s: Summary): Long =
        d.lines.firstOrNull { it.accountId == s.accountId }?.bookAmountMinor ?: d.lines.first().bookAmountMinor

    private suspend fun bumpGeneration() {
        val g = db.ref().meta("data_generation")?.toLongOrNull() ?: 0
        db.ref().putMeta(MetaEntity("data_generation", (g + 1).toString()))
    }

    fun encode(form: TxnForm): String = json.encodeToString(TxnForm.serializer(), form)
    fun decode(s: String): TxnForm = json.decodeFromString(TxnForm.serializer(), s)

    /** Creates a transaction from a form. Returns the txn id. */
    suspend fun create(form: TxnForm): Long = db.withTransaction { createTxnInTx(form) }

    suspend fun currentForm(txnId: Long): TxnForm? {
        val t = db.txns().byId(txnId) ?: return null
        return db.txns().version(txnId, t.currentVersion)?.let { decode(it.formSnapshotJson) }
    }

    /**
     * Seamless edit (W-20): exact mirror of the current entry, then the new entry from the
     * edited form, in one transaction. Investment trades are not editable in this version.
     */
    suspend fun edit(txnId: Long, form: TxnForm) = db.withTransaction {
        val t = db.txns().byId(txnId) ?: error("txn")
        if (t.deletedAt != null) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "deleted")
        if (form is InvestForm || t.userType == TxnType.INVEST.name) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "investment edit")
        val cur = db.txns().version(txnId, t.currentVersion) ?: error("version")
        val reversal = cur.entryId?.let { mirror(it, txnId) }
        if (reversal != null) db.txns().setReversal(txnId, cur.version, reversal)
        val ctx = snapshot()
        val built = build(form, ctx)
        val now = clock()
        val entryId = postDraft(built.draft, txnId, form.type().name, null)
        val v = t.currentVersion + 1
        db.txns().insertVersion(TxnVersionEntity(txnId = txnId, version = v, formSnapshotJson = encode(form), entryId = entryId, reversalEntryId = null, reason = "EDIT", changedAt = now))
        db.txns().update(
            t.copy(
                currentVersion = v, txnDate = form.date, title = form.note.orEmpty(), amountMinor = built.summary.amount,
                currencyCode = built.summary.currency, bookAmountMinor = bookOf(built.draft, built.summary),
                accountId = built.summary.accountId, counterAccountId = built.summary.counterAccountId,
                direction = built.summary.direction, note = form.note, updatedAt = now,
            ),
        )
        sideEffects(form, txnId, entryId, "EDIT")
        db.ref().audit(AuditLogEntity(at = now, action = "EDIT", entity = "txn", entityId = txnId, detailJson = "{\"version\":$v}"))
        bumpGeneration()
    }

    /** Delete = exact mirror + deleted_at (W-20). Nothing is physically removed. */
    suspend fun delete(txnId: Long) = db.withTransaction {
        val t = db.txns().byId(txnId) ?: return@withTransaction
        if (t.deletedAt != null) return@withTransaction
        if (t.userType == TxnType.INVEST.name) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "investment delete")
        val cur = db.txns().version(txnId, t.currentVersion) ?: error("version")
        val reversal = cur.entryId?.let { mirror(it, txnId) }
        if (reversal != null) db.txns().setReversal(txnId, cur.version, reversal)
        val now = clock()
        val v = t.currentVersion + 1
        db.txns().insertVersion(TxnVersionEntity(txnId = txnId, version = v, formSnapshotJson = cur.formSnapshotJson, entryId = null, reversalEntryId = null, reason = "DELETE", changedAt = now))
        db.txns().update(t.copy(currentVersion = v, deletedAt = now, updatedAt = now))
        db.work().sessionByTxn(txnId)?.let { db.work().updateSession(it.copy(status = "CANCELLED")) }
        db.ref().audit(AuditLogEntity(at = now, action = "DELETE", entity = "txn", entityId = txnId, detailJson = null))
        bumpGeneration()
    }

    /** Undo of a delete: a new version from the last snapshot (another append, nothing removed). */
    suspend fun undoDelete(txnId: Long) = db.withTransaction {
        val t = db.txns().byId(txnId) ?: return@withTransaction
        if (t.deletedAt == null) return@withTransaction
        val cur = db.txns().version(txnId, t.currentVersion) ?: return@withTransaction
        val form = decode(cur.formSnapshotJson)
        val built = build(form, snapshot())
        val now = clock()
        val entryId = postDraft(built.draft, txnId, form.type().name, null)
        val v = t.currentVersion + 1
        db.txns().insertVersion(TxnVersionEntity(txnId = txnId, version = v, formSnapshotJson = cur.formSnapshotJson, entryId = entryId, reversalEntryId = null, reason = "UNDO", changedAt = now))
        db.txns().update(t.copy(currentVersion = v, deletedAt = null, updatedAt = now))
        sideEffects(form, txnId, entryId, "UNDO")
        bumpGeneration()
    }

    // ---------------------------------------------------------------- planned items, rates, plans

    /** A planned work session: calendar/forecast only, never posted (INV-07). */
    suspend fun planSession(counterpartyId: Long, date: String, minutes: Long, rateMinor: Long, currency: String, note: String?) = db.withTransaction {
        db.work().insertSession(
            WorkSessionEntity(
                uuid = UUID.randomUUID().toString(), counterpartyId = counterpartyId, workDate = date, startMinute = null,
                endMinute = null, breakMinutes = 0, workedMinutes = minutes, rateAmountMinor = rateMinor, currencyCode = currency,
                grossMinor = Workflows(snapshot()).wageGross(minutes, rateMinor), status = "PLANNED", txnId = null, note = note, createdAt = clock(),
            ),
        )
    }

    /** Completing a planned session posts its accrual at the snapshotted rate. */
    suspend fun completePlanned(sessionId: Long, rate: String?) = db.withTransaction {
        val s = db.work().session(sessionId) ?: return@withTransaction
        if (s.status != "PLANNED") return@withTransaction
        db.work().updateSession(s.copy(status = "CANCELLED"))
        createTxnInTx(WorkForm(s.counterpartyId, s.workedMinutes, s.rateAmountMinor, s.currencyCode, rate, s.startMinute, s.endMinute, s.breakMinutes, s.workDate, s.note))
    }

    suspend fun cancelPlanned(sessionId: Long) = db.withTransaction {
        val s = db.work().session(sessionId) ?: return@withTransaction
        if (s.status == "PLANNED") db.work().updateSession(s.copy(status = "CANCELLED"))
    }

    /** Stores a user-entered rate: 1 [quote] = [rate] book units. Never fabricated or fetched. */
    suspend fun saveRate(quote: String, rate: String, date: String) = db.withTransaction {
        val canonical = Rate.parse(rate).canonical
        db.ref().insertRate(
            com.mahdi.finance.data.db.FxRateEntity(baseCode = bookCurrency().code, quoteCode = quote, rate = canonical, rateDate = date, source = "MANUAL", createdAt = clock()),
        )
    }

    suspend fun setCurrencyActive(code: String, active: Boolean) = db.ref().setCurrencyActive(code, active)

    suspend fun setSetting(key: String, value: String) = db.ref().putSetting(SettingEntity(key, value))

    suspend fun draftCount(): Int = db.ledger().draftCount()

    // ---------------------------------------------------------------- goals, allocations, budgets, prices

    suspend fun createGoal(name: String, targetMinor: Long, currency: String, targetDate: String?): Long = db.withTransaction {
        if (targetMinor <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT, "target")
        val id = db.plan().insertGoal(GoalEntity(name = name, targetMinor = targetMinor, currencyCode = currency, targetDate = targetDate, status = "ACTIVE", createdAt = clock()))
        db.ref().audit(AuditLogEntity(at = clock(), action = "CREATE", entity = "goal", entityId = id, detailJson = null))
        id
    }

    /**
     * Earmarks part of a liquid asset account (INV-08: never a journal entry, never an extra asset).
     * The account's active allocations may not exceed its current balance.
     */
    suspend fun allocate(goalId: Long?, budgetId: Long?, sourceAccountId: Long, amountMinor: Long): Long = db.withTransaction {
        if (amountMinor <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT, "allocation")
        val acc = db.accounts().byId(sourceAccountId) ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "source")
        if (acc.type != AccountType.ASSET.name || !acc.isLiquid) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "not liquid")
        val balance = db.ledger().balancesNow().firstOrNull { it.accountId == sourceAccountId }?.amount ?: 0L
        val already = db.plan().activeAllocationsFrom(sourceAccountId).fold(0L) { a, x -> Money.add(a, x.amountMinor) }
        if (Money.add(already, amountMinor) > balance) throw LedgerException(LedgerError.OVER_ALLOCATED, "allocation")
        db.plan().insertAllocation(
            AllocationEntity(
                goalId = goalId, budgetId = budgetId, sourceAccountId = sourceAccountId, amountMinor = amountMinor,
                currencyCode = acc.currencyCode ?: bookCurrency().code, createdAt = clock(), releasedAt = null,
            ),
        )
    }

    suspend fun releaseAllocation(id: Long) = db.plan().releaseAllocation(id, clock())

    /** Closing a goal releases its earmarks; money never moves by itself. */
    suspend fun setGoalStatus(goalId: Long, status: String) = db.withTransaction {
        val g = db.plan().goal(goalId) ?: return@withTransaction
        db.plan().updateGoal(g.copy(status = status))
        if (status != "ACTIVE") db.plan().releaseGoal(goalId, clock())
    }

    /** Monthly budget per expense category, in the book currency. */
    suspend fun setBudget(expenseAccountId: Long, limitMinor: Long): Long = db.withTransaction {
        if (limitMinor <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT, "limit")
        val existing = db.plan().budgetFor(expenseAccountId)
        if (existing != null) {
            db.plan().updateBudget(existing.copy(limitMinor = limitMinor, active = true))
            existing.id
        } else {
            db.plan().insertBudget(
                BudgetEntity(expenseAccountId = expenseAccountId, limitMinor = limitMinor, currencyCode = bookCurrency().code, period = "MONTHLY", active = true, createdAt = clock()),
            )
        }
    }

    suspend fun removeBudget(id: Long) = db.withTransaction {
        val b = db.plan().budget(id) ?: return@withTransaction
        db.plan().updateBudget(b.copy(active = false))
    }

    /** User-entered market price: 1 unit of the asset = [price] quote currency. Never fetched or invented. */
    suspend fun recordPrice(assetId: Long, price: String) = db.withTransaction {
        val a = db.plan().asset(assetId) ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "asset")
        val canonical = Rate.parse(price).canonical
        db.plan().insertPrice(AssetPriceEntity(assetId = assetId, quoteCurrency = a.quoteCurrency, price = canonical, observedAt = clock(), source = "MANUAL"))
    }

    companion object {
        /** code → (symbol, English name, Arabic name). */
        val CURRENCY_NAMES: Map<String, Triple<String, String, String>> = linkedMapOf(
            "IQD" to Triple("د.ع", "Iraqi Dinar", "دينار عراقي"),
            "USD" to Triple("$", "US Dollar", "دولار أمريكي"),
            "EUR" to Triple("€", "Euro", "يورو"),
            "SAR" to Triple("ر.س", "Saudi Riyal", "ريال سعودي"),
            "AED" to Triple("د.إ", "UAE Dirham", "درهم إماراتي"),
            "KWD" to Triple("د.ك", "Kuwaiti Dinar", "دينار كويتي"),
            "JOD" to Triple("د.أ", "Jordanian Dinar", "دينار أردني"),
            "TRY" to Triple("₺", "Turkish Lira", "ليرة تركية"),
            "IRR" to Triple("﷼", "Iranian Rial", "ريال إيراني"),
            "GBP" to Triple("£", "Pound Sterling", "جنيه إسترليني"),
        )
    }
}
