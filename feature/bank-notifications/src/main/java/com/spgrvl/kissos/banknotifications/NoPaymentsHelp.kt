package com.spgrvl.kissos.banknotifications

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.CoverPage

/** Opens the [NoPaymentsPage]. */
@Composable
internal fun NoPaymentsRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    MenuRow(
        modifier = modifier,
        icon = R.drawable.ic_vue_main_lifebuoy,
        title = stringResource(R.string.no_payments_title),
        description = stringResource(R.string.no_payments_description),
        onClick = onClick,
    )
}

/** What to check when a card's payments don't show up. */
@Composable
internal fun NoPaymentsPage(card: BankCardUi, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // The notifications Kissos needs are the email app's, or the bank's own
    val app = card.emailApp?.label ?: card.name
    val subject = stringResource(R.string.no_payments_subject, card.name)
    val body = stringResource(R.string.no_payments_body, app, context.kissosVersion, androidVersion)
    CoverPage(
        modifier = modifier,
        title = stringResource(R.string.no_payments_title),
        onBack = onBack,
        buttons = {
            PageText(stringResource(R.string.no_payments_still))
            MainButton(
                text = stringResource(R.string.write_to_us),
                onClick = {
                    context.sendReport(
                        subject = subject,
                        body = body,
                        copied = SupportEmail,
                        noEmail = R.string.email_address_copied,
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        },
    ) {
        Check(
            icon = R.drawable.ic_vue_main_notification,
            title = stringResource(R.string.no_payments_notification_title),
            text = stringResource(R.string.no_payments_notification_text, app),
        )
        Check(
            icon = R.drawable.ic_vue_media_setting,
            title = stringResource(R.string.no_payments_settings_title),
            text = stringResource(R.string.no_payments_settings_text, app),
        )
        if (card.byEmail) {
            Check(
                icon = R.drawable.ic_vue_messages_letter,
                title = stringResource(R.string.no_payments_email_title),
                text = stringResource(R.string.no_payments_email_text, card.name),
            )
        }
    }
}

@Composable
private fun Check(@DrawableRes icon: Int, title: String, text: String) {
    Column(Modifier.padding(horizontal = 24.dp)) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(UI.colors.primaryTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = UI.colors.primary,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = UI.typo.nB1.style(fontWeight = FontWeight.Bold))
                Text(
                    text = text,
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
        }
        HorizontalDivider(color = UI.colors.medium)
    }
}
