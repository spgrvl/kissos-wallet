package com.spgrvl.kissos.settings

import com.spgrvl.kissos.base.legacy.AppColor
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.domain.RootScreen

sealed interface SettingsEvent {
    data class SetCurrency(val newCurrency: String) : SettingsEvent
    data class SetName(val newName: String) : SettingsEvent
    data class ExportToCsv(val rootScreen: RootScreen) : SettingsEvent
    data object BackupData : SettingsEvent
    data object BackupResultSeen : SettingsEvent
    data class SetTheme(val theme: Theme) : SettingsEvent
    data class SetColor(val color: AppColor) : SettingsEvent
    data class SetPhoneColors(val use: Boolean) : SettingsEvent
    data class SetLockApp(val lockApp: Boolean) : SettingsEvent
    data class SetWidgetAmountsWhenLocked(val show: Boolean) : SettingsEvent
    data class SetShowNotifications(val showNotifications: Boolean) : SettingsEvent
    data class SetHideCurrentBalance(val hideCurrentBalance: Boolean) : SettingsEvent
    data class SetShowBalanceOnHome(val show: Boolean) : SettingsEvent
    data class SetHideIncome(val hideIncome: Boolean) : SettingsEvent
    data class SetTransfersAsIncomeExpense(val treatTransfersAsIncomeExpense: Boolean) :
        SettingsEvent

    data class SetStartDateOfMonth(val startDate: Int) : SettingsEvent
    data object DeleteAllUserData : SettingsEvent
}
