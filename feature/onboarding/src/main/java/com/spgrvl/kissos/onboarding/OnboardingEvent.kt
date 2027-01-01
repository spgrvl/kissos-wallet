package com.spgrvl.kissos.onboarding

import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData

sealed interface OnboardingEvent {
    data class SelectLanguage(val language: AppLanguage) : OnboardingEvent

    /** Leaves the welcome screen, which also accepts the terms. */
    data class WelcomeNext(val language: AppLanguage) : OnboardingEvent
    data object RestoreBackup : OnboardingEvent

    /** Saved right away, so it also counts for data the user brings from elsewhere. */
    data class SelectCurrency(val currency: KissosCurrency) : OnboardingEvent
    data object CurrencyNext : OnboardingEvent
    data class ToggleAccount(val index: Int) : OnboardingEvent
    data class SetAccountBalance(val index: Int, val balance: Double) : OnboardingEvent
    data class AddAccount(val data: CreateAccountData) : OnboardingEvent
    data object Finish : OnboardingEvent
}
