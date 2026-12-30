package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.CheckRow
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageSearch
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormName
import kotlinx.collections.immutable.ImmutableList

/** From this many on, there's a search field over them. */
private const val EnoughToSearch = 6

/** What can be done with the tags themselves. [uses] is how many transactions have each one. */
@Immutable
data class TagChanges(
    val uses: Map<TagId, Int>,
    val onAdd: (String) -> Unit,
    val onRename: (Tag, String) -> Unit,
    val onDelete: (Tag) -> Unit,
)

/** Picks tags. Without [changes] there is no way to add, rename or delete one, e.g. in a filter. */
@Composable
fun BoxScope.TagsPage(
    tags: ImmutableList<Tag>,
    selected: ImmutableList<TagId>,
    onToggle: (tag: Tag, on: Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    changes: TagChanges? = null,
) {
    var changing by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf<Tag?>(null) }
    var adding by remember { mutableStateOf(false) }
    // The last one was deleted
    val isChanging = changing && tags.isNotEmpty()

    CoverPage(
        title = stringResource(if (isChanging) R.string.change_tags else R.string.which_tags),
        onBack = { if (isChanging) changing = false else onDone() },
        modifier = modifier,
        buttons = {
            if (!isChanging) DoneButton(count = tags.count { it.id in selected }, onDone = onDone)
        },
    ) {
        PageText(
            stringResource(if (isChanging) R.string.change_tags_hint else R.string.which_tags_hint),
            Modifier.padding(bottom = 8.dp),
        )
        TagRows(tags) { tag ->
            if (isChanging) {
                MenuRow(icon = R.drawable.ic_vue_money_tag, title = tag.name.value, onClick = { opened = tag })
            } else {
                TagRow(tag = tag, checked = tag.id in selected, onToggle = { onToggle(tag, it) })
            }
        }
        if (changes != null && !isChanging) {
            TagButtons(canChange = tags.isNotEmpty(), onAdd = { adding = true }, onChange = { changing = true })
        }
    }
    val tag = opened
    if (changes != null && (adding || tag != null)) {
        TagPage(
            tag = tag,
            changes = changes,
            onBack = {
                adding = false
                opened = null
            },
        )
    }
}

@Composable
private fun TagRows(tags: ImmutableList<Tag>, row: @Composable (Tag) -> Unit) {
    var typed by remember { mutableStateOf(TextFieldValue()) }
    if (tags.size >= EnoughToSearch) {
        PageSearch(typed = typed, hint = stringResource(R.string.search_tag_hint), onType = { typed = it })
    }
    val found = tags.filter { matchesSearch(it.name.value.forSearch(), typed.text) }
    found.forEach { row(it) }
    if (found.isEmpty() && typed.text.isNotBlank()) PageText(stringResource(R.string.search_nothing_found))
}

@Composable
private fun TagRow(tag: Tag, checked: Boolean, onToggle: (Boolean) -> Unit) {
    CheckRow(title = tag.name.value, checked = checked, onCheckedChange = onToggle) {
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(R.drawable.ic_vue_money_tag),
            contentDescription = null,
            tint = UI.colors.pureInverse,
        )
    }
}

@Composable
private fun DoneButton(count: Int, onDone: () -> Unit) {
    MainButton(
        text = if (count == 0) {
            stringResource(R.string.no_tags_chosen)
        } else {
            pluralStringResource(R.plurals.tags_chosen, count, count)
        },
        onClick = onDone,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("tags_done"),
    )
}

/** Side by side, or one under the other when the text is large. */
@Composable
private fun TagButtons(canChange: Boolean, onAdd: () -> Unit, onChange: () -> Unit) {
    val add = @Composable { modifier: Modifier ->
        ActionButton(
            icon = R.drawable.ic_plus,
            text = stringResource(R.string.new_tag),
            onClick = onAdd,
            modifier = modifier.testTag("new_tag"),
        )
    }
    val change = @Composable { modifier: Modifier ->
        ActionButton(
            icon = R.drawable.ic_edit,
            text = stringResource(R.string.change_tags),
            onClick = onChange,
            modifier = modifier,
        )
    }
    val around = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(around, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            add(Modifier)
            if (canChange) change(Modifier)
        }
    } else {
        Row(around.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            add(Modifier.weight(1f).fillMaxHeight())
            if (canChange) change(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A new tag, or a change to [tag]. */
@Composable
private fun BoxScope.TagPage(tag: Tag?, changes: TagChanges, onBack: () -> Unit) {
    val before = tag?.name?.value.orEmpty()
    var name by remember { mutableStateOf(TextFieldValue(before, TextRange(before.length))) }
    var asksToDelete by remember { mutableStateOf(false) }
    CoverPage(
        title = stringResource(if (tag == null) R.string.new_tag else R.string.change_tag),
        onBack = onBack,
        buttons = {
            MainButton(
                text = stringResource(R.string.save),
                enabled = name.text.isNotBlank(),
                onClick = {
                    if (tag == null) changes.onAdd(name.text) else changes.onRename(tag, name.text)
                    onBack()
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("save_tag"),
            )
        },
    ) {
        FormName(name = name, focusFirst = tag == null, onType = { name = it })
        if (tag != null) {
            val uses = changes.uses[tag.id] ?: 0
            PageText(
                text = if (uses == 0) {
                    stringResource(R.string.tag_unused)
                } else {
                    pluralStringResource(R.plurals.tag_uses, uses, uses)
                },
                modifier = Modifier.padding(vertical = 12.dp),
            )
            MenuRow(
                icon = R.drawable.ic_vue_main_trash,
                title = stringResource(R.string.delete),
                danger = true,
                onClick = { asksToDelete = true },
            )
        }
    }
    DeleteModal(
        title = stringResource(R.string.delete_tag, before),
        description = stringResource(R.string.delete_tag_hint),
        visible = asksToDelete,
        yes = stringResource(R.string.delete_her),
        no = stringResource(R.string.keep_her),
        dismiss = { asksToDelete = false },
    ) {
        if (tag != null) changes.onDelete(tag)
        onBack()
    }
}
