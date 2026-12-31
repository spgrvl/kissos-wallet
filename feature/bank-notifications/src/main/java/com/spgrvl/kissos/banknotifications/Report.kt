package com.spgrvl.kissos.banknotifications

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.emailSupport
import com.spgrvl.kissos.wallet.ui.theme.modal.BottomSheet
import com.spgrvl.kissos.wallet.ui.theme.modal.KeepButton
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetText
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import kotlinx.collections.immutable.ImmutableList

/** Says what a report sends before the email app opens. */
@Composable
internal fun BoxScope.ReportSheet(
    visible: Boolean,
    title: String,
    texts: ImmutableList<String>,
    onDismiss: () -> Unit,
    onSend: () -> Unit,
) {
    BottomSheet(visible = visible, onDismiss = onDismiss) {
        SheetTitle(title)
        texts.forEach { SheetText(it) }
        PrimaryButton(
            text = stringResource(R.string.open_email),
            onClick = onSend,
            icon = R.drawable.ic_vue_messages_letter,
        )
        KeepButton(text = stringResource(R.string.not_now), onClick = onDismiss)
    }
}

/** Emails a report to support, or copies [copied] when there's no email app. */
internal fun Context.sendReport(subject: String, body: String, copied: String, @StringRes noEmail: Int) {
    if (emailSupport(subject = subject, body = body)) return
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("report", copied))
    Toast.makeText(this, getString(noEmail, SupportEmail), Toast.LENGTH_LONG).show()
}
