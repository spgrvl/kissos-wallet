package com.spgrvl.kissos.importdata.csv

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

private val Multipliers = listOf(0.0001, 0.001, 0.01, 0.1, 1.0, 10.0, 100.0, 1_000.0, 10_000.0)

/** A column that doesn't have to be in the file. */
private class OptionalField(
    @DrawableRes val icon: Int,
    @StringRes val name: Int,
    val get: (CsvFields) -> Int?,
    val set: (CsvFields, Int?) -> CsvFields,
)

private val Main = listOf(
    OptionalField(R.drawable.ic_custom_category_s, R.string.category, { it.category }) { f, c -> f.copy(category = c) },
    OptionalField(R.drawable.ic_vue_messages_edit, R.string.transaction_name, { it.title }) { f, c ->
        f.copy(title = c)
    },
)

private val More = listOf(
    OptionalField(R.drawable.ic_vue_edu_note, R.string.note, { it.description }) { f, c -> f.copy(description = c) },
    OptionalField(R.drawable.ic_vue_money_coins, R.string.csv_account_currency, { it.accountCurrency }) { f, c ->
        f.copy(accountCurrency = c)
    },
    OptionalField(R.drawable.ic_vue_money_transfer, R.string.csv_to_account, { it.toAccount }) { f, c ->
        f.copy(toAccount = c)
    },
    OptionalField(R.drawable.ic_vue_money_coins, R.string.csv_to_account_currency, { it.toAccountCurrency }) { f, c ->
        f.copy(toAccountCurrency = c)
    },
    OptionalField(R.drawable.ic_vue_money_coins, R.string.csv_to_amount, { it.toAmount }) { f, c ->
        f.copy(toAmount = c)
    },
)

private enum class Multiplied { Amount, ToAmount }

@Composable
internal fun OptionalPage(state: CSVState, onEvent: (CSVEvent) -> Unit) {
    val fields = state.fields
    var open by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf<OptionalField?>(null) }
    var multiplying by remember { mutableStateOf<Multiplied?>(null) }
    QuestionPage(
        title = R.string.csv_question_optional,
        text = R.string.csv_question_optional_description,
        state = state,
        onNext = { onEvent(CSVEvent.Next) },
        button = R.string.csv_import,
    ) {
        items(Main) { FieldRow(field = it, state = state, onClick = { picking = it }) }
        if (open) {
            item { MenuSection(stringResource(R.string.csv_more)) }
            items(More) { FieldRow(field = it, state = state, onClick = { picking = it }) }
            item { MultiplierRow(R.string.csv_multiply, fields.amountMultiplier) { multiplying = Multiplied.Amount } }
            if (fields.toAmount != null) {
                item {
                    MultiplierRow(R.string.csv_multiply_to_amount, fields.toAmountMultiplier) {
                        multiplying = Multiplied.ToAmount
                    }
                }
            }
        } else {
            item {
                DetailRow(
                    icon = R.drawable.ic_vue_edu_note,
                    label = stringResource(R.string.csv_more),
                    value = stringResource(R.string.csv_more_description),
                    onClick = { open = true },
                    modifier = Modifier.testTag("csv_more"),
                )
            }
        }
    }
    picking?.let { field ->
        ChoiceDialog(
            title = stringResource(field.name),
            options = (listOf(null) + state.columns).toImmutableList(),
            selected = state.columns.find { it.index == field.get(fields) },
            name = { it?.name ?: stringResource(R.string.csv_no_column) },
            onDismiss = { picking = null },
            onPick = {
                onEvent(CSVEvent.SetFields(field.set(fields, it?.index)))
                picking = null
            },
        )
    }
    multiplying?.let { which ->
        val isAmount = which == Multiplied.Amount
        ChoiceDialog(
            title = stringResource(if (isAmount) R.string.csv_multiply else R.string.csv_multiply_to_amount),
            options = Multipliers.toImmutableList(),
            selected = if (isAmount) fields.amountMultiplier else fields.toAmountMultiplier,
            name = { multiplierText(it) },
            onDismiss = { multiplying = null },
            onPick = {
                val changed = if (isAmount) fields.copy(amountMultiplier = it) else fields.copy(toAmountMultiplier = it)
                onEvent(CSVEvent.SetFields(changed))
                multiplying = null
            },
        )
    }
}

@Composable
private fun FieldRow(field: OptionalField, state: CSVState, onClick: () -> Unit) {
    val column = state.columns.find { it.index == field.get(state.fields) }
    DetailRow(
        icon = field.icon,
        label = stringResource(field.name),
        value = column?.let { stringResource(R.string.csv_for_example, it.name, it.samples.substringBefore(", ")) },
        empty = stringResource(R.string.csv_pick_column),
        onClick = onClick,
    )
}

@Composable
private fun MultiplierRow(@StringRes label: Int, multiplier: Double, onClick: () -> Unit) {
    DetailRow(
        icon = R.drawable.ic_vue_edu_calculator,
        label = stringResource(label),
        value = multiplierText(multiplier),
        onClick = onClick,
    )
}

@Composable
private fun multiplierText(multiplier: Double): String {
    val number = if (multiplier < 1) 1 / multiplier else multiplier
    val text = number.roundToInt().toString()
    return when {
        multiplier == 1.0 -> stringResource(R.string.csv_multiply_none)
        multiplier < 1 -> "÷ $text"
        else -> "× $text"
    }
}
