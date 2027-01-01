package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf

@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun KissosOutlinedButton(
    text: String,
    @DrawableRes iconStart: Int?,
    modifier: Modifier = Modifier,
    solidBackground: Boolean = false,
    minWidth: Dp = Dp.Unspecified,
    minHeight: Dp = Dp.Unspecified,
    iconTint: Color = UI.colors.pureInverse,
    borderColor: Color = UI.colors.medium,
    textColor: Color = UI.colors.pureInverse,
    padding: Dp = 12.dp,
    singleLine: Boolean = false,
    onClick: () -> Unit,
) {
    val pure = UI.colors.pure
    val rFull = UI.shapes.rFull
    Row(
        modifier = modifier
            .clip(UI.shapes.rFull)
            .clickable(
                onClick = onClick,
            )
            .defaultMinSize(minWidth, minHeight)
            .border(2.dp, borderColor, UI.shapes.rFull)
            .thenIf(solidBackground) {
                background(pure, rFull)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (iconStart != null) {
            Spacer(Modifier.width(12.dp))

            KissosIcon(
                icon = iconStart,
                tint = iconTint,
            )
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(24.dp))
        }

        val textStyle = UI.typo.b2.style(
            fontWeight = FontWeight.Bold,
            color = textColor,
        ).copy(fontFeatureSettings = EvenDigits)
        if (singleLine) {
            SingleLineText(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(vertical = padding, horizontal = 4.dp),
                text = text,
                style = textStyle,
            )
        } else {
            Text(
                modifier = Modifier.padding(vertical = padding, horizontal = 4.dp),
                text = text,
                style = textStyle,
            )
        }

        Spacer(Modifier.width(24.dp))
    }
}
