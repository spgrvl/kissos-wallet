package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.time.writesDayBeforeMonth
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.model.FromToTimeRange
import com.spgrvl.kissos.legacy.data.model.LastNTimeRange
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.capitalizeLocal
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val MostN = 999
private const val ChipAlpha = 0.14f
private const val TypesInRow = 2
private val StartRange = LastNTimeRange(periodN = 3, periodType = IntervalType.MONTH)

/** The last days, weeks, months or years. */
@Composable
internal fun LastNPage(range: LastNTimeRange?, onBack: () -> Unit, onPick: (TimePeriod) -> Unit) {
    var last by remember(range) { mutableStateOf(range?.takeIf { it.periodN > 0 } ?: StartRange) }
    var typing by remember { mutableStateOf(false) }
    val types = IntervalType.entries
    PeriodPageLayout(
        title = stringResource(R.string.period_how_far_back),
        onBack = onBack,
        button = {
            OkButton(
                text = pluralStringResource(last.periodType.okText(), last.periodN, last.periodN),
                onClick = { onPick(TimePeriod(lastNRange = last)) },
            )
        },
    ) {
        HowMany(
            count = last.periodN,
            onChange = { last = last.copy(periodN = it.coerceIn(1, MostN)) },
            onType = { typing = true },
        )
        Tiles(
            texts = types.map { stringResource(it.nameText()).capitalizeLocal() },
            selected = types.indexOf(last.periodType),
            inRow = TypesInRow,
            onPick = { last = last.copy(periodType = types[it]) },
        )
        val from = with(LocalTimeConverter.current) {
            last.fromDate(LocalTimeProvider.current).toLocalDate()
        }
        PageText(
            text = stringResource(R.string.period_from_until_today, fullDate(from)),
            modifier = Modifier.padding(top = 8.dp),
            color = UI.colors.pureInverse,
        )
    }
    if (typing) {
        TextDialog(
            title = stringResource(R.string.period_how_far_back),
            text = last.periodN.toString(),
            isNumber = true,
            onDismiss = { typing = false },
            onDone = { typed ->
                typed.trim().toIntOrNull()?.let { last = last.copy(periodN = it.coerceIn(1, MostN)) }
                typing = false
            },
        )
    }
}

@Composable
private fun HowMany(count: Int, onChange: (Int) -> Unit, onType: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(sign = "\u2212", text = stringResource(R.string.period_less), onClick = { onChange(count - 1) })
        Text(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    onClickLabel = stringResource(R.string.period_type_number),
                    role = Role.Button,
                    onClick = onType,
                )
                .padding(vertical = 8.dp)
                .testTag("period_count"),
            text = count.toString(),
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
        )
        RoundButton(sign = "+", text = stringResource(R.string.period_more), onClick = { onChange(count + 1) })
    }
}

@Composable
private fun RoundButton(sign: String, text: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(UI.colors.primary.copy(alpha = ChipAlpha)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = sign, style = UI.typo.nH2.style(fontWeight = FontWeight.Bold))
        }
        Text(text = text, style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium))
    }
}

/** From one day to another, or without a limit on one of the two sides. */
@Composable
internal fun DatesPage(range: FromToTimeRange?, onBack: () -> Unit, onPick: (TimePeriod) -> Unit) {
    val converter = LocalTimeConverter.current
    val context = kissosWalletCtx()
    var from by remember(range) { mutableStateOf(with(converter) { range?.from?.toLocalDate() }) }
    var to by remember(range) { mutableStateOf(with(converter) { range?.to?.toLocalDate() }) }
    PeriodPageLayout(
        title = stringResource(R.string.period_which_days),
        onBack = onBack,
        button = {
            OkButton(
                text = okDatesText(from, to),
                enabled = from != null || to != null,
                onClick = {
                    val picked = with(converter) {
                        FromToTimeRange(
                            from = from?.atStartOfDay()?.toUTC(),
                            to = to?.plusDays(1)?.atStartOfDay()?.minusNanos(1)?.toUTC(),
                        )
                    }
                    onPick(TimePeriod(fromToRange = picked))
                },
            )
        },
    ) {
        PageText(stringResource(R.string.period_empty_side), Modifier.padding(bottom = 8.dp))
        DateRow(
            label = stringResource(R.string.from),
            date = from,
            onClick = { context.datePicker(maxDate = to, initialDate = from) { from = it } },
            onClear = { from = null },
        )
        DateRow(
            label = stringResource(R.string.range_to),
            date = to,
            onClick = { context.datePicker(minDate = from, initialDate = to) { to = it } },
            onClear = { to = null },
        )
    }
}

@Composable
private fun DateRow(label: String, date: LocalDate?, onClick: () -> Unit, onClear: () -> Unit) {
    // Beside a large date, there's no room for the button
    val clearBelow = LocalDensity.current.fontScale >= LargeText
    DetailRow(
        icon = R.drawable.ic_vue_main_calendar,
        label = label,
        value = date?.let { fullDate(it) },
        empty = stringResource(R.string.add_date),
        onClick = onClick,
        end = date?.takeUnless { clearBelow }?.let {
            {
                TextButton(onClick = onClear) { Text(stringResource(R.string.remove)) }
            }
        },
    )
    if (date != null && clearBelow) {
        QuietButton(text = stringResource(R.string.remove), onClick = onClear, color = UI.colors.primary)
    }
}

@Composable
private fun OkButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    MainButton(
        text = text,
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("period_ok"),
    )
}

@Composable
private fun okDatesText(from: LocalDate?, to: LocalDate?): String = when {
    from != null && from == to -> stringResource(R.string.period_ok_day, fullDate(from))
    from != null && to != null -> stringResource(R.string.period_ok_from_to, fullDate(from), fullDate(to))
    from != null -> stringResource(R.string.period_ok_from, fullDate(from))
    to != null -> stringResource(R.string.period_ok_to, fullDate(to))
    else -> stringResource(R.string.period_ok)
}

/** "10 Δεκεμβρίου", with the year when it isn't this one. */
@Composable
private fun fullDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val isThisYear = date.year == LocalTimeProvider.current.localDateNow().year
    val pattern = if (locale.writesDayBeforeMonth()) {
        if (isThisYear) "d MMMM" else "d MMMM yyyy"
    } else {
        if (isThisYear) "MMMM d" else "MMMM d, yyyy"
    }
    // The day and the month always in one line
    return DateTimeFormatter.ofPattern(pattern, locale).format(date).replaceFirst(" ", "\u00A0")
}

private fun IntervalType.nameText(): Int = when (this) {
    IntervalType.DAY -> R.string.days
    IntervalType.WEEK -> R.string.weeks
    IntervalType.MONTH -> R.string.months
    IntervalType.YEAR -> R.string.years
}

private fun IntervalType.okText(): Int = when (this) {
    IntervalType.DAY -> R.plurals.period_ok_days
    IntervalType.WEEK -> R.plurals.period_ok_weeks
    IntervalType.MONTH -> R.plurals.period_ok_months
    IntervalType.YEAR -> R.plurals.period_ok_years
}
