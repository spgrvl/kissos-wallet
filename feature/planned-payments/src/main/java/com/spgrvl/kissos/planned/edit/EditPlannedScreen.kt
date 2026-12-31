package com.spgrvl.kissos.planned.edit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.planned.list.dayInYear
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.AccountDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.ButtonsRow
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryRow
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.typeLook
import com.spgrvl.kissos.wallet.ui.theme.components.typeName
import com.spgrvl.kissos.wallet.ui.theme.modal.DeleteModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.ChooseCategoryModal
import kotlinx.collections.immutable.persistentListOf
import java.time.LocalDateTime
import java.util.UUID

private const val DeleteAlpha = 0.1f

/** A payment has a day but no time of its own; at noon it stays on that day when the clocks change. */
private const val Noon = 12

private enum class PlannedDialog { Name, Note, Repeat, OtherRepeat, Account, Type, Amount, Category, Delete }

/** Something paid or received again and again, or once later: one line for each detail. */
@Composable
fun BoxWithConstraintsScope.EditPlannedScreen(screen: EditPlannedScreen) {
    val viewModel: EditPlannedViewModel = screenScopedViewModel()
    LaunchedEffect(screen) {
        viewModel.start(screen)
    }
    val state = viewModel.uiState()
    if (state.screen === screen) {
        UI(isNew = screen.plannedPaymentRuleId == null, state = state, onEvent = viewModel::onEvent)
    }
}

@Composable
private fun BoxWithConstraintsScope.UI(
    isNew: Boolean,
    state: EditPlannedScreenState,
    onEvent: (EditPlannedScreenEvent) -> Unit,
) {
    val nav = navigation()
    var dialog by remember { mutableStateOf<PlannedDialog?>(null) }
    val pickDay = rememberDayPicker(state = state, onEvent = onEvent)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PageTitle(pageTitle(state.transactionType, isNew))
            BigAmount(
                amount = state.amount,
                currency = state.currency,
                onClick = { dialog = PlannedDialog.Amount },
            )
            if (isNew && state.title.isNullOrBlank() && state.transactionType == TransactionType.EXPENSE) {
                UsualNames(onPick = { onEvent(EditPlannedScreenEvent.OnTitleChanged(it)) })
            }
            Details(state = state, onOpen = { dialog = it }, onPickDay = pickDay)
            if (!isNew) {
                ButtonsRow {
                    ActionButton(
                        icon = R.drawable.ic_vue_main_trash,
                        text = stringResource(R.string.delete),
                        onClick = { dialog = PlannedDialog.Delete },
                        modifier = it.testTag("delete_button"),
                        color = UI.colors.red,
                        background = UI.colors.red.copy(alpha = DeleteAlpha),
                    )
                }
            }
        }
        MainButton(
            text = stringResource(R.string.save),
            onClick = {
                when {
                    // What it can't be saved without
                    state.amount <= 0 -> dialog = PlannedDialog.Amount
                    state.nextPayment == null -> pickDay()
                    else -> onEvent(EditPlannedScreenEvent.OnSave)
                }
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("save_planned"),
        )
    }

    LaunchedEffect(Unit) {
        if (isNew && state.amount == 0.0) dialog = PlannedDialog.Amount
    }

    TextDialogs(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
    ChoiceDialogs(dialog = dialog, state = state, onEvent = onEvent, onOpen = { dialog = it })
    Sheets(dialog = dialog, state = state, onEvent = onEvent, onClose = { dialog = null })
}

@Composable
private fun pageTitle(type: TransactionType, isNew: Boolean): String {
    val isIncome = type == TransactionType.INCOME
    return stringResource(
        when {
            isNew -> if (isIncome) R.string.new_income else R.string.new_planned_payment
            else -> if (isIncome) R.string.add_income_title else R.string.planned_payment
        }
    )
}

@Composable
private fun rememberDayPicker(
    state: EditPlannedScreenState,
    onEvent: (EditPlannedScreenEvent) -> Unit,
): () -> Unit {
    val kissosContext = kissosWalletCtx()
    return {
        kissosContext.datePicker(initialDate = state.nextPayment?.toLocalDate(), upcoming = true) {
            onEvent(EditPlannedScreenEvent.OnNextPaymentChanged(it.atTime(Noon, 0)))
        }
    }
}

