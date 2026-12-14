package com.mahdi.finance.ui.more

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavHostController
import com.mahdi.finance.BuildConfig
import com.mahdi.finance.R
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.PIN_LENGTH
import com.mahdi.finance.ui.PinDots
import com.mahdi.finance.ui.PinPad
import com.mahdi.finance.ui.appLanguage
import com.mahdi.finance.ui.biometricAvailable
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Chip
import com.mahdi.finance.ui.design.ChipRow
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.ListRow
import com.mahdi.finance.ui.design.QuietButton
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.Sheet
import com.mahdi.finance.ui.design.SwitchRow
import com.mahdi.finance.ui.design.glass
import com.mahdi.finance.ui.home.HomeSections
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.runBiometric
import com.mahdi.finance.ui.setAppLanguage
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Entry(val route: String, val label: Int, val icon: ImageVector, val sub: Int? = null)

/** A page under More: back glyph, title, then content on the atmosphere. */
@Composable
private fun Page(title: String, nav: NavHostController, tag: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Atmosphere(warm = 0.4f) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding().testTag(tag), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Ic.ChevronBack, stringResource(R.string.back), { nav.popBackStack() }, Modifier.testTag("back"))
                    Text(title, style = MfType.title, color = Mf.textPrimary, modifier = Modifier.weight(1f))
                }
            }
            content()
        }
    }
}

@Composable
private fun Group(title: Int) {
    Text(stringResource(title), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp))
}

