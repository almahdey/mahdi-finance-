package com.mahdi.finance

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.backup.KdfParams
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.security.SessionManager
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

/**
 * TBK-22: a process death at every step of a restore and of an undo. The fault hook throws at
 * the step, which leaves the files exactly as a crash would; a new [SessionManager] over the same
 * files then plays the restarted app. After every crash the book is either the complete old one
 * or the complete restored one, never a mix and never missing, and the undo snapshot survives.
 * A setup cut short before the book was seeded is completed at the next unlock.
 */
@RunWith(AndroidJUnit4::class)
class RestoreFaultDeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val fast = KdfParams(1024, 2, 1)
    private val day = "2026-12-01"
    private val pass = "abacus zoom dove ruby tidal oval"
    private val archive = File(ctx.cacheDir, "fault.mfbk")
    private val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private var session = SessionManager(ctx)
    private val undoTmp get() = File(session.liveFile.parentFile, "undo_restore.db")

    private class Crash(point: String) : RuntimeException("simulated process death at $point")

    private fun cleanup() {
        if (session.isUnlocked) session.lock()
        MahdiDatabase.delete(ctx)
        session.preRestoreFile.delete()
        undoTmp.delete()
        archive.delete()
        File(ctx.noBackupFilesDir, "restore-staging").deleteRecursively()
    }

    @Before
    fun setUp() = cleanup()

    @After
    fun tearDown() = cleanup()

    /** A new process: a new session over the same files, unlocked with the same key. */
    private fun restart() {
        session.faultHook = null
        session = SessionManager(ctx)
        session.open(key.copyOf())
    }

    private suspend fun book(currency: String, opening: Long, spent: Long): JSONObject {
        session.open(key.copyOf())
        val svc = session.ledger()
        svc.seed(currency)
        val accounts = session.requireDb().accounts().allNow()
        val cash = accounts.first { it.subtype == "CASH" }.id
        val food = accounts.first { it.type == "EXPENSE" && !it.isPlaceholder && it.code !in setOf("5910", "5930", "5940", "5950") }.id
        svc.create(OpeningForm(cash, opening, null, day))
        svc.create(ExpenseForm(food, cash, spent, null, day))
        return DbState.of(session)
    }

    /** Book B (IQD) is exported; the device then holds a different book A (USD). Returns (A, B). */
    private suspend fun prepare(): Pair<JSONObject, JSONObject> {
        book("IQD", 2_000_000, 50_000)
        BackupService(ctx, session, params = fast).run {
            setPassphrase(pass, pass, generated = true)
            export(Uri.fromFile(archive), "tbk22")
        }
        val b = DbState.of(session)
        session.lock()
        MahdiDatabase.delete(ctx)
        val a = book("USD", 150_000, 2_500)
        return a to b
    }

    private suspend fun crashAt(point: String, action: suspend () -> Unit) {
        session.faultHook = { if (it == point) throw Crash(it) }
        try {
            action()
            fail("no crash at $point")
        } catch (e: Crash) {
            // the process is gone here
        }
        restart()
    }

    private fun assertBook(expected: JSONObject, currency: String) {
        val actual = DbState.of(session)
        assertEquals("ok", actual.getString("integrity"))
        assertEquals(0L, actual.getLong("trial_balance"))
        assertEquals(expected.toString(), actual.toString())
        assertEquals(currency, session.bookCode)
    }

    private suspend fun restoreCrashingAt(point: String): Pair<JSONObject, JSONObject> {
        val (a, b) = prepare()
        val backup = BackupService(ctx, session)
        val staged = backup.stage(Uri.fromFile(archive), pass)
        crashAt(point) { backup.commit(staged) {} }
        return a to b
    }

    @Test
    fun setupCutShortIsCompletedOnUnlock() = runBlocking<Unit> {
        // A process death after the PIN was saved and the database created, before the seed.
        MahdiDatabase.open(ctx, key.copyOf()).close()
        session.open(key.copyOf(), seedBook = "IQD")
        assertEquals("IQD", session.bookCode)
        assertTrue(session.requireDb().accounts().allNow().any { it.subtype == "CASH" })
        val seeded = DbState.of(session)
        session.lock()
        session.open(key.copyOf(), seedBook = "USD") // a seeded book is never seeded again
        assertEquals("IQD", session.bookCode)
        assertEquals(seeded.toString(), DbState.of(session).toString())
    }

    @Test
    fun crashAfterCloseKeepsTheOldBook() = runBlocking<Unit> {
        val (a, _) = restoreCrashingAt("closed")
        assertBook(a, "USD")
        assertFalse(session.preRestoreFile.exists())
    }

    @Test
    fun crashBetweenTheRenamesPutsTheOldBookBack() = runBlocking<Unit> {
        val (a, _) = restoreCrashingAt("moved_aside")
        assertBook(a, "USD")
        assertFalse(session.preRestoreFile.exists())
    }

    @Test
    fun crashAfterTheSwapKeepsTheRestoredBookAndItsUndo() = runBlocking<Unit> {
        val (a, b) = restoreCrashingAt("moved_in")
        assertBook(b, "IQD")
        assertTrue(session.preRestoreFile.exists())
        BackupService(ctx, session).undoRestore {}
        assertBook(a, "USD")
        assertFalse(session.preRestoreFile.exists())
    }

    private suspend fun undoCrashingAt(point: String): Pair<JSONObject, JSONObject> {
        val (a, b) = prepare()
        val backup = BackupService(ctx, session)
        backup.commit(backup.stage(Uri.fromFile(archive), pass)) {}
        assertBook(b, "IQD")
        crashAt(point) { BackupService(ctx, session).undoRestore {} }
        assertFalse(undoTmp.exists())
        return a to b
    }

    @Test
    fun crashBeforeTheUndoSwapKeepsTheRestoredBookAndItsUndo() = runBlocking<Unit> {
        val (a, b) = undoCrashingAt("undo_moved")
        assertBook(b, "IQD")
        assertTrue(session.preRestoreFile.exists())
        BackupService(ctx, session).undoRestore {}
        assertBook(a, "USD")
    }

    @Test
    fun crashBetweenTheUndoRenamesKeepsTheRestoredBookAndItsUndo() = runBlocking<Unit> {
        val (a, b) = undoCrashingAt("moved_aside")
        assertBook(b, "IQD")
        assertTrue(session.preRestoreFile.exists())
        BackupService(ctx, session).undoRestore {}
        assertBook(a, "USD")
    }

    @Test
    fun crashAfterTheUndoSwapLeavesTheOldBook() = runBlocking<Unit> {
        // The undo finished its swap; the restored book stays as the snapshot (a "redo").
        val (a, _) = undoCrashingAt("moved_in")
        assertBook(a, "USD")
        assertTrue(session.preRestoreFile.exists())
    }
}
