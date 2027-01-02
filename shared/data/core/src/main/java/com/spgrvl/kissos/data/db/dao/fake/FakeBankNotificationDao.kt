package com.spgrvl.kissos.data.db.dao.fake

import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.CategoryHintMemoryEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentKind
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.db.entity.PayeeMemoryEntity
import com.spgrvl.kissos.data.db.entity.TransactionOriginEntity
import com.spgrvl.kissos.data.db.entity.UnparsedNotificationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.jetbrains.annotations.VisibleForTesting
import java.time.Instant
import java.util.UUID
import kotlin.math.abs

@VisibleForTesting
@Suppress("TooManyFunctions")
class FakeBankNotificationDao : BankNotificationDao {
    private val payments = MutableStateFlow<Map<UUID, DetectedPaymentEntity>>(emptyMap())
    private val payees = mutableMapOf<String, PayeeMemoryEntity>()
    private val hints = mutableMapOf<Pair<String, String>, CategoryHintMemoryEntity>()
    private val unparsed = MutableStateFlow<List<UnparsedNotificationEntity>>(emptyList())
    private val origins = mutableMapOf<UUID, TransactionOriginEntity>()

    override suspend fun insertPayment(value: DetectedPaymentEntity): Long =
        if (payments.value.values.any { it.dedupKey == value.dedupKey }) {
            -1L
        } else {
            payments.value += value.id to value
            payments.value.size.toLong()
        }

    override suspend fun findPayment(id: UUID): DetectedPaymentEntity? = payments.value[id]

    override suspend fun findPaymentByTransaction(transactionId: UUID): DetectedPaymentEntity? =
        payments.value.values.filter { it.transactionId == transactionId }
            .minByOrNull { if (it.status == DetectedPaymentStatus.ADDED) 0 else 1 }

    override suspend fun countPayments(status: DetectedPaymentStatus): Long =
        payments.value.values.count { it.status == status }.toLong()

    override fun observePayments(status: DetectedPaymentStatus): Flow<List<DetectedPaymentEntity>> =
        payments.map { all -> all.values.filter { it.status == status }.sortedByDescending { it.postedAt } }

    override fun observeAllPayments(): Flow<List<DetectedPaymentEntity>> =
        payments.map { all -> all.values.sortedByDescending { it.postedAt } }

    override suspend fun setStatus(id: UUID, status: DetectedPaymentStatus, transactionId: UUID?) {
        payments.value[id]?.let { payments.value += id to it.copy(status = status, transactionId = transactionId) }
    }

    override suspend fun match(id: UUID, matchedPaymentId: UUID?, transactionId: UUID?) {
        payments.value[id]?.let {
            payments.value += id to it.copy(
                status = DetectedPaymentStatus.MATCHED,
                matchedPaymentId = matchedPaymentId,
                transactionId = transactionId,
            )
        }
    }

    override suspend fun findMatchedTo(id: UUID): List<DetectedPaymentEntity> =
        payments.value.values.filter { it.matchedPaymentId == id }

    override suspend fun findSimilarPayments(
        currency: String,
        direction: String,
        amount: Double,
        from: Instant,
        to: Instant,
    ): List<DetectedPaymentEntity> = payments.value.values.filter {
        it.currency == currency && it.direction == direction && abs(it.amount - amount) < HALF_CENT &&
            !it.postedAt.isBefore(from) && !it.postedAt.isAfter(to)
    }

    override suspend fun findUnmatchedPayment(
        paymentPackages: List<String>,
        debitPackage: String,
        direction: String,
        currency: String,
        amount: Double,
        from: Instant,
        to: Instant,
    ): DetectedPaymentEntity? {
        val matched = payments.value.values.filter { it.sourcePackage == debitPackage }
            .mapNotNull { it.matchedPaymentId }
            .toSet()
        return payments.value.values
            .filter {
                it.sourcePackage in paymentPackages && it.kind == DetectedPaymentKind.PAYMENT &&
                    it.direction == direction && it.currency == currency && abs(it.amount - amount) < HALF_CENT &&
                    !it.postedAt.isBefore(from) && !it.postedAt.isAfter(to) && it.id !in matched
            }
            .minByOrNull { it.postedAt }
    }

