package com.mahdi.finance

import android.content.Context
import android.database.SQLException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.data.AdvanceForm
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.InvestIncomeForm
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.WagePaymentForm
import com.mahdi.finance.data.WorkForm
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.ledger.ChartOfAccounts
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.ledger.LedgerException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

/** Runs the real Room + SQLCipher database, triggers and posting service on a device. */
@RunWith(AndroidJUnit4::class)
class LedgerDeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val dek = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private lateinit var db: MahdiDatabase
    private lateinit var svc: LedgerService
    private val day = "2026-12-01"

    @Before
    fun setUp() = runBlocking {
        MahdiDatabase.delete(ctx)
        db = MahdiDatabase.open(ctx, dek)
        svc = LedgerService(db)
        svc.seed("IQD")
    }

    @After
    fun tearDown() {
        db.close()
        MahdiDatabase.delete(ctx)
    }

    private suspend fun bal(id: Long): Long = db.ledger().balancesNow().firstOrNull { it.accountId == id }?.amount ?: 0L
    private suspend fun cash() = db.accounts().allNow().first { it.subtype == "CASH" }.id

    private fun assertSqlFails(sql: String) {
        try {
            db.openHelper.writableDatabase.execSQL(sql)
            fail("expected trigger to reject: $sql")
        } catch (_: SQLException) {
        }
    }

    @Test
    fun editDeleteUndoUseReversalsAndKeepHistory() = runBlocking {
        val cash = cash()
        svc.create(OpeningForm(cash, 1_000_000, null, day))
        val food = db.accounts().allNow().first { it.type == "EXPENSE" && !it.isPlaceholder && it.code !in setOf("5910", "5930", "5940", "5950") }.id
        val t = svc.create(ExpenseForm(food, cash, 250_000, null, day))
        assertEquals(750_000L, bal(cash))

        svc.edit(t, ExpenseForm(food, cash, 300_000, null, day))
        assertEquals(700_000L, bal(cash))
        svc.delete(t)
        assertEquals(1_000_000L, bal(cash))
        svc.undoDelete(t)
        assertEquals(700_000L, bal(cash))

        val entries = db.ledger().entriesOfTxn(t)
        assertEquals(5, entries.size) // original, mirror, edit, mirror, undo
        assertTrue(entries.all { it.status == "POSTED" })
        assertEquals(2, entries.count { it.reversalOfId != null })
        assertEquals(4, db.txns().versions(t).size)
        assertEquals(0, svc.draftCount())
        assertEquals(300_000L, bal(food))
    }

    @Test
    fun triggersProtectPostedEntries() = runBlocking {
        val cash = cash()
        svc.create(OpeningForm(cash, 50_000, null, day))
        assertSqlFails("UPDATE journal_entry SET description = 'x' WHERE status = 'POSTED'")
        assertSqlFails("DELETE FROM journal_entry WHERE status = 'POSTED'")
        assertSqlFails("UPDATE journal_line SET amount_minor = amount_minor + 1")
        assertSqlFails("DELETE FROM journal_line")
        assertSqlFails(
            "INSERT INTO journal_entry (uuid, entry_no, entry_date, kind, description, status, is_system_correction, created_at) " +
                "VALUES ('u', 99, '$day', 'STANDARD', 'x', 'POSTED', 0, 0)",
        )
        assertEquals(50_000L, bal(cash))
    }

    @Test
    fun incomeAdvanceIsLiabilityAndWagesSettleIt() = runBlocking {
        val cash = cash()
        val cp = svc.createCounterparty("Employer A", "EMPLOYER", 10_000, "IQD")
        val own = db.accounts().accountsOf(cp)
        val adv = own.first { it.subtype == "ADVANCE_LIABILITY" }.id
        val rec = own.first { it.subtype == "RECEIVABLE_EMPLOYMENT" }.id
        val wage = own.first { it.type == "INCOME" }.id

        svc.create(AdvanceForm(cp, cash, 300_000, date = day))
        assertEquals(300_000L, bal(cash))
        assertEquals(-300_000L, bal(adv))
        assertEquals(0L, bal(wage)) // an advance is never income

        svc.create(WorkForm(cp, 6_000, 10_000, "IQD", date = day))
        assertEquals(1_000_000L, bal(rec))
        assertEquals(-1_000_000L, bal(wage))

        svc.create(WagePaymentForm(cp, cash, 700_000, advanceOffsetMinor = 300_000, date = day))
        assertEquals(0L, bal(rec))
        assertEquals(0L, bal(adv))
        assertEquals(1_000_000L, bal(cash))
        assertEquals(-1_000_000L, bal(wage)) // recognized once only

        val session = db.work().sessions().first().first()
        assertEquals(10_000L, session.rateAmountMinor)
        svc.updateCounterpartyRate(cp, 12_000)
        assertEquals(10_000L, db.work().session(session.id)!!.rateAmountMinor) // history keeps its rate
    }

    @Test
    fun foreignOpeningUsesEnteredRateAndRequiresOne() = runBlocking {
        val usd = svc.createAccount(Template.BANK, "Bank", "USD", 100_000, "1310")
        val b = db.ledger().balancesNow().first { it.accountId == usd }
        assertEquals(100_000L, b.amount)
        assertEquals(1_310_000L, b.book)
        try {
            svc.createAccount(Template.BANK, "Bank 2", "USD", 5_000, null)
            fail("a foreign opening balance without a rate must be rejected")
        } catch (_: LedgerException) {
        }
    }

    @Test
    fun allocationsCannotExceedBalance() = runBlocking {
        val cash = cash()
        svc.create(OpeningForm(cash, 100_000, null, day))
        val g = svc.createGoal("Car", 5_000_000, "IQD", null)
        svc.allocate(g, null, cash, 60_000)
        try {
            svc.allocate(g, null, cash, 50_000)
            fail("over-allocation must be rejected")
        } catch (e: LedgerException) {
            assertEquals("OVER_ALLOCATED", e.code.name)
        }
        assertEquals(100_000L, bal(cash)) // allocations never post journal entries
    }

    @Test
    fun investmentIncomePostsOnlyToDividendsOrInterest() = runBlocking {
        val cash = cash()
        svc.create(InvestIncomeForm(ChartOfAccounts.DIVIDENDS, cash, 40_000, null, day))
        svc.create(InvestIncomeForm(ChartOfAccounts.INTEREST_INCOME, cash, 2_500, null, day))
        assertEquals(42_500L, bal(cash))
        val byCode = db.accounts().allNow().associateBy { it.code }
        assertEquals(40_000L, kotlin.math.abs(bal(byCode.getValue(ChartOfAccounts.DIVIDENDS).id)))
        assertEquals(2_500L, kotlin.math.abs(bal(byCode.getValue(ChartOfAccounts.INTEREST_INCOME).id)))
        try {
            svc.create(InvestIncomeForm("4200", cash, 1_000, null, day))
            fail("investment income must not post to an arbitrary income account")
        } catch (_: LedgerException) {
        }
        assertEquals(42_500L, bal(cash))
    }

    @Test
    fun dataPersistsAndWrongKeyCannotOpen() = runBlocking {
        val cash = cash()
        svc.create(OpeningForm(cash, 123_456, null, day))
        db.close()
        db = MahdiDatabase.open(ctx, dek)
        svc = LedgerService(db)
        assertEquals(123_456L, bal(cash()))
        db.close()
        val wrong = dek.copyOf().also { it[0] = (it[0] + 1).toByte() }
        try {
            MahdiDatabase.open(ctx, wrong).close()
            fail("wrong key must not open the database")
        } catch (_: Throwable) {
        }
        db = MahdiDatabase.open(ctx, dek)
        assertNotNull(db.accounts().byCode("3100"))
    }
}
