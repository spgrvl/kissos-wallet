package com.spgrvl.kissos.budgets

import com.spgrvl.kissos.budgets.model.DisplayBudget
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.legacy.data.model.FromToTimeRange
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.datamodel.Account
import kotlinx.collections.immutable.ImmutableList
import javax.annotation.concurrent.Immutable

@Immutable
data class BudgetScreenState(
    val baseCurrency: String,
    val budgets: ImmutableList<DisplayBudget>,
    val categories: ImmutableList<Category>,
    val accounts: ImmutableList<Account>,
    val categoryBudgetsTotal: Double,
    val appBudgetMax: Double,
    val totalRemainingBudget: Double,
    val period: TimePeriod?,
    /** Only when a month doesn't start on the 1st. */
    val timeRange: FromToTimeRange?,
    val reorderModalVisible: Boolean,
    val budgetModalData: BudgetModalData?,
    val savingsGoal: SavingsGoal?,
)

/** How much to always keep, and how much there is now. */
@Immutable
data class SavingsGoal(
    val goal: Double,
    val balance: Double,
)
