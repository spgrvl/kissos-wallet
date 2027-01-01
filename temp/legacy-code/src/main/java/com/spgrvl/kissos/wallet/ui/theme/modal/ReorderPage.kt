package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.wallet.ui.theme.components.CircleButton
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

/** What a row of the [ReorderPage] shows. */
@Immutable
data class OrderRow(val name: String, val icon: String?, @param:DrawableRes val defaultIcon: Int)

/** Opens the [ReorderPage]. It sits across from the back button. */
@Composable
fun RowScope.ReorderButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Spacer(Modifier.weight(1f))
    CircleButton(
        modifier = modifier.testTag("reorder_button"),
        icon = R.drawable.ic_reorder,
        contentDescription = stringResource(R.string.reorder),
        onClick = onClick,
    )
    Spacer(Modifier.width(20.dp))
}

/** Changes the order of [items] by dragging them. Nothing is kept until the button is tapped. */
@Composable
fun <T> ReorderPage(
    items: List<T>,
    row: (T) -> OrderRow,
    onBack: () -> Unit,
    onSave: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val order = remember { items.toMutableStateList() }
    val move = { from: Int, to: Int -> order.add(to, order.removeAt(from)) }
    val list = rememberLazyListState()
    val drag = remember(list) { DragOrder(list, move) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(drag.dragged != null) { drag.scrollAtEdges() }
    CoverPage(
        title = stringResource(R.string.which_order),
        onBack = onBack,
        modifier = modifier,
        scrolls = false,
        buttons = {
            MainButton(
                text = stringResource(R.string.save),
                onClick = {
                    onSave(order.toList())
                    onBack()
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("reorder_done"),
            )
        },
    ) {
        PageText(stringResource(R.string.which_order_hint), Modifier.padding(bottom = 8.dp))
        LazyColumn(
            state = list,
            userScrollEnabled = drag.dragged == null,
            modifier = Modifier.weight(1f).testTag("order").pointerInput(drag) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        drag.start(it.y)
                    },
                    onDragEnd = drag::end,
                    onDragCancel = drag::end,
                    onDrag = { change, amount ->
                        change.consume()
                        drag.drag(amount.y)
                    },
                )
            },
        ) {
            itemsIndexed(order) { index, item ->
                val isDragged = index == drag.dragged
                DragRow(
                    row = row(item),
                    isDragged = isDragged,
                    onUp = if (index > 0) ({ move(index, index - 1) }) else null,
                    onDown = if (index < order.lastIndex) ({ move(index, index + 1) }) else null,
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = drag.shiftOf(index) },
                )
            }
        }
    }
}

/** [onUp] and [onDown] are for those who use a screen reader and can't drag. */
@Composable
private fun DragRow(
    row: OrderRow,
    isDragged: Boolean,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    Column(
        modifier
            .fillMaxWidth()
            .background(if (isDragged) UI.colors.medium else UI.colors.pure)
            .semantics(mergeDescendants = true) {
                customActions = listOfNotNull(action(up, onUp), action(down, onDown))
            }
    ) {
        Row(
            modifier = Modifier.heightIn(min = 66.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(iconName = row.icon, defaultIcon = row.defaultIcon, tint = UI.colors.pureInverse)
            }
            Text(
                modifier = Modifier.weight(1f),
                text = row.name,
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(R.drawable.ic_drag_handle),
                contentDescription = null,
                tint = secondaryTextColor,
            )
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

private fun action(name: String, onMove: (() -> Unit)?): CustomAccessibilityAction? = onMove?.let {
    CustomAccessibilityAction(name) {
        it()
        true
    }
}
