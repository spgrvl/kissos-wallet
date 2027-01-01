package com.spgrvl.kissos.home

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.legacy.TransactionHistoryItem
import com.spgrvl.kissos.home.customerjourney.CustomerJourneyCardModel
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.wallet.domain.pure.data.IncomeExpensePair
import kotlinx.collections.immutable.ImmutableList
import java.math.BigDecimal

@Immutable
data class HomeState(
    /** Nothing has been read yet, so there are no amounts to show. */
    val loading: Boolean,
    val name: String,

    val period: TimePeriod,
    val baseData: AppBaseData,

    val history: ImmutableList<TransactionHistoryItem>,
    val stats: IncomeExpensePair,

    val balance: BigDecimal,

    val upcoming: ImmutableList<Transaction>,
    val overdue: ImmutableList<Transaction>,
    /** What [upcoming] and [overdue] payments add up to in the main currency. */
    val waitingPayments: Double,

    val customerJourneyCards: ImmutableList<CustomerJourneyCardModel>,
    val showBalance: Boolean,
    val hideBalance: Boolean,
    val hideIncome: Boolean,
    /** All of the month's transactions, not only the latest. */
    val showAll: Boolean,
)
