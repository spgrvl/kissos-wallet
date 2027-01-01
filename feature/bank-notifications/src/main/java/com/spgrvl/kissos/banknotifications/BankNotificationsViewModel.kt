package com.spgrvl.kissos.banknotifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.banknotifications.parse.BankNotificationParsers
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CurrencyRepository
import com.spgrvl.kissos.domain.banknotification.BankApp
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.EmailApps
import com.spgrvl.kissos.domain.banknotification.EmailCards
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.wallet.ui.theme.Purple
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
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
    /** The user's cards. */
    val cards: ImmutableList<BankCardUi>,
    /** The other cards Kissos can read: the ones with their app on this phone first. */
    val otherCards: ImmutableList<BankCardUi>,
    /** The apps that show the user's emails. */
    val emailApps: ImmutableList<InstalledApp>,
    /** Apps Kissos can't read yet. Null while they're being read, which can take seconds. */
    val unsupportedApps: ImmutableList<InstalledApp>?,
    val accounts: ImmutableList<AccountChoice>,
    val waitingCount: Int,
    val keepUnparsed: Boolean,
    val unparsedCount: Int,
    /** How many may be payments but weren't recognised. */
    val unreadCount: Int,
)

internal fun BankNotificationsState.card(id: String): BankCardUi? = (cards + otherCards).find { it.id == id }

/** A bank app or, if it's [byEmail], a card that's read from emails. */
@Immutable
@Suppress("DataClassTypedIDs")
data class BankCardUi(
    val id: String,
    val name: String,
    val supported: Boolean,
    val byEmail: Boolean,
    /** Whether its app is on this phone; true for the ones read from emails. */
    val installed: Boolean,
    val account: AccountChoice?,
    val autoAdd: Boolean,
    val emailApp: InstalledApp?,
    /** What Kissos kept from it, the latest first. */
    val kept: ImmutableList<KeptPayment>,
)

@Immutable
data class KeptPayment(val title: String, val time: String)

@Immutable
data class InstalledApp(val packageName: String, val label: String)

@Suppress("DataClassTypedIDs")
sealed interface BankNotificationsEvent {
    data class SetEnabled(val enabled: Boolean) : BankNotificationsEvent
    data object Resumed : BankNotificationsEvent

    /**
     * The user set up a card, after reading what Kissos does.
     *
     * @param account where its expenses go; null for a new one with the card's name
     */
    data class SetUpCard(val id: String, val emailApp: String?, val account: UUID?) : BankNotificationsEvent
    data class RemoveCard(val id: String) : BankNotificationsEvent
    data class SetAccount(val id: String, val account: UUID?) : BankNotificationsEvent
    data class SetAutoAdd(val id: String, val autoAdd: Boolean) : BankNotificationsEvent
    data class SetEmailApp(val id: String, val emailApp: String) : BankNotificationsEvent
    data class SetKeepUnparsed(val keep: Boolean) : BankNotificationsEvent
    data object ClearUnread : BankNotificationsEvent
}

