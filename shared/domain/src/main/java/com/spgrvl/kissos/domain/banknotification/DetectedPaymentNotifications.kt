package com.spgrvl.kissos.domain.banknotification

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import java.util.UUID

/** Identifies Kissos's notification about a detected payment, so it goes away once the payment is handled. */
object DetectedPaymentNotifications {
    const val TAG = "detected_payment"

    /** The reminder to add the interest a bank paid: one at most. */
    const val INTEREST_TAG = "bank_interest"
    const val INTEREST_ID = 1

    fun id(paymentId: UUID): Int = paymentId.hashCode()

    fun cancel(context: Context, paymentId: UUID) {
        NotificationManagerCompat.from(context).cancel(TAG, id(paymentId))
    }

    fun cancelInterest(context: Context) {
        NotificationManagerCompat.from(context).cancel(INTEREST_TAG, INTEREST_ID)
    }
}
