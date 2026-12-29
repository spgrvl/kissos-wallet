package com.spgrvl.kissos.loans.loan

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.LoanType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.datamodel.Loan
import com.spgrvl.kissos.legacy.utils.getDefaultFIATCurrency
import com.spgrvl.kissos.loans.loan.data.DisplayLoan
import com.spgrvl.kissos.navigation.LoanDetailsScreen
import com.spgrvl.kissos.navigation.LoansScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.components.ButtonsRow
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.PartBar
import com.spgrvl.kissos.wallet.ui.theme.components.ReorderModalSingleType
import com.spgrvl.kissos.wallet.ui.theme.components.part
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanModal
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant

private const val GreenAlpha = 0.18f

@Composable
fun BoxWithConstraintsScope.LoansScreen(screen: LoansScreen) {
    val viewModel: LoanViewModel = viewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(state: LoanScreenState, onEvent: (LoanScreenEvent) -> Unit) {
    val nav = navigation()
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(
            modifier = Modifier.weight(1f).testTag("loans"),
            state = if (state.pendingLoans.isEmpty()) {
                rememberLazyListState()
            } else {
                rememberScrollPositionListState(key = "loans_lazy_column")
            },
        ) {
            loans(state = state, onEvent = onEvent)
        }
        MainButton(
            text = stringResource(R.string.new_loan),
            onClick = { onEvent(LoanScreenEvent.OnAddLoan) },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("new_loan"),
        )
    }

    ReorderModalSingleType(
        visible = state.reorderModalVisible,
        initialItems = if (state.paidOffLoanVisibility) {
            state.pendingLoans + state.completedLoans
        } else {
            state.pendingLoans
        },
        dismiss = { onEvent(LoanScreenEvent.OnReOrderModalShow(show = false)) },
        onReordered = { onEvent(LoanScreenEvent.OnReordered(reorderedList = it)) },
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.loan.name,
            style = UI.typo.b1.style(fontWeight = FontWeight.Bold)
        )
    }
    LoanModal(
        modal = state.loanModalData,
        accounts = state.accounts,
        dateTime = state.dateTime,
        onCreateAccount = { onEvent(LoanScreenEvent.OnCreateAccount(accountData = it)) },
        onCreateLoan = { onEvent(LoanScreenEvent.OnLoanCreate(createLoanData = it)) },
        onEditLoan = { _, _ -> },
        onSetDate = { onEvent(LoanScreenEvent.OnChangeDate) },
        onSetTime = { onEvent(LoanScreenEvent.OnChangeTime) },
        dismiss = { onEvent(LoanScreenEvent.OnLoanModalDismiss) },
    )
}

private fun LazyListScope.loans(state: LoanScreenState, onEvent: (LoanScreenEvent) -> Unit) {
    val (lent, borrowed) = state.pendingLoans.partition { it.loan.type == LoanType.LEND }
    item { PageTitle(stringResource(R.string.more_loans)) }
    if (state.pendingLoans.isEmpty() && state.completedLoans.isEmpty()) {
        item { PageText(stringResource(R.string.no_loans_description)) }
    } else {
        item { Totals(state) }
    }
    if (state.pendingLoans.size > 1) {
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                IconChip(
                    icon = R.drawable.ic_reorder,
                    text = stringResource(R.string.reorder),
                    onClick = { onEvent(LoanScreenEvent.OnReOrderModalShow(show = true)) },
                    modifier = Modifier.testTag("reorder_button"),
                )
            }
        }
    }
    group(R.string.loans_owed_to_you, lent)
    group(R.string.loans_you_owe, borrowed)
    if (state.completedLoans.isNotEmpty()) {
        item {
            PaidOffRow(
                count = state.completedLoans.size,
                isOpen = state.paidOffLoanVisibility,
                onClick = { onEvent(LoanScreenEvent.OnTogglePaidOffLoanVisibility) },
            )
        }
        if (state.paidOffLoanVisibility) {
            items(items = state.completedLoans, key = { it.loan.id.toString() }) { LoanRow(it) }
        }
    }
}

