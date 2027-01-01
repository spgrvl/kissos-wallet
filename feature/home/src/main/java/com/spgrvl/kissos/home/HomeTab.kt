package com.spgrvl.kissos.home

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.legacy.TransactionHistoryItem
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.frp.forward
import com.spgrvl.kissos.frp.then2
import com.spgrvl.kissos.home.Constants.SWIPE_HORIZONTAL_THRESHOLD
import com.spgrvl.kissos.home.customerjourney.CustomerJourney
import com.spgrvl.kissos.home.customerjourney.CustomerJourneyCardModel
import com.spgrvl.kissos.home.whatsnew.WhatsNew
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.data.model.MainTab
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.horizontalSwipeListener
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.navigation.KissosPreview
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.domain.data.TransactionHistoryDateDivider
import com.spgrvl.kissos.wallet.domain.pure.data.IncomeExpensePair
import com.spgrvl.kissos.wallet.ui.theme.components.BigMessage
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import com.spgrvl.kissos.wallet.ui.theme.components.waitingTransactions
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.QuestionModal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlin.math.absoluteValue

private const val WaitingShown = 3

/** The greeting, the month and the cards; the balance is one more. */
private const val ItemsBeforeWaiting = 3

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.HomeTab() {
    val viewModel: HomeViewModel = screenScopedViewModel()
    val uiState = viewModel.uiState()

    HomeUi(uiState, viewModel::onEvent)
    WhatsNew()
}

@Suppress("LongMethod")
@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.HomeUi(
    uiState: HomeState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kissosContext = kissosWalletCtx()

    var choosePeriodModal: ChoosePeriodModalData? by remember {
        mutableStateOf(null)
    }
    var skipAllModalVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .horizontalSwipeListener(
                sensitivity = SWIPE_HORIZONTAL_THRESHOLD,
                state = rememberSwipeListenerState(),
                onSwipeLeft = {
                    kissosContext.selectMainTab(MainTab.MORE)
                },
                onSwipeRight = {
                    kissosContext.selectMainTab(MainTab.MORE)
                }
            )
    ) {
        if (uiState.loading) {
            HomeTopRow(
                name = uiState.name,
                period = uiState.period,
                onShowMonthModal = {},
                onSelectNextMonth = {},
                onSelectPreviousMonth = {},
            )
            Loading()
            return@Column
        }
        val listState = rememberScrollPositionListState(
            key = "home_lazy_column",
            initialFirstVisibleItemIndex = kissosContext.transactionsListState
                ?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = kissosContext.transactionsListState
                ?.firstVisibleItemScrollOffset ?: 0
        )

        HomeLazyColumn(
            showAll = uiState.showAll,
            onSetShowAll = { onEvent(HomeEvent.SetShowAll(it)) },
            name = uiState.name,
            onShowMonthModal = { choosePeriodModal = ChoosePeriodModalData(period = uiState.period) },
            onSelectNextMonth = { onEvent(HomeEvent.SelectNextMonth) },
            onSelectPreviousMonth = { onEvent(HomeEvent.SelectPreviousMonth) },
            showBalance = uiState.showBalance,
            hideBalance = uiState.hideBalance,
            hideIncome = uiState.hideIncome,
            balance = uiState.balance,
            onBalanceClick = {
                onEvent(HomeEvent.BalanceClick)
            },
            onHiddenBalanceClick = {
                onEvent(HomeEvent.HiddenBalanceClick)
            },
            onHiddenIncomeClick = {
                onEvent(HomeEvent.HiddenIncomeClick)
            },

            period = uiState.period,
            listState = listState,

            baseData = uiState.baseData,

            upcoming = uiState.upcoming,
            overdue = uiState.overdue,
            waitingPayments = uiState.waitingPayments,

            stats = uiState.stats,
            history = uiState.history,

            customerJourneyCards = uiState.customerJourneyCards,
            onDismiss = forward<CustomerJourneyCardModel>() then2 {
                HomeEvent.DismissCustomerJourneyCard(it)
            } then2 onEvent,
            onSkipAllTransactions = {
                skipAllModalVisible = true
            }
        )
    }

    ChoosePeriodModal(
        modal = choosePeriodModal,
        dismiss = {
            choosePeriodModal = null
        },
        onPeriodSelected = forward<TimePeriod>() then2 {
            HomeEvent.SetPeriod(it)
        } then2 onEvent
    )

    QuestionModal(
        visible = skipAllModalVisible,
        title = stringResource(R.string.confirm_skip_all),
        description = stringResource(R.string.confirm_skip_all_description),
        yes = stringResource(R.string.skip_them),
        no = stringResource(R.string.keep_those),
        dismiss = {
            skipAllModalVisible = false
        }
    ) {
        onEvent(HomeEvent.SkipAllPlanned(uiState.overdue))
        skipAllModalVisible = false
    }
}