    override suspend fun findPayments(sourcePackage: String, from: Instant, to: Instant): List<DetectedPaymentEntity> =
        payments.value.values.filter {
            it.sourcePackage == sourcePackage && it.kind == DetectedPaymentKind.PAYMENT &&
                !it.postedAt.isBefore(from) && !it.postedAt.isAfter(to)
        }

    override suspend fun unmatch(id: UUID) {
        payments.value[id]?.let {
            payments.value += id to it.copy(
                status = DetectedPaymentStatus.NEW,
                transactionId = null,
                matchedPaymentId = null,
            )
        }
    }

    private companion object {
        const val HALF_CENT = 0.005
    }

    override suspend fun deleteAllPayments() {
        payments.value = emptyMap()
    }

    override suspend fun deleteHandledBefore(before: Instant) {
        payments.value = payments.value.filterValues {
            it.status == DetectedPaymentStatus.NEW || !it.postedAt.isBefore(before)
        }
    }

    override suspend fun findPayee(payee: String): PayeeMemoryEntity? = payees[payee]

    override suspend fun savePayee(value: PayeeMemoryEntity) {
        payees[value.payee] = value
    }

    override suspend fun savePayees(values: List<PayeeMemoryEntity>) {
        values.forEach { savePayee(it) }
    }

    override suspend fun findAllPayees(): List<PayeeMemoryEntity> = payees.values.toList()

    override suspend fun deleteAllPayees() {
        payees.clear()
    }

    override suspend fun findCategoryHint(sourcePackage: String, hint: String): CategoryHintMemoryEntity? =
        hints[sourcePackage to hint]

    override suspend fun saveCategoryHint(value: CategoryHintMemoryEntity) {
        hints[value.sourcePackage to value.hint] = value
    }

    override suspend fun saveCategoryHints(values: List<CategoryHintMemoryEntity>) {
        values.forEach { saveCategoryHint(it) }
    }

    override suspend fun findAllCategoryHints(): List<CategoryHintMemoryEntity> = hints.values.toList()

    override suspend fun deleteAllCategoryHints() {
        hints.clear()
    }

    override suspend fun insertUnparsed(value: UnparsedNotificationEntity) {
        unparsed.value += value
    }

    override suspend fun hasUnparsed(sourcePackage: String, postedAt: Instant, text: String): Boolean =
        unparsed.value.any { it.sourcePackage == sourcePackage && it.postedAt == postedAt && it.text == text }

    override fun observeUnparsed(): Flow<List<UnparsedNotificationEntity>> = unparsed

    override suspend fun deleteUnparsedBefore(before: Instant) {
        unparsed.value = unparsed.value.filterNot { it.postedAt.isBefore(before) }
    }

    override suspend fun deleteUnparsed(id: UUID) {
        unparsed.value = unparsed.value.filterNot { it.id == id }
    }

    override suspend fun deleteAllUnparsed() {
        unparsed.value = emptyList()
    }

    override suspend fun saveOrigin(value: TransactionOriginEntity) {
        origins[value.transactionId] = value
    }

    override suspend fun saveOrigins(values: List<TransactionOriginEntity>) {
        values.forEach { saveOrigin(it) }
    }

    override suspend fun findOrigin(transactionId: UUID): TransactionOriginEntity? = origins[transactionId]

    override suspend fun findAllOrigins(): List<TransactionOriginEntity> = origins.values.toList()

    override suspend fun deleteOrigin(transactionId: UUID) {
        origins.remove(transactionId)
    }

    override suspend fun deleteOrphanOrigins() {
        // There are no transactions here to check against
    }

    override suspend fun deleteAllOrigins() {
        origins.clear()
    }
}
