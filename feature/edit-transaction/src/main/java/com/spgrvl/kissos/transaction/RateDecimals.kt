package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import kotlin.math.ceil
import kotlin.math.log10

private const val SmallRate = 0.1
private const val DigitsAfterFirst = 2
internal const val MaxRateDecimals = 12

/** Decimals that keep a small rate readable: 1 ¥ = 0.00620 €, not 0.01 €. */
internal fun rateDecimals(rate: Double, toCurrency: String): Int {
    val usual = KissosCurrency.getDecimalPlaces(toCurrency)
    if (rate <= 0.0 || rate >= SmallRate) return usual
    return (ceil(-log10(rate)).toInt() + DigitsAfterFirst).coerceIn(usual, MaxRateDecimals)
}