/** Secondary utilities: everything that is not a daily destination. */
@Composable
fun MoreScreen(vm: MainViewModel, nav: NavHostController, session: SessionManager) {
    val groups = listOf(
        R.string.grp_money to listOf(
            Entry("accounts", R.string.accounts_plain, Ic.Wallet, R.string.more_sub_accounts),
            Entry("categories", R.string.categories, Ic.Tag, R.string.more_sub_categories),
            Entry("currencies", R.string.currencies_rates, Ic.Currency, R.string.more_sub_currencies),
        ),
        R.string.grp_work to listOf(
            Entry("employers", R.string.work_and_wages, Ic.Briefcase, R.string.more_sub_employers),
            Entry("advances", R.string.advances_plain, Ic.Hourglass, R.string.more_sub_advances),
            Entry("debts", R.string.debts_plain, Ic.Handshake, R.string.more_sub_debts),
            Entry("investments", R.string.investments, Ic.ChartUp, R.string.more_sub_investments),
        ),
        R.string.grp_app to listOf(
            Entry("settings", R.string.settings, Ic.Settings, R.string.more_sub_settings),
            Entry("security", R.string.security, Ic.Shield),
            Entry("backup", R.string.backup, Ic.Archive, R.string.more_sub_backup),
        ),
    )
    Page(stringResource(R.string.more_menu), nav, "more") {
        groups.forEach { (title, list) ->
            item(key = "g_$title") { Group(title) }
            list.forEach { e ->
                item(key = e.route) {
                    val sub = when {
                        e.route == "security" -> stringResource(if (session.vault.isLockEnabled) R.string.lock_state_on else R.string.lock_state_off)
                        e.sub != null -> stringResource(e.sub)
                        else -> null
                    }
                    ListRow(stringResource(e.label), icon = e.icon, subtitle = sub, onClick = { nav.navigate(e.route) }, chevron = true, modifier = Modifier.testTag("more_${e.route}"))
                }
            }
        }
        if (session.vault.isLockEnabled) {
            item { ListRow(stringResource(R.string.lock_now), icon = Ic.Lock, onClick = { session.lock() }, modifier = Modifier.testTag("lock_now")) }
        }
        item {
            Text(
                stringResource(R.string.app_name) + "  " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")",
                style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            )
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, nav: NavHostController, activity: FragmentActivity) {
    val hide by vm.prefs.hideBalances.collectAsState()
    val digits by vm.prefs.arabicDigits.collectAsState()
    val precise by vm.prefs.preciseTerms.collectAsState()
    val hidden by vm.prefs.homeHidden.collectAsState()
    val lang = appLanguage(activity)
    Page(stringResource(R.string.settings), nav, "settings") {
        item { Group(R.string.setup_language) }
        item {
            ChipRow {
                Chip(stringResource(R.string.lang_system), lang.isEmpty(), { setAppLanguage(activity, "") }, Modifier.testTag("lang_system"))
                Chip("العربية", lang.startsWith("ar"), { setAppLanguage(activity, "ar") }, Modifier.testTag("lang_ar"))
                Chip("English", lang.startsWith("en"), { setAppLanguage(activity, "en") }, Modifier.testTag("lang_en"))
            }
        }
        item { Group(R.string.display) }
        item { SwitchRow(stringResource(R.string.arabic_digits), digits, { vm.prefs.setArabicDigits(it) }, subtitle = "٠١٢٣ / 0123", icon = Ic.Globe, modifier = Modifier.testTag("sw_digits")) }
        item { SwitchRow(stringResource(R.string.hide_balances), hide, { vm.prefs.setHide(it) }, subtitle = stringResource(R.string.hide_balances_note), icon = Ic.EyeOff, modifier = Modifier.testTag("sw_hide")) }
        item { SwitchRow(stringResource(R.string.precise_terms), precise, { vm.prefs.setPreciseTerms(it) }, subtitle = stringResource(R.string.precise_terms_note), icon = Ic.Wording, modifier = Modifier.testTag("sw_precise")) }

        item { Group(R.string.customize_home) }
        val sections = listOf(
            HomeSections.ACTIONS to R.string.sec_actions,
            HomeSections.WORTH to R.string.net_worth_plain,
            HomeSections.ATTENTION to R.string.attention,
            HomeSections.FLOW to R.string.flow_title,
            HomeSections.UPCOMING to R.string.upcoming_title,
        )
        sections.forEach { (key, label) ->
            item(key = "sec_$key") {
                SwitchRow(stringResource(label), key !in hidden, { on -> vm.prefs.setHomeHidden(if (on) hidden - key else hidden + key) }, modifier = Modifier.testTag("sec_$key"))
            }
        }
        item { Group(R.string.privacy) }
        item { Text(stringResource(R.string.privacy_note), style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp)) }
    }
}

private enum class PinStep { NEW, CONFIRM, CURRENT }

/** What the PIN pad is being used for. */
private enum class PinTask { ENABLE, DISABLE, CHANGE }

@Composable
fun SecurityScreen(vm: MainViewModel, nav: NavHostController, session: SessionManager, activity: FragmentActivity) {
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var task by remember { mutableStateOf<PinTask?>(null) }
    var timeout by remember { mutableIntStateOf(vm.prefs.lockTimeoutSec) }
    var screenOff by remember { mutableStateOf(vm.prefs.lockOnScreenOff) }
    val lockOn = remember(refresh) { session.vault.isLockEnabled }
    val bioOn = remember(refresh) { session.vault.isBiometricEnabled }
    val canBio = remember { biometricAvailable(activity) }
    val title = stringResource(R.string.enable_biometric)
    val cancel = stringResource(R.string.cancel)
    val enabledMsg = stringResource(R.string.biometric_enabled)
    val failedMsg = stringResource(R.string.biometric_failed)

    Page(stringResource(R.string.security), nav, "security") {
        // Status read-out first: what protects the data right now, in one glance.
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("sec_status")) {
                StatusLine(Ic.Lock, stringResource(R.string.sec_row_encrypted), stringResource(R.string.state_always), true)
                StatusLine(Ic.Key, stringResource(R.string.app_lock), stringResource(if (lockOn) R.string.state_on else R.string.state_off), lockOn)
                StatusLine(Ic.EyeOff, stringResource(R.string.sec_row_screens), stringResource(R.string.state_always), true)
                StatusLine(Ic.Globe, stringResource(R.string.sec_row_network), stringResource(R.string.state_always), true)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().glass(RoundedCornerShape(20.dp), 0.8f).padding(16.dp)) {
                Text(stringResource(R.string.sec_explain_title), style = MfType.bodyStrong, color = Mf.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.sec_explain), style = MfType.caption, color = Mf.textSecondary)
            }
        }
        item {
            SwitchRow(
                stringResource(R.string.app_lock), lockOn, { on -> task = if (on) PinTask.ENABLE else PinTask.DISABLE },
                subtitle = stringResource(if (lockOn) R.string.app_lock_on else R.string.app_lock_off), icon = Ic.Lock, modifier = Modifier.testTag("sw_lock"),
            )
        }
        if (lockOn) {
            item {
                SwitchRow(
                    stringResource(R.string.biometric_unlock), bioOn, { on ->
                        if (!on) {
                            session.vault.disableBiometric()
                            refresh++
                        } else {
                            runCatching { session.vault.bioEncryptCipher() }.onSuccess { cipher ->
                                runBiometric(activity, title, cancel, cipher, onSuccess = { authed ->
                                    runCatching { session.withDek { dek -> session.vault.completeBioEnrollment(authed, dek) } }
                                        .onSuccess { message = enabledMsg }.onFailure { message = failedMsg }
                                    refresh++
                                }, onFail = { message = it ?: failedMsg })
                            }.onFailure { message = failedMsg }
                        }
                    },
                    subtitle = if (canBio) stringResource(R.string.biometric_note) else stringResource(R.string.biometric_unavailable),
                    icon = Ic.Fingerprint, enabled = canBio, modifier = Modifier.testTag("sw_bio"),
                )
            }
            item { ListRow(stringResource(R.string.change_pin), icon = Ic.Key, onClick = { task = PinTask.CHANGE }, modifier = Modifier.testTag("change_pin")) }
            item { Group(R.string.auto_lock) }
            item {
                ChipRow {
                    listOf(0, 30, 60, 300).forEach { s ->
                        Chip(
                            if (s == 0) stringResource(R.string.immediately) else stringResource(R.string.seconds_n, s),
                            timeout == s, { timeout = s; vm.prefs.lockTimeoutSec = s },
                        )
                    }
                }
            }
            item { SwitchRow(stringResource(R.string.lock_screen_off), screenOff, { screenOff = it; vm.prefs.lockOnScreenOff = it }, icon = Ic.Lightning) }
            item { Text(stringResource(R.string.no_wipe_note), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            item { QuietButton(stringResource(R.string.lock_now), { session.lock() }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), icon = Ic.Lock) }
        }
        message?.let { m -> item { Text(m, style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("sec_message")) } }
    }

    task?.let { t -> PinFlow(session, t, onDone = { msg -> message = msg; task = null; refresh++ }, onDismiss = { task = null }) }
}

