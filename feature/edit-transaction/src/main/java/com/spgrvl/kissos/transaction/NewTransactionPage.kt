package com.spgrvl.kissos.transaction

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.EditTransactionDisplayLoan
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.CustomExchangeRateState
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.dayText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CalculatorModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CategoryModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.ChooseCategoryModal
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import java.util.UUID

/** With "All", they fill two rows of three. */
private const val CategoriesShown = 5

/** From this text size there are two categories in a row, so their names aren't cut into pieces. */
private const val LargeText = 1.3f
private const val ChipAlpha = 0.14f
private const val Columns = 3
private const val ColumnsLargeText = 2

/**
 * A new expense or income on one page: how much, for what, and from where. The amount is the only thing it needs;
 * [onMore] opens everything else there is to fill in.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BoxWithConstraintsScope.NewTransactionPage(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onMore: () -> Unit,
) {
    val nav = navigation()
    var amount by remember(state.ready) {
        mutableStateOf(if (state.ready) AmountTyping.start(state.amount, state.currency) else "")
    }
    var calculating by remember { mutableStateOf(false) }
    val calculatorId = remember { UUID.randomUUID() }
    var choosingCategory by remember { mutableStateOf(false) }
    var newCategory by remember { mutableStateOf<CategoryModalData?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PageTitle(
                stringResource(
                    if (state.transactionType == TransactionType.INCOME) R.string.new_income else R.string.new_expense
                )
            )
            Text(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("new_amount"),
                text = CurrencyDisplay.format(amount.ifEmpty { "0" }, state.currency),
                textAlign = TextAlign.Center,
                style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
            )
            if (state.ready) {
                Chip(
                    icon = R.drawable.ic_custom_calculator_m,
                    text = stringResource(R.string.calculator),
                    onClick = { calculating = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag("btn_calculator"),
                )
                Categories(
                    state = state,
                    onPick = { onEvent(EditTransactionViewEvent.OnCategoryChanged(it)) },
                    onAll = { choosingCategory = true },
                )
                AccountAndDate(state = state, onEvent = onEvent)
                QuietButton(
                    text = state.title?.ifBlank { null } ?: stringResource(R.string.name_note_and_more),
                    onClick = onMore,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = UI.colors.primary,
                )
            }
        }
        Keypad(
            standard = state.standardKeypad,
            onKey = { key ->
                if (state.ready) {
                    amount = when (key) {
                        Key.Backspace -> AmountTyping.backspace(amount, state.currency)
                        Key.DecimalPoint -> AmountTyping.decimalPoint(amount)
                        is Key.Digit -> AmountTyping.digit(amount, key.digit, state.currency)
                    }
                    onEvent(EditTransactionViewEvent.OnAmountChanged(AmountTyping.value(amount)))
                }
            },
        )
        MainButton(
            text = stringResource(R.string.save),
            enabled = state.ready && AmountTyping.value(amount) > 0,
            onClick = { onEvent(EditTransactionViewEvent.Save(closeScreen = true)) },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp).testTag("save_new"),
        )
    }

    CalculatorModal(
        id = calculatorId,
        visible = calculating,
        initialAmount = AmountTyping.value(amount).takeIf { it > 0 },
        currency = state.currency,
        dismiss = { calculating = false },
        onCalculation = {
            amount = AmountTyping.calculated(it, state.currency)
            onEvent(EditTransactionViewEvent.OnAmountChanged(AmountTyping.value(amount)))
        },
    )
    ChooseCategoryModal(
        visible = choosingCategory,
        initialCategory = state.category,
        categories = state.categories,
        showCategoryModal = { newCategory = CategoryModalData(it) },
        onCategoryChanged = { onEvent(EditTransactionViewEvent.OnCategoryChanged(it)) },
        dismiss = { choosingCategory = false },
    )
    CategoryModal(
        modal = newCategory,
        onCreateCategory = {
            onEvent(EditTransactionViewEvent.CreateCategory(it))
            choosingCategory = false
        },
        onEditCategory = { onEvent(EditTransactionViewEvent.EditCategory(it)) },
        dismiss = { newCategory = null },
    )
    // Saving may ask whether it's the same as an expense there already is
    ReceiptDialogs(
        dialog = state.receiptDialog,
        categories = state.categories,
        onEvent = onEvent,
        onEnterManually = {},
    )
}

@Composable
private fun Categories(
    state: EditTransactionViewState,
    onPick: (Category?) -> Unit,
    onAll: () -> Unit,
) {
    val selected = state.category
    val frequent = state.frequentCategories.take(CategoriesShown)
    // One picked from all of them takes the last place, so the others don't move
    val shown = if (selected == null || frequent.any { it.id == selected.id }) {
        frequent
    } else {
        frequent.take(CategoriesShown - 1) + selected
    }
    val columns = if (LocalDensity.current.fontScale >= LargeText) ColumnsLargeText else Columns
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (shown + null).chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { category ->
                    val isSelected = category != null && category.id == selected?.id
                    val noIcon = if (category == null) R.drawable.ic_expand_more else R.drawable.ic_custom_category_s
                    CategoryTile(
                        name = category?.name?.value ?: stringResource(R.string.all_categories_short),
                        icon = category?.icon?.id,
                        defaultIcon = noIcon,
                        selected = isSelected,
                        // Tapping the picked one again takes it off
                        onClick = { if (category == null) onAll() else onPick(category.takeIf { !isSelected }) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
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
    val color = if (selected) White else UI.colors.pureInverse
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) UI.colors.primary else UI.colors.medium)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 74.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ItemIconSDefaultIcon(iconName = icon, defaultIcon = defaultIcon, tint = color)
        Text(
            text = name,
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun AccountAndDate(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
) {
    var choosingAccount by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip(
            icon = R.drawable.ic_vue_money_wallet,
            text = state.account?.name.orEmpty(),
            onClick = { choosingAccount = true },
            modifier = Modifier.weight(1f),
        )
        Chip(
            icon = R.drawable.ic_vue_main_calendar,
            text = dayText(state.dateTime),
            onClick = { onEvent(EditTransactionViewEvent.OnChangeDate) },
            modifier = Modifier.weight(1f),
        )
    }
    if (choosingAccount) {
        ChoiceDialog(
            title = stringResource(R.string.account),
            options = state.accounts,
            selected = state.accounts.find { it.id == state.account?.id },
            name = { it?.name.orEmpty() },
            onDismiss = { choosingAccount = false },
            onPick = { account ->
                choosingAccount = false
                account?.let { onEvent(EditTransactionViewEvent.OnAccountChanged(it)) }
            },
        )
    }
}

@Composable
private fun Chip(@DrawableRes icon: Int, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.primary.copy(alpha = ChipAlpha))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = UI.colors.pureInverse,
        )
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = text,
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
    }
}

private sealed interface Key {
    data class Digit(val digit: String) : Key
    data object DecimalPoint : Key
    data object Backspace : Key
}

@Composable
private fun Keypad(standard: Boolean, onKey: (Key) -> Unit) {
    val digits = listOf("123", "456", "789").let { if (standard) it else it.reversed() }
    val rows = digits.map { row -> row.map { Key.Digit(it.toString()) } } +
        listOf(listOf(Key.DecimalPoint, Key.Digit("0"), Key.Backspace))
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key -> KeyButton(key = key, onClick = { onKey(key) }, modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun KeyButton(key: Key, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (key == Key.Backspace) {
            Icon(
                painter = painterResource(R.drawable.ic_backspace),
                contentDescription = stringResource(R.string.backspace),
                tint = UI.colors.pureInverse,
            )
        } else {
            Text(
                text = (key as? Key.Digit)?.digit ?: localDecimalSeparator(),
                style = UI.typo.nH2.style(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

private fun previewCategory(name: String, icon: String): Category = Category(
    name = NotBlankTrimmedString.unsafe(name),
    color = ColorInt(0),
    icon = IconAsset.unsafe(icon),
    orderNum = 0.0,
    id = CategoryId(UUID.nameUUIDFromBytes(name.toByteArray())),
)

/** For screenshot tests. */
@Composable
internal fun NewTransactionUiTest(dark: Boolean) {
    val categories = persistentListOf(
        previewCategory("Groceries", "groceries"),
        previewCategory("Food & Drinks", "restaurant"),
        previewCategory("Transport", "transport"),
        previewCategory("Health", "health"),
        previewCategory("Bills", "bills"),
        previewCategory("Gifts", "gift"),
    )
    val account = Account(name = "Bank", color = 0)
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        NewTransactionPage(
            state = EditTransactionViewState(
                transactionType = TransactionType.EXPENSE,
                initialTitle = null,
                title = null,
                titleSuggestions = persistentSetOf(),
                currency = "EUR",
                description = null,
                dateTime = null,
                dueDate = null,
                accounts = persistentListOf(account),
                categories = categories,
                account = account,
                toAccount = null,
                category = categories.first(),
                amount = 23.15,
                hasChanges = false,
                displayLoanHelper = EditTransactionDisplayLoan(),
                backgroundProcessingStarted = false,
                customExchangeRateState = CustomExchangeRateState(),
                tags = persistentListOf(),
                transactionAssociatedTags = persistentListOf(),
                receiptCaption = null,
                originCaption = null,
                receiptProgress = null,
                receiptDialog = null,
                ready = true,
                frequentCategories = categories,
                standardKeypad = true,
            ),
            onEvent = {},
            onMore = {},
        )
    }
}
