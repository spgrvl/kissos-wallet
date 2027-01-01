package com.spgrvl.kissos.banknotifications

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.DetectedPaymentsHistoryScreen
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.persistentListOf

/** What Kissos and the user did with the latest payments, to undo it or report a mistake. */
@Composable
fun DetectedPaymentsHistoryScreen() {
    val viewModel: DetectedPaymentsViewModel = screenScopedViewModel()
    UI(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    state: DetectedPaymentsState,
    onEvent: (DetectedPaymentsEvent) -> Unit,
) {
    var reporting by remember { mutableStateOf<DetectedPaymentUi?>(null) }
    var search by remember { mutableStateOf(selectEndTextFieldValue(state.query)) }
    val searching = state.query.isNotBlank()
    ClearSearchOnLeave(DetectedPaymentsHistoryScreen) { onEvent(DetectedPaymentsEvent.Search("")) }

    Box(Modifier.fillMaxSize()) {
        MenuPage(title = stringResource(R.string.detected_payments_history)) {
            if (state.loading) {
                item { Loading() }
                return@MenuPage
            }
            if (state.recent.isEmpty() && !searching) {
                item { PageText(stringResource(R.string.detected_payments_history_empty)) }
                return@MenuPage
            }
            item { PageText(stringResource(R.string.detected_payments_report_hint)) }
            item(key = "search") {
                Spacer(Modifier.height(16.dp))
                SearchInput(
                    searchQueryTextFieldValue = search,
                    hint = stringResource(R.string.search_payments),
                    focus = false,
                    showClearIcon = search.text.isNotEmpty(),
                ) {
                    search = it
                    onEvent(DetectedPaymentsEvent.Search(it.text))
                }
            }
            if (state.recent.isEmpty()) {
                item { NothingFound() }
            }
            items(items = state.recent, key = { it.id }) { payment ->
                HandledPayment(
                    payment = payment,
                    onClick = { reporting = payment },
                    onUndo = { onEvent(DetectedPaymentsEvent.Undo(payment.id)) },
                )
            }
        }

        ReportPayment(payment = reporting, dismiss = { reporting = null })
    }
}

@Composable
private fun HandledPayment(payment: DetectedPaymentUi, onClick: () -> Unit, onUndo: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = payment.title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = "${payment.details}\n${status(payment)}",
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
            TextButton(onClick = onUndo) {
                Text(
                    text = stringResource(R.string.undo),
                    style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Composable
private fun status(payment: DetectedPaymentUi): String = when (payment.status) {
    DetectedPaymentStatus.ADDED -> stringResource(R.string.detected_payment_added)
    // An account debit for a payment already detected (e.g. Eurobank's, days later)
    DetectedPaymentStatus.MATCHED ->
        payment.matchedPaymentTime
            ?.let { stringResource(R.string.detected_payment_matched, it) }
            ?: stringResource(R.string.detected_payment_matched_earlier)
    else -> stringResource(R.string.detected_payment_dismissed)
}

/** Emails what Kissos read to support, or copies it when there's no email app. */
private fun report(context: Context, payment: DetectedPaymentUi) {
    context.sendReport(
        subject = context.getString(R.string.detected_payment_report_subject),
        body = context.getString(
            R.string.detected_payment_report_body,
            payment.reportDetails,
            context.kissosVersion,
            androidVersion,
        ),
        copied = payment.reportDetails,
        noEmail = R.string.detected_payment_report_no_email,
    )
}

/** Asks before opening an email to support about [payment], if there is one. */
@Composable
internal fun BoxScope.ReportPayment(payment: DetectedPaymentUi?, dismiss: () -> Unit) {
    val context = LocalContext.current
    ReportSheet(
        visible = payment != null,
        title = stringResource(R.string.detected_payment_report_title),
        texts = persistentListOf(
            stringResource(R.string.detected_payment_report_confirm),
            stringResource(R.string.detected_payment_report_photo),
        ),
        onDismiss = dismiss,
        onSend = {
            payment?.let { report(context, it) }
            dismiss()
        },
    )
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview(Theme.LIGHT) {
        UI(state = previewPaymentsState(0), onEvent = {})
    }
}
