package com.spgrvl.kissos.domain.category

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Afm
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Merchant
import com.spgrvl.kissos.data.model.PositiveValue
import com.spgrvl.kissos.data.model.Receipt
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.TransactionMetadata
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.data.repository.MerchantRepository
import com.spgrvl.kissos.data.repository.ReceiptRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant
import java.util.UUID

class UncategorisedExpensesTest {
    private val now = Instant.parse("2026-12-28T10:00:00Z")
    private val food = CategoryId(UUID.randomUUID())
    private val home = CategoryId(UUID.randomUUID())
    private val saved = mutableMapOf<TransactionId, Transaction>()
    private val transactions = mockk<TransactionRepository> {
        coEvery { findByIds(any()) } answers { firstArg<List<TransactionId>>().mapNotNull { saved[it] } }
        coEvery { saveMany(any()) } answers { firstArg<List<Transaction>>().forEach { saved[it.id] = it } }
    }
    private val payments = mockk<DetectedPayments>(relaxed = true) {
        coEvery { findByTransaction(any()) } returns null
    }
    private val receipts = mockk<ReceiptRepository> { coEvery { findByTransactionId(any()) } returns null }
    private val merchants = mockk<MerchantRepository>(relaxed = true)
    private val timeProvider = mockk<TimeProvider> { every { utcNow() } returns now }
    private val uncategorised = UncategorisedExpenses(transactions, payments, receipts, merchants, timeProvider)

    private fun expense(title: String?, category: CategoryId? = null, settled: Boolean = true) = Expense(
        id = TransactionId(UUID.randomUUID()),
        title = title?.let(NotBlankTrimmedString::unsafe),
        description = null,
        category = category,
        time = now,
        settled = settled,
        metadata = TransactionMetadata(recurringRuleId = null, paidForDateTime = null, loanRecordId = null),
        tags = emptyList(),
        value = PositiveValue(PositiveDouble.unsafe(3.20), AssetCode.unsafe("EUR")),
        account = AccountId(UUID.randomUUID()),
    ).also { saved[it.id] = it }

    private fun category(expense: Expense) = (saved[expense.id] as Expense).category

    @Test
    fun `a planned payment that isn't paid yet doesn't count`() = runTest {
        val paid = expense("Test Bakery")
        coEvery {
            transactions.findAllUnspecifiedAndTypeAndBetween(TransactionType.EXPENSE, Instant.EPOCH, now)
        } returns listOf(paid, expense("Test Rent", settled = false))

        uncategorised.find(Instant.EPOCH, now) shouldContainExactly listOf(paid)
    }

    @Test
    fun `the same shop is one group, however its name is written, and no name comes last`() {
        val noName = expense(null)
        val noName2 = expense(null)
        val noName3 = expense(null)
        val books = expense("Test Books")
        val bakery = expense("Test Bakery")
        val bakery2 = expense("TEST  BAKERY")

        val shops = UncategorisedExpenses.byShop(listOf(noName, books, bakery, noName2, bakery2, noName3))

        shops.map { it.name } shouldContainExactly listOf("Test Bakery", "Test Books", null)
        shops.map { it.expenses.size } shouldContainExactly listOf(2, 1, 3)
    }

    @Test
    fun `an expense that got a category meanwhile keeps it`() = runTest {
        val bakery = expense("Test Bakery")
        val changed = expense("Test Bakery", category = home)

        uncategorised.setCategory(listOf(bakery.id, changed.id), food, remember = false) shouldContainExactly
            listOf(bakery.id)

        category(bakery) shouldBe food
        category(changed) shouldBe home
        coVerify(exactly = 0) { payments.learnShop(any(), any(), any()) }
    }

    @Test
    fun `undo only touches what's still in that category`() = runTest {
        val bakery = expense("Test Bakery", category = food)
        val changed = expense("Test Bakery", category = home)

        uncategorised.undo(listOf(bakery.id, changed.id), food, remembered = true)

        category(bakery) shouldBe null
        category(changed) shouldBe home
        coVerify(exactly = 1) { payments.learnShop(null, "Test Bakery", null) }
    }

    @Test
    fun `remembers the shop of a bank payment`() = runTest {
        val payment = mockk<DetectedPaymentEntity>()
        val bakery = expense("Test Bakery")
        coEvery { payments.findByTransaction(bakery.id.value) } returns payment

        uncategorised.setCategory(listOf(bakery.id), food, remember = true)

        coVerify { payments.learnShop(payment, "Test Bakery", food.value) }
    }

    @Test
    fun `remembers the shop of any other expense by its name`() = runTest {
        uncategorised.setCategory(listOf(expense("Test Bakery").id, expense(null).id), food, remember = true)

        coVerify(exactly = 1) { payments.learnShop(null, "Test Bakery", food.value) }
    }

    @Test
    fun `remembers a receipt's shop only if the user chose to remember it`() = runTest {
        val afm = checkNotNull(Afm.from("123456780").getOrNull())
        val receipt = mockk<Receipt> { every { merchantAfm } returns afm }
        val merchant = Merchant(afm, NotBlankTrimmedString.unsafe("Test Bakery"), null, null, now)
        val bakery = expense("Test Bakery")
        coEvery { receipts.findByTransactionId(bakery.id) } returns receipt
        coEvery { merchants.findByAfm(afm) } returns null

        uncategorised.setCategory(listOf(bakery.id), food, remember = true)
        coVerify(exactly = 0) { merchants.save(any()) }

        uncategorised.undo(listOf(bakery.id), food, remembered = false)
        coEvery { merchants.findByAfm(afm) } returns merchant
        uncategorised.setCategory(listOf(bakery.id), food, remember = true)
        coVerify { merchants.save(merchant.copy(defaultCategory = food)) }
    }

    @Test
    fun `nothing to change`() = runTest {
        uncategorised.setCategory(listOf(TransactionId(UUID.randomUUID())), food, remember = true).shouldBeEmpty()
    }
}
