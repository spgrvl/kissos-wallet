package com.spgrvl.kissos.categories

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.Purple1
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.CategoriesScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.UncategorisedExpensesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.domain.data.SortOrder
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.Orange
import com.spgrvl.kissos.wallet.ui.theme.Red
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.ReorderModalSingleType
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.findContrastTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import kotlin.math.roundToInt

private const val CardAlpha = 0.14f
private const val Percent = 100

@Composable
fun BoxWithConstraintsScope.CategoriesScreen(screen: CategoriesScreen) {
    val viewModel: CategoriesViewModel = screenScopedViewModel()
    val nav = navigation()
    LaunchedEffect(screen) {
        // The search stays while its categories are looked at, not after leaving the page
        nav.onBackPressed[screen] = {
            viewModel.onEvent(CategoriesScreenEvent.OnSearchQueryUpdate(""))
            false
        }
    }
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: CategoriesScreenState,
    onEvent: (CategoriesScreenEvent) -> Unit,
) {
    val nav = navigation()
    var periodModal by remember { mutableStateOf<ChoosePeriodModalData?>(null) }
    var newCategory by remember { mutableStateOf<CategoryModalData?>(null) }
    var sorting by remember { mutableStateOf(false) }
    var reordering by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = if (state.categories.isEmpty()) {
                rememberLazyListState()
            } else {
                rememberScrollPositionListState(key = "categories_lazy_column")
            },
        ) {
            item { PageTitle(stringResource(R.string.categories)) }
            item {
                Tools(
                    period = periodText(state.period),
                    onPeriodClick = { periodModal = ChoosePeriodModalData(period = state.period) },
                    onSortClick = { sorting = true },
                )
            }
            if (state.showCategorySearchBar) {
                item {
                    Box(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)) {
                        SearchField(
                            query = state.searchQuery,
                            onSearch = { onEvent(CategoriesScreenEvent.OnSearchQueryUpdate(it)) },
                        )
                    }
                }
            }
            categories(state)
        }
        MainButton(
            text = stringResource(R.string.add_new_category),
            onClick = { newCategory = CategoryModalData(category = null) },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("new_category"),
        )
    }

    if (sorting) {
        ChoiceDialog(
            title = stringResource(R.string.which_order),
            options = persistentListOf(
                SortOrder.EXPENSES,
                SortOrder.BALANCE_AMOUNT,
                SortOrder.ALPHABETICAL,
                SortOrder.DEFAULT,
            ),
            selected = state.sortOrder,
            name = { stringResource(it.label) },
            onDismiss = { sorting = false },
            onPick = {
                sorting = false
                onEvent(CategoriesScreenEvent.OnSort(it))
                if (it == SortOrder.DEFAULT) reordering = true
            },
        )
    }
    ReorderModalSingleType(
        visible = reordering,
        // The saved order, whatever the page is sorted by now
        initialItems = remember(state.categories) { state.categories.sortedBy { it.category.orderNum } },
        dismiss = { reordering = false },
        onReordered = { onEvent(CategoriesScreenEvent.OnReorder(it)) },
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.category.name.value,
            style = UI.typo.b1.style(fontWeight = FontWeight.Bold)
        )
    }
    ChoosePeriodModal(modal = periodModal, dismiss = { periodModal = null }) {
        onEvent(CategoriesScreenEvent.OnPeriodChange(it))
    }
    CategoryModal(
        modal = newCategory,
        onCreateCategory = { onEvent(CategoriesScreenEvent.OnCreateCategory(it)) },
        onEditCategory = { },
        dismiss = { newCategory = null },
    )
}

private val SortOrder.label: Int
    @StringRes get() = when (this) {
        SortOrder.EXPENSES -> R.string.sort_spent_most
        SortOrder.BALANCE_AMOUNT -> R.string.sort_balance_amount
        SortOrder.ALPHABETICAL -> R.string.sort_alphabetical
        SortOrder.DEFAULT -> R.string.sort_own_order
    }

