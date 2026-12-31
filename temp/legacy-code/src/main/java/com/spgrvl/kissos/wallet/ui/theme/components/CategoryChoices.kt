package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid
import kotlinx.collections.immutable.ImmutableList
import java.util.UUID

private const val Columns = 3

@Immutable
class CategoryTile(val id: UUID, val name: String, val look: ChoiceLook)

/** Picks a category, or none when [canBeNone]. */
@Suppress("LongParameterList")
@Composable
fun CategoryDialog(
    categories: ImmutableList<Pair<UUID, String>>,
    selected: UUID?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    canBeNone: Boolean = true,
    onPick: (UUID?) -> Unit,
) {
    val details = rememberChoiceDetails()
    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        SheetTitle(stringResource(R.string.which_category_one))
        CategoryTiles(
            tiles = categories.map { (id, name) -> CategoryTile(id, name, details.category(id)) },
            selected = selected,
            onPick = onPick,
        )
        if (canBeNone) {
            ChoiceAction(
                icon = R.drawable.ic_vue_money_tag,
                text = stringResource(R.string.without_category),
                onClick = { onPick(null) },
            )
        }
    }
}

@Composable
fun CategoryTiles(
    tiles: List<CategoryTile>,
    selected: UUID?,
    onPick: (UUID) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((UUID) -> Unit)? = null,
) {
    TileGrid(columns = Columns, tiles = tiles, modifier = modifier, sides = 0.dp) { tile, tileModifier ->
        Tile(
            tile = tile,
            isSelected = tile.id == selected,
            onClick = { onPick(tile.id) },
            onLongPress = onLongPress?.let { { it(tile.id) } },
            modifier = tileModifier,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tile(
    tile: CategoryTile,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val primary = UI.colors.primary
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) UI.colors.primaryTint else UI.colors.medium)
            .thenIf(isSelected) { border(2.dp, primary, shape) }
            .semantics { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = onLongPress?.let { stringResource(R.string.edit_category) },
                onLongClick = onLongPress,
                onClick = onClick,
            )
            .heightIn(min = 100.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag("choose_category_button"),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val color = tile.look.color ?: UI.colors.pure
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center,
        ) {
            ItemIconSDefaultIcon(
                iconName = tile.look.iconName,
                defaultIcon = R.drawable.ic_custom_category_s,
                tint = cardTextColor(color),
            )
        }
        Text(
            text = tile.name,
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(fontWeight = FontWeight.Bold)
        )
    }
}
