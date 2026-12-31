package com.spgrvl.kissos.planned.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.PlannedPaymentRuleDao
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.dao.write.WritePlannedPaymentRuleDao
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.PlannedPaymentRule
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.domain.deprecated.logic.AccountCreator
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.deprecated.logic.CategoryCreator
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PlannedPaymentsGenerator
import com.spgrvl.kissos.wallet.domain.deprecated.logic.firstDateFrom
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDateTime
import javax.inject.Inject

@Stable
@HiltViewModel
class EditPlannedViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val settingsDao: SettingsDao,
    private val nav: Navigation,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val plannedPaymentsGenerator: PlannedPaymentsGenerator,
    private val categoryCreator: CategoryCreator,
    private val accountCreator: AccountCreator,
    private val accountsAct: AccountsAct,
    private val plannedPaymentRuleWriter: WritePlannedPaymentRuleDao,
    private val transactionRepository: TransactionRepository,
    private val timeConverter: TimeConverter,
    private val timeProvider: TimeProvider,
) : ComposeViewModel<EditPlannedScreenState, EditPlannedScreenEvent>() {

    private var transactionType by mutableStateOf(TransactionType.EXPENSE)
    private var nextPayment by mutableStateOf<LocalDateTime?>(null)
    private var intervalN by mutableStateOf<Int?>(null)
    private var intervalType by mutableStateOf<IntervalType?>(null)
    private var oneTime by mutableStateOf(false)
    private var title by mutableStateOf<String?>(null)
    private var description by mutableStateOf<String?>(null)
    private var account by mutableStateOf<Account?>(null)
    private var category by mutableStateOf<Category?>(null)
    private var amount by mutableDoubleStateOf(0.0)
    private var currency by mutableStateOf("")
    private var categories by mutableStateOf<ImmutableList<Category>>(persistentListOf())
    private var accounts by mutableStateOf<ImmutableList<Account>>(persistentListOf())
    private var loadedScreen by mutableStateOf<EditPlannedScreen?>(null)

    private var loadedRule: PlannedPaymentRule? = null
    private var editMode = false

    // Every change of a saved payment is saved, and two at once would make its next ones twice
    private val saving = Mutex()

    @Composable
    override fun uiState(): EditPlannedScreenState = EditPlannedScreenState(
        screen = loadedScreen,
        currency = currency,
        categories = categories,
        accounts = accounts,
        transactionType = transactionType,
        nextPayment = nextPayment,
        intervalN = intervalN,
        intervalType = intervalType,
        oneTime = oneTime,
        account = account,
        category = category,
        amount = amount,
        title = title,
        description = description,
    )

    override fun onEvent(event: EditPlannedScreenEvent) {
        when (event) {
            is EditPlannedScreenEvent.OnSave -> save()
            is EditPlannedScreenEvent.OnDelete -> delete()
            is EditPlannedScreenEvent.OnCreateAccount -> createAccount(event.data)
            is EditPlannedScreenEvent.OnCreateCategory -> createCategory(event.data)
            is EditPlannedScreenEvent.OnEditCategory -> editCategory(event.updatedCategory)
            is EditPlannedScreenEvent.OnSetTransactionType -> change { transactionType = event.newTransactionType }
            is EditPlannedScreenEvent.OnDescriptionChanged -> change { description = event.newDescription }
            is EditPlannedScreenEvent.OnAmountChanged -> change { amount = event.newAmount }
            is EditPlannedScreenEvent.OnTitleChanged -> change { title = event.newTitle }
            is EditPlannedScreenEvent.OnCategoryChanged -> change { category = event.newCategory }
            is EditPlannedScreenEvent.OnAccountChanged -> change {
                account = event.newAccount
                viewModelScope.launch { updateCurrency(event.newAccount) }
            }

            is EditPlannedScreenEvent.OnNextPaymentChanged -> change {
                nextPayment = event.date
                startFromNext()
            }

            is EditPlannedScreenEvent.OnRepeatChanged -> change {
                oneTime = event.oneTime
                intervalN = event.intervalN
                intervalType = event.intervalType
                startFromNext()
            }
        }
    }

    private fun change(update: () -> Unit) {
        // Not loaded yet
        if (loadedScreen == null) return
        update()
        saveIfEditMode()
    }

    private fun startFromNext() {
        loadedRule = loadedRule().copy(startDate = with(timeConverter) { nextPayment?.toUTC() })
    }

    fun start(screen: EditPlannedScreen) {
        // Drawn again, e.g. after the app lock: what's filled in stays
        if (loadedScreen === screen) return
        loadedScreen = null
        viewModelScope.launch {
            editMode = screen.plannedPaymentRuleId != null
            accounts = accountsAct(Unit)
            categories = categoryRepository.findAll().toImmutableList()

            val savedRule = screen.plannedPaymentRuleId?.let {
                ioThread { plannedPaymentRuleDao.findById(it)?.toLegacyDomain() }
            }
            if (accounts.isEmpty() || (editMode && savedRule == null)) {
                nav.back()
                return@launch
            }

            display(
                savedRule ?: PlannedPaymentRule(
                    startDate = null,
                    intervalN = 1,
                    intervalType = IntervalType.MONTH,
                    oneTime = false,
                    type = screen.type,
                    amount = screen.amount ?: 0.0,
                    accountId = screen.accountId ?: accounts.first().id,
                    categoryId = screen.categoryId,
                    title = screen.title,
                    description = screen.description
                )
            )
            loadedScreen = screen
        }
    }

    private suspend fun display(rule: PlannedPaymentRule) {
        loadedRule = rule
        transactionType = rule.type
        nextPayment = nextPayment(rule)?.let { with(timeConverter) { it.toLocalDateTime() } }
        intervalN = rule.intervalN
        intervalType = rule.intervalType
        oneTime = rule.oneTime
        title = rule.title
        description = rule.description
        val selectedAccount = accounts.find { it.id == rule.accountId } ?: accounts.first()
        account = selectedAccount
        category = categories.find { it.id.value == rule.categoryId }
        amount = rule.amount
        updateCurrency(selectedAccount)
    }

    private suspend fun nextPayment(rule: PlannedPaymentRule): Instant? = ioThread {
        transactionRepository.findAllByRecurringRuleId(rule.id)
            .filter { !it.settled }
            .minOfOrNull { it.time }
    } ?: rule.firstDateFrom(timeProvider.utcNow())

    private suspend fun updateCurrency(account: Account) {
        currency = account.currency ?: baseCurrency()
    }

    private suspend fun baseCurrency(): String = ioThread { settingsDao.findFirst().currency }

    private fun saveIfEditMode() {
        if (editMode) {
            save(false)
        }
    }

    private fun save(closeScreen: Boolean = true) {
        val rule = ruleToSave() ?: return
        val next = with(timeConverter) { nextPayment?.toUTC() } ?: return
        loadedRule = rule

        viewModelScope.launch {
            saving.withLock {
                ioThread {
                    plannedPaymentRuleWriter.save(rule.toEntity())
                    plannedPaymentsGenerator.generate(rule, next)
                }
            }
            if (closeScreen) {
                nav.back()
            }
        }
    }

    private fun ruleToSave(): PlannedPaymentRule? {
        val repeats = (intervalN ?: 0) > 0 && intervalType != null
        val accountId = account?.id
        val isComplete = loadedScreen != null && amount > 0 && nextPayment != null && (oneTime || repeats)
        if (accountId == null || !isComplete) return null
        return loadedRule().copy(
            type = transactionType,
            intervalN = intervalN ?: 1,
            intervalType = intervalType ?: IntervalType.MONTH,
            oneTime = oneTime,
            categoryId = category?.id?.value,
            accountId = accountId,
            title = title?.trim(),
            description = description?.trim(),
            amount = amount,
            isSynced = false
        )
    }

    private fun delete() {
        viewModelScope.launch {
            saving.withLock {
                ioThread {
                    loadedRule?.let {
                        plannedPaymentRuleWriter.deleteById(it.id)
                        transactionRepository.deletedByRecurringRuleIdAndNoDateTime(
                            recurringRuleId = it.id
                        )
                    }
                }
            }
            nav.back()
        }
    }

    private fun createCategory(data: CreateCategoryData) {
        viewModelScope.launch {
            categoryCreator.createCategory(data) {
                categories = categoryRepository.findAll().toImmutableList()

                onEvent(EditPlannedScreenEvent.OnCategoryChanged(it))
            }
        }
    }

    private fun editCategory(updatedCategory: Category) {
        viewModelScope.launch {
            categoryCreator.editCategory(updatedCategory) {
                categories = categoryRepository.findAll().toImmutableList()
            }
        }
    }

    private fun createAccount(data: CreateAccountData) {
        viewModelScope.launch {
            accountCreator.createAccount(data) {
                accounts = accountsAct(Unit)
            }
        }
    }

    private fun loadedRule() = loadedRule ?: error("Loaded transaction is null")
}
