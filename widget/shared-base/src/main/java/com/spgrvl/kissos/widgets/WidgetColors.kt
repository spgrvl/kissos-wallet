package com.spgrvl.kissos.widgets

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider

/** They follow the phone's dark mode, like the rest of the home screen. */
object WidgetColors {
    val card: ColorProvider = ColorProvider(day = Color.White, night = Color(0xFF1B1B20))
    val soft: ColorProvider = ColorProvider(day = Color(0xFFF1F0F4), night = Color(0xFF2C2B33))
    val ink: ColorProvider = ColorProvider(day = Color(0xFF111114), night = Color.White)
    val muted: ColorProvider = ColorProvider(day = Color(0xFF5F5D66), night = Color(0xFFBDBAC6))
    val line: ColorProvider = ColorProvider(day = Color(0xFFE3E1E8), night = Color(0xFF3A3942))
    val accent: ColorProvider = ColorProvider(day = Color(0xFF5B34F0), night = Color(0xFF8C75FF))
    val green: ColorProvider = ColorProvider(day = Color(0xFF0A7A5E), night = Color(0xFF5FE0BC))
    val warning: ColorProvider = ColorProvider(day = Color(0xFFC62828), night = Color(0xFFFF8A80))
}

/** A button's colors: a soft one for each thing you can add. */
@Suppress("MagicNumber")
enum class SoftColor(val background: ColorProvider, val text: ColorProvider) {
    Expense(
        background = ColorProvider(day = Color(0xFFE4DEFF), night = Color(0xFF3B3170)),
        text = ColorProvider(day = Color(0xFF3A1FB8), night = Color(0xFFDCD4FF)),
    ),
    Receipt(
        background = ColorProvider(day = Color(0xFFFFE9B8), night = Color(0xFF4F3B12)),
        text = ColorProvider(day = Color(0xFF6B4200), night = Color(0xFFFFE2A3)),
    ),
    Income(
        background = ColorProvider(day = Color(0xFFC6F2E4), night = Color(0xFF164A3C)),
        text = ColorProvider(day = Color(0xFF075C47), night = Color(0xFFB5F2DF)),
    ),
    Transfer(
        background = ColorProvider(day = Color(0xFFD6E6FF), night = Color(0xFF1E3A66)),
        text = ColorProvider(day = Color(0xFF123F8C), night = Color(0xFFCFE1FF)),
    ),
    Neutral(background = WidgetColors.soft, text = WidgetColors.ink),
}
