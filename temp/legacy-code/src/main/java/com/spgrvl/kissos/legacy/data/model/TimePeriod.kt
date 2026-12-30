package com.spgrvl.kissos.legacy.data.model

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.stringRes
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.legacy.utils.atEndOfDay
import com.spgrvl.kissos.legacy.utils.dateNowUTC
import com.spgrvl.kissos.legacy.utils.endOfMonth
import com.spgrvl.kissos.legacy.utils.startOfMonth
import com.spgrvl.kissos.legacy.utils.withDayOfMonthSafe
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.time.TimeFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val MonthNameAbbreviationLength = 3

@Suppress("DataClassFunctions", "DataClassDefaultValues")
@Immutable
data class TimePeriod(
    val month: Month? = null,
    val year: Int? = null,
    val fromToRange: FromToTimeRange? = null,
    val lastNRange: LastNTimeRange? = null,
    val isAllTime: Boolean = false,
) {
    /** A [year] without a month. */
    val isWholeYear: Boolean
        get() = year != null && month == null

    companion object {
        /**
         * Examples:
         * 1. startDateOfMonth = 1, today = Nov. 10
         * return Nov. 1 - Nov. 30
         *
         * 2. startDateOfMonth = 10, today = Nov. 9
         * return Oct. 10 - Nov. 9
         *
         * 3. startDateOfMonth = 10, today = Nov. 10
         * return Nov. 10 - Dec. 9
         */
        fun currentMonth(startDayOfMonth: Int): TimePeriod {
            val dateNowUTC = dateNowUTC()
            val dayToday = dateNowUTC.dayOfMonth

            // Examples month = Nov. startDate = 7; Period = from Nov (7) till Dec (6)
            // => new period starts if today => startDayOfMonth
            val newPeriodStarted = dayToday >= startDayOfMonth

            val periodDate = if (newPeriodStarted) {
                // new monthly period has already started then observe it => current month
                dateNowUTC
            } else {
                // new monthly period hasn't yet started then observe the ongoing one => previous month
                dateNowUTC.minusMonths(1)
            }

            return TimePeriod(
                month = Month.fromMonthValue(
                    periodDate.monthValue
                ),
                year = periodDate.year
            )
        }
    }

    fun isValid(): Boolean =
        month != null || fromToRange != null || lastNRange != null || isAllTime || isWholeYear

    fun toRange(
        startDateOfMonth: Int,
        timeConverter: TimeConverter,
        timeProvider: TimeProvider,
    ): FromToTimeRange = with(timeConverter) {
        when {
            month != null -> {
                val date = if (year != null) month.toDate().withYear(year) else month.toDate()
                val (from, to) = if (startDateOfMonth != 1) {
                    customStartDayOfMonthPeriodRange(
                        date = date,
                        startDateOfMonth = startDateOfMonth,
                        timeConverter = timeConverter,
                    )
                } else {
                    Pair(startOfMonth(date, timeConverter), endOfMonth(date, timeConverter))
                }

                FromToTimeRange(
                    from = from,
                    to = to
                )
            }

            fromToRange != null -> {
                fromToRange
            }

            lastNRange != null -> {
                FromToTimeRange(
                    from = lastNRange.fromDate(timeProvider),
                    to = timeProvider.utcNow()
                )
            }

            isAllTime -> FromToTimeRange(
                from = null,
                // With what's due until tomorrow
                to = timeProvider.utcNow().plus(1, ChronoUnit.DAYS)
            )

            year != null -> FromToTimeRange(
                from = LocalDate.of(year, 1, 1).atStartOfDay().toUTC(),
                to = LocalDate.of(year + 1, 1, 1).atStartOfDay().minusNanos(1).toUTC()
            )

            else -> {
                val date = dateNowUTC()
                FromToTimeRange(
                    from = startOfMonth(date, timeConverter),
                    to = endOfMonth(date, timeConverter)
                )
            }
        }
    }

    private fun customStartDayOfMonthPeriodRange(
        date: LocalDate,
        startDateOfMonth: Int,
        timeConverter: TimeConverter,
    ): Pair<Instant, Instant> = with(timeConverter) {
        val from = date
            .withDayOfMonthSafe(startDateOfMonth)
            .atStartOfDay()
            .toUTC()

        val to = date
            // startDayOfMonth != 1 just shift N day the month forward so to should +1 month
            .plusMonths(1)
            .withDayOfMonthSafe(startDateOfMonth)
            // e.g. Correct: 14.10-13.11 (Incorrect: 14.10-14.11)
            .minusDays(1)
            .atEndOfDay()
            .toUTC()

        from to to
    }

    fun toDisplayShort(
        startDateOfMonth: Int,
        timeConverter: TimeConverter,
        timeProvider: TimeProvider,
        timeFormatter: TimeFormatter,
    ): String = with(timeFormatter) {
        when {
            month != null -> {
                if (startDateOfMonth == 1) {
                    displayMonthStartingOn1st(month = month, timeProvider)
                } else {
                    val range = toRange(
                        startDateOfMonth = startDateOfMonth,
                        timeConverter = timeConverter,
                        timeProvider = timeProvider,
                    )
                    val style = TimeFormatter.Style.DateOnly(includeWeekDay = false)
                    "${range.from?.formatLocal(style)} - ${range.to?.formatLocal(style)}"
                }
            }

            fromToRange != null -> {
                fromToRange.toDisplay(timeFormatter)
            }

            lastNRange != null -> {
                lastNRange.forDisplay()
            }

            isAllTime -> stringRes(R.string.period_everything)

            year != null -> stringRes(R.string.period_whole_year, year.toString())

            else -> stringRes(R.string.custom_period)
        }
    }

    /** Like [toDisplayShort] with this year's month abbreviated ("Δεκ"), for when the space is tight. */
    fun toDisplayCompact(
        startDateOfMonth: Int,
        timeConverter: TimeConverter,
        timeProvider: TimeProvider,
        timeFormatter: TimeFormatter,
    ): String {
        val month = month
        val isThisYear = year == null || year == timeProvider.localNow().year
        return if (month != null && startDateOfMonth == 1 && isThisYear) {
            java.time.Month.of(month.monthValue)
                .getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault())
        } else {
            toDisplayShort(startDateOfMonth, timeConverter, timeProvider, timeFormatter)
        }
    }

    fun toDisplayLong(
        startDateOfMonth: Int,
        timeProvider: TimeProvider,
        timeConverter: TimeConverter,
        timeFormatter: TimeFormatter
    ): String {
        return when {
            month != null -> {
                if (startDateOfMonth == 1) {
                    displayMonthStartingOn1st(month = month, timeProvider)
                } else {
                    toRange(
                        startDateOfMonth = startDateOfMonth,
                        timeConverter = timeConverter,
                        timeProvider = timeProvider
                    ).toDisplay(timeFormatter)
                }
            }

            fromToRange != null -> {
                fromToRange.toDisplay(timeFormatter)
            }

            lastNRange != null -> {
                lastNRange.forDisplay(inSentence = true)
            }

            isAllTime -> stringRes(R.string.period_everything_in_sentence)

            year != null -> stringRes(R.string.period_whole_year_in_sentence, year.toString())

            else -> {
                toRange(
                    startDateOfMonth = startDateOfMonth,
                    timeConverter = timeConverter,
                    timeProvider = timeProvider
                ).toDisplay(timeFormatter)
            }
        }
    }

    private fun displayMonthStartingOn1st(
        month: Month,
        timeProvider: TimeProvider,
    ): String {
        val year = year
        // Looked up again rather than month.name, which keeps the language it was created in
        val name = Month.fromMonthValue(month.monthValue).name
        return if (year != null && timeProvider.localNow().year != year) {
            // not this year
            "${name.substring(0, MonthNameAbbreviationLength)}, $year"
        } else {
            // this year
            name
        }
    }
}
