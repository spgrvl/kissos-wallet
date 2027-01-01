package com.spgrvl.kissos.balance

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class BalanceForecastTest {
    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun `nothing waits`() {
        val forecast = forecast(now = 100.0, payments = emptyList(), today = today)

        forecast.end shouldBe 100.0
        forecast.lowest shouldBe null
    }

    @Test
    fun `less on the way, before the salary`() {
        val forecast = forecast(
            now = 500.0,
            payments = listOf(day(28) to 1000.0, day(1) to -400.0, day(20) to -50.0),
            today = today,
        )

        forecast.toReceive shouldBe 1000.0
        forecast.toPay shouldBe 450.0
        forecast.end shouldBe 1050.0
        forecast.lowest shouldBe BalanceForecast.Lowest(amount = 50.0, date = day(20))
    }

    @Test
    fun `only paying ends at the lowest`() {
        val forecast = forecast(now = 500.0, payments = listOf(day(1) to -400.0, day(5) to -50.0), today = today)

        forecast.end shouldBe 50.0
        forecast.lowest shouldBe null
    }

    @Test
    fun `paid and received on the same day`() {
        val forecast = forecast(now = 100.0, payments = listOf(day(1) to -400.0, day(1) to 1000.0), today = today)

        forecast.lowest shouldBe null
    }

    @Test
    fun `a late one counts as paid today`() {
        val forecast = forecast(
            now = 100.0,
            payments = listOf(LocalDate.of(2026, 12, 1) to -60.0, day(1) to 500.0),
            today = today,
        )

        forecast.lowest shouldBe BalanceForecast.Lowest(amount = 40.0, date = today)
    }

    private fun day(day: Int): LocalDate = LocalDate.of(2027, 1, day)
}
