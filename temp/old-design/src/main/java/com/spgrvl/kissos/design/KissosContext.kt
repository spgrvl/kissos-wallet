package com.spgrvl.kissos.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spgrvl.kissos.base.legacy.AppColor
import com.spgrvl.kissos.base.legacy.Theme

@Deprecated("Legacy code. Don't use it, please.")
abstract class KissosContext {
    @Deprecated("Old design system. Use `:ivy-design` and Material3")
    var theme: Theme by mutableStateOf(Theme.LIGHT)
        private set

    @Deprecated("Old design system. Use `:ivy-design` and Material3")
    var screenWidth: Int = -1
        get() {
            return if (field > 0) field else throw IllegalStateException("screenWidth not initialized")
        }

    @Deprecated("Old design system. Use `:ivy-design` and Material3")
    var screenHeight: Int = -1
        get() {
            return if (field > 0) field else throw IllegalStateException("screenHeight not initialized")
        }

    @Deprecated("Old design system. Use `:ivy-design` and Material3")
    fun switchTheme(theme: Theme) {
        this.theme = theme
    }

    /** What the user picked, kept while [phoneColors] is on. */
    var appColor: AppColor by mutableStateOf(AppColor.Purple)
        private set

    var phoneColors: Boolean by mutableStateOf(false)
        private set

    fun switchColors(appColor: AppColor, phoneColors: Boolean) {
        this.appColor = appColor
        this.phoneColors = phoneColors
    }
}
