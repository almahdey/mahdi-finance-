package com.mahdi.finance.ui

import android.app.LocaleManager
import android.os.LocaleList
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.mahdi.finance.Prefs
import com.mahdi.finance.R
import com.mahdi.finance.security.LockState
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.main.MainScaffold
import com.mahdi.finance.ui.theme.Mf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.crypto.Cipher

const val PIN_LENGTH = 6

@Composable
fun AppRoot(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    val state by session.state.collectAsState()
    val generation by session.generation.collectAsState()
    val arabicDigits by prefs.arabicDigits.collectAsState()
    Fmt.arabicLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
    Fmt.arabicDigits = arabicDigits
    Surface(Modifier.fillMaxSize(), color = Mf.bg) {
        when (state) {
            LockState.NEEDS_SETUP -> SetupScreen(session, prefs, activity)
            LockState.LOCKED -> LockScreen(session, prefs, activity)
            LockState.UNLOCKED -> key(generation) {
                // Every unlock gets a fresh ViewModel store; it is cleared when the app locks.
                val owner = remember {
                    object : ViewModelStoreOwner {
                        override val viewModelStore = ViewModelStore()
                    }
                }
                DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    MainScaffold(session, prefs, activity)
                }
            }
        }
    }
}

fun setAppLanguage(activity: FragmentActivity, tag: String) {
    activity.getSystemService(LocaleManager::class.java).applicationLocales =
        if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
}

fun biometricAvailable(activity: FragmentActivity): Boolean =
    BiometricManager.from(activity).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

fun runBiometric(
    activity: FragmentActivity,
    title: String,
    negative: String,
    cipher: Cipher,
    onSuccess: (Cipher) -> Unit,
    onFail: (String?) -> Unit,
) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val c = result.cryptoObject?.cipher
                if (c != null) onSuccess(c) else onFail(null)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFail(errString.toString())
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setNegativeButtonText(negative)
        .setAllowedAuthenticators(BIOMETRIC_STRONG)
        .build()
    prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
}

@Composable
fun PinDots(count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(PIN_LENGTH) { i ->
            Box(
                Modifier.size(14.dp).clip(CircleShape)
                    .background(if (i < count) Mf.gold else Mf.surface3)
                    .border(1.dp, Mf.outline, CircleShape),
            )
        }
    }
}

/** Custom keypad (no IME, so no keyboard learning of the PIN; 07 §3). */
@Composable
fun PinPad(enabled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit, extra: (@Composable () -> Unit)? = null) {
    val rows = listOf("123", "456", "789")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) { r.forEach { d -> PinKey(d.toString(), enabled) { onDigit(d) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) { extra?.invoke() }
            PinKey("0", enabled) { onDigit('0') }
            Box(Modifier.size(72.dp).clip(CircleShape).clickable(enabled = enabled) { onDelete() }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = stringResource(R.string.delete), tint = Mf.textSecondary)
            }
        }
    }
}

@Composable
private fun PinKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).clip(CircleShape).background(Mf.surface2).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(Fmt.digits(label), fontSize = 26.sp, color = if (enabled) Mf.textPrimary else Mf.textTertiary)
    }
}

