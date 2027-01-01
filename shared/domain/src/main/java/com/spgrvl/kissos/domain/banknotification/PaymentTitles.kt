package com.spgrvl.kissos.domain.banknotification

/** What to call the payments whose notification doesn't say who was paid, in the app's language. */
fun interface PaymentTitles {
    /** For money the bank only says it took from the account. */
    fun accountCharge(): String
}
