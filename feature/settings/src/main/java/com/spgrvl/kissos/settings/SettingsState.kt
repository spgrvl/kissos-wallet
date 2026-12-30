package com.spgrvl.kissos.settings

import android.net.Uri
import com.spgrvl.kissos.base.legacy.AppColor
import com.spgrvl.kissos.base.legacy.Theme
import java.time.Instant

data class SettingsState(
    val currencyCode: String,
    val name: String,
    val currentTheme: Theme,
    val appColor: AppColor,
    /** The phone's colors are used instead of [appColor]. */
    val phoneColors: Boolean,
    val lockApp: Boolean,
    val widgetAmountsWhenLocked: Boolean,
    val showNotifications: Boolean,
    val hideCurrentBalance: Boolean,
    val hideIncome: Boolean,
    val showBalanceOnHome: Boolean,
    val treatTransfersAsIncomeExpense: Boolean,
    val startDateOfMonth: String,
    val progressState: Boolean,
    /** How many transactions there are, for the page that deletes everything. */
    val transactionCount: Int,
    /** Null until it's known. */
    val bankPayments: BankPaymentsStatus?,
    /** When a backup was last saved on this phone, or null if never or before Kissos kept track of it. */
    val lastBackupAt: Instant?,
    /** How saving a backup just now went, until the user has seen it. */
    val backupResult: BackupResult?,
)

sealed interface BackupResult {
    data class Saved(val file: Uri) : BackupResult
    data object Failed : BackupResult
}

/** Whether Kissos reads payments from bank notifications. */
enum class BankPaymentsStatus {
    On,
    Off,

    /** Turned on, but the phone doesn't let Kissos read notifications. */
    NeedsAccess,
}
