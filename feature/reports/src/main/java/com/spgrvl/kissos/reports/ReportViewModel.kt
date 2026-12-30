package com.spgrvl.kissos.reports

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.LegacyTransaction
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Income
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.model.Transfer
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.TagRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.data.temp.migration.getTransactionType
import com.spgrvl.kissos.data.temp.migration.getValue
import com.spgrvl.kissos.domain.RootScreen
import com.spgrvl.kissos.domain.features.Features
import com.spgrvl.kissos.domain.usecase.csv.ExportCsvUseCase
import com.spgrvl.kissos.legacy.KissosWalletCtx
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.datamodel.toEntity
import com.spgrvl.kissos.legacy.utils.getISOFormattedDateTime
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.legacy.utils.timeNowUTC
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.exchange.ExchangeAct
import com.spgrvl.kissos.wallet.domain.action.settings.BaseCurrencyAct
import com.spgrvl.kissos.wallet.domain.action.transaction.CalcTrnsIncomeExpenseAct
import com.spgrvl.kissos.wallet.domain.action.transaction.TrnsWithDateDivsAct
import com.spgrvl.kissos.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import com.spgrvl.kissos.wallet.domain.pure.exchange.ExchangeData
import com.spgrvl.kissos.wallet.domain.pure.transaction.trnCurrency
import com.spgrvl.kissos.wallet.domain.pure.util.orZero
import com.spgrvl.kissos.wallet.ui.theme.components.byDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@Stable
@HiltViewModel
class ReportViewModel @Inject constructor(
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val transactionRepository: TransactionRepository,
    private val kissosContext: KissosWalletCtx,
    private val exchangeAct: ExchangeAct,
    private val accountsAct: AccountsAct,
    private val categoryRepository: CategoryRepository,
    private val trnsWithDateDivsAct: TrnsWithDateDivsAct,
    private val calcTrnsIncomeExpenseAct: CalcTrnsIncomeExpenseAct,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val transactionMapper: TransactionMapper,
    private val tagRepository: TagRepository,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val features: Features,
) : ComposeViewModel<ReportScreenState, ReportScreenEvent>() {
    private var baseData by mutableStateOf(
        AppBaseData(baseCurrency = "", accounts = persistentListOf(), categories = persistentListOf())
    )
    private var filter by mutableStateOf<ReportFilter?>(null)
    private var report by mutableStateOf<Report?>(null)
    private var draft by mutableStateOf<ReportFilter?>(null)
    private var draftCount by mutableStateOf<Int?>(null)
    private var tags by mutableStateOf<ImmutableList<Tag>>(persistentListOf())
    private var foundTags by mutableStateOf<ImmutableList<Tag>>(persistentListOf())
    private var items: List<Pair<Transaction, ReportItem>> = emptyList()

    private var loading: Job? = null
    private var counting: Job? = null
    private var tagSearch: Job? = null

    @Composable
    override fun uiState(): ReportScreenState {
        LaunchedEffect(Unit) {
            // Also after a transaction was opened from here and changed
            load()
        }
        return ReportScreenState(
            baseData = baseData.copy(showAccountColors = features.showAccountColorsInTransactions.asEnabledState()),
            filter = filter,
            report = report,
            draft = draft,
            draftCount = draftCount,
            tags = tags,
            foundTags = foundTags,
        )
    }

    override fun onEvent(event: ReportScreenEvent) {
        when (event) {
            is ReportScreenEvent.SetFilter -> {
                filter = event.filter
                report = null
                makeReport()
            }
            is ReportScreenEvent.SetDraft -> {
                draft = event.filter
                countDraft()
            }
            is ReportScreenEvent.Export -> export(event.context)
            is ReportScreenEvent.SkipAll -> skipAll(event.transactions)
            is ReportScreenEvent.SearchTags -> searchTags(event.text)
            ReportScreenEvent.Leave -> {
                loading?.cancel()
                filter = null
                report = null
                draft = null
            }
        }
    }

    private fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            val currency = baseCurrencyAct(Unit)
            val accounts = accountsAct(Unit)
            baseData = AppBaseData(
                baseCurrency = currency,
                accounts = accounts,
                categories = categoryRepository.findAll().toImmutableList(),
            )
            tags = tagRepository.findAll().toImmutableList()
            foundTags = tags
            items = ioThread { transactionRepository.findAll().map { it to it.toItem(accounts, currency) } }
            val filter = filter ?: ReportFilter(period = kissosContext.selectedPeriod).also { filter = it }
            report = ioThread { reportOf(filter) }
        }
    }

    private fun makeReport() {
        val filter = filter ?: return
        loading?.cancel()
        loading = viewModelScope.launch { report = ioThread { reportOf(filter) } }
    }

    private fun countDraft() {
        counting?.cancel()
        draftCount = null
        val draft = draft ?: return
        counting = viewModelScope.launch { draftCount = ioThread { find(draft).size } }
    }

    private suspend fun Transaction.toItem(accounts: List<Account>, currency: String): ReportItem = ReportItem(
        type = with(transactionMapper) { getTransactionType() },
        accounts = when (this) {
            is Transfer -> listOf(fromAccount.value, toAccount.value)
            is Expense -> listOf(account.value)
            is Income -> listOf(account.value)
        },
        category = category?.value,
        amount = exchangeAct(
            ExchangeAct.Input(
                data = ExchangeData(
                    baseCurrency = currency,
                    fromCurrency = trnCurrency(this, accounts, currency),
                ),
                amount = getValue(),
            )
        ).orZero().toDouble(),
        text = listOfNotNull(title?.value, description?.value).joinToString("\n"),
        tags = tags.toSet(),
    )

    private fun find(filter: ReportFilter): List<Transaction> {
        val range = filter.period.toRange(kissosContext.startDayOfMonth, timeConverter, timeProvider)
        return items
            .filter { (transaction, item) -> range.includes(transaction.time) && filter.matches(item) }
            .map { it.first }
            .sortedByDescending { it.time }
    }

    private suspend fun reportOf(filter: ReportFilter): Report {
        val found = find(filter)
        val (done, waiting) = found.partition { it.settled }
        val accounts = baseData.accounts.filter { filter.accounts.isEmpty() || it.id in filter.accounts }
        val sums = calcTrnsIncomeExpenseAct(
            CalcTrnsIncomeExpenseAct.Input(
                transactions = done,
                accounts = accounts,
                baseCurrency = baseData.baseCurrency,
            )
        )
        val history = trnsWithDateDivsAct(
            TrnsWithDateDivsAct.Input(baseCurrency = baseData.baseCurrency, transactions = done)
        )
        val now = timeProvider.utcNow()
        val (overdue, upcoming) = waiting.reversed().partition { it.time < now }
        fun List<Transaction>.toRows() = with(transactionMapper) {
            map { it.toEntity().toLegacyDomain() }.toImmutableList()
        }
        return Report(
            income = (sums.income + if (filter.countTransfers) sums.transferIncome else BigDecimal.ZERO).toDouble(),
            expenses = (sums.expense + if (filter.countTransfers) sums.transferExpense else BigDecimal.ZERO)
                .toDouble(),
            transferred = maxOf(sums.transferIncome, sums.transferExpense).toDouble(),
            count = done.size,
            days = history.byDay().toImmutableList(),
            overdue = overdue.toRows(),
            upcoming = upcoming.toRows(),
            transactions = done.toRows(),
        )
    }

    private fun searchTags(text: String) {
        tagSearch?.cancel()
        tagSearch = viewModelScope.launch {
            delay(TypingPauseMs)
            val query = NotBlankTrimmedString.from(text.lowercase()).getOrNull()
            foundTags = if (query == null) tags else tagRepository.findByText(text = query.value).toImmutableList()
        }
    }

    private fun export(context: Context) {
        val filter = filter ?: return
        kissosContext.createNewFile("KissosReport-${timeNowUTC().getISOFormattedDateTime()}.csv") { file ->
            viewModelScope.launch {
                exportCsvUseCase.exportToFile(outputFile = file, exportScope = { find(filter) })
                (context as RootScreen).shareCSVFile(fileUri = file)
            }
        }
    }

    private fun skipAll(transactions: List<LegacyTransaction>) {
        viewModelScope.launch {
            plannedPaymentsLogic.payOrGetLegacy(transactions = transactions, skipTransaction = true) { load() }
        }
    }

    private companion object {
        const val TypingPauseMs = 300L
    }
}
