package com.mahdi.finance.security

import android.content.Context
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.db.MahdiDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class LockState { NEEDS_SETUP, LOCKED, UNLOCKED }

/**
 * Owns the open database. The database exists only between unlock and lock: locking closes
 * it and drops every reference (07 §2.3). The DEK is never kept after the database is open.
 */
@Singleton
class SessionManager @Inject constructor(@ApplicationContext private val context: Context) {
    val appContext: Context get() = context

    val vault = KeyVault(context)
    val throttle = PinThrottle(context)

    private val _state = MutableStateFlow(if (vault.isSetUp) LockState.LOCKED else LockState.NEEDS_SETUP)
    val state: StateFlow<LockState> = _state.asStateFlow()

    @Volatile private var db: MahdiDatabase? = null
    @Volatile private var service: LedgerService? = null

    /** Unlock generation; UI scopes are keyed by it so every unlock starts clean. */
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation.asStateFlow()

    /** Kept only while unlocked, for enabling biometric or changing the PIN. Zeroed on lock. */
    private var dekForRewrap: ByteArray? = null

    /**
     * Set while a system picker (backup file) is in front: leaving the app for it is not
     * "going to the background", so the timeout lock waits, for at most 5 minutes.
     * Screen-off still locks.
     */
    @Volatile var externalUntil: Long = 0L

    val liveFile: File get() = context.getDatabasePath(MahdiDatabase.NAME)

    /** The database as it was before the last restore, kept (encrypted) for "Undo restore". */
    val preRestoreFile: File get() = File(liveFile.parentFile, "pre_restore.db")

    /** Where [undoRestore] parks the pre-restore database while it swaps it back in. */
    private val undoTmpFile: File get() = File(liveFile.parentFile, "undo_restore.db")

    /** The book currency stored in the open database. The UI takes it from here, not from preferences. */
    @Volatile var bookCode: String? = null
        private set

    /**
     * Fault injection for tests (TBK-22): called at each step of a swap. A throw here leaves the
     * files exactly as a process death at that step would. Never set in the app.
     */
    @Volatile var faultHook: ((String) -> Unit)? = null

    /**
     * A crash between the two renames of [swapDatabase] leaves no live file; the previous
     * database is then complete in [preRestoreFile] and is put back. An undo interrupted before
     * its swap finished leaves the snapshot under its temporary name; it becomes the snapshot again.
     */
    private fun recoverInterruptedSwap() {
        if (!liveFile.exists() && preRestoreFile.exists()) preRestoreFile.renameTo(liveFile)
        if (undoTmpFile.exists() && !preRestoreFile.exists()) undoTmpFile.renameTo(preRestoreFile)
    }

    /**
     * Opens the database and publishes the unlocked state. With [seedBook], an unseeded database
     * is seeded first, before any screen sees it: a first unlock never shows an empty book, and a
     * setup that a process death cut short (PIN saved, book not yet seeded) is completed.
     */
    @Synchronized
    fun open(dek: ByteArray, seedBook: String? = null) {
        recoverInterruptedSwap()
        val opened = MahdiDatabase.open(context, dek.copyOf())
        if (seedBook != null) {
            try {
                runBlocking { LedgerService(opened).seed(seedBook) }
            } catch (t: Throwable) {
                opened.close()
                throw t
            }
        }
        bookCode = runCatching {
            opened.openHelper.writableDatabase.query("SELECT value FROM meta WHERE key = 'book_currency'")
                .use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        db = opened
        service = LedgerService(opened)
        dekForRewrap?.fill(0)
        dekForRewrap = dek.copyOf()
        dek.fill(0)
        _generation.value += 1
        _state.value = LockState.UNLOCKED
    }

    /** Opens the book when the app lock is off (no PIN): the DEK comes from the device key. */
    fun openWithoutLock(seedBook: String?) = open(vault.unlockOpen(), seedBook)

    /** First run without an app lock (the default): new DEK, device-wrapped, book seeded. */
    fun setUpWithoutLock(book: String) = open(vault.setUpOpen(), seedBook = book)

    /** Turns the app lock on with [pin]; the database key itself does not change. */
    fun enableLock(pin: ByteArray) = withDek { vault.enableLock(it, pin) }

    /**
     * Turns the app lock off after checking the current PIN (attempt-limited like unlocking).
     * Returns false for a wrong PIN.
     */
    fun disableLock(pin: ByteArray): Boolean {
        throttle.beginAttempt()
        val dek = try {
            vault.unlockWithPin(pin)
        } finally {
            pin.fill(0)
        }
        if (dek == null) {
            throttle.failed()
            return false
        }
        throttle.success()
        try {
            vault.disableLock(dek)
        } finally {
            dek.fill(0)
        }
        return true
    }

    fun requireDb(): MahdiDatabase = db ?: throw IllegalStateException("locked")
    fun ledger(): LedgerService = service ?: throw IllegalStateException("locked")
    val isUnlocked: Boolean get() = db != null

    fun <T> withDek(block: (ByteArray) -> T): T {
        val k = dekForRewrap ?: throw IllegalStateException("locked")
        return block(k)
    }

    /**
     * Replaces the live database with [staged] (already validated and keyed with this device's
     * DEK). The old database is kept as [preRestoreFile]. Each rename is atomic; if the new
     * database does not open, the old one is put back and reopened.
     */
    @Synchronized
    fun swapDatabase(staged: File) {
        val dek = dekForRewrap?.copyOf() ?: throw IllegalStateException("locked")
        try {
            service = null
            db?.close()
            db = null
            faultHook?.invoke("closed")
            File(liveFile.path + "-journal").delete()
            preRestoreFile.delete()
            check(liveFile.renameTo(preRestoreFile)) { "could not move the current database aside" }
            faultHook?.invoke("moved_aside")
            if (!staged.renameTo(liveFile)) {
                preRestoreFile.renameTo(liveFile)
                open(dek.copyOf())
                throw IllegalStateException("could not move the restored database into place")
            }
            faultHook?.invoke("moved_in")
            try {
                open(dek.copyOf())
            } catch (t: Throwable) {
                liveFile.delete()
                preRestoreFile.renameTo(liveFile)
                open(dek.copyOf())
                throw t
            }
        } finally {
            dek.fill(0)
        }
    }

    /** Swaps the pre-restore database back in; the restored one is discarded. */
    @Synchronized
    fun undoRestore() {
        check(preRestoreFile.exists())
        val tmp = undoTmpFile
        tmp.delete()
        check(preRestoreFile.renameTo(tmp))
        faultHook?.invoke("undo_moved")
        swapDatabase(tmp)
        preRestoreFile.delete()
    }

    @Synchronized
    fun lock() {
        if (_state.value == LockState.NEEDS_SETUP) return
        _state.value = LockState.LOCKED
        service = null
        db?.close()
        db = null
        bookCode = null
        dekForRewrap?.fill(0)
        dekForRewrap = null
    }
}
