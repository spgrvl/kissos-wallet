package com.spgrvl.kissos.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.Budget
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateBudgetData
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.AddModalBackHandling
import com.spgrvl.kissos.wallet.ui.theme.modal.DeleteModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AboveSheets
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormName
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormTile
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid
import java.util.UUID

private const val DeleteAlpha = 0.1f
private const val CategoriesFirst = 4
private const val Columns = 3

data class BudgetModalData(
    val budget: Budget?,
    val baseCurrency: String,
    val categories: List<Category>,
    val accounts: List<Account>,
    val id: UUID = UUID.randomUUID(),
)

@Stable
private class LimitForm(private val modal: BudgetModalData, private val allExpenses: String) {
    val budget = modal.budget
    var amount by mutableDoubleStateOf(budget?.amount ?: 0.0)
    var name by mutableStateOf(selectEndTextFieldValue(budget?.name ?: allExpenses))
    var categoryIds by mutableStateOf(budget?.parseCategoryIds() ?: emptyList())
        private set

    val canSave: Boolean
        get() = amount > 0 && name.text.isNotBlank()

    private fun usualName(): String = modal.categories
        .filter { it.id.value in categoryIds }
        .joinToString { it.name.value }
        .ifEmpty { allExpenses }

    /** The name follows the categories until it's typed by hand. */
    fun pick(ids: List<UUID>) {
        val follows = name.text.isBlank() || name.text == usualName()
        categoryIds = ids
        if (follows) name = selectEndTextFieldValue(usualName())
    }

    fun save(onCreate: (CreateBudgetData) -> Unit, onEdit: (Budget) -> Unit) {
        val typed = name.text.trim()
        val categories = Budget.serialize(categoryIds)
        if (budget == null) {
            onCreate(
                CreateBudgetData(
                    name = typed,
                    amount = amount,
                    categoryIdsSerialized = categories,
                    accountIdsSerialized = Budget.serialize(emptyList()),
                )
            )
        } else {
            onEdit(budget.copy(name = typed, amount = amount, categoryIdsSerialized = categories))
        }
    }
}

/** The page of a new limit, or of one that changes. It covers what's under it. */
@Composable
fun BoxWithConstraintsScope.BudgetModal(
    modal: BudgetModalData?,
    onCreate: (CreateBudgetData) -> Unit,
    onEdit: (Budget) -> Unit,
    onDelete: (Budget) -> Unit,
    modifier: Modifier = Modifier,
    dismiss: () -> Unit,
) {
    AddModalBackHandling(modalId = modal?.id, visible = modal != null, action = dismiss)
    if (modal != null) {
        val allExpenses = stringResource(R.string.limit_all_expenses)
        val form = remember(modal) { LimitForm(modal, allExpenses) }
        var amountOpen by remember(modal) { mutableStateOf(false) }
        var deleteOpen by remember(modal) { mutableStateOf(false) }
        val view = LocalView.current
        val close = {
            hideKeyboard(view)
            dismiss()
        }
        BoxWithConstraints(
            modifier = modifier
                .zIndex(AboveSheets)
                .fillMaxSize()
                .background(UI.colors.pure)
                .consumeClicks(rememberInteractionSource())
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                KissosToolbar(onBack = close, paddingBottom = 8.dp)
                LimitFields(
                    form = form,
                    modal = modal,
                    onAmount = {
                        hideKeyboard(view)
                        amountOpen = true
                    },
                    onDelete = { deleteOpen = true },
                    modifier = Modifier.weight(1f),
                )
                MainButton(
                    text = stringResource(R.string.save),
                    enabled = form.canSave,
                    onClick = {
                        form.save(onCreate = onCreate, onEdit = onEdit)
                        close()
                    },
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("save_limit"),
                )
            }
            AmountModal(
                id = remember(form.amount, amountOpen) { UUID.randomUUID() },
                visible = amountOpen,
                currency = modal.baseCurrency,
                initialAmount = form.amount,
                dismiss = { amountOpen = false },
            ) {
                form.amount = it
            }
            DeleteModal(
                visible = deleteOpen,
                title = stringResource(R.string.confirm_deletion),
                description = stringResource(R.string.confirm_budget_deletion_warning, modal.budget?.name.orEmpty()),
                dismiss = { deleteOpen = false },
            ) {
                modal.budget?.let(onDelete)
                close()
            }
        }
    }
}

