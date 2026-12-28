package com.spgrvl.kissos.planned.list

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.planned.edit.Repeat
import kotlinx.collections.immutable.ImmutableList
import java.time.LocalDate
import java.util.UUID

@Immutable
data class PlannedPaymentsScreenState(
    /** False until the payments are loaded. */
    val ready: Boolean,
    val currency: String,
    val monthlyExpenses: Double,
    val monthlyIncome: Double,
    /** Some repeat, but not every month. */
    val isAverage: Boolean,
    /** Due today or earlier, and not paid. */
    val waiting: ImmutableList<WaitingPayment>,
    val thisMonth: ImmutableList<PlannedPayment>,
    val nextMonth: ImmutableList<PlannedPayment>,
    val later: ImmutableList<PlannedPayment>,
) {
    val isEmpty: Boolean
        get() = waiting.isEmpty() && thisMonth.isEmpty() && nextMonth.isEmpty() && later.isEmpty()
}

@Suppress("DataClassTypedIDs")
@Immutable
data class PlannedPayment(
    /** Null for one whose rule is deleted. */
    val ruleId: UUID?,
    val type: TransactionType,
    val title: String?,
    val category: Category?,
    val amount: Double,
    val currency: String,
    val date: LocalDate,
    val repeat: Repeat,
)

@Immutable
data class WaitingPayment(val payment: PlannedPayment, val transaction: Transaction)
