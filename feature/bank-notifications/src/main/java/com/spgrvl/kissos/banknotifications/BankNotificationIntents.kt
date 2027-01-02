package com.spgrvl.kissos.banknotifications

/** Extras that open Kissos from its notifications about detected payments. */
object BankNotificationIntents {
    /** Opens the expense screen filled in from this detected payment. */
    const val EXTRA_DETECTED_PAYMENT_ID = "detected_payment_id"

    /** Opens a new income for the interest paid by the bank app with this package. */
    const val EXTRA_INTEREST_FROM = "interest_from"
}
