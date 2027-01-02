package com.spgrvl.kissos.home

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.home.customerjourney.CustomerJourneyCardModel
import com.spgrvl.kissos.legacy.data.model.TimePeriod

sealed interface HomeEvent {
    data object BalanceClick : HomeEvent
    data object HiddenBalanceClick : HomeEvent
    data object HiddenIncomeClick : HomeEvent
    data class SetShowAll(val showAll: Boolean) : HomeEvent

    data class SetPeriod(val period: TimePeriod) : HomeEvent

    data class SkipAllPlanned(val transactions: List<Transaction>) : HomeEvent

    data class DismissCustomerJourneyCard(val card: CustomerJourneyCardModel) : HomeEvent

    data object SelectNextMonth : HomeEvent
    data object SelectPreviousMonth : HomeEvent
}