private fun LazyListScope.group(@StringRes title: Int, loans: List<DisplayLoan>) {
    if (loans.isEmpty()) return
    item {
        Row(Modifier.fillMaxWidth()) {
            MenuSection(stringResource(title), Modifier.weight(1f).alignByBaseline(), spaceAbove = 16.dp)
            if (LocalDensity.current.fontScale < LargeText) {
                MenuSection(stringResource(R.string.loans_left), Modifier.alignByBaseline(), spaceAbove = 16.dp)
            }
        }
    }
    items(items = loans, key = { it.loan.id.toString() }) { LoanRow(it) }
}

/** What others owe and what's owed, side by side, or one under the other when the text is large. */
@Composable
private fun Totals(state: LoanScreenState) {
    ButtonsRow { part ->
        Total(
            label = stringResource(R.string.loans_owed_to_you),
            amount = money(state.totalOwedAmount, state.totalsCurrency),
            background = UI.colors.green.copy(alpha = GreenAlpha),
            modifier = part.testTag("loans_owed_to_you"),
        )
        Total(
            label = stringResource(R.string.loans_you_owe),
            amount = money(state.totalOweAmount, state.totalsCurrency),
            background = UI.colors.medium,
            modifier = part.testTag("loans_you_owe"),
        )
    }
}

@Composable
private fun Total(label: String, amount: String, background: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(background, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text = label, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
        Text(text = amount, style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanRow(item: DisplayLoan) {
    val nav = navigation()
    val loan = item.loan
    val currency = item.currencyCode ?: getDefaultFIATCurrency().currencyCode
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { nav.navigateTo(LoanDetailsScreen(loanId = loan.id)) }
            .testTag("loan_item")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val background = loan.color.toComposeColor()
            Box(
                modifier = Modifier.size(44.dp).background(background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = loan.icon,
                    defaultIcon = R.drawable.ic_custom_loan_s,
                    tint = cardTextColor(background),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        modifier = Modifier.padding(end = 12.dp),
                        text = loan.name,
                        style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (item.left > 0) {
                            money(item.left, currency)
                        } else {
                            stringResource(R.string.loan_paid_off)
                        },
                        style = UI.typo.nB2.style(fontWeight = FontWeight.ExtraBold)
                    )
                }
                Text(
                    text = paidText(loan.type, item.amountPaid, item.loanTotalAmount, currency),
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
                PartBar(
                    part = part(item.amountPaid, item.loanTotalAmount),
                    color = UI.colors.primary,
                    track = UI.colors.medium,
                )
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Composable
private fun PaidOffRow(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .testTag("loans_paid_off")
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.loans_paid_off, count.toString()),
            style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
        )
        Icon(
            modifier = Modifier.rotate(if (isOpen) OpenArrow else 0f),
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = UI.colors.primary,
        )
    }
}

private const val OpenArrow = 90f

private fun previewLoan(name: String, type: LoanType, amount: Double, paid: Double): DisplayLoan = DisplayLoan(
    loan = Loan(name = name, amount = amount, type = type, color = Kissos.toArgb()),
    loanTotalAmount = amount,
    amountPaid = paid,
    currencyCode = "EUR",
    percentPaid = paid / amount,
)

/** For screenshot testing */
@Composable
fun LoanScreenUiTest(isDark: Boolean) {
    KissosWalletPreview(if (isDark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = LoanScreenState(
                baseCurrency = "EUR",
                pendingLoans = persistentListOf(
                    previewLoan("Nick", LoanType.LEND, amount = 100.0, paid = 40.0),
                    previewLoan("Mary", LoanType.LEND, amount = 100.0, paid = 0.0),
                    previewLoan("George", LoanType.BORROW, amount = 400.0, paid = 150.0),
                ),
                completedLoans = persistentListOf(
                    previewLoan("Helen", LoanType.BORROW, amount = 50.0, paid = 50.0),
                ),
                accounts = persistentListOf(),
                totalOweAmount = 250.0,
                totalOwedAmount = 160.0,
                totalsCurrency = "EUR",
                loanModalData = null,
                reorderModalVisible = false,
                selectedAccount = null,
                paidOffLoanVisibility = true,
                dateTime = Instant.EPOCH,
            ),
            onEvent = {},
        )
    }
}
