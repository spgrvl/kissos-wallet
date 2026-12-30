package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White

private const val SelectedAlpha = 0.14f

/** One of a few answers on a page, with what it means under it. */
@Composable
fun ChoiceCard(
    title: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val color = UI.colors.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) color.copy(alpha = SelectedAlpha) else UI.colors.pure)
            .border(2.dp, if (selected) color else UI.colors.medium, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = UI.typo.nB1.style(fontWeight = FontWeight.Bold).copy(fontSize = 16.sp))
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                        .copy(fontSize = 14.sp)
                )
            }
        }
        RadioButton(
            selected = selected,
            // The whole card is the button
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = color, unselectedColor = secondaryTextColor),
        )
    }
}

/** One of many that can be picked together. */
@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = UI.colors.primary,
                    uncheckedColor = secondaryTextColor,
                    checkmarkColor = White,
                ),
            )
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

/** Something that's on, e.g. a filter; a tap takes it off. */
@Composable
fun RemovableChip(text: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(UI.colors.primary)
            .clickable(
                onClickLabel = stringResource(R.string.remove),
                role = Role.Button,
                onClick = onRemove,
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = text,
            style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.Bold)
        )
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(R.drawable.ic_outline_clear_24),
            contentDescription = null,
            tint = White,
        )
    }
}
