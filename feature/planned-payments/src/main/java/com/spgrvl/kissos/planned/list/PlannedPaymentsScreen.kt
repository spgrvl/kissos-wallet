package com.spgrvl.kissos.planned.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.PlannedPaymentsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.planned.edit.Repeat
import com.spgrvl.kissos.planned.edit.repeatText
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.time.LocalDate
import java.util.UUID

private const val WaitingAlpha = 0.14f

@Suppress("UnusedParameter")
@Composable
fun BoxWithConstraintsScope.PlannedPaymentsScreen(screen: PlannedPaymentsScreen) {
    val viewModel: PlannedPaymentsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(state: PlannedPaymentsScreenState, onEvent: (PlannedPaymentsScreenEvent) -> Unit) {
    val nav = navigation()
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        if (state.ready && state.isEmpty) {
            PageTitle(stringResource(R.string.more_planned))
            NoPayments(Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                state = rememberScrollPositionListState(key = "plannedPayments"),
            ) {
                item { PageTitle(stringResource(R.string.more_planned)) }
                if (state.ready) payments(state = state, onEvent = onEvent)
            }
        }
        MainButton(
            text = stringResource(R.string.new_planned_payment),
            onClick = {
                nav.navigateTo(EditPlannedScreen(plannedPaymentRuleId = null, type = TransactionType.EXPENSE))
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("new_planned_payment"),
        )
    }
}

private fun LazyListScope.payments(
    state: PlannedPaymentsScreenState,
    onEvent: (PlannedPaymentsScreenEvent) -> Unit,
) {
    if (state.monthlyExpenses > 0 || state.monthlyIncome > 0) {
        item { MonthlyCard(state) }
    }
    if (state.waiting.isNotEmpty()) {
        item { MenuSection(stringResource(R.string.planned_waiting), spaceAbove = 16.dp) }
        items(items = state.waiting, key = { it.transaction.id.toString() }) {
            WaitingCard(waiting = it, onEvent = onEvent)
        }
    }
    group(state.thisMonth) {
        stringResource(R.string.in_month, monthInSentence(LocalTimeProvider.current.localDateNow().monthValue))
    }
    group(state.nextMonth) {
        val nextMonth = LocalTimeProvider.current.localDateNow().plusMonths(1)
        stringResource(R.string.in_month, monthInSentence(nextMonth.monthValue))
    }
    group(state.later) { stringResource(R.string.payments_later) }
    item { Spacer(Modifier.height(16.dp)) }
}

private fun LazyListScope.group(payments: ImmutableList<PlannedPayment>, name: @Composable () -> String) {
    if (payments.isEmpty()) return
    item { MenuSection(name(), spaceAbove = 16.dp) }
    items(items = payments, key = { it.ruleId.toString() }) { PaymentRow(it) }
}

/** What all of them cost in a month, the yearly ones too. */
@Composable
private fun MonthlyCard(state: PlannedPaymentsScreenState) {
    val context = LocalContext.current
    val paysNothing = state.monthlyExpenses <= 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .background(UI.colors.primary, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        CardText(stringResource(if (paysNothing) R.string.monthly_you_receive else R.string.monthly_you_pay))
        Text(
            text = CurrencyDisplay.money(
                context = context,
                amount = if (paysNothing) state.monthlyIncome else state.monthlyExpenses,
                code = state.currency,
            ),
            style = UI.typo.nH2.style(color = White, fontWeight = FontWeight.ExtraBold)
        )
        if (state.isAverage) CardText(stringResource(R.string.monthly_on_average))
        if (!paysNothing && state.monthlyIncome > 0) {
            CardText(
                stringResource(
                    R.string.monthly_and_receive,
                    CurrencyDisplay.money(context, state.monthlyIncome, state.currency),
                )
            )
        }
    }
}

@Composable
private fun CardText(text: String) {
    Text(text = text, style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.Medium))
}

