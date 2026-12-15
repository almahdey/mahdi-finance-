package com.mahdi.finance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mahdi.finance.R
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.glass
import com.mahdi.finance.ui.theme.AmountStyle
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun isArabic(): Boolean = Fmt.arabicLayout

/** Page header for secondary screens: no bar, the title on the page itself, a round back control. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MfTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = MfType.heading, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back")) { Icon(Ic.ChevronBack, stringResource(R.string.back), tint = Mf.textSecondary) }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Mf.bg,
            titleContentColor = Mf.textPrimary,
            actionIconContentColor = Mf.textSecondary,
        ),
    )
}

/** A glass panel: the one grouped surface of the design system. */
@Composable
fun MfCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().glass(shape, 0.8f).clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun Label(text: String, color: Color = Mf.textSecondary) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MfType.bodyStrong, color = Mf.textSecondary, modifier = modifier.padding(top = 16.dp, bottom = 6.dp))
}

/** Signed amount with colour + sign (never colour alone). */
@Composable
fun Amount(minor: Long, unit: CurrencyUnit, masked: Boolean, modifier: Modifier = Modifier, signed: Boolean = false, big: Boolean = false, color: Color? = null) {
    val c = color ?: when {
        !signed -> Mf.textPrimary
        minor > 0 -> Mf.positive
        minor < 0 -> Mf.negative
        else -> Mf.textPrimary
    }
    Text(
        Fmt.money(minor, unit, masked, signed),
        style = if (big) MaterialTheme.typography.displaySmall else AmountStyle.merge(MaterialTheme.typography.bodyLarge),
        color = c,
        modifier = modifier,
        maxLines = 1,
    )
}

@Composable
fun EmptyState(text: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Ic.SparkleFill, null, tint = Mf.textTertiary, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(8.dp))
        Text(text, color = Mf.textSecondary)
    }
}

@Composable
fun KeyValue(key: String, value: String, valueColor: Color = Mf.textPrimary) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, color = Mf.textSecondary, modifier = Modifier.weight(1f))
        Text(value, color = valueColor, style = AmountStyle.merge(MaterialTheme.typography.bodyMedium))
    }
}

/** Amount input with exact R-9 validation for the currency's recording unit. */
@Composable
fun AmountField(label: String, text: String, onText: (String) -> Unit, unit: CurrencyUnit, modifier: Modifier = Modifier, required: Boolean = true) {
    val parsed = Fmt.parse(text, unit)
    val err = when (parsed) {
        is Fmt.Parsed.Err -> errorText(parsed.code)
        Fmt.Parsed.Empty -> null
        is Fmt.Parsed.Ok -> if (parsed.minor <= 0 && required) stringResource(R.string.err_positive) else null
    }
    OutlinedTextField(
        value = text,
        onValueChange = onText,
        label = { Text("$label (${unit.code})") },
        isError = err != null,
        supportingText = { if (err != null) Text(err) else if (unit.exponent == 0) Text(stringResource(R.string.whole_units_hint, unit.code)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun TextInput(label: String, text: String, onText: (String) -> Unit, modifier: Modifier = Modifier, keyboard: KeyboardType = KeyboardType.Text, supporting: String? = null) {
    OutlinedTextField(
        value = text, onValueChange = onText, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        supportingText = supporting?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth(),
    )
}

/** Picker as a read-only field opening a dialog list (works the same in RTL and LTR). */
@Composable
fun <T> Picker(label: String, items: List<T>, selected: T?, text: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier, sub: ((T) -> String)? = null) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected?.let(text) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(label) },
            text = {
                if (items.isEmpty()) {
                    Text(stringResource(R.string.nothing_to_pick))
                } else {
                    LazyColumn {
                        items(items) { item ->
                            Column(Modifier.fillMaxWidth().clickable { onSelect(item); open = false }.padding(vertical = 12.dp)) {
                                Text(text(item))
                                sub?.invoke(item)?.let { Text(it, color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
                            }
                            HorizontalDivider(color = Mf.outline)
                        }
                    }
                }
            },
        )
    }
}

@Composable
fun AccountPicker(label: String, ui: LedgerUi, items: List<AccountEntity>, selectedId: Long?, onSelect: (Long) -> Unit, masked: Boolean = false) {
    val ar = isArabic()
    Picker(
        label, items, items.firstOrNull { it.id == selectedId }, { ui.name(it, ar) }, { onSelect(it.id) },
        sub = if (items.firstOrNull()?.type in setOf("ASSET", "LIABILITY")) {
            { a -> Fmt.money(ui.balance(a.id).amountMinor, ui.ccy(a), masked) }
        } else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: String, onDate: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = Fmt.digits(date), onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { Icon(Ic.Calendar, null) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        )
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        val initial = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now())
        val state = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    open = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Localized message for engine/validation error codes. */
@Composable
fun errorText(code: String): String = stringResource(
    when (code) {
        "PRECISION" -> R.string.err_precision
        "FORMAT" -> R.string.err_format
        "OVERFLOW" -> R.string.err_overflow
        "NON_POSITIVE", "NON_POSITIVE_AMOUNT" -> R.string.err_positive
        "SCALE", "SIZE" -> R.string.err_rate
        "MISSING_RATE" -> R.string.err_missing_rate
        "SAME_ACCOUNT" -> R.string.err_same_account
        "ACCOUNT_CURRENCY_MISMATCH" -> R.string.err_currency_mismatch
        "POSSIBLE_DOUBLE_RECOGNITION" -> R.string.err_double
        "OVERPAYMENT_UNCLASSIFIED" -> R.string.err_overpayment
        "INSUFFICIENT_QUANTITY" -> R.string.err_quantity
        "OVER_ALLOCATED" -> R.string.err_over_allocated
        "KIND_NOT_ALLOWED" -> R.string.err_not_allowed
        "UNBALANCED", "UNBALANCED_CURRENCY", "LEDGER_UNBALANCED" -> R.string.err_unbalanced
        "REQUIRED" -> R.string.err_required
        else -> R.string.err_generic
    },
)
