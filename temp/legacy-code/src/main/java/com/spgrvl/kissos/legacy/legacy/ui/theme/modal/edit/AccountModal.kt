package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.annotation.StringRes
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.domain.legacy.ui.ColorRow
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.Orange
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.AddModalBackHandling
import com.spgrvl.kissos.wallet.ui.theme.modal.ChooseIconModal
import com.spgrvl.kissos.wallet.ui.theme.modal.CurrencyModal
import java.util.UUID

private const val DeleteAlpha = 0.1f

/** @param adjustBalanceMode only the amount changes, and it's saved as soon as it's typed */
@Deprecated("Old design system. Use `:ivy-design` and Material3")
data class AccountModalData(
    val account: Account?,
    val baseCurrency: String,
    val balance: Double,
    val adjustBalanceMode: Boolean = false,
    val autoFocusKeyboard: Boolean = true,
    val id: UUID = UUID.randomUUID()
)

/** What people keep money in; picking one fills in the rest. */
private enum class AccountKind(@StringRes val label: Int, @StringRes val accountName: Int?, val icon: String?) {
    Bank(R.string.account_kind_bank, R.string.bank, "bank"),
    Cash(R.string.cash, R.string.cash, "cash"),
    Meals(R.string.account_kind_meals, R.string.account_kind_meals, "restaurant"),
    Other(R.string.account_kind_other, null, null);

    val color: Color
        get() = when (this) {
            Cash -> Green
            Meals -> Orange
            Bank, Other -> Kissos
        }
}

private val usualIcons = listOf(
    "bank" to R.string.bank,
    "cash" to R.string.cash,
    "account" to R.string.icon_wallet,
)

@Stable
private class AccountForm(private val modal: AccountModalData) {
    val isNew = modal.account == null
    var kind by mutableStateOf<AccountKind?>(null)
        private set
    var name by mutableStateOf(selectEndTextFieldValue(modal.account?.name))
    var color by mutableStateOf(modal.account?.color?.let { Color(it) } ?: Kissos)
    var icon by mutableStateOf(modal.account?.icon)
    var amount by mutableStateOf(modal.balance)
    var currency by mutableStateOf(modal.account?.currency ?: modal.baseCurrency)
    var counts by mutableStateOf(modal.account?.includeInBalance ?: true)

    /** Fills in what wasn't typed or picked by hand. */
    fun pick(picked: AccountKind, names: Map<AccountKind, String?>) {
        val before = kind
        if (name.text.isBlank() || name.text == names[before]) {
            name = selectEndTextFieldValue(names[picked])
        }
        if (icon == before?.icon) icon = picked.icon
        if (color == (before?.color ?: Kissos)) color = picked.color
        kind = picked
    }

    fun save(onCreate: (CreateAccountData) -> Unit, onEdit: (Account, Double) -> Unit) {
        val typed = name.text.trim()
        val account = modal.account
        if (account == null) {
            onCreate(
                CreateAccountData(
                    name = typed,
                    currency = currency,
                    color = color,
                    icon = icon,
                    balance = amount,
                    includeBalance = counts,
                )
            )
        } else {
            val changed = account.copy(
                name = typed,
                currency = currency,
                includeInBalance = counts,
                icon = icon,
                color = color.toArgb(),
            )
            onEdit(changed, amount)
        }
    }
}

private enum class AccountSheet { Amount, Currency, Icon }

/** The page of a new account, or of one that changes. It covers what's under it. */
@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun BoxWithConstraintsScope.AccountModal(
    modal: AccountModalData?,
    onCreateAccount: (CreateAccountData) -> Unit,
    onEditAccount: (Account, balance: Double) -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    dismiss: () -> Unit,
) {
    AddModalBackHandling(modalId = modal?.id, visible = modal != null, action = dismiss)
    if (modal != null) {
        val form = remember(modal) { AccountForm(modal) }
        var sheet by remember(modal) { mutableStateOf(AccountSheet.Amount.takeIf { modal.adjustBalanceMode }) }
        val view = LocalView.current
        val close = {
            hideKeyboard(view)
            dismiss()
        }
        val save = {
            form.save(onCreate = onCreateAccount, onEdit = onEditAccount)
            close()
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
                AccountFields(
                    form = form,
                    focusName = !form.isNew && modal.autoFocusKeyboard,
                    onOpen = {
                        hideKeyboard(view)
                        sheet = it
                    },
                    onDelete = onDelete.takeUnless { form.isNew },
                    modifier = Modifier.weight(1f),
                )
                MainButton(
                    text = stringResource(R.string.save),
                    enabled = form.name.text.isNotBlank(),
                    onClick = save,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("save_account"),
                )
            }
            AccountSheets(
                form = form,
                sheet = sheet,
                onAmount = { if (modal.adjustBalanceMode) save() },
                onClose = { sheet = null },
            )
        }
    }
}

