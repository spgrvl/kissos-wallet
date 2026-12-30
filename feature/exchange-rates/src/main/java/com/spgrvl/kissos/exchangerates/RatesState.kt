package com.spgrvl.kissos.exchangerates

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.exchangerates.data.RateUi
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class RatesState(
    val baseCurrency: String,
    val rates: ImmutableList<RateUi>,
) {
    /** The ones the user has money in, or set themselves. */
    val used: List<RateUi>
        get() = rates.filter { it.isUsed || it.isManual }
}
