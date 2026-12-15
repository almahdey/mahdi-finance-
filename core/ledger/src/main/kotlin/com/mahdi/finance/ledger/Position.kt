package com.mahdi.finance.ledger

import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Rate

/*
 * Financial position metrics (05 §1–§3). They are deliberately separate types: no function
 * adds them together and no UI card shows more than one (Addendum §7).
 */

data class AccountPosition(val account: Account, val balance: Balance)

/** Net worth in book currency (book value) and at latest rates (market) with a missing-rate flag. */
data class NetWorth(
    val bookMinor: Long,
    val marketMinor: Long,
    val unrealizedFxMinor: Long,
    val totalAssetsMinor: Long,
    val totalLiabilitiesMinor: Long,
    val missingRates: Set<String>,
) {
    val complete: Boolean get() = missingRates.isEmpty()
}

/** AvailableCash = LiquidBalances − ActiveAllocations − NearTermCommitments (05 §2). May be negative. */
data class AvailableCash(
    val liquidMinor: Long,
    val allocationsMinor: Long,
    val commitmentsMinor: Long,
    val missingRates: Set<String>,
) {
    val availableMinor: Long get() = Money.subtract(Money.subtract(liquidMinor, allocationsMinor), commitmentsMinor)
}

data class AllocatedFunds(val totalMinor: Long, val overAllocatedByMinor: Long)

/** Income Advance Bridge per source (04 W-08). */
data class AdvanceBridge(
    val advanceOutstanding: Long,
    val earnedUnpaid: Long,
) {
    val covered: Long get() = minOf(advanceOutstanding, earnedUnpaid)
    val uncovered: Long get() = maxOf(0L, advanceOutstanding - earnedUnpaid)
    val status: Status
        get() = when {
            advanceOutstanding <= 0 -> Status.NONE
            earnedUnpaid >= advanceOutstanding -> Status.COVERED
            earnedUnpaid > 0 -> Status.PARTIAL
            else -> Status.UNCOVERED
        }

    enum class Status { NONE, COVERED, PARTIAL, UNCOVERED }
}

object PositionCalculator {

    /** Market value in book currency of a monetary account's balance, or null if no rate. */
    private fun marketValue(p: AccountPosition, book: CurrencyUnit, rates: Map<String, Rate>): Long? {
        val ccy = p.account.currency ?: book.code
        if (ccy == book.code) return p.balance.amountMinor
        val r = rates[ccy] ?: return null
        return Money.convert(p.balance.amountMinor, CurrencyUnit.of(ccy), book, r)
    }

    /**
     * Net worth. Assets and liabilities are signed debit-positive balances, so net worth is
     * their sum. Accounts without a rate are valued at book and reported in [NetWorth.missingRates].
     * Investments and fixed assets are carried at book (cost) until a valuation exists.
     */
    fun netWorth(positions: List<AccountPosition>, book: CurrencyUnit, rates: Map<String, Rate>): NetWorth {
        var bookNw = 0L
        var market = 0L
        var assets = 0L
        var liabilities = 0L
        val missing = mutableSetOf<String>()
        for (p in positions) {
            val t = p.account.type
            if (t != AccountType.ASSET && t != AccountType.LIABILITY) continue
            bookNw = Money.add(bookNw, p.balance.bookMinor)
            val monetary = p.account.subtype !in setOf(AccountSubtype.INVESTMENT, AccountSubtype.DIGITAL_ASSET, AccountSubtype.FIXED_ASSET)
            val mv = if (monetary) {
                marketValue(p, book, rates) ?: p.balance.bookMinor.also { if (p.balance.amountMinor != 0L) missing += p.account.currency!! }
            } else {
                p.balance.bookMinor
            }
            market = Money.add(market, mv)
            if (t == AccountType.ASSET) assets = Money.add(assets, mv) else liabilities = Money.subtract(liabilities, mv)
        }
        return NetWorth(bookNw, market, Money.subtract(market, bookNw), assets, liabilities, missing)
    }

    /**
     * Available cash at the as-of date. [allocationsMinor] are active allocations in book
     * currency. Commitments: bills payable, credit-card balances (if [includeCards]), advances
     * to be repaid in cash ([cashRepayAdvancesMinor]) and scheduled outflows due within the horizon.
     * No inflow of any kind is added (expected income is never available cash).
     */
    fun availableCash(
        positions: List<AccountPosition>,
        book: CurrencyUnit,
        rates: Map<String, Rate>,
        allocationsMinor: Long,
        scheduledOutflowsMinor: Long,
        cashRepayAdvancesMinor: Long,
        includeCards: Boolean = true,
    ): AvailableCash {
        var liquid = 0L
        var commitments = Money.add(scheduledOutflowsMinor, cashRepayAdvancesMinor)
        val missing = mutableSetOf<String>()
        for (p in positions) {
            val a = p.account
            if (a.archived) continue
            if (a.isLiquid && !a.isRestricted && a.subtype.isCashClass) {
                val mv = marketValue(p, book, rates)
                if (mv == null) {
                    if (p.balance.amountMinor != 0L) missing += a.currency!!
                    liquid = Money.add(liquid, p.balance.bookMinor)
                } else {
                    liquid = Money.add(liquid, mv)
                }
            }
            val owed = when {
                a.subtype == AccountSubtype.PAYABLE -> true
                a.subtype == AccountSubtype.CREDIT_CARD && includeCards -> true
                else -> false
            }
            if (owed && p.balance.amountMinor < 0) {
                val mv = marketValue(p, book, rates) ?: p.balance.bookMinor
                commitments = Money.subtract(commitments, mv)
            }
        }
        return AvailableCash(liquid, allocationsMinor, commitments, missing)
    }

    fun allocated(activeAllocationsMinor: Long, liquidMinor: Long): AllocatedFunds =
        AllocatedFunds(activeAllocationsMinor, maxOf(0L, activeAllocationsMinor - liquidMinor))

    /** Advance outstanding (credit balance of 2120-X) vs earned unpaid (debit balance of 1210-X). */
    fun advanceBridge(advanceBalance: Balance, receivableBalance: Balance): AdvanceBridge =
        AdvanceBridge(maxOf(0L, -advanceBalance.amountMinor), maxOf(0L, receivableBalance.amountMinor))
}
