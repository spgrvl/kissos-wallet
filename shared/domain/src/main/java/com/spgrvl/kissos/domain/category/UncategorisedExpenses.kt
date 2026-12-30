package com.spgrvl.kissos.domain.category

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.repository.MerchantRepository
import com.spgrvl.kissos.data.repository.ReceiptRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.DetectedPayments.Companion.normalisedPayee
import java.time.Instant
import javax.inject.Inject

/**
 * Expenses with the same name, e.g. all from one shop.
 *
 * @param name null for the ones without a name, which have nothing in common
 * @param expenses the latest first
 */
data class ShopExpenses(val name: String?, val expenses: List<Expense>)

/** Expenses that aren't in a category, whether the user, a receipt or a bank notification added them. */
class UncategorisedExpenses @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val detectedPayments: DetectedPayments,
    private val receiptRepository: ReceiptRepository,
    private val merchantRepository: MerchantRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun find(from: Instant, to: Instant): List<Expense> =
        transactionRepository.findAllUnspecifiedAndTypeAndBetween(TransactionType.EXPENSE, from, to)
            .filterIsInstance<Expense>()
            .filter { it.settled && !it.metadata.isStartingAmount }

    /**
     * Puts expenses in a category. The ones that were put in one meanwhile, or deleted, stay as they are.
     *
     * @param remember whether the next payments and receipts from the same shop go in this category too
     * @return the ones that changed
     */
    suspend fun setCategory(
        ids: List<TransactionId>,
        category: CategoryId,
        remember: Boolean,
    ): List<TransactionId> {
        val expenses = transactionRepository.findByIds(ids)
            .filterIsInstance<Expense>()
            .filter { it.category == null }
        transactionRepository.saveMany(expenses.map { it.copy(category = category) })
        if (remember) expenses.forEach { remember(it, category) }
        return expenses.map { it.id }
    }

    /**
     * Takes expenses out of the category they were just put in.
     *
     * @param remembered whether the shop was remembered too, and has to be forgotten
     */
    suspend fun undo(ids: List<TransactionId>, category: CategoryId, remembered: Boolean) {
        val expenses = transactionRepository.findByIds(ids)
            .filterIsInstance<Expense>()
            .filter { it.category == category }
        transactionRepository.saveMany(expenses.map { it.copy(category = null) })
        if (remembered) expenses.forEach { remember(it, category = null) }
    }

    private suspend fun remember(expense: Expense, category: CategoryId?) {
        expense.title?.value?.let { title ->
            detectedPayments.learnShop(detectedPayments.findByTransaction(expense.id.value), title, category?.value)
        }
        // Only for the shops the user chose to remember when they scanned a receipt
        receiptRepository.findByTransactionId(expense.id)?.merchantAfm
            ?.let { merchantRepository.findByAfm(it) }
            ?.let { merchantRepository.save(it.copy(defaultCategory = category, updatedAt = timeProvider.utcNow())) }
    }

    companion object {
        /** The shops with the most expenses first, and the ones without a name last. */
        fun byShop(expenses: List<Expense>): List<ShopExpenses> = expenses
            .groupBy { expense -> expense.title?.value?.let(::normalisedPayee) }
            .map { (shop, all) -> ShopExpenses(name = shop?.let { all.first().title?.value }, expenses = all) }
            .sortedWith(compareBy<ShopExpenses> { it.name == null }.thenByDescending { it.expenses.size })
    }
}
