package com.spgrvl.kissos.design.l0_system

import androidx.compose.ui.graphics.Color

private const val TintOnWhite = 0.14f
private const val TintOnBlack = 0.22f

@Deprecated("Old design system. Use `:ivy-design` and Material3")
interface KissosColors {
    val pure: Color
    val pureInverse: Color

    val gray: Color
    val medium: Color
    val mediumInverse: Color

    /** For links, icons and outlines on the page. What's behind text is [primaryFill]. */
    val primary: Color
    val primary1: Color

    /** For buttons and big cards, with [onPrimary] on them. */
    val primaryFill: Color
    val onPrimary: Color

    /** For quiet cards and what's selected, with the usual text or [primary] on it. */
    val primaryTint: Color
        get() = primary.copy(alpha = if (isLight) TintOnWhite else TintOnBlack)

    val green: Color
    val green1: Color

    val orange: Color
    val orange1: Color

    val red: Color
    val red1: Color
    val red1Inverse: Color

    val isLight: Boolean
}
