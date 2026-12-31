package com.spgrvl.kissos.widget.balance

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.widget.R as WidgetR
import com.spgrvl.kissos.widgets.KissosWidget
import com.spgrvl.kissos.widgets.WidgetCard
import com.spgrvl.kissos.widgets.WidgetColors
import com.spgrvl.kissos.widgets.WidgetMessage
import com.spgrvl.kissos.widgets.WidgetText
import com.spgrvl.kissos.widgets.appContext
import com.spgrvl.kissos.widgets.openApp
import com.spgrvl.kissos.widgets.shape
import com.spgrvl.kissos.widgets.textGrowth

private val BarHeight = 12.dp
private val LinesHeight = 38.dp
private val Gaps = 10.dp
private const val LeftPart = 0.62f

/** How much of the month's limit is left. */
internal class LimitWidget : KissosWidget<LimitTotals?>() {
    override suspend fun load(context: Context): LimitTotals? = context.widgetData.totals().limit()

    @Composable
    override fun Content(data: LimitTotals?) {
        val size = LocalSize.current
        val width = size.width - Padding * 2
        if (data == null) return OpenKissosFirst(width)

        val openLimits = openApp(LocalContext.current) { limitsStartIntent() }
        val texts = appContext()
        if (data.limit == null) {
            WidgetMessage(
                title = texts.getString(R.string.widget_no_limit),
                text = texts.getString(R.string.widget_no_limit_hint),
                width = width,
                onClick = openLimits,
            )
        } else {
            WidgetCard(onClick = openLimits, padding = Padding) {
                if (size.width >= WideWidget) {
                    val lines = LinesHeight * LocalContext.current.textGrowth() + BarHeight + Gaps
                    Wide(data.limit, data.month, width, withSpent = size.height - Padding * 2 >= lines)
                } else {
                    Narrow(data.limit, width, isTall = size.height >= SquareWidget)
                }
            }
        }
    }
}

private val SquareWidget = 130.dp

@Composable
private fun Wide(limit: Limit, month: WidgetMonth, width: Dp, withSpent: Boolean) {
    val texts = appContext()
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WidgetText(
            text = if (limit.isOver) {
                texts.getString(R.string.widget_over_limit, limit.over.text(texts))
            } else {
                texts.getString(R.string.limit_left, limit.left.text(texts))
            },
            size = 16f,
            modifier = GlanceModifier.defaultWeight(),
            width = width * LeftPart - 8.dp,
            bold = true,
        )
        WidgetText(
            text = texts.getString(R.string.widget_of_limit, limit.max.text(texts)),
            size = 14f,
            width = width * (1 - LeftPart),
            color = WidgetColors.muted,
        )
    }
    Spacer(GlanceModifier.height(6.dp))
    Bar(limit, width)
    if (withSpent) {
        Spacer(GlanceModifier.height(4.dp))
        WidgetText(
            text = texts.getString(R.string.widget_month_spent, month.inSentence(texts), limit.spent.text(texts)),
            size = 14f,
            width = width,
            color = WidgetColors.muted,
        )
    }
}

@Composable
private fun Narrow(limit: Limit, width: Dp, isTall: Boolean) {
    val texts = appContext()
    WidgetText(
        text = texts.getString(if (limit.isOver) R.string.widget_over_limit_by else R.string.widget_left),
        size = 14f,
        width = width,
        color = WidgetColors.muted,
    )
    WidgetText(
        text = (if (limit.isOver) limit.over else limit.left).text(texts),
        size = 24f,
        width = width,
        bold = true,
    )
    Spacer(GlanceModifier.height(if (isTall) 10.dp else 4.dp))
    Bar(limit, width)
    if (isTall) {
        Spacer(GlanceModifier.height(8.dp))
        WidgetText(
            text = texts.getString(R.string.widget_of_limit, limit.max.text(texts)),
            size = 14f,
            width = width,
            color = WidgetColors.muted,
        )
    }
}

/** How much of the limit is spent; empty while amounts are hidden. */
@Composable
private fun Bar(limit: Limit, width: Dp) {
    val part = limit.partSpent?.coerceIn(0f, 1f) ?: 0f
    Box(GlanceModifier.width(width).height(BarHeight).shape(WidgetR.drawable.widget_bar, WidgetColors.soft)) {
        if (part > 0f) {
            Box(
                GlanceModifier
                    // Narrower than this it wouldn't be round
                    .width((width * part).coerceAtLeast(BarHeight))
                    .height(BarHeight)
                    .shape(
                        WidgetR.drawable.widget_bar,
                        if (limit.isOver) WidgetColors.warning else WidgetColors.accent,
                    )
            ) {}
        }
    }
}
