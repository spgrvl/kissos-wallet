package com.spgrvl.kissos.base.legacy

import androidx.compose.runtime.Immutable

@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Immutable
enum class Theme {
    LIGHT, DARK, AUTO, AMOLED_DARK;

    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK, AMOLED_DARK -> true
        AUTO -> systemInDarkTheme
    }
}
