package com.spgrvl.kissos.banknotifications

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentNotifications
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.PaymentChoice
import com.spgrvl.kissos.domain.banknotification.PaymentDraft
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@Immutable
data class DetectedPaymentsState(
    val loading: Boolean,
    /** What the user searches for; only the payments that match it are in the lists. */
    val query: String,
    /** How many wait, also those that don't match the search. */
    val waitingCount: Int,
    val waiting: ImmutableList<DetectedPaymentUi>,
    /** What happened to the latest ones, so the user can see what Kissos did. */
    val recent: ImmutableList<DetectedPaymentUi>,
    val accounts: ImmutableList<AccountChoice>,
    val categories: ImmutableList<CategoryChoice>,
)

@Immutable
@Suppress("DataClassTypedIDs")
data class AccountChoice(val id: UUID, val name: String, val currency: String)

@Immutable
@Suppress("DataClassTypedIDs")
data class CategoryChoice(val id: UUID, val name: String)

@Immutable
@Suppress("DataClassTypedIDs")
data class DetectedPaymentUi(
    val id: UUID,
    /** E.g. "€24.62 · Test Pharmacy" */
    val title: String,
    /** E.g. "€24.62" */
    val money: String,
    val payee: String?,
    val amount: Double,
    val currency: String,
    /** What adding it fills in; the user can pick others. */
    val accountId: UUID?,
    val categoryId: UUID?,
    /** Whether it's money spent, not received. */
    val isExpense: Boolean,
    /** E.g. "Revolut · 21 Nov 2026, 14:02" */
    val details: String,
    val status: DetectedPaymentStatus,
    val canAddDirectly: Boolean,
    /** Whether it looks the same as another purchase, and the user has to say if it is. */
    val maybeSame: Boolean,
    /** Whether it can be added as it is when it isn't the same. */
    val canAddAsNew: Boolean,
    /** Why it can't be added with one tap, e.g. it needs an account. */
    val reason: String?,
    /** For an account debit matched to an earlier payment: when that payment was, e.g. "21 Nov 2026, 14:47". */
    val matchedPaymentTime: String?,
    /** What Kissos read from the notification, for a report to support. Not translated. */
    val reportDetails: String,
    /** What a search looks in. */
    val searchable: String,
)

@Suppress("DataClassTypedIDs")
sealed interface DetectedPaymentsEvent {
    /** @param asNew the user said it isn't the purchase it looks the same as. */
    data class Add(
        val id: UUID,
        val account: UUID,
        val category: UUID?,
        val asNew: Boolean,
    ) : DetectedPaymentsEvent

    /** The user went through the list: [add] are their expenses, [dismiss] aren't. */
    data class AddAll(
        val add: ImmutableList<UUID>,
        val dismiss: ImmutableList<UUID>,
        /** The category the user picked for some of them. */
        val categories: ImmutableMap<UUID, UUID>,
    ) : DetectedPaymentsEvent
    data class MarkSame(val id: UUID) : DetectedPaymentsEvent
    data class Edit(val id: UUID) : DetectedPaymentsEvent
    data class Dismiss(val id: UUID) : DetectedPaymentsEvent
    data class Undo(val id: UUID) : DetectedPaymentsEvent
    data class Search(val query: String) : DetectedPaymentsEvent
}

