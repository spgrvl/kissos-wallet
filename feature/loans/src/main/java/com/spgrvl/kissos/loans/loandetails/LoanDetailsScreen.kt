package com.spgrvl.kissos.loans.loandetails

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.LoanRecordType
import com.spgrvl.kissos.data.model.LoanType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.Loan
import com.spgrvl.kissos.legacy.datamodel.LoanRecord
import com.spgrvl.kissos.loans.loan.data.DisplayLoanRecord
import com.spgrvl.kissos.loans.loan.money
import com.spgrvl.kissos.loans.loan.paidText
import com.spgrvl.kissos.loans.loandetails.events.DeleteLoanModalEvent
import com.spgrvl.kissos.loans.loandetails.events.LoanDetailsScreenEvent
import com.spgrvl.kissos.loans.loandetails.events.LoanModalEvent
import com.spgrvl.kissos.loans.loandetails.events.LoanRecordModalEvent
import com.spgrvl.kissos.navigation.LoanDetailsScreen
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.KissosDark
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.PartBar
import com.spgrvl.kissos.wallet.ui.theme.components.dateText
import com.spgrvl.kissos.wallet.ui.theme.components.dayText
import com.spgrvl.kissos.wallet.ui.theme.components.part
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.DeleteModal
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanModal
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanRecordModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ProgressModal
import com.spgrvl.kissos.wallet.ui.theme.modal.loanRecordTitle
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import java.time.Instant
import java.time.LocalDateTime

private const val TrackAlpha = 0.3f

@Composable
fun BoxWithConstraintsScope.LoanDetailsScreen(screen: LoanDetailsScreen) {
    val viewModel: LoanDetailsViewModel = viewModel()
    viewModel.screen = screen
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(state: LoanDetailsScreenState, onEvent: (LoanDetailsScreenEvent) -> Unit) {
    val nav = navigation()
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        val loan = state.loan ?: return@Column
        LazyColumn(Modifier.weight(1f).testTag("loan_details")) {
            item { PageTitle(loan.name, Modifier.testTag("loan_name")) }
            item {
                LeftCard(loan = loan, state = state, onClick = { onEvent(LoanDetailsScreenEvent.OnAmountClick) })
            }
            item { Tools(loan = loan, state = state, onEvent = onEvent) }
            loan.note?.takeIf { it.isNotBlank() }?.let { item { PageText(it) } }
            item { MenuSection(stringResource(R.string.loan_transactions), spaceAbove = 8.dp) }
            items(items = state.displayLoanRecords, key = { it.loanRecord.id.toString() }) { record ->
                RecordRow(
                    record = record,
                    type = loan.type,
                    onClick = { onEvent(LoanRecordModalEvent.OnClickLoanRecord(record)) },
                )
            }
            item { FirstRow(loan = loan, state = state, onClick = { onEvent(LoanDetailsScreenEvent.OnEditLoanClick) }) }
        }
        MainButton(
            text = loanRecordTitle(loan.type, LoanRecordType.DECREASE),
            onClick = { onEvent(LoanDetailsScreenEvent.OnAddRecord(LoanRecordType.DECREASE)) },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("loan_paid_back"),
        )
    }
    Forms(state = state, onEvent = onEvent)
}

