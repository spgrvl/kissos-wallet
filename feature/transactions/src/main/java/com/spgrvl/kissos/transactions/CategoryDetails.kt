package com.spgrvl.kissos.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.horizontalSwipeListener
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.UncategorisedExpensesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.Gray
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.ButtonsRow
import com.spgrvl.kissos.wallet.ui.theme.components.FoldableSection
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionRow
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.components.showLess
import com.spgrvl.kissos.wallet.ui.theme.components.waitingTransactions
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import kotlin.math.roundToInt

private const val DeleteAlpha = 0.1f
private const val Percent = 100
private const val SwipeSensitivity = 150

/** So that changing and deleting the category isn't under a very long list. */
private const val FirstShown = 8

internal val TransactionsScreen.isUncategorised: Boolean
    get() = categoryId == null && unspecifiedCategory == true

/** A report's transfers between accounts, which are shown like a category. */
private val TransactionsScreen.isTransfers: Boolean
    get() = categoryId != null && unspecifiedCategory == true

/** What was spent or received in one category, or without any, and its transactions. */
@Composable
internal fun BoxWithConstraintsScope.CategoryDetails(
    screen: TransactionsScreen,
    state: TransactionsState,
    onEvent: (TransactionsEvent) -> Unit,
) {
    val nav = navigation()
    var edited by remember { mutableStateOf<CategoryModalData?>(null) }
    val swipe = rememberSwipeListenerState()
    Column(
        Modifier
            .fillMaxSize()
            .thenIf(!state.initWithTransactions) {
                horizontalSwipeListener(
                    sensitivity = SwipeSensitivity,
                    state = swipe,
                    onSwipeLeft = { onEvent(TransactionsEvent.NextMonth(screen)) },
                    onSwipeRight = { onEvent(TransactionsEvent.PreviousMonth(screen)) },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        val category = state.category
        val isLoaded = state.baseCurrency.isNotBlank() && (category != null || screen.isUncategorised)
        if (!isLoaded) return@Column
        CategoryContent(
            category = category,
            state = state,
            modifier = Modifier.weight(1f),
            onPeriodClick = {
                onEvent(TransactionsEvent.OnChoosePeriodModalData(ChoosePeriodModalData(period = state.period)))
            },
            canChange = category != null && !screen.isTransfers,
            onEdit = { edited = CategoryModalData(category = category, autoFocusKeyboard = false) },
            onDelete = { onEvent(TransactionsEvent.OnDeleteModal1Visible(true)) },
            onSkipAll = { onEvent(TransactionsEvent.SetSkipAllModalVisible(true)) },
        )
        val isIncome = state.isIncome
        MainButton(
            text = stringResource(if (isIncome) R.string.new_income else R.string.new_expense),
            onClick = {
                nav.navigateTo(
                    EditTransactionScreen(
                        initialTransactionId = null,
                        type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE,
                        categoryId = category?.id?.value?.takeUnless { screen.isTransfers },
                    )
                )
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("category_new_transaction"),
        )
    }
    DeleteModals(
        account = null,
        category = state.category,
        updateAccountNameConfirmation = { onEvent(TransactionsEvent.UpdateAccountDeletionState(it)) },
        enableDeletionButton = state.enableDeletionButton,
        transactionCount = state.transactionCount,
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
    CategoryModal(
        modal = edited,
        onCreateCategory = {},
        onEditCategory = { onEvent(TransactionsEvent.EditCategory(it)) },
        dismiss = { edited = null },
    )
}

/** Only received, e.g. a salary. */
private val TransactionsState.isIncome: Boolean
    get() = income > 0 && expenses <= 0

@Suppress("LongParameterList")
@Composable
private fun CategoryContent(
    category: Category?,
    state: TransactionsState,
    canChange: Boolean,
    onPeriodClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSkipAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAll by rememberSaveable(category?.id?.value, state.period) { mutableStateOf(false) }
    val history = remember(state.history) { state.history.filterIsInstance<Transaction>() }
    val baseData = AppBaseData(
        baseCurrency = state.baseCurrency,
        accounts = state.accounts,
        categories = state.categories,
        showAccountColors = state.showAccountColorsInTransactions,
    )
    LazyColumn(modifier.testTag("category_details")) {
        item { PageTitle(category?.name?.value ?: stringResource(R.string.unspecified)) }
        item { TotalCard(category = category, state = state) }
        item {
            // A report brings its own transactions, so there's no month to change
            if (state.initWithTransactions) {
                Spacer(Modifier.height(12.dp))
            } else {
                Tools(
                    state = state,
                    canSetCategories = category == null && state.expenses > 0,
                    onPeriodClick = onPeriodClick,
                )
            }
        }
        waitingTransactions(
            overdue = state.overdue,
            upcoming = state.upcoming,
            baseData = baseData,
            onSkipAll = onSkipAll,
        )
        val onShowLess = { showAll = false }.takeIf { showAll && history.size > FirstShown }
        rows(
            title = R.string.transactions_done,
            transactions = if (showAll) history else history.take(FirstShown),
            baseData = baseData,
            onShowLess = onShowLess,
        )
        if (history.isEmpty()) {
            item {
                PageText(
                    stringResource(
                        if (category == null) R.string.nothing_uncategorised else R.string.no_transactions_in_category
                    )
                )
            }
        }
        if (!showAll && history.size > FirstShown) {
            item {
                QuietButton(
                    text = stringResource(R.string.all_transactions),
                    onClick = { showAll = true },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = UI.colors.primary,
                )
            }
        }
        onShowLess?.let { showLess(it) }
        if (!canChange) return@LazyColumn
        item {
            ButtonsRow {
                ActionButton(
                    icon = R.drawable.ic_vue_messages_edit,
                    text = stringResource(R.string.change),
                    onClick = onEdit,
                    modifier = it.testTag("edit_category"),
                )
                ActionButton(
                    icon = R.drawable.ic_vue_main_trash,
                    text = stringResource(R.string.delete),
                    onClick = onDelete,
                    modifier = it.testTag("delete_category"),
                    color = UI.colors.red,
                    background = UI.colors.red.copy(alpha = DeleteAlpha),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tools(state: TransactionsState, canSetCategories: Boolean, onPeriodClick: () -> Unit) {
    val nav = navigation()
    val startDay = kissosWalletCtx().startDayOfMonth
    val timeConverter = LocalTimeConverter.current
    val timeProvider = LocalTimeProvider.current
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconChip(
            icon = R.drawable.ic_vue_main_calendar,
            text = periodText(state.period),
            onClick = onPeriodClick,
            modifier = Modifier.testTag("category_period"),
        )
        if (canSetCategories) {
            IconChip(
                icon = R.drawable.ic_vue_money_tag,
                text = stringResource(R.string.set_categories),
                onClick = {
                    val range = state.period.toRange(startDay, timeConverter, timeProvider)
                    nav.navigateTo(UncategorisedExpensesScreen(from = range.from(), to = range.to()))
                },
                modifier = Modifier.testTag("set_categories"),
            )
        }
    }
}

private fun LazyListScope.rows(
    title: Int,
    transactions: List<Transaction>,
    baseData: AppBaseData,
    onShowLess: (() -> Unit)?,
) {
    if (transactions.isEmpty()) return
    item { FoldableSection(stringResource(title), onShowLess) }
    items(items = transactions, key = { it.id.toString() }) {
        TransactionRow(transaction = it, baseData = baseData)
    }
}

@Composable
private fun TotalCard(category: Category?, state: TransactionsState) {
    val context = LocalContext.current
    val background = category?.color?.value?.toComposeColor() ?: Gray
    val color = cardTextColor(background)
    val isIncome = state.isIncome
    val total = state.totalExpenses ?: 0.0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(background, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        val line = @Composable { text: String ->
            Text(text = text, style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Medium))
        }
        line(
            if (state.initWithTransactions) {
                stringResource(if (isIncome) R.string.home_received else R.string.home_spent)
            } else {
                totalLabel(period = state.period, isIncome = isIncome)
            }
        )
        Text(
            modifier = Modifier.testTag("category_total"),
            text = CurrencyDisplay.money(context, if (isIncome) state.income else state.expenses, state.baseCurrency),
            style = UI.typo.nH2.style(color = color, fontWeight = FontWeight.ExtraBold)
        )
        if (state.expenses > 0 && total > 0) {
            val percent = (state.expenses / total * Percent).coerceAtMost(Percent.toDouble())
            line(stringResource(R.string.part_of_spending, if (percent < 1) "<1" else percent.roundToInt().toString()))
        }
        if (!isIncome && state.income > 0) {
            line(
                stringResource(
                    R.string.and_received,
                    CurrencyDisplay.money(context, state.income, state.baseCurrency),
                )
            )
        }
    }
}

/** "In December you spent", or without the month when the period isn't one. */
@Composable
internal fun totalLabel(period: TimePeriod, isIncome: Boolean): String {
    val month = period.month?.takeIf { kissosWalletCtx().startDayOfMonth == 1 }
        ?: return stringResource(if (isIncome) R.string.home_received else R.string.home_spent)
    val name = monthInSentence(month.monthValue)
    val year = period.year?.takeIf { it != LocalTimeProvider.current.localDateNow().year }
    return stringResource(
        if (isIncome) R.string.received_in else R.string.home_spent_in,
        if (year == null) name else "$name $year",
    )
}

/** For screenshot tests. */
@Composable
internal fun CategoryDetailsUiTest(dark: Boolean) {
    val account = Account(name = "Bank", color = 0)
    val category = Category(
        name = NotBlankTrimmedString.unsafe("Groceries"),
        color = ColorInt(PreviewColor.toInt()),
        icon = IconAsset.unsafe("groceries"),
        id = CategoryId(UUID.randomUUID()),
        orderNum = 0.0,
    )
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        CategoryDetails(
            screen = TransactionsScreen(categoryId = category.id.value),
            state = previewState(category = category, account = account),
            onEvent = {},
        )
    }
}

/** For screenshot tests. */
@Composable
internal fun UncategorisedUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        CategoryDetails(
            screen = TransactionsScreen(unspecifiedCategory = true),
            state = previewState(category = null, account = Account(name = "Bank", color = 0)),
            onEvent = {},
        )
    }
}

private const val PreviewColor = 0xFF12B880
private const val PreviewSpent = 31.55
private const val PreviewExpense = 23.15
private const val PreviewMonth = 12
private const val PreviewTotal = 90.0

internal fun previewState(category: Category?, account: Account): TransactionsState {
    val none: ImmutableList<Transaction> = persistentListOf()
    return TransactionsState(
        period = TimePeriod(
            month = Month.fromMonthValue(PreviewMonth),
            year = null,
        ),
        baseCurrency = "EUR",
        currency = "EUR",
        categories = listOfNotNull(category).toImmutableList(),
        accounts = persistentListOf(account),
        account = null,
        category = category,
        balance = -PreviewSpent,
        balanceBaseCurrency = null,
        income = 0.0,
        expenses = PreviewSpent,
        totalExpenses = PreviewTotal,
        initWithTransactions = false,
        treatTransfersAsIncomeExpense = false,
        history = listOf(
            "Example Market" to PreviewExpense,
            "Example Mini Market" to PreviewSpent - PreviewExpense,
        ).map { (shop, amount) ->
            Transaction(
                accountId = account.id,
                type = TransactionType.EXPENSE,
                amount = amount.toBigDecimal(),
                title = shop,
                categoryId = category?.id?.value,
            )
        }.toImmutableList(),
        upcoming = none,
        upcomingExpanded = false,
        upcomingIncome = 0.0,
        upcomingExpenses = 0.0,
        overdue = none,
        overdueExpanded = false,
        overdueIncome = 0.0,
        overdueExpenses = 0.0,
        enableDeletionButton = false,
        transactionCount = 0,
        skipAllModalVisible = false,
        deleteModal1Visible = false,
        choosePeriodModal = null,
        showAccountColorsInTransactions = false,
    )
}
