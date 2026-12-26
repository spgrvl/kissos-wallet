package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.PositiveValue
import com.spgrvl.kissos.data.model.Receipt
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.TransactionMetadata
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.data.repository.ReceiptRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class SamePurchaseFinderTest {
    private val issuedAt = Instant.parse("2026-12-20T12:00:00Z")
    private val expense = Expense(
        id = TransactionId(UUID.randomUUID()),
        title = null,
        description = null,
        category = null,
        time = issuedAt,
        settled = true,
        metadata = TransactionMetadata(recurringRuleId = null, paidForDateTime = null, loanRecordId = null),
        tags = emptyList(),
        value = PositiveValue(PositiveDouble.unsafe(12.5), AssetCode.unsafe("EUR")),
        account = AccountId(UUID.randomUUID()),
    )
    private val payment = mockk<DetectedPaymentEntity> {
        every { id } returns UUID.randomUUID()
        every { postedAt } returns issuedAt.plusSeconds(20)
        every { transactionId } returns null
    }
    private val waiting = SamePurchase.Announced(payment, "Test Shop")
    private val receipt = mockk<Receipt> {
        every { total } returns BigDecimal("12.50")
        every { issuedAt } returns this@SamePurchaseFinderTest.issuedAt
    }
    private val transactions = mockk<TransactionRepository> {
        coEvery { findAllBetween(any(), any()) } returns listOf(expense)
        coEvery { findById(expense.id) } returns expense
    }
    private val receipts = mockk<ReceiptRepository> { coEvery { findByTransactionId(any()) } returns null }
    private val payments = mockk<DetectedPayments> {
        coEvery { origin(any()) } returns null
        coEvery { waiting(12.5, "EUR", any(), any()) } returns listOf(waiting)
        coEvery { find(payment.id) } returns payment
        coEvery { draft(payment).sameAs } returns null
    }
    private val finder = SamePurchaseFinder(transactions, receipts, payments)

    @Test
    fun `a receipt matches the expense first, then the waiting payment, then nothing`() = runTest {
        val expenseId = expense.id.value

        finder.forReceipt(receipt, emptySet()) shouldBe SamePurchase.Saved(expense)
        finder.forReceipt(receipt, setOf(expenseId)) shouldBe waiting
        finder.forReceipt(receipt, setOf(expenseId, payment.id)).shouldBeNull()
    }

    @Test
    fun `an expense that has a receipt isn't this receipt's`() = runTest {
        coEvery { receipts.findByTransactionId(expense.id) } returns mockk()

        finder.forReceipt(receipt, emptySet()) shouldBe waiting
    }

    @Test
    fun `a payment added from its notification while the form was open is found`() = runTest {
        // given
        finder.forPayment(payment, emptySet()).shouldBeNull()

        // when
        every { payment.transactionId } returns expense.id.value

        // then
        finder.forPayment(payment, emptySet()) shouldBe SamePurchase.Saved(expense)
    }
}