/** What most people pay again and again, so that they don't have to type it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UsualNames(onPick: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        listOf(R.string.usual_rent, R.string.usual_electricity, R.string.usual_mobile, R.string.usual_subscription)
            .map { stringResource(it) }
            .forEach { name ->
                SuggestionChip(
                    onClick = { onPick(name) },
                    label = { Text(text = name, fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(16.dp),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = UI.colors.primaryTint,
                        labelColor = UI.colors.pureInverse,
                    ),
                    border = null,
                )
            }
    }
}

@Composable
private fun Details(state: EditPlannedScreenState, onOpen: (PlannedDialog) -> Unit, onPickDay: () -> Unit) {
    val isIncome = state.transactionType == TransactionType.INCOME
    Column {
        DetailRow(
            icon = R.drawable.ic_vue_messages_edit,
            label = stringResource(R.string.transaction_name),
            value = state.title,
            empty = stringResource(R.string.add_a_name),
            onClick = { onOpen(PlannedDialog.Name) },
        )
        DetailRow(
            icon = R.drawable.ic_refresh,
            label = stringResource(R.string.how_often_label),
            value = repeatText(state.repeat),
            onClick = { onOpen(PlannedDialog.Repeat) },
        )
        DetailRow(
            icon = R.drawable.ic_vue_main_calendar,
            label = stringResource(
                when {
                    state.oneTime -> R.string.transaction_when
                    isIncome -> R.string.next_income
                    else -> R.string.next_payment
                }
            ),
            value = state.nextPayment?.let { dayInYear(it.toLocalDate()) },
            empty = stringResource(R.string.pick_a_day),
            onClick = onPickDay,
        )
        DetailRow(
            icon = R.drawable.ic_vue_money_wallet,
            label = stringResource(if (isIncome) R.string.to else R.string.from),
            value = state.account?.name,
            empty = stringResource(R.string.pick_an_account),
            onClick = { onOpen(PlannedDialog.Account) },
        )
        CategoryRow(category = state.category, onClick = { onOpen(PlannedDialog.Category) })
        DetailRow(
            icon = R.drawable.ic_vue_edu_note,
            label = stringResource(R.string.note),
            value = state.description,
            empty = stringResource(R.string.add_a_note),
            onClick = { onOpen(PlannedDialog.Note) },
        )
        DetailRow(
            icon = R.drawable.ic_vue_money_transfer,
            label = stringResource(R.string.transaction_kind),
            value = typeName(state.transactionType),
            onClick = { onOpen(PlannedDialog.Type) },
        )
    }
}

private val EditPlannedScreenState.repeat: Repeat
    get() = Repeat(every = intervalN.takeUnless { oneTime }, type = intervalType ?: IntervalType.MONTH)

@Composable
private fun TextDialogs(
    dialog: PlannedDialog?,
    state: EditPlannedScreenState,
    onEvent: (EditPlannedScreenEvent) -> Unit,
    onClose: () -> Unit,
) {
    when (dialog) {
        PlannedDialog.Name -> TextDialog(
            title = stringResource(
                if (state.transactionType == TransactionType.INCOME) {
                    R.string.name_of_planned_income
                } else {
                    R.string.name_of_planned_expense
                }
            ),
            text = state.title.orEmpty(),
            onDismiss = onClose,
            onDone = {
                onEvent(EditPlannedScreenEvent.OnTitleChanged(it.ifBlank { null }))
                onClose()
            },
        )

        PlannedDialog.Note -> TextDialog(
            title = stringResource(R.string.note_question),
            text = state.description.orEmpty(),
            singleLine = false,
            onDismiss = onClose,
            onDone = {
                onEvent(EditPlannedScreenEvent.OnDescriptionChanged(it.ifBlank { null }))
                onClose()
            },
        )

        else -> Unit
    }
}

@Composable
private fun BoxWithConstraintsScope.ChoiceDialogs(
    dialog: PlannedDialog?,
    state: EditPlannedScreenState,
    onEvent: (EditPlannedScreenEvent) -> Unit,
    onOpen: (PlannedDialog?) -> Unit,
) {
    var newAccount by remember { mutableStateOf<AccountModalData?>(null) }
    val onClose = { onOpen(null) }
    val onRepeat = { repeat: Repeat ->
        onEvent(
            EditPlannedScreenEvent.OnRepeatChanged(
                oneTime = repeat.every == null,
                intervalN = repeat.every ?: 1,
                intervalType = repeat.type,
            )
        )
        onClose()
    }
    val isIncome = state.transactionType == TransactionType.INCOME
    when (dialog) {
        PlannedDialog.Repeat -> RepeatDialog(
            selected = state.repeat,
            isIncome = isIncome,
            onDismiss = onClose,
            onOther = { onOpen(PlannedDialog.OtherRepeat) },
            onPick = onRepeat,
        )

        PlannedDialog.OtherRepeat -> OtherRepeatDialog(
            selected = state.repeat,
            isIncome = isIncome,
            onDismiss = onClose,
            onPick = onRepeat,
        )

        PlannedDialog.Account -> AccountDialog(
            title = stringResource(if (isIncome) R.string.receives_where else R.string.pays_from_where),
            accounts = state.accounts,
            selected = state.account,
            onDismiss = onClose,
            onAdd = {
                onClose()
                newAccount = AccountModalData(account = null, baseCurrency = state.currency, balance = 0.0)
            },
            onPick = {
                onEvent(EditPlannedScreenEvent.OnAccountChanged(it))
                onClose()
            },
        )

        PlannedDialog.Type -> ChoiceDialog(
            title = stringResource(R.string.what_is_it),
            options = persistentListOf(TransactionType.EXPENSE, TransactionType.INCOME),
            selected = state.transactionType,
            name = { typeName(it) },
            look = { typeLook(it) },
            onDismiss = onClose,
            onPick = {
                onEvent(EditPlannedScreenEvent.OnSetTransactionType(it))
                onClose()
            },
        )

        else -> Unit
    }
    AccountModal(
        modal = newAccount,
        onCreateAccount = { onEvent(EditPlannedScreenEvent.OnCreateAccount(it)) },
        onEditAccount = { _, _ -> },
        dismiss = { newAccount = null },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxWithConstraintsScope.Sheets(
    dialog: PlannedDialog?,
    state: EditPlannedScreenState,
    onEvent: (EditPlannedScreenEvent) -> Unit,
    onClose: () -> Unit,
) {
    var editedCategory by remember { mutableStateOf<CategoryModalData?>(null) }
    AmountModal(
        id = remember(state.amount, state.currency) { UUID.randomUUID() },
        visible = dialog == PlannedDialog.Amount,
        currency = state.currency,
        initialAmount = state.amount.takeIf { it > 0 },
        dismiss = onClose,
        amountSpacerTop = 40.dp,
        onAmountChanged = { onEvent(EditPlannedScreenEvent.OnAmountChanged(it)) },
    )
    ChooseCategoryModal(
        visible = dialog == PlannedDialog.Category,
        initialCategory = state.category,
        categories = state.categories,
        showCategoryModal = { editedCategory = CategoryModalData(it) },
        onCategoryChanged = { onEvent(EditPlannedScreenEvent.OnCategoryChanged(it)) },
        dismiss = onClose,
    )
    CategoryModal(
        modal = editedCategory,
        onCreateCategory = {
            onEvent(EditPlannedScreenEvent.OnCreateCategory(it))
            onClose()
        },
        onEditCategory = { onEvent(EditPlannedScreenEvent.OnEditCategory(it)) },
        dismiss = { editedCategory = null },
    )
    DeleteModal(
        visible = dialog == PlannedDialog.Delete,
        title = stringResource(R.string.delete_payment),
        description = stringResource(R.string.planned_payment_confirm_deletion_description),
        yes = stringResource(R.string.delete_her),
        no = stringResource(R.string.keep_her),
        dismiss = onClose,
    ) {
        onEvent(EditPlannedScreenEvent.OnDelete)
    }
}

/** For screenshot tests. */
@Composable
internal fun EditPlannedUiTest(isNew: Boolean, dark: Boolean) {
    val account = Account(name = "Bank", color = 0)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            isNew = isNew,
            state = EditPlannedScreenState(
                screen = null,
                currency = "EUR",
                categories = persistentListOf(),
                accounts = persistentListOf(account),
                transactionType = TransactionType.EXPENSE,
                nextPayment = LocalDateTime.parse("2027-01-02T12:00").takeUnless { isNew },
                intervalN = 1,
                intervalType = IntervalType.MONTH,
                oneTime = false,
                account = account,
                category = null,
                amount = PreviewAmount,
                title = "Example Rent".takeUnless { isNew },
                description = null,
            ),
            onEvent = {},
        )
    }
}

private const val PreviewAmount = 420.0
