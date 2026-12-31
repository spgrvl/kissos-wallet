package com.spgrvl.kissos.search

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.legacy.data.AppBaseData
import kotlinx.collections.immutable.ImmutableList
import java.time.YearMonth

@Immutable
data class SearchState(
    val searchQuery: String,
    /** Null until the first search is done. */
    val results: SearchResults?,
)

@Immutable
data class SearchResults(
    val baseData: AppBaseData,
    /** What to show before anything is typed. */
    val latest: ImmutableList<Transaction>,
    val months: ImmutableList<FoundMonth>,
    /** Not paid yet, only the next one of those that repeat. */
    val waiting: ImmutableList<Transaction>,
) {
    val count: Int get() = months.sumOf { it.transactions.size }
    val income: Double get() = months.sumOf { it.income }
    val expenses: Double get() = months.sumOf { it.expenses }
}

/** What was found in one month, with its totals in the main currency. */
@Immutable
data class FoundMonth(
    val month: YearMonth,
    val income: Double,
    val expenses: Double,
    val transactions: ImmutableList<Transaction>,
)
