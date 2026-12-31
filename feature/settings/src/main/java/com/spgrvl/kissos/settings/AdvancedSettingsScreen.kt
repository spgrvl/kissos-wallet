package com.spgrvl.kissos.settings

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.rootScreen
import com.spgrvl.kissos.navigation.AboutScreen
import com.spgrvl.kissos.navigation.ExchangeRatesScreen
import com.spgrvl.kissos.navigation.FeaturesScreen
import com.spgrvl.kissos.navigation.ImportScreen
import com.spgrvl.kissos.navigation.MerchantsScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.navigation.ReportScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.modal.ProgressModal
import com.spgrvl.kissos.wallet.ui.theme.modal.StartOfMonthPage
import kotlinx.collections.immutable.persistentListOf

private enum class AdvancedDialog { StartOfMonth, Csv, Delete }

/** Settings Kissos works well without. */
@Composable
fun BoxWithConstraintsScope.AdvancedSettingsScreen() {
    val viewModel: SettingsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf<AdvancedDialog?>(null) }
    val nav = navigation()

    MenuPage(title = stringResource(R.string.advanced_settings)) {
        calculations(
            state = state,
            nav = nav,
            onEvent = onEvent,
            onStartOfMonth = { dialog = AdvancedDialog.StartOfMonth },
        )
        display(state = state, nav = nav, onEvent = onEvent)
        data(nav = nav, onCsv = { dialog = AdvancedDialog.Csv }, onDelete = { dialog = AdvancedDialog.Delete })
    }

    if (dialog == AdvancedDialog.Csv) {
        CsvDialog(onEvent = onEvent, onDismiss = { dialog = null })
    }
    if (dialog == AdvancedDialog.StartOfMonth) {
        StartOfMonthPage(
            day = state.startDateOfMonth.toIntOrNull() ?: 1,
            onBack = { dialog = null },
            onPick = { onEvent(SettingsEvent.SetStartDateOfMonth(it)) },
        )
    }
    if (dialog == AdvancedDialog.Delete) {
        DeleteEverythingPage(
            transactionCount = state.transactionCount,
            onBack = { dialog = null },
            onBackup = { onEvent(SettingsEvent.BackupData) },
            onDelete = { onEvent(SettingsEvent.DeleteAllUserData) },
        )
    }
    ProgressModal(description = stringResource(R.string.wait_backup), visible = state.progressState)
    state.backupResult?.let { BackupDone(result = it, onDismiss = { onEvent(SettingsEvent.BackupResultSeen) }) }
}

private fun LazyListScope.calculations(
    state: SettingsState,
    nav: Navigation,
    onEvent: (SettingsEvent) -> Unit,
    onStartOfMonth: () -> Unit,
) {
    item { MenuSection(stringResource(R.string.advanced_calculations)) }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_main_calendar,
            title = stringResource(R.string.start_date_of_month),
            description = stringResource(R.string.start_date_of_month_description, state.startDateOfMonth),
            onClick = onStartOfMonth,
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_money_coins,
            title = stringResource(R.string.exchange_rates),
            description = stringResource(R.string.exchange_rates_description),
            onClick = { nav.navigateTo(ExchangeRatesScreen) },
        )
    }
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_money_transfer,
            title = stringResource(R.string.transfers_as_income_expense),
            description = stringResource(R.string.transfers_as_income_expense_description),
            checked = state.treatTransfersAsIncomeExpense,
            onCheckedChange = { onEvent(SettingsEvent.SetTransfersAsIncomeExpense(it)) },
        )
    }
}

private fun LazyListScope.display(
    state: SettingsState,
    nav: Navigation,
    onEvent: (SettingsEvent) -> Unit,
) {
    item { MenuSection(stringResource(R.string.advanced_display)) }
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.show_balance_on_home),
            description = stringResource(R.string.show_balance_on_home_description),
            checked = state.showBalanceOnHome,
            onCheckedChange = { onEvent(SettingsEvent.SetShowBalanceOnHome(it)) },
        )
    }
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_security_eye,
            title = stringResource(R.string.hide_balance),
            description = stringResource(R.string.hide_balance_description),
            checked = state.hideCurrentBalance,
            onCheckedChange = { onEvent(SettingsEvent.SetHideCurrentBalance(it)) },
        )
    }
    item {
        MenuSwitchRow(
            icon = R.drawable.ic_vue_security_eye,
            title = stringResource(R.string.hide_income),
            description = stringResource(R.string.hide_income_description),
            checked = state.hideIncome,
            onCheckedChange = { onEvent(SettingsEvent.SetHideIncome(it)) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_design_color_swatch,
            title = stringResource(R.string.features),
            description = stringResource(R.string.features_description),
            onClick = { nav.navigateTo(FeaturesScreen) },
        )
    }
}

private fun LazyListScope.data(
    nav: Navigation,
    onCsv: () -> Unit,
    onDelete: () -> Unit,
) {
    item { MenuSection(stringResource(R.string.advanced_data)) }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_chart_chart,
            title = stringResource(R.string.reports),
            description = stringResource(R.string.reports_description),
            onClick = { nav.navigateTo(ReportScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_shop_shop,
            title = stringResource(R.string.merchants),
            description = stringResource(R.string.merchants_settings_description),
            onClick = { nav.navigateTo(MerchantsScreen) },
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_files_folder,
            title = stringResource(R.string.csv_files),
            description = stringResource(R.string.csv_files_description),
            onClick = onCsv,
        )
    }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_main_trash,
            title = stringResource(R.string.delete_all_user_data),
            description = stringResource(R.string.delete_all_user_data_description),
            danger = true,
            onClick = onDelete,
        )
    }
    item { MenuSection(stringResource(R.string.product)) }
    item {
        MenuRow(
            icon = R.drawable.ic_vue_edu_note,
            title = stringResource(R.string.about),
            description = stringResource(R.string.about_description),
            onClick = { nav.navigateTo(AboutScreen) },
        )
    }
}

@Composable
private fun CsvDialog(onEvent: (SettingsEvent) -> Unit, onDismiss: () -> Unit) {
    val nav = navigation()
    val rootScreen = rootScreen()
    ActionsDialog(
        title = stringResource(R.string.csv_files),
        actions = persistentListOf(
            SettingsAction(
                icon = R.drawable.ic_download,
                title = stringResource(R.string.export_to_csv),
                description = stringResource(R.string.export_to_csv_description),
                onClick = { onEvent(SettingsEvent.ExportToCsv(rootScreen)) },
            ),
            SettingsAction(
                icon = R.drawable.ic_upload_file,
                title = stringResource(R.string.import_data),
                description = stringResource(R.string.import_data_description),
                onClick = { nav.navigateTo(ImportScreen(launchedFromOnboarding = false, restoreBackup = false)) },
            ),
        ),
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        UI(state = previewSettingsState, onEvent = {})
    }
}
