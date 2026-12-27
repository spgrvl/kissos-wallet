package com.spgrvl.kissos.banknotifications

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.emailSupport

/** Says what a report sends, and to whom, before the email app opens. */
@Composable
internal fun ReportDialog(title: String, text: String, onDismiss: () -> Unit, onSend: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text = text, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = onSend) { Text(stringResource(R.string.open_email)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

/** Emails a report to support, or copies [copied] when there's no email app. */
internal fun Context.sendReport(subject: String, body: String, copied: String, @StringRes noEmail: Int) {
    if (emailSupport(subject = subject, body = body)) return
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("report", copied))
    Toast.makeText(this, getString(noEmail, SupportEmail), Toast.LENGTH_LONG).show()
}
