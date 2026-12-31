package com.spgrvl.kissos.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceAction
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import kotlinx.collections.immutable.ImmutableList

/** One thing to do in an [ActionsDialog], and what it's for. */
internal class SettingsAction(
    @DrawableRes val icon: Int,
    val title: String,
    val description: String,
    val onClick: () -> Unit,
)

/** Asks which of a few things to do; picking one closes it. */
@Composable
internal fun ActionsDialog(
    title: String,
    actions: ImmutableList<SettingsAction>,
    onDismiss: () -> Unit,
) {
    SheetWindow(onDismiss = onDismiss) {
        SheetTitle(title)
        Column {
            actions.forEachIndexed { index, action ->
                ChoiceAction(
                    icon = action.icon,
                    text = action.title,
                    detail = action.description,
                    onClick = {
                        onDismiss()
                        action.onClick()
                    },
                    isLast = index == actions.lastIndex,
                )
            }
        }
    }
}
