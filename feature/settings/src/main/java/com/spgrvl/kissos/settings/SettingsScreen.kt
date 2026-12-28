package com.spgrvl.kissos.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.rootScreen
import com.spgrvl.kissos.navigation.AdvancedSettingsScreen
import com.spgrvl.kissos.navigation.BankNotificationsScreen
import com.spgrvl.kissos.navigation.ImportScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.emailSupport
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.modal.CurrencyModal
import com.spgrvl.kissos.wallet.ui.theme.modal.NameModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ProgressModal
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class SettingsDialog { Backup, Appearance, Language, Currency, Name }

/** What everyone may need. The rest is one level down, in [AdvancedSettingsScreen]. */
@Composable
fun BoxWithConstraintsScope.SettingsScreen() {
    val viewModel: SettingsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val nav = navigation()
    val context = LocalContext.current

    MenuPage(title = stringResource(R.string.settings)) {
        item {
            MenuRow(
                icon = R.drawable.ic_vue_main_notification,
                title = stringResource(R.string.bank_notifications),
                description = bankPaymentsStatus(state.bankPayments),
                onClick = { nav.navigateTo(BankNotificationsScreen) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_security_shield,
                title = stringResource(R.string.settings_backup),
                description = lastBackup(state.lastBackupAt),
                onClick = { dialog = SettingsDialog.Backup },
            )
        }
        item {
            MenuSwitchRow(
                icon = R.drawable.ic_vue_security_lock,
                title = stringResource(R.string.lock_app),
                description = stringResource(R.string.lock_app_description),
                checked = state.lockApp,
                onCheckedChange = { onEvent(SettingsEvent.SetLockApp(it)) },
            )
        }
        // Only means something with the lock on; the choice is kept while it's hidden
        if (state.lockApp) {
            item {
                MenuSwitchRow(
                    icon = R.drawable.ic_vue_security_eye,
                    title = stringResource(R.string.widget_amounts_when_locked),
                    description = stringResource(R.string.widget_amounts_when_locked_description),
                    checked = state.widgetAmountsWhenLocked,
                    onCheckedChange = { onEvent(SettingsEvent.SetWidgetAmountsWhenLocked(it)) },
                )
            }
        }
        item {
            MenuSwitchRow(
                icon = R.drawable.ic_vue_main_clock,
                title = stringResource(R.string.show_notifications),
                description = stringResource(R.string.show_notifications_description),
                checked = state.showNotifications,
                onCheckedChange = { onEvent(SettingsEvent.SetShowNotifications(it)) },
            )
        }
        item {
            MenuRow(
                icon = themeIcon(state.currentTheme),
                title = stringResource(R.string.appearance),
                value = themeName(state.currentTheme),
                onClick = { dialog = SettingsDialog.Appearance },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_location_global,
                title = stringResource(R.string.language),
                value = languageName(AppLanguage.current(context)),
                onClick = { dialog = SettingsDialog.Language },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_money_coins,
                title = stringResource(R.string.currency),
                value = state.currencyCode,
                onClick = { dialog = SettingsDialog.Currency },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_people_person,
                title = stringResource(R.string.your_name),
                description = stringResource(R.string.tap_to_add).takeIf { state.name.isBlank() },
                value = state.name.ifBlank { null },
                onClick = { dialog = SettingsDialog.Name },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_main_lifebuoy,
                title = stringResource(R.string.help),
                description = stringResource(R.string.help_description),
                onClick = { context.askForHelp() },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_media_setting,
                title = stringResource(R.string.advanced_settings),
                description = stringResource(R.string.advanced_settings_description),
                onClick = { nav.navigateTo(AdvancedSettingsScreen) },
            )
        }
    }

    Dialogs(state = state, dialog = dialog, onEvent = onEvent, onDismiss = { dialog = null })
    state.backupResult?.let { BackupDone(result = it, onDismiss = { onEvent(SettingsEvent.BackupResultSeen) }) }

    CurrencyModal(
        title = stringResource(R.string.set_currency),
        initialCurrency = KissosCurrency.fromCode(state.currencyCode),
        visible = dialog == SettingsDialog.Currency,
        dismiss = { dialog = null },
        onSetCurrency = { onEvent(SettingsEvent.SetCurrency(it)) },
    )
    NameModal(
        visible = dialog == SettingsDialog.Name,
        name = state.name,
        dismiss = { dialog = null },
        onNameChanged = { onEvent(SettingsEvent.SetName(it)) },
    )
    ProgressModal(
        title = stringResource(R.string.exporting_data),
        description = stringResource(R.string.exporting_data_description),
        visible = state.progressState,
    )
}

@Composable
private fun Dialogs(
    state: SettingsState,
    dialog: SettingsDialog?,
    onEvent: (SettingsEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    when (dialog) {
        SettingsDialog.Backup -> ActionsDialog(
            title = stringResource(R.string.settings_backup),
            actions = persistentListOf(
                SettingsAction(
                    title = stringResource(R.string.backup_save),
                    description = stringResource(R.string.backup_save_description),
                    onClick = { onEvent(SettingsEvent.BackupData) },
                ),
                SettingsAction(
                    title = stringResource(R.string.backup_restore),
                    description = stringResource(R.string.backup_restore_description),
                    onClick = {
                        nav.navigateTo(ImportScreen(launchedFromOnboarding = false, restoreBackup = true))
                    },
                ),
            ),
            onDismiss = onDismiss,
        )

        SettingsDialog.Appearance -> ChoiceDialog(
            title = stringResource(R.string.appearance),
            options = persistentListOf(Theme.AUTO, Theme.LIGHT, Theme.DARK, Theme.AMOLED_DARK),
            selected = state.currentTheme,
            name = { themeName(it) },
            onDismiss = onDismiss,
            onPick = {
                onDismiss()
                onEvent(SettingsEvent.SetTheme(it))
            },
        )

        SettingsDialog.Language -> LanguageDialog(
            current = AppLanguage.current(context),
            onDismiss = onDismiss,
            onPick = {
                onDismiss()
                // Recreates the screen in the new language
                AppLanguage.apply(it, context)
            },
        )

        SettingsDialog.Currency, SettingsDialog.Name, null -> Unit
    }
}

/** Says how saving a backup went, and offers to also keep it somewhere other than this phone. */
@Composable
private fun BackupDone(result: BackupResult, onDismiss: () -> Unit) {
    val rootScreen = rootScreen()
    val saved = result as? BackupResult.Saved
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (saved != null) R.string.backup_saved else R.string.backup_failed)) },
        text = {
            Text(
                stringResource(
                    if (saved != null) R.string.backup_saved_description else R.string.backup_failed_description
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
        },
        dismissButton = saved?.let {
            {
                TextButton(
                    onClick = {
                        onDismiss()
                        rootScreen.shareZipFile(it.file)
                    }
                ) { Text(stringResource(R.string.backup_send)) }
            }
        },
    )
}

