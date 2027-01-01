package com.spgrvl.kissos.importdata.csv.domain

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.legacy.utils.forSearch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

private const val DecimalDigitsOfThousands = 3
private const val Century = 2000
private const val YearDigits = 4
private const val Noon = 12
private val Minus = listOf('-', '−', '–')

// region Amount
private val Number = Regex("""\d[\d.,'’\s\u00A0\u202F]*|(?<!\p{L})[.,]\d+""")

/** What's written before the cents in a column: 1,100 is a thousand in some files, and one and a bit in others. */
internal fun decimalPoint(values: List<String>): Char? = values.firstNotNullOfOrNull { value ->
    val number = value.number() ?: return@firstNotNullOfOrNull null
    val last = number.lastOrNull { it == '.' || it == ',' } ?: return@firstNotNullOfOrNull null
    val other = if (last == '.') ',' else '.'
    val digitsAfter = number.length - 1 - number.lastIndexOf(last)
    when {
        other in number -> last
        // 1.100.000
        number.count { it == last } > 1 -> other
        digitsAfter != DecimalDigitsOfThousands || number.startsWith("0") -> last
        else -> null
    }
}

private fun String.number(): String? =
    Number.find(this)?.value?.filter { it.isDigit() || it == '.' || it == ',' }?.trimEnd('.', ',')

/** The amount without its sign, or null when it isn't a number. */
internal fun parseAmount(value: String, multiplier: Double = 1.0, decimalPoint: Char? = null): Double? {
    val number = value.number() ?: return null
    val point = decimalPoint(listOf(value)) ?: decimalPoint
    return number
        .filter { it.isDigit() || it == point }
        .replace(',', '.')
        .toDoubleOrNull()
        ?.let { (it.toBigDecimal() * multiplier.toBigDecimal()).toDouble() }
}

internal fun isNegative(value: String): Boolean {
    val text = value.trim()
    val isInBrackets = text.startsWith('(') && text.endsWith(')')
    return isInBrackets || Minus.any { it == text.lastOrNull() || it in text.substringBefore(text.firstDigit()) }
}

private fun String.firstDigit(): String = firstOrNull { it.isDigit() }?.toString().orEmpty()
// endregion

// region Type
private val TransferWords = listOf("transfer", "μεταφορ")
private val ExpenseWords = listOf("expense", "spent", "debit", "withdraw", "payment", "εξοδ", "χρεωσ", "αναληψ")
private val IncomeWords = listOf("income", "received", "credit", "deposit", "εσοδ", "πιστωσ", "καταθεσ")

/** What a text like "Income" or "Χρέωση" means; null when it's something else. */
internal fun guessType(value: String): TransactionType? {
    val text = value.forSearch()
    return when {
        TransferWords.any { it in text } -> TransactionType.TRANSFER
        ExpenseWords.any { it in text } -> TransactionType.EXPENSE
        IncomeWords.any { it in text } -> TransactionType.INCOME
        value.trim() == "+" -> TransactionType.INCOME
        value.trim() in Minus.map { it.toString() } -> TransactionType.EXPENSE
        value.any { it.isLetter() } -> null
        else -> typeOfSign(value)
    }
}

private fun typeOfSign(value: String): TransactionType? = when {
    (parseAmount(value) ?: 0.0) == 0.0 -> null
    isNegative(value) -> TransactionType.EXPENSE
    else -> TransactionType.INCOME
}

internal fun CSVRow.type(fields: CsvFields): TransactionType? = when (fields.typeFrom) {
    TypeFrom.Sign -> typeOfSign(value(fields.amount))
    TypeFrom.AllExpenses -> TransactionType.EXPENSE
    TypeFrom.Column -> value(fields.type).let { fields.typeWords[it] ?: guessType(it) }
}
// endregion

// region Date
private val NumericDate = Regex("""^(\d{1,4})[/.\-](\d{1,2})[/.\-](\d{1,4})(?!\d)""")
private val Time = Regex("""(\d{1,2}):(\d{2})(?::(\d{2}))?(?:\.\d+)?\s*([ap]\.?m|[πμ]\.?μ)?""", RegexOption.IGNORE_CASE)
private val NamedMonths = listOf("d MMM yyyy", "MMM d yyyy", "yyyy MMM d", "yyyy d MMM", "d MMMM yyyy", "MMMM d yyyy")
private val MonthLocales = listOf(Locale.ENGLISH, Locale.forLanguageTag("el"))

/** E.g. 28/12/2026, 2026-12-28 10:15:00 or 28 Dec 2026; [order] matters only when the year isn't first. */
internal fun parseDate(value: String, order: DateOrder): LocalDateTime? {
    val text = value.trim()
    val time = Time.find(text)
    val date = numericDate(text, order) ?: namedDate(text.substring(0, time?.range?.first ?: text.length))
    return date?.atTime(time?.toTime() ?: LocalTime.MIDNIGHT)
}

private fun numericDate(text: String, order: DateOrder): LocalDate? {
    val (first, second, third) = NumericDate.find(text)?.destructured ?: return null
    val isYearFirst = first.length == YearDigits
    return if (isYearFirst) {
        // Nobody writes the day before the month here, so it's only for the ones that can't be read otherwise
        date(first, second, third) ?: date(first, third, second)
    } else {
        val year = if (third.length == YearDigits) third else (Century + third.toInt()).toString()
        if (order == DateOrder.DayFirst) date(year, second, first) else date(year, first, second)
    }
}

private fun date(year: String, month: String, day: String): LocalDate? =
    runCatching { LocalDate.of(year.toInt(), month.toInt(), day.toInt()) }.getOrNull()

private fun namedDate(text: String): LocalDate? {
    val cleaned = text.replace(Regex("[.,]"), " ").trim().replace(Regex("\\s+"), " ")
    if (cleaned.none { it.isLetter() } || cleaned.none { it.isDigit() }) return null
    return NamedMonths.firstNotNullOfOrNull { pattern ->
        (MonthLocales + Locale.getDefault()).firstNotNullOfOrNull { locale ->
            val format = DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter(locale)
            runCatching { LocalDate.parse(cleaned, format) }.getOrNull()
        }
    }
}

private fun MatchResult.toTime(): LocalTime? {
    val (hours, minutes, seconds) = destructured
    val half = groupValues.last()
    val isAfternoon = half.isNotEmpty() && half.first().lowercaseChar() in "pμ"
    val hour = when {
        half.isEmpty() -> hours.toInt()
        isAfternoon -> hours.toInt() % Noon + Noon
        else -> hours.toInt() % Noon
    }
    return runCatching { LocalTime.of(hour, minutes.toInt(), seconds.toIntOrNull() ?: 0) }.getOrNull()
}

/** The order the dates can only have, or null when they could be read either way. */
internal fun dateOrder(dates: List<String>): DateOrder? {
    val dayFirst = dates.count { parseDate(it, DateOrder.DayFirst) != null }
    val monthFirst = dates.count { parseDate(it, DateOrder.MonthFirst) != null }
    return when {
        dayFirst > monthFirst -> DateOrder.DayFirst
        monthFirst > dayFirst -> DateOrder.MonthFirst
        else -> null
    }
}

/** One that means something else in the other order, to ask about; null when there's none. */
internal fun unclearDate(dates: List<String>): String? = dates.firstOrNull {
    val dayFirst = parseDate(it, DateOrder.DayFirst)
    dayFirst != null && dayFirst != (parseDate(it, DateOrder.MonthFirst) ?: dayFirst)
}
// endregion
