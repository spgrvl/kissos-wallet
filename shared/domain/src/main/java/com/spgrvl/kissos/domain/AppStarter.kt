package com.spgrvl.kissos.domain

import android.content.Intent
import com.spgrvl.kissos.base.model.TransactionType
import java.util.UUID

/**
 * A component used to start the **RootActivity** without knowing about it.
 */
interface AppStarter {
    fun getRootIntent(): Intent
    fun defaultStartIntent(): Intent
    fun addTransactionStartIntent(type: TransactionType): Intent

    /** Opens a new expense that already has its category. */
    fun addExpenseStartIntent(categoryId: UUID): Intent

    /** Opens a new expense with the receipt scanner already running. */
    fun scanReceiptStartIntent(): Intent

    fun limitsStartIntent(): Intent

    fun plannedPaymentsStartIntent(): Intent
}
