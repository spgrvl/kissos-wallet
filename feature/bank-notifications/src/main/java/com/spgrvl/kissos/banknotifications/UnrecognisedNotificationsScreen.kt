package com.spgrvl.kissos.banknotifications

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.api.LocalTimeConverter
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.UnrecognisedNotificationsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.InfoRow
import com.spgrvl.kissos.wallet.ui.theme.components.ListButton
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

/** The notifications Kissos kept because it couldn't read them, to find one and report it. */
@Composable
fun UnrecognisedNotificationsScreen() {
    val viewModel: UnrecognisedNotificationsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    state: UnrecognisedNotificationsState,
    onEvent: (UnrecognisedNotificationsEvent) -> Unit,
) {
    val context = LocalContext.current
    val nav = navigation()
    var reporting by remember { mutableStateOf<UnparsedUi?>(null) }
    var search by remember { mutableStateOf(selectEndTextFieldValue(state.query)) }
    ClearSearchOnLeave(UnrecognisedNotificationsScreen) { onEvent(UnrecognisedNotificationsEvent.Search("")) }

    Box(Modifier.fillMaxSize()) {
        MenuPage(title = stringResource(R.string.bank_notifications_unrecognised)) {
            if (state.loading) {
                item { Loading() }
                return@MenuPage
            }
            if (state.unread.isNotEmpty()) {
                unread(
                    state = state,
                    onAdd = { nav.navigateTo(EditTransactionScreen(null, TransactionType.EXPENSE)) },
                    onClear = {
                        onEvent(UnrecognisedNotificationsEvent.ClearUnread)
                        nav.onBackPressed()
                    },
                )
            }
            item { MenuSection(stringResource(R.string.unread_help)) }
            item {
                MenuSwitchRow(
                    icon = R.drawable.ic_vue_main_archive,
                    title = stringResource(R.string.unread_keep),
                    description = stringResource(R.string.unread_keep_description),
                    checked = state.keep,
                    onCheckedChange = { onEvent(UnrecognisedNotificationsEvent.SetKeep(it)) },
                )
            }
            if (state.canSearch) {
                item(key = "search") {
                    Spacer(Modifier.height(16.dp))
                    SearchInput(
                        searchQueryTextFieldValue = search,
                        hint = stringResource(R.string.search_notifications),
                        focus = false,
                        showClearIcon = search.text.isNotEmpty(),
                    ) {
                        search = it
                        onEvent(UnrecognisedNotificationsEvent.Search(it.text))
                    }
                }
                if (state.notifications.isEmpty()) {
                    item { NothingFound() }
                }
            }
            items(items = state.notifications, key = { it.id }) { notification ->
                KeptCard(
                    notification = notification,
                    onSend = { reporting = notification },
                    onDelete = { onEvent(UnrecognisedNotificationsEvent.Delete(notification.id)) },
                )
            }
        }

        ReportSheet(
            visible = reporting != null,
            title = stringResource(R.string.bank_notifications_report_title),
            texts = persistentListOf(stringResource(R.string.bank_notifications_report_confirm)),
            onDismiss = { reporting = null },
            onSend = {
                reporting?.let { report(context, it) }
                reporting = null
            },
        )
    }
}

private fun LazyListScope.unread(
    state: UnrecognisedNotificationsState,
    onAdd: () -> Unit,
    onClear: () -> Unit,
) {
    item { PageText(stringResource(R.string.unread_description), Modifier.padding(bottom = 4.dp)) }
    items(items = state.unread, key = { it.app }) { app ->
        val last = lastText(app.last)
        InfoRow(
            icon = R.drawable.ic_vue_money_card,
            title = app.app,
            description = if (app.count == 1) "1, $last" else stringResource(R.string.unread_last, app.count, last),
        )
    }
    item {
        PageText(
            text = stringResource(R.string.unread_missing),
            modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
            color = UI.colors.pureInverse,
        )
    }
    item { SecondButton(stringResource(R.string.unread_add), onAdd, Modifier.padding(horizontal = 24.dp)) }
    item { ListButton(stringResource(R.string.unread_clear), onClear) }
}

/** E.g. "today at 10:15". */
@Composable
private fun lastText(time: Instant): String {
    val local = with(LocalTimeConverter.current) { time.toLocalDateTime() }
    val today = LocalTimeProvider.current.localDateNow()
    val locale = LocalConfiguration.current.locales[0]
    val hour = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(local)
    return when (local.toLocalDate()) {
        today -> stringResource(R.string.today_at, hour)
        today.minusDays(1) -> stringResource(R.string.yesterday_at, hour)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(local)
    }
}

@Composable
private fun KeptCard(notification: UnparsedUi, onSend: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .background(UI.colors.medium, RoundedCornerShape(24.dp))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
    ) {
        Text(
            text = "${notification.app}, ${notification.time}",
            style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        )
        Text(text = notification.text, style = UI.typo.nB2.style(fontWeight = FontWeight.Normal))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            CardAction(stringResource(R.string.unread_send), onSend)
            CardAction(stringResource(R.string.delete), onDelete)
        }
    }
}

@Composable
private fun CardAction(text: String, onClick: () -> Unit) {
    TextButton(
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
    ) {
        Text(text = text, style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold))
    }
}

/** Emails it to support, or copies it when there's no email app. */
private fun report(context: Context, unparsed: UnparsedUi) {
    context.sendReport(
        subject = context.getString(R.string.bank_notifications_report_subject),
        body = context.getString(
            R.string.bank_notifications_report_body,
            unparsed.app,
            unparsed.packageName,
            unparsed.text,
            context.kissosVersion,
            androidVersion,
        ),
        copied = unparsed.text,
        noEmail = R.string.bank_notifications_report_no_email,
    )
}

@Preview
@Composable
private fun Preview() {
    UnrecognisedNotificationsUiTest(dark = false, keep = true)
}

/** For screenshot tests. */
@Composable
internal fun UnrecognisedNotificationsUiTest(dark: Boolean, keep: Boolean) {
    val kept = UnparsedUi(
        id = UUID(0, 1),
        packageName = "com.example.bank",
        app = "Test Bank",
        time = "21 Nov 2026, 14:02",
        text = "Your card ending in 0000 was used at Test Shop for €12.50",
        searchable = "",
    )
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(
            state = UnrecognisedNotificationsState(
                loading = false,
                query = "",
                unread = persistentListOf(
                    UnreadUi("Test Bank", 2, Instant.parse("2026-11-21T12:02:00Z")),
                    UnreadUi("Test Card", 1, Instant.parse("2026-11-20T12:02:00Z")),
                ),
                keep = keep,
                canSearch = false,
                notifications = if (keep) persistentListOf(kept) else persistentListOf(),
            ),
            onEvent = {},
        )
    }
}
