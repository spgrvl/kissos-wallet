package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StartOfMonthTest {
    @Test
    fun `a month that starts on the 1st is the calendar one`() {
        monthFrom(YearMonth.of(2026, 2), 1) shouldBe (LocalDate.of(2026, 2, 1) to LocalDate.of(2026, 2, 28))
    }

    @Test
    fun `a month that starts later goes on into the next one`() {
        monthFrom(YearMonth.of(2027, 1), 25) shouldBe (LocalDate.of(2027, 1, 25) to LocalDate.of(2027, 2, 24))
    }

    @Test
    fun `a shorter month starts on its last day`() {
        monthFrom(YearMonth.of(2027, 1), 31) shouldBe (LocalDate.of(2027, 1, 31) to LocalDate.of(2027, 2, 27))
        monthFrom(YearMonth.of(2027, 2), 31) shouldBe (LocalDate.of(2027, 2, 28) to LocalDate.of(2027, 3, 30))
    }
}
