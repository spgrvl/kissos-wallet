package com.spgrvl.kissos.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.AccountData
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.rememberScrollPositionListState
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.Orange
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.ReorderModalSingleType
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModal
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalData
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

private const val CardAlpha = 0.14f
private const val LineAlpha = 0.35f

@Composable
fun BoxWithConstraintsScope.AccountsScreen() {
    val viewModel: AccountsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(state: AccountsState, onEvent: (AccountsEvent) -> Unit) {
    val nav = navigation()
    var newAccount by remember { mutableStateOf<AccountModalData?>(null) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(
            modifier = Modifier.weight(1f).testTag("accounts"),
            state = if (state.accountsData.isEmpty()) {
                rememberLazyListState()
            } else {
                rememberScrollPositionListState(key = "accounts_lazy_column")
            },
        ) {
            accounts(state = state, onReorder = { onEvent(AccountsEvent.OnReorderModalVisible(true)) })
        }
        MainButton(
            text = stringResource(R.string.add_card_or_cash),
            onClick = {
                newAccount = AccountModalData(account = null, baseCurrency = state.baseCurrency, balance = 0.0)
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("new_account"),
        )
    }
    ReorderModalSingleType(
        visible = state.reorderVisible,
        initialItems = state.accountsData,
        dismiss = { onEvent(AccountsEvent.OnReorderModalVisible(reorderVisible = false)) },
        onReordered = { onEvent(AccountsEvent.OnReorder(reorderedList = it)) },
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.account.name.value,
            style = UI.typo.b1.style(fontWeight = FontWeight.Bold)
        )
    }
    AccountModal(
        modal = newAccount,
        onCreateAccount = { onEvent(AccountsEvent.OnCreateAccount(it)) },
        onEditAccount = { _, _ -> },
        dismiss = { newAccount = null },
    )
}

private fun LazyListScope.accounts(state: AccountsState, onReorder: () -> Unit) {
    val (counted, others) = state.accountsData.partition { it.account.includeInBalance }
    item { PageTitle(stringResource(R.string.more_accounts)) }
    if (!state.hideTotalBalance) {
        item { TotalCard(amount = state.totalBalanceWithoutExcluded.toDoubleOrNull() ?: 0.0, state.baseCurrency) }
    }
    if (state.accountsData.size > 1) {
        item {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                IconChip(
                    icon = R.drawable.ic_reorder,
                    text = stringResource(R.string.reorder),
                    onClick = onReorder,
                    modifier = Modifier.testTag("reorder_button"),
                )
            }
        }
    }
    if (counted.isNotEmpty()) {
        item { ListHeader(period = state.period.takeUnless { state.compactAccountsModeEnabled }) }
        items(items = counted, key = { it.account.id.value.toString() }) { AccountCard(data = it, state = state) }
    }
    if (others.isNotEmpty()) {
        item {
            MenuSection(
                text = stringResource(R.string.not_in_total),
                modifier = Modifier.padding(bottom = 4.dp),
                spaceAbove = 16.dp,
            )
        }
        items(items = others, key = { it.account.id.value.toString() }) { AccountCard(data = it, state = state) }
        if (!state.hideTotalBalance) {
            item {
                PageText(
                    text = stringResource(
                        R.string.total_with_them,
                        money(state.totalBalanceWithExcluded.toDoubleOrNull() ?: 0.0, state.baseCurrency),
                    ),
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TotalCard(amount: Double, currency: String) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .background(UI.colors.primary.copy(alpha = CardAlpha), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.padding(end = 12.dp),
            text = stringResource(R.string.have_now_in_total),
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
        Text(
            modifier = Modifier.testTag("accounts_total"),
            text = money(amount, currency),
            style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold)
        )
    }
}

/** What the two parts of each card are: the [period]'s below, if they have it, and what's there now on the right. */
@Composable
private fun ListHeader(period: TimePeriod?) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        val month = period?.month
        MenuSection(
            text = when {
                period == null -> ""
                month != null -> stringResource(R.string.in_month, monthInSentence(month.monthValue))
                else -> periodText(period)
            },
            modifier = Modifier.weight(1f).alignByBaseline(),
            spaceAbove = 8.dp,
        )
        if (LocalDensity.current.fontScale < LargeText) {
            MenuSection(
                text = stringResource(R.string.account_has_now),
                modifier = Modifier.alignByBaseline(),
                spaceAbove = 8.dp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountCard(data: AccountData, state: AccountsState) {
    val nav = navigation()
    val account = data.account
    val background = account.color.value.toComposeColor()
    val color = cardTextColor(background)
    val currency = account.asset.code
    val largeText = LocalDensity.current.fontScale >= LargeText
    val balance = @Composable { modifier: Modifier -> Balance(data, state.baseCurrency, color, modifier) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .clickable(role = Role.Button) { nav.navigateTo(TransactionsScreen(accountId = account.id.value)) }
            .testTag("account_card")
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemIconSDefaultIcon(
                iconName = account.icon?.id,
                defaultIcon = R.drawable.ic_custom_account_s,
                tint = color,
            )
            Text(
                modifier = Modifier.weight(1f),
                text = account.name.value,
                style = UI.typo.b1.style(color = color, fontWeight = FontWeight.Bold)
            )
            if (!largeText) balance(Modifier)
        }
        if (largeText) balance(Modifier.padding(top = 4.dp))
        if (!state.compactAccountsModeEnabled) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = color.copy(alpha = LineAlpha))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MonthPart(R.string.home_received, data.monthlyIncome, currency, color)
                MonthPart(R.string.home_spent, data.monthlyExpenses, currency, color)
            }
        }
    }
}

/** What's in it now, and about how much that is in the main currency. */
@Composable
private fun Balance(data: AccountData, baseCurrency: String, color: Color, modifier: Modifier = Modifier) {
    val currency = data.account.asset.code
    val largeText = LocalDensity.current.fontScale >= LargeText
    Column(modifier, horizontalAlignment = if (largeText) Alignment.Start else Alignment.End) {
        Text(
            text = money(data.balance, currency),
            style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.ExtraBold)
        )
        val inBase = data.balanceBaseCurrency
        if (currency != baseCurrency && inBase != null) {
            Text(
                modifier = Modifier.testTag("baseCurrencyEquivalent"),
                text = stringResource(R.string.about_amount, money(inBase, baseCurrency)),
                style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun MonthPart(label: Int, amount: Double, currency: String, color: Color) {
    Text(
        text = stringResource(label) + " " + money(amount, currency),
        style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Medium)
    )
}

private fun previewAccount(
    name: String,
    color: Color,
    icon: String?,
    counts: Boolean = true,
): AccountData = AccountData(
    account = Account(
        id = AccountId(UUID.randomUUID()),
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(color.toArgb()),
        asset = AssetCode.unsafe(if (counts) "EUR" else "JPY"),
        icon = icon?.let(IconAsset::unsafe),
        includeInBalance = counts,
        orderNum = 0.0,
    ),
    balance = 842.3,
    balanceBaseCurrency = 66.0.takeUnless { counts },
    monthlyExpenses = 604.95,
    monthlyIncome = 1450.0,
)

/** For screenshot tests. */
@Composable
fun AccountsUiTest(dark: Boolean, compact: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = AccountsState(
                baseCurrency = "EUR",
                period = TimePeriod(year = 2025),
                accountsData = listOf(
                    previewAccount("Bank", Kissos, "bank"),
                    previewAccount("Cash", Green, "cash"),
                    previewAccount("Meal card", Orange, null),
                    previewAccount("Trip", Kissos, null, counts = false),
                ).toImmutableList(),
                totalBalanceWithExcluded = "2592.9",
                totalBalanceWithExcludedText = "",
                totalBalanceWithoutExcluded = "2526.9",
                totalBalanceWithoutExcludedText = "",
                reorderVisible = false,
                compactAccountsModeEnabled = compact,
                hideTotalBalance = false,
            ),
            onEvent = {},
        )
    }
}
