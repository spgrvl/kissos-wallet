package com.spgrvl.kissos.domain.banknotification

import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.model.Expense

/** What a detected payment may be the same purchase as. */
sealed interface SamePurchase {
    /** An expense already in Kissos, e.g. from a scanned receipt or another bank app's notification. */
    data class Saved(val expense: Expense) : SamePurchase

    /**
     * A payment announced earlier, e.g. by the other bank app the purchase went through.
     * @param payee the shop as Kissos shows it, which another app may name better than [payment]
     */
    data class Announced(val payment: DetectedPaymentEntity, val payee: String?) : SamePurchase
}

/** Shows Kissos's notifications about waiting payments as they are now, after something else was added. */
interface DetectedPaymentRefresher {
    suspend fun refresh()
}
