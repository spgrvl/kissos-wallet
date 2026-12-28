package com.spgrvl.kissos.categories.uncategorised

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.UUID

private const val PanelAlpha = 0.14f

/** From this text size the categories are one under the other, so their names aren't cut into pieces. */
private const val LargeText = 1.3f

/** One category for all the expenses of a shop. */
@Composable
internal fun ColumnScope.OneShop(
    shop: ShopUi,
    categories: ImmutableList<CategoryUi>,
    onPick: (CategoryUi, Boolean) -> Unit,
    onNewCategory: () -> Unit,
    onOneByOne: () -> Unit,
) {
    var pickedId by rememberSaveable(shop.name) { mutableStateOf<UUID?>(null) }
    var remember by rememberSaveable(shop.name) { mutableStateOf(true) }
    val picked = categories.find { it.id == pickedId }
    val count = shop.expenses.size
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        PageTitle(shop.name.orEmpty())
        val expenses = pluralStringResource(R.plurals.expenses_count, count, count)
        PageText(
            text = listOfNotNull(expenses, shop.total).joinToString(" · ") + ". " +
                stringResource(R.string.which_category),
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Categories(
            categories = categories,
            selected = picked,
            onPick = { pickedId = it.id },
            onNewCategory = onNewCategory,
        )
        Spacer(Modifier.height(8.dp))
        MenuSwitchRow(
            icon = R.drawable.ic_vue_main_flash,
            title = stringResource(R.string.next_times_too),
            description = stringResource(R.string.next_times_too_description),
            checked = remember,
            onCheckedChange = { remember = it },
        )
    }
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
        MainButton(
            text = pluralStringResource(R.plurals.set_category_for, count, count),
            enabled = picked != null,
            onClick = { picked?.let { onPick(it, remember) } },
        )
        if (count > 1) QuietButton(stringResource(R.string.not_all_same_category), onOneByOne)
    }
}

/** One expense, for the ones without a name or when a shop's aren't all the same. Picking goes to the next. */
@Composable
internal fun ColumnScope.OneExpense(
    expense: ExpenseUi,
    left: Int,
    state: UncategorisedExpensesState,
    onPick: (CategoryUi) -> Unit,
    onNewCategory: () -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
) {
    // Each one starts from the top of the page
    val scroll = remember(expense.id) { ScrollState(0) }
    Column(Modifier.weight(1f).verticalScroll(scroll).padding(bottom = 16.dp)) {
        PageTitle(stringResource(R.string.what_was_this))
        state.done?.let { Done(it, onUndo) }
        if (left > 0) PageText(pluralStringResource(R.plurals.expenses_after_this, left, left))
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(UI.colors.primary.copy(alpha = PanelAlpha))
                .padding(20.dp),
        ) {
            Text(text = expense.money, style = UI.typo.nH1.style(fontWeight = FontWeight.Bold))
            expense.name?.let {
                Text(text = it, style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold))
            }
            Text(
                text = expense.details,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
        }
        Categories(categories = state.categories, selected = null, onPick = onPick, onNewCategory = onNewCategory)
    }
    QuietButton(
        text = stringResource(if (left > 0) R.string.dont_know_next else R.string.dont_know),
        onClick = onSkip,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun Categories(
    categories: ImmutableList<CategoryUi>,
    selected: CategoryUi?,
    onPick: (CategoryUi) -> Unit,
    onNewCategory: () -> Unit,
) {
    val columns = if (LocalDensity.current.fontScale >= LargeText) 1 else 2
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // The last one is for a new category
        (categories + null).chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { category ->
                    CategoryTile(
                        name = category?.name ?: stringResource(R.string.add_new_category),
                        icon = category?.icon,
                        defaultIcon = if (category == null) R.drawable.ic_plus else R.drawable.ic_custom_category_s,
                        selected = category != null && category == selected,
                        modifier = Modifier.weight(1f),
                        onClick = { if (category != null) onPick(category) else onNewCategory() },
                    )
                }
                if (row.size < columns) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryTile(
    name: String,
    icon: String?,
    @DrawableRes defaultIcon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(UI.colors.medium)
            .border(2.dp, if (selected) UI.colors.primary else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 62.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIconSDefaultIcon(
            iconName = icon,
            defaultIcon = defaultIcon,
            tint = UI.colors.primary,
        )
        Text(
            modifier = Modifier.weight(1f),
            text = name,
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
    }
}

private fun previewExpense(id: Long, name: String?, money: String): ExpenseUi =
    ExpenseUi(id = UUID(0, id), name = name, money = money, details = "Card · 28 Dec 2026")

internal val previewUncategorised = UncategorisedExpensesState(
    loading = false,
    shops = persistentListOf(
        ShopUi(
            name = "Test Bakery",
            total = "7.30 €",
            expenses = persistentListOf(
                previewExpense(1, "Test Bakery", "3.20 €"),
                previewExpense(2, "Test Bakery", "4.10 €"),
            ),
        ),
        ShopUi("Test Books", "12.50 €", persistentListOf(previewExpense(3, "Test Books", "12.50 €"))),
        ShopUi(null, "20.00 €", persistentListOf(previewExpense(4, null, "20.00 €"))),
    ),
    categories = persistentListOf(
        CategoryUi(UUID(1, 1), "Groceries", "groceries"),
        CategoryUi(UUID(1, 2), "Food & Drinks", "restaurant"),
        CategoryUi(UUID(1, 3), "Transport", "transport"),
        CategoryUi(UUID(1, 4), "Health", "health"),
    ),
    hasOlder = true,
    done = DoneUi(
        category = CategoryUi(UUID(1, 1), "Groceries", null),
        expenses = persistentListOf(UUID(0, 9), UUID(0, 8)),
        remembered = true,
    ),
)

/** For screenshot tests. */
@Composable
internal fun PickCategoryUiTest(dark: Boolean, oneByOne: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        Column {
            val shop = previewUncategorised.shops.first()
            if (oneByOne) {
                OneExpense(shop.expenses.first(), left = 1, previewUncategorised, {}, {}, {}, {})
            } else {
                OneShop(shop, previewUncategorised.categories, { _, _ -> }, {}, {})
            }
        }
    }
}
