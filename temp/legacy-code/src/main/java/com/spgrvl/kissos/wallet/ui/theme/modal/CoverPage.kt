package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AboveSheets
import java.util.UUID

/**
 * A page over the one that opened it, with its [buttons] always in sight.
 * The phone's back button closes it too.
 * @param scrolls false for a [content] that scrolls by itself, e.g. a long list
 */
@Suppress("LongParameterList")
@Composable
fun CoverPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrolls: Boolean = true,
    buttons: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    AddModalBackHandling(modalId = remember { UUID.randomUUID() }, visible = true, action = onBack)
    Column(
        modifier
            .zIndex(AboveSheets)
            .fillMaxSize()
            .background(UI.colors.pure)
            .consumeClicks(rememberInteractionSource())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        KissosToolbar(onBack = onBack, paddingBottom = 8.dp)
        if (scrolls) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                PageTitle(title)
                content()
                Spacer(Modifier.height(24.dp))
            }
        } else {
            PageTitle(title)
            Column(Modifier.weight(1f), content = content)
        }
        buttons()
    }
}
