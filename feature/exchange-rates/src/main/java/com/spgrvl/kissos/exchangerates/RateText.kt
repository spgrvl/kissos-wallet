package com.spgrvl.kissos.exchangerates

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.spgrvl.kissos.exchangerates.data.unitsFor
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

private const val Digits = 2
private const val MoreDigits = 4

/** Null for crypto: the phone takes any three letters, but it has a name only for the ones it knows. */
internal fun countryCurrencyName(code: String, locale: Locale): String? =
    runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrNull()?.takeIf { it != code }

/** In the user's language, e.g. "Δολάριο ΗΠΑ"; crypto has only its own name. */
internal fun currencyName(code: String, locale: Locale): String =
    countryCurrencyName(code, locale)?.replaceFirstChar { it.titlecase(locale) }
        ?: KissosCurrency.fromCode(code)?.name
        ?: code

/** E.g. "1 $ = 0,92 €" or "100 JP¥ = 0,61 €". */
@Composable
internal fun comparison(currency: String, value: Double, baseCurrency: String): String {
    val units = unitsFor(value)
    return "${rateMoney(units.toDouble(), currency)} = ${rateMoney(value * units, baseCurrency)}"
}

/** An amount without the zeros at its end, unless it's a normal price. */
@Composable
internal fun rateMoney(amount: Double, currency: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val number = NumberFormat.getNumberInstance(locale).apply {
        val isWhole = amount % 1 == 0.0
        minimumFractionDigits = if (isWhole) 0 else Digits
        maximumFractionDigits = if (amount < 1) MoreDigits else Digits
    }.format(amount)
    return CurrencyDisplay.format(number, currency, locale)
}
