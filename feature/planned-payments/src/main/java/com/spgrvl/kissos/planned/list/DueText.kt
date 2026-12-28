package com.spgrvl.kissos.planned.list

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.ui.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val MonthsWithoutYear = 11L

/** "2 January", with the year when it's far. */
@Composable
internal fun dayInYear(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalTimeProvider.current.localDateNow()
    val isNear = date > today.minusMonths(MonthsWithoutYear) && date < today.plusMonths(MonthsWithoutYear)
    val pattern = DateFormat.getBestDateTimePattern(locale, if (isNear) "dMMMM" else "dMMMMyyyy")
    return DateTimeFormatter.ofPattern(pattern, locale).format(date)
}

/** Since when a payment waits. */
@Composable
internal fun waitingText(payment: PlannedPayment): String {
    val today = LocalTimeProvider.current.localDateNow()
    val isIncome = payment.type == TransactionType.INCOME
    return when (payment.date) {
        today -> stringResource(if (isIncome) R.string.expected_today else R.string.due_today)
        today.minusDays(1) -> stringResource(if (isIncome) R.string.expected_yesterday else R.string.due_yesterday)
        else -> stringResource(
            if (isIncome) R.string.expected_on_day else R.string.was_due_on,
            dayInYear(payment.date),
        )
    }
}
