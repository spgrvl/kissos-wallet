package com.spgrvl.kissos.categories.uncategorised

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.UncategorisedExpensesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

/** Expenses that aren't in a category, by shop: the user picks once for all of a shop's expenses. */
@Composable
fun BoxWithConstraintsScope.UncategorisedExpensesScreen(screen: UncategorisedExpensesScreen) {
    val viewModel: UncategorisedExpensesViewModel = screenScopedViewModel()
    LaunchedEffect(screen) {
        viewModel.onEvent(UncategorisedExpensesEvent.Start(screen.from, screen.to))
    }
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

/** What's open over the list of shops: one of them, or its expenses [oneByOne]. */
private data class Opened(val shop: String?, val oneByOne: Boolean)

private val OpenedSaver = listSaver<Opened?, Any?>(
    save = { opened -> opened?.let { listOf(it.shop, it.oneByOne) }.orEmpty() },
    restore = { saved -> if (saved.isEmpty()) null else Opened(saved[0] as String?, saved[1] as Boolean) },
)

@Composable
private fun BoxWithConstraintsScope.UI(
    state: UncategorisedExpensesState,
    onEvent: (UncategorisedExpensesEvent) -> Unit,
) {
    val nav = navigation()
    var opened by rememberSaveable(stateSaver = OpenedSaver) { mutableStateOf<Opened?>(null) }
    var newCategory by remember { mutableStateOf<CategoryModalData?>(null) }
    var skipped by rememberSaveable { mutableStateOf(emptyList<UUID>()) }
    val shop = opened?.let { open -> state.shops.find { it.name == open.shop } }
    val next = shop?.expenses?.firstOrNull { it.id !in skipped }

    fun back() {
        val open = opened
        opened = if (open?.oneByOne == true && open.shop != null) open.copy(oneByOne = false) else null
        skipped = emptyList()
    }

    LaunchedEffect(opened, shop, next) {
        // Nothing left to pick for in it
        if (!state.loading && opened != null && next == null) {
            opened = null
            skipped = emptyList()
        }
    }
    BackHandler(enabled = opened != null) { back() }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { if (opened != null) back() else nav.onBackPressed() })
        when {
            state.loading -> Unit
            shop == null || next == null -> Shops(
                state = state,
                onOpen = { opened = Opened(shop = it.name, oneByOne = it.name == null) },
                onEvent = onEvent,
            )

            opened?.oneByOne == true -> OneExpense(
                expense = next,
                left = shop.expenses.count { it.id !in skipped } - 1,
                state = state,
                onPick = {
                    onEvent(UncategorisedExpensesEvent.SetCategory(persistentListOf(next.id), it, remember = false))
                },
                onNewCategory = { newCategory = CategoryModalData(category = null) },
                onSkip = { skipped = skipped + next.id },
                onUndo = { onEvent(UncategorisedExpensesEvent.Undo) },
            )

            else -> OneShop(
                shop = shop,
                categories = state.categories,
                onPick = { category, remember ->
                    onEvent(
                        UncategorisedExpensesEvent.SetCategory(
                            expenses = shop.expenses.map { it.id }.toImmutableList(),
                            category = category,
                            remember = remember,
                        )
                    )
                },
                onNewCategory = { newCategory = CategoryModalData(category = null) },
                onOneByOne = { opened = Opened(shop.name, oneByOne = true) },
            )
        }
    }
    CategoryModal(
        modal = newCategory,
        onCreateCategory = { onEvent(UncategorisedExpensesEvent.NewCategory(it)) },
        onEditCategory = {},
        dismiss = { newCategory = null },
    )
}

@Composable
private fun ColumnScope.Shops(
    state: UncategorisedExpensesState,
    onOpen: (ShopUi) -> Unit,
    onEvent: (UncategorisedExpensesEvent) -> Unit,
) {
    LazyColumn(Modifier.weight(1f)) {
        item {
            PageTitle(
                stringResource(
                    if (state.shops.isEmpty()) R.string.all_have_category else R.string.without_category
                )
            )
        }
        state.done?.let { done ->
            item { Done(done, onUndo = { onEvent(UncategorisedExpensesEvent.Undo) }) }
        }
        item {
            PageText(
                text = if (state.shops.isEmpty()) {
                    stringResource(
                        if (state.hasOlder) R.string.all_have_category_older else R.string.all_have_category_description
                    )
                } else {
                    pluralStringResource(R.plurals.expenses_count, state.count, state.count) + ". " +
                        stringResource(R.string.pick_once_per_shop)
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(state.shops) { shop ->
            val count = pluralStringResource(R.plurals.expenses_count, shop.expenses.size, shop.expenses.size)
            MenuRow(
                icon = R.drawable.ic_vue_shop_shop,
                title = shop.name ?: stringResource(R.string.expenses_without_name),
                description = listOfNotNull(count, shop.total).joinToString(" · "),
                onClick = { onOpen(shop) },
            )
        }
        if (state.hasOlder) {
            item {
                QuietButton(
                    text = stringResource(R.string.show_older_too),
                    onClick = { onEvent(UncategorisedExpensesEvent.ShowOlder) },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    color = UI.colors.primary,
                )
            }
        }
    }
}

/** What just happened, in case it was a mistake. */
@Composable
internal fun Done(done: DoneUi, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(UI.colors.medium)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            text = pluralStringResource(
                R.plurals.expenses_moved,
                done.expenses.size,
                done.expenses.size,
                done.category.name,
            ),
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
        TextButton(onClick = onUndo) {
            Text(
                text = stringResource(R.string.undo),
                style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Preview
@Composable
private fun PreviewShops() {
    UncategorisedUiTest(dark = false)
}

/** For screenshot tests. */
@Composable
internal fun UncategorisedUiTest(dark: Boolean, state: UncategorisedExpensesState = previewUncategorised) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(state = state, onEvent = {})
    }
}
