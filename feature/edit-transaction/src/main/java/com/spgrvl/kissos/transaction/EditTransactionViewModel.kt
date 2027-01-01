package com.spgrvl.kissos.transaction

import android.annotation.SuppressLint
import android.content.Context
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.Toaster
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.LoanDao
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Afm
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Merchant
import com.spgrvl.kissos.data.model.Receipt
import com.spgrvl.kissos.data.model.ReceiptStatus
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.AssociationId
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.receipt.AadeDataSource
import com.spgrvl.kissos.data.receipt.ReceiptCode
import com.spgrvl.kissos.data.receipt.toPendingReceipt
import com.spgrvl.kissos.data.receipt.toReceiptMoney
import com.spgrvl.kissos.data.receipt.withLookup
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.MerchantRepository
import com.spgrvl.kissos.data.repository.ReceiptRepository
import com.spgrvl.kissos.data.repository.TagRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.data.repository.mapper.TagMapper
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentNotifications
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.domain.banknotification.summary
import com.spgrvl.kissos.domain.category.FrequentCategories
import com.spgrvl.kissos.domain.features.Features
import com.spgrvl.kissos.domain.receipt.ReceiptLookupScheduler
import com.spgrvl.kissos.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.spgrvl.kissos.legacy.data.EditTransactionDisplayLoan
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.temp.toDomain
import com.spgrvl.kissos.legacy.domain.deprecated.logic.AccountCreator
import com.spgrvl.kissos.legacy.utils.computationThread
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.legacy.utils.toLowerCaseLocal
import com.spgrvl.kissos.legacy.utils.uiThread
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.MainScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.time.impl.DateTimePicker
import com.spgrvl.kissos.wallet.domain.action.account.AccountByIdAct
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.transaction.TrnByIdAct
import com.spgrvl.kissos.wallet.domain.data.CustomExchangeRateState
import com.spgrvl.kissos.wallet.domain.deprecated.logic.CategoryCreator
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.SmartTitleSuggestionsLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.currency.ExchangeRatesLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.loantrasactions.LoanTransactionsLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.util.Currency
import java.util.UUID
import javax.inject.Inject

