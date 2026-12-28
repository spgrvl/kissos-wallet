package com.spgrvl.kissos.transaction

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.ui.component.tags.ShowTagModal
import com.spgrvl.kissos.legacy.utils.format
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.MainScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.CustomExchangeRateState
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.dayText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.DeleteModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ProgressModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.ChooseCategoryModal
import kotlinx.collections.immutable.persistentListOf
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

private const val LargeText = 1.3f
private const val DeleteAlpha = 0.1f
private const val SuggestionsShown = 4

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
            Amount(state = state, onClick = { dialog = DetailsDialog.Amount })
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
        SaveButton(isNew = screen.initialTransactionId == null, state = state, onEvent = onEvent)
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
                else -> dialog = DetailsDialog.Amount
            }
        }
    }

    TextDialogs(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    AccountDialogs(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    Sheets(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    ReceiptDialogs(
        dialog = state.receiptDialog,
        categories = state.categories,
        onEvent = onEvent,
        onEnterManually = { dialog = DetailsDialog.Amount },
    )
}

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

@Composable
private fun Amount(state: EditTransactionViewState, onClick: () -> Unit) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.change_amount), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .testTag("details_amount"),
        text = CurrencyDisplay.money(LocalContext.current, state.amount, state.currency),
        textAlign = TextAlign.Center,
        style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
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
        state.displayLoanHelper.loanCaption?.let { ReceiptCaptionText(ReceiptCaption(it, isWarning = false)) }
        if (state.receiptProgress != null) {
            ReceiptProgressView(state.receiptProgress)
        } else {
            state.receiptCaption?.let { ReceiptCaptionText(it) }
        }
        state.originCaption?.let { ReceiptCaptionText(ReceiptCaption(it, isWarning = false)) }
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
            onClick = { onOpen(DetailsDialog.Name) },
        )
    }
    val isTransfer = state.transactionType == TransactionType.TRANSFER
    Column {
        if (!isTransfer) {
            name()
            CategoryRow(state = state, onClick = { onOpen(DetailsDialog.Category) })
        }
        Accounts(state = state, onOpen = onOpen)
        if (isTransfer && state.customExchangeRateState.showCard) {
            RateRow(state = state, onClick = { onOpen(DetailsDialog.Rate) })
        }
        Dates(state = state, onEvent = onEvent)
        if (isTransfer) {
            name()
            CategoryRow(state = state, onClick = { onOpen(DetailsDialog.Category) })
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
private fun typeName(type: TransactionType): String = stringResource(
    when (type) {
        TransactionType.INCOME -> R.string.add_income_title
        TransactionType.EXPENSE -> R.string.expense
        TransactionType.TRANSFER -> R.string.transfer
    }
)

@Composable
private fun CategoryRow(state: EditTransactionViewState, onClick: () -> Unit) {
    DetailRow(
        icon = R.drawable.ic_custom_category_s,
        label = stringResource(R.string.category),
        value = state.category?.name?.value,
        empty = stringResource(R.string.add_a_category),
        onClick = onClick,
        iconContent = state.category?.let { category ->
            {
                ItemIconSDefaultIcon(
                    iconName = category.icon?.id,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    tint = UI.colors.pureInverse,
                )
            }
        },
    )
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
    DetailRow(
        icon = R.drawable.ic_vue_money_coins,
        label = stringResource(R.string.exchange_rate),
        value = stringResource(
            R.string.rate_and_amount,
            CurrencyDisplay.format("1", state.currency),
            CurrencyDisplay.format(rate.exchangeRate.format(rateDecimals(rate.exchangeRate, toCurrency)), toCurrency),
            CurrencyDisplay.money(LocalContext.current, rate.convertedAmount ?: 0.0, toCurrency),
        ),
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
                    kissosContext.datePicker(initialDate = with(timeConverter) { state.dueDate.toLocalDate() }) {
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

/** One detail: what it is and, under it, what it's set to, or what a tap does when it's [empty]. */
@Suppress("LongParameterList")
@Composable
private fun DetailRow(
    @DrawableRes icon: Int,
    label: String,
    value: String?,
    onClick: () -> Unit,
    empty: String = "",
    iconContent: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
) {
    val isEmpty = value.isNullOrBlank()
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (iconContent != null) {
                    iconContent()
                } else {
                    Icon(
                        modifier = Modifier.size(22.dp),
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = UI.colors.pureInverse,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
                Text(
                    text = if (isEmpty) empty else value.orEmpty(),
                    style = UI.typo.nB2.style(
                        color = if (isEmpty) UI.colors.primary else UI.colors.pureInverse,
                        fontWeight = FontWeight.Bold,
                    )
                )
            }
            if (end != null) {
                end()
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = secondaryTextColor,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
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
    typeChosen = true,
)

/** Side by side, or one under the other when the text is large. */
@Composable
private fun ButtonsRow(buttons: @Composable (Modifier) -> Unit) {
    val padding = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(modifier = padding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            buttons(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = padding.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            buttons(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ActionButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = UI.colors.pureInverse,
    background: Color = UI.colors.medium,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
        )
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = text,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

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
        enabled = state.ready && state.amount > 0,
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
                title = stringResource(R.string.transaction_name),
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
            title = stringResource(R.string.note),
            text = state.description.orEmpty(),
            singleLine = false,
            onDismiss = onClose,
            onDone = {
                onEvent(EditTransactionViewEvent.OnDescriptionChanged(it.ifBlank { null }))
                onClose()
            },
        )

        DetailsDialog.Type -> ChoiceDialog(
            title = stringResource(R.string.transaction_kind),
            options = persistentListOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER),
            selected = state.transactionType,
            name = { typeName(it) },
            onDismiss = onClose,
            onPick = {
                onEvent(EditTransactionViewEvent.OnSetTransactionType(it))
                onClose()
            },
        )

        else -> Unit
    }
}

@Suppress("LongParameterList")
@Composable
private fun TextDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
    singleLine: Boolean = true,
    suggestions: Set<String> = emptySet(),
    onType: (String) -> Unit = {},
) {
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("details_text"),
                    value = value,
                    singleLine = singleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone(value.text) }),
                    onValueChange = {
                        val typed = it.text != value.text
                        value = it
                        if (typed) onType(it.text)
                    },
                )
                suggestions.filter { it != value.text }.take(SuggestionsShown).forEach { suggestion ->
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onDone(suggestion) }
                            .padding(vertical = 14.dp),
                        text = suggestion,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(value.text) }) { Text(stringResource(R.string.done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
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
        val selected = if (isTo) state.toAccount else state.account
        ChoiceDialog(
            title = stringResource(R.string.pick_an_account),
            options = state.accounts,
            selected = state.accounts.find { it.id == selected?.id },
            name = { it?.name.orEmpty() },
            onDismiss = onClose,
            more = {
                TextButton(
                    onClick = {
                        onClose()
                        newAccount = AccountModalData(account = null, baseCurrency = state.currency, balance = 0.0)
                    }
                ) {
                    Text(stringResource(R.string.add_account))
                }
            },
            onPick = { account ->
                onClose()
                when {
                    account == null -> Unit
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
    DeleteModal(
        visible = toConfirm != null,
        title = stringResource(R.string.confirm_account_change),
        description = stringResource(R.string.confirm_account_change_description),
        buttonText = stringResource(R.string.confirm),
        iconStart = R.drawable.ic_agreed,
        dismiss = { toConfirm = null },
    ) {
        toConfirm?.let { onEvent(EditTransactionViewEvent.OnAccountChanged(it)) }
        toConfirm = null
    }
    ProgressModal(
        title = stringResource(R.string.confirm_account_change),
        description = stringResource(R.string.confirm_account_loan_change),
        visible = state.backgroundProcessingStarted,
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
    val rate = state.customExchangeRateState

    AmountModal(
        id = remember(state.amount, state.currency) { UUID.randomUUID() },
        visible = dialog == DetailsDialog.Amount,
        currency = state.currency,
        initialAmount = state.amount.takeIf { it > 0 },
        dismiss = onClose,
        amountSpacerTop = 40.dp,
        onAmountChanged = { onEvent(EditTransactionViewEvent.OnAmountChanged(it)) },
    )
    AmountModal(
        id = remember(rate.exchangeRate) { UUID.randomUUID() },
        visible = dialog == DetailsDialog.Rate,
        currency = "",
        initialAmount = rate.exchangeRate,
        dismiss = onClose,
        decimalCountMax = rateDecimals(rate.exchangeRate, rate.toCurrencyCode ?: state.currency),
        Header = {
            QuietButton(
                text = stringResource(R.string.reset_rate),
                onClick = {
                    onEvent(EditTransactionViewEvent.UpdateExchangeRate(null))
                    onClose()
                },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp),
                color = UI.colors.primary,
            )
        },
        amountSpacerTop = 16.dp,
        onAmountChanged = { onEvent(EditTransactionViewEvent.UpdateExchangeRate(it)) },
    )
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
        title = stringResource(R.string.confirm_deletion),
        description = stringResource(R.string.transaction_confirm_deletion_description),
        dismiss = onClose,
    ) {
        onEvent(EditTransactionViewEvent.Delete)
    }
    ShowTagModal(
        visible = dialog == DetailsDialog.Tags,
        onDismiss = {
            onClose()
            // Reset TagList, avoids showing incorrect tag list when user has searched for a tag
            onEvent(EditTransactionViewEvent.TagEvent.OnTagSearch(""))
        },
        allTagList = state.tags,
        selectedTagList = state.transactionAssociatedTags,
        onTagAdd = { onEvent(EditTransactionViewEvent.TagEvent.SaveTag(name = it)) },
        onTagEdit = { old, new -> onEvent(EditTransactionViewEvent.TagEvent.OnTagEdit(old, new)) },
        onTagDelete = { onEvent(EditTransactionViewEvent.TagEvent.OnTagDelete(it)) },
        onTagSelected = { onEvent(EditTransactionViewEvent.TagEvent.OnTagSelect(it)) },
        onTagDeSelected = { onEvent(EditTransactionViewEvent.TagEvent.OnTagDeSelect(it)) },
        onTagSearch = { onEvent(EditTransactionViewEvent.TagEvent.OnTagSearch(it)) },
    )
}

enum class DetailsPreview { Expense, Transfer, Waiting }

/** For screenshot tests. */
@Composable
internal fun TransactionDetailsUiTest(preview: DetailsPreview, dark: Boolean) {
    val day = LocalDateTime.parse("2026-12-22T18:42").atZone(ZoneId.systemDefault()).toInstant()
    val isTransfer = preview == DetailsPreview.Transfer
    val state = previewState(TransactionType.EXPENSE)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        TransactionDetails(
            screen = EditTransactionScreen(initialTransactionId = UUID.randomUUID(), type = state.transactionType),
            startNow = false,
            state = state.copy(
                transactionType = if (isTransfer) TransactionType.TRANSFER else TransactionType.EXPENSE,
                title = "Example Market".takeUnless { isTransfer },
                category = state.category.takeUnless { isTransfer },
                dateTime = day.takeUnless { preview == DetailsPreview.Waiting },
                dueDate = day.takeIf { preview == DetailsPreview.Waiting },
                toAccount = Account(name = "Travel", currency = "GBP", color = 0).takeIf { isTransfer },
                customExchangeRateState = CustomExchangeRateState(
                    showCard = isTransfer,
                    exchangeRate = PreviewRate,
                    convertedAmount = state.amount * PreviewRate,
                    toCurrencyCode = "GBP",
                ),
            ),
            onEvent = {},
        )
    }
}

private const val PreviewRate = 0.85