@Composable
private fun BoxWithConstraintsScope.Forms(
    state: LoanDetailsScreenState,
    onEvent: (LoanDetailsScreenEvent) -> Unit,
) {
    LoanModal(
        modal = state.loanModalData,
        accounts = state.accounts,
        dateTime = state.dateTime,
        onCreateLoan = {},
        onEditLoan = { loan, changesBalance -> onEvent(LoanModalEvent.OnEditLoanModal(loan, changesBalance)) },
        onCreateAccount = { onEvent(LoanDetailsScreenEvent.OnCreateAccount(it)) },
        onPerformCalculations = { onEvent(LoanModalEvent.PerformCalculation) },
        onSetDate = { onEvent(LoanModalEvent.OnChangeDate) },
        onSetTime = { onEvent(LoanModalEvent.OnChangeTime) },
        onDelete = { onEvent(DeleteLoanModalEvent.OnDismissDeleteLoan(isDeleteModalVisible = true)) },
        missingRates = state.missingRates,
        onFindRates = { onEvent(LoanDetailsScreenEvent.OnFindRates) },
        dismiss = { onEvent(LoanModalEvent.OnDismissLoanModal) },
    )
    LoanRecordModal(
        modal = state.loanRecordModalData,
        accounts = state.accounts,
        dateTime = state.dateTime,
        onCreate = { onEvent(LoanRecordModalEvent.OnCreateLoanRecord(it)) },
        onEdit = { onEvent(LoanRecordModalEvent.OnEditLoanRecord(it)) },
        onDelete = { onEvent(LoanRecordModalEvent.OnDeleteLoanRecord(it)) },
        onCreateAccount = { onEvent(LoanDetailsScreenEvent.OnCreateAccount(it)) },
        onSetDate = { onEvent(LoanRecordModalEvent.OnChangeDate) },
        onSetTime = { onEvent(LoanRecordModalEvent.OnChangeTime) },
        missingRates = state.missingRates,
        rates = state.rates,
        onFindRates = { onEvent(LoanDetailsScreenEvent.OnFindRates) },
        dismiss = { onEvent(LoanRecordModalEvent.OnDismissLoanRecord) },
    )
    DeleteModal(
        visible = state.isDeleteModalVisible,
        title = stringResource(R.string.delete_loan),
        description = stringResource(R.string.loan_confirm_deletion_description),
        yes = stringResource(R.string.delete_them),
        no = stringResource(R.string.keep_them),
        dismiss = { onEvent(DeleteLoanModalEvent.OnDismissDeleteLoan(isDeleteModalVisible = false)) },
    ) {
        onEvent(DeleteLoanModalEvent.OnDeleteLoan)
    }
    ProgressModal(
        description = stringResource(R.string.wait_loans),
        visible = state.waitModalVisible,
    )
}

