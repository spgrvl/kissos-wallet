package com.spgrvl.kissos.widgets

import android.content.Context
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.spgrvl.kissos.ui.AppLanguage
import kotlin.math.min

/** A widget can't grow with its text, so it follows the phone's text size only up to here. */
private const val MaxTextGrowth = 1.3f
internal const val MinText = 9f

/** The home screen may space letters a little wider than measured here. */
private const val FitMargin = 0.95f

private const val AccentedCapitals = "ΆΈΉΊΌΎΏ"
private const val ThinSpace = '\u2009'

/** For texts in the app's language, which may not be the phone's. */
fun Context.inAppLanguage(): Context = AppLanguage.localized(this)

/** For texts in the app's language, which may not be the phone's. */
@Composable
fun appContext(): Context = LocalContext.current.inAppLanguage()

/** One line of text, up to [size] sp, smaller if [width] is too narrow for it. */
@Composable
fun WidgetText(
    text: String,
    size: Float,
    modifier: GlanceModifier = GlanceModifier,
    width: Dp? = null,
    color: ColorProvider = WidgetColors.ink,
    bold: Boolean = false,
    align: TextAlign = TextAlign.Start,
) {
    val context = LocalContext.current
    val fitting = if (width == null) size else context.fittingText(listOf(text), width, size) ?: MinText
    Text(
        text = text.withRoomForAccent(),
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = context.widgetSp(fitting),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            textAlign = align,
        ),
        maxLines = 1,
    )
}

/** The accent of a capital, as in "Έξοδα", stands left of the letter, where it would be cut. */
private fun String.withRoomForAccent(): String =
    if (isNotEmpty() && first() in AccentedCapitals) "$ThinSpace$this" else this

/** How much larger than usual the widgets' text is. */
fun Context.textGrowth(): Float = min(resources.configuration.fontScale, MaxTextGrowth)

private fun Context.widgetSp(size: Float): TextUnit = (size * textGrowth() / resources.configuration.fontScale).sp

/** The largest size, up to [max], at which each of [texts] fits in [width], or null if it's too small to read. */
internal fun Context.fittingText(texts: List<String>, width: Dp, max: Float): Float? {
    val metrics = resources.displayMetrics
    val paint = TextPaint().apply {
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, widgetSp(max).value, metrics)
    }
    val widest = texts.maxOf(paint::measureText)
    val available = width.value * metrics.density * FitMargin
    val size = if (widest <= available) max else max * available / widest
    return size.takeIf { it >= MinText }
}
