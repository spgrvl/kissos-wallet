package com.spgrvl.kissos.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.domain.features.Features
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.legacy.utils.searchWords
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.settings.BaseCurrencyAct
import com.spgrvl.kissos.wallet.domain.action.transaction.AllTrnsAct
import com.spgrvl.kissos.wallet.domain.action.transaction.LegacyTrnsWithDateDivsAct
import com.spgrvl.kissos.wallet.ui.theme.components.byDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

private const val TypingPauseMs = 150L
private const val LatestShown = 20

@Stable
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val trnsWithDateDivsAct: LegacyTrnsWithDateDivsAct,
    private val accountsAct: AccountsAct,
    private val categoryRepository: CategoryRepository,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val allTrnsAct: AllTrnsAct,
    private val transactionMapper: TransactionMapper,
    private val features: Features,
) : ComposeViewModel<SearchState, SearchEvent>() {

    private var searchQuery by mutableStateOf("")
    private var results by mutableStateOf<SearchResults?>(null)
    private var searching: Job? = null

    @Composable
    override fun uiState(): SearchState {
        LaunchedEffect(Unit) {
            search()
        }
        return SearchState(searchQuery = searchQuery, results = results?.withColors())
    }

    @Composable
    private fun SearchResults.withColors(): SearchResults {
        val showAccountColors = features.showAccountColorsInTransactions.asEnabledState()
        return copy(baseData = baseData.copy(showAccountColors = showAccountColors))
    }

    override fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.Search -> {
                searchQuery = event.query
                search()
            }
        }
    }

    private fun search() {
        // Only what's typed last counts
        searching?.cancel()
        searching = viewModelScope.launch {
            if (results != null) delay(TypingPauseMs)
            results = ioThread { find(searchQuery.searchWords()) }
        }
    }

    private suspend fun find(words: List<String>): SearchResults {
        val baseData = AppBaseData(
            baseCurrency = baseCurrencyAct(Unit),
            accounts = accountsAct(Unit),
            categories = categoryRepository.findAll().toImmutableList(),
        )
        val all = with(transactionMapper) { allTrnsAct(Unit).map { it.toEntity().toLegacyDomain() } }
            .sortedByDescending { it.dateTime }
        val names = baseData.categories.associate { it.id.value to it.name.value }
        val found = if (words.isEmpty()) emptyList() else all.filter { it.matches(words, names[it.categoryId]) }
        return SearchResults(
            baseData = baseData,
            latest = all.filter { it.dateTime != null }.take(LatestShown).toImmutableList(),
            months = months(found.filter { it.dateTime != null }, baseData.baseCurrency).toImmutableList(),
            waiting = found.nextOfEach().toImmutableList(),
        )
    }

    private suspend fun months(transactions: List<Transaction>, currency: String): List<FoundMonth> =
        trnsWithDateDivsAct(LegacyTrnsWithDateDivsAct.Input(baseCurrency = currency, transactions = transactions))
            .byDay()
            .groupBy { YearMonth.from(it.date) }
            .map { (month, days) ->
                FoundMonth(
                    month = month,
                    income = days.sumOf { it.income },
                    expenses = days.sumOf { it.expenses },
                    transactions = days.flatMap { it.transactions }.toImmutableList(),
                )
            }
}
