package com.spgrvl.kissos.exchangerates.data

import androidx.compose.runtime.Immutable

private const val SmallestShown = 0.01
private const val More = 100
private const val MostUnits = 1_000_000

@Suppress("DataClassFunctions")
@Immutable
data class RateUi(
    val currency: String,
    /** How much of the main currency one of it is. */
    val value: Double,
    /** Set by the user, so it stays the same. */
    val isManual: Boolean,
    /** Whether one of the accounts has it. */
    val isUsed: Boolean,
)

/** How many of a currency to compare: 100 yen are an amount to look at, 1 yen isn't. */
fun unitsFor(value: Double): Int {
    var units = 1
    while (value > 0 && value * units < SmallestShown && units < MostUnits) units *= More
    return units
}
