package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import java.util.UUID

private const val NoBreakSpace = "\u00A0"
private val DotSize = 0.9.em

/**
 * A transaction in one short row; a tap opens it.
 * @param showDay false where the day is already above it
 * @param accountId the account whose page it's on, so that it isn't named and a transfer to it counts as received
 * @param isWaiting in the card of the ones that haven't happened yet, with how near each is
 * @param onClick instead of opening it
 */
@Composable
fun TransactionRow(
    transaction: Transaction,
    baseData: AppBaseData,
    modifier: Modifier = Modifier,
    showDay: Boolean = true,
    accountId: UUID? = null,
    isWaiting: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val nav = navigation()
    val category = baseData.categories.find { it.id.value == transaction.categoryId }
    val isTransferIn = transaction.type == TransactionType.TRANSFER && transaction.toAccountId == accountId &&
        accountId != null
    val account = baseData.accounts.find {
        it.id == if (isTransferIn) transaction.toAccountId else transaction.accountId
    }
    val amount = CurrencyDisplay.money(
        context = LocalContext.current,
        amount = (if (isTransferIn) transaction.toAmount else transaction.amount).toDouble(),
        code = account?.currency ?: baseData.baseCurrency,
    )
    val isIncome = transaction.type == TransactionType.INCOME || isTransferIn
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
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                if (onClick != null) {
                    onClick()
                } else {
                    nav.navigateTo(
                        EditTransactionScreen(initialTransactionId = transaction.id, type = transaction.type)
                    )
                }
            }
            .padding(horizontal = if (isWaiting) 14.dp else 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (isWaiting) UI.colors.pure else UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = category?.icon?.id,
                    defaultIcon = transaction.type.icon,
                    tint = UI.colors.pureInverse,
                )
            }
            Column(Modifier.weight(1f)) {
                NameAndDetail(
                    transaction = transaction,
                    category = category,
                    baseData = baseData,
                    showDay = showDay,
                    showAccount = accountId == null,
                    isWaiting = isWaiting,
                )
                if (largeText) amountText()
            }
            if (!largeText) amountText()
        }
        HorizontalDivider(color = if (isWaiting) UI.colors.primaryTint else UI.colors.medium)
    }
}

@Composable
private fun NameAndDetail(
    transaction: Transaction,
    category: Category?,
    baseData: AppBaseData,
    showDay: Boolean,
    showAccount: Boolean,
    isWaiting: Boolean,
) {
    val isTransfer = transaction.type == TransactionType.TRANSFER
    Column {
        Text(
            text = transaction.title?.ifBlank { null }
                ?: category?.name?.value
                ?: stringResource(transaction.type.label),
            style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
        )
        if (isWaiting) {
            DueText(transaction.dueDate)
            return@Column
        }
        Detail(
            text = when {
                showDay -> dayText(transaction.dateTime ?: transaction.dueDate)
                isTransfer -> null
                else -> kind(transaction, category)
            },
            accounts = if (showAccount || isTransfer) transaction.accounts(baseData) else emptyList(),
            showColors = baseData.showAccountColors,
        )
    }
}

/** What it was for, when the name above it doesn't say so already. */
@Composable
private fun kind(transaction: Transaction, category: Category?): String? = when {
    transaction.title.isNullOrBlank() && category == null -> null
    transaction.isStartingAmount && category == null -> null
    transaction.title.isNullOrBlank() -> stringResource(transaction.type.label)
    else -> category?.name?.value ?: stringResource(transaction.type.label)
}

/** The account it was made from, and for a transfer where it went. */
private fun Transaction.accounts(baseData: AppBaseData): List<Account> =
    listOfNotNull(accountId, toAccountId).mapNotNull { id -> baseData.accounts.find { it.id == id } }

/** The day or what it was for, and the [accounts], each with a dot of its color if [showColors]. */
@Composable
private fun Detail(text: String?, accounts: List<Account>, showColors: Boolean) {
    if (text == null && accounts.isEmpty()) return
    Text(
        text = buildAnnotatedString {
            append(text.orEmpty())
            if (text != null && accounts.isNotEmpty()) append(", ")
            accounts.forEachIndexed { index, account ->
                if (index > 0) append(" → ")
                if (showColors) {
                    appendInlineContent(id = account.id.toString(), alternateText = " ")
                    append(NoBreakSpace)
                }
                append(account.name)
            }
        },
        inlineContent = accounts.associate { account ->
            account.id.toString() to InlineTextContent(
                Placeholder(width = DotSize, height = DotSize, PlaceholderVerticalAlign.TextCenter)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(account.color.toComposeColor(), CircleShape)
                        // For a color close to the page's
                        .border(1.dp, UI.colors.medium, CircleShape)
                )
            }
        },
        style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
    )
}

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
