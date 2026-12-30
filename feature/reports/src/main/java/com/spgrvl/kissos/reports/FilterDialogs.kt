package com.spgrvl.kissos.reports

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R

/** Picks what the report shows; at least one of them. */
@Composable
internal fun TypesDialog(filter: ReportFilter, onDismiss: () -> Unit, onDone: (ReportFilter) -> Unit) {
    var types by remember { mutableStateOf(filter.types) }
    var countTransfers by remember { mutableStateOf(filter.countTransfers) }
    val hasTransfers = TransactionType.TRANSFER in types
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_what)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ReportTypes.forEach { (type, name) ->
                    CheckLine(
                        text = stringResource(name),
                        checked = type in types,
                        onCheckedChange = { types = if (it) types + type else types - type },
                    )
                }
                if (hasTransfers) {
                    CheckLine(
                        text = stringResource(R.string.report_count_transfers),
                        checked = countTransfers,
                        onCheckedChange = { countTransfers = it },
                        modifier = Modifier.padding(start = 24.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = types.isNotEmpty(),
                onClick = { onDone(filter.copy(types = types, countTransfers = countTransfers && hasTransfers)) },
            ) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun CheckLine(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text)
    }
}

/** From how much to how much; an empty one is no limit. */
@Composable
internal fun AmountDialog(
    filter: ReportFilter,
    currency: String,
    onDismiss: () -> Unit,
    onDone: (ReportFilter) -> Unit,
) {
    var min by remember { mutableStateOf(filter.minAmount.typed()) }
    var max by remember { mutableStateOf(filter.maxAmount.typed()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.csv_amount)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AmountField(label = R.string.report_from_amount, value = min, currency = currency) { min = it }
                AmountField(label = R.string.report_to_amount, value = max, currency = currency) { max = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // In the other order they mean the same
                    val limits = listOf(min.toAmount(), max.toAmount())
                    val (from, to) = if (null in limits) limits else limits.filterNotNull().sorted()
                    onDone(filter.copy(minAmount = from, maxAmount = to))
                }
            ) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun AmountField(@StringRes label: Int, value: String, currency: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        suffix = { Text(CurrencyDisplay.symbol(currency)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

private fun Double?.typed(): String = this?.toBigDecimal()?.stripTrailingZeros()?.toPlainString().orEmpty()

private fun String.toAmount(): Double? = replace(',', '.').trim().toDoubleOrNull()?.takeIf { it > 0 }
