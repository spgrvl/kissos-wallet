package com.spgrvl.kissos.legacy.utils

import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import java.util.Currency
import java.util.Locale

/** Null for crypto: the phone takes any three letters, but it has a name only for the ones it knows. */
fun countryCurrencyName(code: String, locale: Locale): String? =
    runCatching { Currency.getInstance(code).getDisplayName(locale) }.getOrNull()?.takeIf { it != code }

/** In the user's language, e.g. "Δολάριο ΗΠΑ"; crypto has only its own name. */
fun currencyName(code: String, locale: Locale): String =
    countryCurrencyName(code, locale)?.replaceFirstChar { it.titlecase(locale) }
        ?: KissosCurrency.fromCode(code)?.name
        ?: code
