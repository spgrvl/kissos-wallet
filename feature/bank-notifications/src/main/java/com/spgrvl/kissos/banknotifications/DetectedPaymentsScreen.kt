package com.spgrvl.kissos.banknotifications

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.DetectedPaymentsHistoryScreen
import com.spgrvl.kissos.navigation.DetectedPaymentsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import java.util.UUID

/** From this many payments on, they're reviewed in a list instead of one by one. */
private const val ListFrom = 5

/** The payments waiting for the user: whether each one is their expense. */
@Composable
fun DetectedPaymentsScreen() {
    val viewModel: DetectedPaymentsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    state: DetectedPaymentsState,
    onEvent: (DetectedPaymentsEvent) -> Unit,
) {
    val nav = navigation()
    // Decided once, so the page doesn't change under the user's finger as they go through them
    var asList by rememberSaveable { mutableStateOf<Boolean?>(null) }
    // A payment of the list opened on its own
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    // Kept here, so what the user unticked stays that way when they open a payment and come back
    var unticked by rememberSaveable { mutableStateOf(emptyList<UUID>()) }
    var categories by rememberSaveable { mutableStateOf(emptyMap<UUID, UUID>()) }
    val listState = rememberLazyListState()
    var reporting by remember { mutableStateOf<DetectedPaymentUi?>(null) }
    ClearSearchOnLeave(DetectedPaymentsScreen) { onEvent(DetectedPaymentsEvent.Search("")) }
    LaunchedEffect(state.loading) {
        if (!state.loading && asList == null) asList = state.waitingCount >= ListFrom
    }

    val list = asList ?: (state.waitingCount >= ListFrom)
    val openedPayment = state.waiting.find { it.id == opened?.let(UUID::fromString) }
    BackHandler(enabled = list && openedPayment != null) { opened = null }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            KissosToolbar(
                onBack = { if (list && openedPayment != null) opened = null else nav.onBackPressed() },
            )
            when {
                state.loading -> Loading()
                state.waitingCount == 0 -> NoneWaiting(onHistory = { nav.navigateTo(DetectedPaymentsHistoryScreen) })
                list && openedPayment == null -> PaymentList(
                    state = state,
                    unticked = unticked,
                    onUnticked = { unticked = it },
                    categories = categories,
                    onCategory = { payments, category ->
                        categories = categories + payments.associateWith { category }
                    },
                    listState = listState,
                    onEvent = onEvent,
                    onOpen = { opened = it.toString() },
                )

                else -> (openedPayment ?: state.waiting.firstOrNull())?.let { payment ->
                    OnePayment(
                        payment = payment.copy(categoryId = categories[payment.id] ?: payment.categoryId),
                        state = state,
                        after = if (list) 0 else state.waitingCount - 1,
                        onEvent = onEvent,
                        onReport = { reporting = payment },
                        onShowAll = { asList = true },
                    )
                }
            }
        }
        ReportPayment(payment = reporting, dismiss = { reporting = null })
    }
}

@Composable
private fun NoneWaiting(onHistory: () -> Unit) {
    Column {
        PageTitle(stringResource(R.string.detected_payments_all_done))
        PageText(stringResource(R.string.detected_payments_all_done_description))
        QuietButton(
            text = stringResource(R.string.detected_payments_history),
            onClick = onHistory,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

@Preview
@Composable
private fun PreviewOneByOne() {
    DetectedPaymentsUiTest(dark = false, count = 3)
}

@Preview
@Composable
private fun PreviewList() {
    DetectedPaymentsUiTest(dark = false, count = ListFrom)
}

/** For screenshot tests. */
@Composable
internal fun DetectedPaymentsUiTest(dark: Boolean, count: Int, maybeSame: Boolean = false) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        UI(state = previewPaymentsState(count, maybeSame), onEvent = {})
    }
}
