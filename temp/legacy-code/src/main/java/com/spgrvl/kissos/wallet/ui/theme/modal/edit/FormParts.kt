package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText

private const val SelectedAlpha = 0.14f

/** The name of a category or an account. */
@Composable
fun FormName(
    name: TextFieldValue,
    focusFirst: Boolean,
    onType: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember { FocusRequester() }
    val view = LocalView.current
    LaunchedEffect(focusFirst) {
        if (focusFirst) focus.requestFocus()
    }
    OutlinedTextField(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .focusRequester(focus),
        value = name,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        textStyle = UI.typo.b2.style(fontWeight = FontWeight.Bold),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { hideKeyboard(view) }),
        onValueChange = onType,
    )
}

/** The [usual] icons and a [last] tile that shows all of them, or the picked one that isn't usual. */
@Suppress("LongParameterList")
@Composable
fun FormIcons(
    usual: List<Pair<String, Int>>,
    @StringRes last: Int,
    @DrawableRes defaultIcon: Int,
    selected: String?,
    onPick: (String) -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val other = selected?.takeIf { icon -> usual.none { it.first == icon } }
    TileGrid(columns = usual.size + 1, tiles = usual + (other to last), modifier = modifier) { (icon, label), tile ->
        FormTile(
            icon = icon,
            defaultIcon = defaultIcon,
            label = stringResource(label),
            isSelected = icon != null && icon == selected,
            onClick = { if (label == last) onShowAll() else icon?.let(onPick) },
            modifier = tile,
        )
    }
}

/** Tiles of the same size, two in a row when the text is large. */
@Composable
fun <T> TileGrid(
    columns: Int,
    tiles: List<T>,
    modifier: Modifier = Modifier,
    tile: @Composable (T, Modifier) -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val inRow = if (LocalDensity.current.fontScale >= LargeText) 2 else columns
        tiles.chunked(inRow).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) }
                repeat(inRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
fun FormTile(
    icon: String?,
    @DrawableRes defaultIcon: Int,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val color = if (isSelected) UI.colors.primary else UI.colors.pureInverse
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) UI.colors.primary.copy(alpha = SelectedAlpha) else UI.colors.medium)
            .thenIf(isSelected) { border(2.dp, color, shape) }
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ItemIconSDefaultIcon(iconName = icon, defaultIcon = defaultIcon, tint = color)
        Text(
            text = label,
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}
