package com.spgrvl.kissos.reports

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.components.SwitchChoice
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetText
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle

/** Picks what the report shows; at least one of them. */
@Composable
internal fun TypesDialog(filter: ReportFilter, onDismiss: () -> Unit, onDone: (ReportFilter) -> Unit) {
    var types by remember { mutableStateOf(filter.types) }
    var countTransfers by remember { mutableStateOf(filter.countTransfers) }
    val hasTransfers = TransactionType.TRANSFER in types
    SheetWindow(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.report_what_question))
        Column {
            ReportTypes.forEach { (type, name) ->
                SwitchChoice(
                    icon = iconOf(type),
                    text = stringResource(name),
                    checked = type in types,
                    onCheckedChange = { types = if (it) types + type else types - type },
                    detail = stringResource(R.string.type_transfer_detail).takeIf { type == TransactionType.TRANSFER },
                    isLast = type == ReportTypes.last().first && !hasTransfers,
                )
            }
            if (hasTransfers) {
                SwitchChoice(
                    icon = R.drawable.ic_plus_line,
                    text = stringResource(R.string.report_transfers_in_totals),
                    checked = countTransfers,
                    onCheckedChange = { countTransfers = it },
                    detail = stringResource(R.string.report_transfers_in_totals_detail),
                    isLast = true,
                )
            }
        }
        PrimaryButton(
            text = stringResource(R.string.ok),
            enabled = types.isNotEmpty(),
            onClick = { onDone(filter.copy(types = types, countTransfers = countTransfers && hasTransfers)) },
        )
    }
}

@DrawableRes
private fun iconOf(type: TransactionType): Int = when (type) {
    TransactionType.EXPENSE -> R.drawable.ic_expense
    TransactionType.INCOME -> R.drawable.ic_income
    TransactionType.TRANSFER -> R.drawable.ic_transfer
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
    SheetWindow(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.report_how_much))
        SheetText(stringResource(R.string.report_how_much_hint))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField(R.string.report_from_amount, min, currency, Modifier.weight(1f)) { min = it }
            AmountField(R.string.report_to_amount, max, currency, Modifier.weight(1f)) { max = it }
        }
        PrimaryButton(
            text = stringResource(R.string.ok),
            onClick = {
                // In the other order they mean the same
                val limits = listOf(min.toAmount(), max.toAmount())
                val (from, to) = if (null in limits) limits else limits.filterNotNull().sorted()
                onDone(filter.copy(minAmount = from, maxAmount = to))
            },
        )
    }
}

@Composable
private fun AmountField(
    @StringRes label: Int,
    value: String,
    currency: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        suffix = { Text(CurrencyDisplay.symbol(currency)) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

private fun Double?.typed(): String = this?.toBigDecimal()?.stripTrailingZeros()?.toPlainString().orEmpty()

private fun String.toAmount(): Double? = replace(',', '.').trim().toDoubleOrNull()?.takeIf { it > 0 }
