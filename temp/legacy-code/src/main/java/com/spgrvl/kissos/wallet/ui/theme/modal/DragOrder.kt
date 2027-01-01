package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

private const val Half = 2f
private const val MaxScroll = 18f

/** Follows the finger that drags a row of [list] and says when the row passes another one. */
@Stable
internal class DragOrder(
    private val list: LazyListState,
    private val onMove: (from: Int, to: Int) -> Unit,
) {
    /** The row that is dragged now. */
    var dragged by mutableStateOf<Int?>(null)
        private set

    private var top by mutableFloatStateOf(0f)

    private val rows: List<LazyListItemInfo>
        get() = list.layoutInfo.visibleItemsInfo

    fun start(y: Float) {
        val row = rows.firstOrNull { y >= it.offset && y < it.offset + it.size }
        dragged = row?.index
        top = row?.offset?.toFloat() ?: 0f
    }

    fun drag(by: Float) {
        top += by
        swap()
    }

    fun end() {
        dragged = null
    }

    /** How far the row at [index] is drawn from its place in the list. */
    fun shiftOf(index: Int): Float {
        val place = rows.firstOrNull { it.index == index && index == dragged }
        return if (place == null) 0f else top - place.offset
    }

    /** While a row is held at the edge, the rest of the list comes into view. */
    suspend fun scrollAtEdges() {
        while (dragged != null) {
            withFrameNanos { }
            val size = rows.firstOrNull { it.index == dragged }?.size ?: 0
            val info = list.layoutInfo
            val below = (top + size - info.viewportEndOffset).coerceAtLeast(0f)
            val above = (top - info.viewportStartOffset).coerceAtMost(0f)
            if (below + above != 0f) {
                list.scrollBy((below + above).coerceIn(-MaxScroll, MaxScroll))
                swap()
            }
        }
    }

    private fun swap() {
        val row = rows.firstOrNull { it.index == dragged } ?: return
        val to = passed(top = top, row = row.span(), others = rows.map { it.span() }) ?: return
        onMove(row.index, to)
        dragged = to
    }

    private fun LazyListItemInfo.span(): RowSpan = RowSpan(index, offset, size)
}

internal data class RowSpan(val index: Int, val offset: Int, val size: Int) {
    val middle: Float
        get() = offset + size / Half
}

/** The furthest row whose middle [row] has passed now that it's dragged to [top], or null. */
internal fun passed(top: Float, row: RowSpan, others: List<RowSpan>): Int? =
    others.lastOrNull { it.index > row.index && top + row.size > it.middle }?.index
        ?: others.firstOrNull { it.index < row.index && top < it.middle }?.index
