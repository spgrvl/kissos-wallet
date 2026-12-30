package com.spgrvl.kissos.onboarding.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.onboarding.AccountChoice
import com.spgrvl.kissos.onboarding.components.SetupPage
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.KissosDark
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.UUID

private const val SelectedAlpha = 0.1f

/** Last setup step: which accounts to start with and, optionally, what's in them now. */
@Composable
fun BoxWithConstraintsScope.OnboardingAccounts(
    baseCurrency: String,
    accounts: ImmutableList<AccountChoice>,
    onToggle: (index: Int) -> Unit,
    onSetBalance: (index: Int, balance: Double) -> Unit,
    onAddAccount: (CreateAccountData) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var accountModalData: AccountModalData? by remember { mutableStateOf(null) }
    var balanceIndex: Int? by remember { mutableStateOf(null) }
    // A new one each time, so the amount starts from the account's balance
    var balanceModalId by remember { mutableStateOf(UUID.randomUUID()) }
    var balanceModalVisible by remember { mutableStateOf(false) }

    SetupPage(
        step = 3,
        title = stringResource(R.string.onboarding_accounts_title),
        description = stringResource(R.string.onboarding_accounts_hint),
        modifier = modifier,
        buttons = {
            MainButton(
                text = stringResource(R.string.finish),
                enabled = accounts.any(AccountChoice::selected),
                onClick = onFinish,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("setup_finish"),
            )
        },
    ) {
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            accounts.forEachIndexed { index, choice ->
                AccountCard(
                    choice = choice,
                    onToggle = { onToggle(index) },
                    onEditBalance = {
                        balanceIndex = index
                        balanceModalId = UUID.randomUUID()
                        balanceModalVisible = true
                    },
                )
            }
            ActionButton(
                icon = R.drawable.ic_plus,
                text = stringResource(R.string.onboarding_add_another),
                onClick = {
                    accountModalData = AccountModalData(account = null, baseCurrency = baseCurrency, balance = 0.0)
                },
                modifier = Modifier.fillMaxWidth().testTag("setup_add_account"),
            )
        }
        PageText(stringResource(R.string.onboarding_backup_hint), Modifier.padding(vertical = 20.dp))
    }

    balanceIndex?.let { index ->
        val account = accounts[index].data
        AmountModal(
            id = balanceModalId,
            visible = balanceModalVisible,
            currency = account.currency,
            initialAmount = account.balance,
            showPlusMinus = true,
            dismiss = { balanceModalVisible = false },
        ) {
            onSetBalance(index, it)
        }
    }

    AccountModal(
        modal = accountModalData,
        onCreateAccount = onAddAccount,
        onEditAccount = { _, _ -> },
        dismiss = { accountModalData = null }
    )
}

@Composable
private fun AccountCard(choice: AccountChoice, onToggle: () -> Unit, onEditBalance: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val color = UI.colors.primary
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (choice.selected) color.copy(alpha = SelectedAlpha) else UI.colors.pure)
            .border(2.dp, if (choice.selected) color else UI.colors.medium, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = choice.selected, role = Role.Checkbox, onValueChange = { onToggle() })
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (choice.selected) UI.colors.pure else UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = choice.data.icon,
                    defaultIcon = R.drawable.ic_custom_account_s,
                    tint = UI.colors.pureInverse,
                )
            }
            Text(
                modifier = Modifier.weight(1f),
                text = choice.data.name,
                style = UI.typo.nB1.style(fontWeight = FontWeight.Bold)
            )
            Checkbox(
                checked = choice.selected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = color),
            )
        }
        if (choice.selected) Balance(account = choice.data, onClick = onEditBalance)
    }
}

@Composable
private fun Balance(account: CreateAccountData, onClick: () -> Unit) {
    val isEmpty = account.balance == 0.0
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(UI.colors.pure)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.padding(end = 12.dp),
            text = stringResource(R.string.onboarding_account_balance),
            style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        )
        Text(
            text = if (isEmpty) {
                stringResource(R.string.onboarding_type_amount)
            } else {
                CurrencyDisplay.money(LocalContext.current, account.balance, account.currency)
            },
            style = UI.typo.nB2.style(
                color = if (isEmpty) UI.colors.primary else UI.colors.pureInverse,
                fontWeight = FontWeight.Bold,
            )
        )
    }
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        OnboardingAccounts(
            baseCurrency = "EUR",
            accounts = persistentListOf(
                AccountChoice(CreateAccountData("Cash", "EUR", Green, "cash", 0.0), selected = true),
                AccountChoice(CreateAccountData("Revolut", "EUR", KissosDark, "revolut", 0.0), selected = false),
            ),
            onToggle = {},
            onSetBalance = { _, _ -> },
            onAddAccount = {},
            onFinish = {},
        )
    }
}
