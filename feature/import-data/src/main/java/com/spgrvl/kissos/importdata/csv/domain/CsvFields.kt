package com.spgrvl.kissos.importdata.csv.domain

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.model.TransactionType
import java.util.UUID

@Suppress("DataClassFunctions")
data class CSVRow(val values: List<String>) {
    /** The text in a column; empty when there's no such column. */
    fun value(column: Int?): String = column?.let(values::getOrNull).orEmpty()
}

/** Which column of the file has what. A null column isn't in the file. */
@Suppress("DataClassDefaultValues")
@Immutable
data class CsvFields(
    val amount: Int? = null,
    /** The amounts of some files have no decimal point, e.g. 2460 for 24.60. */
    val amountMultiplier: Double = 1.0,
    val typeFrom: TypeFrom = TypeFrom.Sign,
    val type: Int? = null,
    /** What each text of the type's column means, when the user said so. */
    val typeWords: Map<String, TransactionType> = emptyMap(),
    val date: Int? = null,
    val dateOrder: DateOrder = DateOrder.DayFirst,
    val account: Int? = null,
    /** Where everything goes when the file doesn't say. */
    val singleAccount: UUID? = null,
    val accountCurrency: Int? = null,
    val toAccount: Int? = null,
    val toAccountCurrency: Int? = null,
    val toAmount: Int? = null,
    val toAmountMultiplier: Double = 1.0,
    val category: Int? = null,
    val title: Int? = null,
    val description: Int? = null,
)

/** How to tell what was received from what was spent. */
enum class TypeFrom { Sign, Column, AllExpenses }

enum class DateOrder { DayFirst, MonthFirst }
