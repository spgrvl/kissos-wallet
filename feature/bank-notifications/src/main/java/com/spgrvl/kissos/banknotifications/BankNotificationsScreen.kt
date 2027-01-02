package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.BankCardScreen
import com.spgrvl.kissos.navigation.BankCardSetupScreen
import com.spgrvl.kissos.navigation.DetectedPaymentsHistoryScreen
import com.spgrvl.kissos.navigation.DetectedPaymentsScreen
import com.spgrvl.kissos.navigation.MissingBankCardScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.navigation.UnrecognisedNotificationsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetText
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle

/** The user's cards whose payments Kissos finds, and the ones it can. */
@Composable
fun BankNotificationsScreen() {
    val viewModel: BankNotificationsViewModel = screenScopedViewModel()
    CheckAccessOnResume(viewModel::onEvent)
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

/** The user may have just changed Kissos's access in the system settings. */
@Composable
internal fun CheckAccessOnResume(onEvent: (BankNotificationsEvent) -> Unit) {
    LifecycleResumeEffect(Unit) {
        onEvent(BankNotificationsEvent.Resumed)
        onPauseOrDispose {}
    }
}

@Composable
private fun UI(
    state: BankNotificationsState,
    onEvent: (BankNotificationsEvent) -> Unit,
) {
    val nav = navigation()
    var notInstalled by remember { mutableStateOf<BankCardUi?>(null) }

    MenuPage(
        title = stringResource(
            if (state.cards.isEmpty()) R.string.which_cards_do_you_have else R.string.bank_notifications
        )
    ) {
        item { PageText(stringResource(R.string.bank_notifications_description), Modifier.padding(bottom = 8.dp)) }
        if (state.loading) {
            item { Loading() }
            return@MenuPage
        }
        if (state.cards.isNotEmpty()) yourCards(state, nav, onEvent)
        payments(state, nav)
        otherCards(
            state = state,
            onSetUp = { nav.navigateTo(BankCardSetupScreen(it.id)) },
            onNotInstalled = { notInstalled = it },
        )
        item {
            MenuRow(
                icon = R.drawable.ic_vue_messages_msg_search,
                title = stringResource(R.string.card_not_listed),
                description = stringResource(R.string.card_not_listed_description),
                onClick = { nav.navigateTo(MissingBankCardScreen) },
            )
        }
    }

    notInstalled?.let { card ->
        SheetWindow(onDismiss = { notInstalled = null }) {
            SheetTitle(stringResource(R.string.bank_app_not_found, card.name))
            SheetText(stringResource(R.string.bank_app_not_installed))
            PrimaryButton(text = stringResource(R.string.ok), onClick = { notInstalled = null })
        }
    }
}

private fun LazyListScope.yourCards(
    state: BankNotificationsState,
    nav: Navigation,
    onEvent: (BankNotificationsEvent) -> Unit,
) {
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_main_notification,
            title = stringResource(R.string.bank_notifications_read),
            checked = state.enabled,
            onCheckedChange = { onEvent(BankNotificationsEvent.SetEnabled(it)) },
        )
    }
    if (state.enabled && !state.accessGranted) {
        item {
            val context = LocalContext.current
            MenuRow(
                icon = R.drawable.ic_vue_security_alarm,
                title = stringResource(R.string.bank_notifications_access_off),
                description = stringResource(R.string.bank_notifications_access_grant),
                danger = true,
                onClick = { openAccessSettings(context) },
            )
        }
        if (state.mayBeRestricted) item { RestrictedSettings() }
    }
    if (state.enabled && state.unreadCount > 0) {
        item {
            UnreadCard(
                count = state.unreadCount,
                onClick = { nav.navigateTo(UnrecognisedNotificationsScreen) },
                onClose = { onEvent(BankNotificationsEvent.ClearUnread) },
            )
        }
    }
    item { MenuSection(stringResource(R.string.your_cards)) }
    items(items = state.cards, key = { it.id }) { card ->
        MenuRow(
            icon = cardIcon(card),
            title = card.name,
            description = cardSummary(card),
            onClick = { nav.navigateTo(BankCardScreen(card.id)) },
        )
    }
}

