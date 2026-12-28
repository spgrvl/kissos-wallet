package com.spgrvl.kissos.search

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.legacy.utils.forSearch
import java.util.Locale

/** Whether each of the [words] is in its name, note or category, or is how its amount starts. */
internal fun Transaction.matches(words: List<String>, categoryName: String?): Boolean {
    val text = listOfNotNull(title, description, categoryName).joinToString(" ").forSearch()
    // 1234.50 and 1.234.50: a decimal comma in the search is a dot by now
    val amounts = listOf("%.2f", "%,.2f").map { String.format(Locale.US, it, amount).replace(',', '.') }
    return words.all { word -> word in text || amounts.any { it.startsWith(word) } }
}

/** A payment that repeats is made years ahead: only its next one. */
internal fun List<Transaction>.nextOfEach(): List<Transaction> = filter { it.dateTime == null }
    .sortedBy { it.dueDate }
    .distinctBy { it.recurringRuleId ?: it.id }
