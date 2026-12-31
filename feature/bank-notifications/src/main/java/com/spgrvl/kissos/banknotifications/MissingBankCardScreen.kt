package com.spgrvl.kissos.banknotifications

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.BankCardSetupScreen
import com.spgrvl.kissos.navigation.UnrecognisedNotificationsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceLook
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import kotlinx.collections.immutable.persistentListOf

/** For a card Kissos can't read yet: how to send us an example of what it sends. */
@Composable
fun MissingBankCardScreen() {
    val viewModel: BankNotificationsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    state: BankNotificationsState,
    onEvent: (BankNotificationsEvent) -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }

    MenuPage(title = stringResource(R.string.card_missing_title)) {
        item { PageText(stringResource(R.string.card_missing_description)) }
        item { MenuSection(stringResource(R.string.card_missing_notification)) }
        item {
            PageText(stringResource(R.string.card_missing_notification_description), Modifier.padding(bottom = 4.dp))
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_money_card,
                title = stringResource(R.string.card_missing_pick_app),
                onClick = { picking = true },
            )
        }
        if (state.keepUnparsed || state.cards.any { !it.supported }) {
            item {
                MenuSwitchRow(
                    icon = R.drawable.ic_vue_main_archive,
                    title = stringResource(R.string.bank_notifications_keep_unrecognised),
                    description = stringResource(R.string.bank_notifications_unrecognised_description),
                    checked = state.keepUnparsed,
                    onCheckedChange = { onEvent(BankNotificationsEvent.SetKeepUnparsed(it)) },
                )
            }
        }
        if (state.unparsedCount > 0) {
            item {
                MenuRow(
                    icon = R.drawable.ic_vue_main_send,
                    title = stringResource(R.string.bank_notifications_saved, state.unparsedCount),
                    description = stringResource(R.string.bank_notifications_saved_description),
                    onClick = { nav.navigateTo(UnrecognisedNotificationsScreen) },
                )
            }
        }
        item { MenuSection(stringResource(R.string.card_missing_email)) }
        item {
            PageText(stringResource(R.string.card_missing_email_description), Modifier.padding(bottom = 4.dp))
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_messages_letter,
                title = stringResource(R.string.copy_our_address),
                description = SupportEmail,
                onClick = { copySupportEmail(context) },
            )
        }
    }

    if (picking) {
        ChoiceDialog(
            title = stringResource(R.string.card_missing_pick_app),
            options = state.unsupportedApps ?: persistentListOf(),
            selected = null,
            name = { it?.label.orEmpty() },
            look = { ChoiceLook(R.drawable.ic_vue_building_bank) },
            onDismiss = { picking = false },
            onPick = { app ->
                picking = false
                app?.let { nav.navigateTo(BankCardSetupScreen(it.packageName)) }
            },
        )
    }
}

private fun copySupportEmail(context: Context) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("email", SupportEmail))
    Toast.makeText(context, context.getString(R.string.email_address_copied, SupportEmail), Toast.LENGTH_LONG).show()
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview(Theme.LIGHT) {
        UI(state = previewState, onEvent = {})
    }
}
