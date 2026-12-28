package com.spgrvl.kissos.accounts

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.legacy.data.model.AccountData
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class AccountsState(
    val baseCurrency: String,
    val period: TimePeriod,
    val accountsData: ImmutableList<AccountData>,
    val totalBalanceWithExcluded: String,
    val totalBalanceWithExcludedText: String,
    val totalBalanceWithoutExcluded: String,
    val totalBalanceWithoutExcludedText: String,
    val reorderVisible: Boolean,
    val compactAccountsModeEnabled: Boolean,
    val hideTotalBalance: Boolean,
)
