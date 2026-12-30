package com.spgrvl.kissos.wallet.ui.theme.modal

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White

/** Asks before something is deleted. Its two buttons say what each of them does. */
@SuppressLint("ComposeModifierMissing")
@Suppress("LongParameterList")
@Composable
fun BoxScope.DeleteModal(
    title: String,
    description: String,
    visible: Boolean,
    dismiss: () -> Unit,
    yes: String = stringResource(R.string.delete_it),
    no: String = stringResource(R.string.keep_it),
    onDelete: () -> Unit,
) {
    BottomSheet(visible = visible, onDismiss = dismiss) {
        SheetTitle(title)
        SheetText(description)
        DangerButton(text = yes, onClick = onDelete, modifier = Modifier.testTag("question_yes"))
        KeepButton(text = no, onClick = dismiss, modifier = Modifier.testTag("question_no"))
    }
}

/** Asks before a change that doesn't delete anything. */
@SuppressLint("ComposeModifierMissing")
@Suppress("LongParameterList")
@Composable
fun BoxScope.QuestionModal(
    title: String,
    description: String,
    yes: String,
    no: String,
    visible: Boolean,
    dismiss: () -> Unit,
    onYes: () -> Unit,
) {
    BottomSheet(visible = visible, onDismiss = dismiss) {
        SheetTitle(title)
        SheetText(description)
        SheetButton(
            text = yes,
            onClick = onYes,
            background = UI.colors.primary,
            color = White,
            modifier = Modifier.testTag("question_yes"),
        )
        KeepButton(text = no, onClick = dismiss, modifier = Modifier.testTag("question_no"))
    }
}
