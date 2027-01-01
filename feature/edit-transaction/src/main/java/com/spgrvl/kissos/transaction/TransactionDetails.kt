package com.spgrvl.kissos.transaction

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.format
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.MainScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.CustomExchangeRateState
import com.spgrvl.kissos.wallet.ui.theme.components.AccountDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.ButtonsRow
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryRow
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LoadingText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.dayText
import com.spgrvl.kissos.wallet.ui.theme.components.typeLook
import com.spgrvl.kissos.wallet.ui.theme.components.typeName
import com.spgrvl.kissos.wallet.ui.theme.components.whichAccount
import com.spgrvl.kissos.wallet.ui.theme.modal.DeleteModal
import com.spgrvl.kissos.wallet.ui.theme.modal.FormMissingRate
import com.spgrvl.kissos.wallet.ui.theme.modal.ProgressModal
import com.spgrvl.kissos.wallet.ui.theme.modal.QuestionModal
import com.spgrvl.kissos.wallet.ui.theme.modal.TagChanges
import com.spgrvl.kissos.wallet.ui.theme.modal.TagsPage
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountSheet
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.ChooseCategoryModal
import kotlinx.collections.immutable.persistentListOf
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

private const val DeleteAlpha = 0.1f

/** The hour of a due date, which has no time of its own. */
private const val Noon = 12

private enum class DetailsDialog {
    Name, Note, Account, ToAccount, Type, Amount, Rate, Category, Tags, Delete
}

/**
 * Everything about a transaction, one line for each detail: to check or change one that's there, or to fill in what
 * [NewTransactionPage] doesn't ask for. Changes to one that's already saved are saved right away.
 *
 * @param startNow false when the page is only drawn again, so that nothing opens by itself
 */
@Composable
internal fun BoxWithConstraintsScope.TransactionDetails(
    screen: EditTransactionScreen,
    startNow: Boolean,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
) {
    val nav = navigation()
    var dialog by remember(screen) { mutableStateOf<DetailsDialog?>(null) }
    val askAmount = { if (state.amount == 0.0) dialog = DetailsDialog.Amount }
    val scanReceipt = rememberReceiptScanner(
        onScan = { onEvent(EditTransactionViewEvent.ReceiptEvent.OnScanned(it)) },
        // Without a receipt, the expense is typed
        onCancel = askAmount,
        onUnavailable = {
            onEvent(EditTransactionViewEvent.ReceiptEvent.OnScannerUnavailable)
            askAmount()
        },
        onDownload = { onEvent(EditTransactionViewEvent.ReceiptEvent.OnScannerDownloading) },
    )

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(
            // Nothing to go back to when the app was opened on this page
            onBack = { if (!nav.onBackPressed()) nav.navigateTo(MainScreen) },
            paddingBottom = 8.dp,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PageTitle(pageTitle(state, isNew = screen.initialTransactionId == null))
            if (state.isReadingReceipt && state.amount == 0.0) {
                LoadingText(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp), isBig = true)
            } else {
                BigAmount(
                    amount = state.amount,
                    currency = state.currency,
                    onClick = { dialog = DetailsDialog.Amount },
                )
            }
            Captions(state)
            Details(state = state, onEvent = onEvent, onOpen = { dialog = it })
            Actions(
                screen = screen,
                state = state,
                onEvent = onEvent,
                onScan = scanReceipt,
                onDelete = { dialog = DetailsDialog.Delete },
            )
        }
        if (state.isReadingReceipt && state.amount == 0.0) {
            SecondButton(
                text = stringResource(R.string.enter_manually),
                onClick = {
                    onEvent(EditTransactionViewEvent.ReceiptEvent.StopReading)
                    dialog = DetailsDialog.Amount
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("stop_reading"),
            )
        } else {
            SaveButton(isNew = screen.initialTransactionId == null, state = state, onEvent = onEvent)
        }
    }

    onScreenStart {
        // Only when opened: after the app lock screen the scanner would open again, in a loop
        if (startNow && screen.initialTransactionId == null) {
            when {
                screen.scanReceipt -> scanReceipt()
                // Already scanned: the amount comes from the QR code
                screen.receiptQrText != null -> Unit
                // Filled in from the notification, and the keypad would cover a question about it
                screen.detectedPaymentId != null -> Unit
                // The page says where to find the amount
                screen.interestFrom != null -> Unit
                else -> dialog = DetailsDialog.Amount
            }
        }
    }

    TextDialogs(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    AccountDialogs(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    Sheets(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    ReceiptDialogs(
        state = state,
        onEvent = onEvent,
        onEnterManually = { dialog = DetailsDialog.Amount },
    )
}

private val EditTransactionViewState.isReadingReceipt: Boolean
    get() = receiptNote?.kind == ReceiptNote.Kind.Reading

@Composable
private fun pageTitle(state: EditTransactionViewState, isNew: Boolean): String {
    val waits = state.dueDate != null
    return stringResource(
        when (state.transactionType) {
            TransactionType.EXPENSE -> when {
                isNew -> R.string.new_expense
                waits -> R.string.waiting_payment
                else -> R.string.expense
            }

            TransactionType.INCOME -> when {
                isNew -> R.string.new_income
                waits -> R.string.waiting_income
                else -> R.string.add_income_title
            }

            TransactionType.TRANSFER -> if (isNew) R.string.new_transfer else R.string.transfer
        }
    )
}

/** Where the transaction comes from. */
@Composable
private fun Captions(state: EditTransactionViewState) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        state.displayLoanHelper.loanCaption?.let { CaptionText(it) }
        state.receiptNote?.let { ReceiptNoteCard(it) }
        state.originCaption?.let { CaptionText(it) }
    }
}

