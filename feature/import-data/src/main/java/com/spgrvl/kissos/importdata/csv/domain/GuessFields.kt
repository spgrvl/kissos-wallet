package com.spgrvl.kissos.importdata.csv.domain

import com.spgrvl.kissos.legacy.utils.forSearch

private const val RowsRead = 50

private object Names {
    val amount = listOf("amount", "ποσο", "value", "αξια", "sum", "price", "total", "συνολο")
    val date = listOf("date", "ημερομηνια", "ημ/νια", "day", "time")
    val account = listOf("account", "λογαριασμος", "wallet", "πορτοφολι", "card", "καρτα")
    val type = listOf("type", "τυπος", "ειδος", "income/expense", "εσοδο/εξοδο", "κινηση")
    val category = listOf("category", "κατηγορια")
    val title = listOf("title", "name", "payee", "merchant", "ονομα", "τιτλος", "καταστημα", "δικαιουχος")
    val description = listOf("description", "note", "memo", "comment", "περιγραφη", "σημειωση", "σχολια", "αιτιολογια")
    val currency = listOf("currency", "νομισμα")
    val toAccount = listOf("to account", "transfer account", "προς λογαριασμο", "λογαριασμος προορισμου")
    val toAmount = listOf("to amount", "receive amount", "ποσο προορισμου")
    val toCurrency = listOf("to currency", "receive currency", "to account currency")
}

/** Which column seems to have what, by their names and by what they say. The user sees and changes them. */
internal fun guessFields(columns: List<String>, rows: List<CSVRow>): CsvFields {
    val names = columns.map { it.forSearch().trim() }
    val sample = rows.take(RowsRead)
    val used = mutableSetOf<Int>()
    fun find(words: List<String>, fits: (List<String>) -> Boolean = { true }): Int? {
        val free = names.indices.filter { it !in used && fits(sample.values(it)) }
        val searched = words.map { it.forSearch() }
        val found = searched.firstNotNullOfOrNull { word -> free.firstOrNull { names[it] == word } }
            ?: searched.firstNotNullOfOrNull { word -> free.firstOrNull { word in names[it] } }
        return found?.also { used += it }
    }
    // The ones with longer names first, so that "To amount" isn't taken for the amount
    val toCurrency = find(Names.toCurrency)
    val toAccount = find(Names.toAccount)
    val toAmount = find(Names.toAmount, ::areAmounts)
    val currency = find(Names.currency)
    val date = find(Names.date, ::areDates) ?: names.indices.firstOrNull { areDates(sample.values(it)) }
    date?.let { used += it }
    val amount = find(Names.amount, ::areAmounts)
    val type = find(Names.type) { values -> values.any { guessType(it) != null } }
    return CsvFields(
        amount = amount,
        type = type,
        typeFrom = typeFrom(amounts = rows.values(amount), type = type),
        date = date,
        dateOrder = dateOrder(rows.values(date)) ?: DateOrder.DayFirst,
        account = find(Names.account),
        accountCurrency = currency,
        toAccount = toAccount,
        toAccountCurrency = toCurrency,
        toAmount = toAmount,
        category = find(Names.category),
        title = find(Names.title),
        description = find(Names.description),
    )
}

/** Amounts that are all positive don't say which ones are expenses. */
internal fun typeFrom(amounts: List<String>, type: Int?): TypeFrom = when {
    type != null -> TypeFrom.Column
    amounts.isNotEmpty() && amounts.none(::isNegative) -> TypeFrom.AllExpenses
    else -> TypeFrom.Sign
}

/** What a column says, without the empty ones. */
internal fun List<CSVRow>.values(column: Int?): List<String> =
    if (column == null) emptyList() else map { it.value(column) }.filter { it.isNotEmpty() }

internal fun areDates(values: List<String>): Boolean = values.mostly { value ->
    DateOrder.entries.any { parseDate(value, it) != null }
}

internal fun areAmounts(values: List<String>): Boolean = !areDates(values) && values.mostly { parseAmount(it) != null }

private fun List<String>.mostly(fits: (String) -> Boolean): Boolean = isNotEmpty() && count(fits) > size / 2
