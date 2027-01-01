package com.spgrvl.kissos.disclaimer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.TermsList

@Composable
fun DisclaimerScreenImpl() {
    val viewModel: DisclaimerViewModel = viewModel()
    DisclaimerScreenUi(viewState = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
internal fun DisclaimerScreenUi(
    viewState: DisclaimerViewState,
    onEvent: (DisclaimerViewEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        if (viewState.accepted) {
            KissosToolbar(onBack = { onEvent(DisclaimerViewEvent.OnBackClick) }, paddingBottom = 8.dp)
        } else {
            Spacer(Modifier.height(16.dp))
        }
        TermsList(strings = LocalResources.current, modifier = Modifier.weight(1f))
        if (!viewState.accepted) {
            MainButton(
                text = stringResource(R.string.agreement_accept),
                onClick = { onEvent(DisclaimerViewEvent.OnAgreeClick) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("accept_terms"),
            )
        }
    }
}