@Composable
private fun Details(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onOpen: (DetailsDialog) -> Unit,
) {
    val name = @Composable {
        DetailRow(
            icon = R.drawable.ic_vue_messages_edit,
            label = stringResource(R.string.transaction_name),
            value = state.title,
            empty = stringResource(R.string.add_a_name),
            isLoading = state.isReadingReceipt,
            onClick = { onOpen(DetailsDialog.Name) },
        )
    }
    val isTransfer = state.transactionType == TransactionType.TRANSFER
    Column {
        if (!isTransfer) {
            name()
            CategoryRow(
                category = state.category,
                isLoading = state.isReadingReceipt,
                onClick = { onOpen(DetailsDialog.Category) },
            )
        }
        Accounts(state = state, onOpen = onOpen)
        if (isTransfer && state.customExchangeRateState.showCard) {
            if (state.customExchangeRateState.isMissing) {
                FormMissingRate(onRetry = { onEvent(EditTransactionViewEvent.FindRate) })
            }
            RateRow(state = state, onClick = { onOpen(DetailsDialog.Rate) })
        }
        Dates(state = state, onEvent = onEvent)
        if (isTransfer) {
            name()
            CategoryRow(category = state.category, onClick = { onOpen(DetailsDialog.Category) })
        }
        DetailRow(
            icon = R.drawable.ic_vue_edu_note,
            label = stringResource(R.string.note),
            value = state.description,
            empty = stringResource(R.string.add_a_note),
            onClick = { onOpen(DetailsDialog.Note) },
        )
        DetailRow(
            icon = R.drawable.ic_vue_dev_hashtag,
            label = stringResource(R.string.tags),
            value = state.tags.filter { it.id in state.transactionAssociatedTags }.joinToString { it.name.value },
            empty = stringResource(R.string.add_a_tag),
            onClick = { onOpen(DetailsDialog.Tags) },
        )
        // A loan's payment stays what the loan needs it to be
        if (!isTransfer && !state.displayLoanHelper.isLoanRecord) {
            DetailRow(
                icon = R.drawable.ic_vue_money_transfer,
                label = stringResource(R.string.transaction_kind),
                value = typeName(state.transactionType),
                onClick = { onOpen(DetailsDialog.Type) },
            )
        }
    }
}

