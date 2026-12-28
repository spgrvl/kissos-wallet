package com.spgrvl.kissos.domain.category

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Income
import com.spgrvl.kissos.data.repository.TransactionRepository
import java.time.Duration
import javax.inject.Inject

/** The categories the user picks most, to show first when they add an expense or an income. */
class FrequentCategories @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val timeProvider: TimeProvider,
) {
    /** @return [categories] with the ones used most lately first, and the rest in the order they were in. */
    suspend fun sort(categories: List<Category>, type: TransactionType): List<Category> {
        val now = timeProvider.utcNow()
        val uses = transactionRepository.findAllBetween(now - LATELY, now)
            .filter { if (type == TransactionType.INCOME) it is Income else it is Expense }
            .mapNotNull { it.category }
            .groupingBy { it }
            .eachCount()
        return categories.sortedByDescending { uses[it.id] ?: 0 }
    }

    private companion object {
        val LATELY: Duration = Duration.ofDays(90)
    }
}
