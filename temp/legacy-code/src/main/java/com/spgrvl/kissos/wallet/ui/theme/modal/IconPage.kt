package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageSearch
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormTile
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid

private const val IconsInRow = 4

internal val IconGroups = listOf(
    R.array.icons_money,
    R.array.icons_banks,
    R.array.icons_home,
    R.array.icons_food,
    R.array.icons_move,
    R.array.icons_shop,
    R.array.icons_health,
    R.array.icons_people,
    R.array.icons_fun,
    R.array.icons_work,
    R.array.icons_devices,
    R.array.icons_nature,
    R.array.icons_signs,
    R.array.icons_brands,
    R.array.icons_crypto,
)

@Immutable
internal data class IconGroup(val title: String, val icons: List<NamedIcon>)

/** @property words others that find it in a search, e.g. "supermarket" for a trolley */
@Immutable
internal data class NamedIcon(val icon: String, val name: String, val words: String)

/** All the icons with their names. Tapping one picks it and closes the page. */
@Composable
fun IconPage(
    selected: String?,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var typed by remember { mutableStateOf(TextFieldValue()) }
    val groups = IconGroups.map { iconGroup(stringArrayResource(it).asList()) }
    val found = remember(groups, typed.text) { groups.search(typed.text) }
    CoverPage(title = stringResource(R.string.which_icon), onBack = onBack, modifier = modifier, scrolls = false) {
        PageSearch(typed = typed, hint = stringResource(R.string.search_icon_hint), onType = { typed = it })
        if (found.isEmpty()) PageText(stringResource(R.string.search_nothing_found))
        LazyColumn(Modifier.weight(1f).testTag("icons"), contentPadding = PaddingValues(bottom = 24.dp)) {
            found.forEach { group ->
                item { MenuSection(group.title, spaceAbove = 16.dp) }
                items(group.icons.chunked(IconsInRow)) { row ->
                    TileGrid(columns = IconsInRow, tiles = row) { icon, tile ->
                        FormTile(
                            icon = icon.icon,
                            defaultIcon = R.drawable.ic_custom_category_s,
                            label = icon.name,
                            isSelected = icon.icon == selected,
                            onClick = {
                                onPick(icon.icon)
                                onBack()
                            },
                            modifier = tile.testTag(icon.icon),
                        )
                    }
                }
            }
        }
    }
}

/** From the resources: the group's title, then "icon|name|words" for each. */
internal fun iconGroup(items: List<String>): IconGroup = IconGroup(
    title = items.first(),
    icons = items.drop(1).map { item ->
        val (icon, name, words) = item.split('|')
        NamedIcon(icon, name, words)
    },
)

/** The icons whose name, other words or group match, e.g. "καφες" or "φαγητό". */
internal fun List<IconGroup>.search(query: String): List<IconGroup> {
    if (query.isBlank()) return this
    return map { group ->
        val found = group.icons.filter { matchesSearch("${it.name} ${it.words} ${group.title}".forSearch(), query) }
        group.copy(icons = found)
    }.filter { it.icons.isNotEmpty() }
}
