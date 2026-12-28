package com.spgrvl.kissos.planned.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

private const val MaxDigits = 3

/** How often it's paid; null [every] is for "once". */
data class Repeat(val every: Int?, val type: IntervalType)

private val usual = listOf(
    Repeat(1, IntervalType.MONTH),
    Repeat(1, IntervalType.WEEK),
    Repeat(1, IntervalType.YEAR),
    Repeat(null, IntervalType.MONTH),
)

/** "Every month", "Every 15 days" or "Once". */
@Composable
internal fun repeatText(repeat: Repeat): String = when {
    repeat.every == null -> stringResource(R.string.one_time)
    repeat.every == 1 -> stringResource(
        when (repeat.type) {
            IntervalType.DAY -> R.string.every_day
            IntervalType.WEEK -> R.string.every_week
            IntervalType.MONTH -> R.string.every_month
            IntervalType.YEAR -> R.string.every_year
        }
    )

    else -> stringResource(
        when (repeat.type) {
            IntervalType.DAY -> R.string.every_n_days
            IntervalType.WEEK -> R.string.every_n_weeks
            IntervalType.MONTH -> R.string.every_n_months
            IntervalType.YEAR -> R.string.every_n_years
        },
        repeat.every,
    )
}

@Composable
internal fun RepeatDialog(
    selected: Repeat,
    onDismiss: () -> Unit,
    onOther: () -> Unit,
    onPick: (Repeat) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.how_often)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                usual.forEach { repeat ->
                    Choice(text = repeatText(repeat), isSelected = repeat == selected, onClick = { onPick(repeat) })
                }
                val isOther = selected !in usual
                Choice(
                    text = stringResource(R.string.another_interval),
                    isSelected = isOther,
                    onClick = onOther,
                    description = if (isOther) repeatText(selected) else stringResource(R.string.another_interval_hint),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

/** Any other interval: a number of days, weeks, months or years. */
@Composable
internal fun OtherRepeatDialog(selected: Repeat, onDismiss: () -> Unit, onPick: (Repeat) -> Unit) {
    var number by remember { mutableStateOf((selected.every?.takeIf { it > 1 } ?: 2).toString()) }
    var type by remember { mutableStateOf(selected.type) }
    val every = number.toIntOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(every?.let { repeatText(Repeat(it, type)) } ?: stringResource(R.string.how_often)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth().testTag("interval_number"),
                    value = number,
                    singleLine = true,
                    label = { Text(stringResource(R.string.every_how_many)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    onValueChange = { typed ->
                        if (typed.length <= MaxDigits && typed.all { it.isDigit() }) number = typed
                    },
                )
                Column(Modifier.selectableGroup()) {
                    IntervalType.entries.forEach {
                        Choice(
                            text = stringResource(
                                when (it) {
                                    IntervalType.DAY -> R.string.days
                                    IntervalType.WEEK -> R.string.weeks
                                    IntervalType.MONTH -> R.string.months
                                    IntervalType.YEAR -> R.string.years
                                }
                            ),
                            isSelected = it == type,
                            onClick = { type = it },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = every != null, onClick = { every?.let { onPick(Repeat(it, type)) } }) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun Choice(text: String, isSelected: Boolean, onClick: () -> Unit, description: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column {
            Text(text)
            if (description != null) {
                Text(
                    text = description,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
        }
    }
}
