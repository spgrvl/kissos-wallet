package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.BankCardScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceLook
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.rememberChoiceDetails
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private enum class CardDialog { ACCOUNT, EMAIL_APP, NO_PAYMENTS }

/** One of the user's cards: where its expenses go, whether they're added without asking, and what was kept. */
@Composable
fun BankCardScreen(screen: BankCardScreen) {
    val viewModel: BankNotificationsViewModel = screenScopedViewModel()
    UI(cardId = screen.cardId, state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    cardId: String,
    state: BankNotificationsState,
    onEvent: (BankNotificationsEvent) -> Unit,
) {
    val nav = navigation()
    val card = state.cards.find { it.id == cardId }
    var dialog by rememberSaveable { mutableStateOf<CardDialog?>(null) }

    MenuPage(title = card?.name.orEmpty()) {
        if (card == null) return@MenuPage
        if (card.supported) {
            settings(card, onEvent) { dialog = it }
        } else {
            item { PageText(stringResource(R.string.bank_notifications_not_supported_description)) }
        }
        if (card.supported) kept(card)
        item { Spacer(Modifier.height(24.dp)) }
        if (card.supported) item { NoPaymentsRow(onClick = { dialog = CardDialog.NO_PAYMENTS }) }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_main_trash,
                title = stringResource(R.string.remove_card),
                description = stringResource(R.string.remove_card_description),
                danger = true,
                onClick = {
                    onEvent(BankNotificationsEvent.RemoveCard(card.id))
                    nav.back()
                },
            )
        }
    }

    val details = rememberChoiceDetails()
    when (dialog) {
        CardDialog.ACCOUNT -> ChoiceDialog(
            title = stringResource(R.string.where_expenses_go),
            options = (persistentListOf<AccountChoice?>(null) + state.accounts).toImmutableList(),
            selected = card?.account,
            name = { it?.name ?: stringResource(R.string.ask_me_each_time) },
            look = { if (it == null) ChoiceLook(R.drawable.ic_vue_main_notification) else details.account(it.id) },
            onDismiss = { dialog = null },
            onPick = {
                onEvent(BankNotificationsEvent.SetAccount(cardId, it?.id))
                dialog = null
            },
        )

        CardDialog.EMAIL_APP -> ChoiceDialog(
            title = stringResource(R.string.where_do_you_read_emails),
            options = state.emailApps,
            selected = state.emailApps.find { it.packageName == card?.emailApp?.packageName },
            name = { it?.label.orEmpty() },
            look = { ChoiceLook(R.drawable.ic_vue_messages_letter) },
            onDismiss = { dialog = null },
            onPick = {
                it?.let { app -> onEvent(BankNotificationsEvent.SetEmailApp(cardId, app.packageName)) }
                dialog = null
            },
        )

        CardDialog.NO_PAYMENTS -> card?.let { NoPaymentsPage(card = it, onBack = { dialog = null }) }

        null -> Unit
    }
}

private fun LazyListScope.settings(
    card: BankCardUi,
    onEvent: (BankNotificationsEvent) -> Unit,
    onDialog: (CardDialog) -> Unit,
) {
    item {
        MenuRow(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.expenses_go_to),
            description = card.account?.name ?: stringResource(R.string.ask_me_each_time),
            onClick = { onDialog(CardDialog.ACCOUNT) },
        )
    }
    if (card.byEmail) {
        item {
            MenuRow(
                icon = R.drawable.ic_vue_messages_letter,
                title = stringResource(R.string.reads_from),
                description = stringResource(
                    R.string.reads_from_email,
                    card.emailApp?.label.orEmpty(),
                    card.name,
                ),
                onClick = { onDialog(CardDialog.EMAIL_APP) },
            )
        }
    }
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_main_flash,
            title = stringResource(R.string.bank_notifications_add_automatically),
            description = stringResource(R.string.bank_notifications_add_automatically_description),
            checked = card.autoAdd,
            onCheckedChange = {
                onEvent(BankNotificationsEvent.SetAutoAdd(card.id, it))
                // They can only be added by themselves once there's somewhere to add them
                if (it && card.account == null) onDialog(CardDialog.ACCOUNT)
            },
        )
    }
}

private fun LazyListScope.kept(card: BankCardUi) {
    item {
        MenuSection(stringResource(if (card.byEmail) R.string.kept_from_emails else R.string.kept_from_notifications))
    }
    if (card.kept.isEmpty()) item { PageText(stringResource(R.string.kept_nothing)) }
    items(card.kept) { payment ->
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Text(
                modifier = Modifier.padding(top = 10.dp),
                text = payment.title,
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                modifier = Modifier.padding(bottom = 10.dp),
                text = payment.time,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
            HorizontalDivider(color = UI.colors.medium)
        }
    }
    if (card.byEmail) {
        item { PageText(stringResource(R.string.kept_from_other_emails), Modifier.padding(top = 12.dp)) }
    }
}

@Preview
@Composable
private fun Preview() {
    BankCardUiTest(dark = false)
}

/** For screenshot tests. */
@Composable
internal fun BankCardUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(cardId = "up", state = previewState, onEvent = {})
    }
}
