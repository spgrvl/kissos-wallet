package com.spgrvl.kissos.banknotifications

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.UnparsedNotificationEntity
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import javax.inject.Inject

@Immutable
data class UnrecognisedNotificationsState(
    val loading: Boolean,
    val query: String,
    /** The ones that match the search, the latest first. */
    val notifications: ImmutableList<UnparsedUi>,
)

@Immutable
@Suppress("DataClassTypedIDs")
data class UnparsedUi(
    val id: UUID,
    val packageName: String,
    val app: String,
    val time: String,
    val text: String,
    /** What a search looks in. */
    val searchable: String,
)

sealed interface UnrecognisedNotificationsEvent {
    data class Search(val query: String) : UnrecognisedNotificationsEvent
}

@Stable
@HiltViewModel
class UnrecognisedNotificationsViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    dao: BankNotificationDao,
    dispatchers: DispatchersProvider,
) : ComposeViewModel<UnrecognisedNotificationsState, UnrecognisedNotificationsEvent>() {
    private val query = MutableStateFlow("")

    private val state = combine(dao.observeUnparsed().map(::toUi), query) { notifications, query ->
        UnrecognisedNotificationsState(
            loading = false,
            query = query,
            notifications = notifications.filter { matchesSearch(it.searchable, query) }.toImmutableList(),
        )
    }.flowOn(dispatchers.io)

    @Composable
    override fun uiState(): UnrecognisedNotificationsState {
        val query by query.collectAsState()
        val state by state.collectAsState(
            UnrecognisedNotificationsState(loading = true, query = query, notifications = persistentListOf())
        )
        return state
    }

    override fun onEvent(event: UnrecognisedNotificationsEvent) {
        when (event) {
            is UnrecognisedNotificationsEvent.Search -> query.value = event.query
        }
    }

    private fun toUi(entities: List<UnparsedNotificationEntity>): List<UnparsedUi> {
        // Many notifications come from a few apps
        val labels = entities.map { it.sourcePackage }.distinct()
            .associateWith { SupportedBankApps.label(context, it) }
        return entities.map { entity ->
            val app = labels.getValue(entity.sourcePackage)
            val time = time(entity.postedAt)
            val text = listOfNotNull(entity.title, entity.text).joinToString("\n")
            UnparsedUi(
                id = entity.id,
                packageName = entity.sourcePackage,
                app = app,
                time = time,
                text = text,
                searchable = "$app $time $text".forSearch(),
            )
        }
    }

    private fun time(postedAt: Instant): String =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .format(postedAt.atZone(ZoneId.systemDefault()))
}
