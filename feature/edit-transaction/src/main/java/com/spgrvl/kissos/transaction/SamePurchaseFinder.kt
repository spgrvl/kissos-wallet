package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Receipt
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.repository.ReceiptRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

/** Finds what the user may be about to add twice: an expense in Kissos, or a payment waiting to be added. */
class SamePurchaseFinder @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val receiptRepository: ReceiptRepository,
    private val detectedPayments: DetectedPayments,
) {
    /**
     * What [payment] looks the same as, or its own expense if it was added meanwhile, e.g. from its notification.
     * @param notTheSame the expenses and payments that the user said are other purchases
     */
    suspend fun forPayment(payment: DetectedPaymentEntity, notTheSame: Set<UUID>): SamePurchase? {
        val current = detectedPayments.find(payment.id) ?: return null
        val own = current.transactionId?.let { transactionRepository.findById(TransactionId(it)) } as? Expense
        val same = own?.let(SamePurchase::Saved) ?: detectedPayments.draft(current).sameAs
        return same?.takeIf { it.id !in notTheSame }
    }

    /**
     * An expense of the receipt's amount, around its time and without a receipt, e.g. added from the bank's
     * notification of the card payment; or else that payment, if it's still waiting.
     */
    suspend fun forReceipt(receipt: Receipt, notTheSame: Set<UUID>): SamePurchase? {
        val total = receipt.total?.toDouble()
        val issuedAt = receipt.issuedAt
        if (total == null || issuedAt == null) return null
        val zone = ZoneId.systemDefault()
        return similarExpense(total, issuedAt, zone, notTheSame)?.let(SamePurchase::Saved)
            ?: waitingPayment(total, issuedAt, zone, notTheSame)
    }

    private suspend fun similarExpense(
        total: Double,
        issuedAt: Instant,
        zone: ZoneId,
        notTheSame: Set<UUID>,
    ): Expense? {
        val window = receiptSearchWindow(issuedAt, zone)
        val expenses = transactionRepository.findAllBetween(window.start, window.endInclusive)
            .filterIsInstance<Expense>()
            .filter {
                it.id.value !in notTheSame && it.value.asset.code == EUR &&
                    abs(it.value.amount.value - total) < HALF_CENT &&
                    receiptRepository.findByTransactionId(it.id) == null
            }
        val match = likelySameExpense(
            candidates = expenses.map { SimilarExpense(it.id, it.time, detectedPayments.origin(it.id.value) != null) },
            issuedAt = issuedAt,
            zone = zone,
        )
        return expenses.find { it.id == match?.transaction }
    }

    private suspend fun waitingPayment(
        total: Double,
        issuedAt: Instant,
        zone: ZoneId,
        notTheSame: Set<UUID>,
    ): SamePurchase.Announced? {
        val window = receiptSearchWindow(issuedAt, zone)
        return detectedPayments.waiting(total, EUR, window.start, window.endInclusive)
            .filter { it.id !in notTheSame && isNearReceipt(it.payment.postedAt, issuedAt, zone) }
            .minByOrNull { Duration.between(it.payment.postedAt, issuedAt).abs() }
    }

    private companion object {
        const val EUR = "EUR"
        const val HALF_CENT = 0.005
    }
}

internal val SamePurchase.id: UUID
    get() = when (this) {
        is SamePurchase.Saved -> expense.id.value
        is SamePurchase.Announced -> payment.id
    }
