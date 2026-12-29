package com.spgrvl.kissos.balance

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.wallet.domain.deprecated.logic.WaitingAmount
import kotlinx.collections.immutable.ImmutableList
import java.time.LocalDate

@Suppress("DataClassDefaultValues")
@Immutable
data class BalanceState(
    val currency: String,
    val forecast: BalanceForecast,
    /** The last day that counts. */
    val until: LocalDate,
    /** The last days of this month and the next ones. */
    val choices: ImmutableList<LocalDate>,
    val waiting: ImmutableList<WaitingAmount>,
    val accounts: ImmutableList<Account>,
    val categories: ImmutableList<Category>,
    val showAccountColors: Boolean = false,
)
