package com.spgrvl.kissos.onboarding

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.navigation.OnboardingScreen
import com.spgrvl.kissos.onboarding.steps.OnboardingAccounts
import com.spgrvl.kissos.onboarding.steps.OnboardingSetCurrency
import com.spgrvl.kissos.onboarding.steps.OnboardingSplash
import com.spgrvl.kissos.onboarding.steps.OnboardingWelcome
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel

@Composable
fun BoxWithConstraintsScope.OnboardingScreen(screen: OnboardingScreen) {
    val viewModel: OnboardingViewModel = viewModel()

    val state by viewModel.state
    val uiState = viewModel.uiState()

    onScreenStart {
        viewModel.start(screen = screen)
    }

    UI(step = state, uiState = uiState, onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    step: OnboardingState,
    uiState: OnboardingDetailState,
    onEvent: (OnboardingEvent) -> Unit,
) {
    when (step) {
        OnboardingState.SPLASH -> OnboardingSplash()

        OnboardingState.WELCOME -> OnboardingWelcome(
            selected = uiState.language,
            onSelect = { onEvent(OnboardingEvent.SelectLanguage(it)) },
            onNext = { onEvent(OnboardingEvent.WelcomeNext(it)) }
        )

        OnboardingState.CURRENCY -> OnboardingSetCurrency(
            selected = uiState.currency,
            onSelect = { onEvent(OnboardingEvent.SelectCurrency(it)) },
            onRestoreBackup = { onEvent(OnboardingEvent.RestoreBackup) },
            onNext = { onEvent(OnboardingEvent.CurrencyNext) }
        )

        OnboardingState.ACCOUNTS -> OnboardingAccounts(
            baseCurrency = uiState.currency.code,
            accounts = uiState.accounts,
            onToggle = { onEvent(OnboardingEvent.ToggleAccount(it)) },
            onSetBalance = { index, balance ->
                onEvent(OnboardingEvent.SetAccountBalance(index, balance))
            },
            onAddAccount = { onEvent(OnboardingEvent.AddAccount(it)) },
            onFinish = { onEvent(OnboardingEvent.Finish) }
        )
    }
}
