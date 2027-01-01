package com.spgrvl.kissos.widget.balance

import android.content.Context
import android.text.format.DateFormat
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Income
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.model.Transfer
import com.spgrvl.kissos.data.model.getFromValue
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.domain.category.FrequentCategories
import com.spgrvl.kissos.legacy.utils.kissosMinTime
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.action.transaction.DueTrnsAct
import com.spgrvl.kissos.wallet.domain.action.transaction.HistoryTrnsAct
import com.spgrvl.kissos.wallet.domain.pure.data.ClosedTimeRange
import com.spgrvl.kissos.wallet.ui.theme.components.getCustomIconId
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

/** As many as the tallest widget has room for. */
private const val MaxRows = 10
private const val MaxCategories = 4
private val Lately: Duration = Duration.ofDays(90)
private val Ahead: Duration = Duration.ofDays(366)

internal class WidgetRow(
    val icon: Int,
    val name: String,
    val detail: String,
    val amount: String,
    val isIncome: Boolean = false,
)

internal class UsualCategory(val id: UUID, val name: String, val icon: Int)

/** The lists the widgets show. Each is null before the app is set up. */
@Suppress("LongParameterList")
internal class WidgetLists @Inject constructor(
    private val settings: WidgetSettings,
    private val categoryRepository: CategoryRepository,
    private val frequentCategories: FrequentCategories,
    private val dueTrnsAct: DueTrnsAct,
    private val historyTrnsAct: HistoryTrnsAct,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) {
    suspend fun usualExpenses(context: Context): List<UsualCategory>? {
        settings.currency() ?: return null
        return frequentCategories.sort(categoryRepository.findAll(), TransactionType.EXPENSE)
            .take(MaxCategories)
            .map {
                val icon = context.iconOr(it.icon?.id, R.drawable.ic_custom_category_s)
                UsualCategory(it.id.value, it.name.value, icon)
            }
    }

    /** What has to be paid, with what is late first. */
    suspend fun nextPayments(context: Context, texts: Context): List<WidgetRow>? {
        val now = timeProvider.utcNow()
        val today = timeProvider.localDateNow()
        val (late, next) = dueTrnsAct(ClosedTimeRange(kissosMinTime(), now + Ahead))
            .filterIsInstance<Expense>()
            .sortedBy { it.time }
            .partition { it.time.day() < today }
        // Of a payment that repeats, only the next one
        val payments = late + next.distinctBy { it.metadata.recurringRuleId ?: it.id }
        return rows(payments, context, texts) { dueText(it.day(), today, texts) }
    }

    suspend fun latestTransactions(context: Context, texts: Context): List<WidgetRow>? {
        val now = timeProvider.utcNow()
        val today = timeProvider.localDateNow()
        val clock = DateFormat.getTimeFormat(texts)
        val latest = historyTrnsAct(ClosedTimeRange(now - Lately, now)).sortedByDescending { it.time }
        return rows(latest, context, texts) {
            "${dayText(it.day(), today, texts)}, ${clock.format(it.toEpochMilli())}"
        }
    }

    private suspend fun rows(
        transactions: List<Transaction>,
        context: Context,
        texts: Context,
        detail: (Instant) -> String,
    ): List<WidgetRow>? {
        settings.currency() ?: return null
        val hidden = settings.amountsHidden()
        val categories = categoryRepository.findAll().associateBy(Category::id)
        return transactions.take(MaxRows).map {
            val category = categories[it.category]
            val money = Money(
                amount = it.getFromValue().amount.value,
                currency = it.getFromValue().asset.code,
                hidden = hidden,
            )
            WidgetRow(
                icon = context.iconOr(category?.icon?.id, it.kindIcon),
                name = it.title?.value ?: category?.name?.value ?: texts.getString(it.kindName),
                detail = detail(it.time),
                amount = if (it is Income) money.signed(texts) else money.text(texts),
                isIncome = it is Income,
            )
        }
    }

    private fun Instant.day(): LocalDate = with(timeConverter) { toLocalDate() }
}

private fun dueText(day: LocalDate, today: LocalDate, texts: Context): String = when {
    day == today.minusDays(1) -> texts.getString(R.string.due_yesterday)
    day < today -> texts.getString(R.string.was_due_on, date(day, today, texts))
    else -> dayText(day, today, texts)
}

private fun dayText(day: LocalDate, today: LocalDate, texts: Context): String = when (day) {
    today -> texts.getString(R.string.today)
    today.plusDays(1) -> texts.getString(R.string.tomorrow)
    today.minusDays(1) -> texts.getString(R.string.yesterday)
    else -> date(day, today, texts)
}

private const val MonthsWithoutYear = 11L

/** "5 January", with the year when it's far. */
private fun date(day: LocalDate, today: LocalDate, texts: Context): String {
    val locale = texts.resources.configuration.locales[0]
    val isNear = day > today.minusMonths(MonthsWithoutYear) && day < today.plusMonths(MonthsWithoutYear)
    val pattern = DateFormat.getBestDateTimePattern(locale, if (isNear) "dMMMM" else "dMMMMyyyy")
    return DateTimeFormatter.ofPattern(pattern, locale).format(day)
}

private val Transaction.kindIcon: Int
    get() = when (this) {
        is Income -> R.drawable.ic_income
        is Expense -> R.drawable.ic_expense
        is Transfer -> R.drawable.ic_transfer
    }

private val Transaction.kindName: Int
    get() = when (this) {
        is Income -> R.string.income_transaction
        is Expense -> R.string.expense
        is Transfer -> R.string.transfer
    }

internal fun Context.iconOr(name: String?, default: Int): Int =
    getCustomIconId(context = this, iconName = name, size = "s")?.iconId ?: default
