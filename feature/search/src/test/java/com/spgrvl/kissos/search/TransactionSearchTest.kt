package com.spgrvl.kissos.search

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.legacy.utils.searchWords
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.util.UUID

class TransactionSearchTest {
    @Test
    fun `by name without accents or capitals, by note and by category`() {
        found("μαρκετ") shouldBe true
        found("ΔΟΚΙΜΗ μάρκετ") shouldBe true
        found("γάλα") shouldBe true
        found("τρόφιμα") shouldBe true
        found("μάρκετ βενζίνη") shouldBe false
    }

    @Test
    fun `by how the amount starts`() {
        listOf("1234", "1234,5", "1.234,50", "1234.50", "1.234,50 €", "μάρκετ 1234").forEach { found(it) shouldBe true }
        listOf("234", "1234,6", "50").forEach { found(it) shouldBe false }
    }

    @Test
    fun `only the next one of those that repeat`() {
        val rule = UUID.randomUUID()
        val later = transaction().copy(recurringRuleId = rule, dueDate = Instant.parse("2027-02-01T12:00:00Z"))
        val next = transaction().copy(recurringRuleId = rule, dueDate = Instant.parse("2027-01-01T12:00:00Z"))
        val once = transaction().copy(dueDate = Instant.parse("2027-03-01T12:00:00Z"))
        val paid = transaction().copy(recurringRuleId = rule, dateTime = Instant.parse("2026-12-01T12:00:00Z"))
        listOf(later, once, next, paid).nextOfEach() shouldBe listOf(next, once)
    }

    private fun found(query: String): Boolean =
        transaction().matches(words = query.searchWords(), categoryName = "Τρόφιμα")

    private fun transaction() = Transaction(
        accountId = UUID.randomUUID(),
        type = TransactionType.EXPENSE,
        amount = "1234.5".toBigDecimal(),
        title = "Δοκιμή Μάρκετ",
        description = "Γάλα και ψωμί",
    )
}
