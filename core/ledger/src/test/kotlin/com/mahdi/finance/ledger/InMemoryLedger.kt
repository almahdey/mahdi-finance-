package com.mahdi.finance.ledger

import com.mahdi.finance.money.CurrencyUnit

/** Test double for the posted ledger: validates and applies entries to running balances. */
class InMemoryLedger(override val book: CurrencyUnit = CurrencyUnit.IQD) : LedgerContext {
    private val accounts = LinkedHashMap<Long, Account>()
    private val balances = HashMap<Long, Balance>()
    val posted = mutableListOf<DraftEntry>()
    private var nextId = 1L

    init {
        ChartOfAccounts.SEED.forEach {
            add(Account(nextId, it.code, it.nameEn, it.nameAr, it.type, it.subtype, null, it.parent, isPlaceholder = it.placeholder, isSystem = it.system))
        }
    }

    private fun add(a: Account): Account {
        accounts[a.id] = a
        nextId = maxOf(nextId, a.id + 1)
        return a
    }

    fun leaf(t: ChartOfAccounts.Template, suffix: String, currency: String?, counterpartyId: Long? = null): Account =
        add(
            Account(
                nextId, "${t.prefix}-$suffix", "${t.nameEn} — $suffix", "${t.nameAr} — $suffix", t.type, t.subtype,
                if (t.type.balanceSheet) currency else null, t.parent, counterpartyId,
                isLiquid = t.liquid, isRestricted = t.restricted,
            ),
        )

    override fun account(id: Long): Account = accounts[id] ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "$id")
    override fun accountByCode(code: String): Account =
        accounts.values.firstOrNull { it.code == code } ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, code)

    override fun balance(accountId: Long): Balance = balances[accountId] ?: Balance.ZERO

    fun post(e: DraftEntry): DraftEntry {
        PostingValidator.validate(e, this)
        for (l in e.lines) {
            val b = balance(l.accountId)
            val s = if (l.side == Side.D) 1 else -1
            balances[l.accountId] = Balance(b.amountMinor + s * l.amountMinor, b.bookMinor + s * l.bookAmountMinor)
        }
        posted += e
        return e
    }

    fun positions(): List<AccountPosition> = accounts.values.map { AccountPosition(it, balance(it.id)) }

    fun bookTotal(type: AccountType): Long = accounts.values.filter { it.type == type }.sumOf { balance(it.id).bookMinor }

    /** INV-03: trial balance sums to zero (debit-positive book balances). */
    fun trialBalance(): Long = accounts.values.sumOf { balance(it.id).bookMinor }
}
