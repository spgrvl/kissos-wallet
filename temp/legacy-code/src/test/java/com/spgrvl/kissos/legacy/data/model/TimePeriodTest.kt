package com.spgrvl.kissos.legacy.data.model

import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.base.time.impl.TestTimeConverter
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class TimePeriodTest {
    private val now = LocalDateTime.of(2026, 12, 30, 10, 0)
    private val time = object : TimeProvider {
        override fun getZoneId(): ZoneId = ZoneOffset.UTC
        override fun utcNow(): Instant = now.toInstant(ZoneOffset.UTC)
        override fun localNow(): LocalDateTime = now
        override fun localDateNow(): LocalDate = now.toLocalDate()
        override fun localTimeNow(): LocalTime = now.toLocalTime()
    }

    @Test
    fun `a year without a month is the whole year`() {
        val range = TimePeriod(year = 2025).range()

        range.includes(at(2025, 1, 1)) shouldBe true
        range.includes(at(2025, 12, 31)) shouldBe true
        range.includes(at(2024, 12, 31)) shouldBe false
        range.includes(at(2026, 1, 1)) shouldBe false
    }

    @Test
    fun `everything is what was ever added and what is due until tomorrow`() {
        val range = TimePeriod(isAllTime = true).range()

        range.includes(at(1999, 1, 1)) shouldBe true
        range.includes(at(2026, 12, 30)) shouldBe true
        range.includes(at(2027, 1, 10)) shouldBe false
    }

    @Test
    fun `only a chosen period is valid`() {
        TimePeriod().isValid() shouldBe false
        TimePeriod(year = 2025).isValid() shouldBe true
        TimePeriod(isAllTime = true).isValid() shouldBe true
    }

    private fun TimePeriod.range(): FromToTimeRange =
        toRange(startDateOfMonth = 1, timeConverter = TestTimeConverter(), timeProvider = time)

    private fun at(year: Int, month: Int, day: Int): Instant =
        LocalDateTime.of(year, month, day, 12, 0).toInstant(ZoneOffset.UTC)
}
