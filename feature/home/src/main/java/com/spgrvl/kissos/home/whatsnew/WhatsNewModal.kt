package com.spgrvl.kissos.home.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.ReleasesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.modal.BottomSheet
import com.spgrvl.kissos.wallet.ui.theme.modal.KeepButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle

/** Shows the release notes of a new version once, the first time Home opens after an update. */
@Composable
fun BoxWithConstraintsScope.WhatsNew() {
    val viewModel: WhatsNewViewModel = screenScopedViewModel()
    val state = viewModel.uiState()
    val language = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]?.language.orEmpty()
    LaunchedEffect(Unit) { viewModel.onEvent(WhatsNewEvent.Start(language)) }

    WhatsNewModal(
        notes = state.notes,
        dismiss = { viewModel.onEvent(WhatsNewEvent.Dismiss) },
    )
}

@Composable
private fun BoxWithConstraintsScope.WhatsNewModal(notes: List<String>, dismiss: () -> Unit) {
    val nav = navigation()
    BottomSheet(visible = notes.isNotEmpty(), onDismiss = dismiss) {
        SheetTitle(stringResource(R.string.whats_new_title))
        notes.flatMap { it.lines() }.map { it.removePrefix("•").trim() }.filter { it.isNotEmpty() }.forEach { note ->
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    modifier = Modifier.size(24.dp),
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = UI.colors.primary,
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = note,
                    style = UI.typo.nB2.style(fontWeight = FontWeight.Normal)
                )
            }
        }
        MainButton(
            text = stringResource(R.string.whats_new_ok),
            onClick = dismiss,
            modifier = Modifier.padding(top = 8.dp).testTag("whats_new_ok"),
        )
        KeepButton(
            text = stringResource(R.string.whats_new_all_releases),
            onClick = {
                dismiss()
                nav.navigateTo(ReleasesScreen)
            },
        )
    }
}
