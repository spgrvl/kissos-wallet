package com.spgrvl.kissos.wallet.ui.theme.components.date

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarDaysTest {

    @Test
    fun `starts on the right day of the week`() {
        // December 2026 starts on a Tuesday
        val weeks = YearMonth.of(2026, 12).weeks(DayOfWeek.MONDAY)

        weeks shouldHaveSize 5
        weeks.first().take(2) shouldBe listOf(null, LocalDate.of(2026, 12, 1))
        weeks.last()[3] shouldBe LocalDate.of(2026, 12, 31)
        weeks.forEach { it shouldHaveSize 7 }
    }

    @Test
    fun `weeks can start on Sunday`() {
        val weeks = YearMonth.of(2026, 12).weeks(DayOfWeek.SUNDAY)

        weeks.first().take(3) shouldBe listOf(null, null, LocalDate.of(2026, 12, 1))
        weekdays(DayOfWeek.SUNDAY).first() shouldBe DayOfWeek.SUNDAY
        weekdays(DayOfWeek.SUNDAY).last() shouldBe DayOfWeek.SATURDAY
    }

    @Test
    fun `a month that fills its weeks has no empty days`() {
        // February 2027 starts on a Monday
        val weeks = YearMonth.of(2027, 2).weeks(DayOfWeek.MONDAY)

        weeks shouldHaveSize 4
        weeks.flatten().filterNotNull() shouldHaveSize 28
    }
}
