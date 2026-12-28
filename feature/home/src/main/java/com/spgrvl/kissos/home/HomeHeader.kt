package com.spgrvl.kissos.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.horizontalSwipeListener
import com.spgrvl.kissos.legacy.utils.isNotNullOrBlank
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.navigation.PieChartStatisticScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.KissosOutlinedButton

/** From this text size the month is abbreviated, so there's room for the greeting beside it. */
private const val LargeText = 1.3f
private const val Hidden = "****"
private const val SecondaryAlpha = 0.85f

/** The greeting, and the month that Home shows. */
@Composable
internal fun HomeTopRow(
    name: String,
    period: TimePeriod,
    onShowMonthModal: () -> Unit,
    onSelectNextMonth: () -> Unit,
    onSelectPreviousMonth: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            modifier = Modifier
                .weight(1f)
                .testTag("home_greeting_text"),
            text = if (name.isNotNullOrBlank()) {
                stringResource(R.string.hi_name, name)
            } else {
                stringResource(R.string.hi)
            },
            style = UI.typo.b1.style(fontWeight = FontWeight.ExtraBold, color = UI.colors.pureInverse),
            // A long name wraps onto a second line instead of being cut
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
        )
        KissosOutlinedButton(
            modifier = Modifier.horizontalSwipeListener(
                sensitivity = 75,
                state = rememberSwipeListenerState(),
                onSwipeLeft = onSelectNextMonth,
                onSwipeRight = onSelectPreviousMonth,
            ),
            iconStart = R.drawable.ic_calendar,
            text = periodText(period),
            minWidth = 130.dp,
        ) {
            onShowMonthModal()
        }
    }
}

@Composable
private fun periodText(period: TimePeriod): String {
    val startDay = kissosWalletCtx().startDayOfMonth
    val converter = LocalTimeConverter.current
    val provider = LocalTimeProvider.current
    val formatter = LocalTimeFormatter.current
    return if (LocalDensity.current.fontScale >= LargeText) {
        period.toDisplayCompact(startDay, converter, provider, formatter)
    } else {
        period.toDisplayShort(startDay, converter, provider, formatter)
    }
}

/** What Home is about: how much the user spent this month, and what they have left. */
@Suppress("LongParameterList")
@Composable
internal fun MonthSpending(
    period: TimePeriod,
    currency: String,
    spent: Double,
    income: Double,
    balance: Double,
    hideBalance: Boolean,
    hideIncome: Boolean,
    onBalanceClick: () -> Unit,
    onHiddenBalanceClick: () -> Unit,
    onHiddenIncomeClick: () -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(UI.colors.primary)
            .padding(vertical = 12.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    nav.navigateTo(PieChartStatisticScreen(type = TransactionType.EXPENSE))
                }
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("home_card_expense")
        ) {
            Text(
                text = spentLabel(period),
                style = UI.typo.b2.style(color = White, fontWeight = FontWeight.Bold)
            )
            Text(
                text = CurrencyDisplay.money(context, spent, currency),
                style = UI.typo.nH1.style(color = White, fontWeight = FontWeight.ExtraBold)
            )
        }
        val money = if (hideBalance) Hidden else CurrencyDisplay.money(context, balance, currency)
        val inDebt = balance < 0 && !hideBalance
        HeaderLine(
            text = stringResource(if (inDebt) R.string.home_balance else R.string.home_left, money),
            onClick = if (hideBalance) onHiddenBalanceClick else onBalanceClick,
            modifier = Modifier.testTag("home_balance"),
        )
        if (income > 0) {
            val received = if (hideIncome) Hidden else CurrencyDisplay.money(context, income, currency)
            HeaderLine(
                text = stringResource(R.string.home_received, received),
                onClick = {
                    if (hideIncome) {
                        onHiddenIncomeClick()
                    } else {
                        nav.navigateTo(PieChartStatisticScreen(type = TransactionType.INCOME))
                    }
                },
                modifier = Modifier.testTag("home_card_income"),
            )
        }
    }
}

@Composable
private fun HeaderLine(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        text = text,
        style = UI.typo.nB2.style(color = White.copy(alpha = SecondaryAlpha), fontWeight = FontWeight.Medium)
    )
}

/** "In December you spent", or only "You spent" when the period isn't a whole month: the button above says which. */
@Composable
private fun spentLabel(period: TimePeriod): String {
    val month = period.month?.takeIf { kissosWalletCtx().startDayOfMonth == 1 }
        ?: return stringResource(R.string.home_spent)
    val name = Month.fromMonthValue(month.monthValue).name
    // "Δεκέμβριος" is "τον Δεκέμβριο" in a sentence, like every month
    val inSentence = if (LocalConfiguration.current.locales[0].language == "el") name.removeSuffix("ς") else name
    val year = period.year?.takeIf { it != LocalTimeProvider.current.localDateNow().year }
    return stringResource(R.string.home_spent_in, if (year == null) inSentence else "$inSentence $year")
}
