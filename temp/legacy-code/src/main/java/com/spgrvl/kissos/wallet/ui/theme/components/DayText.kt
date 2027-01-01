package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.ui.R
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "Today", "Yesterday" or the date. No [time] means now. */
@Composable
fun dayText(time: Instant?): String = dateText(with(LocalTimeConverter.current) { time?.toLocalDate() })

/** "Today", "Yesterday" or the date. No [date] means today. */
@Composable
fun dateText(date: LocalDate?): String {
    val today = LocalTimeProvider.current.localDateNow()
    return when (date) {
        null, today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(LocalConfiguration.current.locales[0])
            .format(date)
    }
}

/** The month's name as in "in December": "Δεκέμβριος" is "τον Δεκέμβριο" in a sentence, like every month. */
@Composable
fun monthInSentence(monthValue: Int): String {
    val name = Month.fromMonthValue(monthValue).name
    return if (LocalConfiguration.current.locales[0].language == "el") name.removeSuffix("ς") else name
}

/** The month or the dates that a page shows, shorter when the text is large. */
@Composable
fun periodText(period: TimePeriod): String {
    val startDay = kissosWalletCtx().startDayOfMonth
    val converter = LocalTimeConverter.current
    val provider = LocalTimeProvider.current
    val formatter = LocalTimeFormatter.current
    return if (LocalDensity.current.fontScale >= LargeText) {
        period.toDisplayCompact(startDay, converter, provider, formatter)
    } else {
        period.toDisplayShort(startDay, converter, provider, formatter)
    }
}
