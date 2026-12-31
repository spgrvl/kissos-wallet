package com.spgrvl.kissos.wallet.ui.theme.components.date

import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalTime

class TimeWheelsTest {
    @Test
    fun `a time stays as it was until a wheel is rolled`() {
        for (is24Hour in listOf(true, false)) {
            for (hour in 0..23) {
                val time = LocalTime.of(hour, 59)

                TimeWheels(time, is24Hour).time shouldBe time
            }
        }
    }

    @Test
    fun `noon and midnight are 12 on a 12-hour clock`() {
        for (hour in listOf(0, 12)) {
            val wheels = TimeWheels(LocalTime.of(hour, 5), is24Hour = false)

            wheels.hourNames[wheels.hour.value] shouldBe "12"
        }
    }

    @Test
    fun `the wheel rolls the shorter way around`() {
        shortestTurn(from = 23, to = 1, count = 24) shouldBe 2
        shortestTurn(from = 1, to = 23, count = 24) shouldBe -2
        shortestTurn(from = 5, to = 5, count = 60) shouldBe 0
        shortestTurn(from = 0, to = 30, count = 60) shouldBeIn listOf(30, -30)
    }
}