/**
 * The PIN pad for turning the lock on (new + confirm), off (current) or changing it
 * (current, new, confirm). Key work runs off the main thread; the throttle applies to every
 * check of the current PIN.
 */
@Composable
private fun PinFlow(session: SessionManager, task: PinTask, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(if (task == PinTask.ENABLE) PinStep.NEW else PinStep.CURRENT) }
    var pin by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val wrong = stringResource(R.string.pin_wrong)
    val mismatch = stringResource(R.string.pin_mismatch)
    val wait = stringResource(R.string.too_many_attempts)
    val failed = stringResource(R.string.err_generic)
    val msgOn = stringResource(R.string.lock_turned_on)
    val msgOff = stringResource(R.string.lock_turned_off)
    val msgChanged = stringResource(R.string.pin_changed)

    fun finish(block: () -> Int) {
        busy = true
        error = null
        scope.launch {
            val r = withContext(Dispatchers.Default) { runCatching(block).getOrDefault(2) }
            busy = false
            when (r) {
                0 -> onDone(
                    when (task) {
                        PinTask.ENABLE -> msgOn
                        PinTask.DISABLE -> msgOff
                        PinTask.CHANGE -> msgChanged
                    },
                )
                1 -> { error = wrong; step = PinStep.CURRENT; current = "" }
                else -> error = failed
            }
        }
    }

    fun onComplete(value: String) {
        when (step) {
            PinStep.CURRENT -> {
                if (session.throttle.waitMs() > 0) { error = wait; return }
                if (task == PinTask.DISABLE) {
                    val bytes = value.toByteArray()
                    finish { if (session.disableLock(bytes)) 0 else 1 }
                } else {
                    // Check the current PIN before asking for the new one.
                    val bytes = value.toByteArray()
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) {
                            session.throttle.beginAttempt()
                            val dek = try { session.vault.unlockWithPin(bytes) } finally { bytes.fill(0) }
                            if (dek == null) { session.throttle.failed(); false } else { dek.fill(0); session.throttle.success(); true }
                        }
                        busy = false
                        if (ok) { current = value; step = PinStep.NEW; error = null } else error = wrong
                    }
                }
            }
            PinStep.NEW -> { first = value; step = PinStep.CONFIRM; error = null }
            PinStep.CONFIRM -> {
                if (value != first) {
                    first = ""
                    step = PinStep.NEW
                    error = mismatch
                    return
                }
                val np = value.toByteArray()
                first = ""
                if (task == PinTask.ENABLE) {
                    finish { try { session.enableLock(np); 0 } finally { np.fill(0) } }
                } else {
                    finish { try { session.withDek { k -> session.vault.changePin(k, np) }; 0 } finally { np.fill(0) } }
                }
            }
        }
    }

    Sheet({ if (!busy) onDismiss() }, stringResource(
        when (task) {
            PinTask.ENABLE -> R.string.app_lock
            PinTask.DISABLE -> R.string.app_lock_off_title
            PinTask.CHANGE -> R.string.change_pin
        },
    ), tag = "pin_flow") {
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(
                    when (step) {
                        PinStep.CURRENT -> R.string.current_pin
                        PinStep.NEW -> R.string.setup_create_pin
                        PinStep.CONFIRM -> R.string.setup_confirm_pin
                    },
                ),
                style = MfType.body, color = Mf.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            PinDots(pin.length)
            Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                val e = error
                when {
                    busy -> CircularProgressIndicator(Modifier.padding(4.dp), color = Mf.gold, strokeWidth = 2.dp)
                    e != null -> Text(e, style = MfType.caption, color = Mf.negative, textAlign = TextAlign.Center)
                }
            }
            PinPad(
                enabled = !busy,
                onDigit = { d ->
                    if (pin.length < PIN_LENGTH) pin += d
                    if (pin.length == PIN_LENGTH) {
                        val v = pin
                        pin = ""
                        onComplete(v)
                    }
                },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            )
            if (task == PinTask.ENABLE) {
                Text(stringResource(R.string.pin_forget_note), style = MfType.caption, color = Mf.textTertiary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
            }
        }
    }
}

@Composable
private fun StatusLine(icon: ImageVector, label: String, state: String, on: Boolean) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (on) Mf.teal else Mf.textTertiary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MfType.body, color = Mf.textPrimary, modifier = Modifier.weight(1f))
        Text(state, style = MfType.caption, color = if (on) Mf.teal else Mf.textTertiary)
    }
}
