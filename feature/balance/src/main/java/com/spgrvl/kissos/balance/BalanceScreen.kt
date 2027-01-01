package com.spgrvl.kissos.balance

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.navigation.BalanceScreen
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.WaitingAmount
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.FoldableSection
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionRow
import com.spgrvl.kissos.wallet.ui.theme.components.showLess
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** So that something paid every day doesn't fill the page. */
private const val FirstShown = 8

@Suppress("UnusedParameter")
@Composable
fun BoxWithConstraintsScope.BalanceScreen(screen: BalanceScreen) {
    val viewModel: BalanceViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(state: BalanceState?, onEvent: (BalanceEvent) -> Unit) {
    val nav = navigation()
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        if (state == null) {
            PageTitle(stringResource(R.string.balance_title))
        } else {
            Content(state = state, onChoose = { choosing = true })
        }
    }
    if (choosing && state != null) {
        ChoiceDialog(
            title = stringResource(R.string.balance_until_when),
            options = state.choices,
            selected = state.until,
            name = { untilText(it) },
            onDismiss = { choosing = false },
            onPick = {
                choosing = false
                onEvent(BalanceEvent.OnUntilChange(it))
            },
        )
    }
}

@Composable
private fun Content(state: BalanceState, onChoose: () -> Unit) {
    var showAll by rememberSaveable(state.until) { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().testTag("balance")) {
        item { PageTitle(stringResource(R.string.balance_title)) }
        item { ResultCard(state) }
        item {
            IconChip(
                icon = R.drawable.ic_vue_main_calendar,
                text = untilText(state.until),
                onClick = onChoose,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("balance_until"),
            )
        }
        item { Calculation(state) }
        if (state.waiting.isEmpty()) {
            item { PageText(stringResource(R.string.balance_nothing_waits), Modifier.padding(vertical = 12.dp)) }
        } else {
            waiting(state = state, showAll = showAll, onShowAll = { showAll = it })
        }
    }
}

