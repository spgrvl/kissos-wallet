package com.spgrvl.kissos.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.Banner
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.modal.CoverPage
import com.spgrvl.kissos.wallet.ui.theme.modal.DangerButton
import com.spgrvl.kissos.wallet.ui.theme.modal.KeepButton
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormName

/** Deletes the [account] or the [category] once its name is typed. */
@Suppress("LongParameterList")
@Composable
internal fun DeletePage(
    account: Account?,
    category: Category?,
    transactionCount: Int,
    canDelete: Boolean,
    onType: (String) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var typed by remember { mutableStateOf(TextFieldValue("")) }
    val view = LocalView.current
    val isAccount = account != null
    val name = account?.name ?: category?.name?.value.orEmpty()
    CoverPage(
        title = stringResource(
            if (isAccount) R.string.delete_account_question else R.string.delete_category_question,
            name,
        ),
        onBack = {
            hideKeyboard(view)
            onBack()
        },
        modifier = modifier,
        buttons = {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DangerButton(
                    text = stringResource(if (isAccount) R.string.delete_him else R.string.delete_category),
                    enabled = canDelete,
                    onClick = {
                        hideKeyboard(view)
                        onDelete()
                    },
                    modifier = Modifier.testTag("delete_page_yes"),
                )
                KeepButton(
                    text = stringResource(if (isAccount) R.string.keep_him else R.string.keep_her),
                    onClick = {
                        hideKeyboard(view)
                        onBack()
                    },
                )
            }
        },
    ) {
        if (isAccount) AccountWarning(transactionCount) else CategoryWarning()
        PageText(
            text = stringResource(if (isAccount) R.string.delete_type_name else R.string.delete_type_her_name),
            modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
            color = UI.colors.pureInverse,
        )
        FormName(
            name = typed,
            focusFirst = false,
            onType = {
                typed = it
                onType(it.text.trim())
            },
            modifier = Modifier.testTag("delete_page_name"),
        )
    }
}

@Composable
private fun AccountWarning(transactionCount: Int) {
    val isEmpty = transactionCount == 0
    Banner(
        icon = R.drawable.ic_vue_main_trash,
        title = if (isEmpty) {
            stringResource(R.string.delete_account_empty)
        } else {
            pluralStringResource(R.plurals.delete_account_count, transactionCount, transactionCount)
        },
        text = stringResource(if (isEmpty) R.string.delete_account_empty_hint else R.string.delete_account_hint),
        color = if (isEmpty) UI.colors.primary else UI.colors.red,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

@Composable
private fun CategoryWarning() {
    Banner(
        icon = R.drawable.ic_vue_edu_note,
        title = stringResource(R.string.delete_category_title),
        text = stringResource(R.string.delete_category_hint),
        color = UI.colors.primary,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}
