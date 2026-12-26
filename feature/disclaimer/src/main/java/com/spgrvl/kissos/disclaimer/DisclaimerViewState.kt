package com.spgrvl.kissos.disclaimer

data class DisclaimerViewState(
    /** False only for someone who uses the app without having accepted the terms in setup. */
    val accepted: Boolean,
)

sealed interface DisclaimerViewEvent {
    data object OnAgreeClick : DisclaimerViewEvent
    data object OnBackClick : DisclaimerViewEvent
}
