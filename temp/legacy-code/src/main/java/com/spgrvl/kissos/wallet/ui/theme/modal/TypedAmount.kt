package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.data.model.util.roundTo
import java.util.Currency

private const val UsualDecimals = 2

/** An amount as it was typed, so that going to another currency and back doesn't change it. */
@Immutable
internal class TypedAmount(private val amount: Double, private val currency: String) {
    /**
     * @param rates how much one of the main currency is in each of the others, and 1 for itself
     * @return null when a rate isn't known
     */
    fun inCurrency(other: String, rates: Map<String, Double>): Double? {
        val from = rates[currency]
        val to = rates[other]
        return when {
            other == currency -> amount
            from == null || to == null -> null
            else -> (amount / from * to).roundTo(decimals(other))
        }
    }

    private fun decimals(code: String): Int =
        runCatching { Currency.getInstance(code).defaultFractionDigits }.getOrNull()?.takeIf { it >= 0 }
            ?: UsualDecimals
}
