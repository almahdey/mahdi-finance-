package com.mahdi.finance

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.backup.BackupError
import com.mahdi.finance.backup.BackupException
import com.mahdi.finance.backup.BouncyCastleArgon2id
import com.mahdi.finance.backup.KdfParams
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.data.backup.NativeArgon2id
import com.mahdi.finance.data.backup.RestoreCase
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.security.SessionManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

/**
 * Encrypted export and staged restore on a device: real SQLCipher export, native Argon2id,
 * conflict detection, atomic swap, undo, and "nothing changes" on every failure (TBK-20/21).
 */
@RunWith(AndroidJUnit4::class)
class BackupDeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val session = SessionManager(ctx)
    private val fast = KdfParams(1024, 2, 1)
    private val day = "2026-12-01"
    private val pass = "abacus zoom dove ruby tidal oval"
    private val archive = File(ctx.cacheDir, "test.mfbk")
    private val uri: Uri get() = Uri.fromFile(archive)

    private fun dek() = ByteArray(32).also { SecureRandom().nextBytes(it) }

    private fun fileHash(f: File) = BackupService.sha256(f.inputStream())

    private fun cleanup() {
        if (session.isUnlocked) session.lock()
        MahdiDatabase.delete(ctx)
        session.preRestoreFile.delete()
        archive.delete()
        File(ctx.noBackupFilesDir, "restore-staging").deleteRecursively()
    }

    @Before
    fun setUp() = cleanup()

    @After
    fun tearDown() = cleanup()

    private suspend fun book(): Pair<Long, Long> {
        val svc = session.ledger()
        val cash = session.requireDb().accounts().allNow().first { it.subtype == "CASH" }.id
        val food = session.requireDb().accounts().allNow().first { it.type == "EXPENSE" && !it.isPlaceholder && it.code !in setOf("5910", "5930", "5940", "5950") }.id
        svc.create(OpeningForm(cash, 1_000_000, null, day))
        svc.create(ExpenseForm(food, cash, 250_000, null, day))
        return cash to food
    }

    private suspend fun balance(id: Long) = session.requireDb().ledger().balancesNow().firstOrNull { it.accountId == id }?.amount ?: 0L

    private fun summary() = BackupService.summarize({ session.requireDb().openHelper.readableDatabase.query(it) }, null)

    /** Record counts of the financial tables (meta and settings legitimately differ). */
    private fun ledger(s: com.mahdi.finance.backup.BookSummary) = s.counts.filterKeys { it !in setOf("meta", "setting", "audit_log") }

    @Test
    fun nativeArgon2MatchesReference() {
        assertTrue("argon2kt native library must load", NativeArgon2id.isNative)
        val pw = "abacus zoom".toByteArray()
        val salt = ByteArray(16) { it.toByte() }
        for ((m, t) in listOf(64 to 1, 1024 to 2, 65_536 to 3)) {
            assertArrayEquals("m=$m t=$t", BouncyCastleArgon2id.derive(pw, salt, m, t, 1, 32), NativeArgon2id.derive(pw, salt, m, t, 1, 32))
        }
    }

    @Test
    fun fallbackMatchesNativeAtProductionParameters() {
        // The slot's parameters are fixed, so the BouncyCastle fallback must manage 256 MiB too.
        val pw = "lantern copper ribbon".toByteArray()
        val salt = ByteArray(16) { (it * 7).toByte() }
        val p = KdfParams.DEFAULT
        val t0 = System.nanoTime()
        val fallback = BouncyCastleArgon2id.derive(pw, salt, p.memoryKiB, p.iterations, p.parallelism, 32)
        val ms = (System.nanoTime() - t0) / 1_000_000
        println("BACKUP_KDF_FALLBACK_MS (256 MiB t=4, BouncyCastle, max heap ${Runtime.getRuntime().maxMemory() shr 20} MiB): $ms")
        assertArrayEquals(fallback, NativeArgon2id.derive(pw, salt, p.memoryKiB, p.iterations, p.parallelism, 32))
    }

    @Test
    fun weakCustomPassphraseIsRefusedByTheService() = runBlocking<Unit> {
        session.open(dek())
        session.ledger().seed("IQD")
        val backup = BackupService(ctx, session, params = fast)
        for (weak in listOf("12345678901234567890", "abcdefghijklmnopqrstuvwxyz", "worldwrestlingentertaiment")) {
            try {
                backup.setPassphrase(weak, weak, generated = false)
                fail("accepted '$weak'")
            } catch (e: com.mahdi.finance.data.backup.RestoreFailed) {
                assertEquals("WEAK_PASSPHRASE", e.reason)
            }
        }
        assertFalse(backup.hasPassphrase())
        backup.setPassphrase("my cat sleeps on the warm modem", "my cat sleeps on the warm modem", generated = false)
        assertTrue(backup.hasPassphrase())
    }

    @Test
    fun kdfBenchmarkReportsBothSeries() = runBlocking<Unit> {
        session.open(dek())
        val runs = mutableListOf<Int>()
        val (native, fallback) = BackupService(ctx, session, params = fast).benchmarkKdf(3) { runs += it }
        assertEquals(listOf(1, 2, 3, 4, 5, 6), runs)
        for (s in listOf(native, fallback)) {
            assertEquals(null, s.error)
            assertEquals(3, s.millis.size)
            assertEquals(s.millis.sorted()[1], s.median)
            assertEquals(s.millis.max(), s.p90)
        }
    }

    /** TBK-12: no account name, table name or SQLite header appears anywhere in the archive. */
    private suspend fun assertNoPlaintext(bytes: ByteArray) {
        val text = String(bytes, Charsets.ISO_8859_1) // byte-for-byte, so a UTF-8 needle maps 1:1
        val names = session.requireDb().accounts().allNow().flatMap { listOf(it.nameEn, it.nameAr) }
        for (needle in names + listOf("SQLite format 3", "journal_entry", "journal_line", "book_currency", "750000")) {
            assertFalse("archive contains '$needle'", text.contains(String(needle.toByteArray(Charsets.UTF_8), Charsets.ISO_8859_1)))
        }
    }

    @Test
    fun exportRestoreUndoWithProductionKdf() = runBlocking<Unit> {
        session.open(dek())
        session.ledger().seed("IQD")
        val (cash, food) = book()
        val backup = BackupService(ctx, session) // production parameters: Argon2id 256 MiB, t=4
        val t0 = System.nanoTime()
        backup.setPassphrase(pass, "  Abacus ZOOM dove ruby tidal oval ", generated = true)
        val kdfMs = (System.nanoTime() - t0) / 1_000_000 / 2
        println("BACKUP_KDF_MS (per derivation, 256 MiB t=4, native=${NativeArgon2id.isNative}): $kdfMs")
        backup.export(uri, "test")
        val atExport = summary()
        assertEquals(750_000L, balance(cash))
        assertNoPlaintext(archive.readBytes())

        // Later local change: the archive is now older than the local book (case C2).
        session.ledger().create(ExpenseForm(food, cash, 1_000, null, day))
        val afterChange = summary()

        val staged = backup.stage(uri, pass)
        assertEquals(RestoreCase.C2_LOCAL_NEWER, staged.case)
        assertEquals(ledger(atExport), ledger(staged.manifest.summary))
        backup.commit(staged) {}
        assertEquals(ledger(atExport), ledger(summary()))
        assertEquals(atExport.netWorthBookMinor, summary().netWorthBookMinor)
        assertEquals(750_000L, balance(cash))
        assertTrue(session.preRestoreFile.exists())
        assertNotNull(session.requireDb().ref().meta(BackupService.LAST_RESTORE))
        // The restored book keeps its passphrase slot, so the next export needs no new setup.
        assertTrue(backup.hasPassphrase())

        backup.undoRestore {}
        assertEquals(ledger(afterChange), ledger(summary()))
        assertEquals(749_000L, balance(cash))
        assertFalse(session.preRestoreFile.exists())
    }

    @Test
    fun restoreOnFreshInstallWithNewKey() = runBlocking<Unit> {
        session.open(dek())
        session.ledger().seed("IQD")
        val (cash, food) = book()
        val source = BackupService(ctx, session, params = fast)
        source.setPassphrase(pass, pass, generated = true)
        source.export(uri, "test")
        val expected = summary()
        val balances = session.requireDb().ledger().balancesNow().associate { it.accountId to (it.amount to it.book) }

        // New "device": different DEK, empty seeded book, no shared state but the file.
        session.lock()
        MahdiDatabase.delete(ctx)
        session.open(dek())
        session.ledger().seed("IQD")
        val target = BackupService(ctx, session, params = fast)
        assertFalse(target.hasPassphrase())
        val staged = target.stage(uri, pass)
        assertEquals(RestoreCase.C0_EMPTY, staged.case)
        target.commit(staged) {}
        assertEquals(ledger(expected), ledger(summary()))
        assertEquals(expected.netWorthBookMinor, summary().netWorthBookMinor)
        assertEquals(balances, session.requireDb().ledger().balancesNow().associate { it.accountId to (it.amount to it.book) })
        assertEquals(750_000L, balance(cash))
        assertEquals(250_000L, balance(food))
        // The restored database opens again after a lock (keyed with this device's DEK).
        assertTrue(target.hasPassphrase())
    }

    @Test
    fun wrongPassphraseAndTamperingChangeNothing() = runBlocking<Unit> {
        session.open(dek())
        session.ledger().seed("IQD")
        book()
        val backup = BackupService(ctx, session, params = fast)
        backup.setPassphrase(pass, pass, generated = true)
        backup.export(uri, "test")
        val staging = File(ctx.noBackupFilesDir, "restore-staging")
        val live = session.liveFile
        val before = fileHash(live)

        try {
            backup.stage(uri, "abacus zoom dove ruby tidal ovals")
            fail("wrong passphrase must fail")
        } catch (e: BackupException) {
            assertEquals(BackupError.WRONG_PASSPHRASE, e.error)
        }
        assertEquals(before, fileHash(live))
        assertFalse(staging.exists())

        val bytes = archive.readBytes()
        for (offset in listOf(bytes.size / 2, bytes.size - 5)) {
            archive.writeBytes(bytes.copyOf().also { it[offset] = (it[offset].toInt() xor 0x40).toByte() })
            try {
                backup.stage(uri, pass)
                fail("tampered archive must fail (offset $offset)")
            } catch (e: BackupException) {
                assertTrue(e.error == BackupError.CORRUPT || e.error == BackupError.TRUNCATED)
            }
            assertEquals(before, fileHash(live))
            assertFalse(staging.exists())
        }
        archive.writeBytes(bytes.copyOf(bytes.size - 100))
        try {
            backup.stage(uri, pass)
            fail("truncated archive must fail")
        } catch (_: BackupException) {
        }
        assertEquals(before, fileHash(live))
        assertFalse(session.preRestoreFile.exists())
    }
}
