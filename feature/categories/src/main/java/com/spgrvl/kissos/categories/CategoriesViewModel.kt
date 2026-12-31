package com.spgrvl.kissos.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.domain.category.UncategorisedExpenses
import com.spgrvl.kissos.domain.features.Features
import com.spgrvl.kissos.frp.action.thenMap
import com.spgrvl.kissos.frp.thenInvokeAfter
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.category.LegacyCategoryIncomeWithAccountFiltersAct
import com.spgrvl.kissos.wallet.domain.action.settings.BaseCurrencyAct
import com.spgrvl.kissos.wallet.domain.action.transaction.LegacyCalcTrnsIncomeExpenseAct
import com.spgrvl.kissos.wallet.domain.action.transaction.TrnsWithRangeAndAccFiltersAct
import com.spgrvl.kissos.wallet.domain.data.SortOrder
import com.spgrvl.kissos.wallet.domain.deprecated.logic.CategoryCreator
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import javax.inject.Inject

@Stable
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryCreator: CategoryCreator,
    private val categoryRepository: CategoryRepository,
    private val kissosContext: com.spgrvl.kissos.legacy.KissosWalletCtx,
    private val sharedPrefs: SharedPrefs,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val accountsAct: AccountsAct,
    private val trnsWithRangeAndAccFiltersAct: TrnsWithRangeAndAccFiltersAct,
    private val categoryIncomeWithAccountFiltersAct: LegacyCategoryIncomeWithAccountFiltersAct,
    private val calcTrnsIncomeExpenseAct: LegacyCalcTrnsIncomeExpenseAct,
    private val uncategorisedExpenses: UncategorisedExpenses,
    private val features: Features,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) : ComposeViewModel<CategoriesScreenState, CategoriesScreenEvent>() {

    private var period by mutableStateOf(kissosContext.selectedPeriod)
    private var baseCurrency by mutableStateOf("")
    private var categories by mutableStateOf<ImmutableList<CategoryData>>(persistentListOf())
    private var totalExpenses by mutableDoubleStateOf(0.0)
    private var totalIncome by mutableDoubleStateOf(0.0)
    private var uncategorised by mutableIntStateOf(0)
    private var searchQuery by mutableStateOf("")
    private var sortOrder by mutableStateOf(SortOrder.EXPENSES)

    @Composable
    override fun uiState(): CategoriesScreenState {
        LaunchedEffect(Unit) {
            start()
        }

        return CategoriesScreenState(
            period = period,
            baseCurrency = baseCurrency,
            categories = categories,
            totalExpenses = totalExpenses,
            totalIncome = totalIncome,
            uncategorised = uncategorised,
            sortOrder = sortOrder,
            compactCategoriesModeEnabled = features.compactCategoriesMode.asEnabledState(),
            showCategorySearchBar = features.showCategorySearchBar.asEnabledState(),
            searchQuery = searchQuery,
        )
    }

    private var allAccounts = emptyList<Account>()
    private var transactions = emptyList<Transaction>()

    private fun start() {
        viewModelScope.launch(Dispatchers.IO) {
            initialise()
            loadCategories()
        }
    }

    private suspend fun initialise() {
        ioThread {
            // The same month as Home and the page of each category
            period = kissosContext.selectedPeriod
            val range = period.toRange(kissosContext.startDayOfMonth, timeConverter, timeProvider)

            allAccounts = accountsAct(Unit)
            baseCurrency = baseCurrencyAct(Unit)
            uncategorised = uncategorisedExpenses.find(from = range.from(), to = range.to()).size

            transactions = trnsWithRangeAndAccFiltersAct(
                TrnsWithRangeAndAccFiltersAct.Input(
                    range = range,
                    accountIdFilterSet = suspend { allAccounts } thenMap { it.id }
                            thenInvokeAfter { it.toHashSet() }
                )
            )
            val total = calcTrnsIncomeExpenseAct(
                LegacyCalcTrnsIncomeExpenseAct.Input(
                    transactions = transactions,
                    baseCurrency = baseCurrency,
                    accounts = allAccounts
                )
            )
            totalExpenses = total.expense.toDouble()
            totalIncome = total.income.toDouble()

            sortOrder = SortOrder.from(
                sharedPrefs.getInt(
                    SharedPrefs.CATEGORY_SORT_ORDER,
                    // What most people want to see, until they choose
                    SortOrder.EXPENSES.orderNum
                )
            )
        }
    }

    private suspend fun loadCategories() {
        com.spgrvl.kissos.legacy.utils.scopedIOThread { scope ->
            val categories = categoryRepository.findAll().mapAsync(scope) {
                val catIncomeExpense = categoryIncomeWithAccountFiltersAct(
                    LegacyCategoryIncomeWithAccountFiltersAct.Input(
                        transactions = transactions,
                        accountFilterList = allAccounts,
                        category = it,
                        baseCurrency = baseCurrency
                    )
                )

                CategoryData(
                    category = it,
                    monthlyBalance = (catIncomeExpense.income - catIncomeExpense.expense).toDouble(),
                    monthlyIncome = catIncomeExpense.income.toDouble(),
                    monthlyExpenses = catIncomeExpense.expense.toDouble()
                )
            }

            this.categories = sortList(categories, sortOrder).toImmutableList()
        }
    }

    private suspend fun reorder(newOrder: List<CategoryData>) {
        val ordered = newOrder.mapIndexed { index, item -> item.withNewOrderNum(index.toDouble()) }
        ioThread {
            ordered.forEach { categoryRepository.save(it.category) }
        }
        categories = ordered.toImmutableList()
        sort(SortOrder.DEFAULT)
    }

    private suspend fun sort(order: SortOrder) {
        ioThread {
            sharedPrefs.putInt(SharedPrefs.CATEGORY_SORT_ORDER, order.orderNum)
        }
        sortOrder = order
        categories = sortList(categories, order).toImmutableList()
    }

    private fun sortList(
        categoryData: List<CategoryData>,
        sortOrder: SortOrder
    ): List<CategoryData> {
        return when (sortOrder) {
            SortOrder.DEFAULT -> categoryData.sortedBy {
                it.category.orderNum
            }

            SortOrder.BALANCE_AMOUNT -> categoryData.sortedByDescending {
                it.monthlyBalance
            }.partition { it.monthlyBalance.toInt() != 0 } // Partition into non-zero and zero lists
                .let { (nonZero, zero) -> nonZero + zero }

            SortOrder.ALPHABETICAL -> categoryData.sortedBy {
                it.category.name.value
            }

            SortOrder.EXPENSES -> categoryData.sortedByDescending {
                it.monthlyExpenses
            }
        }
    }

    private suspend fun createCategory(data: CreateCategoryData) {
        categoryCreator.createCategory(data) {
            loadCategories()
        }
    }

    override fun onEvent(event: CategoriesScreenEvent) {
        viewModelScope.launch(Dispatchers.Default) {
            when (event) {
                is CategoriesScreenEvent.OnReorder -> reorder(event.newOrder)
                is CategoriesScreenEvent.OnSort -> sort(event.sortOrder)
                is CategoriesScreenEvent.OnCreateCategory -> createCategory(event.createCategoryData)
                is CategoriesScreenEvent.OnSearchQueryUpdate -> searchQuery = event.queryString
                is CategoriesScreenEvent.OnPeriodChange -> {
                    kissosContext.updateSelectedPeriodInMemory(event.period)
                    start()
                }
            }
        }
    }
}

suspend inline fun <T, R> Iterable<T>.mapAsync(
    scope: CoroutineScope,
    crossinline transform: suspend (T) -> R
): List<R> {
    return this.map {
        scope.async {
            transform(it)
        }
    }.awaitAll()
}
