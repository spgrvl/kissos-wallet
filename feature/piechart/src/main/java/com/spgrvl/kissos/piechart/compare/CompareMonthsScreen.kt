package com.spgrvl.kissos.piechart.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.navigation.CompareMonthsScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.piechart.CategoryLine
import com.spgrvl.kissos.piechart.Choices
import com.spgrvl.kissos.piechart.money
import com.spgrvl.kissos.piechart.previewAmounts
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.part
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.toImmutableList
import java.time.Month as JavaMonth
import java.time.format.TextStyle
import kotlin.math.abs

private const val OtherMonthAlpha = 0.45f
private const val Cent = 0.005

@Composable
fun CompareMonthsScreen(screen: CompareMonthsScreen) {
    val viewModel: CompareMonthsViewModel = screenScopedViewModel()
    LaunchedEffect(Unit) { viewModel.start(screen.type) }
    viewModel.state?.let {
        UI(
            state = it,
            onType = viewModel::load,
            onMonth = viewModel::select,
            onOpen = viewModel::useSelectedMonth,
        )
    }
}

@Composable
private fun UI(
    state: CompareMonthsState,
    onType: (TransactionType) -> Unit,
    onMonth: (Int) -> Unit,
    onOpen: () -> Unit,
) {
    val nav = navigation()
    val month = state.months[state.selected]
    val before = state.months[state.selected - 1]
    val changes = remember(month, before) { categoryChanges(month, before) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("compare_months_page")) {
            item { PageTitle(stringResource(R.string.compare_months)) }
            item { Choices(type = state.type, onType = onType) }
            item { Summary(state = state, month = month, before = before) }
            item { Bars(state = state, onMonth = onMonth) }
            item { PageText(stringResource(R.string.tap_a_month), Modifier.padding(top = 8.dp)) }
            if (changes.isNotEmpty()) {
                item {
                    val isExpense = state.type == TransactionType.EXPENSE
                    MenuSection(
                        stringResource(if (isExpense) R.string.where_money_went else R.string.where_money_came_from),
                        spaceAbove = 16.dp,
                    )
                }
            }
            items(changes) { change ->
                CategoryLine(
                    item = change.item,
                    currency = state.currency,
                    details = changeText(change.change, before, state.currency, wholeMonth = false),
                    onClick = {
                        onOpen()
                        nav.navigateTo(
                            TransactionsScreen(
                                categoryId = change.item.category?.id?.value,
                                unspecifiedCategory = change.item.isCategoryUnspecified,
                            )
                        )
                    },
                )
            }
        }
    }
}

/** "20 € less than in November". [wholeMonth] when only a part of this month has passed. */
@Composable
private fun changeText(change: Double, before: MonthAmounts, currency: String, wholeMonth: Boolean): String {
    val name = monthInSentence(before.monthValue)
    val amount = money(abs(change), currency)
    return when {
        abs(change) < Cent -> stringResource(R.string.compare_same, name)
        change < 0 -> stringResource(
            if (wholeMonth) R.string.compare_less_than_whole else R.string.compare_less,
            amount,
            name,
        )
        else -> stringResource(
            if (wholeMonth) R.string.compare_more_than_whole else R.string.compare_more,
            amount,
            name,
        )
    }
}

@Composable
private fun Summary(state: CompareMonthsState, month: MonthAmounts, before: MonthAmounts) {
    val isNow = state.selected == state.months.lastIndex
    val isExpense = state.type == TransactionType.EXPENSE
    val title = when {
        isExpense -> if (isNow) R.string.spent_in_month_so_far else R.string.spent_in_month
        else -> if (isNow) R.string.received_in_month_so_far else R.string.received_in_month
    }
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text(
            text = stringResource(title, monthInSentence(month.monthValue)),
            style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Bold)
        )
        Text(
            modifier = Modifier.testTag("compare_total"),
            text = money(month.total, state.currency),
            style = UI.typo.nH2.style(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = changeText(month.total - before.total, before, state.currency, wholeMonth = isNow),
            style = UI.typo.nB2.style(fontWeight = FontWeight.Medium)
        )
    }
}

@Composable
private fun Bars(state: CompareMonthsState, onMonth: (Int) -> Unit) {
    val shown = state.months.withIndex().drop(1)
    val most = shown.maxOf { it.value.total }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        shown.forEach { (index, month) ->
            Bar(
                month = month,
                most = most,
                currency = state.currency,
                selected = index == state.selected,
                onClick = { onMonth(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun Bar(
    month: MonthAmounts,
    most: Double,
    currency: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val name = remember(month, locale) {
        JavaMonth.of(month.monthValue).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
    }
    val spoken = monthName(month.monthValue) + ", " + money(month.total, currency)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = spoken
                this.selected = selected
                role = Role.Tab
                onClick {
                    onClick()
                    true
                }
            }
            .testTag("compare_bar"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Only on the selected and the highest, so that they don't run into each other
        val amount = "%,.0f".format(month.total)
        val label = when {
            !selected && month.total != most -> ""
            // No room for the currency, which is written above
            LocalDensity.current.fontScale >= LargeText -> amount
            else -> CurrencyDisplay.format(amount, currency)
        }
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = UI.typo.nC.style(fontWeight = FontWeight.Bold)
        )
        Box(Modifier.height(130.dp).padding(top = 4.dp), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .width(26.dp)
                    .fillMaxHeight(part(month.total, most))
                    .background(
                        UI.colors.primary.copy(alpha = if (selected) 1f else OtherMonthAlpha),
                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                    )
            )
        }
        HorizontalDivider(color = secondaryTextColor)
        Text(
            modifier = Modifier.padding(vertical = 6.dp),
            text = name,
            maxLines = 1,
            style = UI.typo.nC.style(
                color = if (selected) UI.colors.pureInverse else secondaryTextColor,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            )
        )
    }
}

private fun monthName(monthValue: Int): String = Month.fromMonthValue(monthValue).name

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
fun CompareMonthsUiTest(dark: Boolean) {
    val totals = listOf(700.0, 810.0, 1120.0, 690.0, 760.0, 905.0, 739.95)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = CompareMonthsState(
                type = TransactionType.EXPENSE,
                currency = "EUR",
                months = totals.mapIndexed { index, total ->
                    val amounts = previewAmounts()
                    MonthAmounts(
                        monthValue = index + 6,
                        year = 2025,
                        total = total,
                        categories = if (index == totals.lastIndex) {
                            amounts
                        } else {
                            amounts.mapIndexed { i, item -> item.copy(amount = item.amount + i * 10) }.toImmutableList()
                        },
                    )
                }.toImmutableList(),
                selected = totals.lastIndex,
            ),
            onType = {},
            onMonth = {},
            onOpen = {},
        )
    }
}
