package com.spgrvl.kissos.balance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.domain.features.Features
import com.spgrvl.kissos.legacy.KissosWalletCtx
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.settings.BaseCurrencyAct
import com.spgrvl.kissos.wallet.domain.action.wallet.CalcWalletBalanceAct
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val kissosContext: KissosWalletCtx,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val calcWalletBalanceAct: CalcWalletBalanceAct,
    private val accountsAct: AccountsAct,
    private val categoryRepository: CategoryRepository,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val features: Features,
) : ComposeViewModel<BalanceState?, BalanceEvent>() {

    private var state by mutableStateOf<BalanceState?>(null)
    private var loading: Job? = null

    /** Null until it's loaded. */
    @Composable
    override fun uiState(): BalanceState? {
        LaunchedEffect(Unit) {
            // The month on Home, unless it's over
            load(until = state?.until ?: endOf(kissosContext.selectedPeriod).localDate())
        }
        return state?.copy(showAccountColors = features.showAccountColorsInTransactions.asEnabledState())
    }

    override fun onEvent(event: BalanceEvent) {
        when (event) {
            is BalanceEvent.OnUntilChange -> load(event.date)
        }
    }

    private fun load(until: LocalDate) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val today = timeProvider.localDateNow()
            val ends = endsOfMonths(today)
            val end = ends.find { it.localDate() == until } ?: ends.first()
            val currency = baseCurrencyAct(Unit)
            val balance = calcWalletBalanceAct(CalcWalletBalanceAct.Input(currency)).toDouble()
            val waiting = ioThread { plannedPaymentsLogic.waitingUntil(end) }
            state = BalanceState(
                currency = currency,
                forecast = forecast(
                    now = balance,
                    payments = waiting.map { (it.transaction.dueDate?.localDate() ?: today) to it.amount },
                    today = today,
                ),
                until = end.localDate(),
                choices = ends.map { it.localDate() }.toImmutableList(),
                waiting = waiting.toImmutableList(),
                accounts = accountsAct(Unit),
                categories = categoryRepository.findAll().toImmutableList(),
            )
        }
    }

    /** From this month on. With another first day of the month, the last one's month may not be over yet. */
    private fun endsOfMonths(today: LocalDate): List<Instant> {
        val month = YearMonth.from(today)
        return generateSequence(month.minusMonths(1)) { it.plusMonths(1) }
            .map { endOf(TimePeriod(month = Month.fromMonthValue(it.monthValue), year = it.year)) }
            .dropWhile { it.localDate() < today }
            .take(MonthsAhead)
            .toList()
    }

    private fun endOf(period: TimePeriod): Instant =
        period.toRange(kissosContext.startDayOfMonth, timeConverter, timeProvider).to()

    private fun Instant.localDate(): LocalDate = with(timeConverter) { toLocalDate() }

    private companion object {
        const val MonthsAhead = 12
    }
}
