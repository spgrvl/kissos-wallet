package com.spgrvl.kissos.piechart.compare

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.legacy.KissosWalletCtx
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.navigation.CompareMonthsScreen
import com.spgrvl.kissos.piechart.CategoryAmount
import com.spgrvl.kissos.piechart.action.PieChartAct
import com.spgrvl.kissos.wallet.domain.action.settings.BaseCurrencyAct
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import javax.inject.Inject

private const val MonthsShown = 6

@Immutable
data class MonthAmounts(
    val monthValue: Int,
    val year: Int,
    val total: Double,
    val categories: ImmutableList<CategoryAmount>,
)

@Immutable
data class CompareMonthsState(
    val type: TransactionType,
    val currency: String,
    /** The oldest first, and one more than what's shown, to compare the first one with. */
    val months: ImmutableList<MonthAmounts>,
    val selected: Int,
)

/** A category in the selected month, and how much more it is than the month before. */
@Immutable
data class CategoryChange(val item: CategoryAmount, val change: Double)

/** Also the ones that had something only the month before. */
internal fun categoryChanges(month: MonthAmounts, before: MonthAmounts): List<CategoryChange> {
    val amountBefore = before.categories.associate { it.category?.id to it.amount }
    val now = month.categories.map { it.category?.id }.toSet()
    return month.categories.map { CategoryChange(it, it.amount - (amountBefore[it.category?.id] ?: 0.0)) } +
        before.categories
            .filter { it.category?.id !in now }
            .map { CategoryChange(it.copy(amount = 0.0), -it.amount) }
}

@Stable
@HiltViewModel
class CompareMonthsViewModel @Inject constructor(
    private val pieChartAct: PieChartAct,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val kissosContext: KissosWalletCtx,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) : ViewModel() {
    var state by mutableStateOf<CompareMonthsState?>(null)
        private set
    private var loading: Job? = null
    private var startedFor: CompareMonthsScreen? = null
    private var periodBefore: TimePeriod? = null

    /** What was picked on the page stays when coming back from another one, but not when it's opened again. */
    fun start(screen: CompareMonthsScreen) {
        periodBefore?.let(kissosContext::updateSelectedPeriodInMemory)
        periodBefore = null
        if (startedFor !== screen) {
            startedFor = screen
            state = null
        }
        load(state?.type ?: screen.type)
    }

    fun load(type: TransactionType) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val currency = baseCurrencyAct(Unit)
            val months = withContext(Dispatchers.Default) {
                (MonthsShown downTo 0).map { amounts(monthsAgo = it, type = type, currency = currency) }
            }.toImmutableList()
            state = CompareMonthsState(
                type = type,
                currency = currency,
                months = months,
                selected = state?.selected ?: months.lastIndex,
            )
        }
    }

    fun select(index: Int) {
        state = state?.copy(selected = index)
    }

    /** The pages opened from here show the selected month, until [start] runs again on the way back. */
    fun useSelectedMonth() {
        val month = state?.let { it.months[it.selected] } ?: return
        periodBefore = kissosContext.selectedPeriod
        kissosContext.updateSelectedPeriodInMemory(
            TimePeriod(month = Month.fromMonthValue(month.monthValue), year = month.year)
        )
    }

    private suspend fun amounts(monthsAgo: Int, type: TransactionType, currency: String): MonthAmounts {
        val startDay = kissosContext.startDayOfMonth
        val now = TimePeriod.currentMonth(startDay)
        val month = YearMonth.of(
            now.year ?: timeProvider.localDateNow().year,
            now.month?.monthValue ?: timeProvider.localDateNow().monthValue,
        ).minusMonths(monthsAgo.toLong())
        val period = TimePeriod(month = Month.fromMonthValue(month.monthValue), year = month.year)
        val output = pieChartAct(
            PieChartAct.Input(
                baseCurrency = currency,
                range = period.toRange(startDay, timeConverter, timeProvider),
                type = type,
                accountIdFilterList = emptyList(),
            )
        )
        return MonthAmounts(month.monthValue, month.year, output.totalAmount, output.categoryAmounts)
    }
}
