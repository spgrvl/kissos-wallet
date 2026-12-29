package com.spgrvl.kissos.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.budgets.model.DisplayBudget
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.datamodel.Budget
import com.spgrvl.kissos.navigation.BudgetScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.PartBar
import com.spgrvl.kissos.wallet.ui.theme.components.ReorderModalSingleType
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.part
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID
import kotlin.math.abs

private const val CardAlpha = 0.14f
private const val TrackAlpha = 0.3f

@Composable
fun BoxWithConstraintsScope.BudgetScreen(screen: BudgetScreen) {
    val viewModel: BudgetViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(state: BudgetScreenState, onEvent: (BudgetScreenEvent) -> Unit) {
    val nav = navigation()
    var goalOpen by remember { mutableStateOf(false) }
    val open = { budget: Budget? ->
        onEvent(
            BudgetScreenEvent.OnBudgetModalData(
                BudgetModalData(
                    budget = budget,
                    baseCurrency = state.baseCurrency,
                    categories = state.categories,
                    accounts = state.accounts,
                )
            )
        )
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("limits")) {
            Limits(
                state = state,
                onOpen = { open(it) },
                onReorder = { onEvent(BudgetScreenEvent.OnReorderModalVisible(true)) },
            )
            state.savingsGoal?.let { goal ->
                MenuSection(stringResource(R.string.savings_goal), Modifier.padding(bottom = 4.dp), spaceAbove = 20.dp)
                GoalCard(savingsGoal = goal, currency = state.baseCurrency, onClick = { goalOpen = true })
            }
        }
        MainButton(
            text = stringResource(R.string.create_budget),
            onClick = { open(null) },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("new_limit"),
        )
    }

    LimitSheets(state = state, goalOpen = goalOpen, onCloseGoal = { goalOpen = false }, onEvent = onEvent)
}

@Composable
private fun BoxWithConstraintsScope.LimitSheets(
    state: BudgetScreenState,
    goalOpen: Boolean,
    onCloseGoal: () -> Unit,
    onEvent: (BudgetScreenEvent) -> Unit,
) {
    ReorderModalSingleType(
        visible = state.reorderModalVisible,
        initialItems = state.budgets,
        dismiss = { onEvent(BudgetScreenEvent.OnReorderModalVisible(false)) },
        onReordered = { onEvent(BudgetScreenEvent.OnReorder(it)) },
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.budget.name,
            style = UI.typo.b1.style(fontWeight = FontWeight.Bold)
        )
    }
    BudgetModal(
        modal = state.budgetModalData,
        onCreate = { onEvent(BudgetScreenEvent.OnCreateBudget(it)) },
        onEdit = { onEvent(BudgetScreenEvent.OnEditBudget(it)) },
        onDelete = { onEvent(BudgetScreenEvent.OnDeleteBudget(it)) },
        dismiss = { onEvent(BudgetScreenEvent.OnBudgetModalData(null)) },
    )
    val goal = state.savingsGoal?.goal ?: 0.0
    AmountModal(
        id = remember(goal, goalOpen) { UUID.randomUUID() },
        visible = goalOpen,
        currency = state.baseCurrency,
        initialAmount = goal,
        dismiss = onCloseGoal,
    ) {
        onEvent(BudgetScreenEvent.OnSavingsGoalChange(it))
    }
}

/** The limit for all expenses on a card of its own, and then the ones for categories. */
@Composable
private fun Limits(
    state: BudgetScreenState,
    onOpen: (Budget) -> Unit,
    onReorder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val main = state.budgets.firstOrNull { it.budget.parseCategoryIds().isEmpty() }
    val others = state.budgets.filter { it != main }
    Column(modifier) {
        PageTitle(stringResource(R.string.budgets))
        state.timeRange?.let {
            PageText(it.toDisplay(LocalTimeFormatter.current), Modifier.padding(bottom = 12.dp))
        }
        if (state.budgets.isEmpty()) PageText(stringResource(R.string.no_budgets_text))
        if (main != null) {
            MainLimit(limit = main, state = state, onClick = { onOpen(main.budget) })
        }
        if (state.budgets.size > 1) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                IconChip(
                    icon = R.drawable.ic_reorder,
                    text = stringResource(R.string.reorder),
                    onClick = onReorder,
                    modifier = Modifier.testTag("reorder_button"),
                )
            }
        }
        if (others.isNotEmpty()) {
            MenuSection(stringResource(R.string.limits_by_category), spaceAbove = 8.dp)
            if (others.count { it.budget.parseCategoryIds().isNotEmpty() } > 1) {
                val left = state.totalRemainingBudget
                PageText(
                    stringResource(
                        if (left < 0) R.string.limits_together_over else R.string.limits_together_left,
                        money(abs(left), state.baseCurrency),
                    )
                )
            }
            others.forEach { LimitRow(limit = it, state = state, onClick = { onOpen(it.budget) }) }
        }
    }
}