@Suppress("LongParameterList")
@ExperimentalAnimationApi
@Composable
fun HomeLazyColumn(
    showAll: Boolean,
    onSetShowAll: (Boolean) -> Unit,
    name: String,
    onShowMonthModal: () -> Unit,
    onSelectNextMonth: () -> Unit,
    onSelectPreviousMonth: () -> Unit,
    showBalance: Boolean,
    hideBalance: Boolean,
    hideIncome: Boolean,
    listState: LazyListState,
    period: TimePeriod,

    baseData: AppBaseData,

    upcoming: ImmutableList<Transaction>,
    overdue: ImmutableList<Transaction>,
    waitingPayments: Double,
    balance: BigDecimal,
    stats: IncomeExpensePair,
    history: ImmutableList<TransactionHistoryItem>,

    customerJourneyCards: ImmutableList<CustomerJourneyCardModel>,

    onBalanceClick: () -> Unit,

    onDismiss: (CustomerJourneyCardModel) -> Unit,
    onHiddenBalanceClick: () -> Unit,
    onHiddenIncomeClick: () -> Unit,
    onSkipAllTransactions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var allWaiting by rememberSaveable(period) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val waitingIndex = if (showBalance) ItemsBeforeWaiting + 1 else ItemsBeforeWaiting
    val periodName = period.toDisplayLong(
        startDateOfMonth = kissosWalletCtx().startDayOfMonth,
        timeProvider = LocalTimeProvider.current,
        timeConverter = LocalTimeConverter.current,
        timeFormatter = LocalTimeFormatter.current,
    )
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_lazy_column"),
        state = listState
    ) {
        item {
            HomeTopRow(
                name = name,
                period = period,
                onShowMonthModal = onShowMonthModal,
                onSelectNextMonth = onSelectNextMonth,
                onSelectPreviousMonth = onSelectPreviousMonth,
            )
        }
        item {
            MonthSummary(
                period = period,
                currency = baseData.baseCurrency,
                spent = stats.expense.toDouble().absoluteValue,
                income = stats.income.toDouble(),
                hideIncome = hideIncome,
                onHiddenIncomeClick = onHiddenIncomeClick,
            )
        }
        if (showBalance) {
            item {
                BalanceRow(
                    balance = CurrencyDisplay.money(LocalContext.current, balance.toDouble(), baseData.baseCurrency)
                        .takeUnless { hideBalance },
                    onClick = if (hideBalance) onHiddenBalanceClick else onBalanceClick,
                )
            }
        }

        item {
            CustomerJourney(
                customerJourneyCards = customerJourneyCards,
                onDismiss = onDismiss
            )
        }

        waitingTransactions(
            overdue = overdue,
            upcoming = upcoming,
            baseData = baseData,
            onSkipAll = onSkipAllTransactions,
            paymentsInBase = waitingPayments,
            shown = if (allWaiting) Int.MAX_VALUE else WaitingShown,
            onShowAll = { allWaiting = true },
            onShowLess = {
                allWaiting = false
                // From the end of a long list, back to where it starts
                if (listState.firstVisibleItemIndex > waitingIndex) {
                    scope.launch { listState.scrollToItem(waitingIndex) }
                }
            }.takeIf { allWaiting && overdue.size + upcoming.size > WaitingShown },
        )
        if (showAll) {
            allTransactions(history = history, baseData = baseData, onShowLess = { onSetShowAll(false) })
        } else {
            latestTransactions(
                history = history,
                baseData = baseData,
                // The balance's row has its own space
                spaceAbove = if (showBalance && customerJourneyCards.isEmpty()) 8.dp else 20.dp,
                onShowAll = { onSetShowAll(true) },
            )
        }
        if (history.isEmpty() && overdue.isEmpty() && upcoming.isEmpty()) {
            item {
                BigMessage(
                    icon = R.drawable.ic_vue_edu_note,
                    title = stringResource(R.string.no_transactions),
                    text = stringResource(R.string.no_transactions_description, periodName),
                )
            }
        }
        // Keeps the last row above the bottom bar and its button
        item { Spacer(Modifier.height(140.dp)) }
    }
}

@Suppress("MagicNumber")
private fun previewHistory(): ImmutableList<TransactionHistoryItem> {
    val day = LocalDate.of(2026, 12, 22)
    fun expense(title: String, amount: String) = Transaction(
        accountId = UUID.randomUUID(),
        type = TransactionType.EXPENSE,
        amount = BigDecimal(amount),
        title = title,
        dateTime = day.atTime(10, 0).toInstant(ZoneOffset.UTC),
    )
    return persistentListOf(
        TransactionHistoryDateDivider(date = day, income = 0.0, expenses = 27.35),
        expense(title = "Test Bakery", amount = "4.20"),
        expense(title = "Example Market", amount = "23.15"),
    )
}

@Suppress("MagicNumber")
private fun previewWaiting(vararg payments: Pair<Long, Pair<String, String>>): ImmutableList<Transaction> =
    payments.map { (days, payment) ->
        Transaction(
            accountId = UUID.randomUUID(),
            type = TransactionType.EXPENSE,
            amount = BigDecimal(payment.second),
            title = payment.first,
            dateTime = null,
            dueDate = LocalDate.of(2026, 12, 30).plusDays(days).atTime(10, 0).toInstant(ZoneOffset.UTC),
        )
    }.toImmutableList()

@Suppress("MagicNumber")
@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Preview
@Composable
private fun BoxWithConstraintsScope.PreviewHomeTab(isDark: Boolean = false) {
    KissosPreview(isDark) {
        HomeUi(
            uiState = HomeState(
                loading = false,
                name = "Eleni",
                baseData = AppBaseData(
                    baseCurrency = "EUR",
                    accounts = persistentListOf(),
                    categories = persistentListOf()
                ),
                balance = BigDecimal("1284.50"),
                customerJourneyCards = persistentListOf(),
                history = previewHistory(),
                stats = IncomeExpensePair(income = BigDecimal("1450"), expense = BigDecimal("612.40")),
                upcoming = previewWaiting(4L to ("Internet" to "29.90")),
                overdue = previewWaiting(-2L to ("Rent" to "420"), 0L to ("Phone" to "18.90")),
                waitingPayments = 468.8,
                period = TimePeriod(month = Month.monthsList().last()),
                showBalance = true,
                hideBalance = false,
                hideIncome = false,
                showAll = false,
            ),
            onEvent = {}
        )
    }
}

/** For screenshot testing */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun HomeUiTest(isDark: Boolean) {
    val theme = when (isDark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    KissosWalletPreview(theme) {
        PreviewHomeTab(isDark)
    }
}
