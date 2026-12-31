package com.spgrvl.kissos.widget.balance

import android.content.Context
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.temp.migration.getAccountId
import com.spgrvl.kissos.data.temp.migration.getValue
import com.spgrvl.kissos.legacy.datamodel.Budget
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.action.account.AccountsAct
import com.spgrvl.kissos.wallet.domain.action.account.CalcAccBalanceAct
import com.spgrvl.kissos.wallet.domain.action.budget.BudgetsAct
import com.spgrvl.kissos.wallet.domain.action.exchange.ExchangeAct
import com.spgrvl.kissos.wallet.domain.action.transaction.HistoryTrnsAct
import com.spgrvl.kissos.wallet.domain.action.wallet.CalcIncomeExpenseAct
import com.spgrvl.kissos.wallet.domain.action.wallet.CalcWalletBalanceAct
import com.spgrvl.kissos.wallet.domain.pure.exchange.ExchangeData
import com.spgrvl.kissos.wallet.domain.pure.transaction.trnCurrency
import javax.inject.Inject

/** The month's income and expenses. */
internal class MonthTotals(val month: WidgetMonth, val income: Money, val expenses: Money, val left: Money)

/** All the user's money, and in which accounts it is. */
internal class AccountTotals(val total: Money, val change: Money, val month: WidgetMonth, val accounts: List<WidgetRow>)

/** What's left of the user's limit; [limit] is null if they have none. */
internal class LimitTotals(val month: WidgetMonth, val limit: Limit?)

internal class Limit(val max: Money, val spent: Money, val left: Money, val over: Money, val partSpent: Float?) {
    val isOver: Boolean get() = partSpent != null && partSpent > 1f
}

/** The sums the widgets show. Each is null before the app is set up. */
@Suppress("LongParameterList")
internal class WidgetTotals @Inject constructor(
    private val settings: WidgetSettings,
    private val accountsAct: AccountsAct,
    private val accountRepository: AccountRepository,
    private val incomeExpenseAct: CalcIncomeExpenseAct,
    private val walletBalanceAct: CalcWalletBalanceAct,
    private val accountBalanceAct: CalcAccBalanceAct,
    private val budgetsAct: BudgetsAct,
    private val historyTrnsAct: HistoryTrnsAct,
    private val exchangeAct: ExchangeAct,
) {
    suspend fun month(): MonthTotals? = settings.currency()?.let { month(it) }

    private suspend fun month(currency: String): MonthTotals {
        val month = settings.month()
        val hidden = settings.amountsHidden()
        val sums = incomeExpenseAct(CalcIncomeExpenseAct.Input(currency, accountsAct(Unit), month.range))
        return MonthTotals(
            month = month,
            income = Money(sums.income.toDouble(), currency, hidden),
            expenses = Money(sums.expense.toDouble(), currency, hidden),
            left = Money((sums.income - sums.expense).toDouble(), currency, hidden),
        )
    }

    suspend fun accounts(context: Context, texts: Context): AccountTotals? {
        val currency = settings.currency() ?: return null
        val thisMonth = month(currency)
        val hidden = settings.amountsHidden()
        return AccountTotals(
            total = Money(walletBalanceAct(CalcWalletBalanceAct.Input(currency)).toDouble(), currency, hidden),
            change = thisMonth.left,
            month = thisMonth.month,
            // The others aren't in the total either
            accounts = accountRepository.findAll().filter(Account::includeInBalance).map {
                val balance = accountBalanceAct(CalcAccBalanceAct.Input(it)).balance.toDouble()
                WidgetRow(
                    icon = context.iconOr(it.icon?.id, R.drawable.ic_custom_account_s),
                    name = it.name.value,
                    detail = "",
                    amount = Money(balance, it.asset.code, hidden).text(texts),
                )
            },
        )
    }

    suspend fun limit(): LimitTotals? {
        val currency = settings.currency() ?: return null
        // Like the limits page: the one for all expenses, or the categories' together
        val (forAll, byCategory) = budgetsAct(Unit).partition { it.categoryIdsSerialized.isNullOrBlank() }
        val limits = forAll.maxByOrNull(Budget::amount)?.let(::listOf) ?: byCategory
        val month = settings.month()
        return LimitTotals(month, limit = if (limits.isEmpty()) null else limit(limits, month, currency))
    }

    private suspend fun limit(limits: List<Budget>, month: WidgetMonth, currency: String): Limit {
        val expenses = historyTrnsAct(month.range).filter { it is Expense && !it.metadata.isStartingAmount }
        val max = limits.sumOf(Budget::amount)
        val spent = limits.sumOf { spent(it, expenses, currency) }
        val hidden = settings.amountsHidden()
        return Limit(
            max = Money(max, currency, hidden),
            spent = Money(spent, currency, hidden),
            left = Money(max - spent, currency, hidden),
            over = Money(spent - max, currency, hidden),
            partSpent = if (hidden || max <= 0) null else (spent / max).toFloat(),
        )
    }

    private suspend fun spent(limit: Budget, expenses: List<Transaction>, currency: String): Double {
        val accountIds = limit.parseAccountIds()
        val categoryIds = limit.parseCategoryIds()
        val accounts = accountsAct(Unit)
        var spent = 0.0
        expenses
            .filter { accountIds.isEmpty() || it.getAccountId() in accountIds }
            .filter { categoryIds.isEmpty() || it.category?.value in categoryIds }
            .forEach {
                val data = ExchangeData(baseCurrency = currency, fromCurrency = trnCurrency(it, accounts, currency))
                spent += exchangeAct(ExchangeAct.Input(data, it.getValue())).getOrNull()?.toDouble() ?: 0.0
            }
        return spent
    }
}