@Composable
private fun LeftCard(loan: Loan, state: LoanDetailsScreenState, onClick: () -> Unit) {
    val background = loan.color.toComposeColor()
    val color = cardTextColor(background)
    val left = (state.loanTotalAmount - state.amountPaid).coerceAtLeast(0.0)
    val line = @Composable { text: String, tag: String ->
        Text(
            modifier = Modifier.testTag(tag),
            text = text,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
    val title = when {
        left <= 0 -> R.string.loan_paid_off
        loan.type == LoanType.LEND -> R.string.loan_owes_you_still
        else -> R.string.loan_you_owe_still
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .clickable(onClickLabel = stringResource(R.string.change_amount), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        line(stringResource(title), "loan_state")
        Text(
            modifier = Modifier.testTag("left_to_pay"),
            text = money(left, state.baseCurrency),
            style = UI.typo.nH2.style(color = color, fontWeight = FontWeight.ExtraBold)
        )
        PartBar(
            part = part(state.amountPaid, state.loanTotalAmount),
            color = color,
            track = color.copy(alpha = TrackAlpha),
            modifier = Modifier.padding(vertical = 8.dp),
        )
        line(paidText(loan.type, state.amountPaid, state.loanTotalAmount, state.baseCurrency), "amount_paid")
        if (state.loanAmountPaid > 0) {
            line(
                stringResource(R.string.loan_interest_total, money(state.loanAmountPaid, state.baseCurrency)),
                "interest_paid",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tools(loan: Loan, state: LoanDetailsScreenState, onEvent: (LoanDetailsScreenEvent) -> Unit) {
    val nav = navigation()
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconChip(
            icon = R.drawable.ic_vue_messages_edit,
            text = stringResource(R.string.change),
            onClick = { onEvent(LoanDetailsScreenEvent.OnEditLoanClick) },
            modifier = Modifier.testTag("edit_loan"),
        )
        IconChip(
            icon = R.drawable.ic_plus,
            text = loanRecordTitle(loan.type, LoanRecordType.INCREASE),
            onClick = { onEvent(LoanDetailsScreenEvent.OnAddRecord(LoanRecordType.INCREASE)) },
            modifier = Modifier.testTag("loan_more"),
        )
        state.selectedLoanAccount?.let { account ->
            IconChip(
                icon = R.drawable.ic_vue_money_wallet,
                text = account.name,
                onClick = { nav.navigateTo(TransactionsScreen(accountId = account.id, categoryId = null)) },
            )
        }
    }
}

/** Money that was returned, or added to the loan. */
@Composable
private fun RecordRow(record: DisplayLoanRecord, type: LoanType, onClick: () -> Unit) {
    val item = record.loanRecord
    val returned = item.loanRecordType == LoanRecordType.DECREASE
    val lent = type == LoanType.LEND
    val currency = record.loanRecordCurrencyCode
    val converted = item.convertedAmount
        ?.takeIf { currency != record.loanCurrencyCode }
        ?.let { stringResource(R.string.about_amount, money(it, record.loanCurrencyCode)) }
    MoneyRow(
        title = stringResource(
            when {
                returned && lent -> R.string.loan_row_they_paid
                returned -> R.string.loan_row_you_paid
                lent -> R.string.loan_row_lent
                else -> R.string.loan_row_borrowed
            }
        ),
        details = listOfNotNull(
            dayText(item.dateTime),
            record.account?.name,
            stringResource(R.string.interest).takeIf { item.interest },
            converted,
        ),
        note = item.note,
        amount = money(item.amount, currency),
        // Money comes in when it's returned to you or when you borrow
        comesIn = returned == lent,
        onClick = onClick,
    )
}

/** How the loan started. */
@Composable
private fun FirstRow(loan: Loan, state: LoanDetailsScreenState, onClick: () -> Unit) {
    val lent = loan.type == LoanType.LEND
    MoneyRow(
        title = stringResource(if (lent) R.string.loan_row_lent else R.string.loan_row_borrowed),
        details = listOfNotNull(loan.dateTime?.let { dateText(it.toLocalDate()) }, state.selectedLoanAccount?.name),
        note = null,
        amount = money(loan.amount, state.baseCurrency),
        comesIn = !lent,
        onClick = onClick,
    )
}

@Suppress("LongParameterList")
@Composable
private fun MoneyRow(
    title: String,
    details: List<String>,
    note: String?,
    amount: String,
    comesIn: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).testTag("loan_record_item")) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (comesIn) R.drawable.ic_income else R.drawable.ic_expense),
                    contentDescription = null,
                    tint = UI.colors.pureInverse,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(text = title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = (details + listOfNotNull(note?.takeIf { it.isNotBlank() })).joinToString(),
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
            }
            Text(
                text = if (comesIn) "+$amount" else amount,
                style = UI.typo.nB2.style(
                    color = if (comesIn) UI.colors.green else UI.colors.pureInverse,
                    fontWeight = FontWeight.ExtraBold,
                )
            )
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Suppress("MagicNumber")
private fun previewState(): LoanDetailsScreenState {
    val account = Account(name = "Bank", color = Kissos.toArgb())
    val loan = Loan(
        name = "Nick",
        amount = 100.0,
        type = LoanType.LEND,
        color = KissosDark.toArgb(),
        dateTime = LocalDateTime.of(2025, 1, 1, 12, 0),
    )
    val record = LoanRecord(
        loanId = loan.id,
        amount = 40.0,
        dateTime = Instant.EPOCH,
        loanRecordType = LoanRecordType.DECREASE,
    )
    return LoanDetailsScreenState(
        baseCurrency = "EUR",
        loan = loan,
        displayLoanRecords = persistentListOf(DisplayLoanRecord(record, account, "EUR", "EUR")),
        loanTotalAmount = 100.0,
        amountPaid = 40.0,
        loanAmountPaid = 0.0,
        accounts = persistentListOf(),
        selectedLoanAccount = account,
        createLoanTransaction = false,
        loanModalData = null,
        loanRecordModalData = null,
        waitModalVisible = false,
        isDeleteModalVisible = false,
        dateTime = Instant.EPOCH,
        missingRates = persistentSetOf(),
        rates = persistentMapOf(),
    )
}

/** For screenshot testing */
@Composable
fun LoanDetailsUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(state = previewState(), onEvent = {})
    }
}