@Stable
@HiltViewModel
class DetectedPaymentsViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val dao: BankNotificationDao,
    private val payments: DetectedPayments,
    private val refresher: DetectedPaymentRefresher,
    private val prefs: BankNotificationPrefs,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val nav: Navigation,
    private val timeConverter: TimeConverter,
    dispatchers: DispatchersProvider,
) : ComposeViewModel<DetectedPaymentsState, DetectedPaymentsEvent>() {

    private val query = MutableStateFlow("")

    /**
     * One query for both lists, so a payment that's just been handled is never in both at once. A search looks in
     * all the handled ones; otherwise only the latest are prepared.
     */
    private val lists = combine(
        dao.observeAllPayments(),
        query.map { it.isNotBlank() }.distinctUntilChanged(),
        // An account picked for a card also fills in its other payments
        prefs.apps,
    ) { all, searching, _ ->
        val (waiting, handled) = all.partition { it.status == DetectedPaymentStatus.NEW }
        Lists(
            waiting = waiting.map { toUi(it) },
            recent = (if (searching) handled else handled.take(RECENT_LIMIT)).map { toUi(it) },
            accounts = accountRepository.findAll()
                .map { AccountChoice(it.id.value, it.name.value, it.asset.code) }
                .toImmutableList(),
            categories = categoryRepository.findAll()
                .map { CategoryChoice(it.id.value, it.name.value) }
                .toImmutableList(),
        )
    }

    private val state = combine(lists, query) { lists, query ->
        DetectedPaymentsState(
            loading = false,
            query = query,
            waitingCount = lists.waiting.size,
            waiting = lists.waiting.filter { matchesSearch(it.searchable, query) }.toImmutableList(),
            recent = lists.recent.filter { matchesSearch(it.searchable, query) }.toImmutableList(),
            accounts = lists.accounts,
            categories = lists.categories,
        )
    }.flowOn(dispatchers.io)

    @Composable
    override fun uiState(): DetectedPaymentsState {
        val query by query.collectAsState()
        val state by state.collectAsState(
            DetectedPaymentsState(
                loading = true,
                query = query,
                waitingCount = 0,
                waiting = persistentListOf(),
                recent = persistentListOf(),
                accounts = persistentListOf(),
                categories = persistentListOf(),
            )
        )
        return state
    }

    override fun onEvent(event: DetectedPaymentsEvent) {
        if (event is DetectedPaymentsEvent.Search) {
            query.value = event.query
            return
        }
        viewModelScope.launch {
            when (event) {
                is DetectedPaymentsEvent.Search -> Unit
                is DetectedPaymentsEvent.Add -> add(event)
                is DetectedPaymentsEvent.AddAll -> addAll(event)
                is DetectedPaymentsEvent.MarkSame -> if (payments.markSame(event.id)) cancelNotification(event.id)
                is DetectedPaymentsEvent.Edit -> nav.navigateTo(
                    EditTransactionScreen(
                        initialTransactionId = null,
                        type = TransactionType.EXPENSE,
                        detectedPaymentId = event.id,
                    )
                )

                is DetectedPaymentsEvent.Dismiss -> {
                    payments.dismiss(event.id)
                    cancelNotification(event.id)
                }

                is DetectedPaymentsEvent.Undo -> payments.undo(event.id)
            }
            refresher.refresh()
        }
    }

    private suspend fun add(event: DetectedPaymentsEvent.Add) {
        val account = accountRepository.findById(AccountId(event.account)) ?: return
        val card = payments.find(event.id)?.sourcePackage
        val choice = PaymentChoice(account, event.category?.let(::CategoryId))
        if (!payments.add(event.id, asNew = event.asNew, choice = choice)) return
        cancelNotification(event.id)
        // The first account picked for a card is where its next payments go too
        prefs.updateApps { apps ->
            apps.map {
                if (it.packageName == card && it.account == null) {
                    it.copy(accountId = event.account.toString())
                } else {
                    it
                }
            }
        }
    }

    private suspend fun addAll(event: DetectedPaymentsEvent.AddAll) {
        event.add.forEach {
            // The user saw them together, so two of the same amount are two purchases
            val choice = event.categories[it]?.let { category -> choice(it, category) }
            if (payments.add(it, asNew = true, choice = choice)) cancelNotification(it)
        }
        event.dismiss.forEach {
            payments.dismiss(it)
            cancelNotification(it)
        }
    }

    private suspend fun choice(payment: UUID, category: UUID): PaymentChoice? = payments.find(payment)
        ?.let { payments.draft(it).account }
        ?.let { PaymentChoice(it, CategoryId(category)) }

    private fun cancelNotification(id: UUID): Unit = DetectedPaymentNotifications.cancel(context, id)

    private suspend fun toUi(payment: DetectedPaymentEntity): DetectedPaymentUi {
        val draft = payments.draft(payment)
        val app = SupportedBankApps.label(context, payment.sourcePackage)
        val money = DetectedPaymentNotifier.money(AppLanguage.localized(context), payment)
        val title = listOfNotNull(money, draft.title).joinToString(" · ")
        val details = listOf(app, time(payment)).joinToString(" · ")
        // Also without a thousands separator, and with the shop's name as the bank writes it
        val amount = String.format(Locale.ROOT, "%.2f", payment.amount)
        return DetectedPaymentUi(
            id = payment.id,
            title = title,
            money = money,
            payee = draft.title,
            amount = payment.amount,
            currency = payment.currency,
            accountId = draft.account?.id?.value,
            categoryId = draft.categoryId?.value,
            isExpense = payment.direction == PaymentDraft.OUT,
            details = details,
            status = payment.status,
            canAddDirectly = draft.canAddDirectly,
            maybeSame = draft.sameAs != null,
            canAddAsNew = draft.canAddAsNew,
            reason = DetectedPaymentNotifier.reason(AppLanguage.localized(context), draft)
                .takeIf { payment.status == DetectedPaymentStatus.NEW },
            matchedPaymentTime = payment.matchedPaymentId?.let { dao.findPayment(it) }?.let(::time),
            reportDetails = listOf(
                "$app (${payment.sourcePackage}) · ${payment.postedAt}",
                "${payment.amount} ${payment.currency} · ${payment.payee ?: "-"} · ${payment.direction}",
                "${payment.kind} · ${payment.status}",
            ).joinToString("\n"),
            searchable = "$title $details $amount ${payment.payee.orEmpty()}".forSearch(),
        )
    }

    private fun time(payment: DetectedPaymentEntity): String =
        // Made each time, so it follows the app's language when it changes while this screen is open
        with(timeConverter) { payment.postedAt.toLocalDateTime() }
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))

    private data class Lists(
        val waiting: List<DetectedPaymentUi>,
        val recent: List<DetectedPaymentUi>,
        val accounts: ImmutableList<AccountChoice>,
        val categories: ImmutableList<CategoryChoice>,
    )

    private companion object {
        const val RECENT_LIMIT = 30
    }
}

