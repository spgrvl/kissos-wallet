package com.spgrvl.kissos.legacy.utils

import io.kotest.matchers.shouldBe
import org.junit.After
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

class DateNowLocalTest {
    private val original = TimeZone.getDefault()

    @After
    fun reset() {
        TimeZone.setDefault(original)
    }

    /** At any time, in at least one of them it's another day than in UTC. */
    @Test
    fun `today is the phone's day`() {
        listOf("Pacific/Kiritimati", "Pacific/Pago_Pago").forEach { zone ->
            TimeZone.setDefault(TimeZone.getTimeZone(zone))

            dateNowLocal() shouldBe LocalDate.now(ZoneId.of(zone))
        }
    }
}
