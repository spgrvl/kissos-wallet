package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.legacy.TransactionHistoryItem
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.TransactionHistoryDateDivider
import java.time.LocalDate
import java.util.UUID

/** What happened on one day, with what was received and spent in the main currency. */
@Immutable
data class TransactionDay(
    val date: LocalDate,
    val income: Double,
    val expenses: Double,
    val transactions: List<Transaction>,
)

/** A history has each day's total and then its transactions. */
fun List<TransactionHistoryItem>.byDay(): List<TransactionDay> {
    val days = mutableListOf<TransactionDay>()
    forEach { item ->
        when (item) {
            is TransactionHistoryDateDivider -> days += TransactionDay(
                date = item.date,
                income = item.income,
                expenses = item.expenses,
                transactions = emptyList(),
            )
            is Transaction -> days.lastOrNull()?.let { day ->
                days[days.lastIndex] = day.copy(transactions = day.transactions + item)
            }
        }
    }
    return days
}

/** A section's title with what its transactions add up to; nothing when that's zero, e.g. for transfers. */
@Composable
fun AmountSection(text: String, amount: Double, currency: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        MenuSection(text = text, modifier = Modifier.weight(1f).alignByBaseline(), spaceAbove = 16.dp)
        if (amount != 0.0) {
            val money = CurrencyDisplay.money(LocalContext.current, amount, currency)
            Text(
                modifier = Modifier.alignByBaseline().padding(end = 24.dp),
                text = if (amount > 0) "+$money" else money,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Bold)
            )
        }
    }
}

/** A section's title and, while all of it shows, a way back to its first rows that's there without scrolling down. */
@Composable
fun FoldableSection(text: String, onShowLess: (() -> Unit)?, modifier: Modifier = Modifier, spaceAbove: Dp = 8.dp) {
    if (onShowLess == null) {
        MenuSection(text, modifier, spaceAbove)
        return
    }
    Row(modifier.fillMaxWidth().padding(end = 12.dp)) {
        MenuSection(text, Modifier.weight(1f).alignByBaseline(), spaceAbove)
        TextButton(modifier = Modifier.alignByBaseline().testTag("show_less"), onClick = onShowLess) {
            Text(
                text = stringResource(R.string.show_less),
                style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
            )
        }
    }
}

/** Each of the [days] with its transactions under it. */
fun LazyListScope.transactionDays(days: List<TransactionDay>, baseData: AppBaseData, accountId: UUID? = null) {
    days.forEach { day ->
        item(key = day.date.toString()) {
            AmountSection(
                text = dateText(day.date),
                amount = day.income - day.expenses,
                currency = baseData.baseCurrency,
            )
        }
        items(items = day.transactions, key = { it.id.toString() }) {
            TransactionRow(transaction = it, baseData = baseData, showDay = false, accountId = accountId)
        }
    }
}

/**
 * The ones to pay or receive, the late ones first.
 * @param shown how many, before a button for all of them
 * @param onShowLess if all of them show and it can go back to fewer
 */
@Suppress("LongParameterList")
fun LazyListScope.waitingTransactions(
    overdue: List<Transaction>,
    upcoming: List<Transaction>,
    baseData: AppBaseData,
    onSkipAll: () -> Unit,
    shown: Int = Int.MAX_VALUE,
    onShowAll: () -> Unit = {},
    onShowLess: (() -> Unit)? = null,
) {
    val waiting = overdue + upcoming
    if (waiting.isEmpty()) return
    item { FoldableSection(stringResource(R.string.transactions_waiting), onShowLess) }
    items(items = waiting.take(shown), key = { it.id.toString() }) {
        TransactionRow(transaction = it, baseData = baseData)
    }
    if (waiting.size > shown) {
        item { ListButton(text = stringResource(R.string.balance_all_waiting), onClick = onShowAll) }
    } else if (overdue.size > 1) {
        item {
            ListButton(
                text = stringResource(R.string.skip_all),
                onClick = onSkipAll,
                modifier = Modifier.testTag("skip_all"),
            )
        }
    }
    onShowLess?.let { showLess(it) }
}

/** At the end of a list that shows all of it. */
fun LazyListScope.showLess(onClick: () -> Unit) {
    item { ListButton(text = stringResource(R.string.show_less), onClick = onClick) }
}

/** Under a list, for more of it or for all of it at once. */
@Composable
fun ListButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    QuietButton(
        text = text,
        onClick = onClick,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        color = UI.colors.primary,
    )
}
