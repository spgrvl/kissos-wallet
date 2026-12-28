package com.spgrvl.kissos.domain.legacy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.KISSOS_COLOR_PICKER_COLORS_FREE
import com.spgrvl.kissos.design.KISSOS_COLOR_PICKER_COLORS_PREMIUM
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.dynamicContrast
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.densityScope
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.frp.test.TestingContext
import com.spgrvl.kissos.legacy.frp.onScreenStart
import com.spgrvl.kissos.ui.R
import kotlinx.coroutines.launch

@Deprecated("Old design system. Use `:ivy-design` and Material3")
private data class KissosColor(
    val color: Color,
)

@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Suppress("ParameterNaming")
@Composable
fun ColumnScope.KissosColorPicker(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    Text(
        modifier = Modifier.padding(horizontal = 32.dp),
        text = stringResource(R.string.choose_color),
        style = UI.typo.b2.style(
            color = UI.colors.pureInverse,
            fontWeight = FontWeight.ExtraBold
        )
    )

    Spacer(Modifier.height(16.dp))

    ColorRow(selectedColor = selectedColor, onColorSelected = onColorSelected)
}

private val EdgeSpace = 48.dp

/** True also before the row is laid out, when there's nothing to move yet. */
private fun LazyListState.showsWhole(index: Int): Boolean {
    val shown = layoutInfo.visibleItemsInfo
    val end = layoutInfo.viewportEndOffset
    return shown.isEmpty() || shown.any { it.index == index && it.offset >= 0 && it.offset + it.size <= end }
}

/** All the colours, side by side. */
@Suppress("ParameterNaming")
@Composable
fun ColorRow(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kissosColors = (KISSOS_COLOR_PICKER_COLORS_FREE + KISSOS_COLOR_PICKER_COLORS_PREMIUM)
        .map { KissosColor(color = it) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    // The one before stays in sight, so the row doesn't look like it starts there
    val edge = with(LocalDensity.current) { -EdgeSpace.roundToPx() }
    LaunchedEffect(selectedColor) {
        val index = kissosColors.indexOfFirst { it.color == selectedColor }
        if (!TestingContext.inTest && index != -1 && !listState.showsWhole(index)) {
            listState.animateScrollToItem(index = index, scrollOffset = edge)
        }
    }

    densityScope {
        onScreenStart {
            if (TestingContext.inTest) return@onScreenStart // listState.scrollToItem breaks the tests
            // java.lang.IllegalStateException: pending composition has not been applied

            val selectedColorIndex = kissosColors.indexOfFirst { it.color == selectedColor }
            if (selectedColorIndex != -1) {
                coroutineScope.launch {
                    listState.scrollToItem(
                        index = selectedColorIndex,
                        scrollOffset = edge,
                    )
                }
            }
        }
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        state = listState
    ) {
        items(
            count = kissosColors.size
        ) { index ->
            ColorItem(
                index = index,
                kissosColor = kissosColors[index],
                selectedColor = selectedColor,
                onSelected = {
                    onColorSelected(it.color)
                }
            )
        }
    }
}

@Composable
@Suppress("ParameterNaming")
private fun ColorItem(
    index: Int,
    kissosColor: KissosColor,
    selectedColor: Color,
    onSelected: (KissosColor) -> Unit
) {
    val color = kissosColor.color
    val selected = color == selectedColor

    if (index == 0) {
        Spacer(Modifier.width(24.dp))
    }

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .size(48.dp)
            .background(color, CircleShape)
            .thenIf(selected) {
                border(width = 4.dp, color = color.dynamicContrast(), CircleShape)
            }
            .clickable(onClick = {
                onSelected(kissosColor)
            })
            .testTag("color_item_${kissosColor.color.value}")
    )

    Spacer(Modifier.width(if (selected) 16.dp else 24.dp))
}