/** Which month it shows, and in what order. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tools(period: String, onPeriodClick: () -> Unit, onSortClick: () -> Unit) {
    FlowRow(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconChip(
            icon = R.drawable.ic_vue_main_calendar,
            text = period,
            onClick = onPeriodClick,
            modifier = Modifier.testTag("categories_period"),
        )
        IconChip(
            icon = R.drawable.ic_sort_by_alpha_24,
            text = stringResource(R.string.order),
            onClick = onSortClick,
            modifier = Modifier.testTag("categories_sort"),
        )
    }
}

private fun LazyListScope.categories(state: CategoriesScreenState) {
    val query = state.searchQuery.trim()
    val shown = if (state.showCategorySearchBar) {
        state.categories.filter { it.category.name.value.contains(query, ignoreCase = true) }
    } else {
        state.categories
    }
    if (state.uncategorised > 0) {
        item { UncategorisedCard(count = state.uncategorised, period = state.period) }
    }
    group(
        prefix = "spent",
        categories = shown.filter { it.monthlyExpenses > 0 },
        title = { stringResource(R.string.spent_total, money(state.totalExpenses, state.baseCurrency)) },
    ) {
        CategoryRow(
            category = it.category,
            amount = money(it.monthlyExpenses, state.baseCurrency),
            part = (it.monthlyExpenses / state.totalExpenses).takeUnless { state.compactCategoriesModeEnabled },
        )
    }
    group(
        prefix = "received",
        categories = shown.filter { it.monthlyIncome > 0 },
        title = { stringResource(R.string.received_total, money(state.totalIncome, state.baseCurrency)) },
    ) {
        CategoryRow(
            category = it.category,
            amount = "+" + money(it.monthlyIncome, state.baseCurrency),
            amountColor = UI.colors.green,
        )
    }
    group(
        prefix = "unused",
        categories = shown.filter { it.monthlyExpenses <= 0 && it.monthlyIncome <= 0 },
        title = { stringResource(R.string.categories_unused) },
    ) {
        CategoryRow(category = it.category, amount = null)
    }
    item { Spacer(Modifier.height(16.dp)) }
}

private fun LazyListScope.group(
    prefix: String,
    categories: List<CategoryData>,
    title: @Composable () -> String,
    row: @Composable (CategoryData) -> Unit,
) {
    if (categories.isEmpty()) return
    item { MenuSection(title(), spaceAbove = 16.dp) }
    items(items = categories, key = { prefix + it.category.id.value }) { row(it) }
}

@Composable
private fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

@Composable
private fun UncategorisedCard(count: Int, period: TimePeriod) {
    val nav = navigation()
    val startDay = kissosWalletCtx().startDayOfMonth
    val timeConverter = LocalTimeConverter.current
    val timeProvider = LocalTimeProvider.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(UI.colors.primary.copy(alpha = CardAlpha))
            .clickable(role = Role.Button) {
                val range = period.toRange(startDay, timeConverter, timeProvider)
                nav.navigateTo(UncategorisedExpensesScreen(from = range.from(), to = range.to()))
            }
            .testTag("categories_uncategorised")
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = pluralStringResource(R.plurals.expenses_without_category, count, count),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.set_categories),
                style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = secondaryTextColor,
        )
    }
}

/** @param part how much of everything that was spent is in this category */
@Composable
private fun CategoryRow(
    category: Category,
    amount: String?,
    amountColor: Color = UI.colors.pureInverse,
    part: Double? = null,
) {
    val nav = navigation()
    val color = category.color.value.toComposeColor()
    val largeText = LocalDensity.current.fontScale >= LargeText
    val amountText = @Composable {
        amount?.let {
            Text(text = it, style = UI.typo.nB1.style(color = amountColor, fontWeight = FontWeight.ExtraBold))
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                nav.navigateTo(TransactionsScreen(accountId = null, categoryId = category.id.value))
            }
            .testTag("category_row")
            .padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(color, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = category.icon?.id,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    tint = findContrastTextColor(color),
                )
            }
            Column(Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = category.name.value,
                        style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
                    )
                    if (!largeText) amountText()
                }
                if (largeText) amountText()
                if (part != null) PartBar(part = part, color = color)
            }
        }
        HorizontalDivider(color = UI.colors.medium)
    }
}

@Composable
private fun PartBar(part: Double, color: Color) {
    Row(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(8.dp).background(UI.colors.medium, CircleShape)) {
            Box(
                Modifier
                    .fillMaxWidth(part.toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color, CircleShape)
            )
        }
        val percent = (part * Percent).roundToInt()
        Text(
            text = stringResource(R.string.percent, if (percent == 0 && part > 0) "<1" else percent.toString()),
            style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
        )
    }
}

@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit) {
    var typed by remember { mutableStateOf(selectEndTextFieldValue(query)) }
    SearchInput(
        searchQueryTextFieldValue = typed,
        hint = stringResource(R.string.search_categories),
        focus = false,
        showClearIcon = typed.text.isNotEmpty(),
        onSetSearchQueryTextField = {
            typed = it
            onSearch(it.text)
        }
    )
}

private val previewCategories = listOf(
    CategoryData(previewCategory("Groceries", "groceries", Green), -214.3, 214.3, 0.0),
    CategoryData(previewCategory("Home", "house", Red), -180.0, 180.0, 0.0),
    CategoryData(previewCategory("Food & Drinks", "coffee", Orange), -96.5, 96.5, 0.0),
    CategoryData(previewCategory("Salary", "work", Kissos), 1_450.0, 0.0, 1_450.0),
    CategoryData(previewCategory("Gifts", "gift", Purple1), 0.0, 0.0, 0.0),
).toImmutableList()

private fun previewCategory(name: String, icon: String, color: Color): Category = Category(
    name = NotBlankTrimmedString.unsafe(name),
    color = ColorInt(color.toArgb()),
    icon = IconAsset.unsafe(icon),
    id = CategoryId(UUID.randomUUID()),
    orderNum = 0.0,
)

private const val PreviewMonth = 12

/** For screenshot tests. */
@Composable
internal fun CategoriesScreenUiTest(dark: Boolean, compact: Boolean, searchBar: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = CategoriesScreenState(
                period = TimePeriod(month = Month.fromMonthValue(PreviewMonth), year = null),
                baseCurrency = "EUR",
                categories = previewCategories,
                totalExpenses = 612.4,
                totalIncome = 1_450.0,
                uncategorised = 11,
                sortOrder = SortOrder.EXPENSES,
                compactCategoriesModeEnabled = compact,
                showCategorySearchBar = searchBar,
                searchQuery = "",
            ),
            onEvent = {},
        )
    }
}

/** For screenshot tests. */
@Composable
internal fun NewCategoryUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        CategoryModal(
            modal = CategoryModalData(category = previewCategories.last().category, autoFocusKeyboard = false),
            onCreateCategory = {},
            onEditCategory = {},
            dismiss = {},
        )
    }
}