@Suppress("LongParameterList")
private fun previewPayment(
    amount: Double,
    payee: String,
    details: String,
    status: DetectedPaymentStatus,
    accountId: UUID?,
    categoryId: UUID?,
    reason: String?,
): DetectedPaymentUi {
    val money = String.format(Locale.ROOT, "%.2f €", amount)
    return DetectedPaymentUi(
        id = UUID.nameUUIDFromBytes(payee.toByteArray()),
        title = "$money · $payee",
        money = money,
        payee = payee,
        amount = amount,
        currency = "EUR",
        accountId = accountId,
        categoryId = categoryId,
        isExpense = true,
        details = details,
        status = status,
        canAddDirectly = reason == null && accountId != null,
        maybeSame = reason != null,
        canAddAsNew = accountId != null,
        reason = reason,
        matchedPaymentTime = null,
        reportDetails = "",
        searchable = "",
    )
}

private val previewAccount = AccountChoice(UUID(0, 1), "Card", "EUR")
private val previewCategory = CategoryChoice(UUID(0, 2), "Groceries")

/** @param count how many wait: one by one up to 4, a list from 5 */
internal fun previewPaymentsState(count: Int, maybeSame: Boolean = false): DetectedPaymentsState {
    val payments = List(count) { index ->
        previewPayment(
            amount = 24.62 + index,
            payee = "Test Shop ${index + 1}",
            details = "Revolut · 21 Nov 2026, 14:0$index",
            status = DetectedPaymentStatus.NEW,
            accountId = previewAccount.id.takeIf { index != 1 },
            categoryId = previewCategory.id.takeIf { index % 2 == 0 },
            reason = "Looks like one you already have: Test Shop · 21 Nov, 13:38"
                .takeIf { maybeSame && index == 0 },
        )
    }
    return DetectedPaymentsState(
        loading = false,
        query = "",
        waitingCount = count,
        waiting = payments.toImmutableList(),
        recent = persistentListOf(
            previewPayment(
                amount = 8.80,
                payee = "Pizza Test",
                details = "Magenta Pay · 20 Nov 2026, 21:02",
                status = DetectedPaymentStatus.ADDED,
                accountId = previewAccount.id,
                categoryId = null,
                reason = null,
            )
        ),
        accounts = persistentListOf(previewAccount),
        categories = persistentListOf(previewCategory),
    )
}