@Suppress("LargeClass")
@Stable
@SuppressLint("StaticFieldLeak")
@HiltViewModel
class EditTransactionViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val toaster: Toaster,
    private val loanDao: LoanDao,
    private val settingsDao: SettingsDao,
    private val nav: Navigation,
    private val sharedPrefs: SharedPrefs,
    private val exchangeRatesLogic: ExchangeRatesLogic,
    private val syncExchangeRates: SyncExchangeRatesUseCase,
    private val categoryCreator: CategoryCreator,
    private val accountCreator: AccountCreator,
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val smartTitleSuggestionsLogic: SmartTitleSuggestionsLogic,
    private val loanTransactionsLogic: LoanTransactionsLogic,
    private val accountsAct: AccountsAct,
    private val categoryRepository: CategoryRepository,
    private val trnByIdAct: TrnByIdAct,
    private val accountByIdAct: AccountByIdAct,
    private val transactionRepo: TransactionRepository,
    private val transactionMapper: TransactionMapper,
    private val tagRepository: TagRepository,
    private val tagMapper: TagMapper,
    private val features: Features,
    private val frequentCategoriesUseCase: FrequentCategories,
    private val timeConverter: TimeConverter,
    private val timeProvider: TimeProvider,
    private val dateTimePicker: DateTimePicker,
    private val receiptRepository: ReceiptRepository,
    private val merchantRepository: MerchantRepository,
    private val aadeDataSource: AadeDataSource,
    private val providerPageResolver: ProviderPageResolver,
    private val receiptLookupScheduler: ReceiptLookupScheduler,
    private val detectedPayments: DetectedPayments,
    private val samePurchases: SamePurchaseFinder,
    private val waitingPayments: DetectedPaymentRefresher,
) : ComposeViewModel<EditTransactionViewState, EditTransactionViewEvent>() {

    private var transactionType by mutableStateOf(TransactionType.EXPENSE)
    private var titleSuggestions by mutableStateOf(persistentSetOf<String>())
    private var currency by mutableStateOf("")
    private var description by mutableStateOf<String?>(null)
    private var dateTime by mutableStateOf<Instant?>(null)
    private var dueDate by mutableStateOf<Instant?>(null)
    private var accounts by mutableStateOf<ImmutableList<Account>>(persistentListOf())
    private var categories by mutableStateOf<ImmutableList<Category>>(persistentListOf())
    private var tags by mutableStateOf<ImmutableList<Tag>>(persistentListOf())
    private var tagUses by mutableStateOf<ImmutableMap<TagId, Int>>(persistentMapOf())
    private var transactionAssociatedTags by mutableStateOf<ImmutableList<TagId>>(persistentListOf())
    private var account by mutableStateOf<Account?>(null)
    private var toAccount by mutableStateOf<Account?>(null)
    private var category by mutableStateOf<Category?>(null)

    /** The bank notification's payment this expense comes from, until it's saved. */
    private var detectedPayment: DetectedPaymentEntity? = null

    /** The name of the bank app whose notification this expense comes from, if it does. */
    private var origin by mutableStateOf<String?>(null)

    /** The name of the bank app that announced the interest being added. */
    private var interestFrom by mutableStateOf<String?>(null)
    private var amount by mutableDoubleStateOf(0.0)
    private var hasChanges by mutableStateOf(false)
    private var displayLoanHelper by mutableStateOf(EditTransactionDisplayLoan())

    private var paidHistory: Instant? = null

    // This is used to when the transaction is associated with a loan/loan record,
    // used to indicate the background updating of loan/loanRecord data
    private var backgroundProcessingStarted by mutableStateOf(false)

    private var customExchangeRateState by mutableStateOf(CustomExchangeRateState())

    private var loadedTransaction: Transaction? = null
    private var editMode = false

    // Used for optimising in updating all loan/loanRecords
    private var accountsChanged = false

    private var title by mutableStateOf<String?>(null)
    private lateinit var baseUserCurrency: String

    // Receipt scanning
    private var receipt by mutableStateOf<Receipt?>(null)
    private var receiptIsNew = false
    private var receiptLookup by mutableStateOf(ReceiptLookupState.DONE)

    /** What looking the scanned receipt up takes, while it runs. */
    private var receiptSteps by mutableStateOf<List<ReceiptStep>>(emptyList())
    private var receiptStep by mutableStateOf<ReceiptStep?>(null)
    private var receiptDialog by mutableStateOf<ReceiptDialog?>(null)
    private var ready by mutableStateOf(false)
    private var frequentCategories by mutableStateOf<ImmutableList<Category>>(persistentListOf())
    private var loadingJob: Job? = null
    private var receiptLookupJob: Job? = null
    private var pendingScanText: String? = null

    /** The expenses and waiting payments that the user said are other purchases than this one. */
    private val otherPurchases = mutableSetOf<UUID>()

    /** Saving waits for the answer to whether it's the same purchase as another; whether the screen closes then. */
    private var saveAfterAnswer: Boolean? = null

    // Fields the user set themselves, which AADE's details mustn't overwrite
    private val editedFields = mutableSetOf<EditedField>()
    private var merchantPromptAnswered = false
    private var merchantDisplayName: String? = null

    /** The screen this view model was last opened for (by identity: opening it again makes a new one). */
    private var shownScreen: EditTransactionScreen? = null

    /**
     * True when [screen] is opened, false when the same screen is only drawn again: after the app
     * lock screen or a recreated activity. Then its form keeps what was entered and the start
     * actions (such as opening the receipt scanner) don't run again.
     */
    fun onScreenShown(screen: EditTransactionScreen): Boolean {
        if (screen === shownScreen) return false
        shownScreen = screen
        ready = false
        return true
    }

    fun start(screen: EditTransactionScreen) {
        // Another one may still be loading, e.g. when two receipts are opened one after the other
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            editMode = screen.initialTransactionId != null

            baseUserCurrency = baseCurrency()

            val tagList = async { getAllTags() }

            val getAccounts = accountsAct(Unit)
            if (getAccounts.isEmpty()) {
                closeScreen()
                return@launch
            }
            accounts = getAccounts

            categories = sortCategories()

            reset()

            loadedTransaction = screen.initialTransactionId?.let {
                trnByIdAct(it)
            } ?: Transaction(
                accountId = defaultAccountId(
                    screen = screen,
                    accounts = getAccounts
                ),
                categoryId = screen.categoryId,
                type = screen.type,
                amount = BigDecimal.ZERO,
                toAmount = BigDecimal.ZERO
            )

            tags = tagList.await()
            transactionAssociatedTags =
                tagRepository.findByAssociatedId(AssociationId(loadedTransaction().id)).map(Tag::id)
                    .toImmutableList()
            display(loadedTransaction!!)
            loadFrequentCategories()
            ready = true

            if (editMode) {
                receipt = receiptRepository.findByTransactionId(TransactionId(loadedTransaction().id))
                origin = detectedPayments.origin(loadedTransaction().id)?.let { SupportedBankApps.label(context, it) }
            }
            (pendingScanText ?: screen.receiptQrText)?.let {
                pendingScanText = null
                onReceiptScanned(it)
            }
            screen.detectedPaymentId?.let { fillFromDetectedPayment(it) }
            screen.interestFrom?.let { fillFromInterest(it) }
        }
    }

    /** Interest the bank announced without the amount, which the user writes. */
    private suspend fun fillFromInterest(sourcePackage: String) {
        interestFrom = SupportedBankApps.label(context, sourcePackage)
        setTitleFromReceipt(context.getString(R.string.bank_interest))
        detectedPayments.accountOf(sourcePackage)
            ?.let { picked -> accounts.find { it.id == picked.id.value } }
            ?.let { setAccountFromReceipt(it) }
    }

    /** A payment from a bank app's notification that the user wants to change before adding it. */
    private suspend fun fillFromDetectedPayment(id: UUID) {
        val payment = detectedPayments.find(id)?.takeIf { it.status == DetectedPaymentStatus.NEW } ?: return
        detectedPayment = payment
        origin = SupportedBankApps.label(context, payment.sourcePackage)
        val draft = detectedPayments.draft(payment)
        onSetTransactionType(TransactionType.EXPENSE)
        onAmountChanged(payment.amount)
        setDateTimeFromReceipt(payment.postedAt)
        draft.title?.let(::setTitleFromReceipt)
        draft.categoryId
            ?.let { categoryRepository.findById(it) }
            ?.let(::setCategoryFromReceipt)
        draft.account
            ?.let { detected -> accounts.find { it.id == detected.id.value } }
            ?.let { setAccountFromReceipt(it) }
        askAboutSamePurchase()
    }

    @Composable
    override fun uiState(): EditTransactionViewState {
        return EditTransactionViewState(
            transactionType = getTransactionType(),
            title = title,
            titleSuggestions = getTitleSuggestions(),
            currency = getCurrency(),
            description = getDescription(),
            dateTime = getDateTime(),
            dueDate = getDueDate(),
            accounts = getAccounts(),
            categories = getCategories(),
            account = getAccount(),
            toAccount = getToAccount(),
            category = getCategory(),
            amount = getAmount(),
            hasChanges = getHasChanges(),
            displayLoanHelper = getDisplayLoanHelper(),
            backgroundProcessingStarted = getBackgroundProcessingStarted(),
            customExchangeRateState = getCustomExchangeRateState(),
            tags = getTags(),
            tagUses = tagUses,
            transactionAssociatedTags = getTransactionAssociatedTags(),
            receiptNote = getReceiptNote(),
            originCaption = getOriginCaption(),
            receiptDialog = getReceiptDialog(),
            ready = ready,
            frequentCategories = frequentCategories,
            standardKeypad = features.standardKeypadLayout.asEnabledState(),
        )
    }

    @Composable
    private fun getReceiptNote(): ReceiptNote? = receiptNote()

    @Composable
    private fun getOriginCaption(): String? =
        interestFrom?.let { context.getString(R.string.bank_interest_where, it) }
            ?: origin?.let { context.getString(R.string.bank_notification_origin, it) }

    @Composable
    private fun getReceiptDialog(): ReceiptDialog? {
        return receiptDialog
    }

    @Composable
    private fun getTransactionType(): TransactionType {
        return transactionType
    }

    @Composable
    private fun getTitleSuggestions(): ImmutableSet<String> {
        return if (features.showTitleSuggestions.asEnabledState()) {
            titleSuggestions
        } else {
            persistentSetOf()
        }
    }

    @Composable
    private fun getCurrency(): String {
        return currency
    }

    @Composable
    private fun getDescription(): String? {
        return description
    }

    @Composable
    private fun getDateTime(): Instant? {
        return dateTime
    }

    @Composable
    private fun getDueDate(): Instant? {
        return dueDate
    }

    @Composable
    private fun getAccounts(): ImmutableList<Account> {
        return accounts
    }

    @Composable
    private fun getCategories(): ImmutableList<Category> {
        return categories
    }

    @Composable
    private fun getAccount(): Account? {
        return account
    }

    @Composable
    private fun getToAccount(): Account? {
        return toAccount
    }

    @Composable
    private fun getCategory(): Category? {
        return category
    }

    @Composable
    private fun getAmount(): Double {
        return amount
    }

    @Composable
    private fun getHasChanges(): Boolean {
        return hasChanges
    }

    @Composable
    private fun getDisplayLoanHelper(): EditTransactionDisplayLoan {
        return displayLoanHelper
    }

    @Composable
    private fun getBackgroundProcessingStarted(): Boolean {
        return backgroundProcessingStarted
    }

    @Composable
    private fun getCustomExchangeRateState(): CustomExchangeRateState {
        return customExchangeRateState
    }

    @Composable
    private fun getTags(): ImmutableList<Tag> {
        return tags
    }

    @Composable
    private fun getTransactionAssociatedTags(): ImmutableList<TagId> {
        return transactionAssociatedTags
    }

    @Suppress("CyclomaticComplexMethod")
    override fun onEvent(event: EditTransactionViewEvent) {
        when (event) {
            is EditTransactionViewEvent.CreateAccount -> createAccount(event.data)
            is EditTransactionViewEvent.CreateCategory -> createCategory(event.data)
            EditTransactionViewEvent.Delete -> delete()
            EditTransactionViewEvent.Duplicate -> duplicate()
            is EditTransactionViewEvent.EditCategory -> editCategory(event.updatedCategory)
            is EditTransactionViewEvent.OnAccountChanged -> onAccountChanged(event.newAccount)
            is EditTransactionViewEvent.OnAmountChanged -> onAmountChanged(event.newAmount)
            is EditTransactionViewEvent.OnCategoryChanged -> onCategoryChanged(event.newCategory)
            is EditTransactionViewEvent.OnDescriptionChanged ->
                onDescriptionChanged(event.newDescription)

            is EditTransactionViewEvent.OnDueDateChanged -> onDueDateChanged(event.newDueDate)
            EditTransactionViewEvent.OnPayPlannedPayment -> onPayPlannedPayment()
            is EditTransactionViewEvent.OnChangeDate -> handleChangeDate()
            is EditTransactionViewEvent.OnChangeTime -> handleChangeTime()
            is EditTransactionViewEvent.OnSetTransactionType ->
                onSetTransactionType(event.newTransactionType)

            is EditTransactionViewEvent.OnTitleChanged -> onTitleChanged(event.newTitle)
            is EditTransactionViewEvent.OnToAccountChanged -> onToAccountChanged(event.newAccount)
            is EditTransactionViewEvent.Save -> save(event.closeScreen)
            is EditTransactionViewEvent.SetHasChanges -> setHasChanges(event.hasChangesValue)
            is EditTransactionViewEvent.UpdateExchangeRate -> updateExchangeRate(event.exRate)
            EditTransactionViewEvent.FindRate -> findRate()
            is EditTransactionViewEvent.TagEvent -> handleTagEvent(event)
            is EditTransactionViewEvent.ReceiptEvent -> handleReceiptEvent(event)
        }
    }

    private fun handleReceiptEvent(event: EditTransactionViewEvent.ReceiptEvent) {
        when (event) {
            is EditTransactionViewEvent.ReceiptEvent.OnScanned -> onReceiptScanned(event.qrText)
            EditTransactionViewEvent.ReceiptEvent.OnScannerDownloading -> viewModelScope.launch {
                toaster.show(R.string.scanner_downloading)
            }

            EditTransactionViewEvent.ReceiptEvent.OnScannerUnavailable -> viewModelScope.launch {
                toaster.show(R.string.scanner_unavailable)
            }

            EditTransactionViewEvent.ReceiptEvent.StopReading -> stopReadingReceipt()
            EditTransactionViewEvent.ReceiptEvent.DismissDialog -> {
                receiptDialog = null
                saveAfterAnswer = null
            }

            is EditTransactionViewEvent.ReceiptEvent.OpenDuplicate -> {
                receiptDialog = null
                nav.back()
                nav.navigateTo(
                    EditTransactionScreen(
                        initialTransactionId = event.transaction.value,
                        type = TransactionType.EXPENSE
                    )
                )
            }

            is EditTransactionViewEvent.ReceiptEvent.AttachToExisting -> viewModelScope.launch {
                attachReceipt(event.transaction)
            }

            is EditTransactionViewEvent.ReceiptEvent.MarkSame -> viewModelScope.launch { onSamePurchase(event.same) }
            is EditTransactionViewEvent.ReceiptEvent.AddAsNew -> {
                otherPurchases += event.other
                receiptDialog = null
                resumeSaving()
            }

            is EditTransactionViewEvent.ReceiptEvent.AnswerRememberMerchant -> {
                receiptDialog = null
                merchantPromptAnswered = true
                merchantDisplayName = event.displayName
                if (event.displayName != null) {
                    if (EditedField.TITLE !in editedFields) setTitleFromReceipt(event.displayName)
                    if (event.category != category?.id) {
                        onCategoryChanged(categories.find { it.id == event.category })
                    }
                    if (event.account != null && event.account.id != account?.id) onAccountChanged(event.account)
                }
                save(closeScreen = true)
            }
        }
    }

    private fun handleTagEvent(event: EditTransactionViewEvent.TagEvent) {
        when (event) {
            is EditTransactionViewEvent.TagEvent.SaveTag -> onTagSaved(event.name)
            is EditTransactionViewEvent.TagEvent.OnTagSelect -> associateTagToTransaction(event.selectedTag)
            is EditTransactionViewEvent.TagEvent.OnTagDeSelect -> removeTagAssociation(event.selectedTag)
            is EditTransactionViewEvent.TagEvent.OnTagDelete -> deleteTag(event.selectedTag)
            is EditTransactionViewEvent.TagEvent.OnTagEdit -> updateTagInformation(event.newTag)
        }
    }

    private suspend fun defaultAccountId(
        screen: EditTransactionScreen,
        accounts: List<Account>,
    ): UUID {
        if (screen.accountId != null) {
            return screen.accountId!!
        }

        val lastSelectedId = sharedPrefs.getString(
            SharedPrefs.LAST_SELECTED_ACCOUNT_ID,
            null
        )?.let { UUID.fromString(it) }
        if (lastSelectedId != null && ioThread {
                accounts.find {
                    it.id == lastSelectedId
                }
            } != null
        ) {
            // use last selected account
            return lastSelectedId
        }

        return accounts.first().id
    }

    private suspend fun display(transaction: Transaction) {
        this.title = transaction.title

        transactionType = transaction.type
        dateTime = transaction.dateTime
        description = transaction.description
        dueDate = transaction.dueDate
        paidHistory = transaction.paidFor
        val selectedAccount = accountByIdAct(transaction.accountId)!!
        account = selectedAccount
        toAccount = transaction.toAccountId?.let {
            accountByIdAct(it)
        }
        category = transaction.categoryId?.let {
            categoryRepository.findById(CategoryId(it))
        }
        amount = transaction.amount.toDouble()

        updateCurrency(account = selectedAccount)

        customExchangeRateState = if (transaction.toAccountId == null) {
            CustomExchangeRateState()
        } else {
            val exchangeRate = transaction.toAmount / transaction.amount
            val toAccountCurrency =
                accounts.find { acc -> acc.id == transaction.toAccountId }?.currency
            CustomExchangeRateState(
                showCard = toAccountCurrency != account?.currency,
                exchangeRate = exchangeRate.toDouble(),
                convertedAmount = transaction.toAmount.toDouble(),
                toCurrencyCode = toAccountCurrency,
                fromCurrencyCode = currency
            )
        }

        displayLoanHelper = getDisplayLoanHelper(trans = transaction)
    }

    private suspend fun getDisplayLoanHelper(trans: Transaction): EditTransactionDisplayLoan {
        if (trans.loanId == null) {
            return EditTransactionDisplayLoan()
        }

        val loan =
            ioThread { loanDao.findById(trans.loanId!!) } ?: return EditTransactionDisplayLoan()
        val isLoanRecord = trans.loanRecordId != null

        val loanWarningDescription = if (isLoanRecord) {
            context.getString(
                R.string.note_transaction_associated_with_loan_record_of_loan,
                loan.name
            )
        } else {
            context.getString(
                R.string.note_you_are_trying_to_change_the_account_associated_with_the_loan,
                loan.name
            )
        }

        val loanCaption =
            if (isLoanRecord) {
                context.getString(
                    R.string.this_transaction_is_associated_with_loan_record,
                    loan.name
                )
            } else {
                context.getString(
                    R.string.this_transaction_is_associated_with_loan,
                    loan.name
                )
            }

        return EditTransactionDisplayLoan(
            isLoan = true,
            isLoanRecord = isLoanRecord,
            loanCaption = loanCaption,
            loanWarningDescription = loanWarningDescription
        )
    }

    private fun onAmountChanged(newAmount: Double) {
        viewModelScope.launch {
            loadedTransaction = loadedTransaction().copy(
                amount = newAmount.toBigDecimal()
            )
            amount = newAmount
            updateCustomExchangeRateState(amt = newAmount)

            saveIfEditMode()
        }
    }

    private fun onTitleChanged(newTitle: String?) {
        editedFields += EditedField.TITLE
        loadedTransaction = loadedTransaction().copy(
            title = newTitle
        )
        this.title = newTitle

        saveIfEditMode()

        updateTitleSuggestions(newTitle)
    }

    private fun onDescriptionChanged(newDescription: String?) {
        loadedTransaction = loadedTransaction().copy(
            description = newDescription
        )
        description = newDescription

        saveIfEditMode()
    }

    private fun onAccountChanged(newAccount: Account) {
        editedFields += EditedField.ACCOUNT
        viewModelScope.launch {
            loadedTransaction = loadedTransaction().copy(
                accountId = newAccount.id
            )
            account = newAccount

            updateCustomExchangeRateState(fromAccount = newAccount)

            viewModelScope.launch {
                updateCurrency(account = newAccount)
            }

            accountsChanged = true

            // update last selected account
            sharedPrefs.putString(SharedPrefs.LAST_SELECTED_ACCOUNT_ID, newAccount.id.toString())

            saveIfEditMode()

            updateTitleSuggestions()
        }
    }

    private suspend fun updateCurrency(account: Account) {
        currency = account.currency ?: baseCurrency()
    }

    private fun onToAccountChanged(newAccount: Account) {
        viewModelScope.launch {
            loadedTransaction = loadedTransaction().copy(
                toAccountId = newAccount.id
            )
            toAccount = newAccount
            updateCustomExchangeRateState(toAccountValue = newAccount)

            saveIfEditMode()
        }
    }

    private fun onDueDateChanged(newDueDate: LocalDateTime?) {
        val newDueDateUtc = with(timeConverter) { newDueDate?.toUTC() }
        loadedTransaction = loadedTransaction().copy(
            dueDate = newDueDateUtc
        )
        dueDate = newDueDateUtc

        saveIfEditMode()
    }

    private fun handleChangeDate() {
        dateTimePicker.pickDate(
            initialDate = loadedTransaction?.dateTime,
        ) { localDate ->
            val localTime = loadedTransaction().dateTime?.let {
                with(timeConverter) { it.toLocalTime() }
            } ?: timeProvider.localTimeNow()
            loadedTransaction = loadedTransaction().copy(
                date = localDate,
            )
            updateDateTime(localDate.atTime(localTime))
        }
    }

    private fun handleChangeTime() {
        dateTimePicker.pickTime(
            initialTime = loadedTransaction?.dateTime?.let {
                with(timeConverter) {
                    it.toLocalDateTime()
                }
            }?.toLocalTime()
        ) { localTime ->
            val localDate = loadedTransaction().dateTime?.let {
                with(timeConverter) { it.toLocalDate() }
            } ?: timeProvider.localDateNow()
            loadedTransaction = loadedTransaction().copy(
                time = localTime,
            )
            updateDateTime(localDate.atTime(localTime))
        }
    }

    private fun updateDateTime(newDateTime: LocalDateTime) {
        editedFields += EditedField.DATE
        val newDateTimeUtc = with(timeConverter) { newDateTime.toUTC() }
        loadedTransaction = loadedTransaction().copy(
            dateTime = newDateTimeUtc,
        )
        dateTime = newDateTimeUtc

        saveIfEditMode()
    }

    private fun onSetTransactionType(newTransactionType: TransactionType) {
        loadedTransaction = loadedTransaction().copy(
            type = newTransactionType
        )
        transactionType = newTransactionType
        saveIfEditMode()
    }

    private fun onPayPlannedPayment() {
        viewModelScope.launch {
            plannedPaymentsLogic.payOrGetLegacy(
                transaction = loadedTransaction(),
                syncTransaction = false
            ) { paidTransaction ->
                loadedTransaction = paidTransaction
                paidHistory = paidTransaction.paidFor
                dueDate = paidTransaction.dueDate
                dateTime = paidTransaction.dateTime

                saveIfEditMode(
                    closeScreen = true
                )
            }
        }
    }

    private fun delete() {
        viewModelScope.launch {
            ioThread {
                loadedTransaction?.let {
                    transactionRepo.deleteById(TransactionId(it.id))
                }
                closeScreen()
            }
        }
    }

    private fun duplicate() {
        viewModelScope.launch {
            ioThread {
                val id = UUID.randomUUID()
                 loadedTransaction()
                    .copy(
                        id = id,
                        dateTime = timeProvider.utcNow(),
                        isStartingAmount = false,
                    )
                    .toDomain(transactionMapper)
                    ?.let {
                        transactionRepo.save(it)
                    }

                tagRepository.findByIds(transactionAssociatedTags).forEach {
                    associateTagToTransaction(it, id)
                }
            }

            closeScreen()
        }
    }

    private fun createCategory(data: CreateCategoryData) {
        viewModelScope.launch {
            categoryCreator.createCategory(data) {
                categories = sortCategories()
                loadFrequentCategories()

                // Select the newly created category
                onCategoryChanged(it)
            }
        }
    }

    private fun onCategoryChanged(newCategory: Category?) {
        editedFields += EditedField.CATEGORY
        loadedTransaction = loadedTransaction().copy(
            categoryId = newCategory?.id?.value
        )
        category = newCategory

        saveIfEditMode()

        updateTitleSuggestions()
    }

    private fun updateTitleSuggestions(title: String? = loadedTransaction().title) {
        viewModelScope.launch {
            titleSuggestions = ioThread {
                smartTitleSuggestionsLogic.suggest(
                    title = title,
                    categoryId = category?.id?.value,
                    accountId = account?.id
                )
            }.toPersistentSet()
        }
    }

    private fun editCategory(updatedCategory: Category) {
        viewModelScope.launch {
            categoryCreator.editCategory(updatedCategory) {
                categories = sortCategories()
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

    private fun save(closeScreen: Boolean = true) {
        if (!validTransaction()) {
            return
        }

        viewModelScope.launch {
            // Again, since it may have been added meanwhile, e.g. from its notification
            if (askAboutSamePurchase()) {
                saveAfterAnswer = closeScreen
                return@launch
            }
            if (shouldAskToRememberMerchant()) {
                receiptDialog = ReceiptDialog.RememberMerchant(
                    suggestedName = title?.takeIf { it.isNotBlank() } ?: receipt?.merchantName.orEmpty(),
                )
                return@launch
            }
            saveInternal(closeScreen = closeScreen)
        }
    }

    private suspend fun saveInternal(closeScreen: Boolean) {
        try {
            ioThread {
                val amount = amount.toBigDecimal()

                loadedTransaction = loadedTransaction().copy(
                    accountId = account?.id ?: error("no accountId"),
                    toAccountId = toAccount?.id,
                    toAmount = customExchangeRateState.convertedAmount?.toBigDecimal()
                        ?: amount,
                    title = title?.trim(),
                    description = description?.trim(),
                    amount = amount,
                    type = transactionType,
                    dueDate = dueDate,
                    paidFor = paidHistory,
                    dateTime = when {
                        loadedTransaction().dateTime == null &&
                                dueDate == null -> {
                            timeProvider.utcNow()
                        }

                        else -> loadedTransaction().dateTime
                    },
                    categoryId = category?.id?.value,
                    isSynced = false
                )

                if (loadedTransaction?.loanId != null) {
                    loanTransactionsLogic.updateAssociatedLoanData(
                        loadedTransaction!!.copy(),
                        onBackgroundProcessingStart = {
                            backgroundProcessingStarted = true
                        },
                        onBackgroundProcessingEnd = {
                            backgroundProcessingStarted = false
                        },
                        accountsChanged = accountsChanged
                    )

                    // Reset Counter
                    accountsChanged = false
                }

                loadedTransaction().toDomain(transactionMapper)?.let {
                    transactionRepo.save(it)
                }
                if (receiptIsNew) {
                    saveScannedReceipt()
                }
                saveDetectedPayment()
                if (interestFrom != null) DetectedPaymentNotifications.cancelInterest(context)
                waitingPayments.refresh()
            }

            if (closeScreen) {
                closeScreen()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JvmName("setHasChangesMethod")
    private fun setHasChanges(hasChangesValue: Boolean) {
        hasChanges = hasChangesValue
    }

    private suspend fun baseCurrency(): String = ioThread { settingsDao.findFirst().currency }

    private fun closeScreen() {
        if (nav.backStackEmpty()) {
            nav.resetBackStack()
            nav.navigateTo(MainScreen)
        } else {
            nav.back()
        }
    }

    // Comment for push
    @Suppress("ReturnCount")
    private fun validTransaction(): Boolean {
        if (hasChosenSameSourceAndDestinationAccountToTransfer()) {
            viewModelScope.launch {
                toaster.show(R.string.msg_source_account_destination_account_same_for_transfer)
            }
            return false
        }
        if (hasNotChosenAccountToTransfer()) {
            viewModelScope.launch {
                toaster.show(R.string.msg_select_account_to_transfer)
            }
            return false
        }

        return amount != 0.0 && !customExchangeRateState.isMissing
    }

    private fun hasNotChosenAccountToTransfer(): Boolean {
        return transactionType == TransactionType.TRANSFER && toAccount == null
    }

    private fun hasChosenSameSourceAndDestinationAccountToTransfer(): Boolean {
        return transactionType == TransactionType.TRANSFER && toAccount == account
    }

    private fun reset() {
        loadedTransaction = null
        receipt = null
        receiptIsNew = false
        receiptDialog = null
        receiptLookupJob?.cancel()
        receiptLookup = ReceiptLookupState.DONE
        showReceiptSteps()
        editedFields.clear()
        merchantPromptAnswered = false
        merchantDisplayName = null
        otherPurchases.clear()
        saveAfterAnswer = null
        detectedPayment = null
        origin = null
        interestFrom = null

        description = null
        dueDate = null
        category = null
        hasChanges = false
    }

    private fun loadedTransaction() = loadedTransaction ?: error("Loaded transaction is null")

    private fun updateExchangeRate(exRate: Double?) {
        // Nothing would arrive
        if (exRate != null && exRate <= 0) return
        viewModelScope.launch {
            updateCustomExchangeRateState(exchangeRate = exRate, resetRate = exRate == null)
        }
    }

    private fun findRate() {
        viewModelScope.launch {
            AssetCode.from(baseUserCurrency).onRight { syncExchangeRates.sync(it) }
            // It may have been typed meanwhile
            if (customExchangeRateState.isMissing) updateCustomExchangeRateState()
        }
    }

    private suspend fun updateCustomExchangeRateState(
        toAccountValue: Account? = null,
        fromAccount: Account? = null,
        amt: Double? = null,
        exchangeRate: Double? = null,
        resetRate: Boolean = false
    ) {
        computationThread {
            val toAcc = toAccountValue ?: toAccount
            val fromAcc = fromAccount ?: account

            val toAccCurrencyCode = toAcc?.currency ?: baseUserCurrency
            val fromAccCurrencyCode = fromAcc?.currency ?: baseUserCurrency

            if (toAcc == null || fromAcc == null || (toAccCurrencyCode == fromAccCurrencyCode)) {
                customExchangeRateState = CustomExchangeRateState()
                return@computationThread
            }

            val keepsRate = !resetRate && !customExchangeRateState.isMissing &&
                    isCustomExchangeRateCurrencyCodeMatchingWithSourceAndDestinationAccountCurrencyCode(
                        toAccCurrencyCode = toAccCurrencyCode,
                        fromAccCurrencyCode = fromAccCurrencyCode
                    )
            val knownRate = exchangeRate ?: customExchangeRateState.exchangeRate.takeIf { keepsRate }
            val exRate = knownRate ?: exchangeRatesLogic.convertAmount(
                baseCurrency = baseUserCurrency,
                amount = 1.0,
                fromCurrency = fromAccCurrencyCode,
                toCurrency = toAccCurrencyCode
            )

            val amount = amt ?: amount

            val customTransferExchangeRateState = CustomExchangeRateState(
                showCard = true,
                toCurrencyCode = toAccCurrencyCode,
                fromCurrencyCode = fromAccCurrencyCode,
                exchangeRate = exRate,
                convertedAmount = exRate * amount,
                isMissing = knownRate == null &&
                        exchangeRatesLogic.lacksRate(baseUserCurrency, fromAccCurrencyCode, toAccCurrencyCode)
            )

            customExchangeRateState = customTransferExchangeRateState
            uiThread {
                saveIfEditMode()
            }
        }
    }

    private fun isCustomExchangeRateCurrencyCodeMatchingWithSourceAndDestinationAccountCurrencyCode(
        toAccCurrencyCode: String,
        fromAccCurrencyCode: String
    ): Boolean {
        return customExchangeRateState.showCard &&
                toAccCurrencyCode == customExchangeRateState.toCurrencyCode &&
                fromAccCurrencyCode == customExchangeRateState.fromCurrencyCode
    }

    private fun saveIfEditMode(closeScreen: Boolean = false) {
        if (editMode) {
            hasChanges = true

            save(closeScreen)
        }
    }

    private suspend fun getAllTags(): ImmutableList<Tag> {
        tagUses = tagRepository.countUses().toImmutableMap()
        return tagRepository.findAll().toImmutableList()
    }

    /** A new tag goes on this transaction at once: that's why it was added. */
    private fun onTagSaved(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            NotBlankTrimmedString.from(name.toLowerCaseLocal())
                .onRight { newName ->
                    val tag = tags.find { it.name.value.forSearch() == newName.value.forSearch() }
                        ?: with(tagMapper) { createNewTag(name = newName) }.also { tagRepository.save(it) }
                    this@EditTransactionViewModel.tags = getAllTags()
                    associateTagToTransaction(tag)
                }

            saveIfEditMode()
        }
    }

    private fun associateTagToTransaction(selectedTag: Tag) {
        viewModelScope.launch(Dispatchers.IO) {
            val associatedId = AssociationId(loadedTransaction().id)
            tagRepository.associateTagToEntity(associatedId, selectedTag.id)
            transactionAssociatedTags =
                tagRepository.findByAssociatedId(associatedId).map(Tag::id).toImmutableList()
            tagUses = tagRepository.countUses().toImmutableMap()
        }
    }

    private fun associateTagToTransaction(selectedTag: Tag, id: UUID) {
        viewModelScope.launch(Dispatchers.IO) {
            val associatedId = AssociationId(id)
            tagRepository.associateTagToEntity(associatedId, selectedTag.id)
            transactionAssociatedTags =
                tagRepository.findByAssociatedId(associatedId).map(Tag::id).toImmutableList()
            tagUses = tagRepository.countUses().toImmutableMap()
        }
    }

    private fun removeTagAssociation(selectedTag: Tag) {
        viewModelScope.launch(Dispatchers.IO) {
            val associatedId = AssociationId(loadedTransaction().id)
            tagRepository.removeTagAssociation(associatedId, selectedTag.id)
            transactionAssociatedTags =
                tagRepository.findByAssociatedId(associatedId).map(Tag::id).toImmutableList()
            tagUses = tagRepository.countUses().toImmutableMap()
        }
    }

    private fun deleteTag(selectedTag: Tag) {
        viewModelScope.launch(Dispatchers.IO) {
            tagRepository.deleteById(selectedTag.id)
            transactionAssociatedTags = transactionAssociatedTags.filter { it != selectedTag.id }.toImmutableList()
            tags = getAllTags()
        }
    }

    private fun updateTagInformation(newTag: Tag) {
        viewModelScope.launch(Dispatchers.IO) {
            tagRepository.save(newTag)
            tags = getAllTags()
        }
    }

    private suspend fun sortCategories(): ImmutableList<Category> {
        val categories = categoryRepository.findAll()
        return if (shouldSortCategoriesAscending()) {
            categories.sortedBy { it.name.value }.toImmutableList()
        } else {
            categories.toImmutableList()
        }
    }

    /** Only needed on the page for a new expense or income. */
    private suspend fun loadFrequentCategories() {
        if (!editMode && transactionType != TransactionType.TRANSFER) {
            frequentCategories = frequentCategoriesUseCase.sort(categories, transactionType).toImmutableList()
        }
    }

    private suspend fun shouldSortCategoriesAscending(): Boolean {
        return features.sortCategoriesAscending.isEnabled(context)
    }

    private fun onReceiptScanned(qrText: String) {
        if (loadedTransaction == null) {
            // Still loading, handled at the end of start()
            pendingScanText = qrText
            return
        }
        // What the last scan ended with, if there was one
        receiptLookup = ReceiptLookupState.DONE
        viewModelScope.launch {
            when (val code = ReceiptCode.parse(qrText)) {
                null -> receiptDialog = ReceiptDialog.NotAadeReceipt(qrText)
                is ReceiptCode.Provider -> openProviderPage(code)
                is ReceiptCode.Fetchable -> onFetchableScanned(code)
            }
        }
    }

    private suspend fun onFetchableScanned(code: ReceiptCode.Fetchable) {
        val existing = receiptRepository.findBySig(code.key)
        if (existing != null && existing.isOfAnotherTransaction()) {
            showReceiptSteps()
            receiptDialog = alreadyScanned(existing.transactionId)
        } else {
            useEuroAccount()
            applyScannedReceipt(code)
        }
    }

    /** Receipts are in euros: if the last expense was in another currency, the last account with euros is used. */
    private suspend fun useEuroAccount() {
        if (editMode || detectedPayment != null || EditedField.ACCOUNT in editedFields) return
        fun Account.isInEuros() = (currency ?: baseUserCurrency) == EUR
        if (account?.isInEuros() == true) return
        accounts.filter { it.isInEuros() }
            .maxByOrNull { euros ->
                transactionRepo.findAllExpenseByAccount(AccountId(euros.id)).maxOfOrNull { it.time } ?: Instant.EPOCH
            }
            ?.let { setAccountFromReceipt(it) }
    }

    private fun Receipt.isOfAnotherTransaction(): Boolean = transactionId.value != loadedTransaction().id

    /** A provider's page only links to the document on myDATA, and finding the link takes a few seconds. */
    private fun openProviderPage(code: ReceiptCode.Provider) {
        onSetTransactionType(TransactionType.EXPENSE)
        receiptLookupJob?.cancel()
        showReceiptSteps(ReceiptStep.OPEN_PROVIDER, ReceiptStep.FIND_AADE_LINK, ReceiptStep.CHECK_AADE)
        receiptLookupJob = viewModelScope.launch {
            val myData = providerPageResolver.findMyDataLink(code) {
                receiptStep = ReceiptStep.FIND_AADE_LINK
            }
            if (myData == null) {
                showReceiptSteps()
                receiptLookup = ReceiptLookupState.PROVIDER_FAILED
            } else {
                onFetchableScanned(myData)
            }
        }
    }

    /** Prefills the expense from the QR code right away, then asks AADE for the rest. */
    private fun applyScannedReceipt(code: ReceiptCode.Fetchable) {
        val scanned = code.toPendingReceipt(TransactionId(loadedTransaction().id), timeProvider.utcNow())
        receipt = scanned
        receiptIsNew = true
        onSetTransactionType(TransactionType.EXPENSE)
        scanned.total?.let { onAmountChanged(it.toDouble()) }
        if (EditedField.DATE !in editedFields) {
            setDateTimeFromReceipt(scanned.issuedAt ?: timeProvider.utcNow())
        }
        lookUpReceipt(code)
    }

    private fun lookUpReceipt(code: ReceiptCode.Fetchable) {
        receiptLookupJob?.cancel()
        val step = when (code) {
            is ReceiptCode.CashRegister, is ReceiptCode.MyData -> ReceiptStep.CHECK_AADE
            is ReceiptCode.FiscalSign,
            is ReceiptCode.InvoicePortal,
            is ReceiptCode.SimplyCloud,
            is ReceiptCode.Eskap,
            is ReceiptCode.Ilyda,
            is ReceiptCode.LinkingPage,
            is ReceiptCode.Primer,
            is ReceiptCode.Sbz,
            is ReceiptCode.DocViewer,
            -> ReceiptStep.DOWNLOAD_RECEIPT
        }
        // After a provider's page, this is its last step
        if (step in receiptSteps) receiptStep = step else showReceiptSteps(step)
        receiptLookupJob = viewModelScope.launch {
            val result = aadeDataSource.lookup(code)
            showReceiptSteps()
            val current = receipt ?: return@launch
            receiptLookup = result.fold(
                ifLeft = { ReceiptLookupState.OFFLINE },
                ifRight = { lookup ->
                    onLookedUp(current.withLookup(lookup, checkedAt = timeProvider.utcNow()))
                    ReceiptLookupState.DONE
                }
            )
            askAboutSamePurchase()
        }
    }

    /**
     * Before a new expense is added, asks about an expense or a waiting payment that looks like the same purchase.
     * @return whether it asked; not again about one that the user said is another purchase, nor over another question
     */
    private suspend fun askAboutSamePurchase(): Boolean {
        if (editMode || transactionType != TransactionType.EXPENSE || receiptDialog != null) return false
        val payment = detectedPayment
        val same = if (payment != null) {
            samePurchases.forPayment(payment, otherPurchases)
        } else {
            receipt?.let { samePurchases.forReceipt(it, otherPurchases) }
        }
        receiptDialog = when {
            same is SamePurchase.Saved && payment == null ->
                ReceiptDialog.PossibleDuplicate(same.expense.id, describe(same.expense))

            same is SamePurchase.Saved -> ReceiptDialog.MaybeSame(same, describe(same.expense))
            same is SamePurchase.Announced -> ReceiptDialog.MaybeSame(
                same = same,
                summary = PurchaseSummary(
                    name = same.payee ?: context.getString(R.string.expense),
                    detail = same.copy(payee = null).summary(AppLanguage.localized(context)),
                    amount = formatEuros(BigDecimal.valueOf(same.payment.amount)),
                ),
            )

            else -> null
        }
        return same != null
    }

    private suspend fun onSamePurchase(same: SamePurchase) {
        receiptDialog = null
        val adding = detectedPayment
        when (same) {
            // Nothing new to add: the expense already there stands for the payment, and gets the receipt if any
            is SamePurchase.Saved -> {
                saveAfterAnswer = null
                adding?.let {
                    detectedPayments.markSame(it.id, same.expense.id)
                    DetectedPaymentNotifications.cancel(context, it.id)
                }
                if (receipt != null) attachReceipt(same.expense.id) else closeScreen()
                waitingPayments.refresh()
            }

            is SamePurchase.Announced -> {
                if (adding == null) {
                    joinDetectedPayment(same.payment)
                } else if (same.payment.status != DetectedPaymentStatus.NEW) {
                    // Decided before, e.g. an account debit for a card payment that was dismissed: so is this one
                    saveAfterAnswer = null
                    detectedPayments.markSame(adding.id)
                    DetectedPaymentNotifications.cancel(context, adding.id)
                    closeScreen()
                    return
                } else {
                    // The expense being added stands for the other payment too
                    detectedPayments.mergeInto(same.payment.id, into = adding.id)
                    DetectedPaymentNotifications.cancel(context, same.payment.id)
                    // Its own, or else the other app's
                    detectedPayments.draft(adding).account?.let { useAccount(it.id) }
                }
                resumeSaving()
            }
        }
    }

    /** The scanned receipt is of this payment: its account is the one that paid, the rest only fills the gaps. */
    private suspend fun joinDetectedPayment(payment: DetectedPaymentEntity) {
        detectedPayment = payment
        origin = SupportedBankApps.label(context, payment.sourcePackage)
        val draft = detectedPayments.draft(payment)
        if (title.isNullOrBlank()) draft.title?.let(::setTitleFromReceipt)
        if (category == null) {
            draft.categoryId?.let { categoryRepository.findById(it) }?.let(::setCategoryFromReceipt)
        }
        draft.account?.let { useAccount(it.id) }
    }

    private suspend fun useAccount(id: AccountId) {
        if (EditedField.ACCOUNT in editedFields) return
        accounts.find { it.id == id.value }?.let { setAccountFromReceipt(it) }
    }

    private fun resumeSaving() {
        val close = saveAfterAnswer ?: return
        saveAfterAnswer = null
        save(closeScreen = close)
    }

    private suspend fun describe(expense: Expense): PurchaseSummary {
        val category = expense.category?.let { categoryRepository.findById(it) }?.name?.value
        return PurchaseSummary(
            name = expense.title?.value ?: category ?: context.getString(R.string.expense),
            detail = listOfNotNull(
                DateUtils.formatDateTime(
                    context,
                    expense.time.toEpochMilli(),
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_TIME,
                ),
                accounts.find { it.id == expense.account.value }?.name,
            ).joinToString(" · "),
            amount = formatEuros(BigDecimal.valueOf(expense.value.amount.value)),
        )
    }

    private suspend fun alreadyScanned(id: TransactionId): ReceiptDialog.Duplicate = ReceiptDialog.Duplicate(
        transaction = id,
        summary = (transactionRepo.findById(id) as? Expense)?.let { describe(it) },
    )

    /** Saves the scanned receipt with an expense added before, e.g. from the bank's notification, and opens it. */
    private suspend fun attachReceipt(target: TransactionId) {
        val scanned = receipt ?: return
        receiptRepository.save(scanned.copy(transactionId = target))
        if (scanned.status == ReceiptStatus.PENDING) receiptLookupScheduler.schedule()
        receipt = null
        receiptDialog = null
        nav.back()
        nav.navigateTo(EditTransactionScreen(initialTransactionId = target.value, type = TransactionType.EXPENSE))
    }

    /** Shows these steps with the first one running, or hides them when there are none. */
    private fun showReceiptSteps(vararg steps: ReceiptStep) {
        receiptSteps = steps.toList()
        receiptStep = steps.firstOrNull()
    }

    private suspend fun onLookedUp(updated: Receipt) {
        // A provider's page can link to the same document with a different myDATA link
        val sameDocument = updated.mark?.let { receiptRepository.findByMark(it) }
        if (sameDocument != null && sameDocument.isOfAnotherTransaction()) {
            receipt = null
            receiptDialog = alreadyScanned(sameDocument.transactionId)
            return
        }
        receipt = updated
        // myDATA codes don't hold the amount, so it's only known now
        if (amount == 0.0) updated.total?.let { onAmountChanged(it.toDouble()) }
        fillFromReceipt(updated)
    }

    /** Fills in what the user hasn't set themselves: the time, then the shop's title, category and account. */
    private suspend fun fillFromReceipt(receipt: Receipt) {
        if (receipt.status == ReceiptStatus.FOUND && EditedField.DATE !in editedFields) {
            receipt.issuedAt?.let(::setDateTimeFromReceipt)
        }
        val afm = receipt.merchantAfm ?: return
        val merchant = merchantRepository.findByAfm(afm)
        if (EditedField.TITLE !in editedFields) {
            (merchant?.displayName?.value ?: receipt.merchantName)?.let(::setTitleFromReceipt)
        }
        if (EditedField.CATEGORY !in editedFields) {
            merchant?.defaultCategory
                ?.let { categoryRepository.findById(it) }
                ?.let(::setCategoryFromReceipt)
        }
        if (EditedField.ACCOUNT !in editedFields) {
            merchant?.defaultAccount
                ?.let { id -> accounts.find { it.id == id.value } }
                ?.let { setAccountFromReceipt(it) }
        }
    }

    private fun setDateTimeFromReceipt(time: Instant) {
        loadedTransaction = loadedTransaction().copy(dateTime = time)
        dateTime = time
    }

    private fun setTitleFromReceipt(newTitle: String) {
        loadedTransaction = loadedTransaction().copy(title = newTitle)
        title = newTitle
    }

    private fun setCategoryFromReceipt(newCategory: Category) {
        loadedTransaction = loadedTransaction().copy(categoryId = newCategory.id.value)
        category = newCategory
    }

    private suspend fun setAccountFromReceipt(newAccount: Account) {
        loadedTransaction = loadedTransaction().copy(accountId = newAccount.id)
        account = newAccount
        updateCurrency(account = newAccount)
    }

    /** Marks a detected payment as added, and learns from what the user changed in it. */
    private suspend fun saveDetectedPayment() {
        val transactionId = loadedTransaction().id
        val payment = detectedPayment ?: detectedPayments.findByTransaction(transactionId) ?: return
        if (payment.status == DetectedPaymentStatus.NEW) {
            detectedPayments.markAdded(payment.id, transactionId)
            DetectedPaymentNotifications.cancel(context, payment.id)
        }
        detectedPayments.learn(payment, title, category?.id?.value)
        detectedPayment = null
    }

    private suspend fun shouldAskToRememberMerchant(): Boolean {
        val afm = receipt?.merchantAfm
        return receiptIsNew && !merchantPromptAnswered && afm != null &&
                merchantRepository.findByAfm(afm) == null
    }

    private suspend fun saveScannedReceipt() {
        val receipt = receipt ?: return
        receiptRepository.save(receipt)
        if (receipt.status == ReceiptStatus.PENDING) {
            receiptLookupScheduler.schedule()
        }
        receipt.merchantAfm?.let { updateMerchantMemory(it) }
    }

    /** Remembers the latest category and account for a shop the user chose to remember. */
    private suspend fun updateMerchantMemory(afm: Afm) {
        val displayName = merchantRepository.findByAfm(afm)?.displayName
            ?: merchantDisplayName?.let { NotBlankTrimmedString.from(it).getOrNull() }
            ?: return // The user chose not to remember this shop
        merchantRepository.save(
            Merchant(
                afm = afm,
                displayName = displayName,
                defaultCategory = category?.id,
                defaultAccount = account?.id?.let(::AccountId),
                updatedAt = timeProvider.utcNow(),
            )
        )
    }

    private fun receiptNote(): ReceiptNote? {
        val step = receiptStep
        return when {
            step != null -> note(ReceiptNote.Kind.Reading, R.string.receipt_reading, context.getString(step.label))
            receiptLookup == ReceiptLookupState.PROVIDER_FAILED -> unreadableNote()
            else -> receipt?.let(::receiptNote)
        }
    }

    private fun note(kind: ReceiptNote.Kind, @StringRes title: Int, text: String): ReceiptNote =
        ReceiptNote(kind = kind, title = context.getString(title), text = text)

    private fun unreadableNote(): ReceiptNote =
        note(ReceiptNote.Kind.Problem, R.string.receipt_unreadable, context.getString(R.string.receipt_fill_in))

    private fun receiptNote(receipt: Receipt): ReceiptNote = when (receipt.status) {
        ReceiptStatus.FOUND -> foundNote(receipt)
        ReceiptStatus.PENDING -> pendingNote(receipt)
        ReceiptStatus.REJECTED ->
            note(ReceiptNote.Kind.Problem, R.string.receipt_rejected, receipt.aadeMessage.orEmpty())

        else -> unreadableNote()
    }

    private fun foundNote(receipt: Receipt): ReceiptNote {
        val total = receipt.total
        return when {
            total != null && total.compareTo(amount.toReceiptMoney()) != 0 -> note(
                kind = ReceiptNote.Kind.Problem,
                title = R.string.receipt_other_amount,
                text = context.getString(R.string.receipt_its_amount, formatEuros(total)),
            )

            receiptIsNew ->
                note(ReceiptNote.Kind.Found, R.string.receipt_filled, context.getString(R.string.receipt_filled_check))

            else -> note(
                kind = ReceiptNote.Kind.Found,
                title = R.string.receipt,
                text = listOfNotNull(receipt.merchantName, receipt.merchantAfm?.let { "ΑΦΜ ${it.value}" })
                    .joinToString(" · "),
            )
        }
    }

    private fun pendingNote(receipt: Receipt): ReceiptNote {
        val (title, text) = when {
            receiptLookup == ReceiptLookupState.OFFLINE -> R.string.receipt_offline to R.string.receipt_offline_later
            receiptLookup == ReceiptLookupState.STOPPED -> R.string.receipt_not_read to R.string.receipt_read_later
            // Saved without a connection
            receipt.lastCheckedAt == null -> R.string.receipt_not_read to R.string.receipt_pending_later
            else -> R.string.receipt_pending to R.string.receipt_pending_later
        }
        // Only the shop is filled in later, never the amount
        val now = context.getString(R.string.receipt_type_the_amount).takeIf { amount == 0.0 }
        return note(ReceiptNote.Kind.Later, title, listOfNotNull(now, context.getString(text)).joinToString(" "))
    }

    /** What the receipt has already filled in stays, and it's looked up again after the expense is saved. */
    private fun stopReadingReceipt() {
        receiptLookupJob?.cancel()
        showReceiptSteps()
        receiptLookup = ReceiptLookupState.STOPPED
    }

    private fun formatEuros(value: BigDecimal): String =
        NumberFormat.getCurrencyInstance().apply { currency = Currency.getInstance(EUR) }.format(value)

    private companion object {
        const val EUR = "EUR"
    }

    private enum class EditedField { TITLE, CATEGORY, ACCOUNT, DATE }

    private enum class ReceiptLookupState { PROVIDER_FAILED, OFFLINE, STOPPED, DONE }

    private enum class ReceiptStep(@StringRes val label: Int) {
        OPEN_PROVIDER(R.string.receipt_step_open_provider),
        FIND_AADE_LINK(R.string.receipt_step_find_aade_link),
        CHECK_AADE(R.string.receipt_step_check_aade),
        DOWNLOAD_RECEIPT(R.string.receipt_step_download),
    }
}
