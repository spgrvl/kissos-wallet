package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import java.time.Instant
import java.time.temporal.ChronoUnit

private val CardCorner = 26.dp
private val TopShape = RoundedCornerShape(topStart = CardCorner, topEnd = CardCorner)
private val BottomShape = RoundedCornerShape(bottomStart = CardCorner, bottomEnd = CardCorner)

/** Further away than this, the date says more than the number of days. */
private const val DaysCounted = 31L

private val LateOnLight = Color(0xFF8F4700)
private val LateOnDark = Color(0xFFFFC778)

/**
 * The ones to pay or receive, the late ones first, in a card of their own: they haven't happened yet.
 * @param paymentsInBase what the payments add up to in the main currency, for when they're in more than one
 * @param shown how many, before a button for all of them
 * @param onShowLess if all of them show and it can go back to fewer
 */
@Suppress("LongParameterList")
fun LazyListScope.waitingTransactions(
    overdue: List<Transaction>,
    upcoming: List<Transaction>,
    baseData: AppBaseData,
    onSkipAll: () -> Unit,
    paymentsInBase: Double? = null,
    shown: Int = Int.MAX_VALUE,
    onShowAll: () -> Unit = {},
    onShowLess: (() -> Unit)? = null,
) {
    val waiting = overdue + upcoming
    if (waiting.isEmpty()) return
    item {
        CardPart(Modifier.padding(top = 8.dp), TopShape) {
            WaitingTitle(waitingSum(waiting, baseData, paymentsInBase))
        }
    }
    items(items = waiting.take(shown), key = { it.id.toString() }) {
        CardPart { TransactionRow(transaction = it, baseData = baseData, isWaiting = true) }
    }
    item {
        CardPart(Modifier.padding(bottom = 8.dp), BottomShape) {
            val canSkip = waiting.size <= shown && overdue.size > 1
            when {
                waiting.size > shown -> ListButton(stringResource(R.string.balance_all_waiting), onShowAll)
                canSkip -> ListButton(stringResource(R.string.skip_all), onSkipAll, Modifier.testTag("skip_all"))
                onShowLess == null -> Spacer(Modifier.height(14.dp))
            }
            onShowLess?.let { ListButton(stringResource(R.string.show_less), it) }
        }
    }
}

/** A row of the card: each is its own item of the list, which can be long. */
@Composable
private fun CardPart(modifier: Modifier = Modifier, shape: Shape = RectangleShape, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(UI.colors.primaryTint, shape)
    ) { content() }
}

@Composable
private fun WaitingTitle(sum: WaitingSum?) {
    val title = @Composable {
        Text(
            modifier = Modifier.semantics { heading() },
            text = stringResource(R.string.transactions_waiting),
            style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
        )
    }
    val padding = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 2.dp)
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(padding) {
            title()
            sum?.let { SumText(it) }
        }
    } else {
        Row(padding, Arrangement.SpaceBetween, Alignment.CenterVertically) {
            title()
            sum?.let { SumText(it) }
        }
    }
}

@Composable
private fun SumText(sum: WaitingSum) {
    val plural = if (sum.isIncome) R.plurals.waiting_income else R.plurals.waiting_payments
    val count = pluralStringResource(plural, sum.count, sum.count)
    val money = sum.amount?.let { CurrencyDisplay.money(LocalContext.current, it, sum.currency) }
    val bold = UI.typo.nB2.style(fontWeight = FontWeight.Bold).toSpanStyle()
    Text(
        text = buildAnnotatedString {
            append(count)
            if (money != null) {
                append(", ")
                withStyle(bold) { append(if (sum.isIncome) "+$money" else money) }
            }
        },
        style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
    )
}

/** @param amount null when it isn't known, for more than one currency */
internal data class WaitingSum(val count: Int, val amount: Double?, val currency: String, val isIncome: Boolean)

/** What there is to pay or, with nothing to pay, to receive. Null with neither, e.g. for transfers. */
internal fun waitingSum(waiting: List<Transaction>, baseData: AppBaseData, paymentsInBase: Double?): WaitingSum? {
    val payments = waiting.filter { it.type == TransactionType.EXPENSE }
    val counted = payments.ifEmpty { waiting.filter { it.type == TransactionType.INCOME } }
    if (counted.isEmpty()) return null
    val currency = counted
        .map { one -> baseData.accounts.find { it.id == one.accountId }?.currency ?: baseData.baseCurrency }
        .distinct()
        .singleOrNull()
    return WaitingSum(
        count = counted.size,
        amount = when {
            currency != null -> counted.sumOf { it.amount }.toDouble()
            payments.isNotEmpty() -> paymentsInBase
            else -> null
        },
        currency = currency ?: baseData.baseCurrency,
        isIncome = payments.isEmpty(),
    )
}

/** When it has to be paid, in days while it's near; what's late stands out. */
@Composable
internal fun DueText(time: Instant?) {
    val day = with(LocalTimeConverter.current) { time?.toLocalDate() }
    val days = day?.let { ChronoUnit.DAYS.between(LocalTimeProvider.current.localDateNow(), it) } ?: 0
    val style = UI.typo.nC
    if (days < 0) {
        val color = if (UI.colors.isLight) LateOnLight else LateOnDark
        val late = (-days).toInt()
        Row(Modifier, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Icon(
                modifier = Modifier.size(15.dp),
                painter = painterResource(R.drawable.ic_vue_main_clock),
                contentDescription = null,
                tint = color,
            )
            Text(
                text = pluralStringResource(R.plurals.days_late, late, late),
                style = style.style(color = color, fontWeight = FontWeight.Bold)
            )
        }
    } else {
        Text(
            text = when (days) {
                0L -> stringResource(R.string.today)
                1L -> stringResource(R.string.tomorrow)
                in 2..DaysCounted -> pluralStringResource(R.plurals.due_in_days, days.toInt(), days.toInt())
                else -> dateText(day)
            },
            style = style.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        )
    }
}
