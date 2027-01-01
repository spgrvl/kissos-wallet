package com.spgrvl.kissos.legacy.data.model

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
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
import java.util.UUID

class DuePaymentsTest {
    private val afternoon = object : TimeProvider {
        private val now = LocalDateTime.parse("2026-12-28T13:00:00")
        override fun getZoneId(): ZoneId = ZoneOffset.UTC
        override fun utcNow(): Instant = now.toInstant(ZoneOffset.UTC)
        override fun localNow(): LocalDateTime = now
        override fun localDateNow(): LocalDate = now.toLocalDate()
        override fun localTimeNow(): LocalTime = now.toLocalTime()
    }
    private val december = FromToTimeRange(
        from = Instant.parse("2026-12-01T00:00:00Z"),
        to = Instant.parse("2026-12-31T23:59:59Z"),
    )

    @Test
    fun `what is due today still waits after its time has passed`() {
        isUpcoming("2026-12-28T09:00:00Z") shouldBe true
        isUpcoming("2026-12-28T00:00:00Z") shouldBe true
        isUpcoming("2026-12-28T20:00:00Z") shouldBe true
        isUpcoming("2026-12-30T09:00:00Z") shouldBe true
        isUpcoming("2027-01-01T09:00:00Z") shouldBe false
    }

    @Test
    fun `each payment is either late or coming, never both`() {
        listOf("2026-12-26T09:00:00Z", "2026-12-27T23:59:00Z").forEach {
            isUpcoming(it) shouldBe false
            isOverdue(it) shouldBe true
        }
        listOf("2026-12-28T00:00:00Z", "2026-12-28T09:00:00Z").forEach { isOverdue(it) shouldBe false }
    }

    private fun isUpcoming(due: String): Boolean {
        val payment = payment(due)
        return !payment.dueDate!!.isBefore(december.upcomingFrom(afternoon)) &&
            !payment.dueDate!!.isAfter(december.to()) &&
            listOf(payment).filterUpcomingLegacy(afternoon, TestTimeConverter()).isNotEmpty()
    }

    private fun isOverdue(due: String): Boolean {
        val payment = payment(due)
        return !payment.dueDate!!.isAfter(december.overdueTo(afternoon)) &&
            listOf(payment).filterOverdueLegacy(afternoon, TestTimeConverter()).isNotEmpty()
    }

    private fun payment(due: String) = Transaction(
        accountId = UUID.randomUUID(),
        type = TransactionType.EXPENSE,
        amount = "40".toBigDecimal(),
        dueDate = Instant.parse(due),
    )
}
