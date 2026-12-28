package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.legacy.utils.amountToDoubleOrNull
import com.spgrvl.kissos.legacy.utils.format
import com.spgrvl.kissos.legacy.utils.formatInputAmount
import com.spgrvl.kissos.legacy.utils.formatInt
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency

/** What the amount shows after each key: grouped like the phone's language, with the digits typed so far. */
internal object AmountTyping {
    private const val MAX = 999_999_999.0

    /** Without ",00", so that the next digit or backspace changes the euros. */
    fun start(amount: Double, currency: String): String = when {
        amount == 0.0 -> ""
        amount % 1.0 == 0.0 && amount <= MAX -> formatInt(amount.toInt())
        else -> amount.format(currency)
    }

    /** A calculation can end below zero, which isn't an amount. */
    fun calculated(result: Double, currency: String): String = start(result.coerceIn(0.0, MAX), currency)

    fun digit(amount: String, digit: String, currency: String): String = formatInputAmount(
        currency = currency,
        amount = amount,
        newSymbol = digit,
        decimalCountMax = KissosCurrency.getDecimalPlaces(currency),
    )?.takeIf { value(it) <= MAX } ?: amount

    fun decimalPoint(amount: String): String = when {
        amount.isEmpty() -> "0${localDecimalSeparator()}"
        localDecimalSeparator() in amount -> amount
        else -> amount + localDecimalSeparator()
    }

    fun backspace(amount: String, currency: String): String {
        val left = amount.dropLast(1)
        // Without decimals, the thousands have to be grouped again
        return if (left.isEmpty() || localDecimalSeparator() in amount) {
            left
        } else {
            formatInputAmount(currency = currency, amount = left, newSymbol = "").orEmpty()
        }
    }

    fun value(amount: String): Double = amount.amountToDoubleOrNull() ?: 0.0
}
