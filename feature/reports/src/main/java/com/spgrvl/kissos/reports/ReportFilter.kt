package com.spgrvl.kissos.reports

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.utils.forSearch
import java.util.UUID

/** Which transactions a report is about. No accounts or categories means all of them. */
@Suppress("DataClassDefaultValues", "DataClassFunctions")
@Immutable
data class ReportFilter(
    val period: TimePeriod,
    val types: Set<TransactionType> = DefaultTypes,
    /** Whether transfers between the user's accounts add up with what was received and spent. */
    val countTransfers: Boolean = false,
    val accounts: Set<UUID> = emptySet(),
    /** The null one is for transactions without a category. */
    val categories: Set<UUID?> = emptySet(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val includedWords: List<String> = emptyList(),
    val excludedWords: List<String> = emptyList(),
    val includedTags: List<TagId> = emptyList(),
    val excludedTags: List<TagId> = emptyList(),
) {
    /** Whether anything but the period was chosen. */
    val isChanged: Boolean
        get() = this != ReportFilter(period)

    companion object {
        val DefaultTypes = setOf(TransactionType.INCOME, TransactionType.EXPENSE)
    }
}

/** What the filter looks at in a transaction, with the amount in the main currency. */
internal data class ReportItem(
    val type: TransactionType,
    val accounts: List<UUID>,
    val category: UUID?,
    val amount: Double,
    val text: String,
    val tags: Set<TagId>,
)

/** Everything but the period. */
internal fun ReportFilter.matches(item: ReportItem): Boolean =
    item.type in types && matchesPlace(item) && matchesAmount(item.amount) && matchesWords(item) &&
        matchesTags(item.tags)

private fun ReportFilter.matchesPlace(item: ReportItem): Boolean =
    (accounts.isEmpty() || item.accounts.any { it in accounts }) &&
        // A transfer isn't spent on anything
        (categories.isEmpty() || item.type == TransactionType.TRANSFER || item.category in categories)

private fun ReportFilter.matchesAmount(amount: Double): Boolean =
    (minAmount == null || amount >= minAmount) && (maxAmount == null || amount <= maxAmount)

private fun ReportFilter.matchesWords(item: ReportItem): Boolean {
    val text = item.text.forSearch()
    return (includedWords.isEmpty() || includedWords.any { it.forSearch() in text }) &&
        excludedWords.none { it.forSearch() in text }
}

private fun ReportFilter.matchesTags(tags: Set<TagId>): Boolean =
    (includedTags.isEmpty() || includedTags.any { it in tags }) && excludedTags.none { it in tags }

/** The words typed with commas between them. */
internal fun String.toWords(): List<String> = split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
