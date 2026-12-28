package com.spgrvl.kissos.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.spgrvl.kissos.design.utils.thenIf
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
import com.spgrvl.kissos.wallet.ui.theme.GreenDark
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.KissosIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosOutlinedButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** From this text size the month is abbreviated, so there's room for the greeting beside it. */
private const val LargeText = 1.3f
private const val Hidden = "****"
private const val SecondaryAlpha = 0.85f
private const val BarAlpha = 0.28f
private const val GreenAlpha = 0.18f
private const val Percent = 100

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

/** What Home is about: what's left of the month's income, or only the spending for those who don't add any income. */
@Suppress("LongParameterList")
@Composable
internal fun MonthSummary(
    period: TimePeriod,
    currency: String,
    spent: Double,
    income: Double,
    hideIncome: Boolean,
    onHiddenIncomeClick: () -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    val onSpentClick = { nav.navigateTo(PieChartStatisticScreen(type = TransactionType.EXPENSE)) }
    // What's left would give a hidden income away
    val showLeft = income > 0 && !hideIncome
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .testTag("home_month"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(UI.colors.primary)
                .thenIf(income <= 0) { clickable(role = Role.Button, onClick = onSpentClick) }
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text(
                text = monthLabel(
                    period = period,
                    inMonth = when {
                        !showLeft -> R.string.home_spent_in
                        income >= spent -> R.string.home_left_in
                        else -> R.string.home_over_in
                    },
                    otherwise = when {
                        !showLeft -> R.string.home_spent
                        income >= spent -> R.string.home_left
                        else -> R.string.home_over
                    },
                ),
                style = UI.typo.b2.style(color = White, fontWeight = FontWeight.Bold)
            )
            Text(
                text = CurrencyDisplay.money(
                    context = context,
                    amount = if (showLeft) (income - spent).absoluteValue else spent,
                    code = currency,
                ),
                style = UI.typo.nH1.style(color = White, fontWeight = FontWeight.ExtraBold)
            )
            if (showLeft) SpentPart(spent / income)
        }
        if (income > 0) {
            IncomeAndExpenses(
                income = if (hideIncome) Hidden else CurrencyDisplay.money(context, income, currency),
                spent = CurrencyDisplay.money(context, spent, currency),
                onIncomeClick = {
                    if (hideIncome) {
                        onHiddenIncomeClick()
                    } else {
                        nav.navigateTo(PieChartStatisticScreen(type = TransactionType.INCOME))
                    }
                },
                onSpentClick = onSpentClick,
            )
        }
    }
}

/** How much of the income is spent, as a bar and in words. */
@Composable
private fun SpentPart(part: Double) {
    Column {
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 8.dp)
                .fillMaxWidth()
                .height(12.dp)
                .background(White.copy(alpha = BarAlpha), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(part.toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(White, CircleShape)
            )
        }
        Text(
            text = stringResource(R.string.home_spent_part, (part * Percent).roundToInt().toString()),
            style = UI.typo.nB2.style(color = White.copy(alpha = SecondaryAlpha), fontWeight = FontWeight.Medium)
        )
    }
}

@Composable
private fun IncomeAndExpenses(
    income: String,
    spent: String,
    onIncomeClick: () -> Unit,
    onSpentClick: () -> Unit,
) {
    val incomeCard = @Composable { modifier: Modifier ->
        AmountCard(
            icon = R.drawable.ic_income,
            label = stringResource(R.string.home_received),
            amount = income,
            background = UI.colors.green.copy(alpha = GreenAlpha),
            color = if (UI.colors.isLight) GreenDark else UI.colors.green,
            onClick = onIncomeClick,
            modifier = modifier.testTag("home_card_income"),
        )
    }
    val spentCard = @Composable { modifier: Modifier ->
        AmountCard(
            icon = R.drawable.ic_expense,
            label = stringResource(R.string.home_spent),
            amount = spent,
            background = UI.colors.medium,
            color = UI.colors.pureInverse,
            onClick = onSpentClick,
            modifier = modifier.testTag("home_card_expense"),
        )
    }
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            incomeCard(Modifier.fillMaxWidth())
            spentCard(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            incomeCard(Modifier.weight(1f).fillMaxHeight())
            spentCard(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AmountCard(
    @DrawableRes icon: Int,
    label: String,
    amount: String,
    background: Color,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KissosIcon(modifier = Modifier.size(20.dp), icon = icon, tint = color)
            Text(text = label, style = UI.typo.b2.style(color = color, fontWeight = FontWeight.Bold))
        }
        Text(text = amount, style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.ExtraBold))
    }
}

/** All the user's money, whichever month Home shows. */
@Composable
internal fun BalanceRow(balance: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .testTag("home_balance"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KissosIcon(
            modifier = Modifier.size(20.dp),
            icon = R.drawable.ic_vue_money_wallet,
            tint = secondaryTextColor,
        )
        val largeText = LocalDensity.current.fontScale >= LargeText
        val amount = @Composable {
            Text(text = balance ?: Hidden, style = UI.typo.nB2.style(fontWeight = FontWeight.ExtraBold))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_balance),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
            )
            if (largeText) amount()
        }
        if (!largeText) amount()
    }
}

/** [inMonth] with the month's name, or [otherwise] when the period isn't a whole month: the button says which. */
@Composable
private fun monthLabel(period: TimePeriod, @StringRes inMonth: Int, @StringRes otherwise: Int): String {
    val month = period.month?.takeIf { kissosWalletCtx().startDayOfMonth == 1 }
        ?: return stringResource(otherwise)
    val name = Month.fromMonthValue(month.monthValue).name
    // "Δεκέμβριος" is "τον Δεκέμβριο" in a sentence, like every month
    val inSentence = if (LocalConfiguration.current.locales[0].language == "el") name.removeSuffix("ς") else name
    val year = period.year?.takeIf { it != LocalTimeProvider.current.localDateNow().year }
    return stringResource(inMonth, if (year == null) inSentence else "$inSentence $year")
}
