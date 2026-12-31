package com.spgrvl.kissos.piechart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import kotlin.math.atan2

private const val FullCircle = 360f
private const val Quarter = 90f
private const val GapDegrees = 1.5f
private const val ThinnestSlice = 1f

/** How much of the total each part is, with what's picked, or the total, in the middle. */
@Composable
internal fun Donut(
    parts: List<Pair<Color, Double>>,
    picked: Int?,
    onPick: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    middle: @Composable () -> Unit,
) {
    val total = parts.sumOf { it.second }
    val large = LocalDensity.current.fontScale >= LargeText
    Box(modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .size(if (large) 310.dp else 230.dp)
                .pointerInput(parts, picked) {
                    detectTapGestures { tap ->
                        val index = partAt(tap, Offset(size.width / 2f, size.height / 2f), parts, total)
                        onPick(index.takeIf { it != picked })
                    }
                }
        ) {
            val normal = 34.dp.toPx()
            val thick = 42.dp.toPx()
            var start = -Quarter
            parts.forEachIndexed { index, (color, amount) ->
                val sweep = (amount / total * FullCircle).toFloat()
                val width = if (index == picked) thick else normal
                val gap = if (parts.size > 1) GapDegrees else 0f
                drawArc(
                    color = color,
                    startAngle = start + gap / 2,
                    sweepAngle = (sweep - gap).coerceAtLeast(ThinnestSlice),
                    useCenter = false,
                    topLeft = Offset(thick / 2, thick / 2),
                    size = Size(size.width - thick, size.height - thick),
                    style = Stroke(width = width),
                )
                start += sweep
            }
        }
        Column(
            modifier = Modifier.width(if (large) 214.dp else 134.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            middle()
        }
    }
}

private fun partAt(tap: Offset, center: Offset, parts: List<Pair<Color, Double>>, total: Double): Int? {
    val degrees = Math.toDegrees(atan2(tap.y - center.y, tap.x - center.x).toDouble())
    val fromTop = (degrees + Quarter + FullCircle) % FullCircle
    var end = 0.0
    return parts.indexOfFirst { (_, amount) ->
        end += amount / total * FullCircle
        fromTop < end
    }.takeIf { it >= 0 }
}
