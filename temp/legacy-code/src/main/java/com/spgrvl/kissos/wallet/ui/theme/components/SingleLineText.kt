package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

private val MinFontSize = 5.sp

/**
 * A short label with each word on its own line. A word too wide for the space (large system font,
 * long Greek words) makes the label smaller instead of breaking in the middle.
 */
@Composable
fun WordPerLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier,
        text = text.replace(' ', '\n'),
        style = style,
        autoSize = TextAutoSize.StepBased(
            minFontSize = MinFontSize,
            maxFontSize = style.fontSize,
        ),
        softWrap = false,
    )
}

/**
 * A text that must stay whole on one line, such as an amount: when the space is too narrow for it
 * (large system font, small screen) it gets smaller instead of breaking in the middle.
 */
@Composable
fun SingleLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier,
        text = text,
        style = style,
        autoSize = TextAutoSize.StepBased(
            minFontSize = MinFontSize,
            maxFontSize = style.fontSize,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
