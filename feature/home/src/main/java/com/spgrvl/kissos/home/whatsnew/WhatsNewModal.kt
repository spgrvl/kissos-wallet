package com.spgrvl.kissos.home.whatsnew

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
import com.spgrvl.kissos.wallet.ui.theme.modal.KissosModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ModalPositiveButton
import com.spgrvl.kissos.wallet.ui.theme.modal.ModalTitle
import java.util.UUID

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
    KissosModal(
        id = remember { UUID.randomUUID() },
        visible = notes.isNotEmpty(),
        dismiss = dismiss,
        PrimaryAction = {
            ModalPositiveButton(
                text = stringResource(R.string.whats_new_ok),
                iconStart = R.drawable.ic_check,
                onClick = dismiss,
            )
        }
    ) {
        Spacer(Modifier.height(32.dp))
        ModalTitle(text = stringResource(R.string.whats_new_title))
        notes.forEach { text ->
            Spacer(Modifier.height(16.dp))
            Text(
                modifier = Modifier.padding(horizontal = 32.dp),
                text = text,
                style = UI.typo.nB2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Normal)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .clickable {
                    dismiss()
                    nav.navigateTo(ReleasesScreen)
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            text = stringResource(R.string.whats_new_all_releases),
            style = UI.typo.b2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(24.dp))
    }
}