@Stable
@HiltViewModel
class BankNotificationsViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val prefs: BankNotificationPrefs,
    private val dao: BankNotificationDao,
    private val accountRepository: AccountRepository,
    private val currencyRepository: CurrencyRepository,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val dispatchers: DispatchersProvider,
) : ComposeViewModel<BankNotificationsState, BankNotificationsEvent>() {
    private var accessGranted by mutableStateOf(ListenerAccess.isGranted(context))
    private val mayBeRestricted = ListenerAccess.mayBeRestricted(context)
    private var phone by mutableStateOf<PhoneApps?>(null)

    /** All together, so the screen never shows the feature as off, or without its cards, while it's loading. */
    private val settings: Flow<Settings> = combine(
        combine(prefs.enabled, prefs.keepUnparsed, ::Pair),
        prefs.apps,
        dao.observeAllPayments(),
        combine(
            dao.observeUnparsed(),
            prefs.unread(timeProvider.utcNow() - BankNotificationProcessor.KEEP_UNPARSED),
        ) { unparsed, unread -> unparsed.size to unread.size },
    ) { (enabled, keepUnparsed), cards, payments, (unparsed, unread) ->
        val accounts = accountRepository.findAll().map { AccountChoice(it.id.value, it.name.value, it.asset.code) }
        val picked = cards.map { it.packageName }.toSet()
        Settings(
            enabled = enabled,
            keepUnparsed = keepUnparsed,
            cards = cards.map { toUi(it, accounts, payments) },
            otherCards = (SupportedBankApps.packages + EmailCards.all.map { it.id })
                .filter { it !in picked }
                .map { toUi(BankApp(packageName = it), accounts, payments) }
                .sortedByDescending { it.installed && !it.byEmail },
            accounts = accounts,
            waitingCount = payments.count { it.status == DetectedPaymentStatus.NEW },
            unparsedCount = unparsed,
            unreadCount = unread,
        )
    }.flowOn(dispatchers.io)

    @Composable
    override fun uiState(): BankNotificationsState {
        LaunchedEffect(Unit) {
            // Reads the name of every app on the phone, so never on the main thread
            if (phone == null) phone = withContext(dispatchers.io) { phoneApps() }
        }
        val loaded by settings.collectAsState(null)
        val cards = loaded?.cards.orEmpty()

        return BankNotificationsState(
            loading = loaded == null,
            enabled = loaded?.enabled ?: false,
            accessGranted = accessGranted,
            mayBeRestricted = mayBeRestricted,
            cards = cards.toImmutableList(),
            otherCards = loaded?.otherCards.orEmpty().toImmutableList(),
            emailApps = phone?.email.orEmpty().toImmutableList(),
            unsupportedApps = phone?.unsupported
                ?.filter { app -> cards.none { it.id == app.packageName } }
                ?.toImmutableList(),
            accounts = loaded?.accounts.orEmpty().toImmutableList(),
            waitingCount = loaded?.waitingCount ?: 0,
            keepUnparsed = loaded?.keepUnparsed ?: false,
            unparsedCount = loaded?.unparsedCount ?: 0,
            unreadCount = loaded?.unreadCount ?: 0,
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

                is BankNotificationsEvent.SetUpCard -> setUp(event)
                is BankNotificationsEvent.RemoveCard -> prefs.updateApps { cards ->
                    cards.filterNot { it.packageName == event.id }
                }

                is BankNotificationsEvent.SetAccount ->
                    update(event.id) { it.copy(accountId = event.account?.toString()) }

                is BankNotificationsEvent.SetAutoAdd -> update(event.id) { it.copy(autoAdd = event.autoAdd) }
                is BankNotificationsEvent.SetEmailApp -> update(event.id) {
                    // The emails already in the other app aren't read
                    it.copy(emailApp = event.emailApp, addedAt = timeProvider.utcNow().toEpochMilli())
                }

                BankNotificationsEvent.ClearUnread -> prefs.clearUnread(timeProvider.utcNow())
                is BankNotificationsEvent.SetKeepUnparsed -> {
                    prefs.setKeepUnparsed(event.keep)
                    if (!event.keep) dao.deleteAllUnparsed()
                }
            }
        }
    }

    private suspend fun update(id: String, transform: (BankApp) -> BankApp) {
        prefs.updateApps { cards -> cards.map { if (it.packageName == id) transform(it) else it } }
    }

    private suspend fun setUp(event: BankNotificationsEvent.SetUpCard) {
        val supported = event.id in BankNotificationParsers.supportedPackages
        val account = event.account ?: if (supported) createAccount(event.id) else null
        val card = BankApp(
            packageName = event.id,
            accountId = account?.toString(),
            autoAdd = false,
            addedAt = timeProvider.utcNow().toEpochMilli(),
            emailApp = event.emailApp,
        )
        prefs.updateApps { cards -> cards.filterNot { it.packageName == event.id } + card }
        // An app Kissos can't read yet is only added to send us an example of its notifications
        if (!supported) prefs.setKeepUnparsed(true)
        if (!prefs.enabled.first()) setEnabled(true) else ListenerAccess.startListening(context)
    }

    private suspend fun createAccount(cardId: String): UUID? {
        val name = NotBlankTrimmedString.from(SupportedBankApps.label(context, cardId)).getOrNull() ?: return null
        val account = Account(
            id = AccountId(UUID.randomUUID()),
            name = name,
            asset = currencyRepository.getBaseCurrency(),
            color = ColorInt(Purple.toArgb()),
            icon = null,
            includeInBalance = true,
            orderNum = accountRepository.findMaxOrderNum() + 1,
        )
        accountRepository.save(account)
        return account.id.value
    }

    private suspend fun setEnabled(enabled: Boolean) {
        prefs.setEnabled(enabled, timeProvider.utcNow())
        if (enabled) {
            ListenerAccess.startListening(context)
        } else {
            prefs.setKeepUnparsed(false)
            dao.deleteAllUnparsed()
        }
    }

    private fun toUi(
        card: BankApp,
        accounts: List<AccountChoice>,
        payments: List<DetectedPaymentEntity>,
    ): BankCardUi {
        val byEmail = EmailCards.isEmailCard(card.packageName)
        return BankCardUi(
            id = card.packageName,
            name = SupportedBankApps.label(context, card.packageName),
            supported = card.packageName in BankNotificationParsers.supportedPackages,
            byEmail = byEmail,
            installed = byEmail || context.packageManager.getLaunchIntentForPackage(card.packageName) != null,
            account = accounts.find { it.id == card.account },
            autoAdd = card.autoAdd,
            emailApp = card.emailApp?.let { InstalledApp(it, SupportedBankApps.label(context, it)) },
            kept = payments.filter { it.sourcePackage == card.packageName }.take(KEPT_SHOWN).map(::toKept)
                .toImmutableList(),
        )
    }

    private fun toKept(payment: DetectedPaymentEntity): KeptPayment = KeptPayment(
        title = listOfNotNull(
            DetectedPaymentNotifier.money(AppLanguage.localized(context), payment),
            payment.payee,
        ).joinToString(" · "),
        time = with(timeConverter) { payment.postedAt.toLocalDateTime() }
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)),
    )

    private fun phoneApps(): PhoneApps {
        val packageManager = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
        val writeEmail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        val emailPackages = EmailApps.packages +
            packageManager.queryIntentActivities(writeEmail, 0).map { it.activityInfo.packageName }
        val (email, others) = apps.partition { it.packageName in emailPackages }
        return PhoneApps(
            email = email,
            unsupported = others.filter { it.packageName !in BankNotificationParsers.supportedPackages },
        )
    }

    private data class PhoneApps(val email: List<InstalledApp>, val unsupported: List<InstalledApp>)

    private data class Settings(
        val enabled: Boolean,
        val keepUnparsed: Boolean,
        val cards: List<BankCardUi>,
        val otherCards: List<BankCardUi>,
        val accounts: List<AccountChoice>,
        val waitingCount: Int,
        val unparsedCount: Int,
        val unreadCount: Int,
    )

    private companion object {
        const val KEPT_SHOWN = 20
    }
}

