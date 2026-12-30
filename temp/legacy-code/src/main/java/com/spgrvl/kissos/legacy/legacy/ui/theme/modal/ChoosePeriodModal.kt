package com.spgrvl.kissos.wallet.ui.theme.modal

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.utils.rememberInteractionSource
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.consumeClicks
import java.util.UUID

/** Above everything else on the page, like the other modals. */
private const val OnTop = 1000f

data class ChoosePeriodModalData(
    val id: UUID = UUID.randomUUID(),
    val period: TimePeriod
)

/** Picks the month or the dates that a page shows, over the whole page. */
@SuppressLint("ComposeModifierMissing")
@Suppress("ParameterNaming")
@Composable
fun BoxWithConstraintsScope.ChoosePeriodModal(
    modal: ChoosePeriodModalData?,
    dismiss: () -> Unit,
    onPeriodSelected: (TimePeriod) -> Unit
) {
    if (modal == null) return
    val kissosContext = kissosWalletCtx()
    var page by remember(modal.id) { mutableStateOf(PeriodPage.Months) }
    val onBack = {
        if (page == PeriodPage.Months) dismiss() else page = PeriodPage.Months
    }
    AddModalBackHandling(modalId = modal.id, visible = true, action = onBack)
    Box(
        Modifier
            .zIndex(OnTop)
            .fillMaxSize()
            .background(UI.colors.pure)
            .consumeClicks(rememberInteractionSource())
    ) {
        PeriodPages(
            page = page,
            period = modal.period,
            onOpen = { page = it },
            onBack = onBack,
            onPick = {
                kissosContext.updateSelectedPeriodInMemory(it)
                dismiss()
                onPeriodSelected(it)
            },
        )
    }
}