@Composable
private fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

@Composable
private fun spentOf(limit: DisplayBudget, currency: String): String = stringResource(
    R.string.limit_spent_of,
    money(limit.spentAmount, currency),
    money(limit.budget.amount, currency),
)

@Composable
private fun MainLimit(limit: DisplayBudget, state: BudgetScreenState, onClick: () -> Unit) {
    val left = limit.budget.amount - limit.spentAmount
    val month = state.period?.month?.let { monthInSentence(it.monthValue) }.orEmpty()
    val line = @Composable { text: String ->
        Text(text = text, style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.Bold))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("main_limit")
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        line(stringResource(if (left < 0) R.string.limit_month_over else R.string.limit_month_left, month))
        Text(
            text = money(abs(left), state.baseCurrency),
            style = UI.typo.nH2.style(color = White, fontWeight = FontWeight.ExtraBold)
        )
        PartBar(
            part = part(limit.spentAmount, limit.budget.amount),
            color = White,
            track = White.copy(alpha = TrackAlpha),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        line(spentOf(limit, state.baseCurrency))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimitRow(limit: DisplayBudget, state: BudgetScreenState, onClick: () -> Unit) {
    val left = limit.budget.amount - limit.spentAmount
    val isOver = left < 0
    val categoryIds = limit.budget.parseCategoryIds()
    val category = categoryIds.singleOrNull()?.let { id -> state.categories.find { it.id.value == id } }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).testTag("limit")) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = category?.icon?.id,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    tint = UI.colors.pureInverse,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        modifier = Modifier.padding(end = 12.dp),
                        text = limit.budget.name,
                        style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = stringResource(
                            if (isOver) R.string.limit_over else R.string.limit_left,
                            money(abs(left), state.baseCurrency),
                        ),
                        style = UI.typo.nB2.style(
                            color = if (isOver) UI.colors.red else UI.colors.pureInverse,
                            fontWeight = FontWeight.Bold,
                        )
                    )
                }
                PartBar(
                    part = part(limit.spentAmount, limit.budget.amount),
                    color = if (isOver) UI.colors.red else UI.colors.primary,
                    track = UI.colors.medium,
                )
                Text(
                    text = spentOf(limit, state.baseCurrency),
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Composable
private fun GoalCard(savingsGoal: SavingsGoal, currency: String, onClick: () -> Unit) {
    val goal = savingsGoal.goal
    val missing = goal - savingsGoal.balance
    val text = when {
        goal <= 0 -> stringResource(R.string.savings_goal_empty)
        missing > 0 -> stringResource(
            R.string.goal_missing,
            money(savingsGoal.balance, currency),
            money(missing, currency),
        )
        else -> stringResource(R.string.goal_reached, money(savingsGoal.balance, currency))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.green.copy(alpha = CardAlpha))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("savings_goal")
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (goal > 0) {
            Text(
                text = stringResource(R.string.goal_always_keep, money(goal, currency)),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            PartBar(part = part(savingsGoal.balance, goal), color = UI.colors.green, track = UI.colors.pure)
        }
        Text(text = text, style = UI.typo.nB2.style(fontWeight = FontWeight.Medium))
    }
}

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
fun LimitsUiTest(dark: Boolean, empty: Boolean) {
    val food = previewCategory("Food", "restaurant")
    val groceries = previewCategory("Groceries", "groceries")
    val limit = { name: String, amount: Double, spent: Double, category: Category? ->
        DisplayBudget(
            budget = Budget(
                name = name,
                amount = amount,
                categoryIdsSerialized = category?.let { Budget.serialize(listOf(it.id.value)) },
                accountIdsSerialized = null,
                orderId = 0.0,
            ),
            spentAmount = spent,
        )
    }
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = BudgetScreenState(
                baseCurrency = "EUR",
                budgets = if (empty) {
                    persistentListOf()
                } else {
                    persistentListOf(
                        limit("Everything", 1000.0, 739.95, null),
                        limit("Groceries", 300.0, 195.3, groceries),
                        limit("Food", 50.0, 62.65, food),
                    )
                },
                categories = persistentListOf(food, groceries),
                accounts = persistentListOf(),
                categoryBudgetsTotal = 350.0,
                appBudgetMax = 1000.0,
                totalRemainingBudget = 92.05,
                period = TimePeriod(month = Month.monthsList().last()),
                timeRange = null,
                reorderModalVisible = false,
                budgetModalData = null,
                savingsGoal = SavingsGoal(goal = if (empty) 0.0 else 1000.0, balance = 842.3),
            ),
            onEvent = {},
        )
    }
}

internal fun previewCategory(name: String, icon: String): Category = Category(
    name = NotBlankTrimmedString.unsafe(name),
    color = ColorInt(Kissos.toArgb()),
    icon = IconAsset.unsafe(icon),
    id = CategoryId(UUID.randomUUID()),
    orderNum = 0.0,
)
