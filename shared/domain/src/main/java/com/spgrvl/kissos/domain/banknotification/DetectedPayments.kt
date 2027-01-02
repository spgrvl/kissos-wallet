package com.spgrvl.kissos.domain.banknotification

import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.CategoryHintMemoryEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentKind
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.db.entity.PayeeMemoryEntity
import com.spgrvl.kissos.data.db.entity.TransactionOriginEntity
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.PositiveValue
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.TransactionMetadata
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/** What adding a detected payment fills in, from what Kissos learned about its payee and the bank's category. */
@Suppress("DataClassTypedIDs")
data class PaymentDraft(
    val payment: DetectedPaymentEntity,
    val title: String?,
    val categoryId: CategoryId?,
    /** The account the app's payments go to; null if the user hasn't picked one. */
    val account: Account?,
    /**
     * What it may be the same purchase as: an expense of the same amount around then, in any account, e.g. from a
     * scanned receipt that was saved as cash; a payment of the same amount still waiting, e.g. from another bank app;
     * or, for an account debit, a payment to the same payee announced shortly before (e.g. a fuel pre-authorisation
     * booked for another amount).
     */
    val sameAs: SamePurchase?,
) {
    /** Whether it can be added as it is, once the user has said it's a purchase of its own. */
    val canAddAsNew: Boolean
        get() = account != null && account.asset.code == payment.currency && payment.direction == OUT

    /** Whether it can be added without the user looking at it first. */
    val canAddDirectly: Boolean
        get() = canAddAsNew && sameAs == null

    companion object {
        const val OUT = "OUT"
    }
}

/** What the user chose for a payment before adding it, instead of what Kissos would fill in. */
@Suppress("DataClassTypedIDs")
data class PaymentChoice(val account: Account, val categoryId: CategoryId?)

