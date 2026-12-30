package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style

private const val ChipAlpha = 0.14f

/** The one thing most people do on the page. */
@Composable
fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        modifier = modifier.fillMaxWidth().heightIn(min = 58.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = UI.colors.primaryFill,
            contentColor = UI.colors.onPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        ButtonText(text, if (enabled) UI.colors.onPrimary else secondaryTextColor)
    }
}

/** The other answer. */
@Composable
fun SecondButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        border = BorderStroke(2.dp, UI.colors.medium),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        onClick = onClick,
    ) {
        ButtonText(text, UI.colors.pureInverse)
    }
}

/** For what few people need. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = secondaryTextColor,
) {
    TextButton(modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), onClick = onClick) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun ButtonText(text: String, color: Color) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.Bold).copy(fontSize = 17.sp)
    )
}

/** What the page is about, under its title or between its parts. */
@Composable
fun PageText(text: String, modifier: Modifier = Modifier, color: Color = secondaryTextColor) {
    Text(
        modifier = modifier.padding(horizontal = 24.dp),
        text = text,
        style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Normal)
    )
}

/** The title of a page that isn't a [MenuPage]. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp)
            .semantics { heading() },
        text = text,
        style = UI.typo.h2.style(fontWeight = FontWeight.Black)
    )
}

/** A small button for a choice or a tool, which shows what is chosen. */
@Composable
fun IconChip(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconAtEnd: Boolean = false,
) {
    val chipIcon = @Composable {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = UI.colors.pureInverse,
        )
    }
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!iconAtEnd) chipIcon()
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = text,
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
        if (iconAtEnd) chipIcon()
    }
}

/** [MainButton] for the bottom of a sheet, beside its close button. */
@Composable
fun SheetMainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        modifier = modifier.heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = UI.colors.primaryFill,
            contentColor = UI.colors.onPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
        onClick = onClick,
    ) {
        ButtonText(text, UI.colors.onPrimary)
    }
}

/** In the middle of a page with nothing to show, or that says how something went. */
@Suppress("LongParameterList")
@Composable
fun BigMessage(
    @DrawableRes icon: Int,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    color: Color = UI.colors.primary,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(88.dp).background(color.copy(alpha = ChipAlpha), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(42.dp),
                painter = painterResource(icon),
                contentDescription = null,
                tint = color,
            )
        }
        Text(
            modifier = Modifier.semantics { heading() },
            text = title,
            textAlign = TextAlign.Center,
            style = UI.typo.nB1.style(fontWeight = FontWeight.Black).copy(fontSize = 22.sp)
        )
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        )
    }
}
