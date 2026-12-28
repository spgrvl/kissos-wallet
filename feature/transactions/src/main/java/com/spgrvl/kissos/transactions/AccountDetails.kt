package com.spgrvl.kissos.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.horizontalSwipeListener
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.TransactionHistoryDateDivider
import com.spgrvl.kissos.wallet.ui.theme.components.AmountSection
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionRow
import com.spgrvl.kissos.wallet.ui.theme.components.byDay
import com.spgrvl.kissos.wallet.ui.theme.components.dateText
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.findContrastTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDate
import java.util.UUID

private const val SwipeSensitivity = 150
private const val LineAlpha = 0.35f

/** What's in one account and all its transactions, day by day like in a bank's list. */
@Composable
internal fun BoxWithConstraintsScope.AccountDetails(
    screen: TransactionsScreen,
    state: TransactionsState,
    onEvent: (TransactionsEvent) -> Unit,
) {
    val nav = navigation()
    var edited by remember { mutableStateOf<AccountModalData?>(null) }
    val swipe = rememberSwipeListenerState()
    Column(
        Modifier
            .fillMaxSize()
            .horizontalSwipeListener(
                sensitivity = SwipeSensitivity,
                state = swipe,
                onSwipeLeft = { onEvent(TransactionsEvent.NextMonth(screen)) },
                onSwipeRight = { onEvent(TransactionsEvent.PreviousMonth(screen)) },
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        val account = state.account ?: return@Column
        val edit = { balanceOnly: Boolean ->
            edited = AccountModalData(
                account = account,
                baseCurrency = state.currency,
                balance = state.balance,
                adjustBalanceMode = balanceOnly,
                autoFocusKeyboard = false,
            )
        }
        AccountContent(
            account = account,
            state = state,
            onEdit = edit,
            onEvent = onEvent,
            modifier = Modifier.weight(1f),
        )
        MainButton(
            text = stringResource(R.string.new_expense),
            onClick = {
                nav.navigateTo(
                    EditTransactionScreen(
                        initialTransactionId = null,
                        type = TransactionType.EXPENSE,
                        accountId = account.id,
                    )
                )
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("account_new_transaction"),
        )
    }
    AccountModal(
        modal = edited,
        onCreateAccount = {},
        onEditAccount = { account, balance -> onEvent(TransactionsEvent.EditAccount(screen, account, balance)) },
        dismiss = { edited = null },
        onDelete = {
            edited = null
            onEvent(TransactionsEvent.OnDeleteModal1Visible(true))
        },
    )
    DeleteModals(
        account = state.account,
        category = null,
        updateAccountNameConfirmation = { onEvent(TransactionsEvent.UpdateAccountDeletionState(it)) },
        enableDeletionButton = state.enableDeletionButton,
        onDelete = { onEvent(TransactionsEvent.Delete(screen)) },
        skipAllModalVisible = state.skipAllModalVisible,
        onSkipAllModalVisible = { onEvent(TransactionsEvent.SetSkipAllModalVisible(it)) },
        onSkipAllTransactions = { onEvent(TransactionsEvent.SkipTransactions(screen, it)) },
        overdue = state.overdue,
        deleteModal1Visible = state.deleteModal1Visible,
        setDeleteModal1Visible = { onEvent(TransactionsEvent.OnDeleteModal1Visible(it)) },
    )
    ChoosePeriodModal(
        modal = state.choosePeriodModal,
        dismiss = { onEvent(TransactionsEvent.OnChoosePeriodModalData(null)) },
    ) {
        onEvent(TransactionsEvent.SetPeriod(screen = screen, period = it))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountContent(
    account: Account,
    state: TransactionsState,
    onEdit: (balanceOnly: Boolean) -> Unit,
    onEvent: (TransactionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = remember(state.history) { state.history.byDay() }
    val baseData = AppBaseData(
        baseCurrency = state.baseCurrency,
        accounts = state.accounts,
        categories = state.categories,
    )
    LazyColumn(modifier.testTag("account_details")) {
        item { PageTitle(account.name) }
        item { BalanceCard(account = account, state = state, onClick = { onEdit(true) }) }
        item {
            FlowRow(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconChip(
                    icon = R.drawable.ic_vue_main_calendar,
                    text = periodText(state.period),
                    onClick = {
                        onEvent(
                            TransactionsEvent.OnChoosePeriodModalData(ChoosePeriodModalData(period = state.period))
                        )
                    },
                    modifier = Modifier.testTag("account_period"),
                )
                IconChip(
                    icon = R.drawable.ic_vue_messages_edit,
                    text = stringResource(R.string.change),
                    onClick = { onEdit(false) },
                    modifier = Modifier.testTag("edit_account"),
                )
            }
        }
        waiting(
            state = state,
            baseData = baseData,
            onSkipAll = { onEvent(TransactionsEvent.SetSkipAllModalVisible(true)) },
        )
        days.forEach { day ->
            item(key = day.date.toString()) {
                AmountSection(
                    text = dateText(day.date),
                    amount = day.income - day.expenses,
                    currency = state.baseCurrency,
                )
            }
            items(items = day.transactions, key = { it.id.toString() }) {
                TransactionRow(transaction = it, baseData = baseData, showDay = false, accountId = account.id)
            }
        }
        if (days.isEmpty()) {
            item { PageText(stringResource(R.string.no_transactions_in_account)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalanceCard(account: Account, state: TransactionsState, onClick: () -> Unit) {
    val context = LocalContext.current
    val background = account.color.toComposeColor()
    val color = findContrastTextColor(background)
    val line = @Composable { text: String ->
        Text(text = text, style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Medium))
    }
    val part = @Composable { label: String, amount: Double ->
        Column {
            line(label)
            Text(
                text = CurrencyDisplay.money(context, amount, state.currency),
                style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.ExtraBold)
            )
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .clickable(onClickLabel = stringResource(R.string.change_amount), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        line(stringResource(R.string.account_has_now))
        Text(
            modifier = Modifier.testTag("account_balance"),
            text = CurrencyDisplay.money(context, state.balance, state.currency),
            style = UI.typo.nH2.style(color = color, fontWeight = FontWeight.ExtraBold)
        )
        val inMainCurrency = state.balanceBaseCurrency
        if (inMainCurrency != null && state.currency != state.baseCurrency) {
            line(CurrencyDisplay.money(context, inMainCurrency, state.baseCurrency))
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = color.copy(alpha = LineAlpha))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            part(totalLabel(period = state.period, isIncome = true), state.income)
            part(stringResource(R.string.home_spent), state.expenses)
        }
    }
}

private const val PreviewColor = 0xFF35247F
private const val PreviewBalance = 842.3
private const val PreviewIncome = 1450.0
private const val PreviewYear = 2025

/** For screenshot tests. */
@Composable
internal fun AccountDetailsUiTest(dark: Boolean) {
    val account = Account(name = "Bank", color = PreviewColor.toInt())
    val category = Category(
        name = NotBlankTrimmedString.unsafe("Groceries"),
        color = ColorInt(PreviewColor.toInt()),
        icon = IconAsset.unsafe("groceries"),
        id = CategoryId(UUID.randomUUID()),
        orderNum = 0.0,
    )
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        val state = previewState(category = category, account = account)
        val days = state.history.flatMapIndexed { index, transaction ->
            listOf(
                TransactionHistoryDateDivider(
                    date = LocalDate.of(PreviewYear, 1, 1).minusDays(index.toLong()),
                    income = 0.0,
                    expenses = state.expenses / state.history.size,
                ),
                transaction,
            )
        }
        AccountDetails(
            screen = TransactionsScreen(accountId = account.id),
            state = state.copy(
                account = account,
                category = null,
                balance = PreviewBalance,
                income = PreviewIncome,
                history = days.toImmutableList(),
            ),
            onEvent = {},
        )
    }
}
