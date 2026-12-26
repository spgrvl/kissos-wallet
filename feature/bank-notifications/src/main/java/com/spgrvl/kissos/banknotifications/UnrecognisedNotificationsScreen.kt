package com.spgrvl.kissos.banknotifications

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.l1_buildingBlocks.ColumnRoot
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.UnrecognisedNotificationsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.BackBottomBar
import kotlinx.collections.immutable.persistentListOf
import java.util.UUID

/** The notifications Kissos kept because it couldn't read them, to find one and report it. */
@Composable
fun BoxWithConstraintsScope.UnrecognisedNotificationsScreen() {
    val viewModel: UnrecognisedNotificationsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: UnrecognisedNotificationsState,
    onEvent: (UnrecognisedNotificationsEvent) -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    var reporting by remember { mutableStateOf<UnparsedUi?>(null) }
    var search by remember { mutableStateOf(selectEndTextFieldValue(state.query)) }
    ClearSearchOnLeave(UnrecognisedNotificationsScreen) { onEvent(UnrecognisedNotificationsEvent.Search("")) }

    ColumnRoot {
        LazyColumn(
            contentPadding = PaddingValues(top = 24.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    text = stringResource(R.string.bank_notifications_unrecognised),
                    style = UI.typo.h2.style(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    text = stringResource(R.string.bank_notifications_unrecognised_tap),
                    style = UI.typo.nB2.style(color = UI.colors.mediumInverse, fontWeight = FontWeight.Normal)
                )
            }
            if (state.loading) {
                item { Loading() }
                return@LazyColumn
            }
            item(key = "search") {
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
            items(items = state.notifications, key = { it.id }) { notification ->
                Box(
                    title = notification.app,
                    subtitle = "${notification.time}\n${notification.text}",
                ) { reporting = notification }
            }
        }
    }

    BackBottomBar(onBack = { nav.back() }) {}

    ReportModal(
        visible = reporting != null,
        title = stringResource(R.string.bank_notifications_report_title),
        text = stringResource(R.string.bank_notifications_report_confirm),
        dismiss = { reporting = null },
    ) {
        reporting?.let { report(context, it) }
        reporting = null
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
    KissosWalletPreview(Theme.LIGHT) {
        UI(
            state = UnrecognisedNotificationsState(
                loading = false,
                query = "",
                notifications = persistentListOf(
                    UnparsedUi(
                        id = UUID.randomUUID(),
                        packageName = "com.example.bank",
                        app = "Test Bank",
                        time = "21 Nov 2026, 14:02",
                        text = "Your card ending in 0000 was used at Test Shop",
                        searchable = "",
                    )
                ),
            ),
            onEvent = {},
        )
    }
}
