package com.spgrvl.kissos.onboarding.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.onboarding.AccountChoice
import com.spgrvl.kissos.onboarding.components.OnboardingTitle
import com.spgrvl.kissos.onboarding.components.OnboardingToolbar
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.ui.theme.GradientKissos
import com.spgrvl.kissos.wallet.ui.theme.Gray
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.KissosDark
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconMDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosIcon
import com.spgrvl.kissos.wallet.ui.theme.components.OnboardingButton
import com.spgrvl.kissos.wallet.ui.theme.dynamicContrast
import com.spgrvl.kissos.wallet.ui.theme.findContrastTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import com.spgrvl.kissos.wallet.ui.theme.wallet.AmountCurrencyB1Row
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.UUID

private const val LargeFontScale = 1.3f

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OnboardingToolbar(step = 2)
        // With large text the note would leave little room for the accounts, so it scrolls with them
        val noteInList = LocalDensity.current.fontScale > LargeFontScale
        AccountsList(
            modifier = Modifier.weight(1f),
            showNote = noteInList,
            accounts = accounts,
            onToggle = onToggle,
            onEditBalance = { index ->
                balanceIndex = index
                balanceModalId = UUID.randomUUID()
                balanceModalVisible = true
            },
            onAddAnother = {
                accountModalData = AccountModalData(
                    account = null,
                    baseCurrency = baseCurrency,
                    balance = 0.0
                )
            },
        )
        FinishSection(
            showNote = !noteInList,
            enabled = accounts.any(AccountChoice::selected),
            onFinish = onFinish,
        )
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
private fun AccountsList(
    showNote: Boolean,
    accounts: ImmutableList<AccountChoice>,
    onToggle: (index: Int) -> Unit,
    onEditBalance: (index: Int) -> Unit,
    onAddAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        OnboardingTitle(
            title = stringResource(R.string.onboarding_accounts_title),
            description = stringResource(R.string.onboarding_accounts_hint),
        )
        Spacer(Modifier.height(24.dp))

        accounts.forEachIndexed { index, choice ->
            AccountRow(
                choice = choice,
                onToggle = { onToggle(index) },
                onEditBalance = { onEditBalance(index) },
            )
            Spacer(Modifier.height(12.dp))
        }

        AddAnotherButton(onClick = onAddAnother)
        if (showNote) {
            Spacer(Modifier.height(12.dp))
            BackupNote()
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AccountRow(
    choice: AccountChoice,
    onToggle: () -> Unit,
    onEditBalance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = choice.data
    val background = if (choice.selected) account.color else UI.colors.medium
    val textColor = findContrastTextColor(background)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.r3)
            .background(background, UI.shapes.r3)
            .toggleable(
                value = choice.selected,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ItemIconMDefaultIcon(
            modifier = Modifier.background(
                if (choice.selected) account.color.dynamicContrast() else UI.colors.pure,
                CircleShape
            ),
            iconName = account.icon,
            defaultIcon = R.drawable.ic_custom_account_m,
            tint = if (choice.selected) account.color else UI.colors.pureInverse
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = account.name,
                style = UI.typo.b1.style(fontWeight = FontWeight.ExtraBold, color = textColor)
            )
            if (choice.selected) {
                BalanceField(account = account, textColor = textColor, onClick = onEditBalance)
            }
        }
        Spacer(Modifier.width(12.dp))
        CheckMark(checked = choice.selected, color = textColor, checkColor = background)
    }
}

@Composable
private fun BalanceField(
    account: CreateAccountData,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(UI.shapes.r4)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        if (account.balance == 0.0) {
            Text(
                text = stringResource(R.string.onboarding_account_balance),
                style = UI.typo.b2.style(fontWeight = FontWeight.Medium, color = textColor)
                    .copy(textDecoration = TextDecoration.Underline)
            )
        } else {
            AmountCurrencyB1Row(
                amount = account.balance,
                currency = account.currency,
                amountFontWeight = FontWeight.ExtraBold,
                textColor = textColor,
            )
        }
    }
}

/** The row itself says whether it's checked, so the mark has no description. */
@Composable
private fun CheckMark(
    checked: Boolean,
    color: Color,
    checkColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .background(if (checked) color else Color.Transparent, CircleShape)
            .border(2.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = checkColor,
            )
        }
    }
}

@Composable
private fun AddAnotherButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.rFull)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KissosIcon(icon = R.drawable.ic_plus)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.onboarding_add_another),
            style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun BackupNote(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        text = stringResource(R.string.onboarding_backup_hint),
        style = UI.typo.c.style(
            fontWeight = FontWeight.Medium,
            color = Gray,
            textAlign = TextAlign.Center,
        )
    )
}

@Composable
private fun FinishSection(
    showNote: Boolean,
    enabled: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Spacer(Modifier.height(12.dp))
        if (showNote) {
            BackupNote()
            Spacer(Modifier.height(16.dp))
        }
        OnboardingButton(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth(),
            text = stringResource(R.string.finish),
            textColor = White,
            backgroundGradient = GradientKissos,
            hasNext = true,
            enabled = enabled,
            onClick = onFinish,
        )
        Spacer(Modifier.height(20.dp))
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
                AccountChoice(CreateAccountData("Bank", "EUR", KissosDark, "bank", 0.0), selected = true),
                AccountChoice(CreateAccountData("Revolut", "EUR", Green, "revolut", 0.0), selected = false),
            ),
            onToggle = {},
            onSetBalance = { _, _ -> },
            onAddAccount = {},
            onFinish = {},
        )
    }
}
