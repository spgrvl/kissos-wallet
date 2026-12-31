package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.LoanRecordType
import com.spgrvl.kissos.data.model.LoanType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.LoanRecord
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateLoanRecordData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.EditLoanRecordData
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.components.BigAmount
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormTile
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

@Suppress("DataClassDefaultValues")
@Deprecated("Old design system. Use `:ivy-design` and Material3")
data class LoanRecordModalData(
    val loanRecord: LoanRecord?,
    val baseCurrency: String,
    val loanAccountCurrencyCode: String? = null,
    val selectedAccount: Account? = null,
    /** Whether the account's balance changes too. */
    val createLoanRecordTransaction: Boolean = false,
    val isLoanInterest: Boolean = false,
    val loanType: LoanType = LoanType.LEND,
    /** What a new one is; one that's there knows its own. */
    val newRecordType: LoanRecordType = LoanRecordType.DECREASE,
    val id: UUID = UUID.randomUUID(),
)

@Stable
private class RecordForm(private val modal: LoanRecordModalData) : LoanFields(
    amount = modal.loanRecord?.amount ?: 0.0,
    account = modal.selectedAccount,
    note = modal.loanRecord?.note,
    baseCurrency = modal.baseCurrency,
) {
    private val loanCurrency = modal.loanAccountCurrencyCode

    private var typed = TypedAmount(amount, modal.baseCurrency)

    /** How much one of the main currency is in each of the others that are known. */
    private var rates: Map<String, Double> = emptyMap()

    var type by mutableStateOf(modal.loanRecord?.loanRecordType ?: modal.newRecordType)
        private set
    var changesBalance by mutableStateOf(modal.createLoanRecordTransaction)
    var isInterest by mutableStateOf(modal.isLoanInterest)
    var recalculates by mutableStateOf(false)
    var canRecalculate by mutableStateOf(loanCurrency != null && loanCurrency != modal.baseCurrency)
        private set

    val canSave: Boolean
        get() = amount > 0 && account != null

    val changesCurrency: Boolean
        get() = modal.loanRecord != null && modal.selectedAccount != null &&
            modal.baseCurrency != currency && currency != loanCurrency

    /** Whether saving would need an exchange rate that isn't here yet. */
    fun needsRate(missingRates: Set<String>): Boolean {
        val keepsRate = modal.loanRecord?.convertedAmount != null && currency == modal.baseCurrency && !recalculates
        return !keepsRate && lacksRate(loanCurrency ?: modal.baseCurrency, missingRates)
    }

    /** Money that's lent leaves the account, and comes back when it's returned. The opposite when it's borrowed. */
    val moneyLeaves: Boolean
        get() = (modal.loanType == LoanType.LEND) == (type == LoanRecordType.INCREASE)

    fun pick(picked: LoanRecordType) {
        if (picked == LoanRecordType.INCREASE) isInterest = false
        type = picked
    }

    override fun typeAmount(typed: Double) {
        super.typeAmount(typed)
        this.typed = TypedAmount(typed, currency)
    }

    fun use(rates: Map<String, Double>) {
        this.rates = rates
        followCurrency()
    }

    /** The same money in the currency of the account, once there's a rate for it. */
    private fun followCurrency() {
        typed.inCurrency(currency, rates)?.let { amount = it }
    }

    override fun restoreAccount(before: Account?) {
        super.restoreAccount(before)
        followCurrency()
    }

    override fun pick(picked: Account) {
        val hadAccount = account != null
        super.pick(picked)
        followCurrency()
        canRecalculate = modal.loanRecord?.convertedAmount != null && hadAccount && currency == modal.baseCurrency
        // Another currency always needs the amount again
        recalculates = !canRecalculate
    }

    fun save(time: Instant, onCreate: (CreateLoanRecordData) -> Unit, onEdit: (EditLoanRecordData) -> Unit) {
        val record = modal.loanRecord
        if (record != null) {
            onEdit(
                EditLoanRecordData(
                    newLoanRecord = record.copy(
                        note = noteOrNull,
                        amount = amount,
                        dateTime = time,
                        interest = isInterest,
                        accountId = account?.id,
                        loanRecordType = type,
                    ),
                    originalLoanRecord = record,
                    createLoanRecordTransaction = changesBalance,
                    reCalculateLoanAmount = recalculates,
                )
            )
        } else {
            onCreate(
                CreateLoanRecordData(
                    note = noteOrNull,
                    amount = amount,
                    dateTime = time,
                    interest = isInterest,
                    account = account,
                    createLoanRecordTransaction = changesBalance,
                    loanRecordType = type,
                )
            )
        }
    }
}

