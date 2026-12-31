package com.spgrvl.kissos.balance

import java.time.LocalDate

sealed interface BalanceEvent {
    /** [date] is one of the state's choices. */
    data class OnUntilChange(val date: LocalDate) : BalanceEvent
}