/** That some notifications weren't recognised, until the user looks at them or closes it. */
@Composable
private fun UnreadCard(count: Int, onClick: () -> Unit, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(R.drawable.ic_vue_messages_msg_search),
            contentDescription = null,
            tint = UI.colors.pureInverse,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = pluralStringResource(R.plurals.unread_notifications, count, count),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = pluralStringResource(R.plurals.unread_notifications_maybe, count),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    .copy(fontSize = 14.sp)
            )
        }
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_dismiss),
                contentDescription = stringResource(R.string.close),
                tint = UI.colors.pureInverse,
            )
        }
    }
}

private fun LazyListScope.payments(state: BankNotificationsState, nav: Navigation) {
    if (state.waitingCount == 0 && state.cards.isEmpty()) return
    item { MenuSection(stringResource(R.string.detected_payments)) }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_money_receipt_items,
            title = stringResource(R.string.new_payments),
            description = if (state.waitingCount > 0) {
                pluralStringResource(R.plurals.payments_waiting, state.waitingCount, state.waitingCount)
            } else {
                stringResource(R.string.detected_payments_none_waiting)
            },
            onClick = { nav.navigateTo(DetectedPaymentsScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_main_clock,
            title = stringResource(R.string.detected_payments_history),
            description = stringResource(R.string.detected_payments_history_description),
            onClick = { nav.navigateTo(DetectedPaymentsHistoryScreen) },
        )
    }
}

private fun LazyListScope.otherCards(
    state: BankNotificationsState,
    onSetUp: (BankCardUi) -> Unit,
    onNotInstalled: (BankCardUi) -> Unit,
) {
    val (found, others) = state.otherCards.partition { it.installed && !it.byEmail }
    if (found.isNotEmpty()) {
        item { MenuSection(stringResource(R.string.cards_found)) }
        items(items = found, key = { it.id }) { card -> OtherCard(card) { onSetUp(card) } }
    }
    if (others.isNotEmpty()) {
        item { MenuSection(stringResource(R.string.cards_others)) }
        items(items = others, key = { it.id }) { card ->
            OtherCard(card) { if (card.installed) onSetUp(card) else onNotInstalled(card) }
        }
    }
}

@Composable
private fun OtherCard(card: BankCardUi, onClick: () -> Unit) {
    MenuRow(
        icon = cardIcon(card),
        title = card.name,
        description = stringResource(if (card.byEmail) R.string.card_by_email else R.string.card_by_notification),
        onClick = onClick,
    )
}

internal fun cardIcon(card: BankCardUi): Int =
    if (card.byEmail) R.drawable.ic_vue_messages_letter else R.drawable.ic_vue_money_card

@Composable
private fun cardSummary(card: BankCardUi): String = if (card.supported) {
    listOfNotNull(
        card.account?.name ?: stringResource(R.string.bank_notifications_no_account),
        stringResource(R.string.bank_notifications_adds_automatically).takeIf { card.autoAdd },
    ).joinToString(" · ")
} else {
    stringResource(R.string.bank_notifications_not_supported)
}

/** For a Kissos that wasn't installed from Google Play: what to do when Android doesn't let the user allow it. */
@Composable
internal fun RestrictedSettings() {
    val context = LocalContext.current
    MenuRow(
        icon = R.drawable.ic_vue_security_lock,
        title = stringResource(R.string.bank_notifications_restricted),
        description = stringResource(R.string.bank_notifications_restricted_steps),
        onClick = { context.startActivity(ListenerAccess.appInfoIntent(context)) },
    )
}

@Preview
@Composable
private fun Preview() {
    BankNotificationsUiTest(dark = false)
}

/** For screenshot tests. */
@Composable
internal fun BankNotificationsUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(state = previewState, onEvent = {})
    }
}
