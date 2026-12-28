package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import kotlinx.collections.immutable.ImmutableList

/** A page of rows, e.g. settings: the back button, the [title] and the rows in [content]. */
@Composable
fun MenuPage(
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
fun MenuSection(text: String, modifier: Modifier = Modifier, spaceAbove: Dp = 24.dp) {
    Text(
        modifier = modifier
            .padding(start = 24.dp, end = 24.dp, top = spaceAbove, bottom = 4.dp)
            .semantics { heading() },
        text = text,
        // The other font draws digits at different heights
        style = (if (text.any { it.isDigit() }) UI.typo.nB2 else UI.typo.b2).style(
            color = secondaryTextColor,
            fontWeight = FontWeight.Bold,
        )
    )
}

/** Picks one of a few options; picking one closes it. [more] goes under them, e.g. to add one. */
@Composable
fun <T> ChoiceDialog(
    title: String,
    options: ImmutableList<T>,
    selected: T,
    name: @Composable (T) -> String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    more: @Composable () -> Unit = {},
    onPick: (T) -> Unit,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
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
                more()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
