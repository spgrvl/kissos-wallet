package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.BankNotificationsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.GreenDark
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.Banner
import com.spgrvl.kissos.wallet.ui.theme.components.BigMessage
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import java.text.NumberFormat

/** What came in, or what to do when nothing did. */
@Composable
internal fun ImportResultUI(
    result: ImportResult,
    launchedFromOnboarding: Boolean,
    onOtherFile: () -> Unit,
    onFinish: () -> Unit,
    /** Null when the columns were already matched by hand. */
    onShowColumns: (() -> Unit)? = null,
) {
    val nav = navigation()
    val isNothing = !result.succeeded && result.transactionsImported == 0
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("import_result")) {
            Message(result = result, isNothing = isNothing, canShowColumns = onShowColumns != null)
            when {
                !isNothing -> Counts(result)
                onShowColumns != null -> ActionButton(
                    icon = R.drawable.ic_vue_files_folder,
                    text = stringResource(R.string.import_show_columns),
                    onClick = onShowColumns,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .testTag("import_show_columns"),
                )
            }
            if (result.bankAppsRestored > 0) BankNotificationsOffNote(launchedFromOnboarding)
        }
        MainButton(
            text = stringResource(if (isNothing) R.string.import_other_file else R.string.done),
            onClick = if (isNothing) onOtherFile else onFinish,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("import_done"),
        )
        if (isNothing) {
            QuietButton(
                text = stringResource(R.string.import_leave),
                onClick = onFinish,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun Message(result: ImportResult, isNothing: Boolean, canShowColumns: Boolean) {
    val left = result.rowsFound - result.transactionsImported
    when {
        isNothing -> BigMessage(
            icon = R.drawable.ic_outline_clear_24,
            title = stringResource(R.string.import_failed),
            text = stringResource(
                if (canShowColumns) R.string.import_failed_description else R.string.import_failed_columns
            ),
            color = UI.colors.red,
        )
        left > 0 -> BigMessage(
            icon = R.drawable.ic_vue_edu_note,
            title = stringResource(if (result.succeeded) R.string.import_most else R.string.import_few),
            text = pluralStringResource(R.plurals.import_rows_left_out, left, left),
            color = UI.colors.orange,
        )
        else -> BigMessage(
            icon = R.drawable.ic_check,
            title = stringResource(R.string.import_all),
            text = stringResource(R.string.import_all_description),
            color = if (UI.colors.isLight) GreenDark else UI.colors.green,
        )
    }
}

@Composable
private fun Counts(result: ImportResult) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Count(
            icon = R.drawable.ic_vue_money_transfer,
            title = stringResource(R.string.import_transactions),
            description = stringResource(R.string.import_transactions_description),
            count = result.transactionsImported,
        )
        Count(
            icon = R.drawable.ic_vue_money_wallet,
            title = stringResource(R.string.accounts),
            description = stringResource(R.string.import_accounts_description),
            count = result.accountsImported,
        )
        Count(
            icon = R.drawable.ic_custom_category_s,
            title = stringResource(R.string.categories),
            description = null,
            count = result.categoriesImported,
        )
    }
}

@Composable
private fun Count(@DrawableRes icon: Int, title: String, description: String?, count: Int) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(22.dp),
                painter = painterResource(icon),
                contentDescription = null,
                tint = UI.colors.pureInverse,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(text = title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
            if (description != null) {
                Text(
                    text = description,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
        }
        Text(
            text = NumberFormat.getIntegerInstance(locale).format(count),
            style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold)
        )
    }
}

/** Restored bank apps aren't read until bank notifications are turned on, with access, on this phone. */
@Composable
private fun BankNotificationsOffNote(launchedFromOnboarding: Boolean) {
    val nav = navigation()
    Banner(
        icon = R.drawable.ic_notification_m,
        title = stringResource(R.string.import_bank_title),
        text = stringResource(
            if (launchedFromOnboarding) R.string.import_bank_onboarding else R.string.import_bank_description
        ),
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        // During onboarding the Home card and Settings lead there; leaving onboarding halfway would be confusing
        onClick = if (launchedFromOnboarding) null else ({ nav.navigateTo(BankNotificationsScreen) }),
    )
}
