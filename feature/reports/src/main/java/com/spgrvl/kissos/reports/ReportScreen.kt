package com.spgrvl.kissos.reports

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.navigation.PieChartStatisticScreen
import com.spgrvl.kissos.navigation.ReportScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.BigMessage
import com.spgrvl.kissos.wallet.ui.theme.components.ButtonsRow
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.IncomeAndExpenses
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LoadingText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.RemovableChip
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.components.transactionDays
import com.spgrvl.kissos.wallet.ui.theme.components.waitingTransactions
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.QuestionModal
import kotlinx.collections.immutable.toImmutableList

/** The report, or one of the pages where its filters are set. */
internal enum class ReportPage { Report, Filters, Accounts, Categories }

@Composable
fun BoxWithConstraintsScope.ReportScreen(screen: ReportScreen) {
    val viewModel: ReportViewModel = viewModel()
    val nav = navigation()
    var page by rememberSaveable { mutableStateOf(ReportPage.Report) }
    LaunchedEffect(screen, page) {
        nav.onBackPressed[screen] = {
            when (page) {
                ReportPage.Report -> {
                    viewModel.onEvent(ReportScreenEvent.Leave)
                    false
                }
                ReportPage.Filters -> {
                    viewModel.onEvent(ReportScreenEvent.SetDraft(null))
                    page = ReportPage.Report
                    true
                }
                ReportPage.Accounts, ReportPage.Categories -> {
                    page = ReportPage.Filters
                    true
                }
            }
        }
    }
    ReportPages(page = page, state = viewModel.uiState(), onEvent = viewModel::onEvent, onOpen = { page = it })
}

@Composable
internal fun BoxWithConstraintsScope.ReportPages(
    page: ReportPage,
    state: ReportScreenState,
    onEvent: (ReportScreenEvent) -> Unit,
    onOpen: (ReportPage) -> Unit,
) {
    val filter = state.filter
    val draft = state.draft
    when {
        filter == null -> Column(Modifier.fillMaxSize().systemBarsPadding()) {
            KissosToolbar(onBack = navigation()::onBackPressed, paddingBottom = 8.dp)
            PageTitle(stringResource(R.string.report))
        }
        page == ReportPage.Report || draft == null -> ReportContent(
            state = state,
            filter = filter,
            onEvent = onEvent,
            onOpenFilters = {
                onEvent(ReportScreenEvent.SetDraft(filter))
                onOpen(ReportPage.Filters)
            },
        )
        else -> FilterPages(page = page, state = state, filter = draft, onEvent = onEvent, onOpen = onOpen)
    }
}

