package com.spgrvl.kissos.reports

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.CheckRow
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle

internal class PickOption<T>(val id: T, val name: String, val icon: @Composable () -> Unit)

/** Picks some of the [options]. None [picked] means all of them, and so does picking every one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> PickPage(
    title: String,
    options: List<PickOption<T>>,
    picked: Set<T>,
    @StringRes allText: Int,
    @StringRes noneText: Int,
    @PluralsRes countText: Int,
    onDone: (Set<T>) -> Unit,
) {
    val nav = navigation()
    val all = options.map { it.id }.toSet()
    var chosen by remember { mutableStateOf(picked.ifEmpty { all }) }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("pick_page")) {
            item { PageTitle(title) }
            item {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconChip(
                        icon = R.drawable.ic_check,
                        text = stringResource(allText),
                        onClick = { chosen = all },
                    )
                    IconChip(
                        icon = R.drawable.ic_outline_clear_24,
                        text = stringResource(noneText),
                        onClick = { chosen = emptySet() },
                    )
                }
            }
            items(options) { option ->
                CheckRow(
                    title = option.name,
                    checked = option.id in chosen,
                    onCheckedChange = { chosen = if (it) chosen + option.id else chosen - option.id },
                    icon = option.icon,
                )
            }
        }
        MainButton(
            text = countText(countText, chosen.size),
            enabled = chosen.isNotEmpty(),
            onClick = { onDone(if (chosen == all) emptySet() else chosen) },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("pick_done"),
        )
    }
}