/** Turns detected payments into expenses, or sets them aside, and learns from what the user changes. */
@Singleton
class DetectedPayments @Inject constructor(
    private val dao: BankNotificationDao,
    private val prefs: BankNotificationPrefs,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val timeProvider: TimeProvider,
    private val titles: PaymentTitles,
) {
    /** One change at a time, so two apps announcing the same purchase together never both add it. */
    private val changing = Mutex()

    suspend fun find(id: UUID): DetectedPaymentEntity? = dao.findPayment(id)

    /** The detected payment an expense was added from, if it was. */
    suspend fun findByTransaction(transactionId: UUID): DetectedPaymentEntity? =
        dao.findPaymentByTransaction(transactionId)

    /** The package of the bank app whose notification an expense was added from, if it was. */
    suspend fun origin(transactionId: UUID): String? = dao.findOrigin(transactionId)?.sourcePackage

    suspend fun draft(payment: DetectedPaymentEntity): PaymentDraft {
        val others = dao.findMatchedTo(payment.id)
        // The other app that announced it may have an account when its own doesn't
        val account = accountOf(payment.sourcePackage) ?: others.firstNotNullOfOrNull { accountOf(it.sourcePackage) }
        val payeeName = payeeName(payment, others)
        val payee = payeeName?.let { dao.findPayee(normalisedPayee(it)) }
        val hintCategory = payment.categoryHint
            ?.let { dao.findCategoryHint(payment.sourcePackage, it) }
            ?.categoryId
        return PaymentDraft(
            payment = payment,
            title = payee?.title ?: payeeName ?: titles.accountCharge().takeIf { payment.isUnnamedCharge() },
            categoryId = (payee?.categoryId ?: hintCategory)?.let(::CategoryId),
            account = account,
            sameAs = if (payment.status == DetectedPaymentStatus.NEW) samePurchase(payment) else null,
        )
    }

    /** The account the user picked for the app's payments. */
    suspend fun accountOf(packageName: String): Account? =
        prefs.apps.first().find { it.packageName == packageName }
            ?.account
            ?.let { accountRepository.findById(AccountId(it)) }

    /** The shop: Curve's own notification names it better than the card it charged ("CRV*TEST SHO"). */
    private fun payeeName(payment: DetectedPaymentEntity, others: List<DetectedPaymentEntity>): String? =
        others.takeIf { payment.isChargedByCurve() }
            ?.firstNotNullOfOrNull { other -> other.payee.takeIf { other.isFromCurve() } }
            ?: payment.payee

    /**
     * For an account debit: the payment the bank announced before it that it's the same as, i.e. from the same bank,
     * of the same amount, at most [DEBIT_DELAY] before, and not matched to another debit of the same app yet. Each
     * payment matches one debit, so two equal payments in a week match their two debits.
     */
    suspend fun matchingPayment(debit: DetectedPaymentEntity): DetectedPaymentEntity? =
        if (debit.kind != DetectedPaymentKind.ACCOUNT_DEBIT) {
            null
        } else {
            dao.findUnmatchedPayment(
                paymentPackages = SupportedBankApps.ofSameBank(debit.sourcePackage).toList(),
                debitPackage = debit.sourcePackage,
                direction = debit.direction,
                currency = debit.currency,
                amount = debit.amount,
                from = debit.postedAt - DEBIT_DELAY,
                to = debit.postedAt,
            )
        }

    /**
     * Keeps a new payment. Curve charges another card, whose bank announces the same purchase as "CRV*…": the two
     * are kept as one, waiting under the card's payment unless Curve's was already added.
     * @return the payment to add or ask about, or null if there's nothing new: it was seen before, e.g. the
     * notification was updated or Kissos reconnected, or it's the same as one already added.
     */
    suspend fun receive(detected: DetectedPaymentEntity): DetectedPaymentEntity? = changing.withLock {
        // An account debit for a card payment detected before is the same payment: kept as matched, quietly
        // So is a charge that the bank's other app just announced
        val earlier = matchingPayment(detected) ?: chargeInOtherApp(detected)
        if (earlier != null) {
            dao.insertPayment(
                detected.copy(status = DetectedPaymentStatus.MATCHED, matchedPaymentId = earlier.id)
            )
            return@withLock null
        }
        if (dao.insertPayment(detected) == ALREADY_KEPT) return@withLock null
        // As it was saved: its times lose some precision
        val saved = dao.findPayment(detected.id) ?: detected
        absorbCharge(saved)
        mergeCurve(saved).takeIf { it.status == DetectedPaymentStatus.NEW }
    }

    /** The same charge, announced by the bank's other app about now. */
    private suspend fun chargeInOtherApp(charge: DetectedPaymentEntity): DetectedPaymentEntity? =
        if (charge.isUnnamedCharge()) {
            chargesAround(charge).firstOrNull { other ->
                other.sourcePackage != charge.sourcePackage && other.status != DetectedPaymentStatus.MATCHED &&
                    dao.findMatchedTo(other.id).none { it.sourcePackage == charge.sourcePackage }
            }
        } else {
            null
        }

    /** A card payment says more than the charge for it, which can come just before: only the payment waits. */
    private suspend fun absorbCharge(payment: DetectedPaymentEntity) {
        if (payment.kind != DetectedPaymentKind.PAYMENT) return
        val charge = chargesAround(payment).firstOrNull { it.isWaiting() } ?: return
        (dao.findMatchedTo(charge.id) + charge).forEach { dao.match(it.id, payment.id, null) }
    }

    /** The unnamed charges of the same bank and amount, the nearest in time first. */
    private suspend fun chargesAround(payment: DetectedPaymentEntity): List<DetectedPaymentEntity> =
        dao.findSimilarPayments(
            currency = payment.currency,
            direction = payment.direction,
            amount = payment.amount,
            from = payment.postedAt - SAME_MOMENT,
            to = payment.postedAt + SAME_MOMENT,
        )
            .filter {
                it.isUnnamedCharge() && it.sourcePackage in SupportedBankApps.ofSameBank(payment.sourcePackage)
            }
            .sortedBy { Duration.between(it.postedAt, payment.postedAt).abs() }

    /**
     * Merges the waiting payments that Curve and the card it charged both announced, e.g. before Kissos knew how to.
     * @return the payments that don't wait any more
     */
    suspend fun mergeWaiting(): List<UUID> = changing.withLock {
        val waiting = dao.observePayments(DetectedPaymentStatus.NEW).first()
        waiting.forEach { payment ->
            dao.findPayment(payment.id)
                ?.takeIf { it.status == DetectedPaymentStatus.NEW }
                ?.let { mergeCurve(it) }
        }
        waiting.map { it.id }.filter { dao.findPayment(it)?.status == DetectedPaymentStatus.MATCHED }
    }

    /** @return the payment that stands for the purchase: [payment] itself, or the other app's. */
    private suspend fun mergeCurve(payment: DetectedPaymentEntity): DetectedPaymentEntity {
        val other = curveCounterpart(payment) ?: return payment
        val (curve, card) = if (payment.isFromCurve()) payment to other else other to payment
        val kept = if (curve.status == DetectedPaymentStatus.ADDED) curve else card
        val merged = if (kept.id == curve.id) card else curve
        dao.match(merged.id, kept.id, kept.transactionId)
        return kept
    }

    /** For a Curve payment, the one of the card it charged, and the other way round; each has one at most. */
    private suspend fun curveCounterpart(payment: DetectedPaymentEntity): DetectedPaymentEntity? {
        val fromCurve = payment.isFromCurve()
        if (!fromCurve && !payment.isChargedByCurve()) return null
        return dao.findSimilarPayments(
            currency = payment.currency,
            direction = payment.direction,
            amount = payment.amount,
            from = payment.postedAt - SAME_MOMENT,
            to = payment.postedAt + SAME_MOMENT,
        )
            .filter { if (fromCurve) it.isChargedByCurve() else it.isFromCurve() }
            // One of the two must still wait: two that were added are up to the user
            .filter { it.isWaiting() || it.status == DetectedPaymentStatus.ADDED && payment.isWaiting() }
            .filter { dao.findMatchedTo(it.id).none { match -> match.isChargedByCurve() || match.isFromCurve() } }
            .minByOrNull { Duration.between(it.postedAt, payment.postedAt).abs() }
    }

    /**
     * @param asNew the user said it's a purchase of its own, not the one it looks the same as.
     * @param choice the account and category the user picked; null for the ones in its draft.
     * @return false if it was already handled, or it needs the user to look at it first.
     */
    suspend fun add(id: UUID, asNew: Boolean = false, choice: PaymentChoice? = null): Boolean =
        changing.withLock { addWaiting(id, asNew, choice) }

    private suspend fun addWaiting(id: UUID, asNew: Boolean, choice: PaymentChoice?): Boolean {
        val filledIn = dao.findPayment(id)?.takeIf { it.isWaiting() }?.let { draft(it) }
        val draft = if (choice == null) {
            filledIn
        } else {
            filledIn?.copy(account = choice.account, categoryId = choice.categoryId)
        }
        val account = draft?.account?.takeIf { draft.canAddDirectly || asNew && draft.canAddAsNew }
        val amount = draft?.payment?.amount?.let { PositiveDouble.from(it).getOrNull() }
        if (account == null || amount == null) return false
        val payment = draft.payment
        val transactionId = TransactionId(UUID.randomUUID())
        transactionRepository.save(
            Expense(
                id = transactionId,
                title = draft.title?.let { NotBlankTrimmedString.from(it).getOrNull() },
                description = null,
                category = draft.categoryId,
                time = payment.postedAt,
                settled = true,
                metadata = TransactionMetadata(recurringRuleId = null, paidForDateTime = null, loanRecordId = null),
                tags = emptyList(),
                value = PositiveValue(amount, account.asset),
                account = account.id,
            )
        )
        dao.setStatus(id, DetectedPaymentStatus.ADDED, transactionId.value)
        dao.saveOrigin(TransactionOriginEntity(transactionId.value, payment.sourcePackage))
        if (choice != null && draft.categoryId != filledIn?.categoryId) {
            learn(payment, draft.title, draft.categoryId?.value)
        }
        return true
    }

    /** The user saved it themselves, e.g. after changing it in the expense screen. */
    suspend fun markAdded(id: UUID, transactionId: UUID) {
        val payment = dao.findPayment(id) ?: return
        dao.setStatus(id, DetectedPaymentStatus.ADDED, transactionId)
        dao.saveOrigin(TransactionOriginEntity(transactionId, payment.sourcePackage))
    }

    /**
     * The user said it's the same purchase as what it looks like: nothing to add, that one stands for both.
     * @return false if it was already handled, or there's nothing like it any more.
     */
    suspend fun markSame(id: UUID): Boolean = changing.withLock {
        val payment = dao.findPayment(id)?.takeIf { it.isWaiting() }
        val same = payment?.let { samePurchase(it) }
        when (same) {
            is SamePurchase.Announced -> dao.match(id, same.payment.id, same.payment.transactionId)
            is SamePurchase.Saved -> matchToExpense(payment, same.expense.id.value)
            null -> Unit
        }
        same != null
    }

    /** As [markSame], for an expense the user chose. */
    suspend fun markSame(id: UUID, expense: TransactionId) {
        changing.withLock {
            dao.findPayment(id)?.takeIf { it.isWaiting() }?.let { matchToExpense(it, expense.value) }
        }
    }

    /** The user is adding [into] and said that the waiting payment [id] is the same purchase. */
    suspend fun mergeInto(id: UUID, into: UUID) {
        changing.withLock {
            if (dao.findPayment(id)?.isWaiting() == true) dao.match(id, into, null)
        }
    }

    private suspend fun matchToExpense(payment: DetectedPaymentEntity, transactionId: UUID) {
        dao.match(payment.id, dao.findPaymentByTransaction(transactionId)?.id, transactionId)
        // E.g. a receipt's expense, which now also shows the app that announced it
        if (dao.findOrigin(transactionId) == null) {
            dao.saveOrigin(TransactionOriginEntity(transactionId, payment.sourcePackage))
        }
    }

    /** The waiting payments of this amount between [from] and [to], e.g. for a scanned receipt. */
    suspend fun waiting(amount: Double, currency: String, from: Instant, to: Instant): List<SamePurchase.Announced> =
        dao.findSimilarPayments(currency, PaymentDraft.OUT, amount, from, to)
            .filter { it.isWaiting() }
            .map { announced(it) }

    suspend fun dismiss(id: UUID) {
        dao.setStatus(id, DetectedPaymentStatus.DISMISSED, null)
    }

    /** Removes the expense it became and puts it back for review; a matched debit becomes a payment of its own. */
    suspend fun undo(id: UUID) {
        val payment = dao.findPayment(id) ?: return
        if (payment.status == DetectedPaymentStatus.MATCHED) {
            dao.unmatch(id)
            payment.transactionId
                // The expense only had this payment's app as its origin
                ?.takeIf { dao.findPaymentByTransaction(it) == null }
                ?.let { dao.deleteOrigin(it) }
            return
        }
        payment.transactionId?.let {
            transactionRepository.deleteById(TransactionId(it))
            dao.deleteOrigin(it)
        }
        dao.setStatus(id, DetectedPaymentStatus.NEW, null)
    }

    /**
     * Remembers what the user called the payee and which category they chose, for the payee and for the bank's
     * own category, so the next payment like it is filled in the same way.
     */
    suspend fun learn(payment: DetectedPaymentEntity, title: String?, categoryId: UUID?) {
        val now = timeProvider.utcNow()
        val payee = payeeName(payment, dao.findMatchedTo(payment.id))
        val name = title?.trim()?.ifEmpty { null }
        if (payee != null && name != null) {
            dao.savePayee(PayeeMemoryEntity(normalisedPayee(payee), name, categoryId, now))
        }
        val hint = payment.categoryHint
        if (hint != null && categoryId != null) {
            dao.saveCategoryHint(CategoryHintMemoryEntity(payment.sourcePackage, hint, categoryId, now))
        }
    }

    /**
     * Remembers only the shop's category, not the one for the bank's own category as [learn] does.
     *
     * @param payment the one the expense was added from, if it was
     * @param title the expense's name
     * @param categoryId null to forget it
     */
    suspend fun learnShop(payment: DetectedPaymentEntity?, title: String, categoryId: UUID?) {
        val payee = normalisedPayee(payment?.let { payeeName(it, dao.findMatchedTo(it.id)) } ?: title)
        // Without a payment, the title may be the bank's name for a shop the user renamed
        val name = if (payment == null) dao.findPayee(payee)?.title ?: title else title
        dao.savePayee(PayeeMemoryEntity(payee, name, categoryId, timeProvider.utcNow()))
    }

    private suspend fun samePurchase(payment: DetectedPaymentEntity): SamePurchase? =
        similarExpense(payment)?.let(SamePurchase::Saved)
            ?: (paymentToSamePayee(payment) ?: similarWaiting(payment))?.let { announced(it) }

    private suspend fun announced(payment: DetectedPaymentEntity): SamePurchase.Announced =
        SamePurchase.Announced(payment, payeeName(payment, dao.findMatchedTo(payment.id)))

    private suspend fun similarExpense(payment: DetectedPaymentEntity): Expense? =
        transactionRepository.findAllBetween(
            startDate = payment.postedAt - DUPLICATE_WINDOW,
            endDate = payment.postedAt + DUPLICATE_WINDOW,
        )
            .filterIsInstance<Expense>()
            .filter {
                it.value.asset.code == payment.currency && abs(it.value.amount.value - payment.amount) < CENT / 2
            }
            .minByOrNull { Duration.between(it.time, payment.postedAt).abs() }

    /**
     * A payment of the same amount announced before it and still waiting. Only the later of the two is asked about,
     * so the first one can still be added with one tap.
     */
    private suspend fun similarWaiting(payment: DetectedPaymentEntity): DetectedPaymentEntity? =
        dao.findSimilarPayments(
            currency = payment.currency,
            direction = payment.direction,
            amount = payment.amount,
            from = payment.postedAt - DUPLICATE_WINDOW,
            to = payment.postedAt,
        )
            .filter { it.id != payment.id && it.isWaiting() }
            .filter { ORDER.compare(it, payment) < 0 && mayBeTheSame(it, payment) }
            .maxWithOrNull(ORDER)

    /** The same app announces a purchase twice at once if ever, while a daily coffee costs the same every day. */
    private fun mayBeTheSame(earlier: DetectedPaymentEntity, later: DetectedPaymentEntity): Boolean =
        earlier.sourcePackage != later.sourcePackage ||
            Duration.between(earlier.postedAt, later.postedAt) <= SAME_MOMENT &&
            earlier.payee?.let(::normalisedPayee) == later.payee?.let(::normalisedPayee)

    /** For an unmatched account debit: a payment to the same payee shortly before it, whatever the amount. */
    private suspend fun paymentToSamePayee(debit: DetectedPaymentEntity): DetectedPaymentEntity? {
        val payee = debit.payee?.let(::normalisedPayee)
        if (debit.kind != DetectedPaymentKind.ACCOUNT_DEBIT || payee.isNullOrEmpty()) return null
        return dao.findPayments(debit.sourcePackage, debit.postedAt - DEBIT_DELAY, debit.postedAt).find { earlier ->
            val other = earlier.payee?.let(::normalisedPayee)
            // The debit's description can be shorter or longer than the card terminal's name
            !other.isNullOrEmpty() && (other.startsWith(payee) || payee.startsWith(other))
        }
    }

    private fun DetectedPaymentEntity.isWaiting(): Boolean = status == DetectedPaymentStatus.NEW

    /** Money taken from the account, without who it went to. */
    private fun DetectedPaymentEntity.isUnnamedCharge(): Boolean =
        kind == DetectedPaymentKind.ACCOUNT_DEBIT && payee == null

    private fun DetectedPaymentEntity.isFromCurve(): Boolean = sourcePackage == SupportedBankApps.CURVE

    /** Curve charged this card for a purchase, e.g. "CRV*TEST SHOP". */
    private fun DetectedPaymentEntity.isChargedByCurve(): Boolean =
        !isFromCurve() && payee?.trimStart()?.startsWith(CURVE_CHARGE, ignoreCase = true) == true

    companion object {
        private val DUPLICATE_WINDOW: Duration = Duration.ofDays(1)

        /** How far apart notifications about the same payment come. */
        private val SAME_MOMENT: Duration = Duration.ofMinutes(10)
        private const val CURVE_CHARGE = "CRV*"
        private const val ALREADY_KEPT = -1L
        private val ORDER: Comparator<DetectedPaymentEntity> =
            compareBy({ it.postedAt }, { it.createdAt }, { it.id })

        /** How long after a card payment its account debit can come: days, more over a weekend or a holiday. */
        val DEBIT_DELAY: Duration = Duration.ofDays(7)
        private const val CENT = 0.01

        /** "POWERCO ", "PowerCo" and "powerco" are the same payee. */
        fun normalisedPayee(payee: String): String = payee.trim().replace(Regex("\\s+"), " ").lowercase()
    }
}
