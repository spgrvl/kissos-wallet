package com.spgrvl.kissos.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.InfoRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.modal.CoverPage
import com.spgrvl.kissos.wallet.ui.theme.modal.DangerButton
import com.spgrvl.kissos.wallet.ui.theme.modal.KeepButton

/** Says what is lost, and offers a backup, before everything is deleted. */
@Composable
internal fun DeleteEverythingPage(
    transactionCount: Int,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CoverPage(
        title = stringResource(R.string.delete_all_question),
        onBack = onBack,
        modifier = modifier,
        buttons = {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DangerButton(
                    text = stringResource(R.string.delete_all),
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_everything"),
                )
                KeepButton(text = stringResource(R.string.keep_them), onClick = onBack)
            }
        },
    ) {
        PageText(stringResource(R.string.delete_all_what))
        InfoRow(
            icon = R.drawable.ic_vue_money_transfer,
            title = stringResource(R.string.delete_all_transactions),
            description = pluralStringResource(R.plurals.transactions_count, transactionCount, transactionCount),
        )
        InfoRow(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.delete_all_accounts),
            description = stringResource(R.string.delete_all_accounts_hint),
        )
        InfoRow(
            icon = R.drawable.ic_vue_media_setting,
            title = stringResource(R.string.delete_all_settings),
            description = stringResource(R.string.delete_all_settings_hint),
        )
        PageText(stringResource(R.string.delete_all_backup), Modifier.padding(top = 20.dp))
        ActionButton(
            icon = R.drawable.ic_vue_security_shield,
            text = stringResource(R.string.backup_save),
            onClick = onBackup,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

/** For screenshot tests. */
@Composable
internal fun DeleteEverythingUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        DeleteEverythingPage(transactionCount = PreviewCount, onBack = {}, onBackup = {}, onDelete = {})
    }
}

private const val PreviewCount = 149
