package com.spgrvl.kissos.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import kotlinx.collections.immutable.ImmutableList

/** From this text size on, a row's value goes under its title instead of beside it. */
private const val LargeFontScale = 1.3f

/** For descriptions and values: quieter than the titles, but still easy to read on both themes, unlike Gray. */
private val secondaryText: Color
    @Composable get() = UI.colors.pureInverse.copy(alpha = 0.7f)

/** A settings page: the back button, the [title] and the rows in [content]. */
@Composable
internal fun SettingsPage(
    title: String,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val nav = navigation()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        stickyHeader {
            KissosToolbar(onBack = { nav.onBackPressed() })
        }
        item {
            Text(
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp)
                    .semantics { heading() },
                text = title,
                style = UI.typo.h2.style(fontWeight = FontWeight.Black)
            )
        }
        content()
        item {
            Spacer(Modifier.height(48.dp))
        }
    }
}

/** The name of a group of rows. */
@Composable
internal fun SettingsSection(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp)
            .semantics { heading() },
        text = text,
        style = UI.typo.b2.style(color = secondaryText, fontWeight = FontWeight.Bold)
    )
}

/**
 * A row that opens something.
 *
 * @param value what's chosen now, shown beside the title
 * @param danger shows the title in red, for what can't be undone
 */
@Composable
internal fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    danger: Boolean = false,
) {
    val valueBelow = LocalDensity.current.fontScale >= LargeFontScale
    RowLayout(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        icon = icon,
        title = title,
        description = description ?: value.takeIf { valueBelow },
        color = if (danger) UI.colors.red else UI.colors.pureInverse,
    ) {
        if (value != null && !valueBelow) {
            Text(text = value, style = UI.typo.nB2.style(color = secondaryText, fontWeight = FontWeight.Medium))
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = secondaryText,
        )
    }
}

/** A row that turns something on or off, from anywhere on it. */
@Composable
internal fun SettingsSwitchRow(
    @DrawableRes icon: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    RowLayout(
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        icon = icon,
        title = title,
        description = description,
        color = UI.colors.pureInverse,
    ) {
        Switch(
            checked = checked,
            // The whole row is the switch
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = UI.colors.primary, checkedThumbColor = White)
        )
    }
}

@Composable
private fun RowLayout(
    @DrawableRes icon: Int,
    title: String,
    description: String?,
    color: Color,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(UI.colors.medium),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = color,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(text = title, style = UI.typo.b2.style(color = color, fontWeight = FontWeight.Bold))
                if (description != null) {
                    Text(
                        text = description,
                        // The "n" styles' font has all the Greek letters
                        style = UI.typo.nB2.style(color = secondaryText, fontWeight = FontWeight.Normal)
                            .copy(fontSize = 14.sp)
                    )
                }
            }
            end()
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

/** Picks one of a few options; picking one closes it. */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: ImmutableList<T>,
    selected: T,
    name: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = option == selected,
                                role = Role.RadioButton,
                                onClick = { onPick(option) }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(name(option))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

/** One thing to do in an [ActionsDialog], and what it's for. */
internal class SettingsAction(val title: String, val description: String, val onClick: () -> Unit)

/** Asks which of a few things to do; picking one closes it. */
@Composable
internal fun ActionsDialog(
    title: String,
    actions: ImmutableList<SettingsAction>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.forEach { action ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(UI.shapes.r4)
                            .background(UI.colors.medium)
                            .clickable(role = Role.Button) {
                                onDismiss()
                                action.onClick()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(text = action.title, fontWeight = FontWeight.Bold, color = UI.colors.pureInverse)
                        Text(text = action.description)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
