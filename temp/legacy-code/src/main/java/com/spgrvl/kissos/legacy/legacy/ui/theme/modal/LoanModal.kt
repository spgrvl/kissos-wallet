package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.LoanType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.domain.legacy.ui.ColorRow
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.Loan
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateLoanData
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormName
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormTile
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

@Suppress("DataClassDefaultValues")
@Deprecated("Old design system. Use `:ivy-design` and Material3")
data class LoanModalData(
    val loan: Loan?,
    val baseCurrency: String,
    val selectedAccount: Account? = null,
    val autoFocusKeyboard: Boolean = true,
    val autoOpenAmountModal: Boolean = false,
    /** Whether the account's balance changes too. */
    val createLoanTransaction: Boolean = false,
    val id: UUID = UUID.randomUUID()
)

@Stable
private class LoanForm(private val modal: LoanModalData) : LoanFields(
    amount = modal.loan?.amount ?: 0.0,
    account = modal.selectedAccount,
    note = modal.loan?.note,
    baseCurrency = modal.baseCurrency,
) {
    var type by mutableStateOf(modal.loan?.type ?: LoanType.LEND)
    var name by mutableStateOf(selectEndTextFieldValue(modal.loan?.name))
    var color by mutableStateOf(modal.loan?.color?.let { Color(it) } ?: Kissos)
    var icon by mutableStateOf(modal.loan?.icon)
    var changesBalance by mutableStateOf(modal.createLoanTransaction)

    val canSave: Boolean
        get() = name.text.isNotBlank() && amount > 0 && account != null

    val changesCurrency: Boolean
        get() = modal.loan != null && modal.selectedAccount != null &&
            currency != (modal.selectedAccount.currency ?: modal.baseCurrency)

    /** Whether saving would need an exchange rate that isn't here yet, for what was paid until now. */
    fun needsRate(missingRates: Set<String>): Boolean =
        changesCurrency && lacksRate(modal.selectedAccount?.currency ?: modal.baseCurrency, missingRates)

    fun save(
        loan: Loan?,
        dateTime: LocalDateTime,
        onCreate: (CreateLoanData) -> Unit,
        onEdit: (Loan, Boolean) -> Unit,
    ) {
        if (loan != null) {
            val changed = loan.copy(
                name = name.text.trim(),
                type = type,
                amount = amount,
                color = color.toArgb(),
                icon = icon,
                accountId = account?.id,
                note = noteOrNull,
                dateTime = dateTime,
            )
            onEdit(changed, changesBalance)
        } else {
            onCreate(
                CreateLoanData(
                    name = name.text.trim(),
                    type = type,
                    amount = amount,
                    color = color,
                    icon = icon,
                    account = account,
                    createLoanTransaction = changesBalance,
                    note = noteOrNull,
                    dateTime = dateTime,
                )
            )
        }
    }
}

