package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormName

/** The page for the user's own name. */
@Composable
fun NamePage(
    name: String,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusFirst: Boolean = true,
) {
    var typed by remember { mutableStateOf(selectEndTextFieldValue(name)) }
    val view = LocalView.current
    val close = {
        hideKeyboard(view)
        onBack()
    }
    CoverPage(
        title = stringResource(R.string.what_is_your_name),
        onBack = close,
        modifier = modifier,
        buttons = {
            MainButton(
                text = stringResource(R.string.save),
                onClick = {
                    onNameChanged(typed.text.trim())
                    close()
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("save_name"),
            )
        },
    ) {
        FormName(name = typed, focusFirst = focusFirst, onType = { typed = it })
        PageText(stringResource(R.string.your_name_hint), Modifier.padding(top = 4.dp))
    }
}
