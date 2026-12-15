package com.mahdi.finance.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.BuildConfig
import com.mahdi.finance.R
import com.mahdi.finance.backup.BackupError
import com.mahdi.finance.backup.BackupException
import com.mahdi.finance.backup.Passphrase
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.data.backup.KdfSeries
import com.mahdi.finance.data.backup.RestoreCase
import com.mahdi.finance.data.backup.RestoreFailed
import com.mahdi.finance.data.backup.StagedRestore
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.ConfirmDialog
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.theme.Mf
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Maps a backup failure to a message; every failure path leaves the live data untouched. */
@Composable
private fun backupError(t: Throwable): String = stringResource(
    when (t) {
        is BackupException -> when (t.error) {
            BackupError.NOT_MFBK -> R.string.bk_err_not_backup
            BackupError.UNSUPPORTED_VERSION -> R.string.bk_err_newer
            BackupError.WRONG_PASSPHRASE -> R.string.bk_err_passphrase
            else -> R.string.bk_err_damaged
        }
        is RestoreFailed -> when (t.reason) {
            "CONFIRM_MISMATCH" -> R.string.bk_err_confirm
            "WEAK_PASSPHRASE" -> R.string.bk_err_weak
            "WRITE" -> R.string.bk_err_write
            "READ" -> R.string.bk_err_read
            "SCHEMA" -> R.string.bk_err_newer
            else -> R.string.bk_err_checks
        }
        is OutOfMemoryError -> R.string.bk_err_memory
        else -> R.string.bk_err_generic
    },
)

