package com.spgrvl.kissos.settings

import com.spgrvl.kissos.base.legacy.Theme
import java.time.Instant

data class SettingsState(
    val currencyCode: String,
    val name: String,
    val currentTheme: Theme,
    val lockApp: Boolean,
    val widgetAmountsWhenLocked: Boolean,
    val showNotifications: Boolean,
    val hideCurrentBalance: Boolean,
    val hideIncome: Boolean,
    val treatTransfersAsIncomeExpense: Boolean,
    val startDateOfMonth: String,
    val progressState: Boolean,
    /** Null until it's known. */
    val bankPayments: BankPaymentsStatus?,
    /** When a backup was last saved on this phone, or null if never or before Kissos kept track of it. */
    val lastBackupAt: Instant?,
)

/** Whether Kissos reads payments from bank notifications. */
enum class BankPaymentsStatus {
    On,
    Off,

    /** Turned on, but the phone doesn't let Kissos read notifications. */
    NeedsAccess,
}
