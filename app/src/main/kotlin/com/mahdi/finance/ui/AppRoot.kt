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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Sheet
import com.mahdi.finance.security.LockState
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Chip
import com.mahdi.finance.ui.design.GoldButton
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.main.MainScaffold
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import com.mahdi.finance.ui.theme.Readex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.crypto.Cipher

const val PIN_LENGTH = 6

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    val state by session.state.collectAsState()
    val generation by session.generation.collectAsState()
    val arabicDigits by prefs.arabicDigits.collectAsState()
    Fmt.arabicLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
    Fmt.arabicDigits = arabicDigits
    // Test tags double as resource ids, so UI Automator can drive the release build (R8).
    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = Mf.bg) {
        when (state) {
            LockState.NEEDS_SETUP -> SetupScreen(session, prefs, activity)
            // With the app lock off the book opens straight away (the database stays encrypted).
            LockState.LOCKED -> if (session.vault.isLockEnabled) LockScreen(session, prefs, activity) else AutoOpen(session, prefs)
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

fun appLanguage(activity: FragmentActivity): String =
    activity.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()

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
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.testTag("pin_dots")) {
        repeat(PIN_LENGTH) { i ->
            Box(
                Modifier.size(12.dp).clip(CircleShape)
                    .background(if (i < count) Mf.gold else Mf.surface2)
                    .border(1.dp, if (i < count) Mf.goldBright else Mf.textTertiary, CircleShape),
            )
        }
    }
}

/** Custom keypad (no IME, so no keyboard learning of the PIN; 07 §3). Always left-to-right. */
@Composable
fun PinPad(enabled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit, extra: (@Composable () -> Unit)? = null) {
    val rows = listOf("123", "456", "789")
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { d -> PinKey(d.toString(), enabled) { onDigit(d) } } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 80.dp, height = 60.dp), contentAlignment = Alignment.Center) { extra?.invoke() }
                PinKey("0", enabled) { onDigit('0') }
                Box(
                    Modifier.size(width = 80.dp, height = 60.dp).clip(RoundedCornerShape(18.dp)).clickable(enabled = enabled, role = Role.Button) { onDelete() }.testTag("pin_delete"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Ic.Backspace, contentDescription = stringResource(R.string.delete), tint = Mf.textSecondary, modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}

@Composable
private fun PinKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        // Same key as the Quick Add keypad: one keypad language across the app.
        Modifier.size(width = 80.dp, height = 60.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.045f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).testTag("pin_$label"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            Fmt.digits(label),
            style = if (Fmt.arabicDigits) MfType.figure.copy(fontFamily = Readex, fontSize = 26.sp) else MfType.figure.copy(fontSize = 26.sp),
            color = if (enabled) Mf.textPrimary else Mf.textTertiary,
        )
    }
}

@Composable
fun Brand() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("MAHDI FINANCE", style = TextStyle(brush = Mf.goldMetal, fontFamily = Readex, fontSize = 22.sp, letterSpacing = 4.sp))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.tagline), style = MfType.caption, color = Mf.textSecondary, textAlign = TextAlign.Center)
    }
}

/**
 * First run: language and main currency, then straight in. No PIN is asked for; the book is
 * encrypted with a key held by this device. A PIN can be added later in Settings → Security.
 */
@Composable
fun SetupScreen(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    var book by remember { mutableStateOf("IQD") }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.setup_failed)
    val lang = appLanguage(activity)

    Atmosphere(warm = 1.2f) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp).testTag("setup"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Brand()
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.setup_welcome), style = MfType.title, color = Mf.textPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(36.dp))
            Text(stringResource(R.string.setup_language), style = MfType.caption, color = Mf.textTertiary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("العربية", lang.startsWith("ar"), { setAppLanguage(activity, "ar") }, Modifier.testTag("setup_ar"))
                Chip("English", lang.startsWith("en"), { setAppLanguage(activity, "en") }, Modifier.testTag("setup_en"))
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.setup_book_currency), style = MfType.caption, color = Mf.textTertiary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("IQD", "USD").forEach { c -> Chip(c, book == c, { book = c }, Modifier.testTag("setup_$c")) }
            }
            Text(stringResource(R.string.setup_book_currency_hint), style = MfType.caption, color = Mf.textTertiary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.weight(1f))
            error?.let { Text(it, style = MfType.caption, color = Mf.negative, textAlign = TextAlign.Center) }
            Text(stringResource(R.string.setup_private), style = MfType.caption, color = Mf.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
            if (working) {
                CircularProgressIndicator(color = Mf.gold, modifier = Modifier.size(28.dp))
            } else {
                GoldButton(stringResource(R.string.setup_start), {
                    working = true
                    error = null
                    scope.launch {
                        try {
                            withContext(Dispatchers.Default) {
                                prefs.book = book
                                session.setUpWithoutLock(book)
                            }
                        } catch (t: Throwable) {
                            error = failed + " (" + t.javaClass.simpleName + ")"
                            working = false
                        }
                    }
                }, Modifier.fillMaxWidth().testTag("setup_start"))
            }
        }
    }
}

/** Lock off: open the book with the device key as soon as this is shown. */
@Composable
private fun AutoOpen(session: SessionManager, prefs: Prefs) {
    var failed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        try {
            withContext(Dispatchers.IO) { session.openWithoutLock(prefs.book) }
        } catch (t: Throwable) {
            failed = t.javaClass.simpleName
        }
    }
    Atmosphere {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Brand()
            Spacer(Modifier.height(24.dp))
            val f = failed
            if (f != null) Text(stringResource(R.string.open_failed, f), style = MfType.body, color = Mf.negative, textAlign = TextAlign.Center)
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
    var forgot by remember { mutableStateOf(false) }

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

    Atmosphere {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp).testTag("lock"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Brand()
            Spacer(Modifier.height(36.dp))
            Text(stringResource(R.string.enter_pin), style = MfType.heading, color = Mf.textPrimary)
            Spacer(Modifier.height(16.dp))
            PinDots(pin.length)
            Spacer(Modifier.height(10.dp))
            val m = message
            when {
                waitMs > 0 -> Text(stringResource(R.string.pin_wait, Fmt.digits(((waitMs + 999) / 1000).toString())), style = MfType.caption, color = Mf.warning)
                m != null -> Text(m, style = MfType.caption, color = Mf.negative)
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
                        Box(Modifier.size(width = 80.dp, height = 60.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { tryBiometric() }, contentAlignment = Alignment.Center) {
                            Icon(Ic.Fingerprint, contentDescription = bioTitle, tint = Mf.gold, modifier = Modifier.size(34.dp))
                        }
                    }
                },
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.no_wipe_note), style = MfType.caption, color = Mf.textTertiary, textAlign = TextAlign.Center)
            TextAction(stringResource(R.string.forgot_pin), { forgot = true }, Modifier.testTag("forgot_pin"), color = Mf.textSecondary)
        }
    }
    if (forgot) {
        Sheet({ forgot = false }, stringResource(R.string.forgot_pin)) {
            Text(stringResource(R.string.forgot_pin_text), style = MfType.body, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
    }
}
