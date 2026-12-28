package com.spgrvl.kissos.planned.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.dao.read.TransactionDao
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.PlannedPaymentRule
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.planned.edit.Repeat
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import com.spgrvl.kissos.wallet.domain.deprecated.logic.firstDateFrom
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

/** Payments are made three years ahead, so this finds them all. */
private const val DaysAhead = 4_000L
private val EveryMonth = Repeat(every = 1, type = IntervalType.MONTH)

@Stable
@HiltViewModel
class PlannedPaymentsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val transactionDao: TransactionDao,
    private val categoriesRepository: CategoryRepository,
    private val accountsAct: AccountsAct,
    private val timeConverter: TimeConverter,
    private val timeProvider: TimeProvider,
) : ComposeViewModel<PlannedPaymentsScreenState, PlannedPaymentsScreenEvent>() {

    private var state by mutableStateOf(
        PlannedPaymentsScreenState(
            ready = false,
            currency = "",
            monthlyExpenses = 0.0,
            monthlyIncome = 0.0,
            isAverage = false,
            waiting = persistentListOf(),
            thisMonth = persistentListOf(),
            nextMonth = persistentListOf(),
            later = persistentListOf(),
        )
    )

    @Composable
    override fun uiState(): PlannedPaymentsScreenState {
        LaunchedEffect(Unit) {
            load()
        }
        return state
    }

    override fun onEvent(event: PlannedPaymentsScreenEvent) {
        when (event) {
            is PlannedPaymentsScreenEvent.OnPaid -> payOrSkip(event.transaction, skip = false)
            is PlannedPaymentsScreenEvent.OnSkip -> payOrSkip(event.transaction, skip = true)
        }
    }

    private fun payOrSkip(transaction: Transaction, skip: Boolean) {
        // Gone at once, so that a second tap can't answer it again
        state = state.copy(
            waiting = state.waiting.filter { it.transaction.id != transaction.id }.toImmutableList()
        )
        viewModelScope.launch {
            plannedPaymentsLogic.payOrGetLegacy(transaction = transaction, skipTransaction = skip) {
                load()
            }
        }
    }

    private suspend fun load() {
        val currency = ioThread { settingsDao.findFirst().currency }
        val source = Source(
            currency = currency,
            accounts = accountsAct(Unit),
            categories = categoriesRepository.findAll(),
        )
        val now = timeProvider.utcNow()
        val rules = ioThread { plannedPaymentsLogic.recurring() + plannedPaymentsLogic.oneTime() }
        val due = ioThread {
            transactionDao.findAllDueToBetween(Instant.EPOCH, now.plus(DaysAhead, ChronoUnit.DAYS))
                .filter { it.dateTime == null }
                .map { it.toLegacyDomain() }
        }
        val today = timeProvider.localDateNow()
        val (waiting, upcoming) = due.partition { (it.dueDate ?: now).localDate() <= today }
        val nextDates = upcoming.groupBy { it.recurringRuleId }
            .mapValues { (_, transactions) -> transactions.mapNotNull { it.dueDate }.min() }
        val waitingRules = waiting.map { it.recurringRuleId }.toSet()
        val payments = rules.mapNotNull { rule ->
            // One that's paid once has no other after the one that waits
            val next = nextDates[rule.id]
                ?: rule.firstDateFrom(now).takeUnless { rule.oneTime && rule.id in waitingRules }
            next?.let { source.payment(rule, it.localDate()) }
        }.sortedBy { it.date }
        val month = YearMonth.from(today)

        state = PlannedPaymentsScreenState(
            ready = true,
            currency = currency,
            monthlyExpenses = ioThread { plannedPaymentsLogic.recurringExpenses() },
            monthlyIncome = ioThread { plannedPaymentsLogic.recurringIncome() },
            isAverage = rules.any { !it.oneTime && it.repeat() != EveryMonth },
            waiting = waiting.map { transaction ->
                WaitingPayment(
                    payment = source.payment(transaction, rules.find { it.id == transaction.recurringRuleId }),
                    transaction = transaction,
                )
            }.toImmutableList(),
            thisMonth = payments.filterMonth { it <= month },
            nextMonth = payments.filterMonth { it == month.plusMonths(1) },
            later = payments.filterMonth { it > month.plusMonths(1) },
        )
    }

    private fun List<PlannedPayment>.filterMonth(isIn: (YearMonth) -> Boolean): ImmutableList<PlannedPayment> =
        filter { isIn(YearMonth.from(it.date)) }.toImmutableList()

    private fun Source.payment(rule: PlannedPaymentRule, date: LocalDate): PlannedPayment = PlannedPayment(
        ruleId = rule.id,
        type = rule.type,
        title = rule.title,
        category = category(rule.categoryId),
        amount = rule.amount,
        currency = currencyOf(rule.accountId),
        date = date,
        repeat = rule.repeat(),
    )

    private fun Source.payment(transaction: Transaction, rule: PlannedPaymentRule?): PlannedPayment = PlannedPayment(
        ruleId = rule?.id,
        type = transaction.type,
        title = transaction.title,
        category = category(transaction.categoryId),
        amount = transaction.amount.toDouble(),
        currency = currencyOf(transaction.accountId),
        date = (transaction.dueDate ?: timeProvider.utcNow()).localDate(),
        repeat = rule?.repeat() ?: Repeat(every = null, type = IntervalType.MONTH),
    )

    private fun PlannedPaymentRule.repeat(): Repeat =
        Repeat(every = intervalN.takeUnless { oneTime }, type = intervalType ?: IntervalType.MONTH)

    private fun Instant.localDate(): LocalDate = with(timeConverter) { toLocalDate() }

    private class Source(val currency: String, val accounts: List<Account>, val categories: List<Category>) {
        fun category(id: UUID?): Category? = categories.find { it.id.value == id }
        fun currencyOf(accountId: UUID): String = accounts.find { it.id == accountId }?.currency ?: currency
    }
}
