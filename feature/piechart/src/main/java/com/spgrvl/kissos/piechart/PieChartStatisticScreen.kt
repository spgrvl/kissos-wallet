package com.spgrvl.kissos.piechart

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.horizontalSwipeListener
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.navigation.CompareMonthsScreen
import com.spgrvl.kissos.navigation.PieChartStatisticScreen
import com.spgrvl.kissos.navigation.ReportScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.UncategorisedExpensesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.roundToInt

private const val SwipeSensitivity = 150
private const val Percent = 100

@Composable
fun BoxWithConstraintsScope.PieChartStatisticScreen(screen: PieChartStatisticScreen) {
    val viewModel: PieChartStatisticViewModel = screenScopedViewModel()
    val state = viewModel.uiState()
    LaunchedEffect(Unit) {
        viewModel.onEvent(PieChartStatisticEvent.OnStart(screen))
    }
    UI(state = state, onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: PieChartStatisticState,
    onEvent: (PieChartStatisticEvent) -> Unit,
) {
    val nav = navigation()
    val swipe = rememberSwipeListenerState()
    // A report brings its own transactions, so there's no month to change
    val canChange = !state.showCloseButtonOnly
    Column(
        Modifier
            .fillMaxSize()
            .thenIf(canChange) {
                horizontalSwipeListener(
                    sensitivity = SwipeSensitivity,
                    state = swipe,
                    onSwipeLeft = { onEvent(PieChartStatisticEvent.OnSelectNextMonth) },
                    onSwipeRight = { onEvent(PieChartStatisticEvent.OnSelectPreviousMonth) },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(
            modifier = Modifier.weight(1f).testTag("statistics"),
            state = rememberScrollPositionListState(key = "item_pie_chart_lazy_column"),
        ) {
            statistics(state = state, canChange = canChange, onEvent = onEvent)
        }
    }

    ChoosePeriodModal(
        modal = state.choosePeriodModal,
        dismiss = { onEvent(PieChartStatisticEvent.OnShowMonthModal(null)) },
    ) {
        onEvent(PieChartStatisticEvent.OnSetPeriod(it))
    }
}

private fun LazyListScope.statistics(
    state: PieChartStatisticState,
    canChange: Boolean,
    onEvent: (PieChartStatisticEvent) -> Unit,
) {
    val items = state.categoryAmounts.filter { it.amount != 0.0 }
    val isExpense = state.transactionType == TransactionType.EXPENSE
    // The pages that these open show all the accounts
    val showsAll = canChange && state.accountIdFilterList.isEmpty()
    item { PageTitle(stringResource(R.string.more_statistics)) }
    if (canChange) {
        item {
            Choices(type = state.transactionType, onType = { onEvent(PieChartStatisticEvent.OnSetType(it)) }) {
                IconChip(
                    icon = R.drawable.ic_vue_main_calendar,
                    text = periodText(state.period),
                    onClick = { onEvent(PieChartStatisticEvent.OnShowMonthModal(state.period)) },
                    modifier = Modifier.testTag("statistics_period"),
                )
            }
        }
    }
    if (items.isEmpty()) {
        item {
            PageText(
                text = stringResource(
                    if (isExpense) R.string.statistics_no_expenses else R.string.statistics_no_income
                ),
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
    } else {
        item { Circle(items = items, state = state) }
    }
    if (showsAll) {
        item {
            val nav = navigation()
            MenuRow(
                icon = R.drawable.ic_vue_chart_chart,
                title = stringResource(R.string.compare_with_others),
                description = stringResource(R.string.compare_description).takeIf { isExpense },
                onClick = { nav.navigateTo(CompareMonthsScreen(type = state.transactionType)) },
                modifier = Modifier.testTag("compare_months"),
            )
        }
    }
    items(items) { Line(item = it, state = state, canSetCategories = showsAll && isExpense) }
    if (showsAll) {
        item {
            val nav = navigation()
            MenuRow(
                icon = R.drawable.ic_vue_chart_status_up,
                title = stringResource(R.string.detailed_report),
                onClick = { nav.navigateTo(ReportScreen) },
                modifier = Modifier.testTag("detailed_report"),
            )
        }
    }
}

@Composable
private fun Circle(items: List<CategoryAmount>, state: PieChartStatisticState) {
    var picked by remember(items) { mutableStateOf<Int?>(null) }
    val item = picked?.let(items::getOrNull)
    val isExpense = state.transactionType == TransactionType.EXPENSE
    Donut(
        parts = items.map { categoryColor(it) to it.amount },
        picked = picked,
        onPick = { picked = it },
    ) {
        Text(
            text = item?.let { categoryName(it) }
                ?: stringResource(if (isExpense) R.string.home_spent else R.string.home_received),
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
        )
        Text(
            modifier = Modifier.testTag("piechart_total_amount"),
            text = money(item?.amount ?: state.totalAmount, state.baseCurrency),
            textAlign = TextAlign.Center,
            style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold)
        )
    }
}

@Composable
private fun Line(item: CategoryAmount, state: PieChartStatisticState, canSetCategories: Boolean) {
    val nav = navigation()
    val startDay = kissosWalletCtx().startDayOfMonth
    val timeConverter = LocalTimeConverter.current
    val timeProvider = LocalTimeProvider.current
    val percent = if (state.totalAmount > 0) item.amount / state.totalAmount * Percent else 0.0
    CategoryLine(
        item = item,
        currency = state.baseCurrency,
        details = when {
            percent < 1 -> stringResource(R.string.percent, "<1")
            else -> stringResource(R.string.percent, percent.roundToInt().toString())
        },
        onClick = {
            nav.navigateTo(
                TransactionsScreen(
                    categoryId = item.category?.id?.value,
                    unspecifiedCategory = item.isCategoryUnspecified,
                    accountIdFilterList = state.accountIdFilterList,
                    transactions = item.associatedTransactions,
                )
            )
        },
    ) {
        if (canSetCategories && item.isCategoryUnspecified) {
            TextButton(
                contentPadding = PaddingValues(vertical = 8.dp),
                onClick = {
                    val range = state.period.toRange(startDay, timeConverter, timeProvider)
                    nav.navigateTo(UncategorisedExpensesScreen(from = range.from(), to = range.to()))
                },
            ) {
                Text(
                    text = stringResource(R.string.set_categories),
                    style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/** For screenshot tests. */
@Composable
fun StatisticsUiTest(dark: Boolean, empty: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = PieChartStatisticState(
                transactionType = TransactionType.EXPENSE,
                period = TimePeriod(year = 2025),
                baseCurrency = "EUR",
                totalAmount = if (empty) 0.0 else 739.95,
                categoryAmounts = if (empty) persistentListOf() else previewAmounts(),
                accountIdFilterList = persistentListOf(),
                showCloseButtonOnly = false,
                filterExcluded = false,
                transactions = persistentListOf(),
                choosePeriodModal = null,
            ),
            onEvent = {},
        )
    }
}
