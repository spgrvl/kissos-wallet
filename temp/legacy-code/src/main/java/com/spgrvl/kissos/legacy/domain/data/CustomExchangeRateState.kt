package com.spgrvl.kissos.wallet.domain.data

import androidx.compose.runtime.Immutable

@Immutable
data class CustomExchangeRateState(
    val showCard: Boolean = false,
    val toCurrencyCode: String? = null,
    val fromCurrencyCode: String? = null,
    val exchangeRate: Double = 1.0,
    val convertedAmount: Double? = null,
    /** There is no rate between the two currencies on this phone yet, so [exchangeRate] means nothing. */
    @Suppress("DataClassDefaultValues")
    val isMissing: Boolean = false,
)
