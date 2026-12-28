package com.spgrvl.kissos.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.legacy.TransactionHistoryItem
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.dayText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

private const val LatestShown = 8

/** From this text size the amount goes under the name, so neither is cut into pieces. */
private const val LargeText = 1.3f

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
        LatestRow(transaction = it, baseData = baseData)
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

@Composable
private fun LatestRow(transaction: Transaction, baseData: AppBaseData) {
    val nav = navigation()
    val category = baseData.categories.find { it.id.value == transaction.categoryId }
    val account = baseData.accounts.find { it.id == transaction.accountId }
    val amount = CurrencyDisplay.money(
        context = LocalContext.current,
        amount = transaction.amount.toDouble(),
        code = account?.currency ?: baseData.baseCurrency,
    )
    val isIncome = transaction.type == TransactionType.INCOME
    val largeText = LocalDensity.current.fontScale >= LargeText
    val amountText = @Composable {
        Text(
            text = if (isIncome) "+$amount" else amount,
            style = UI.typo.nB1.style(
                color = if (isIncome) UI.colors.green else UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            )
        )
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                nav.navigateTo(EditTransactionScreen(initialTransactionId = transaction.id, type = transaction.type))
            }
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = category?.icon?.id,
                    defaultIcon = transaction.type.icon,
                    tint = UI.colors.pureInverse,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = transaction.title?.ifBlank { null }
                        ?: category?.name?.value
                        ?: stringResource(transaction.type.label),
                    style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = listOfNotNull(dayText(transaction.dateTime), accounts(transaction, baseData)).joinToString(),
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
                if (largeText) amountText()
            }
            if (!largeText) amountText()
        }
        HorizontalDivider(color = UI.colors.medium)
    }
}

/** The account it was made from, and for a transfer where it went. */
private fun accounts(transaction: Transaction, baseData: AppBaseData): String? =
    listOfNotNull(transaction.accountId, transaction.toAccountId)
        .mapNotNull { id -> baseData.accounts.find { it.id == id }?.name }
        .joinToString(" → ")
        .ifEmpty { null }

private val TransactionType.icon: Int
    get() = when (this) {
        TransactionType.INCOME -> R.drawable.ic_income
        TransactionType.EXPENSE -> R.drawable.ic_expense
        TransactionType.TRANSFER -> R.drawable.ic_transfer
    }

private val TransactionType.label: Int
    get() = when (this) {
        TransactionType.INCOME -> R.string.add_income_title
        TransactionType.EXPENSE -> R.string.expense
        TransactionType.TRANSFER -> R.string.transfer
    }