/** The page of a new loan, or of one that changes. It covers what's under it. */
@Suppress("LongParameterList")
@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun BoxWithConstraintsScope.LoanModal(
    modal: LoanModalData?,
    dateTime: Instant,
    onSetDate: () -> Unit,
    onSetTime: () -> Unit,
    onCreateLoan: (CreateLoanData) -> Unit,
    onEditLoan: (Loan, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accounts: List<Account> = emptyList(),
    onCreateAccount: (CreateAccountData) -> Unit = {},
    onPerformCalculations: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
    missingRates: ImmutableSet<String> = persistentSetOf(),
    onFindRates: () -> Unit = {},
    dismiss: () -> Unit,
) {
    AddModalBackHandling(modalId = modal?.id, visible = modal != null, action = dismiss)
    if (modal != null) {
        // The date changes the modal's data but not its id: what's typed stays
        val form = remember(modal.id) { LoanForm(modal) }
        var sheet by remember(modal.id) {
            mutableStateOf(LoanSheet.Amount.takeIf { modal.autoOpenAmountModal })
        }
        val view = LocalView.current
        val time = modal.loan?.dateTime ?: with(LocalTimeConverter.current) { dateTime.toLocalDateTime() }
        val close = {
            hideKeyboard(view)
            dismiss()
        }
        val save = {
            form.save(loan = modal.loan, dateTime = time, onCreate = onCreateLoan, onEdit = onEditLoan)
            close()
        }
        val open = { opened: LoanSheet? ->
            hideKeyboard(view)
            sheet = opened
        }
        FormPage(
            canSave = form.canSave && !form.needsRate(missingRates),
            onSave = { if (form.changesCurrency) open(LoanSheet.OtherCurrency) else save() },
            onClose = close,
            modifier = modifier,
            sheets = {
                LoanSheets(
                    sheet = sheet,
                    form = form,
                    accounts = accounts,
                    onOpen = open,
                    onCreateAccount = onCreateAccount,
                )
                ChooseIconModal(
                    visible = sheet == LoanSheet.Icon,
                    initialIcon = form.icon ?: "loan",
                    color = form.color,
                    id = remember(form.icon) { UUID.randomUUID() },
                    dismiss = { open(null) },
                ) {
                    form.icon = it
                }
                DeleteModal(
                    visible = sheet == LoanSheet.OtherCurrency,
                    title = stringResource(R.string.confirm_account_change),
                    description = stringResource(R.string.confirm_account_change_warning),
                    buttonText = stringResource(R.string.confirm),
                    iconStart = R.drawable.ic_agreed,
                    dismiss = {
                        form.restoreAccount(modal.selectedAccount)
                        open(null)
                    },
                ) {
                    onPerformCalculations()
                    save()
                }
            },
        ) {
            LoanFormFields(form = form, isNew = modal.loan == null, time = time, onOpen = open, onSetDate, onSetTime)
            if (form.needsRate(missingRates)) FormMissingRate(onRetry = onFindRates)
            if (modal.loan != null && onDelete != null) {
                FormDelete(
                    onClick = {
                        close()
                        onDelete()
                    }
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LoanFormFields(
    form: LoanForm,
    isNew: Boolean,
    time: LocalDateTime,
    onOpen: (LoanSheet) -> Unit,
    onSetDate: () -> Unit,
    onSetTime: () -> Unit,
) {
    val lent = form.type == LoanType.LEND
    Column {
        PageTitle(stringResource(if (isNew) R.string.new_loan else R.string.change))
        TileGrid(columns = 2, tiles = listOf(LoanType.LEND, LoanType.BORROW)) { type, tile ->
            val isLend = type == LoanType.LEND
            FormTile(
                icon = null,
                defaultIcon = if (isLend) R.drawable.ic_expense else R.drawable.ic_income,
                label = stringResource(if (isLend) R.string.loan_lent else R.string.loan_borrowed),
                isSelected = form.type == type,
                onClick = { form.type = type },
                modifier = tile.testTag("loan_type_${type.name}"),
            )
        }
        BigAmount(
            amount = form.amount,
            currency = form.currency,
            onClick = { onOpen(LoanSheet.Amount) },
            modifier = Modifier.padding(vertical = 8.dp),
        )
        MenuSection(stringResource(if (lent) R.string.loan_to_whom else R.string.loan_from_whom), spaceAbove = 4.dp)
        FormName(
            name = form.name,
            focusFirst = false,
            onType = { form.name = it },
            modifier = Modifier.testTag("loan_name_field"),
        )
        FormAccountRow(account = form.account, moneyLeaves = lent, onClick = { onOpen(LoanSheet.Account) })
        FormDateRow(dateTime = time, onDate = onSetDate, onTime = onSetTime)
        FormNoteRow(note = form.note, onClick = { onOpen(LoanSheet.Note) })
        FormBalanceSwitch(
            account = form.account,
            moneyLeaves = lent,
            checked = form.changesBalance,
            onCheckedChange = { form.changesBalance = it },
        )
        MenuSection(stringResource(R.string.color), spaceAbove = 16.dp)
        ColorRow(
            selectedColor = form.color,
            onColorSelected = { form.color = it },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        DetailRow(
            icon = R.drawable.ic_custom_loan_s,
            label = stringResource(R.string.icon),
            value = stringResource(R.string.change),
            onClick = { onOpen(LoanSheet.Icon) },
            iconContent = {
                ItemIconSDefaultIcon(
                    iconName = form.icon,
                    defaultIcon = R.drawable.ic_custom_loan_s,
                    tint = UI.colors.pureInverse,
                )
            },
        )
    }
}

/** For screenshot tests. */
@Suppress("MagicNumber")
@Composable
fun LoanModalUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        LoanModal(
            modal = LoanModalData(
                loan = Loan(
                    name = "Nick",
                    amount = 100.0,
                    type = LoanType.LEND,
                    color = Kissos.toArgb(),
                    dateTime = LocalDateTime.of(2025, 1, 1, 18, 42),
                ),
                baseCurrency = "EUR",
                selectedAccount = Account(name = "Bank", color = Kissos.toArgb()),
                createLoanTransaction = true,
            ),
            dateTime = Instant.EPOCH,
            onSetDate = {},
            onSetTime = {},
            onCreateLoan = {},
            onEditLoan = { _, _ -> },
            onDelete = {},
            dismiss = {},
        )
    }
}
