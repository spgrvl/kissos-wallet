package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.wallet.ui.theme.White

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
        colors = ButtonDefaults.buttonColors(containerColor = UI.colors.primary, contentColor = White),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        ButtonText(text, White)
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
