package com.mahdi.finance

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.mahdi.finance.security.SessionManager
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Non-secret UI preferences readable before unlock (language, lock timeout, display options). */
@Singleton
class Prefs @Inject constructor(@ApplicationContext context: Context) {
    private val sp = context.getSharedPreferences("mahdi_prefs", Context.MODE_PRIVATE)

    private val _hide = MutableStateFlow(sp.getBoolean("hide_balances", false))
    val hideBalances: StateFlow<Boolean> = _hide

    private val _arabicDigits = MutableStateFlow(sp.getBoolean("arabic_digits", false))
    val arabicDigits: StateFlow<Boolean> = _arabicDigits

    var book: String
        get() = sp.getString("book", "IQD") ?: "IQD"
        set(v) = sp.edit().putString("book", v).apply()

    var lockTimeoutSec: Int
        get() = sp.getInt("lock_timeout_s", 30)
        set(v) = sp.edit().putInt("lock_timeout_s", v).apply()

    var lockOnScreenOff: Boolean
        get() = sp.getBoolean("lock_screen_off", true)
        set(v) = sp.edit().putBoolean("lock_screen_off", v).apply()

    fun setHide(v: Boolean) {
        sp.edit().putBoolean("hide_balances", v).apply()
        _hide.value = v
    }

    fun setArabicDigits(v: Boolean) {
        sp.edit().putBoolean("arabic_digits", v).apply()
        _arabicDigits.value = v
    }
}

@HiltAndroidApp
class MahdiApp : Application() {
    @Inject lateinit var session: SessionManager
    @Inject lateinit var prefs: Prefs

    override fun onCreate() {
        super.onCreate()
        // Auto-lock (07 §2.3): app in background longer than the timeout → close the database.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                private var stoppedAt = 0L
                override fun onStop(owner: LifecycleOwner) {
                    stoppedAt = SystemClock.elapsedRealtime()
                    if (prefs.lockTimeoutSec == 0 && stoppedAt >= session.externalUntil) session.lock()
                }

                override fun onStart(owner: LifecycleOwner) {
                    if (stoppedAt == 0L) return
                    val now = SystemClock.elapsedRealtime()
                    if (now < session.externalUntil) return
                    session.externalUntil = 0L
                    val away = now - stoppedAt
                    if (away >= prefs.lockTimeoutSec * 1000L) session.lock()
                }
            },
        )
        registerScreenOffLock()
    }

    private fun registerScreenOffLock() {
        val filter = android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF)
        registerReceiver(
            object : android.content.BroadcastReceiver() {
                override fun onReceive(c: Context?, i: android.content.Intent?) {
                    if (prefs.lockOnScreenOff) session.lock()
                }
            },
            filter,
            Context.RECEIVER_NOT_EXPORTED,
        )
    }
}
