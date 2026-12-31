package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.api.LocalTimeFormatter
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.getDefaultFIATCurrency
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.ui.theme.components.AccountDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.Banner
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.dateText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AboveSheets
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDateTime
import java.util.UUID

private const val DeleteAlpha = 0.1f

/** A page over the one that opened it, with one button that saves it. */
@Suppress("LongParameterList")
@Composable
internal fun FormPage(
    canSave: Boolean,
    onSave: () -> Unit,
    onClose: () -> Unit,
    sheets: @Composable BoxWithConstraintsScope.() -> Unit,
    modifier: Modifier = Modifier,
    fields: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .zIndex(AboveSheets)
            .fillMaxSize()
            .background(UI.colors.pure)
            .consumeClicks(rememberInteractionSource())
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            KissosToolbar(onBack = onClose, paddingBottom = 8.dp)
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), content = fields)
            MainButton(
                text = stringResource(R.string.save),
                enabled = canSave,
                onClick = onSave,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .testTag("save_form"),
            )
        }
        sheets()
    }
}

@Composable
internal fun FormAccountRow(account: Account?, moneyLeaves: Boolean, onClick: () -> Unit) {
    DetailRow(
        icon = R.drawable.ic_vue_money_wallet,
        label = stringResource(if (moneyLeaves) R.string.from else R.string.to),
        value = account?.name,
        empty = stringResource(R.string.pick_an_account),
        onClick = onClick,
        modifier = Modifier.testTag("form_account"),
    )
}

/** Two currencies need a rate between them before anything is saved. */
@Composable
fun FormMissingRate(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    // Maybe there's internet by now
    LaunchedEffect(Unit) { onRetry() }
    Column(modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("form_missing_rate")) {
        Banner(
            icon = R.drawable.ic_vue_money_coins,
            title = stringResource(R.string.rate_missing),
            text = stringResource(R.string.rate_missing_hint),
            color = UI.colors.orange,
        )
        ActionButton(
            icon = R.drawable.ic_refresh,
            text = stringResource(R.string.try_again),
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

@Composable
internal fun FormDateRow(dateTime: LocalDateTime, onDate: () -> Unit, onTime: () -> Unit) {
    DetailRow(
        icon = R.drawable.ic_vue_main_calendar,
        label = stringResource(R.string.transaction_when),
        value = dateText(dateTime.toLocalDate()),
        onClick = onDate,
        end = {
            IconChip(
                icon = R.drawable.ic_vue_main_clock,
                text = with(LocalTimeFormatter.current) { dateTime.toLocalTime().format() },
                onClick = onTime,
            )
        },
    )
}

@Composable
internal fun FormNoteRow(note: String, onClick: () -> Unit) {
    DetailRow(
        icon = R.drawable.ic_vue_edu_note,
        label = stringResource(R.string.note),
        value = note,
        empty = stringResource(R.string.add_a_note),
        onClick = onClick,
        modifier = Modifier.testTag("form_note"),
    )
}

/** Whether a transaction is added too, so that the account's balance changes. */
@Composable
internal fun FormBalanceSwitch(
    account: Account?,
    moneyLeaves: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    MenuSwitchRow(
        icon = R.drawable.ic_vue_money_transfer,
        title = stringResource(R.string.loan_change_balance),
        description = account?.let {
            stringResource(if (moneyLeaves) R.string.loan_money_out else R.string.loan_money_in, it.name)
        },
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag("form_balance"),
    )
}

@Composable
internal fun FormDelete(onClick: () -> Unit) {
    ActionButton(
        icon = R.drawable.ic_vue_main_trash,
        text = stringResource(R.string.delete),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("delete_form"),
        color = UI.colors.red,
        background = UI.colors.red.copy(alpha = DeleteAlpha),
    )
}

internal enum class LoanSheet { Amount, Account, NewAccount, Note, Icon, OtherCurrency, Delete }

/** What both loan forms ask for on top of their page. */
@Suppress("LongParameterList")
@Composable
internal fun BoxWithConstraintsScope.LoanSheets(
    sheet: LoanSheet?,
    form: LoanFields,
    accounts: List<Account>,
    onOpen: (LoanSheet?) -> Unit,
    onCreateAccount: (CreateAccountData) -> Unit,
) {
    AmountModal(
        // A new one each time, so that it starts from the amount shown
        id = remember(form.amount, sheet == LoanSheet.Amount) { UUID.randomUUID() },
        visible = sheet == LoanSheet.Amount,
        currency = form.currency,
        initialAmount = form.amount,
        dismiss = { onOpen(null) },
    ) {
        form.typeAmount(it)
    }
    if (sheet == LoanSheet.Account) {
        AccountDialog(
            title = stringResource(R.string.which_account),
            accounts = accounts.toImmutableList(),
            selected = form.account,
            onDismiss = { onOpen(null) },
            onAdd = { onOpen(LoanSheet.NewAccount) },
            onPick = {
                form.pick(it)
                onOpen(null)
            },
        )
    }
    if (sheet == LoanSheet.Note) {
        TextDialog(
            title = stringResource(R.string.note_question),
            text = form.note,
            singleLine = false,
            onDismiss = { onOpen(null) },
            onDone = {
                form.note = it
                onOpen(null)
            },
        )
    }
    AccountModal(
        modal = remember(sheet == LoanSheet.NewAccount) {
            AccountModalData(account = null, baseCurrency = form.currency, balance = 0.0)
        }.takeIf { sheet == LoanSheet.NewAccount },
        onCreateAccount = onCreateAccount,
        onEditAccount = { _, _ -> },
        dismiss = { onOpen(LoanSheet.Account) },
    )
}

/** What a loan and its payments have in common. */
@Stable
internal open class LoanFields(amount: Double, account: Account?, note: String?, private val baseCurrency: String) {
    var amount by mutableDoubleStateOf(amount)
        protected set
    var account by mutableStateOf(account)
        private set
    var note by mutableStateOf(note.orEmpty())
    var currency by mutableStateOf(baseCurrency)
        private set

    val noteOrNull: String?
        get() = note.trim().ifEmpty { null }

    protected fun lacksRate(other: String, missingRates: Set<String>): Boolean =
        currency != other && (currency in missingRates || other in missingRates)

    open fun typeAmount(typed: Double) {
        amount = typed
    }

    open fun pick(picked: Account) {
        account = picked
        currency = picked.currency ?: getDefaultFIATCurrency().currencyCode
    }

    /** When the change of currency isn't wanted after all. */
    open fun restoreAccount(before: Account?) {
        account = before
        currency = baseCurrency
    }
}