/** What the button that adds a payment to a loan, or more to the loan, says. */
@Composable
fun loanRecordTitle(loanType: LoanType, recordType: LoanRecordType): String {
    val lent = loanType == LoanType.LEND
    return stringResource(
        when (recordType) {
            LoanRecordType.DECREASE -> if (lent) R.string.loan_they_paid else R.string.loan_i_paid
            LoanRecordType.INCREASE -> if (lent) R.string.loan_lent_more else R.string.loan_borrowed_more
        }
    )
}

/** The page of money that was returned, or added to a loan. It covers what's under it. */
@Suppress("LongParameterList")
@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun BoxWithConstraintsScope.LoanRecordModal(
    modal: LoanRecordModalData?,
    dateTime: Instant,
    onSetDate: () -> Unit,
    onSetTime: () -> Unit,
    onCreate: (CreateLoanRecordData) -> Unit,
    onEdit: (EditLoanRecordData) -> Unit,
    onDelete: (LoanRecord) -> Unit,
    modifier: Modifier = Modifier,
    accounts: List<Account> = emptyList(),
    onCreateAccount: (CreateAccountData) -> Unit = {},
    missingRates: ImmutableSet<String> = persistentSetOf(),
    rates: ImmutableMap<String, Double> = persistentMapOf(),
    onFindRates: () -> Unit = {},
    dismiss: () -> Unit,
) {
    AddModalBackHandling(modalId = modal?.id, visible = modal != null, action = dismiss)
    if (modal != null) {
        // The date changes the modal's data but not its id: what's typed stays
        val form = remember(modal.id) { RecordForm(modal) }
        LaunchedEffect(form, rates) { form.use(rates) }
        var sheet by remember(modal.id) { mutableStateOf(LoanSheet.Amount.takeIf { modal.loanRecord == null }) }
        val view = LocalView.current
        val time = modal.loanRecord?.dateTime ?: dateTime
        val close = {
            hideKeyboard(view)
            dismiss()
        }
        val save = {
            form.save(time = time, onCreate = onCreate, onEdit = onEdit)
            close()
        }
        FormPage(
            canSave = form.canSave && !form.needsRate(missingRates),
            onSave = { if (form.changesCurrency) sheet = LoanSheet.OtherCurrency else save() },
            onClose = close,
            modifier = modifier,
            sheets = {
                LoanSheets(
                    sheet = sheet,
                    form = form,
                    accounts = accounts,
                    onOpen = { sheet = it },
                    onCreateAccount = onCreateAccount,
                )
                DeleteModal(
                    visible = sheet == LoanSheet.Delete,
                    title = stringResource(R.string.delete_loan_record),
                    description = stringResource(R.string.loan_record_delete),
                    yes = stringResource(R.string.delete_her),
                    no = stringResource(R.string.keep_her),
                    dismiss = { sheet = null },
                ) {
                    modal.loanRecord?.let(onDelete)
                    close()
                }
                QuestionModal(
                    visible = sheet == LoanSheet.OtherCurrency,
                    title = stringResource(R.string.change_account_question),
                    description = stringResource(R.string.change_account_hint),
                    yes = stringResource(R.string.change_account_yes),
                    no = stringResource(R.string.change_account_no),
                    dismiss = {
                        form.restoreAccount(modal.selectedAccount)
                        sheet = null
                    },
                    onYes = save,
                )
            },
        ) {
            RecordFields(
                form = form,
                modal = modal,
                time = with(LocalTimeConverter.current) { time.toLocalDateTime() },
                onOpen = { sheet = it },
                onSetDate = onSetDate,
                onSetTime = onSetTime,
                missingRate = { if (form.needsRate(missingRates)) FormMissingRate(onRetry = onFindRates) },
            )
            if (modal.loanRecord != null) FormDelete(onClick = { sheet = LoanSheet.Delete })
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun RecordFields(
    form: RecordForm,
    modal: LoanRecordModalData,
    time: LocalDateTime,
    onOpen: (LoanSheet) -> Unit,
    onSetDate: () -> Unit,
    onSetTime: () -> Unit,
    missingRate: @Composable () -> Unit,
) {
    val isNew = modal.loanRecord == null
    Column {
        PageTitle(if (isNew) loanRecordTitle(modal.loanType, form.type) else stringResource(R.string.change))
        if (!isNew) {
            TileGrid(columns = 2, tiles = listOf(LoanRecordType.DECREASE, LoanRecordType.INCREASE)) { type, tile ->
                FormTile(
                    icon = null,
                    defaultIcon = if (type == LoanRecordType.DECREASE) {
                        R.drawable.ic_donate_minus
                    } else {
                        R.drawable.ic_donate_plus
                    },
                    label = loanRecordTitle(modal.loanType, type),
                    isSelected = form.type == type,
                    onClick = { form.pick(type) },
                    modifier = tile,
                )
            }
        }
        BigAmount(
            amount = form.amount,
            currency = form.currency,
            onClick = { onOpen(LoanSheet.Amount) },
            modifier = Modifier.padding(vertical = 8.dp),
        )
        FormAccountRow(form.account, moneyLeaves = form.moneyLeaves, onClick = { onOpen(LoanSheet.Account) })
        missingRate()
        FormDateRow(dateTime = time, onDate = onSetDate, onTime = onSetTime)
        FormNoteRow(note = form.note, onClick = { onOpen(LoanSheet.Note) })
        FormBalanceSwitch(
            account = form.account,
            moneyLeaves = form.moneyLeaves,
            checked = form.changesBalance,
            onCheckedChange = { form.changesBalance = it },
        )
        if (form.type == LoanRecordType.DECREASE) {
            MenuSwitchRow(
                icon = R.drawable.ic_vue_money_percentage,
                title = stringResource(R.string.loan_is_interest),
                description = stringResource(R.string.loan_is_interest_description),
                checked = form.isInterest,
                onCheckedChange = { form.isInterest = it },
                modifier = Modifier.testTag("form_interest"),
            )
        }
        if (form.canRecalculate) {
            MenuSwitchRow(
                icon = R.drawable.ic_vue_money_coins,
                title = stringResource(R.string.recalculate_amount_with_today_exchange_rates),
                checked = form.recalculates,
                onCheckedChange = { form.recalculates = it },
            )
        }
    }
}

/** For screenshot tests. */
@Composable
fun LoanRecordModalUiTest(dark: Boolean, lacksRate: Boolean = false) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        LoanRecordModal(
            modal = LoanRecordModalData(
                loanRecord = LoanRecord(
                    loanId = UUID.randomUUID(),
                    amount = 25.0,
                    dateTime = Instant.EPOCH,
                    loanRecordType = LoanRecordType.DECREASE,
                ),
                baseCurrency = if (lacksRate) "JPY" else "EUR",
                loanAccountCurrencyCode = "EUR",
                selectedAccount = Account(name = "Bank", color = Kissos.toArgb()),
                createLoanRecordTransaction = true,
            ),
            dateTime = Instant.EPOCH,
            onSetDate = {},
            onSetTime = {},
            onCreate = {},
            onEdit = {},
            onDelete = {},
            missingRates = if (lacksRate) persistentSetOf("JPY") else persistentSetOf(),
            dismiss = {},
        )
    }
}
