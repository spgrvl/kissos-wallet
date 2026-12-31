package com.spgrvl.kissos.onboarding.viewmodel

import androidx.compose.runtime.MutableState
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.data.db.dao.read.AccountDao
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.repository.LegalRepository
import com.spgrvl.kissos.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.navigation.ImportScreen
import com.spgrvl.kissos.navigation.MainScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.navigation.OnboardingScreen
import com.spgrvl.kissos.onboarding.OnboardingState
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.deprecated.logic.notification.TransactionReminderLogic
import kotlinx.coroutines.delay

/** Moves between the setup steps: welcome → currency → accounts → the app. */
class OnboardingRouter(
    private val state: MutableState<OnboardingState>,
    private val nav: Navigation,
    private val accountDao: AccountDao,
    private val sharedPrefs: SharedPrefs,
    private val transactionReminderLogic: TransactionReminderLogic,
    private val syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    private val legalRepo: LegalRepository,
) {

    fun initBackHandling(screen: OnboardingScreen) {
        nav.onBackPressed[screen] = {
            when (state.value) {
                // do nothing, consume back
                OnboardingState.SPLASH -> true

                // let the user exit the app
                OnboardingState.WELCOME -> false

                OnboardingState.CURRENCY -> {
                    state.value = OnboardingState.WELCOME
                    true
                }

                OnboardingState.ACCOUNTS -> {
                    state.value = OnboardingState.CURRENCY
                    true
                }
            }
        }
    }

    suspend fun splashNext() {
        if (state.value == OnboardingState.SPLASH) {
            delay(1000)

            state.value = OnboardingState.WELCOME
        }
    }

    /** Continuing from the welcome screen accepts the terms it links to. */
    suspend fun welcomeNext(language: AppLanguage) {
        legalRepo.setDisclaimerAccepted(accepted = true)
        state.value = OnboardingState.CURRENCY
        // Recreates the app's screens in the chosen language
        AppLanguage.apply(language)
    }

    /**
     * Skips the welcome screen when it was completed before. Opening some screens clears this
     * ViewModel, so coming back from them starts it afresh.
     */
    suspend fun skipCompletedSteps() {
        if (state.value == OnboardingState.SPLASH &&
            AppLanguage.current() != AppLanguage.SYSTEM &&
            legalRepo.isDisclaimerAccepted()
        ) {
            state.value = OnboardingState.CURRENCY
        }
    }

    fun restoreBackup() {
        nav.navigateTo(ImportScreen(launchedFromOnboarding = true, restoreBackup = false))
    }

    fun importFinished(success: Boolean) {
        if (success) {
            state.value = OnboardingState.CURRENCY
        }
    }

    /** A restored backup brings its own accounts, so setup ends here. */
    suspend fun currencyNext(baseCurrency: KissosCurrency) {
        if (hasAccounts()) {
            completeOnboarding(baseCurrency)
        } else {
            state.value = OnboardingState.ACCOUNTS
        }
    }

    private suspend fun hasAccounts(): Boolean = ioThread { accountDao.findAll().isNotEmpty() }

    suspend fun completeOnboarding(baseCurrency: KissosCurrency) {
        sharedPrefs.putBoolean(SharedPrefs.ONBOARDING_COMPLETED, true)

        nav.resetBackStack()
        nav.navigateTo(MainScreen)

        ioThread {
            transactionReminderLogic.scheduleReminder()

            AssetCode.from(baseCurrency.code).onRight {
                syncExchangeRatesUseCase.sync(baseCurrency = it)
            }
        }

        state.value = OnboardingState.SPLASH
    }
}
