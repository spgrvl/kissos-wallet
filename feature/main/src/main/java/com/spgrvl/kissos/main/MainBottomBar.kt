package com.spgrvl.kissos.main

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.model.MainTab
import com.spgrvl.kissos.legacy.utils.clickableNoIndication
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.GradientKissos
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.KissosCircleButton
import com.spgrvl.kissos.wallet.ui.theme.components.SingleLineText

private val AddButtonSize = 56.dp

/** The two tabs and, between them, "+": one tap opens the add page, and a swipe up goes straight to a type. */
@Composable
internal fun BoxWithConstraintsScope.BottomBar(
    tab: MainTab,
    selectTab: (MainTab) -> Unit,
    onAdd: () -> Unit,
    onAddDirectly: (TransactionType) -> Unit,
) {
    val lineColor = UI.colors.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(UI.colors.pure)
            .drawBehind {
                drawLine(
                    color = lineColor,
                    start = Offset.Zero,
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .navigationBarsPadding()
            .clickableNoIndication(rememberInteractionSource()) {
                // consume click
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tab(
            icon = R.drawable.ic_vue_main_home,
            name = stringResource(R.string.home),
            selected = tab == MainTab.HOME,
        ) {
            selectTab(MainTab.HOME)
        }

        AddLabel(onClick = onAdd)

        Tab(
            icon = R.drawable.ic_vue_type_textalign_justifycenter,
            name = stringResource(R.string.more),
            selected = tab == MainTab.MORE,
        ) {
            selectTab(MainTab.MORE)
        }
    }

    // Above its label, which grows with the phone's text size
    val labelHeight = with(LocalDensity.current) { UI.typo.c.fontSize.toDp() }
    KissosCircleButton(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 18.dp + labelHeight)
            .size(AddButtonSize)
            .swipeUpToAdd(onAddDirectly)
            .testTag("fab_add"),
        backgroundPadding = 8.dp,
        icon = R.drawable.ic_add,
        backgroundGradient = GradientKissos,
        hasShadow = true,
        tint = White,
        onClick = onAdd,
    )
}

@Composable
private fun RowScope.AddLabel(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clickableNoIndication(rememberInteractionSource(), onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Where the tabs have their icon, there's the button
        Spacer(Modifier.height(26.dp))
        SingleLineText(
            text = stringResource(R.string.add),
            style = UI.typo.c.style(fontWeight = FontWeight.Bold, color = UI.colors.pureInverse)
        )
    }
}

/** Up for an expense, up and left for an income, up and right for a transfer. */
private fun Modifier.swipeUpToAdd(onAdd: (TransactionType) -> Unit): Modifier = pointerInput(Unit) {
    var drag = Offset.Zero
    detectDragGestures(
        onDragCancel = { drag = Offset.Zero },
        onDragEnd = { drag = Offset.Zero },
        onDrag = { _, amount ->
            drag += amount
            if (drag.y < -SwipeUp) {
                val type = when {
                    drag.x < -SwipeSide -> TransactionType.INCOME
                    drag.x > SwipeSide -> TransactionType.TRANSFER
                    else -> TransactionType.EXPENSE
                }
                // Prevents opening it twice
                drag = Offset.Zero
                onAdd(type)
            }
        }
    )
}

private const val SwipeUp = 60
private const val SwipeSide = 40

@Composable
private fun RowScope.Tab(
    @DrawableRes icon: Int,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val color = if (selected) UI.colors.primary else UI.colors.pureInverse
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(UI.shapes.r4)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
        )
        Spacer(Modifier.height(2.dp))
        SingleLineText(
            text = name,
            style = UI.typo.c.style(
                fontWeight = FontWeight.Bold,
                color = color
            )
        )
    }
}