/** What the row says about reading bank notifications; blank, not missing, until it's known, so nothing moves. */
@Composable
private fun bankPaymentsStatus(status: BankPaymentsStatus?): String = when (status) {
    null -> " "
    BankPaymentsStatus.On -> stringResource(R.string.bank_payments_on)
    BankPaymentsStatus.Off -> stringResource(R.string.bank_payments_off)
    BankPaymentsStatus.NeedsAccess -> stringResource(R.string.bank_notifications_access_off)
}

@Composable
private fun lastBackup(at: Instant?): String {
    if (at == null) return stringResource(R.string.settings_backup_description)
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])
        .format(at.atZone(ZoneId.systemDefault()))
    return stringResource(R.string.settings_last_backup, date)
}

@Composable
private fun themeName(theme: Theme): String = when (theme) {
    Theme.LIGHT -> stringResource(R.string.light_mode)
    Theme.DARK -> stringResource(R.string.dark_mode)
    Theme.AMOLED_DARK -> stringResource(R.string.amoled_mode)
    Theme.AUTO -> stringResource(R.string.auto_mode)
}

private fun themeIcon(theme: Theme): Int = when (theme) {
    Theme.LIGHT -> R.drawable.home_more_menu_light_mode
    Theme.DARK -> R.drawable.home_more_menu_dark_mode
    Theme.AMOLED_DARK -> R.drawable.home_more_menu_amoled_dark_mode
    Theme.AUTO -> R.drawable.home_more_menu_auto_mode
}

/** Opens an email to support, with the versions we'd otherwise have to ask for. */
private fun Context.askForHelp() {
    val sent = emailSupport(
        subject = getString(R.string.help_email_subject),
        body = getString(R.string.help_email_body, kissosVersion, androidVersion),
    )
    if (!sent) Toast.makeText(this, getString(R.string.help_no_email, SupportEmail), Toast.LENGTH_LONG).show()
}

internal val previewSettingsState = SettingsState(
    currencyCode = "EUR",
    name = "",
    currentTheme = Theme.AUTO,
    lockApp = true,
    widgetAmountsWhenLocked = false,
    showNotifications = true,
    hideCurrentBalance = false,
    hideIncome = false,
    showBalanceOnHome = true,
    treatTransfersAsIncomeExpense = false,
    startDateOfMonth = "1",
    progressState = false,
    bankPayments = BankPaymentsStatus.On,
    lastBackupAt = null,
    backupResult = null,
)

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        UI(state = previewSettingsState, onEvent = {})
    }
}
