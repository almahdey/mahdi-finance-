package com.mahdi.finance.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavHostController
import com.mahdi.finance.BuildConfig
import com.mahdi.finance.R
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.PIN_LENGTH
import com.mahdi.finance.ui.biometricAvailable
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.runBiometric
import com.mahdi.finance.ui.setAppLanguage
import com.mahdi.finance.ui.theme.Mf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class MoreItem(val route: String, val label: Int, val icon: ImageVector)

@Composable
fun MoreScreen(vm: MainViewModel, nav: NavHostController, session: SessionManager) {
    val groups = listOf(
        R.string.grp_money to listOf(
            MoreItem("accounts", R.string.accounts, Icons.Filled.AccountBalance),
            MoreItem("transactions", R.string.transactions, Icons.AutoMirrored.Filled.ReceiptLong),
            MoreItem("categories", R.string.categories, Icons.Filled.Category),
            MoreItem("currencies", R.string.currencies_rates, Icons.Filled.CurrencyExchange),
        ),
        R.string.grp_work to listOf(
            MoreItem("employers", R.string.employers, Icons.Filled.Work),
            MoreItem("advances", R.string.advance_bridge, Icons.Filled.RequestQuote),
            MoreItem("debts", R.string.debts, Icons.Filled.Handshake),
        ),
        R.string.grp_plan to listOf(
            MoreItem("budgets", R.string.budgets, Icons.Filled.PieChart),
            MoreItem("goals", R.string.goals, Icons.Filled.Flag),
            MoreItem("investments", R.string.investments, Icons.AutoMirrored.Filled.ShowChart),
        ),
        R.string.grp_app to listOf(
            MoreItem("security", R.string.security, Icons.Filled.Security),
            MoreItem("settings", R.string.settings, Icons.Filled.Settings),
            MoreItem("backup", R.string.backup, Icons.Filled.Backup),
        ),
    )
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        item { Text(stringResource(R.string.tab_more), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp)) }
        groups.forEach { (title, list) ->
            item { SectionTitle(stringResource(title)) }
            items(list, key = { it.route }) { m ->
                Row(
                    Modifier.fillMaxWidth().clickable { nav.navigate(m.route) }.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(m.icon, null, tint = Mf.gold)
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(m.label))
                }
                HorizontalDivider(color = Mf.outline)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clickable { session.lock() }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Lock, null, tint = Mf.warning)
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.lock_now))
            }
        }
        item {
            Text(
                stringResource(R.string.app_name) + " · " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n" + stringResource(R.string.tagline),
                color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 24.dp),
            )
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            subtitle?.let { Text(it, color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, nav: NavHostController, activity: FragmentActivity) {
    val hide by vm.prefs.hideBalances.collectAsState()
    val digits by vm.prefs.arabicDigits.collectAsState()
    val current = activity.getSystemService(android.app.LocaleManager::class.java).applicationLocales.toLanguageTags()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.settings), { nav.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionTitle(stringResource(R.string.setup_language))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = current.isEmpty(), onClick = { setAppLanguage(activity, "") }, label = { Text(stringResource(R.string.lang_system)) })
                FilterChip(selected = current.startsWith("ar"), onClick = { setAppLanguage(activity, "ar") }, label = { Text("العربية") })
                FilterChip(selected = current.startsWith("en"), onClick = { setAppLanguage(activity, "en") }, label = { Text("English") })
            }
            SectionTitle(stringResource(R.string.display))
            SwitchRow(stringResource(R.string.arabic_digits), "٠١٢٣ / 0123", digits) { vm.prefs.setArabicDigits(it) }
            SwitchRow(stringResource(R.string.hide_balances), stringResource(R.string.hide_balances_note), hide) { vm.prefs.setHide(it) }
            SectionTitle(stringResource(R.string.privacy))
            Text(stringResource(R.string.privacy_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SecurityScreen(vm: MainViewModel, nav: NavHostController, session: SessionManager, activity: FragmentActivity) {
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var changePin by remember { mutableStateOf(false) }
    var timeout by remember { mutableIntStateOf(vm.prefs.lockTimeoutSec) }
    var screenOff by remember { mutableStateOf(vm.prefs.lockOnScreenOff) }
    val bioOn = remember(refresh) { session.vault.isBiometricEnabled }
    val canBio = remember { biometricAvailable(activity) }
    val title = stringResource(R.string.enable_biometric)
    val cancel = stringResource(R.string.cancel)
    val enabledMsg = stringResource(R.string.biometric_enabled)
    val failedMsg = stringResource(R.string.biometric_failed)

    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.security), { nav.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            MfCard {
                Text(stringResource(R.string.security_summary), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            SectionTitle(stringResource(R.string.unlock))
            SwitchRow(
                stringResource(R.string.biometric_unlock),
                if (canBio) stringResource(R.string.biometric_note) else stringResource(R.string.biometric_unavailable),
                bioOn, enabled = canBio,
            ) { on ->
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
            }
            OutlinedButton(onClick = { changePin = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.change_pin)) }
            message?.let { Text(it, color = Mf.textSecondary, modifier = Modifier.padding(top = 6.dp)) }

            SectionTitle(stringResource(R.string.auto_lock))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 30, 60, 300).forEach { s ->
                    FilterChip(
                        selected = timeout == s,
                        onClick = { timeout = s; vm.prefs.lockTimeoutSec = s },
                        label = { Text(if (s == 0) stringResource(R.string.immediately) else stringResource(R.string.seconds_n, s)) },
                    )
                }
            }
            SwitchRow(stringResource(R.string.lock_screen_off), null, screenOff) { screenOff = it; vm.prefs.lockOnScreenOff = it }
            Text(stringResource(R.string.no_wipe_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
            Button(onClick = { session.lock() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.lock_now)) }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (changePin) ChangePinDialog(session, onDone = { message = it; changePin = false }, onDismiss = { changePin = false })
}

@Composable
private fun ChangePinDialog(session: SessionManager, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val wrong = stringResource(R.string.pin_wrong)
    val mismatch = stringResource(R.string.pin_mismatch)
    val wait = stringResource(R.string.too_many_attempts)
    val changed = stringResource(R.string.pin_changed)
    val failed = stringResource(R.string.err_generic)

    @Composable
    fun pinField(label: String, value: String, set: (String) -> Unit) = OutlinedTextField(
        value = value, onValueChange = { v -> set(v.filter(Char::isDigit).take(PIN_LENGTH)) }, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.change_pin)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pinField(stringResource(R.string.current_pin), current) { current = it }
                pinField(stringResource(R.string.new_pin), next) { next = it }
                pinField(stringResource(R.string.setup_confirm_pin), confirm) { confirm = it }
                error?.let { Text(it, color = Mf.negative) }
                if (busy) Text(stringResource(R.string.setup_securing), color = Mf.textSecondary)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && current.length == PIN_LENGTH && next.length == PIN_LENGTH && confirm.length == PIN_LENGTH, onClick = {
                if (next != confirm) { error = mismatch; return@TextButton }
                if (session.throttle.waitMs() > 0) { error = wait; return@TextButton }
                busy = true
                error = null
                scope.launch {
                    val result = withContext(Dispatchers.Default) {
                        session.throttle.beginAttempt()
                        val cur = current.toByteArray()
                        val dek = session.vault.unlockWithPin(cur)
                        cur.fill(0)
                        if (dek == null) {
                            session.throttle.failed()
                            return@withContext 1
                        }
                        dek.fill(0)
                        session.throttle.success()
                        val np = next.toByteArray()
                        try {
                            session.withDek { k -> session.vault.changePin(k, np) }
                            0
                        } catch (_: Exception) {
                            2
                        } finally {
                            np.fill(0)
                        }
                    }
                    busy = false
                    when (result) {
                        0 -> onDone(changed)
                        1 -> error = wrong
                        else -> error = failed
                    }
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun BackupScreen(vm: MainViewModel, nav: NavHostController) {
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.backup), { nav.popBackStack() })
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MfCard {
                Text(stringResource(R.string.backup_pending_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.backup_pending_body), color = Mf.textSecondary)
            }
        }
    }
}
