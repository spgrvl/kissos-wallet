package com.spgrvl.kissos.banknotifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** The Add, Dismiss and Undo buttons of Kissos's notifications about detected payments. */
@AndroidEntryPoint
class DetectedPaymentActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var payments: DetectedPayments

    @Inject
    lateinit var notifier: DetectedPaymentNotifier

    @Inject
    lateinit var refresher: DetectedPaymentRefresher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == DetectedPaymentNotifier.ACTION_DISMISS_INTEREST) {
            notifier.cancelInterest()
            return
        }
        val id = intent.data?.lastPathSegment
            ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(intent.action, id)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(action: String?, id: UUID) {
        when (action) {
            DetectedPaymentNotifier.ACTION_ADD -> showResult(id, payments.add(id))
            DetectedPaymentNotifier.ACTION_ADD_AS_NEW -> showResult(id, payments.add(id, asNew = true))
            DetectedPaymentNotifier.ACTION_SAME ->
                if (payments.markSame(id)) notifier.cancel(id) else showResult(id, added = false)

            DetectedPaymentNotifier.ACTION_DISMISS -> {
                payments.dismiss(id)
                notifier.cancel(id)
            }

            DetectedPaymentNotifier.ACTION_UNDO -> {
                payments.undo(id)
                payments.find(id)?.let { notifier.showDetected(payments.draft(it)) }
            }
        }
        refresher.refresh()
    }

    /** When it wasn't added, what changed since the notification was shown: it may be in Kissos by now. */
    private suspend fun showResult(id: UUID, added: Boolean) {
        val payment = payments.find(id)
        when {
            payment == null -> notifier.cancel(id)
            added -> notifier.showAdded(payments.draft(payment))
            payment.status == DetectedPaymentStatus.NEW -> notifier.showDetected(payments.draft(payment))
            else -> notifier.cancel(id)
        }
    }
}