/** A card that isn't set up. */
internal fun newCard(
    id: String,
    name: String,
    byEmail: Boolean = false,
    installed: Boolean = true,
): BankCardUi = BankCardUi(
    id = id,
    name = name,
    supported = true,
    byEmail = byEmail,
    installed = installed,
    account = null,
    autoAdd = false,
    emailApp = null,
    kept = persistentListOf(),
)

internal val previewState = BankNotificationsState(
    loading = false,
    enabled = true,
    accessGranted = true,
    mayBeRestricted = false,
    cards = persistentListOf(
        newCard("com.revolut.revolut", "Revolut"),
        newCard("up", "Up Hellas", byEmail = true).copy(
            account = AccountChoice(UUID(0, 1), "Up Hellas", "EUR"),
            emailApp = InstalledApp(EmailApps.GMAIL, "Gmail"),
            kept = persistentListOf(KeptPayment("9,50 € · Test Cafe", "26 Dec 2026, 12:33")),
        ),
    ),
    otherCards = persistentListOf(
        newCard("gr.payzy", "Magenta Pay"),
        newCard("com.EurobankEFG", "Eurobank", installed = false),
    ),
    emailApps = persistentListOf(InstalledApp(EmailApps.GMAIL, "Gmail")),
    unsupportedApps = persistentListOf(),
    accounts = persistentListOf(AccountChoice(UUID(0, 1), "Card", "EUR")),
    waitingCount = 2,
    keepUnparsed = false,
    unparsedCount = 12,
    unreadCount = 3,
)
