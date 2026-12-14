package com.mahdi.finance.security

import android.content.Context
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.db.MahdiDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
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

    @Synchronized
    fun open(dek: ByteArray) {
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