@Composable
private fun Accounts(state: EditTransactionViewState, onOpen: (DetailsDialog) -> Unit) {
    val isIncome = state.transactionType == TransactionType.INCOME
    val choose = stringResource(R.string.pick_an_account)
    Column {
        DetailRow(
            icon = R.drawable.ic_vue_money_wallet,
            label = stringResource(if (isIncome) R.string.to else R.string.from),
            value = state.account?.name,
            empty = choose,
            onClick = { onOpen(DetailsDialog.Account) },
        )
        if (state.transactionType == TransactionType.TRANSFER) {
            DetailRow(
                icon = R.drawable.ic_vue_money_wallet,
                label = stringResource(R.string.to),
                value = state.toAccount?.name,
                empty = choose,
                onClick = { onOpen(DetailsDialog.ToAccount) },
            )
        }
    }
}

@Composable
private fun RateRow(state: EditTransactionViewState, onClick: () -> Unit) {
    val rate = state.customExchangeRateState
    val toCurrency = rate.toCurrencyCode ?: state.currency
    val decimals = rateDecimals(rate.exchangeRate, toCurrency)
    DetailRow(
        icon = R.drawable.ic_vue_money_coins,
        label = stringResource(R.string.exchange_rate),
        empty = stringResource(R.string.type_the_rate),
        value = if (rate.isMissing) {
            null
        } else {
            stringResource(
                R.string.rate_and_amount,
                CurrencyDisplay.format("1", state.currency),
                CurrencyDisplay.format(rate.exchangeRate.format(decimals), toCurrency),
                CurrencyDisplay.money(LocalContext.current, rate.convertedAmount ?: 0.0, toCurrency),
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun Dates(state: EditTransactionViewState, onEvent: (EditTransactionViewEvent) -> Unit) {
    val kissosContext = kissosWalletCtx()
    val timeConverter = LocalTimeConverter.current
    val timeProvider = LocalTimeProvider.current
    Column {
        if (state.dueDate != null) {
            val isIncome = state.transactionType == TransactionType.INCOME
            DetailRow(
                icon = R.drawable.ic_vue_main_calendar,
                label = stringResource(if (isIncome) R.string.expected_on else R.string.pay_by),
                value = dayText(state.dueDate),
                onClick = {
                    kissosContext.datePicker(
                        initialDate = with(timeConverter) { state.dueDate.toLocalDate() },
                        upcoming = true,
                    ) {
                        onEvent(EditTransactionViewEvent.OnDueDateChanged(it.atTime(Noon, 0)))
                    }
                },
            )
        }
        if (state.dueDate == null || state.dateTime != null) {
            val time = with(timeConverter) { (state.dateTime ?: timeProvider.utcNow()).toLocalTime() }
            DetailRow(
                icon = R.drawable.ic_vue_main_calendar,
                label = stringResource(R.string.transaction_when),
                value = dayText(state.dateTime),
                onClick = { onEvent(EditTransactionViewEvent.OnChangeDate) },
                end = {
                    IconChip(
                        icon = R.drawable.ic_vue_main_clock,
                        text = with(LocalTimeFormatter.current) { time.format() },
                        onClick = { onEvent(EditTransactionViewEvent.OnChangeTime) },
                        modifier = Modifier.testTag("details_time"),
                    )
                },
            )
        }
    }
}

@Composable
private fun Actions(
    screen: EditTransactionScreen,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onScan: () -> Unit,
    onDelete: () -> Unit,
) {
    val nav = navigation()
    ButtonsRow {
        if (screen.initialTransactionId != null) {
            ActionButton(
                icon = R.drawable.ic_copy,
                text = stringResource(R.string.make_a_copy),
                onClick = { onEvent(EditTransactionViewEvent.Duplicate) },
                modifier = it.testTag("duplicate_button"),
            )
            ActionButton(
                icon = R.drawable.ic_vue_main_trash,
                text = stringResource(R.string.delete),
                onClick = onDelete,
                modifier = it.testTag("delete_button"),
                color = UI.colors.red,
                background = UI.colors.red.copy(alpha = DeleteAlpha),
            )
        } else if (state.transactionType != TransactionType.TRANSFER) {
            ActionButton(
                icon = R.drawable.ic_scan_receipt,
                text = stringResource(R.string.scan_receipt),
                onClick = onScan,
                modifier = it,
            )
            if (state.dueDate == null && state.dateTime == null) {
                ActionButton(
                    icon = R.drawable.ic_planned_payments,
                    text = stringResource(
                        if (state.transactionType == TransactionType.INCOME) {
                            R.string.receive_later
                        } else {
                            R.string.pay_later
                        }
                    ),
                    onClick = {
                        nav.back()
                        nav.navigateTo(state.asPlanned())
                    },
                    modifier = it,
                )
            }
        }
    }
}

private fun EditTransactionViewState.asPlanned(): EditPlannedScreen = EditPlannedScreen(
    plannedPaymentRuleId = null,
    type = transactionType,
    amount = amount,
    accountId = account?.id,
    categoryId = category?.id?.value,
    title = title,
    description = description,
)

@Composable
private fun SaveButton(
    isNew: Boolean,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
) {
    val waits = !isNew && state.dueDate != null
    MainButton(
        text = stringResource(
            when {
                !waits || state.hasChanges -> R.string.save
                state.transactionType == TransactionType.INCOME -> R.string.mark_as_received
                else -> R.string.mark_as_paid
            }
        ),
        enabled = state.ready && state.amount > 0 && !state.customExchangeRateState.isMissing,
        onClick = {
            when {
                !waits -> onEvent(EditTransactionViewEvent.Save(closeScreen = true))
                // Stays open, so that it can be paid after it's changed
                state.hasChanges -> {
                    onEvent(EditTransactionViewEvent.Save(closeScreen = false))
                    onEvent(EditTransactionViewEvent.SetHasChanges(false))
                }

                else -> onEvent(EditTransactionViewEvent.OnPayPlannedPayment)
            }
        },
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
            .testTag("save_details"),
    )
}

@Composable
private fun TextDialogs(
    dialog: DetailsDialog?,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onClose: () -> Unit,
) {
    when (dialog) {
        DetailsDialog.Name -> {
            val before = remember { state.title }
            TextDialog(
                title = stringResource(
                    when (state.transactionType) {
                        TransactionType.EXPENSE -> R.string.name_of_expense
                        TransactionType.INCOME -> R.string.name_of_income
                        TransactionType.TRANSFER -> R.string.name_of_transfer
                    }
                ),
                text = before.orEmpty(),
                suggestions = state.titleSuggestions,
                // The suggestions follow what's typed
                onType = { onEvent(EditTransactionViewEvent.OnTitleChanged(it)) },
                onDismiss = {
                    if (state.title != before) onEvent(EditTransactionViewEvent.OnTitleChanged(before))
                    onClose()
                },
                onDone = {
                    onEvent(EditTransactionViewEvent.OnTitleChanged(it))
                    onClose()
                },
            )
        }

        DetailsDialog.Note -> TextDialog(
            title = stringResource(R.string.note_question),
            text = state.description.orEmpty(),
            singleLine = false,
            onDismiss = onClose,
            onDone = {
                onEvent(EditTransactionViewEvent.OnDescriptionChanged(it.ifBlank { null }))
                onClose()
            },
        )

        DetailsDialog.Type -> ChoiceDialog(
            title = stringResource(R.string.what_is_it),
            options = persistentListOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER),
            selected = state.transactionType,
            name = { typeName(it) },
            look = { typeLook(it) },
            onDismiss = onClose,
            onPick = {
                onEvent(EditTransactionViewEvent.OnSetTransactionType(it))
                onClose()
            },
        )

        else -> Unit
    }
}

@Composable
private fun BoxWithConstraintsScope.AccountDialogs(
    dialog: DetailsDialog?,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onClose: () -> Unit,
) {
    var newAccount by remember { mutableStateOf<AccountModalData?>(null) }
    // Another currency changes the loan too
    var toConfirm by remember { mutableStateOf<Account?>(null) }
    if (dialog == DetailsDialog.Account || dialog == DetailsDialog.ToAccount) {
        val isTo = dialog == DetailsDialog.ToAccount
        AccountDialog(
            title = whichAccount(state.transactionType, isTo = isTo),
            accounts = state.accounts,
            selected = if (isTo) state.toAccount else state.account,
            onDismiss = onClose,
            onAdd = {
                onClose()
                newAccount = AccountModalData(account = null, baseCurrency = state.currency, balance = 0.0)
            },
            onPick = { account ->
                onClose()
                when {
                    isTo -> onEvent(EditTransactionViewEvent.OnToAccountChanged(account))
                    state.displayLoanHelper.isLoan && state.account?.currency != account.currency ->
                        toConfirm = account

                    else -> onEvent(EditTransactionViewEvent.OnAccountChanged(account))
                }
            },
        )
    }
    AccountModal(
        modal = newAccount,
        onCreateAccount = { onEvent(EditTransactionViewEvent.CreateAccount(it)) },
        onEditAccount = { _, _ -> },
        dismiss = { newAccount = null },
    )
    QuestionModal(
        visible = toConfirm != null,
        title = stringResource(R.string.change_account_question),
        description = stringResource(R.string.change_account_hint),
        yes = stringResource(R.string.change_account_yes),
        no = stringResource(R.string.change_account_no),
        dismiss = { toConfirm = null },
    ) {
        toConfirm?.let { onEvent(EditTransactionViewEvent.OnAccountChanged(it)) }
        toConfirm = null
    }
    ProgressModal(
        description = stringResource(R.string.wait_loans),
        visible = state.backgroundProcessingStarted,
    )
}

@Composable
private fun RateSheet(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onClose: () -> Unit,
) {
    val rate = state.customExchangeRateState
    val toCurrency = rate.toCurrencyCode ?: state.currency
    AmountSheet(
        currency = "",
        initialAmount = rate.exchangeRate.takeUnless { rate.isMissing },
        title = stringResource(
            R.string.rate_question,
            CurrencyDisplay.format("1", state.currency),
            CurrencyDisplay.symbol(toCurrency),
        ),
        decimals = if (rate.isMissing) MaxRateDecimals else rateDecimals(rate.exchangeRate, toCurrency),
        onDismiss = onClose,
        onPick = { onEvent(EditTransactionViewEvent.UpdateExchangeRate(it)) },
        aboveAmount = {
            QuietButton(
                text = stringResource(R.string.reset_rate),
                onClick = {
                    onEvent(EditTransactionViewEvent.UpdateExchangeRate(null))
                    onClose()
                },
                color = UI.colors.primary,
            )
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxWithConstraintsScope.Sheets(
    dialog: DetailsDialog?,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onClose: () -> Unit,
) {
    var editedCategory by remember { mutableStateOf<CategoryModalData?>(null) }
    val isTransfer = state.transactionType == TransactionType.TRANSFER

    if (dialog == DetailsDialog.Amount) {
        AmountSheet(
            currency = state.currency,
            initialAmount = state.amount,
            onDismiss = onClose,
            onPick = { onEvent(EditTransactionViewEvent.OnAmountChanged(it)) },
        )
    }
    if (dialog == DetailsDialog.Rate) RateSheet(state = state, onEvent = onEvent, onClose = onClose)
    ChooseCategoryModal(
        visible = dialog == DetailsDialog.Category,
        initialCategory = state.category,
        categories = state.categories,
        showCategoryModal = { editedCategory = CategoryModalData(it) },
        onCategoryChanged = { onEvent(EditTransactionViewEvent.OnCategoryChanged(it)) },
        dismiss = onClose,
    )
    CategoryModal(
        modal = editedCategory,
        onCreateCategory = {
            onEvent(EditTransactionViewEvent.CreateCategory(it))
            onClose()
        },
        onEditCategory = { onEvent(EditTransactionViewEvent.EditCategory(it)) },
        dismiss = { editedCategory = null },
    )
    DeleteModal(
        visible = dialog == DetailsDialog.Delete,
        title = stringResource(
            when (state.transactionType) {
                TransactionType.EXPENSE -> R.string.delete_expense
                TransactionType.INCOME -> R.string.delete_income
                TransactionType.TRANSFER -> R.string.delete_transfer
            }
        ),
        description = deleteDescription(state),
        yes = stringResource(if (isTransfer) R.string.delete_her else R.string.delete_it),
        no = stringResource(if (isTransfer) R.string.keep_her else R.string.keep_it),
        dismiss = onClose,
    ) {
        onEvent(EditTransactionViewEvent.Delete)
    }
    if (dialog == DetailsDialog.Tags) TransactionTags(state = state, onEvent = onEvent, onClose = onClose)
}

@Composable
private fun BoxScope.TransactionTags(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onClose: () -> Unit,
) {
    TagsPage(
        tags = state.tags,
        selected = state.transactionAssociatedTags,
        onToggle = { tag, on ->
            onEvent(
                if (on) {
                    EditTransactionViewEvent.TagEvent.OnTagSelect(tag)
                } else {
                    EditTransactionViewEvent.TagEvent.OnTagDeSelect(tag)
                }
            )
        },
        onDone = onClose,
        changes = TagChanges(
            uses = state.tagUses,
            onAdd = { onEvent(EditTransactionViewEvent.TagEvent.SaveTag(name = it)) },
            onRename = { tag, name ->
                NotBlankTrimmedString.from(name).getOrNull()?.let {
                    onEvent(EditTransactionViewEvent.TagEvent.OnTagEdit(tag, tag.copy(name = it)))
                }
            },
            onDelete = { onEvent(EditTransactionViewEvent.TagEvent.OnTagDelete(it)) },
        ),
    )
}

/** What it is and how much, and what happens to the account's money. */
@Composable
private fun deleteDescription(state: EditTransactionViewState): String {
    val money = CurrencyDisplay.money(LocalContext.current, state.amount, state.currency)
    val what = listOfNotNull(state.title?.takeIf { it.isNotBlank() }, money).joinToString()
    val account = state.account?.name.orEmpty()
    val change = when {
        state.dueDate != null -> stringResource(R.string.delete_waiting)
        state.transactionType == TransactionType.INCOME -> stringResource(R.string.delete_money_out, account)
        else -> stringResource(R.string.delete_money_back, account)
    }
    return "$what. $change"
}

enum class DetailsPreview { Expense, Transfer, TransferWithoutRate, Waiting, ReadingReceipt, FromReceipt }

/** For screenshot tests. */
@Composable
internal fun TransactionDetailsUiTest(preview: DetailsPreview, dark: Boolean) {
    val day = LocalDateTime.parse("2026-12-22T18:42").atZone(ZoneId.systemDefault()).toInstant()
    val lacksRate = preview == DetailsPreview.TransferWithoutRate
    val isTransfer = preview == DetailsPreview.Transfer || lacksRate
    val isReading = preview == DetailsPreview.ReadingReceipt
    val isNew = isReading || preview == DetailsPreview.FromReceipt
    val state = previewState(TransactionType.EXPENSE)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        TransactionDetails(
            screen = EditTransactionScreen(
                initialTransactionId = if (isNew) null else UUID.randomUUID(),
                type = state.transactionType,
            ),
            startNow = false,
            state = state.copy(
                transactionType = if (isTransfer) TransactionType.TRANSFER else TransactionType.EXPENSE,
                amount = if (isReading) 0.0 else state.amount,
                title = "Example Market".takeUnless { isTransfer || isReading },
                category = state.category.takeUnless { isTransfer || isReading },
                receiptNote = when (preview) {
                    DetailsPreview.ReadingReceipt -> ReceiptNote(
                        kind = ReceiptNote.Kind.Reading,
                        title = stringResource(R.string.receipt_reading),
                        text = stringResource(R.string.receipt_step_check_aade),
                    )

                    DetailsPreview.FromReceipt -> ReceiptNote(
                        kind = ReceiptNote.Kind.Found,
                        title = stringResource(R.string.receipt_filled),
                        text = stringResource(R.string.receipt_filled_check),
                    )

                    else -> null
                },
                dateTime = day.takeUnless { preview == DetailsPreview.Waiting },
                dueDate = day.takeIf { preview == DetailsPreview.Waiting },
                toAccount = Account(name = "Travel", currency = "GBP", color = 0).takeIf { isTransfer },
                customExchangeRateState = CustomExchangeRateState(
                    showCard = isTransfer,
                    exchangeRate = PreviewRate,
                    convertedAmount = state.amount * PreviewRate,
                    toCurrencyCode = "GBP",
                    isMissing = lacksRate,
                ),
            ),
            onEvent = {},
        )
    }
}

private const val PreviewRate = 0.85
