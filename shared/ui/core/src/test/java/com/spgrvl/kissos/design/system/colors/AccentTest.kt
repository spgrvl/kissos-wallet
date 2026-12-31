package com.spgrvl.kissos.design.system.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.spgrvl.kissos.base.legacy.AppColor
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentTest {
    /** The least contrast for text that everyone can read (WCAG AA). */
    private val readable = 4.5f

    @Test
    fun `every color can be read, in light and in dark`() {
        for (color in AppColor.entries) {
            for (dark in listOf(false, true)) {
                val accent = color.accent(dark)
                val page = if (dark) Color(0xFF111114) else Color(0xFFFAFAFA)
                val tint = accent.text.copy(alpha = if (dark) 0.22f else 0.14f).compositeOver(page)
                val name = "$color, dark $dark"
                check("$name, link", accent.text, page)
                check("$name, link on a card", accent.text, tint)
                check("$name, on a button", accent.onFill, accent.fill)
                check("$name, on what is filled with the link color", accent.onText, accent.text)
            }
        }
    }

    private fun check(name: String, text: Color, background: Color) {
        val lights = listOf(text.luminance(), background.luminance())
        val contrast = (lights.max() + 0.05f) / (lights.min() + 0.05f)
        assertTrue("$name: $contrast", contrast >= readable)
    }
}