@Composable
fun BackupScreen(vm: MainViewModel, nav: NavHostController) {
    val svc = vm.backup
    val ctx = LocalContext.current
    val restoredText = stringResource(R.string.bk_restore_done)
    val savedText = stringResource(R.string.bk_passphrase_saved)
    val scope = rememberCoroutineScope()
    val hide by vm.prefs.hideBalances.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var hasPass by remember { mutableStateOf<Boolean?>(null) }
    var kind by remember { mutableStateOf<String?>(null) }
    var lastExport by remember { mutableStateOf<String?>(null) }
    var undoAvailable by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf<Int?>(null) }
    var failure by remember { mutableStateOf<Throwable?>(null) }
    var done by remember { mutableStateOf<String?>(null) }
    var setup by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var staged by remember { mutableStateOf<StagedRestore?>(null) }
    var confirmUndo by remember { mutableStateOf(false) }
    var benchRun by remember { mutableIntStateOf(0) }
    var bench by remember { mutableStateOf<Pair<KdfSeries, KdfSeries>?>(null) }

    LaunchedEffect(refresh) {
        vm.read {
            hasPass = svc.hasPassphrase()
            kind = svc.passphraseKind()
            lastExport = svc.lastExport()
        }
        undoAvailable = svc.hasUndoSnapshot()
    }

    fun launchTask(label: Int, block: suspend () -> Unit) {
        failure = null
        done = null
        working = label
        scope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (t: Throwable) {
                failure = t
            } finally {
                working = null
                refresh++
            }
        }
    }

    val doneText = stringResource(R.string.bk_export_done)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        vm.releasePickerHold()
        if (uri != null) {
            launchTask(R.string.bk_working_export) {
                val r = svc.export(uri, BuildConfig.VERSION_NAME)
                done = doneText.format(Fmt.digits("%.1f".format(java.util.Locale.ROOT, r.bytes / 1_048_576.0)), r.sha256.take(16))
            }
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.releasePickerHold()
        if (uri != null) restoreUri = uri
    }

    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.backup), { nav.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            working?.let {
                MfCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.padding(end = 12.dp), color = Mf.gold)
                        Text(stringResource(it))
                    }
                }
            }
            failure?.let { MfCard { Text(backupError(it), color = Mf.negative) } }
            done?.let { MfCard { Text(it, color = Mf.positive) } }

            val st = staged
            if (st != null) {
                RestorePreview(st, hide, busy = working != null, onCancel = {
                    svc.discard()
                    staged = null
                }) {
                    launchTask(R.string.bk_working_restore) {
                        // The swap reopens the database and rebuilds this screen; finish regardless.
                        withContext(NonCancellable) {
                            svc.commit(st) { vm.prefs.book = it }
                            Toast.makeText(ctx, restoredText, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                MfCard {
                    Text(stringResource(R.string.bk_passphrase), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    when (hasPass) {
                        null -> Unit
                        false -> Text(stringResource(R.string.bk_passphrase_none), color = Mf.textSecondary)
                        true -> Text(
                            stringResource(if (kind == "custom") R.string.bk_passphrase_custom else R.string.bk_passphrase_generated),
                            color = Mf.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(enabled = working == null && hasPass != null, onClick = { setup = true }) {
                        Text(stringResource(if (hasPass == true) R.string.bk_passphrase_change else R.string.bk_passphrase_setup))
                    }
                }

                MfCard {
                    Text(stringResource(R.string.bk_export), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.bk_export_body), color = Mf.textSecondary)
                    lastExport?.let { KeyValue(stringResource(R.string.bk_last_export), it.take(16).replace('T', ' ')) }
                    Spacer(Modifier.height(8.dp))
                    Button(enabled = working == null && hasPass == true, onClick = {
                        vm.holdLockForPicker()
                        exportLauncher.launch("mahdi-finance-${LocalDate.now()}.mfbk")
                    }) { Text(stringResource(R.string.bk_export_button)) }
                }

                MfCard {
                    Text(stringResource(R.string.bk_restore), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.bk_restore_body), color = Mf.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(enabled = working == null, onClick = {
                        vm.holdLockForPicker()
                        openLauncher.launch(arrayOf("*/*"))
                    }) { Text(stringResource(R.string.bk_restore_button)) }
                }

                MfCard {
                    Text(stringResource(R.string.bk_bench_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.bk_bench_body), color = Mf.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    if (working == R.string.bk_working_bench) {
                        Text(stringResource(R.string.bk_bench_progress, Fmt.digits(benchRun.toString()), Fmt.digits("20")))
                    }
                    bench?.let { (native, fallback) ->
                        val lines = listOf(
                            seriesLine(native, R.string.bk_bench_native, R.string.bk_bench_native_failed),
                            seriesLine(fallback, R.string.bk_bench_fallback, R.string.bk_bench_fallback_failed),
                        )
                        lines.forEach { Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
                        val copiedText = stringResource(R.string.bk_bench_copied)
                        TextButton(onClick = {
                            val report = buildString {
                                appendLine("MAHDI FINANCE ${BuildConfig.VERSION_NAME} KDF benchmark (Argon2id 256 MiB, t=4, p=1)")
                                appendLine("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android API ${android.os.Build.VERSION.SDK_INT}")
                                appendLine("native ms: ${native.millis.joinToString(" ")} | median ${native.median} | p90 ${native.p90}${native.error?.let { " | $it" } ?: ""}")
                                append("bouncycastle ms: ${fallback.millis.joinToString(" ")} | median ${fallback.median} | p90 ${fallback.p90}${fallback.error?.let { " | $it" } ?: ""}")
                            }
                            ctx.getSystemService(android.content.ClipboardManager::class.java)
                                ?.setPrimaryClip(android.content.ClipData.newPlainText("benchmark", report))
                            Toast.makeText(ctx, copiedText, Toast.LENGTH_SHORT).show()
                        }) { Text(stringResource(R.string.bk_bench_copy)) }
                    }
                    OutlinedButton(enabled = working == null, onClick = {
                        bench = null
                        benchRun = 0
                        launchTask(R.string.bk_working_bench) {
                            bench = svc.benchmarkKdf(10) { n -> scope.launch { benchRun = n } }
                        }
                    }) { Text(stringResource(R.string.bk_bench_button)) }
                }

                Text(stringResource(R.string.bk_wordlist_credit), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.bk_common_credit), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)

                if (undoAvailable) {
                    MfCard {
                        Text(stringResource(R.string.bk_undo_title), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.bk_undo_body), color = Mf.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(enabled = working == null, onClick = { confirmUndo = true }) { Text(stringResource(R.string.bk_undo_button)) }
                            TextButton(enabled = working == null, onClick = {
                                svc.deleteUndoSnapshot()
                                refresh++
                            }) { Text(stringResource(R.string.bk_undo_delete)) }
                        }
                    }
                }
            }
        }
    }

    if (setup) {
        PassphraseSetupDialog(busy = working != null, onDismiss = { setup = false }) { pass, confirm, generated ->
            launchTask(R.string.bk_working_passphrase) {
                svc.setPassphrase(pass, confirm, generated)
                setup = false
                done = savedText
            }
        }
    }

    restoreUri?.let { uri ->
        PassphraseEntryDialog(busy = working != null, onDismiss = { restoreUri = null }) { pass ->
            restoreUri = null
            launchTask(R.string.bk_working_check) { staged = svc.stage(uri, pass) }
        }
    }

    if (confirmUndo) {
        val undoneText = stringResource(R.string.bk_undo_done)
        ConfirmDialog(
            stringResource(R.string.bk_undo_title),
            stringResource(R.string.bk_undo_confirm),
            stringResource(R.string.bk_undo_button),
            onConfirm = {
                confirmUndo = false
                launchTask(R.string.bk_working_restore) {
                    withContext(NonCancellable) {
                        svc.undoRestore { vm.prefs.book = it }
                        Toast.makeText(ctx, undoneText, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = { confirmUndo = false },
        )
    }
}

@Composable
private fun seriesLine(s: KdfSeries, ok: Int, failed: Int): String =
    if (s.error == null && s.median != null) {
        stringResource(ok, Fmt.digits(s.median.toString()), Fmt.digits(s.p90.toString()), Fmt.digits(s.millis.size.toString()))
    } else {
        stringResource(failed, s.error ?: "-")
    }

@Composable
private fun RestorePreview(st: StagedRestore, hide: Boolean, busy: Boolean, onCancel: () -> Unit, onRestore: () -> Unit) {
    val s = st.manifest.summary
    val unit = runCatching { CurrencyUnit.of(s.baseCurrency) }.getOrDefault(CurrencyUnit.IQD)
    val typed = st.case == RestoreCase.C2_LOCAL_NEWER || st.case == RestoreCase.C4_OTHER_BOOK
    val word = stringResource(R.string.bk_type_word)
    var typedText by remember { mutableStateOf("") }
    MfCard {
        Text(stringResource(R.string.bk_preview_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        KeyValue(stringResource(R.string.bk_created), st.createdAt.take(16).replace('T', ' '))
        KeyValue(stringResource(R.string.bk_app_version), st.appVersion)
        s.deviceModel?.let { KeyValue(stringResource(R.string.bk_device), it) }
        KeyValue(stringResource(R.string.bk_entries), Fmt.digits((s.counts["journal_entry"] ?: 0).toString()))
        KeyValue(stringResource(R.string.bk_transactions), Fmt.digits((s.counts["txn"] ?: 0).toString()))
        KeyValue(stringResource(R.string.bk_accounts), Fmt.digits((s.counts["account"] ?: 0).toString()))
        if (s.firstEntryDate != null) KeyValue(stringResource(R.string.bk_range), "${s.firstEntryDate} — ${s.lastEntryDate}")
        KeyValue(stringResource(R.string.bk_net_worth), Fmt.money(s.netWorthBookMinor, unit, masked = hide))
    }
    MfCard {
        val (msg, color) = when (st.case) {
            RestoreCase.C0_EMPTY -> R.string.bk_case_c0 to Mf.textSecondary
            RestoreCase.C1_IDENTICAL -> R.string.bk_case_c1 to Mf.textSecondary
            RestoreCase.C2_LOCAL_NEWER -> R.string.bk_case_c2 to Mf.negative
            RestoreCase.C3_ARCHIVE_NEWER -> R.string.bk_case_c3 to Mf.textSecondary
            RestoreCase.C4_OTHER_BOOK -> R.string.bk_case_c4 to Mf.negative
        }
        Text(stringResource(msg), color = color)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.bk_snapshot_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
        if (typed) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                typedText,
                { typedText = it },
                label = { Text(stringResource(R.string.bk_type_to_confirm, word)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !busy, onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Button(
                enabled = !busy && st.case != RestoreCase.C1_IDENTICAL && (!typed || typedText.trim().equals(word, ignoreCase = true)),
                onClick = onRestore,
            ) { Text(stringResource(R.string.bk_restore_now)) }
        }
    }
}

@Composable
private fun PassphraseSetupDialog(busy: Boolean, onDismiss: () -> Unit, onSave: (String, String, Boolean) -> Unit) {
    var generated by remember { mutableStateOf(true) }
    var words by remember { mutableStateOf(BackupService.generate()) }
    var custom by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var acknowledged by remember { mutableStateOf(false) }
    val issue = if (generated) null else Passphrase.checkCustom(custom)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.bk_passphrase_setup)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = generated, onClick = { generated = true; confirm = "" }, label = { Text(stringResource(R.string.bk_generated)) })
                    FilterChip(selected = !generated, onClick = { generated = false; confirm = "" }, label = { Text(stringResource(R.string.bk_custom)) })
                }
                if (generated) {
                    MfCard {
                        words.forEachIndexed { i, w ->
                            Text("${i + 1}. $w", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium, color = Mf.gold)
                        }
                    }
                    TextButton(enabled = !busy, onClick = { words = BackupService.generate(); confirm = "" }) { Text(stringResource(R.string.bk_regenerate)) }
                    Text(stringResource(R.string.bk_write_down), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                } else {
                    OutlinedTextField(custom, { custom = it }, label = { Text(stringResource(R.string.bk_passphrase)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    when (issue) {
                        Passphrase.Issue.TOO_SHORT -> Text(stringResource(R.string.bk_custom_short), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                        Passphrase.Issue.LOW_VARIETY -> Text(stringResource(R.string.bk_custom_variety), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                        Passphrase.Issue.DIGITS_ONLY -> Text(stringResource(R.string.bk_custom_digits), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                        Passphrase.Issue.PATTERN -> Text(stringResource(R.string.bk_custom_pattern), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                        Passphrase.Issue.COMMON -> Text(stringResource(R.string.bk_custom_common), color = Mf.negative, style = MaterialTheme.typography.bodySmall)
                        null -> Unit
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(acknowledged, { acknowledged = it })
                        Text(stringResource(R.string.bk_custom_ack), style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(
                    confirm,
                    { confirm = it },
                    label = { Text(stringResource(R.string.bk_confirm_passphrase)) },
                    visualTransformation = if (generated) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.bk_old_archives_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && confirm.isNotBlank() && (generated || (issue == null && acknowledged)),
                onClick = { onSave(if (generated) words.joinToString(" ") else custom, confirm, generated) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PassphraseEntryDialog(busy: Boolean, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.bk_restore)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.bk_enter_passphrase), color = Mf.textSecondary)
                OutlinedTextField(pass, { pass = it }, label = { Text(stringResource(R.string.bk_passphrase)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(enabled = !busy && pass.isNotBlank(), onClick = { onOpen(pass) }) { Text(stringResource(R.string.bk_open)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
