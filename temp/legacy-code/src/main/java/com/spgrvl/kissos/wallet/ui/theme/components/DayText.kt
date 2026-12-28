package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.ui.R
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "Today", "Yesterday" or the date. No [time] means now. */
@Composable
fun dayText(time: Instant?): String {
    val date = with(LocalTimeConverter.current) { time?.toLocalDate() }
    val today = LocalTimeProvider.current.localDateNow()
    return when (date) {
        null, today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(LocalConfiguration.current.locales[0])
            .format(date)
    }
}
