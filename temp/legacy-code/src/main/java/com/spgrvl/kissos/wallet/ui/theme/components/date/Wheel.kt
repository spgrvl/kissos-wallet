package com.spgrvl.kissos.wallet.ui.theme.components.date

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val Turns = 200
private const val RowsAround = 2
private const val RowsShown = RowsAround * 2 + 1
private const val RowOverText = 1.4f

/** Room for the biggest number, also with large text. */
@Composable
internal fun wheelRowHeight(): Dp = with(LocalDensity.current) { maxOf(50.dp, WheelTextSize.toDp() * RowOverText) }

private val WheelTextSize @Composable get() = UI.typo.nH2.fontSize

/** The steps from [from] to [to] on a wheel of [count], the shorter way around. */
internal fun shortestTurn(from: Int, to: Int, count: Int): Int {
    val forwards = (to - from).mod(count)
    return if (forwards > count / 2) forwards - count else forwards
}

/** @param turns whether the first value comes again after the last */
@Stable
internal class WheelState(private val count: Int, initial: Int, private val turns: Boolean) {
    val list = LazyListState(firstVisibleItemIndex = if (turns) count * (Turns / 2) + initial else initial)
    val rows: Int = if (turns) count * Turns else count

    /** The row in the middle. */
    val row: Int by derivedStateOf {
        val layout = list.layoutInfo
        val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
        layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index
            ?: list.firstVisibleItemIndex
    }
    val value: Int get() = valueAt(row)

    fun valueAt(row: Int): Int = row.mod(count)

    suspend fun rollTo(value: Int) {
        val steps = if (turns) shortestTurn(this.value, value, count) else value - this.value
        list.animateScrollToItem((row + steps).coerceIn(0, rows - 1))
    }
}

/** Values to roll with a finger, as when setting an alarm. The one in the middle is chosen. */
@Composable
internal fun Wheel(
    state: WheelState,
    values: ImmutableList<String>,
    description: String,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val rowHeight = wheelRowHeight()
    LazyColumn(
        modifier = modifier
            .height(rowHeight * RowsShown)
            // One control for a screen reader, not hundreds of numbers
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = values[state.value]
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = state.value.toFloat(),
                    range = 0f..values.lastIndex.toFloat(),
                    steps = (values.size - 2).coerceAtLeast(0),
                )
                setProgress { target ->
                    scope.launch { state.rollTo(target.roundToInt().coerceIn(values.indices)) }
                    true
                }
            },
        state = state.list,
        contentPadding = PaddingValues(vertical = rowHeight * RowsAround),
        flingBehavior = rememberSnapFlingBehavior(state.list),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(count = state.rows) { row ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .clickable(interactionSource = null, indication = null) {
                        scope.launch { state.rollTo(state.valueAt(row)) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                WheelValue(text = values[state.valueAt(row)], away = { abs(row - state.row) })
            }
        }
    }
}

/** @param away how many rows from the middle, read here so that only the numbers change while rolling */
@Composable
private fun WheelValue(text: String, away: () -> Int) {
    val distance by remember(away) { derivedStateOf(away) }
    val (style, color) = when (distance) {
        0 -> UI.typo.nH2 to UI.colors.pureInverse
        1 -> UI.typo.nB1 to secondaryTextColor
        else -> UI.typo.nB2 to secondaryTextColor
    }
    Text(text = text, maxLines = 1, style = style.style(color = color, fontWeight = FontWeight.ExtraBold))
}
