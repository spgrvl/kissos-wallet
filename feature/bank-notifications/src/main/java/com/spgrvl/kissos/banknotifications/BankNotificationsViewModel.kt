package com.spgrvl.kissos.banknotifications

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.banknotifications.parse.BankNotificationParsers
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.domain.banknotification.BankApp
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.legacy.legacy.ui.theme.components.OptionUi
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

@Immutable
data class BankNotificationsState(
    /** What the user set isn't known yet, so nothing can be shown or changed. */
    val loading: Boolean,
    val enabled: Boolean,
    /** Whether the system lets Kissos read notifications; checked again whenever the screen resumes. */
    val accessGranted: Boolean,
    /** Whether Kissos was installed from an APK file, so Android may first ask to allow restricted settings. */
    val mayBeRestricted: Boolean,
    val apps: ImmutableList<BankAppUi>,
    /** Apps the user can add: the supported ones first. Null while they're being read, which can take seconds. */
    val installedApps: ImmutableList<InstalledApp>?,
    val accounts: ImmutableList<OptionUi>,
    val waitingCount: Int,
    val keepUnparsed: Boolean,
    val unparsedCount: Int,
    /** Supported apps on this phone that turning the feature on adds, while the user hasn't picked any. */
    val foundApps: ImmutableList<String>,
)

@Immutable
data class BankAppUi(
    val packageName: String,
    val label: String,
    val supported: Boolean,
    val account: UUID?,
    val accountName: String?,
    val autoAdd: Boolean,
)

@Immutable
data class InstalledApp(val packageName: String, val label: String, val supported: Boolean)

sealed interface BankNotificationsEvent {
    /** The user turned the feature on (after reading what it does) or off. */
    data class SetEnabled(val enabled: Boolean) : BankNotificationsEvent
    data object Resumed : BankNotificationsEvent
    data class AddApp(val packageName: String) : BankNotificationsEvent
    data class RemoveApp(val packageName: String) : BankNotificationsEvent
    data class SaveApp(val packageName: String, val account: UUID?, val autoAdd: Boolean) : BankNotificationsEvent
    data class SetKeepUnparsed(val keep: Boolean) : BankNotificationsEvent
}

