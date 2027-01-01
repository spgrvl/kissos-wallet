package com.spgrvl.kissos.wallet.domain.deprecated.logic

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.legacy.datamodel.PlannedPaymentRule
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.util.UUID

class PlannedPaymentDatesTest {
    @Test
    fun `every month from the next payment`() {
        rule("2026-01-05").days(next = "2026-04-05") shouldBe listOf("2026-04-05", "2026-05-05", "2026-06-05")
    }

    @Test
    fun `the last day of the month stays the last`() {
        rule("2027-01-31").days(next = "2027-01-31") shouldBe listOf("2027-01-31", "2027-02-28", "2027-03-31")
        // Made before the later ones followed the start
        rule("2027-01-31").days(next = "2027-03-28") shouldBe listOf("2027-03-28", "2027-04-30", "2027-05-31")
    }

    @Test
    fun `moving one payment does not move the others`() {
        rule("2026-01-05").days(next = "2026-04-20") shouldBe listOf("2026-04-20", "2026-05-05", "2026-06-05")
        rule("2026-01-05").days(next = "2026-04-03") shouldBe listOf("2026-04-03", "2026-05-05", "2026-06-05")
    }

    @Test
    fun `other intervals`() {
        rule("2026-01-05", every = 15, type = IntervalType.DAY).days(next = "2026-01-20") shouldBe
            listOf("2026-01-20", "2026-02-04", "2026-02-19")
        rule("2026-01-05", every = 2).days(next = "2026-01-05") shouldBe
            listOf("2026-01-05", "2026-03-05", "2026-05-05")
        rule("2026-01-05", every = 1, type = IntervalType.DAY).days(next = "2026-01-06") shouldBe
            listOf("2026-01-06", "2026-01-07", "2026-01-08")
    }

    @Test
    fun `once is once`() {
        rule("2026-01-05").copy(oneTime = true).days(next = "2026-01-05") shouldBe listOf("2026-01-05")
    }

    @Test
    fun `three years ahead, and not too many`() {
        rule("2026-01-05").dueDates(noon("2026-01-05")) shouldHaveSize 36
        rule("2026-01-05", type = IntervalType.DAY).dueDates(noon("2026-01-05")) shouldHaveSize 72
    }

    @Test
    fun `the later ones up to a day, without the ones already made`() {
        val now = noon("2026-01-06")
        rule("2026-01-05").laterDueDates(listOf(noon("2026-02-05")), now, end = noon("2026-04-30")) shouldBe
            listOf(noon("2026-03-05"), noon("2026-04-05"))
        rule("2026-01-05").laterDueDates(listOf(noon("2026-06-05")), now, end = noon("2026-04-30")) shouldBe emptyList()
        rule("2026-01-05").laterDueDates(emptyList(), now, end = noon("2026-03-31")) shouldBe
            listOf(noon("2026-02-05"), noon("2026-03-05"))
        rule("2026-01-05").copy(oneTime = true).laterDueDates(emptyList(), now, end = noon("2026-03-31")) shouldBe
            emptyList()
        // More than are made at a time
        rule("2026-01-01", type = IntervalType.DAY)
            .laterDueDates(listOf(noon("2026-01-01")), now, end = noon("2026-12-31")) shouldHaveSize 364
    }

    @Test
    fun `the first date from now`() {
        rule("2026-01-05").firstDateFrom(noon("2026-04-06")) shouldBe noon("2026-05-05")
        rule("2027-01-05").firstDateFrom(noon("2026-04-06")) shouldBe noon("2027-01-05")
    }

    @Test
    fun `more are added before they run out`() {
        val daily = rule("2026-01-05", type = IntervalType.DAY)
        val made = daily.dueDates(noon("2026-01-05"))
        daily.moreDueDates(made, now = noon("2026-01-06")) shouldBe emptyList()
        // The last one made is on 17 March
        val more = daily.moreDueDates(made, now = noon("2026-02-20"))
        more.first() shouldBe noon("2026-03-18")
        more shouldHaveSize 71

        val monthly = rule("2026-01-31")
        val months = monthly.dueDates(noon("2026-01-31"))
        monthly.moreDueDates(months, now = noon("2027-06-01")) shouldBe emptyList()
        monthly.moreDueDates(months, now = noon("2028-06-01")).first() shouldBe noon("2029-01-31")
    }

    @Test
    fun `one that ran out goes on from now`() {
        rule("2026-01-05", type = IntervalType.DAY).moreDueDates(emptyList(), now = noon("2026-08-01"))
            .first() shouldBe noon("2026-08-01")
        rule("2026-01-05").copy(oneTime = true)
            .moreDueDates(emptyList(), now = noon("2026-08-01")) shouldBe emptyList()
    }

    private fun PlannedPaymentRule.days(next: String): List<String> =
        dueDates(noon(next)).take(3).map { it.toString().substringBefore('T') }

    private fun noon(day: String): Instant = Instant.parse("${day}T12:00:00Z")

    private fun rule(start: String, every: Int = 1, type: IntervalType = IntervalType.MONTH) = PlannedPaymentRule(
        startDate = noon(start),
        intervalN = every,
        intervalType = type,
        oneTime = false,
        type = TransactionType.EXPENSE,
        accountId = UUID.randomUUID(),
        amount = 10.0,
    )
}