@Composable
private fun Brand() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("MAHDI FINANCE", color = Mf.gold, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = 3.sp)
        Text(stringResource(R.string.tagline), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

private enum class SetupStep { WELCOME, PIN, CONFIRM, WORKING }

@Composable
fun SetupScreen(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    var step by remember { mutableStateOf(SetupStep.WELCOME) }
    var book by remember { mutableStateOf("IQD") }
    var pin by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val mismatch = stringResource(R.string.pin_mismatch)
    val failed = stringResource(R.string.setup_failed)

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Brand()
        Spacer(Modifier.height(32.dp))
        when (step) {
            SetupStep.WELCOME -> {
                Text(stringResource(R.string.setup_language), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = false, onClick = { setAppLanguage(activity, "en") }, label = { Text("English") })
                    FilterChip(selected = false, onClick = { setAppLanguage(activity, "ar") }, label = { Text("العربية") })
                }
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.setup_book_currency), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.setup_book_currency_hint), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("IQD", "USD").forEach { c -> FilterChip(selected = book == c, onClick = { book = c }, label = { Text(c) }) }
                }
                Spacer(Modifier.height(32.dp))
                Button(onClick = { step = SetupStep.PIN }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.next)) }
            }
            SetupStep.PIN, SetupStep.CONFIRM -> {
                Text(stringResource(if (step == SetupStep.PIN) R.string.setup_create_pin else R.string.setup_confirm_pin), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                PinDots(pin.length)
                error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Mf.negative) }
                Spacer(Modifier.height(24.dp))
                PinPad(
                    enabled = true,
                    onDigit = { d ->
                        if (pin.length < PIN_LENGTH) pin += d
                        if (pin.length == PIN_LENGTH) {
                            if (step == SetupStep.PIN) {
                                first = pin; pin = ""; error = null; step = SetupStep.CONFIRM
                            } else if (pin != first) {
                                pin = ""; first = ""; error = mismatch; step = SetupStep.PIN
                            } else {
                                step = SetupStep.WORKING
                                val bytes = pin.toByteArray()
                                pin = ""; first = ""
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.Default) {
                                            val dek = session.vault.setUp(bytes)
                                            bytes.fill(0)
                                            prefs.book = book
                                            session.open(dek, seedBook = book)
                                        }
                                    } catch (t: Throwable) {
                                        error = failed + " (" + t.javaClass.simpleName + ")"
                                        step = SetupStep.PIN
                                    }
                                }
                            }
                        }
                    },
                    onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                )
            }
            SetupStep.WORKING -> {
                CircularProgressIndicator(color = Mf.gold)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.setup_securing), color = Mf.textSecondary)
            }
        }
    }
}

@Composable
fun LockScreen(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    var pin by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var waitMs by remember { mutableLongStateOf(session.throttle.waitMs()) }
    var tick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val wrong = stringResource(R.string.pin_wrong)
    val bioTitle = stringResource(R.string.unlock_biometric_title)
    val usePin = stringResource(R.string.use_pin)

    LaunchedEffect(tick) {
        waitMs = session.throttle.waitMs()
        if (waitMs > 0) {
            delay(1000)
            tick++
        }
    }

    fun tryBiometric() {
        if (session.throttle.biometricLockedOut) return
        val c = session.vault.bioDecryptCipher() ?: return
        runBiometric(activity, bioTitle, usePin, c, onSuccess = { authed ->
            scope.launch {
                busy = true
                try {
                    withContext(Dispatchers.IO) { session.open(session.vault.finishBioUnlock(authed), seedBook = prefs.book) }
                } catch (t: Throwable) {
                    message = t.javaClass.simpleName
                } finally {
                    busy = false
                }
            }
        }, onFail = { })
    }

    LaunchedEffect(Unit) { if (session.vault.isBiometricEnabled) tryBiometric() }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Brand()
        Spacer(Modifier.height(36.dp))
        Text(stringResource(R.string.enter_pin), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        PinDots(pin.length)
        Spacer(Modifier.height(10.dp))
        when {
            waitMs > 0 -> Text(stringResource(R.string.pin_wait, Fmt.digits(((waitMs + 999) / 1000).toString())), color = Mf.warning)
            message != null -> Text(message!!, color = Mf.negative)
            busy -> CircularProgressIndicator(Modifier.size(20.dp), color = Mf.gold, strokeWidth = 2.dp)
            else -> Spacer(Modifier.height(20.dp))
        }
        Spacer(Modifier.height(20.dp))
        PinPad(
            enabled = !busy && waitMs == 0L,
            onDigit = { d ->
                if (pin.length < PIN_LENGTH) pin += d
                if (pin.length == PIN_LENGTH) {
                    val bytes = pin.toByteArray()
                    pin = ""
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) {
                            session.throttle.beginAttempt()
                            val dek = try {
                                session.vault.unlockWithPin(bytes)
                            } finally {
                                bytes.fill(0)
                            }
                            if (dek != null) {
                                session.throttle.success()
                                session.open(dek, seedBook = prefs.book)
                                true
                            } else {
                                session.throttle.failed()
                                false
                            }
                        }
                        busy = false
                        if (!ok) {
                            message = wrong
                            tick++
                        }
                    }
                }
            },
            onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            extra = {
                if (session.vault.isBiometricEnabled && !session.throttle.biometricLockedOut) {
                    IconButton(onClick = { tryBiometric() }) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = bioTitle, tint = Mf.gold, modifier = Modifier.size(34.dp))
                    }
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.no_wipe_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}
