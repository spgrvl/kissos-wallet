package com.spgrvl.kissos.wallet.ui.theme.components.date

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.SheetContent
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.text.DateFormatSymbols
import java.time.LocalTime

private const val HoursInDay = 24
private const val HoursInHalf = 12
private const val MinutesInHour = 60

@Immutable
internal class TimeQuestion(
    val initial: LocalTime?,
    val onPick: (LocalTime) -> Unit,
)

/** What time: rolled like an alarm, or now. */
@Composable
internal fun TimeSheet(
    question: TimeQuestion,
    now: () -> LocalTime,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onPick: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        TimeQuestionContent(question = question, now = now, is24Hour = is24Hour, onPick = onPick)
    }
}

@Composable
internal fun ColumnScope.TimeQuestionContent(
    question: TimeQuestion,
    now: () -> LocalTime,
    is24Hour: Boolean,
    onPick: (LocalTime) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val wheels = remember(question, is24Hour) { TimeWheels(question.initial ?: now(), is24Hour) }
    SheetTitle(stringResource(R.string.what_time))
    NowButton(onClick = {
        val time = now()
        scope.launch { wheels.hour.rollTo(wheels.hourValue(time)) }
        scope.launch { wheels.minute.rollTo(time.minute) }
        scope.launch { wheels.half?.rollTo(time.hour / HoursInHalf) }
    })
    Wheels(wheels)
    PrimaryButton(text = stringResource(R.string.ok), onClick = { onPick(wheels.time) })
}

/** The hour and the minutes, and with a 12-hour clock whether it's before or after noon. */
@Immutable
internal class TimeWheels(initial: LocalTime, private val is24Hour: Boolean) {
    private val hoursOnWheel = if (is24Hour) HoursInDay else HoursInHalf

    val hour = WheelState(count = hoursOnWheel, initial = hourValue(initial), turns = true)
    val minute = WheelState(count = MinutesInHour, initial = initial.minute, turns = true)
    val half: WheelState? = if (is24Hour) {
        null
    } else {
        WheelState(count = 2, initial = initial.hour / HoursInHalf, turns = false)
    }

    /** 12 o'clock is the first one of its half of the day. */
    val hourNames: ImmutableList<String> = List(hoursOnWheel) {
        if (is24Hour) twoDigits(it) else (if (it == 0) HoursInHalf else it).toString()
    }.toImmutableList()
    val minuteNames: ImmutableList<String> = List(MinutesInHour, ::twoDigits).toImmutableList()

    val time: LocalTime
        get() = LocalTime.of(hour.value + (half?.value ?: 0) * HoursInHalf, minute.value)

    fun hourValue(time: LocalTime): Int = time.hour % hoursOnWheel

    private fun twoDigits(number: Int): String = number.toString().padStart(2, '0')
}

@Composable
private fun NowButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(25.dp))
            .background(UI.colors.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.time_now),
            style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun Wheels(wheels: TimeWheels) {
    val locale = LocalConfiguration.current.locales[0]
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(wheelRowHeight())
                .clip(RoundedCornerShape(18.dp))
                .background(UI.colors.medium)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Wheel(wheels.hour, wheels.hourNames, stringResource(R.string.hour), Modifier.weight(1f))
            Text(text = ":", style = UI.typo.nH2.style(fontWeight = FontWeight.ExtraBold))
            Wheel(wheels.minute, wheels.minuteNames, stringResource(R.string.minutes), Modifier.weight(1f))
            wheels.half?.let {
                val names = remember(locale) {
                    DateFormatSymbols.getInstance(locale).amPmStrings.toList().toImmutableList()
                }
                Wheel(it, names, stringResource(R.string.before_or_after_noon), Modifier.weight(1f))
            }
        }
    }
}

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
internal fun TimeSheetUiTest(is24Hour: Boolean) {
    SheetContent {
        TimeQuestionContent(
            question = TimeQuestion(initial = LocalTime.of(18, 30), onPick = {}),
            now = { LocalTime.of(9, 5) },
            is24Hour = is24Hour,
            onPick = {},
        )
    }
}