/** One that should have been paid already, with its answers. */
@Composable
private fun WaitingCard(waiting: WaitingPayment, onEvent: (PlannedPaymentsScreenEvent) -> Unit) {
    val payment = waiting.payment
    val isIncome = payment.type == TransactionType.INCOME
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.primary.copy(alpha = WaitingAlpha))
            .openOnClick(payment)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PaymentText(payment = payment, detail = waitingText(payment), iconBackground = UI.colors.pure)
        val paid = @Composable { modifier: Modifier ->
            AnswerButton(
                text = stringResource(if (isIncome) R.string.mark_as_received else R.string.mark_as_paid),
                onClick = { onEvent(PlannedPaymentsScreenEvent.OnPaid(waiting.transaction)) },
                modifier = modifier.testTag("planned_paid"),
                background = UI.colors.primary,
                color = White,
            )
        }
        val skip = @Composable { modifier: Modifier ->
            AnswerButton(
                text = stringResource(R.string.skip),
                onClick = { onEvent(PlannedPaymentsScreenEvent.OnSkip(waiting.transaction)) },
                modifier = modifier.testTag("planned_skip"),
                background = UI.colors.pure,
                color = UI.colors.pureInverse,
            )
        }
        if (LocalDensity.current.fontScale >= LargeText) {
            paid(Modifier.fillMaxWidth())
            skip(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                paid(Modifier.weight(1f))
                skip(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AnswerButton(
    text: String,
    onClick: () -> Unit,
    background: Color,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Button(
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = color),
        onClick = onClick,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun PaymentRow(payment: PlannedPayment) {
    Column(
        Modifier
            .fillMaxWidth()
            .openOnClick(payment)
            .testTag("planned_payment_row")
            .padding(horizontal = 24.dp)
    ) {
        PaymentText(
            payment = payment,
            detail = stringResource(
                R.string.day_and_repeat,
                dayInYear(payment.date),
                repeatText(payment.repeat).replaceFirstChar { it.lowercase() },
            ),
            iconBackground = UI.colors.medium,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        HorizontalDivider(color = UI.colors.medium)
    }
}

@Composable
private fun Modifier.openOnClick(payment: PlannedPayment): Modifier {
    val nav = navigation()
    val ruleId = payment.ruleId ?: return this
    return clickable(role = Role.Button) {
        nav.navigateTo(EditPlannedScreen(plannedPaymentRuleId = ruleId, type = payment.type))
    }
}

/** The icon, the name with a [detail] under it, and the amount. */
@Composable
private fun PaymentText(
    payment: PlannedPayment,
    detail: String,
    iconBackground: Color,
    modifier: Modifier = Modifier,
) {
    val isIncome = payment.type == TransactionType.INCOME
    val largeText = LocalDensity.current.fontScale >= LargeText
    val amount = @Composable {
        val money = CurrencyDisplay.money(LocalContext.current, payment.amount, payment.currency)
        Text(
            text = if (isIncome) "+$money" else money,
            style = UI.typo.nB1.style(
                color = if (isIncome) UI.colors.green else UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            )
        )
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(iconBackground, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ItemIconSDefaultIcon(
                iconName = payment.category?.icon?.id,
                defaultIcon = if (isIncome) R.drawable.ic_income else R.drawable.ic_expense,
                tint = UI.colors.pureInverse,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = payment.title?.ifBlank { null }
                    ?: payment.category?.name?.value
                    ?: stringResource(if (isIncome) R.string.add_income_title else R.string.planned_payment),
                style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = detail,
                style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
            if (largeText) amount()
        }
        if (!largeText) amount()
    }
}

@Composable
private fun NoPayments(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(80.dp).background(UI.colors.primary.copy(alpha = WaitingAlpha), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(32.dp),
                painter = painterResource(R.drawable.ic_vue_main_calendar),
                contentDescription = null,
                tint = UI.colors.primary,
            )
        }
        Text(
            text = stringResource(R.string.no_monthly_title),
            textAlign = TextAlign.Center,
            style = UI.typo.b1.style(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.no_monthly_text),
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        )
    }
}

@Immutable
private class PreviewPayments(today: LocalDate) {
    val rent = payment("Example Rent", 420.0, today.plusDays(1))
    val phone = payment("Example Phone", 14.9, today.plusMonths(1))
    val salary = payment("Example Salary", 1_200.0, today.plusMonths(1)).copy(type = TransactionType.INCOME)
    val insurance = payment("Example Insurance", 240.0, today.plusMonths(3))
        .copy(repeat = Repeat(1, IntervalType.YEAR))
    val power = payment("Example Power", 38.0, today.minusDays(1))

    private fun payment(name: String, amount: Double, date: LocalDate): PlannedPayment = PlannedPayment(
        ruleId = UUID.randomUUID(),
        type = TransactionType.EXPENSE,
        title = name,
        category = null,
        amount = amount,
        currency = "EUR",
        date = date,
        repeat = Repeat(1, IntervalType.MONTH),
    )
}

/** For screenshot tests. */
@Composable
internal fun PlannedPaymentsUiTest(isEmpty: Boolean, dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        val example = PreviewPayments(LocalTimeProvider.current.localDateNow())
        val power = Transaction(
            accountId = UUID.randomUUID(),
            type = TransactionType.EXPENSE,
            amount = example.power.amount.toBigDecimal(),
        )
        val none = persistentListOf<PlannedPayment>()
        UI(
            state = PlannedPaymentsScreenState(
                ready = true,
                currency = "EUR",
                monthlyExpenses = if (isEmpty) 0.0 else example.rent.amount,
                monthlyIncome = if (isEmpty) 0.0 else example.salary.amount,
                isAverage = !isEmpty,
                waiting = if (isEmpty) persistentListOf() else persistentListOf(WaitingPayment(example.power, power)),
                thisMonth = if (isEmpty) none else persistentListOf(example.rent),
                nextMonth = if (isEmpty) none else persistentListOf(example.phone, example.salary),
                later = if (isEmpty) none else persistentListOf(example.insurance),
            ),
            onEvent = {},
        )
    }
}
