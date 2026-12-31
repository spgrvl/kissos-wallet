package com.spgrvl.kissos.planned.edit

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceLook
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetText
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid
import kotlinx.collections.immutable.toImmutableList

private const val MaxDigits = 3
private const val MaxEvery = 999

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
    isIncome: Boolean,
    onDismiss: () -> Unit,
    onOther: () -> Unit,
    onPick: (Repeat) -> Unit,
) {
    val isOther = selected !in usual
    ChoiceDialog(
        title = stringResource(if (isIncome) R.string.how_often_received else R.string.how_often_paid),
        // The last one is for any other interval
        options = (usual + null).toImmutableList(),
        selected = selected.takeUnless { isOther },
        name = { repeat -> repeat?.let { repeatText(it) } ?: stringResource(R.string.another_interval) },
        look = { repeat ->
            if (repeat == null) {
                ChoiceLook(
                    defaultIcon = R.drawable.ic_vue_messages_edit,
                    detail = if (isOther) repeatText(selected) else stringResource(R.string.another_interval_hint),
                )
            } else {
                ChoiceLook(defaultIcon = R.drawable.ic_vue_main_calendar)
            }
        },
        onDismiss = onDismiss,
        onPick = { repeat -> if (repeat == null) onOther() else onPick(repeat) },
    )
}

/** Any other interval: a number of days, weeks, months or years. */
@Composable
internal fun OtherRepeatDialog(
    selected: Repeat,
    isIncome: Boolean,
    onDismiss: () -> Unit,
    onPick: (Repeat) -> Unit,
) {
    var number by remember { mutableStateOf((selected.every?.takeIf { it > 1 } ?: 2).toString()) }
    var type by remember { mutableStateOf(selected.type) }
    val every = number.toIntOrNull()?.takeIf { it > 0 }
    SheetWindow(onDismiss = onDismiss) {
        SheetTitle(stringResource(R.string.every_how_much))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(
                icon = R.drawable.ic_minus,
                label = stringResource(R.string.fewer),
                enabled = every != null && every > 1,
                onClick = { number = ((every ?: 2) - 1).toString() },
            )
            BasicTextField(
                modifier = Modifier.weight(1f).testTag("interval_number"),
                value = number,
                singleLine = true,
                textStyle = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(UI.colors.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                onValueChange = { typed ->
                    if (typed.length <= MaxDigits && typed.all { it.isDigit() }) number = typed
                },
            )
            StepButton(
                icon = R.drawable.ic_plus_line,
                label = stringResource(R.string.more_of_it),
                enabled = (every ?: 0) < MaxEvery,
                onClick = { number = ((every ?: 0) + 1).toString() },
            )
        }
        TileGrid(columns = 2, tiles = IntervalType.entries, sides = 0.dp) { unit, tile ->
            UnitChip(unit = unit, isSelected = unit == type, onClick = { type = unit }, modifier = tile)
        }
        SheetText(
            text = every?.let {
                stringResource(
                    if (isIncome) R.string.will_receive else R.string.will_pay,
                    repeatText(Repeat(it, type)).replaceFirstChar { first -> first.lowercase() },
                )
            }.orEmpty(),
        )
        PrimaryButton(
            text = stringResource(R.string.ok),
            enabled = every != null,
            onClick = { every?.let { onPick(Repeat(it, type)) } },
        )
    }
}

@Composable
private fun StepButton(@DrawableRes icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.medium)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(28.dp),
            painter = painterResource(icon),
            contentDescription = label,
            tint = if (enabled) UI.colors.pureInverse else secondaryTextColor,
        )
    }
}

@Composable
private fun UnitChip(unit: IntervalType, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(25.dp)
    val color = if (isSelected) UI.colors.primary else UI.colors.pureInverse
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) UI.colors.primaryTint else UI.colors.medium)
            .thenIf(isSelected) { border(2.dp, color, shape) }
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(
                when (unit) {
                    IntervalType.DAY -> R.string.unit_days
                    IntervalType.WEEK -> R.string.unit_weeks
                    IntervalType.MONTH -> R.string.unit_months
                    IntervalType.YEAR -> R.string.unit_years
                }
            ),
            textAlign = TextAlign.Center,
            style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}
