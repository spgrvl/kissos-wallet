package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R

/** From this text size on, a row's value goes under its title instead of beside it. */
private const val LargeFontScale = 1.3f

/** Digits as tall as the capital letters: by default this font's 2026 goes up and down. */
const val EvenDigits = "lnum"

/** For descriptions and values: quieter than the titles, but still easy to read on both themes, unlike Gray. */
val secondaryTextColor: Color
    @Composable get() = UI.colors.pureInverse.copy(alpha = 0.7f)

/**
 * A row that opens something.
 *
 * @param value what's chosen now, shown beside the title
 * @param danger shows the title in red, for what can't be undone
 */
@Composable
fun MenuRow(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    danger: Boolean = false,
) {
    val valueBelow = LocalDensity.current.fontScale >= LargeFontScale
    RowLayout(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        icon = icon,
        title = title,
        description = description ?: value.takeIf { valueBelow },
        color = if (danger) UI.colors.red else UI.colors.pureInverse,
    ) {
        if (value != null && !valueBelow) {
            Text(text = value, style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Medium))
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = secondaryTextColor,
        )
    }
}

/** A row that only says something. */
@Composable
fun InfoRow(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    RowLayout(
        modifier = modifier,
        icon = icon,
        title = title,
        description = description,
        color = UI.colors.pureInverse,
        end = {},
    )
}

/** A row that turns something on or off, from anywhere on it. */
@Composable
fun MenuSwitchRow(
    @DrawableRes icon: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    RowLayout(
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        icon = icon,
        title = title,
        description = description,
        color = UI.colors.pureInverse,
    ) {
        Switch(
            checked = checked,
            // The whole row is the switch
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = UI.colors.primaryFill,
                checkedThumbColor = UI.colors.onPrimary,
            )
        )
    }
}

@Composable
private fun RowLayout(
    @DrawableRes icon: Int,
    title: String,
    description: String?,
    color: Color,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(UI.colors.medium),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = color,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = UI.typo.b2.style(color = color, fontWeight = FontWeight.Bold)
                        .copy(fontFeatureSettings = EvenDigits)
                )
                if (description != null) {
                    Text(
                        text = description,
                        // The "n" styles' font has all the Greek letters
                        style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                            .copy(fontSize = 14.sp)
                    )
                }
            }
            end()
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}
