package com.spgrvl.kissos.design.system.colors

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.spgrvl.kissos.base.legacy.AppColor

/**
 * The app's color. One shade isn't readable everywhere: on black, what's written needs a lighter one than
 * what's behind white text.
 *
 * @param text for links, icons and outlines on the page
 * @param onText for what's on something filled with [text]
 * @param fill for buttons and big cards
 * @param onFill for what's on [fill]
 */
@Immutable
data class Accent(val text: Color, val onText: Color, val fill: Color, val onFill: Color)

/** Whether the phone makes colors from its wallpaper. */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val hasPhoneColors: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The colors for what the user picked; [color] is also for phones without colors of their own. */
@Composable
fun rememberAccent(color: AppColor, phoneColors: Boolean, dark: Boolean): Accent {
    val context = LocalContext.current
    // A new wallpaper changes the configuration
    val configuration = LocalConfiguration.current
    return remember(color, phoneColors, dark, context, configuration) {
        if (phoneColors && hasPhoneColors) {
            val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            Accent(
                text = scheme.primary,
                onText = scheme.onPrimary,
                fill = scheme.primary,
                onFill = scheme.onPrimary,
            )
        } else {
            color.accent(dark)
        }
    }
}

@Suppress("MagicNumber")
fun AppColor.accent(dark: Boolean): Accent = when (this) {
    AppColor.Purple -> if (dark) {
        onBlack(text = 0xFFAB9CFF, onText = 0xFF1D1446, fill = 0xFF7053FF)
    } else {
        onWhite(text = 0xFF5636EA, fill = 0xFF6B4DFF)
    }

    AppColor.Lavender -> if (dark) {
        onBlack(text = 0xFFC0B3FF, onText = 0xFF1D1446, fill = 0xFFC0B3FF, onFill = Color(0xFF1D1446))
    } else {
        onWhite(text = 0xFF6546B3, fill = 0xFF7558C4)
    }

    AppColor.Blue -> if (dark) {
        onBlack(text = 0xFF96B9FF, onText = 0xFF0A2050, fill = 0xFF2A68DF)
    } else {
        onWhite(text = 0xFF1755C4, fill = 0xFF1B5FD9)
    }

    AppColor.Raspberry -> if (dark) {
        onBlack(text = 0xFFFFA6CB, onText = 0xFF4A0F2C, fill = 0xFFBB3D79)
    } else {
        onWhite(text = 0xFFA8326E, fill = 0xFFA8326E)
    }
}

private fun onWhite(text: Long, fill: Long): Accent =
    Accent(text = Color(text), onText = KissosColors.White, fill = Color(fill), onFill = KissosColors.White)

private fun onBlack(text: Long, onText: Long, fill: Long, onFill: Color = KissosColors.White): Accent =
    Accent(text = Color(text), onText = Color(onText), fill = Color(fill), onFill = onFill)
