package com.spgrvl.kissos.planned.list

import com.spgrvl.kissos.base.legacy.Transaction

sealed interface PlannedPaymentsScreenEvent {
    data class OnPaid(val transaction: Transaction) : PlannedPaymentsScreenEvent
    data class OnSkip(val transaction: Transaction) : PlannedPaymentsScreenEvent
}
