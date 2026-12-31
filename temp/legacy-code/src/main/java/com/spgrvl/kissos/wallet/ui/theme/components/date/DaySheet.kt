package com.spgrvl.kissos.wallet.ui.theme.components.date

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.SheetContent
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private const val Backwards = 180f
private const val NotAllowed = 0.35f
private const val MostWeeks = 6
private val DaySize = 44.dp

/** @param upcoming offers tomorrow, not yesterday */
@Immutable
internal class DayQuestion(
    val initial: LocalDate?,
    val min: LocalDate? = null,
    val max: LocalDate? = null,
    val upcoming: Boolean = false,
    val onPick: (LocalDate) -> Unit,
) {
    fun allows(day: LocalDate): Boolean = (min == null || day >= min) && (max == null || day <= max)
}

/** Which day: the nearest ones as buttons, and a calendar for the others. */
@Composable
internal fun DaySheet(
    question: DayQuestion,
    today: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        DayQuestionContent(question = question, today = today, onPick = onPick)
    }
}

@Composable
internal fun ColumnScope.DayQuestionContent(question: DayQuestion, today: LocalDate, onPick: (LocalDate) -> Unit) {
    var day by remember(question) { mutableStateOf(question.initial ?: today.takeIf(question::allows)) }
    var month by remember(question) {
        mutableStateOf(YearMonth.from(day ?: question.max ?: question.min ?: today))
    }
    val pick = { picked: LocalDate ->
        day = picked
        month = YearMonth.from(picked)
    }
    SheetTitle(stringResource(R.string.which_day))
    NearestDays(question = question, today = today, selected = day, onPick = pick)
    MonthRow(month = month, onChange = { month = it })
    Calendar(question = question, month = month, today = today, selected = day, onPick = pick)
    PrimaryButton(text = stringResource(R.string.ok), enabled = day != null, onClick = { day?.let(onPick) })
}

@Composable
private fun NearestDays(
    question: DayQuestion,
    today: LocalDate,
    selected: LocalDate?,
    onPick: (LocalDate) -> Unit,
) {
    val near: List<Pair<LocalDate, Int>> = if (question.upcoming) {
        listOf(
            today to R.string.today,
            today.plusDays(1) to R.string.tomorrow,
            today.plusDays(2) to R.string.day_after_tomorrow,
        )
    } else {
        listOf(
            today to R.string.today,
            today.minusDays(1) to R.string.yesterday,
            today.minusDays(2) to R.string.day_before_yesterday,
        )
    }
    val allowed = near.filter { question.allows(it.first) }
    if (allowed.isEmpty()) return
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allowed.forEach { (day, name) ->
                NearDay(name, isSelected = day == selected, onClick = { onPick(day) }, Modifier.fillMaxWidth())
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            allowed.forEach { (day, name) ->
                NearDay(name, isSelected = day == selected, onClick = { onPick(day) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NearDay(@StringRes name: Int, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(25.dp)
    val color = if (isSelected) UI.colors.primary else UI.colors.pureInverse
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) UI.colors.primaryTint else UI.colors.medium)
            .thenIf(isSelected) { border(2.dp, color, shape) }
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(name),
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun MonthRow(month: YearMonth, onChange: (YearMonth) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(verticalAlignment = Alignment.CenterVertically) {
        MonthButton(R.string.month_before, Modifier.rotate(Backwards)) { onChange(month.minusMonths(1)) }
        Text(
            modifier = Modifier.weight(1f),
            text = "${month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).capitalized(locale)} ${month.year}",
            textAlign = TextAlign.Center,
            style = UI.typo.nB1.style(fontWeight = FontWeight.Bold)
        )
        MonthButton(R.string.month_after) { onChange(month.plusMonths(1)) }
    }
}

@Composable
private fun MonthButton(@StringRes name: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(UI.colors.medium)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = modifier,
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = stringResource(name),
            tint = UI.colors.pureInverse,
        )
    }
}

@Composable
private fun Calendar(
    question: DayQuestion,
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate?,
    onPick: (LocalDate) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    // The full names don't fit with large text
    val weekdayStyle = if (LocalDensity.current.fontScale >= LargeText) {
        TextStyle.NARROW_STANDALONE
    } else {
        TextStyle.SHORT_STANDALONE
    }
    Column {
        Row {
            weekdays(firstDay).forEach { weekday ->
                Text(
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    text = weekday.getDisplayName(weekdayStyle, locale).capitalized(locale),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Bold)
                )
            }
        }
        // As tall for every month, or else the month's arrows move under the finger
        Column(Modifier.height(DaySize * MostWeeks)) {
            month.weeks(firstDay).forEach { week -> Week(week, question, today, selected, onPick) }
        }
    }
}

@Composable
private fun Week(
    week: List<LocalDate?>,
    question: DayQuestion,
    today: LocalDate,
    selected: LocalDate?,
    onPick: (LocalDate) -> Unit,
) {
    Row {
        week.forEach { day ->
            if (day == null) {
                Spacer(Modifier.weight(1f))
            } else {
                Day(
                    day = day,
                    isToday = day == today,
                    isSelected = day == selected,
                    enabled = question.allows(day),
                    onClick = { onPick(day) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun Day(
    day: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = UI.colors.primary
    val fill = UI.colors.primaryFill
    val color = when {
        isSelected -> UI.colors.onPrimary
        enabled -> UI.colors.pureInverse
        else -> UI.colors.pureInverse.copy(alpha = NotAllowed)
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(DaySize)
                .clip(CircleShape)
                .thenIf(isSelected) { background(fill) }
                .thenIf(isToday && !isSelected) { border(2.dp, primary, CircleShape) }
                .selectable(selected = isSelected, enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                maxLines = 1,
                style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
            )
        }
    }
}

private fun String.capitalized(locale: Locale): String = replaceFirstChar { it.titlecase(locale) }

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
internal fun DaySheetUiTest() {
    SheetContent {
        DayQuestionContent(
            question = DayQuestion(initial = LocalDate.of(2026, 12, 30), max = LocalDate.of(2026, 12, 31), onPick = {}),
            today = LocalDate.of(2026, 12, 31),
            onPick = {},
        )
    }
}
