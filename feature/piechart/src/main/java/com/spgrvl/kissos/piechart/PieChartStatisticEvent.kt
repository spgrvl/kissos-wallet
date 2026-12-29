package com.spgrvl.kissos.piechart

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.navigation.PieChartStatisticScreen

sealed interface PieChartStatisticEvent {
    data class OnStart(val screen: PieChartStatisticScreen) : PieChartStatisticEvent
    data object OnSelectNextMonth : PieChartStatisticEvent
    data object OnSelectPreviousMonth : PieChartStatisticEvent
    data class OnSetPeriod(val timePeriod: TimePeriod) : PieChartStatisticEvent

    /** Income or expenses. */
    data class OnSetType(val type: TransactionType) : PieChartStatisticEvent

    data class OnShowMonthModal(val timePeriod: TimePeriod?) : PieChartStatisticEvent
}
