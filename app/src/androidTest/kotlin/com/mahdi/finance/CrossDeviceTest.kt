package com.mahdi.finance

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mahdi.finance.backup.KdfParams
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.IncomeForm
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.data.backup.RestoreCase
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.security.SessionManager
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

/**
 * TBK-18 across two separate emulators. CI runs [exportForCrossDevice] on one emulator
 * (instrumentation argument tbk18=export), moves the archive and the expected state through
 * the host, and runs [importOnFreshDevice] on another (tbk18=import). Files cross the device
 * boundary through /data/local/tmp via the shell user. Both are skipped in the normal suite.
 */
@RunWith(AndroidJUnit4::class)
class CrossDeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val mode = InstrumentationRegistry.getArguments().getString("tbk18")
    private val pass = "lantern copper ribbon walnut prism cobalt"
    private val day = "2026-12-01"
    private val archive = File(ctx.cacheDir, "tbk18.mfbk")

    private fun shellRead(path: String): ByteArray {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("cat $path")
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }

    private fun shellWrite(path: String, bytes: ByteArray) {
        val (out, input) = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommandRw("dd of=$path")
        ParcelFileDescriptor.AutoCloseOutputStream(input).use { it.write(bytes) }
        ParcelFileDescriptor.AutoCloseInputStream(out).use { it.readBytes() }
    }

    private fun freshSession(): SessionManager {
        val s = SessionManager(ctx)
        MahdiDatabase.delete(ctx)
        s.preRestoreFile.delete()
        s.open(ByteArray(32).also { SecureRandom().nextBytes(it) })
        return s
    }

    @Test
    fun exportForCrossDevice() = runBlocking<Unit> {
        assumeTrue(mode == "export")
        val session = freshSession()
        try {
            val svc = session.ledger()
            svc.seed("IQD")
            val cash = session.requireDb().accounts().allNow().first { it.subtype == "CASH" }.id
            val accounts = session.requireDb().accounts().allNow()
            val food = accounts.first { it.type == "EXPENSE" && !it.isPlaceholder && it.code !in setOf("5910", "5930", "5940", "5950") }.id
            val salary = accounts.first { it.type == "INCOME" && !it.isPlaceholder && it.code == "4200" }.id
            svc.create(OpeningForm(cash, 2_500_000, null, day))
            svc.create(ExpenseForm(food, cash, 37_500, null, day))
            svc.create(IncomeForm(salary, cash, 900_000, null, day))
            svc.createAccount(Template.BANK, "USD Bank", "USD", 123_456, "1310.5")
            val backup = BackupService(ctx, session, params = KdfParams.DEFAULT)
            backup.setPassphrase(pass, pass, generated = true)
            backup.export(Uri.fromFile(archive), "tbk18")
            shellWrite("/data/local/tmp/tbk18.mfbk", archive.readBytes())
            shellWrite("/data/local/tmp/tbk18.expected.json", DbState.of(session).toString().toByteArray())
        } finally {
            session.lock()
            MahdiDatabase.delete(ctx)
            archive.delete()
        }
    }

    @Test
    fun importOnFreshDevice() = runBlocking<Unit> {
        assumeTrue(mode == "import")
        val expected = JSONObject(String(shellRead("/data/local/tmp/tbk18.expected.json")))
        archive.writeBytes(shellRead("/data/local/tmp/tbk18.mfbk"))
        val session = freshSession() // a new DEK on a device that never saw this book
        try {
            session.ledger().seed("IQD")
            val backup = BackupService(ctx, session)
            val staged = backup.stage(Uri.fromFile(archive), pass)
            assertEquals(RestoreCase.C0_EMPTY, staged.case)
            backup.commit(staged) {}
            val actual = DbState.of(session)
            assertEquals(expected.getJSONObject("tables").toString(), actual.getJSONObject("tables").toString())
            assertEquals(expected.getJSONObject("balances").toString(), actual.getJSONObject("balances").toString())
            assertEquals(0L, actual.getLong("trial_balance"))
            assertEquals("ok", actual.getString("integrity"))
            shellWrite("/data/local/tmp/tbk18.result", "TBK18 PASS tables=${actual.getJSONObject("tables").length()}".toByteArray())
        } finally {
            session.lock()
            MahdiDatabase.delete(ctx)
            session.preRestoreFile.delete()
            archive.delete()
        }
    }
}
