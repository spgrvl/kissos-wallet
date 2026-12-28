package com.spgrvl.kissos.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.SearchScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.AmountSection
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionRow
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.time.YearMonth

private const val CardAlpha = 0.15f

@Composable
fun SearchScreen(screen: SearchScreen) {
    val viewModel: SearchViewModel = screenScopedViewModel()
    val nav = navigation()
    LaunchedEffect(screen) {
        // The search stays while what it found is looked at, not after leaving the page
        nav.onBackPressed[screen] = {
            viewModel.onEvent(SearchEvent.Search(""))
            false
        }
    }
    SearchUi(uiState = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun SearchUi(uiState: SearchState, onEvent: (SearchEvent) -> Unit, focus: Boolean = true) {
    val nav = navigation()
    val listState = rememberLazyListState()
    var typed by remember { mutableStateOf(selectEndTextFieldValue(uiState.searchQuery)) }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        PageTitle(stringResource(R.string.search_title))
        Box(Modifier.padding(horizontal = 4.dp)) {
            SearchInput(
                searchQueryTextFieldValue = typed,
                hint = stringResource(R.string.search_hint),
                // Back from a transaction, the keyboard would cover what was found
                focus = focus && uiState.searchQuery.isEmpty(),
                showClearIcon = typed.text.isNotEmpty(),
                onSetSearchQueryTextField = {
                    val changed = it.text != typed.text
                    typed = it
                    if (changed) onEvent(SearchEvent.Search(it.text))
                }
            )
        }
        LaunchedEffect(typed.text) { listState.scrollToItem(0) }
        val results = uiState.results ?: return@Column
        LazyColumn(modifier = Modifier.weight(1f).testTag("search_results"), state = listState) {
            when {
                uiState.searchQuery.isBlank() -> rows(R.string.latest_transactions, results.latest, results.baseData)
                results.count == 0 && results.waiting.isEmpty() -> item {
                    MenuSection(stringResource(R.string.search_nothing_found))
                    PageText(stringResource(R.string.search_try_this))
                }
                else -> found(results)
            }
        }
    }
}

private fun LazyListScope.found(results: SearchResults) {
    if (results.count > 0) item { TotalCard(results) }
    results.months.forEach { month ->
        item(key = month.month.toString()) {
            AmountSection(
                text = monthName(month.month),
                amount = month.income - month.expenses,
                currency = results.baseData.baseCurrency,
            )
        }
        items(items = month.transactions, key = { it.id.toString() }) {
            TransactionRow(transaction = it, baseData = results.baseData)
        }
    }
    rows(R.string.transactions_waiting, results.waiting, results.baseData)
}

private fun LazyListScope.rows(title: Int, transactions: List<Transaction>, baseData: AppBaseData) {
    if (transactions.isEmpty()) return
    item { MenuSection(stringResource(title), spaceAbove = 16.dp) }
    items(items = transactions, key = { it.id.toString() }) {
        TransactionRow(transaction = it, baseData = baseData)
    }
}

@Composable
private fun monthName(month: YearMonth): String {
    val name = Month.fromMonthValue(month.monthValue).name
    return if (month.year == LocalTimeProvider.current.localDateNow().year) name else "$name ${month.year}"
}

/** How many were found and what they add up to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TotalCard(results: SearchResults) {
    val context = LocalContext.current
    val money = @Composable { label: Int, amount: Double ->
        Text(
            text = stringResource(label) + " " + CurrencyDisplay.money(context, amount, results.baseData.baseCurrency),
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
    }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            .background(UI.colors.primary.copy(alpha = CardAlpha), RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("search_total"),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = pluralStringResource(R.plurals.transactions_found, results.count, results.count),
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
        if (results.expenses > 0) money(R.string.home_spent, results.expenses)
        if (results.income > 0) money(R.string.home_received, results.income)
    }
}

private const val PreviewYear = 2025
private const val PreviewAmount = 23.15

/** For screenshot tests. */
@Composable
fun SearchUiTest(isDark: Boolean, query: String) {
    val account = Account(name = "Bank", color = 0)
    val transactions = listOf("Example Market", "Example Mini Market").map {
        Transaction(
            accountId = account.id,
            type = TransactionType.EXPENSE,
            amount = PreviewAmount.toBigDecimal(),
            title = it,
        )
    }.toImmutableList()
    val month = FoundMonth(
        month = YearMonth.of(PreviewYear, 1),
        income = 0.0,
        expenses = PreviewAmount * transactions.size,
        transactions = transactions,
    )
    KissosWalletPreview(if (isDark) Theme.DARK else Theme.LIGHT) {
        SearchUi(
            uiState = SearchState(
                searchQuery = query,
                results = SearchResults(
                    baseData = AppBaseData("EUR", persistentListOf(account), persistentListOf()),
                    latest = transactions,
                    months = if (query == "market") persistentListOf(month) else persistentListOf(),
                    waiting = persistentListOf(),
                ),
            ),
            onEvent = {},
            focus = false,
        )
    }
}
