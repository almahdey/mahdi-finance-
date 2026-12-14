package com.mahdi.finance.security

import android.content.Context
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.db.MahdiDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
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

    /**
     * A crash between the two renames of [swapDatabase] leaves no live file; the previous
     * database is then complete in [preRestoreFile] and is put back.
     */
    private fun recoverInterruptedSwap() {
        if (!liveFile.exists() && preRestoreFile.exists()) preRestoreFile.renameTo(liveFile)
    }

    @Synchronized
    fun open(dek: ByteArray) {
        recoverInterruptedSwap()
        val opened = MahdiDatabase.open(context, dek.copyOf())
        db = opened
        service = LedgerService(opened)
        dekForRewrap?.fill(0)
        dekForRewrap = dek.copyOf()
        dek.fill(0)
        _generation.value += 1
        _state.value = LockState.UNLOCKED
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
            File(liveFile.path + "-journal").delete()
            preRestoreFile.delete()
            check(liveFile.renameTo(preRestoreFile)) { "could not move the current database aside" }
            if (!staged.renameTo(liveFile)) {
                preRestoreFile.renameTo(liveFile)
                open(dek.copyOf())
                throw IllegalStateException("could not move the restored database into place")
            }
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
        val tmp = File(liveFile.parentFile, "undo_restore.db")
        tmp.delete()
        check(preRestoreFile.renameTo(tmp))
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
        dekForRewrap?.fill(0)
        dekForRewrap = null
    }
}
