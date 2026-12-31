package com.spgrvl.kissos.wallet.ui.theme.components.date

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private const val DaysInWeek = 7

/** The days of a month in weeks of seven; null where the week has days of another month. */
internal fun YearMonth.weeks(firstDay: DayOfWeek): List<List<LocalDate?>> {
    val before = (atDay(1).dayOfWeek.value - firstDay.value + DaysInWeek) % DaysInWeek
    val days = List<LocalDate?>(before) { null } + (1..lengthOfMonth()).map(::atDay)
    return days.chunked(DaysInWeek).map { week -> week + List(DaysInWeek - week.size) { null } }
}

/** The seven days in the order that weeks have them. */
internal fun weekdays(firstDay: DayOfWeek): List<DayOfWeek> = List(DaysInWeek) { firstDay.plus(it.toLong()) }
