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
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentNotifications
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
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
    val waiting: ImmutableList<DetectedPaymentUi>,
    /** What happened to the latest ones, so the user can see what Kissos did. */
    val recent: ImmutableList<DetectedPaymentUi>,
)

@Immutable
@Suppress("DataClassTypedIDs")
data class DetectedPaymentUi(
    val id: UUID,
    /** E.g. "€24.62 · Test Pharmacy" */
    val title: String,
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
    data class Add(val id: UUID) : DetectedPaymentsEvent
    data class AddAsNew(val id: UUID) : DetectedPaymentsEvent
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
    ) { all, searching ->
        val (waiting, handled) = all.partition { it.status == DetectedPaymentStatus.NEW }
        waiting.map { toUi(it) } to (if (searching) handled else handled.take(RECENT_LIMIT)).map { toUi(it) }
    }

    private val state = combine(lists, query) { (waiting, recent), query ->
        DetectedPaymentsState(
            loading = false,
            query = query,
            waiting = waiting.filter { matchesSearch(it.searchable, query) }.toImmutableList(),
            recent = recent.filter { matchesSearch(it.searchable, query) }.toImmutableList(),
        )
    }.flowOn(dispatchers.io)

    @Composable
    override fun uiState(): DetectedPaymentsState {
        val query by query.collectAsState()
        val state by state.collectAsState(
            DetectedPaymentsState(
                loading = true,
                query = query,
                waiting = persistentListOf(),
                recent = persistentListOf(),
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
                is DetectedPaymentsEvent.Add -> if (payments.add(event.id)) cancelNotification(event.id)
                is DetectedPaymentsEvent.AddAsNew ->
                    if (payments.add(event.id, asNew = true)) cancelNotification(event.id)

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

    private fun cancelNotification(id: UUID): Unit = DetectedPaymentNotifications.cancel(context, id)

    private suspend fun toUi(payment: DetectedPaymentEntity): DetectedPaymentUi {
        val draft = payments.draft(payment)
        val app = SupportedBankApps.label(context, payment.sourcePackage)
        val title = listOfNotNull(
            DetectedPaymentNotifier.money(AppLanguage.localized(context), payment),
            draft.title,
        ).joinToString(" · ")
        val details = listOf(app, time(payment)).joinToString(" · ")
        // Also without a thousands separator, and with the shop's name as the bank writes it
        val amount = String.format(Locale.ROOT, "%.2f", payment.amount)
        return DetectedPaymentUi(
            id = payment.id,
            title = title,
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

    private companion object {
        const val RECENT_LIMIT = 30
    }
}

internal val previewPaymentsState = DetectedPaymentsState(
    loading = false,
    query = "",
    waiting = persistentListOf(
        DetectedPaymentUi(
            UUID.randomUUID(),
            "€24.62 · Test Pharmacy",
            "Revolut · 21 Nov 2026, 14:02",
            DetectedPaymentStatus.NEW,
            canAddDirectly = true,
            maybeSame = false,
            canAddAsNew = true,
            reason = null,
            matchedPaymentTime = null,
            reportDetails = "",
            searchable = "",
        ),
        DetectedPaymentUi(
            UUID.randomUUID(),
            "€12.50 · Test Shop",
            "Magenta Pay · 21 Nov 2026, 13:40",
            DetectedPaymentStatus.NEW,
            canAddDirectly = false,
            maybeSame = true,
            canAddAsNew = true,
            reason = "Looks like one you already have: Test Shop · 21 Nov, 13:38",
            matchedPaymentTime = null,
            reportDetails = "",
            searchable = "",
        ),
    ),
    recent = persistentListOf(
        DetectedPaymentUi(
            UUID.randomUUID(),
            "€8.80 · Pizza Test",
            "Magenta Pay · 20 Nov 2026, 21:02",
            DetectedPaymentStatus.ADDED,
            canAddDirectly = false,
            maybeSame = false,
            canAddAsNew = true,
            reason = null,
            matchedPaymentTime = null,
            reportDetails = "",
            searchable = "",
        ),
    ),
)
