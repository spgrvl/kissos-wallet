package com.spgrvl.kissos.banknotifications

import com.spgrvl.kissos.banknotifications.parse.BankNotificationParsers
import com.spgrvl.kissos.banknotifications.parse.NotificationText
import com.spgrvl.kissos.banknotifications.parse.PaymentKind
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentKind
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.db.entity.UnparsedNotificationEntity
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.EmailCards
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** Handles a notification from one of the user's bank apps: a payment to add or ask about, or nothing. */
class BankNotificationProcessor @Inject constructor(
    private val dao: BankNotificationDao,
    private val prefs: BankNotificationPrefs,
    private val payments: DetectedPayments,
    private val notifier: DetectedPaymentNotifier,
    private val refresher: DetectedPaymentRefresher,
    private val timeProvider: TimeProvider,
) {
    /** @param source the bank app's package, or the id of the card an email is about. */
    suspend fun process(source: String, notificationKey: String, postedAt: Instant, text: NotificationText) {
        val parsed = BankNotificationParsers.parse(source, text)
        if (parsed == null) {
            keepIfAsked(source, postedAt, text)
            return
        }
        val detected = DetectedPaymentEntity(
            id = UUID.randomUUID(),
            dedupKey = "$source|$notificationKey|${postedAt.toEpochMilli()}|${parsed.amount}",
            sourcePackage = source,
            postedAt = postedAt,
            amount = parsed.amount.toDouble(),
            currency = parsed.currency,
            direction = parsed.direction.name,
            payee = parsed.payee,
            categoryHint = parsed.categoryHint,
            status = DetectedPaymentStatus.NEW,
            transactionId = null,
            createdAt = timeProvider.utcNow(),
            kind = when (parsed.kind) {
                PaymentKind.PAYMENT -> DetectedPaymentKind.PAYMENT
                PaymentKind.ACCOUNT_DEBIT -> DetectedPaymentKind.ACCOUNT_DEBIT
            },
            matchedPaymentId = null,
        )
        announcing.withLock {
            val payment = payments.receive(detected) ?: return
            val autoAdd = prefs.apps.first().find { it.packageName == source }?.autoAdd == true
            val added = autoAdd && payments.add(payment.id)
            val draft = payments.draft(payment)
            if (added) notifier.showAdded(draft) else notifier.showDetected(draft)
            // The waiting ones may now look the same as this one, or stand for the same purchase
            refresher.refresh()
        }
    }

    /**
     * Old handled payments and samples go, and so do the origins of expenses that were deleted. The payments still
     * waiting stay until the user decides, with those announced twice as one.
     */
    suspend fun purge() {
        // Once: later ones are merged as they come, and those the user undid stay apart
        if (!prefs.curveMerged.first()) {
            payments.mergeWaiting()
            prefs.setCurveMerged()
            refresher.refresh()
        }
        val now = timeProvider.utcNow()
        dao.deleteHandledBefore(now - KEEP_HANDLED)
        dao.deleteUnparsedBefore(now - KEEP_UNPARSED)
        dao.deleteOrphanOrigins()
    }

    private suspend fun keepIfAsked(source: String, postedAt: Instant, text: NotificationText) {
        // Emails are never kept, whatever they say
        if (EmailCards.isEmailCard(source)) return
        val body = text.lines.joinToString("\n")
        if (body.isEmpty() || !prefs.keepUnparsed.first() || dao.hasUnparsed(source, postedAt, body)) return
        dao.insertUnparsed(
            UnparsedNotificationEntity(
                id = UUID.randomUUID(),
                sourcePackage = source,
                title = text.title,
                text = body,
                postedAt = postedAt,
            )
        )
    }

    companion object {
        /** One at a time, so what's shown for a payment counts the ones just before it. */
        private val announcing = Mutex()

        /** Long enough to recognise a notification shown again, e.g. after a restart. */
        private val KEEP_HANDLED: Duration = Duration.ofDays(30)
        val KEEP_UNPARSED: Duration = Duration.ofDays(7)
    }
}