@Composable
private fun LimitFields(
    form: LimitForm,
    modal: BudgetModalData,
    onAmount: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        PageTitle(stringResource(if (form.budget == null) R.string.create_budget else R.string.change))
        BigAmount(amount = form.amount, currency = modal.baseCurrency, onClick = onAmount)
        Text(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            text = stringResource(R.string.limit_max_a_month),
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
        )
        MenuSection(stringResource(R.string.limit_for_what), spaceAbove = 20.dp)
        CategoryTiles(form = form, categories = modal.categories)
        PageText(stringResource(R.string.limit_many_hint), Modifier.padding(top = 4.dp))
        MenuSection(stringResource(R.string.transaction_name), spaceAbove = 20.dp)
        FormName(
            name = form.name,
            focusFirst = false,
            onType = { form.name = it },
            modifier = Modifier.testTag("limit_name"),
        )
        if (form.budget != null) {
            ActionButton(
                icon = R.drawable.ic_vue_main_trash,
                text = stringResource(R.string.delete),
                onClick = onDelete,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("delete_limit"),
                color = UI.colors.red,
                background = UI.colors.red.copy(alpha = DeleteAlpha),
            )
        }
    }
}

/** All expenses, the first few categories with the picked ones, and a tile that shows the rest. */
@Composable
private fun CategoryTiles(form: LimitForm, categories: List<Category>) {
    var showAll by remember { mutableStateOf(categories.size <= CategoriesFirst + 1) }
    val shown = categories.filterIndexed { index, category ->
        showAll || index < CategoriesFirst || category.id.value in form.categoryIds
    }
    val all = stringResource(R.string.all_icons)
    val more = stringResource(R.string.limit_more_categories)
    TileGrid(
        columns = Columns,
        tiles = listOf(all to null) +
            shown.map { it.name.value to it } +
            listOf(more to null).takeUnless { showAll }.orEmpty(),
    ) { (label, category), tile ->
        val id = category?.id?.value
        FormTile(
            icon = if (label == all && category == null) "account" else category?.icon?.id,
            defaultIcon = if (category != null) R.drawable.ic_custom_category_s else R.drawable.ic_plus,
            label = label,
            isSelected = if (id == null) label == all && form.categoryIds.isEmpty() else id in form.categoryIds,
            onClick = {
                when {
                    id != null && id in form.categoryIds -> form.pick(form.categoryIds - id)
                    id != null -> form.pick(form.categoryIds + id)
                    label == all -> form.pick(emptyList())
                    else -> showAll = true
                }
            },
            modifier = tile.testTag("limit_category"),
        )
    }
}

/** For screenshot tests. */
@Composable
fun LimitFormUiTest(dark: Boolean) {
    val categories = listOf("Groceries" to "groceries", "Food" to "restaurant", "Home" to "house")
        .map { (name, icon) -> previewCategory(name, icon) }
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        BudgetModal(
            modal = BudgetModalData(
                budget = Budget(
                    name = "Groceries",
                    amount = 300.0,
                    categoryIdsSerialized = Budget.serialize(listOf(categories.first().id.value)),
                    accountIdsSerialized = null,
                    orderId = 0.0,
                ),
                baseCurrency = "EUR",
                categories = categories,
                accounts = emptyList(),
            ),
            onCreate = {},
            onEdit = {},
            onDelete = {},
            dismiss = {},
        )
    }
}
