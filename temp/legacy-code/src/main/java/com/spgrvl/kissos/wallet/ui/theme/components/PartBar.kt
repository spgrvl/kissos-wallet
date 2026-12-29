package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** How much of [whole] the [amount] is, from 0 to 1. */
fun part(amount: Double, whole: Double): Float =
    if (whole <= 0) 0f else (amount / whole).toFloat().coerceIn(0f, 1f)

/** Shows a [part] from 0 to 1. What it means is always written next to it too. */
@Composable
fun PartBar(part: Float, color: Color, track: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(part).fillMaxHeight().background(color, CircleShape))
    }
}