@Composable
private fun AccountFields(
    form: AccountForm,
    focusName: Boolean,
    onOpen: (AccountSheet) -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val names = AccountKind.entries.associateWith { kind -> kind.accountName?.let { stringResource(it) } }
    Column(modifier.verticalScroll(rememberScrollState())) {
        PageTitle(stringResource(if (form.isNew) R.string.account_what_to_add else R.string.change))
        if (form.isNew) {
            TileGrid(columns = 2, tiles = AccountKind.entries, Modifier.padding(bottom = 16.dp)) { kind, tile ->
                FormTile(
                    icon = kind.icon,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    label = stringResource(kind.label),
                    isSelected = kind == form.kind,
                    onClick = { form.pick(kind, names) },
                    modifier = tile.testTag("account_kind_${kind.name}"),
                )
            }
        }
        BigAmount(amount = form.amount, currency = form.currency, onClick = { onOpen(AccountSheet.Amount) })
        Text(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            text = stringResource(if (form.isNew) R.string.account_amount_new else R.string.account_amount_change),
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
        )
        MenuSection(stringResource(R.string.transaction_name), spaceAbove = 20.dp)
        FormName(
            name = form.name,
            focusFirst = focusName || form.kind == AccountKind.Other,
            onType = { form.name = it },
            modifier = Modifier.testTag("account_name"),
        )
        MenuSection(stringResource(R.string.color), spaceAbove = 16.dp)
        ColorRow(
            selectedColor = form.color,
            onColorSelected = { form.color = it },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        MenuSection(stringResource(R.string.icon), spaceAbove = 16.dp)
        FormIcons(
            usual = usualIcons,
            last = R.string.all_icons,
            defaultIcon = R.drawable.ic_custom_category_s,
            selected = form.icon,
            onPick = { form.icon = it },
            onShowAll = { onOpen(AccountSheet.Icon) },
            modifier = Modifier.padding(bottom = 8.dp),
        )
        CurrencyAndTotal(form = form, onCurrencyClick = { onOpen(AccountSheet.Currency) })
        if (onDelete != null) DeleteAccountButton(onDelete)
    }
}

@Composable
private fun CurrencyAndTotal(form: AccountForm, onCurrencyClick: () -> Unit) {
    Column {
        val currencyName = KissosCurrency.fromCode(form.currency)?.name
        DetailRow(
            icon = R.drawable.ic_vue_money_coins,
            label = stringResource(R.string.currency),
            value = listOfNotNull(currencyName, form.currency).joinToString(),
            onClick = onCurrencyClick,
            modifier = Modifier.testTag("account_modal_currency"),
        )
        MenuSwitchRow(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.counts_in_total),
            description = stringResource(R.string.counts_in_total_description),
            checked = form.counts,
            onCheckedChange = { form.counts = it },
            modifier = Modifier.testTag("account_counts"),
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.AccountSheets(
    form: AccountForm,
    sheet: AccountSheet?,
    onAmount: () -> Unit,
    onClose: () -> Unit,
) {
    AmountModal(
        // A new one each time, so that it starts from the amount shown
        id = remember(form.amount, sheet == AccountSheet.Amount) { UUID.randomUUID() },
        visible = sheet == AccountSheet.Amount,
        currency = form.currency,
        initialAmount = form.amount,
        showPlusMinus = true,
        dismiss = onClose,
    ) {
        form.amount = it
        onAmount()
    }
    CurrencyModal(
        title = stringResource(R.string.choose_currency),
        initialCurrency = KissosCurrency.fromCode(form.currency),
        visible = sheet == AccountSheet.Currency,
        dismiss = onClose,
    ) {
        form.currency = it
    }
    ChooseIconModal(
        visible = sheet == AccountSheet.Icon,
        initialIcon = form.icon ?: "account",
        color = form.color,
        id = remember(form.icon) { UUID.randomUUID() },
        dismiss = onClose,
    ) {
        form.icon = it
    }
}

@Composable
private fun DeleteAccountButton(onClick: () -> Unit) {
    ActionButton(
        icon = R.drawable.ic_vue_main_trash,
        text = stringResource(R.string.delete),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("delete_account"),
        color = UI.colors.red,
        background = UI.colors.red.copy(alpha = DeleteAlpha),
    )
}

@Preview
@Composable
private fun Preview() {
    AccountModalUiTest(dark = false, account = null)
}

/** For screenshot tests. */
@Composable
fun AccountModalUiTest(dark: Boolean, account: Account?) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        AccountModal(
            modal = AccountModalData(
                account = account,
                baseCurrency = "EUR",
                balance = 0.0,
                autoFocusKeyboard = false,
            ),
            onCreateAccount = {},
            onEditAccount = { _, _ -> },
            onDelete = {},
            dismiss = {},
        )
    }
}
