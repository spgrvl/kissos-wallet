package com.spgrvl.kissos.exchangerates

sealed interface RatesEvent {
    /** Sets what one of [currency] is in the main currency. It stays until it's changed. */
    data class SetRate(val currency: String, val value: Double) : RatesEvent

    data class UseAutomatic(val currency: String) : RatesEvent
}
