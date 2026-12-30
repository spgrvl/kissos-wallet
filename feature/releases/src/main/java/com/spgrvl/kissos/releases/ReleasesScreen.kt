package com.spgrvl.kissos.releases

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.GreenDark
import com.spgrvl.kissos.wallet.ui.theme.components.BigMessage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val LabelAlpha = 0.16f

@Composable
fun ReleasesScreenImpl() {
    val viewModel: ReleasesViewModel = viewModel()
    ReleasesUi(uiState = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
internal fun ReleasesUi(uiState: ReleasesState, onEvent: (ReleasesEvent) -> Unit) {
    MenuPage(title = stringResource(R.string.releases), modifier = Modifier.testTag("releases")) {
        when (uiState) {
            is ReleasesState.Loading -> item { PageText(uiState.loadingMessage) }
            is ReleasesState.Error -> item {
                Column {
                    BigMessage(
                        icon = R.drawable.ic_vue_pc_wifi,
                        title = stringResource(R.string.releases_not_loaded),
                        text = stringResource(R.string.releases_check_internet),
                        modifier = Modifier.padding(top = 48.dp),
                    )
                    SecondButton(
                        text = stringResource(R.string.try_again),
                        onClick = { onEvent(ReleasesEvent.OnTryAgainClick) },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            is ReleasesState.Success -> releases(uiState.releasesInfo)
        }
    }
}

/** The installed version and any newer one open, the older ones only by their date until they're tapped. */
private fun LazyListScope.releases(releases: List<ReleaseInfo>) {
    // One that isn't in the list, e.g. of a build that wasn't released, has only the latest open
    val installed = releases.indexOfFirst { it.installed }.coerceAtLeast(0)
    items(releases.take(installed + 1)) { OpenRelease(it) }
    val older = releases.drop(installed + 1)
    if (older.isEmpty()) return
    item { MenuSection(stringResource(R.string.releases_older)) }
    items(older) { OlderRelease(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenRelease(release: ReleaseInfo) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .background(UI.colors.medium, RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                modifier = Modifier.semantics { heading() },
                text = longDate(release.releaseDate),
                style = UI.typo.nB1.style(fontWeight = FontWeight.Black).copy(fontSize = 18.sp)
            )
            if (release.installed) InstalledLabel()
        }
        VersionName(release.releaseName)
        Notes(release.releaseCommits)
    }
}

@Composable
private fun InstalledLabel() {
    val green = if (UI.colors.isLight) GreenDark else UI.colors.green
    Text(
        modifier = Modifier
            .background(green.copy(alpha = LabelAlpha), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        text = stringResource(R.string.releases_installed),
        style = UI.typo.nC.style(color = green, fontWeight = FontWeight.Bold)
    )
}

@Composable
private fun VersionName(name: String) {
    Text(text = name, style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal))
}

@Composable
private fun Notes(notes: List<String>) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        notes.forEach { note ->
            val style = UI.typo.nB2.style(fontWeight = FontWeight.Normal)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "•", style = style)
                Text(text = note, style = style)
            }
        }
    }
}

@Composable
private fun OlderRelease(release: ReleaseInfo) {
    var open by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (open) R.string.releases_open else R.string.releases_closed)
    Column(
        Modifier
            .fillMaxWidth()
            .semantics { stateDescription = state }
            .clickable(role = Role.Button) { open = !open }
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = longDate(release.releaseDate),
                        style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
                    )
                    VersionName(release.releaseName)
                }
                Icon(
                    modifier = Modifier.rotate(if (open) HalfTurn else 0f),
                    painter = painterResource(R.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = secondaryTextColor,
                )
            }
            if (open) Notes(release.releaseCommits)
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

private const val HalfTurn = 180f

/** "2026-12-24" as "24 Δεκεμβρίου 2026". */
@Composable
private fun longDate(date: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return runCatching {
        LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    }.getOrDefault(date)
}
