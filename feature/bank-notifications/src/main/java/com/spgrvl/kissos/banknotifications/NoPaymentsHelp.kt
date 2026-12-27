package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow

/** What to check when a card's payments don't show up. */
@Composable
internal fun NoPaymentsHelp(card: BankCardUi, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var visible by rememberSaveable { mutableStateOf(false) }
    // The notifications Kissos needs are the email app's, or the bank's own
    val app = card.emailApp?.label ?: card.name
    MenuRow(
        modifier = modifier,
        icon = R.drawable.ic_vue_main_lifebuoy,
        title = stringResource(R.string.no_payments_title),
        description = stringResource(R.string.no_payments_description),
        onClick = { visible = true },
    )
    if (visible) {
        AlertDialog(
            onDismissRequest = { visible = false },
            title = { Text(stringResource(R.string.no_payments_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.no_payments_step_notification, app))
                    Text(stringResource(R.string.no_payments_step_settings, app))
                    if (card.byEmail) Text(stringResource(R.string.no_payments_step_email, card.name))
                    Text(stringResource(R.string.no_payments_step_write))
                }
            },
            confirmButton = {
                TextButton(onClick = { visible = false }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                val subject = stringResource(R.string.no_payments_subject, card.name)
                val body = stringResource(R.string.no_payments_body, app, context.kissosVersion, androidVersion)
                TextButton(
                    onClick = {
                        visible = false
                        context.sendReport(
                            subject = subject,
                            body = body,
                            copied = SupportEmail,
                            noEmail = R.string.email_address_copied,
                        )
                    }
                ) {
                    Text(stringResource(R.string.write_to_us))
                }
            },
        )
    }
}
