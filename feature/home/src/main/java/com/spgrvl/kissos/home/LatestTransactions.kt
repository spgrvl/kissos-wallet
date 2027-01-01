package com.spgrvl.kissos.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.legacy.TransactionHistoryItem
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.FoldableSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionRow
import com.spgrvl.kissos.wallet.ui.theme.components.byDay
import com.spgrvl.kissos.wallet.ui.theme.components.showLess
import com.spgrvl.kissos.wallet.ui.theme.components.transactionDays

private const val LatestShown = 8

/** The newest of [history], one short row each. [onShowAll] is for the whole month, with each day's total. */
internal fun LazyListScope.latestTransactions(
    history: List<TransactionHistoryItem>,
    baseData: AppBaseData,
    spaceAbove: Dp,
    onShowAll: () -> Unit,
) {
    val transactions = history.filterIsInstance<Transaction>()
    if (transactions.isEmpty()) return

    item { MenuSection(stringResource(R.string.latest_transactions), spaceAbove = spaceAbove) }
    items(items = transactions.take(LatestShown), key = { it.id.toString() }) {
        TransactionRow(transaction = it, baseData = baseData)
    }
    if (transactions.size > LatestShown) {
        item {
            QuietButton(
                text = stringResource(R.string.all_transactions),
                onClick = onShowAll,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                color = UI.colors.primary,
            )
        }
    }
}

/** The whole month, with each day's total. */
internal fun LazyListScope.allTransactions(
    history: List<TransactionHistoryItem>,
    baseData: AppBaseData,
    onShowLess: () -> Unit,
) {
    // A month with few has nothing to fold
    val canFold = history.count { it is Transaction } > LatestShown
    if (canFold) item { FoldableSection(stringResource(R.string.all_transactions), onShowLess, spaceAbove = 20.dp) }
    transactionDays(days = history.byDay(), baseData = baseData)
    if (canFold) showLess(onShowLess)
}
