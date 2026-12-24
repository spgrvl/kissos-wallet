package com.spgrvl.kissos.onboarding.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.db.dao.read.AccountDao
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.dao.write.WriteSettingsDao
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.LegalRepository
import com.spgrvl.kissos.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.spgrvl.kissos.legacy.datamodel.Settings
import com.spgrvl.kissos.legacy.domain.deprecated.logic.AccountCreator
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.navigation.OnboardingScreen
import com.spgrvl.kissos.onboarding.AccountChoice
import com.spgrvl.kissos.onboarding.OnboardingDetailState
import com.spgrvl.kissos.onboarding.OnboardingEvent
import com.spgrvl.kissos.onboarding.OnboardingState
import com.spgrvl.kissos.onboarding.updated
import com.spgrvl.kissos.onboarding.withBaseCurrency
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PreloadDataLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.notification.TransactionReminderLogic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import javax.inject.Inject

@Stable
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val settingsWriter: WriteSettingsDao,
    private val categoryRepository: CategoryRepository,
    private val accountCreator: AccountCreator,
    private val preloadDataLogic: PreloadDataLogic,

    // Only OnboardingRouter stuff
    nav: Navigation,
    accountDao: AccountDao,
    syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    legalRepo: LegalRepository,
    sharedPrefs: SharedPrefs,
    transactionReminderLogic: TransactionReminderLogic,
) : ComposeViewModel<OnboardingDetailState, OnboardingEvent>() {

    private val _state = mutableStateOf(OnboardingState.SPLASH)
    val state: State<OnboardingState> = _state

    private val currency = mutableStateOf(KissosCurrency.getDefault())
    private val language = mutableStateOf<AppLanguage?>(null)
    private val accounts = mutableStateOf<ImmutableList<AccountChoice>>(persistentListOf())
    private var finishing = false

    @Composable
    override fun uiState(): OnboardingDetailState = OnboardingDetailState(
        currency = currency.value,
        language = language.value,
        accounts = accounts.value,
    )

    private val router = OnboardingRouter(
        state = _state,
        nav = nav,
        accountDao = accountDao,
        sharedPrefs = sharedPrefs,
        transactionReminderLogic = transactionReminderLogic,
        syncExchangeRatesUseCase = syncExchangeRatesUseCase,
        legalRepo = legalRepo,
    )

    fun start(screen: OnboardingScreen) {
        viewModelScope.launch {
            initiateSettings()

            router.initBackHandling(screen = screen)

            router.skipCompletedSteps()

            router.splashNext()
        }
    }

    private suspend fun initiateSettings() {
        val saved = ioThread { settingsDao.findAll().firstOrNull() }
        if (saved != null) {
            // Set earlier or restored from a backup
            currency.value = KissosCurrency.fromCode(saved.currency) ?: KissosCurrency.getDefault()
            return
        }

        val defaultCurrency = KissosCurrency.getDefault()
        currency.value = defaultCurrency
        ioThread {
            settingsWriter.save(
                Settings(
                    // Follows the phone's dark mode until the user picks a theme
                    theme = Theme.AUTO,
                    name = "",
                    baseCurrency = defaultCurrency.code,
                    bufferAmount = 1000.0.toBigDecimal()
                ).toEntity()
            )
        }
    }

    override fun onEvent(event: OnboardingEvent) {
        viewModelScope.launch {
            when (event) {
                is OnboardingEvent.SelectLanguage -> language.value = event.language
                is OnboardingEvent.WelcomeNext -> welcomeNext(event.language)
                OnboardingEvent.RestoreBackup -> router.restoreBackup()
                is OnboardingEvent.SetBaseCurrency -> setBaseCurrency(event.baseCurrency)
                is OnboardingEvent.ToggleAccount -> updateAccount(event.index) {
                    it.copy(selected = !it.selected)
                }

                is OnboardingEvent.SetAccountBalance -> updateAccount(event.index) {
                    it.copy(data = it.data.copy(balance = event.balance))
                }

                is OnboardingEvent.AddAccount -> {
                    accounts.value = (accounts.value + AccountChoice(event.data, selected = true))
                        .toImmutableList()
                }

                OnboardingEvent.Finish -> finish()
            }
        }
    }

    fun importFinished(success: Boolean) {
        router.importFinished(success)
    }

    private suspend fun welcomeNext(chosen: AppLanguage) {
        if (chosen != AppLanguage.current()) {
            // The suggested accounts are named in the app's language
            accounts.value = persistentListOf()
        }
        language.value = chosen
        router.welcomeNext(chosen)
    }

    private suspend fun setBaseCurrency(new: KissosCurrency) {
        val old = currency.value
        ioThread {
            settingsWriter.save(settingsDao.findFirst().copy(currency = new.code))
        }
        currency.value = new
        accounts.value = accounts.value
            .ifEmpty { suggestedAccounts(new) }
            .withBaseCurrency(old = old.code, new = new.code)
            .toImmutableList()
        router.currencyNext(new)
    }

    /** Cash and bank are what nearly everyone has, so they start selected. */
    private fun suggestedAccounts(baseCurrency: KissosCurrency): List<AccountChoice> =
        preloadDataLogic.accountSuggestions(baseCurrency.code).mapIndexed { index, data ->
            AccountChoice(data = data, selected = index < PRESELECTED_ACCOUNTS)
        }

    private fun updateAccount(index: Int, update: (AccountChoice) -> AccountChoice) {
        accounts.value = accounts.value.updated(index, update).toImmutableList()
    }

    private suspend fun finish() {
        val selected = accounts.value.filter(AccountChoice::selected)
        if (finishing || selected.isEmpty()) return
        finishing = true

        // Categories first: once there are accounts, an interrupted setup skips this step
        ioThread {
            if (categoryRepository.findAll().isEmpty()) {
                preloadDataLogic.preloadCategories()
            }
        }
        selected.forEach { accountCreator.createAccount(it.data) {} }

        router.completeOnboarding(currency.value)
        accounts.value = persistentListOf()
        finishing = false
    }

    private companion object {
        const val PRESELECTED_ACCOUNTS = 2
    }
}