@Stable
@HiltViewModel
class BankNotificationsViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val prefs: BankNotificationPrefs,
    private val dao: BankNotificationDao,
    private val accountRepository: AccountRepository,
    private val timeProvider: TimeProvider,
    private val dispatchers: DispatchersProvider,
) : ComposeViewModel<BankNotificationsState, BankNotificationsEvent>() {
    private var accessGranted by mutableStateOf(ListenerAccess.isGranted(context))
    private val mayBeRestricted = ListenerAccess.mayBeRestricted(context)
    private var installedApps by mutableStateOf<List<InstalledApp>?>(null)
    private var foundApps by mutableStateOf<List<String>>(emptyList())

    /** All together, so the screen never shows the feature as off, or without its apps, while it's loading. */
    private val settings: Flow<Settings> = combine(
        combine(prefs.enabled, prefs.keepUnparsed, ::Pair),
        prefs.apps,
        flow { emit(accountRepository.findAll()) },
        dao.observePayments(DetectedPaymentStatus.NEW).map { it.size },
        dao.observeUnparsed().map { it.size },
    ) { (enabled, keepUnparsed), apps, accounts, waiting, unparsed ->
        Settings(
            enabled = enabled,
            keepUnparsed = keepUnparsed,
            apps = apps.map { toUi(it, accounts) }.toImmutableList(),
            accounts = accounts.map { OptionUi(it.id.value, it.name.value, it.color.value) }.toImmutableList(),
            waitingCount = waiting,
            unparsedCount = unparsed,
        )
    }.flowOn(dispatchers.io)

    @Composable
    override fun uiState(): BankNotificationsState {
        LaunchedEffect(Unit) {
            // Reads the name of every app on the phone, so never on the main thread
            withContext(dispatchers.io) {
                foundApps = SupportedBankApps.installed(context).map { SupportedBankApps.label(context, it) }
                installedApps = launcherApps()
            }
        }
        val loaded by settings.collectAsState(null)
        val apps = loaded?.apps ?: persistentListOf()

        return BankNotificationsState(
            loading = loaded == null,
            enabled = loaded?.enabled ?: false,
            accessGranted = accessGranted,
            mayBeRestricted = mayBeRestricted,
            apps = apps,
            installedApps = installedApps
                ?.filter { app -> apps.none { it.packageName == app.packageName } }
                ?.toImmutableList(),
            accounts = loaded?.accounts ?: persistentListOf(),
            waitingCount = loaded?.waitingCount ?: 0,
            keepUnparsed = loaded?.keepUnparsed ?: false,
            unparsedCount = loaded?.unparsedCount ?: 0,
            foundApps = if (apps.isEmpty()) foundApps.toImmutableList() else persistentListOf(),
        )
    }

    override fun onEvent(event: BankNotificationsEvent) {
        viewModelScope.launch {
            when (event) {
                is BankNotificationsEvent.SetEnabled -> setEnabled(event.enabled)
                BankNotificationsEvent.Resumed -> {
                    accessGranted = ListenerAccess.isGranted(context)
                    if (prefs.enabled.first()) ListenerAccess.rebind(context)
                }
                is BankNotificationsEvent.AddApp -> prefs.updateApps {
                    it + BankApp(
                        packageName = event.packageName,
                        accountId = null,
                        autoAdd = false,
                        addedAt = timeProvider.utcNow().toEpochMilli(),
                    )
                }
                is BankNotificationsEvent.RemoveApp -> prefs.updateApps { apps ->
                    apps.filterNot { it.packageName == event.packageName }
                }

                is BankNotificationsEvent.SaveApp -> prefs.updateApps { apps ->
                    apps.map {
                        if (it.packageName == event.packageName) {
                            it.copy(accountId = event.account?.toString(), autoAdd = event.autoAdd)
                        } else {
                            it
                        }
                    }
                }

                is BankNotificationsEvent.SetKeepUnparsed -> {
                    prefs.setKeepUnparsed(event.keep)
                    if (!event.keep) dao.deleteAllUnparsed()
                }
            }
        }
    }

    private suspend fun setEnabled(enabled: Boolean) {
        prefs.setEnabled(enabled, timeProvider.utcNow())
        if (enabled) {
            val found = SupportedBankApps.installed(context)
            prefs.updateApps { apps ->
                apps.ifEmpty {
                    found.map { BankApp(packageName = it, addedAt = timeProvider.utcNow().toEpochMilli()) }
                }
            }
            ListenerAccess.startListening(context)
        } else {
            prefs.setKeepUnparsed(false)
            dao.deleteAllUnparsed()
        }
    }

    private fun toUi(app: BankApp, accounts: List<Account>): BankAppUi {
        val account = accounts.find { it.id.value == app.account }
        return BankAppUi(
            packageName = app.packageName,
            label = SupportedBankApps.label(context, app.packageName),
            supported = app.packageName in BankNotificationParsers.supportedPackages,
            account = account?.id?.value,
            accountName = account?.name?.value,
            autoAdd = app.autoAdd,
        )
    }

    private fun launcherApps(): List<InstalledApp> {
        val packageManager = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { (packageName, _) -> packageName != context.packageName }
            .distinctBy { it.first }
            .map { (packageName, label) ->
                InstalledApp(packageName, label, packageName in BankNotificationParsers.supportedPackages)
            }
            .sortedWith(compareBy<InstalledApp> { !it.supported }.thenBy { it.label.lowercase() })
    }

    private data class Settings(
        val enabled: Boolean,
        val keepUnparsed: Boolean,
        val apps: ImmutableList<BankAppUi>,
        val accounts: ImmutableList<OptionUi>,
        val waitingCount: Int,
        val unparsedCount: Int,
    )
}

internal val previewState = BankNotificationsState(
    loading = false,
    enabled = true,
    accessGranted = true,
    mayBeRestricted = false,
    apps = persistentListOf(
        BankAppUi("com.revolut.revolut", "Revolut", true, null, "Revolut", true),
        BankAppUi("gr.payzy", "Magenta Pay", true, null, null, false),
    ),
    installedApps = persistentListOf(),
    accounts = persistentListOf(),
    waitingCount = 2,
    keepUnparsed = false,
    unparsedCount = 12,
    foundApps = persistentListOf(),
)
