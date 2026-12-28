package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style

private const val ActionAlpha = 0.14f

/** A key of the keypads for amounts. [isAction] is for the ones that calculate instead of typing a digit. */
@Composable
fun KeypadKey(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, isAction: Boolean = false) {
    KeyBox(onClick = onClick, isAction = isAction, modifier = modifier) {
        Text(text = text, style = UI.typo.nH2.style(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
fun KeypadIconKey(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeyBox(onClick = onClick, isAction = false, modifier = modifier) {
        Icon(painter = painterResource(icon), contentDescription = description, tint = UI.colors.pureInverse)
    }
}

@Composable
private fun KeyBox(
    onClick: () -> Unit,
    isAction: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isAction) UI.colors.primary.copy(alpha = ActionAlpha) else UI.colors.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