private fun LazyListScope.waiting(state: BalanceState, showAll: Boolean, onShowAll: (Boolean) -> Unit) {
    val baseData = AppBaseData(
        baseCurrency = state.currency,
        accounts = state.accounts,
        categories = state.categories,
        showAccountColors = state.showAccountColors,
    )
    val onShowLess = { onShowAll(false) }.takeIf { showAll && state.waiting.size > FirstShown }
    item { FoldableSection(stringResource(R.string.balance_what_waits), onShowLess, spaceAbove = 16.dp) }
    items(items = if (showAll) state.waiting else state.waiting.take(FirstShown), key = { it.transaction.id }) {
        val nav = navigation()
        TransactionRow(
            transaction = it.transaction,
            baseData = baseData,
            // One that isn't made yet only has its rule to open
            onClick = if (it.isMade) null else ({ nav.navigateTo(it.transaction.rule()) }),
        )
    }
    if (!showAll && state.waiting.size > FirstShown) {
        item {
            QuietButton(
                text = stringResource(R.string.balance_all_waiting),
                onClick = { onShowAll(true) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                color = UI.colors.primary,
            )
        }
    }
    onShowLess?.let { showLess(it) }
}

private fun Transaction.rule(): EditPlannedScreen =
    EditPlannedScreen(plannedPaymentRuleId = recurringRuleId, type = type)

@Composable
private fun ResultCard(state: BalanceState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(UI.colors.primaryFill, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        CardText(
            if (state.until.isEndOfMonth()) {
                stringResource(R.string.balance_at_end_of_month, monthOf(state.until))
            } else {
                stringResource(R.string.balance_at_end_of_day, dayAndMonth(state.until))
            }
        )
        Text(
            modifier = Modifier.testTag("balance_end"),
            text = money(state.forecast.end, state.currency),
            style = UI.typo.nH2.style(color = UI.colors.onPrimary, fontWeight = FontWeight.ExtraBold)
        )
        CardText(stringResource(R.string.balance_if_nothing_else))
    }
}

@Composable
private fun CardText(text: String) {
    Text(text = text, style = UI.typo.nB2.style(color = UI.colors.onPrimary, fontWeight = FontWeight.Medium))
}

@Composable
private fun Calculation(state: BalanceState) {
    val forecast = state.forecast
    Column {
        MenuSection(stringResource(R.string.balance_how), spaceAbove = 4.dp)
        AmountLine(
            icon = R.drawable.ic_vue_money_wallet,
            label = stringResource(R.string.balance_you_have),
            amount = money(forecast.now, state.currency),
        )
        if (forecast.toReceive > 0) {
            AmountLine(
                icon = R.drawable.ic_income,
                label = stringResource(R.string.balance_to_receive),
                amount = "+${money(forecast.toReceive, state.currency)}",
                color = UI.colors.green,
            )
        }
        if (forecast.toPay > 0) {
            AmountLine(
                icon = R.drawable.ic_expense,
                label = stringResource(R.string.balance_to_pay),
                amount = "−${money(forecast.toPay, state.currency)}",
            )
        }
        if (forecast.lowest != null) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .background(UI.colors.medium, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("balance_lowest"),
                text = stringResource(
                    R.string.balance_lowest,
                    money(forecast.lowest.amount, state.currency),
                    dayAndMonth(forecast.lowest.date),
                ),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun AmountLine(
    @DrawableRes icon: Int,
    label: String,
    amount: String,
    color: Color = UI.colors.pureInverse,
) {
    val largeText = LocalDensity.current.fontScale >= LargeText
    val amountText = @Composable {
        Text(text = amount, style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.ExtraBold))
    }
    Column(Modifier.padding(horizontal = 24.dp)) {
        Row(
            modifier = Modifier.heightIn(min = 60.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(iconName = null, defaultIcon = icon, tint = UI.colors.pureInverse)
            }
            Column(Modifier.weight(1f)) {
                Text(text = label, style = UI.typo.b2.style(fontWeight = FontWeight.Bold))
                if (largeText) amountText()
            }
            if (!largeText) amountText()
        }
        HorizontalDivider(color = UI.colors.medium)
    }
}

@Composable
private fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

private fun LocalDate.isEndOfMonth(): Boolean = dayOfMonth == lengthOfMonth()

@Composable
private fun untilText(date: LocalDate): String = if (date.isEndOfMonth()) {
    stringResource(R.string.balance_until_end_of_month, monthOf(date))
} else {
    stringResource(R.string.balance_until_day, dayAndMonth(date))
}

/** As in "the end of January", which in Greek isn't the month's name on its own. */
@Composable
private fun monthOf(date: LocalDate): String = date.formatted("MMMM")

@Composable
private fun dayAndMonth(date: LocalDate): String = date.formatted("d MMMM")

@Composable
private fun LocalDate.formatted(pattern: String): String =
    DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]).format(this)

enum class BalancePreview { Payments, NothingWaits }

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
internal fun BalanceUiTest(preview: BalancePreview, dark: Boolean) {
    val account = Account(name = "Bank", color = 0)
    val payment = { title: String, day: Int, amount: Double ->
        WaitingAmount(
            transaction = Transaction(
                type = if (amount > 0) TransactionType.INCOME else TransactionType.EXPENSE,
                accountId = account.id,
                amount = kotlin.math.abs(amount).toBigDecimal(),
                title = title,
                dueDate = LocalDate.of(2027, 1, day).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            ),
            isMade = true,
            amount = amount,
        )
    }
    val waiting = if (preview == BalancePreview.NothingWaits) {
        persistentListOf()
    } else {
        persistentListOf(
            payment("Rent", 1, -420.0),
            payment("Mobile", 5, -15.0),
            payment("Electricity", 20, -64.3),
            payment("Salary", 28, 1100.0),
        )
    }
    val until = LocalDate.of(2027, 1, 31)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = BalanceState(
                currency = "EUR",
                forecast = forecast(
                    now = 1284.5,
                    payments = waiting.map {
                        val due = checkNotNull(it.transaction.dueDate)
                        due.atZone(ZoneId.systemDefault()).toLocalDate() to it.amount
                    },
                    today = LocalDate.of(2026, 12, 29),
                ),
                until = until,
                choices = persistentListOf(until),
                waiting = waiting.toImmutableList(),
                accounts = persistentListOf(account),
                categories = persistentListOf(),
            ),
            onEvent = {},
        )
    }
}
