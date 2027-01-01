package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AboveSheets
import java.util.UUID

/** Darker than the theme's red, so that white text on it is easy to read. */
private val DeleteColor = Color(0xFFB3263B)
private val LightScrim = Color(0x73111114)
private const val DarkScrimAlpha = 0.85f

/** What dims the page behind a window. A dark page turns grey, or else the window's edges can't be seen. */
@Composable
fun scrim(): Color = if (UI.colors.isLight) LightScrim else UI.colors.medium.copy(alpha = DarkScrimAlpha)

/** Over the bottom of the page. A tap outside it, or the phone's back button, closes it. */
@Composable
fun BoxScope.BottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AddModalBackHandling(modalId = remember { UUID.randomUUID() }, visible = visible, action = onDismiss)
    AnimatedVisibility(
        modifier = Modifier.zIndex(AboveSheets).matchParentSize(),
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim())
                .testTag("modal_outside_blur")
                .clickable(
                    interactionSource = rememberInteractionSource(),
                    indication = null,
                    onClick = onDismiss,
                )
        )
    }
    AnimatedVisibility(
        modifier = Modifier.zIndex(AboveSheets).align(Alignment.BottomCenter),
        visible = visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(UI.colors.pure, UI.shapes.r2Top)
                .consumeClicks(rememberInteractionSource())
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(horizontal = 4.dp).semantics { heading() },
        text = text,
        style = UI.typo.nB1.style(fontWeight = FontWeight.Black).copy(fontSize = 22.sp, lineHeight = 28.sp)
    )
}

@Composable
fun SheetText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        text = text,
        style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
    )
}

/** What a sheet is for. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    SheetButton(
        text = text,
        onClick = onClick,
        background = UI.colors.primaryFill,
        color = UI.colors.onPrimary,
        modifier = modifier,
        icon = icon,
        enabled = enabled,
    )
}

/** For what can't be undone. */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SheetButton(
        text = text,
        onClick = onClick,
        background = DeleteColor,
        color = White,
        modifier = modifier,
        icon = R.drawable.ic_vue_main_trash,
        enabled = enabled,
    )
}

/** Leaves everything as it is. */
@Composable
fun KeepButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SheetButton(
        text = text,
        onClick = onClick,
        background = UI.colors.medium,
        color = UI.colors.pureInverse,
        modifier = modifier,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun SheetButton(
    text: String,
    onClick: () -> Unit,
    background: Color,
    color: Color,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val content = if (enabled) color else secondaryTextColor
    Button(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = color),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        if (icon != null) {
            Icon(
                modifier = Modifier.padding(end = 10.dp).size(20.dp),
                painter = painterResource(icon),
                contentDescription = null,
                tint = content,
            )
        }
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = UI.typo.nB1.style(color = content, fontWeight = FontWeight.Bold).copy(fontSize = 17.sp)
        )
    }
}
