package com.spgrvl.kissos.categories

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.wallet.domain.data.SortOrder
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class CategoriesScreenState(
    val period: TimePeriod,
    val baseCurrency: String,
    /** In the user's order. */
    val categories: ImmutableList<CategoryData>,
    /** Everything spent in the period, also without a category. */
    val totalExpenses: Double,
    val totalIncome: Double,
    /** How many expenses of the period aren't in a category. */
    val uncategorised: Int,
    val sortOrder: SortOrder,
    val compactCategoriesModeEnabled: Boolean,
    val showCategorySearchBar: Boolean,
    val searchQuery: String,
)
