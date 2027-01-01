package com.spgrvl.kissos.domain.category

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Income
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.TransactionRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.util.UUID

class FrequentCategoriesTest {
    private val now = Instant.parse("2026-12-28T10:00:00Z")
    private val food = category("Food")
    private val bills = category("Bills")
    private val transport = category("Transport")
    private val salary = category("Salary")
    private val all = listOf(food, bills, transport, salary)
    private val transactions = mockk<TransactionRepository>()
    private val frequent = FrequentCategories(transactions, mockk<TimeProvider> { every { utcNow() } returns now })

    private fun category(name: String) = Category(
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(0),
        icon = null,
        orderNum = 0.0,
        id = CategoryId(UUID.randomUUID()),
    )

    private fun expense(of: Category?) = mockk<Expense> { every { category } returns of?.id }
    private fun income(of: Category?) = mockk<Income> { every { category } returns of?.id }

    @Test
    fun `the most used come first, and the rest keep the user's order`() = runTest {
        coEvery { transactions.findAllBetween(now - Duration.ofDays(90), now) } returns listOf(
            expense(transport),
            expense(null),
            expense(transport),
            expense(bills),
            income(salary),
            income(salary),
            income(salary),
        )

        frequent.sort(all, TransactionType.EXPENSE) shouldBe listOf(transport, bills, food, salary)
        frequent.sort(all, TransactionType.INCOME) shouldBe listOf(salary, food, bills, transport)
    }

    @Test
    fun `a new user sees their own order`() = runTest {
        coEvery { transactions.findAllBetween(any(), any()) } returns emptyList()

        frequent.sort(all, TransactionType.EXPENSE) shouldBe all
    }
}