@Composable
private fun BoxWithConstraintsScope.ReportContent(
    state: ReportScreenState,
    filter: ReportFilter,
    onEvent: (ReportScreenEvent) -> Unit,
    onOpenFilters: () -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    val report = state.report
    var period by remember { mutableStateOf<ChoosePeriodModalData?>(null) }
    var skipping by remember { mutableStateOf(false) }
    val listState = rememberScrollPositionListState(key = "reports")
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("report"), state = listState) {
            item { PageTitle(stringResource(R.string.report)) }
            item {
                Tools(
                    filter = filter,
                    onPeriodClick = { period = ChoosePeriodModalData(period = filter.period) },
                    onFiltersClick = onOpenFilters,
                )
            }
            if (filter.isChanged) {
                item { ActiveFilters(filter, state) { onEvent(ReportScreenEvent.SetFilter(it)) } }
            }
            if (report == null) {
                item { LoadingText(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), isBig = true) }
            } else {
                report(
                    report = report,
                    filter = filter,
                    baseData = state.baseData,
                    onExport = { onEvent(ReportScreenEvent.Export(context)) },
                    onSkipAll = { skipping = true },
                    onClear = { onEvent(ReportScreenEvent.SetFilter(ReportFilter(filter.period))) },
                )
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
    ChoosePeriodModal(modal = period, dismiss = { period = null }) {
        onEvent(ReportScreenEvent.SetFilter(filter.copy(period = it)))
    }
    QuestionModal(
        visible = skipping,
        title = stringResource(R.string.confirm_skip_all),
        description = stringResource(R.string.confirm_skip_all_description),
        yes = stringResource(R.string.skip_them),
        no = stringResource(R.string.keep_those),
        dismiss = { skipping = false },
    ) {
        onEvent(ReportScreenEvent.SkipAll(report?.overdue.orEmpty()))
        skipping = false
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.report(
    report: Report,
    filter: ReportFilter,
    baseData: AppBaseData,
    onExport: () -> Unit,
    onSkipAll: () -> Unit,
    onClear: () -> Unit,
) {
    val isEmpty = report.count == 0 && report.overdue.isEmpty() && report.upcoming.isEmpty()
    if (isEmpty) {
        item {
            BigMessage(
                icon = R.drawable.ic_search,
                title = stringResource(R.string.search_nothing_found),
                text = stringResource(
                    if (filter.isChanged) R.string.report_nothing_matches else R.string.report_nothing_in_period
                ),
                modifier = Modifier.padding(top = 48.dp),
            )
        }
        if (filter.isChanged) {
            item {
                SecondButton(
                    text = stringResource(R.string.report_clear_filters),
                    onClick = onClear,
                    modifier = Modifier.padding(horizontal = 20.dp).testTag("clear_filters"),
                )
            }
        }
        return
    }
    item { Sums(report = report, filter = filter, currency = baseData.baseCurrency) }
    item { ReportButtons(report = report, filter = filter, onExport = onExport) }
    waitingTransactions(
        overdue = report.overdue,
        upcoming = report.upcoming,
        baseData = baseData,
        onSkipAll = onSkipAll,
    )
    transactionDays(days = report.days, baseData = baseData)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tools(filter: ReportFilter, onPeriodClick: () -> Unit, onFiltersClick: () -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconChip(
            icon = R.drawable.ic_vue_main_calendar,
            text = periodText(filter.period),
            onClick = onPeriodClick,
            modifier = Modifier.testTag("report_period"),
        )
        IconChip(
            icon = R.drawable.ic_filter_xs,
            text = stringResource(R.string.report_filters),
            onClick = onFiltersClick,
            modifier = Modifier.testTag("report_filters"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFilters(filter: ReportFilter, state: ReportScreenState, onChange: (ReportFilter) -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        activeFilters(filter, state).forEach {
            RemovableChip(text = it.text, onRemove = { onChange(it.without) })
        }
    }
}

/** What was left, or only what was spent, received or moved when the report is about just that. */
@Composable
private fun Sums(report: Report, filter: ReportFilter, currency: String) {
    val context = LocalContext.current
    val nav = navigation()
    val left = report.income - report.expenses
    val onlyExpenses = filter.types == setOf(TransactionType.EXPENSE)
    val onlyIncome = filter.types == setOf(TransactionType.INCOME)
    val onlyTransfers = filter.types == setOf(TransactionType.TRANSFER) && !filter.countTransfers
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val (label, amount) = when {
            onlyExpenses -> R.string.home_spent to report.expenses
            onlyIncome -> R.string.home_received to report.income
            onlyTransfers -> R.string.report_transferred to report.transferred
            left < 0 -> R.string.home_over to -left
            else -> R.string.home_left to left
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(UI.colors.primary, RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(label),
                style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.Bold)
            )
            Text(
                modifier = Modifier.testTag("report_total"),
                text = CurrencyDisplay.money(context, amount, currency),
                style = UI.typo.nH1.style(color = White, fontWeight = FontWeight.ExtraBold)
            )
            Text(
                text = countText(report),
                style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.Medium)
            )
        }
        if (!onlyExpenses && !onlyIncome && !onlyTransfers) {
            IncomeAndExpenses(
                income = CurrencyDisplay.money(context, report.income, currency),
                spent = CurrencyDisplay.money(context, report.expenses, currency),
                onIncomeClick = { nav.navigateTo(chart(TransactionType.INCOME, report, filter)) },
                onSpentClick = { nav.navigateTo(chart(TransactionType.EXPENSE, report, filter)) },
            )
        }
    }
}

@Composable
private fun ReportButtons(report: Report, filter: ReportFilter, onExport: () -> Unit) {
    val nav = navigation()
    ButtonsRow {
        if (report.income > 0 || report.expenses > 0) {
            ActionButton(
                icon = R.drawable.ic_vue_chart_chart,
                text = stringResource(R.string.report_see_chart),
                onClick = {
                    val type = if (report.expenses > 0) TransactionType.EXPENSE else TransactionType.INCOME
                    nav.navigateTo(chart(type, report, filter))
                },
                modifier = it.testTag("report_chart"),
            )
        }
        ActionButton(
            icon = R.drawable.ic_export_csv,
            text = stringResource(R.string.export_to_file),
            onClick = onExport,
            modifier = it.testTag("report_export"),
        )
    }
}

private fun chart(type: TransactionType, report: Report, filter: ReportFilter): PieChartStatisticScreen =
    PieChartStatisticScreen(
        type = type,
        transactions = report.transactions,
        accountList = filter.accounts.toImmutableList(),
        treatTransfersAsIncomeExpense = filter.countTransfers,
    )

/** Those that wait aren't in the amount, so they're counted apart. */
@Composable
private fun countText(report: Report): String {
    val done = pluralStringResource(R.plurals.report_count, report.count, report.count)
    val waiting = report.overdue.size + report.upcoming.size
    return if (waiting == 0) {
        done
    } else {
        pluralStringResource(R.plurals.report_count_and_waiting, waiting, done, waiting)
    }
}
