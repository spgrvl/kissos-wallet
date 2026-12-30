package com.spgrvl.kissos.settings

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.AppColor
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.refreshWidget
import com.spgrvl.kissos.data.backup.BackupDataUseCase
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.dao.write.WriteSettingsDao
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.RootScreen
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.usecase.csv.ExportCsvUseCase
import com.spgrvl.kissos.domain.usecase.exchange.SyncExchangeRatesUseCase
import com.spgrvl.kissos.frp.monad.Res
import com.spgrvl.kissos.legacy.KissosWalletCtx
import com.spgrvl.kissos.legacy.LogoutLogic
import com.spgrvl.kissos.legacy.domain.action.settings.UpdateSettingsAct
import com.spgrvl.kissos.legacy.utils.getISOFormattedDateTime
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.legacy.utils.timeNowUTC
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.domain.action.global.StartDayOfMonthAct
import com.spgrvl.kissos.wallet.domain.action.global.UpdateStartDayOfMonthAct
import com.spgrvl.kissos.wallet.domain.action.settings.SettingsAct
import com.spgrvl.kissos.widget.balance.WalletBalanceWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject

@Stable
@SuppressLint("StaticFieldLeak")
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val bankNotificationPrefs: BankNotificationPrefs,
    private val settingsDao: SettingsDao,
    private val kissosContext: KissosWalletCtx,
    private val logoutLogic: LogoutLogic,
    private val sharedPrefs: SharedPrefs,
    private val backupDataUseCase: BackupDataUseCase,
    private val startDayOfMonthAct: StartDayOfMonthAct,
    private val updateStartDayOfMonthAct: UpdateStartDayOfMonthAct,
    private val syncExchangeRatesUseCase: SyncExchangeRatesUseCase,
    private val settingsAct: SettingsAct,
    private val updateSettingsAct: UpdateSettingsAct,
    private val settingsWriter: WriteSettingsDao,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val transactionRepository: TransactionRepository,
) : ComposeViewModel<SettingsState, SettingsEvent>() {

    private val currencyCode = mutableStateOf("")
    private val name = mutableStateOf("")
    private val currentTheme = mutableStateOf<Theme>(Theme.AUTO)
    private val lockApp = mutableStateOf(false)
    private val widgetAmountsWhenLocked = mutableStateOf(false)
    private val showNotifications = mutableStateOf(true)
    private val hideCurrentBalance = mutableStateOf(false)
    private val hideIncome = mutableStateOf(false)
    private val showBalanceOnHome = mutableStateOf(true)
    private val treatTransfersAsIncomeExpense = mutableStateOf(false)
    private val startDateOfMonth = mutableIntStateOf(1)
    private val progressState = mutableStateOf(false)
    private val transactionCount = mutableIntStateOf(0)
    private val canReadNotifications = mutableStateOf(true)
    private val lastBackupAt = mutableStateOf<Instant?>(null)
    private val backupResult = mutableStateOf<BackupResult?>(null)

    @Composable
    override fun uiState(): SettingsState {
        LaunchedEffect(Unit) {
            onStart()
        }

        return SettingsState(
            currencyCode = getCurrencyCode(),
            name = getName(),
            currentTheme = getCurrentTheme(),
            appColor = kissosContext.appColor,
            phoneColors = kissosContext.phoneColors,
            lockApp = getLockApp(),
            widgetAmountsWhenLocked = widgetAmountsWhenLocked.value,
            showNotifications = getShowNotifications(),
            hideCurrentBalance = getHideCurrentBalance(),
            treatTransfersAsIncomeExpense = getTreatTransfersAsIncomeExpense(),
            startDateOfMonth = getStartDateOfMonth(),
            progressState = getProgressState(),
            transactionCount = transactionCount.intValue,
            hideIncome = getHideIncome(),
            showBalanceOnHome = showBalanceOnHome.value,
            bankPayments = getBankPayments(),
            lastBackupAt = lastBackupAt.value,
            backupResult = backupResult.value,
        )
    }

    private suspend fun onStart() {
        // Checked again every time, as it's changed in the phone's settings
        canReadNotifications.value =
            context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        lastBackupAt.value = sharedPrefs.getLong(SharedPrefs.LAST_BACKUP_AT, 0)
            .takeIf { it > 0 }
            ?.let(Instant::ofEpochMilli)
        initializeCurrency()
        initializeName()
        initializeCurrentTheme()
        initializeLockApp()
        initializeShowNotifications()
        initializeHideCurrentBalance()
        initializeHideIncome()
        showBalanceOnHome.value = sharedPrefs.getBoolean(SharedPrefs.SHOW_BALANCE_ON_HOME, true)
        initializeTransfersAsIncomeExpense()
        initializeStartDateOfMonth()
        transactionCount.intValue = transactionRepository.countHappenedTransactions().value.toInt()
    }

    private suspend fun initializeCurrency() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        currencyCode.value = settings.currency
    }

    private suspend fun initializeName() {
        val settings = ioThread {
            settingsDao.findFirst()
        }

        name.value = settings.name
    }

    private suspend fun initializeCurrentTheme() {
        currentTheme.value = settingsAct(Unit).theme
    }

    private fun initializeLockApp() {
        lockApp.value = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)
        widgetAmountsWhenLocked.value =
            sharedPrefs.getBoolean(SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED, false)
    }

    private fun initializeShowNotifications() {
        showNotifications.value = sharedPrefs.getBoolean(
            SharedPrefs.SHOW_NOTIFICATIONS, true
        )
    }

    private fun initializeHideCurrentBalance() {
        hideCurrentBalance.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)
    }

    private fun initializeHideIncome() {
        hideIncome.value =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_INCOME, false)
    }

    private fun initializeTransfersAsIncomeExpense() {
        treatTransfersAsIncomeExpense.value =
            sharedPrefs.getBoolean(SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE, false)
    }

    private suspend fun initializeStartDateOfMonth() {
        startDateOfMonth.intValue = startDayOfMonthAct(Unit)
    }

    @Composable
    private fun getCurrencyCode(): String {
        return currencyCode.value
    }

    @Composable
    private fun getName(): String {
        return name.value
    }

    @Composable
    private fun getCurrentTheme(): Theme {
        return currentTheme.value
    }

    @Composable
    private fun getLockApp(): Boolean {
        return lockApp.value
    }

    @Composable
    private fun getShowNotifications(): Boolean {
        return showNotifications.value
    }

    @Composable
    private fun getHideCurrentBalance(): Boolean {
        return hideCurrentBalance.value
    }

    @Composable
    private fun getHideIncome(): Boolean {
        return hideIncome.value
    }

    @Composable
    private fun getTreatTransfersAsIncomeExpense(): Boolean {
        return treatTransfersAsIncomeExpense.value
    }

    @Composable
    private fun getStartDateOfMonth(): String {
        return startDateOfMonth.intValue.toString()
    }

    @Composable
    private fun getBankPayments(): BankPaymentsStatus? {
        val enabled by bankNotificationPrefs.enabled.collectAsState(null)
        return when (enabled) {
            null -> null
            false -> BankPaymentsStatus.Off
            true -> if (canReadNotifications.value) BankPaymentsStatus.On else BankPaymentsStatus.NeedsAccess
        }
    }

    @Composable
    private fun getProgressState(): Boolean {
        return progressState.value
    }

    override fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetCurrency -> setCurrency(event.newCurrency)
            is SettingsEvent.SetName -> setName(event.newName)
            is SettingsEvent.ExportToCsv -> exportToCSV(event.rootScreen)
            SettingsEvent.BackupData -> exportToZip()
            SettingsEvent.BackupResultSeen -> backupResult.value = null
            is SettingsEvent.SetTheme -> setTheme(event.theme)
            // The phone's colors would hide it
            is SettingsEvent.SetColor -> setColors(event.color, phoneColors = false)
            is SettingsEvent.SetPhoneColors -> setColors(kissosContext.appColor, event.use)
            is SettingsEvent.SetLockApp -> setLockApp(event.lockApp)
            is SettingsEvent.SetWidgetAmountsWhenLocked -> setWidgetAmountsWhenLocked(event.show)
            is SettingsEvent.SetShowNotifications -> setShowNotifications(event.showNotifications)
            is SettingsEvent.SetHideCurrentBalance -> setHideCurrentBalance(
                event.hideCurrentBalance
            )

            is SettingsEvent.SetShowBalanceOnHome -> {
                showBalanceOnHome.value = event.show
                sharedPrefs.putBoolean(SharedPrefs.SHOW_BALANCE_ON_HOME, event.show)
            }

            is SettingsEvent.SetHideIncome -> setHideIncome(
                event.hideIncome
            )

            is SettingsEvent.SetTransfersAsIncomeExpense -> setTransfersAsIncomeExpense(
                event.treatTransfersAsIncomeExpense
            )

            is SettingsEvent.SetStartDateOfMonth -> setStartDateOfMonth(event.startDate)

            SettingsEvent.DeleteAllUserData -> deleteAllUserData()
        }
    }

    private fun setCurrency(newCurrency: String) {
        currencyCode.value = newCurrency

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        currency = newCurrency
                    )
                )
                AssetCode.from(newCurrency).onRight {
                    syncExchangeRatesUseCase.sync(it)
                }
            }
        }
    }

    private fun setName(newName: String) {
        name.value = newName

        viewModelScope.launch {
            ioThread {
                settingsWriter.save(
                    settingsDao.findFirst().copy(
                        name = newName
                    )
                )
            }
        }
    }

    private fun exportToCSV(rootScreen: RootScreen) {
        kissosContext.createNewFile(
            "KissosExport_${
                timeNowUTC().getISOFormattedDateTime()
            }.csv"
        ) { fileUri ->
            viewModelScope.launch {
                exportCsvUseCase.exportToFile(
                    outputFile = fileUri
                )

                rootScreen.shareCSVFile(
                    fileUri = fileUri
                )
            }
        }
    }

    private fun exportToZip() {
        kissosContext.createNewFile(
            "KissosBackup_${
                timeNowUTC().getISOFormattedDateTime()
            }.zip"
        ) { fileUri ->
            viewModelScope.launch(Dispatchers.IO) {
                progressState.value = true
                val saved = runCatching { backupDataUseCase.exportToFile(zipFileUri = fileUri) }
                progressState.value = false
                saved.onFailure {
                    if (it is CancellationException) throw it
                    Timber.e(it, "Saving a backup failed")
                    backupResult.value = BackupResult.Failed
                    return@launch
                }

                sharedPrefs.putBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, true)
                kissosContext.dataBackupCompleted = true
                val now = Instant.now()
                sharedPrefs.putLong(SharedPrefs.LAST_BACKUP_AT, now.toEpochMilli())
                lastBackupAt.value = now
                backupResult.value = BackupResult.Saved(fileUri)
            }
        }
    }

    private fun setTheme(theme: Theme) {
        viewModelScope.launch {
            updateSettingsAct(settingsAct.getSettings().copy(theme = theme))
            kissosContext.switchTheme(theme)
            currentTheme.value = theme
        }
    }

    private fun setColors(color: AppColor, phoneColors: Boolean) {
        sharedPrefs.putString(SharedPrefs.APP_COLOR, color.key)
        sharedPrefs.putBoolean(SharedPrefs.PHONE_COLORS, phoneColors)
        kissosContext.switchColors(color, phoneColors)
    }

    private fun setLockApp(lock: Boolean) {
        lockApp.value = lock

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.APP_LOCK_ENABLED, lock)
            refreshWidget(WalletBalanceWidgetReceiver::class.java)
        }
    }

    private fun setWidgetAmountsWhenLocked(show: Boolean) {
        widgetAmountsWhenLocked.value = show

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED, show)
            refreshWidget(WalletBalanceWidgetReceiver::class.java)
        }
    }

    private fun setShowNotifications(notificationsShow: Boolean) {
        showNotifications.value = notificationsShow

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.SHOW_NOTIFICATIONS, notificationsShow)
        }
    }

    private fun setHideCurrentBalance(hideBalance: Boolean) {
        hideCurrentBalance.value = hideBalance

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, hideBalance)
        }
    }

    private fun setHideIncome(isHideIncome: Boolean) {
        hideIncome.value = isHideIncome

        viewModelScope.launch {
            sharedPrefs.putBoolean(SharedPrefs.HIDE_INCOME, isHideIncome)
        }
    }

    private fun setTransfersAsIncomeExpense(setTransfersAsIncomeExpense: Boolean) {
        treatTransfersAsIncomeExpense.value = setTransfersAsIncomeExpense

        viewModelScope.launch {
            sharedPrefs.putBoolean(
                SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE,
                treatTransfersAsIncomeExpense.value
            )
        }
    }

    private fun setStartDateOfMonth(startDate: Int) {
        viewModelScope.launch {
            when (val res = updateStartDayOfMonthAct(startDate)) {
                is Res.Err -> {}
                is Res.Ok -> {
                    startDateOfMonth.intValue = res.data
                }
            }
        }
    }

    private fun deleteAllUserData() {
        viewModelScope.launch {
            logout()
        }
    }

    private fun logout() {
        viewModelScope.launch {
            logoutLogic.logout()
        }
    }
}
