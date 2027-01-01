package com.spgrvl.kissos.importdata.csv

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.importdata.csvimport.flow.ImportProcessing
import com.spgrvl.kissos.importdata.csvimport.flow.ImportResultUI
import com.spgrvl.kissos.importdata.csvimport.flow.TwiceWarning
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.navigation.CSVScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.Banner
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle

@Composable
fun CSVScreen(screen: CSVScreen) {
    val viewModel: CSVViewModel = viewModel()
    val onboardingViewModel: OnboardingViewModel = viewModel()
    val nav = navigation()
    val kissosContext = kissosWalletCtx()
    LaunchedEffect(screen) {
        nav.onBackPressed[screen] = { viewModel.back() }
    }
    CSVPages(
        state = viewModel.uiState(),
        launchedFromOnboarding = screen.launchedFromOnboarding,
        onPickFile = { kissosContext.openFile { viewModel.onEvent(CSVEvent.FilePicked(it)) } },
        onFinish = {
            viewModel.onEvent(CSVEvent.Finish(onboardingViewModel.takeIf { screen.launchedFromOnboarding }))
        },
        onEvent = viewModel::onEvent,
    )
}

@Composable
internal fun CSVPages(
    state: CSVState,
    launchedFromOnboarding: Boolean,
    onPickFile: () -> Unit,
    onFinish: () -> Unit,
    onEvent: (CSVEvent) -> Unit,
) {
    when (state.step) {
        CSVStep.File -> FilePage(
            isUnreadable = state.isUnreadable,
            launchedFromOnboarding = launchedFromOnboarding,
            onPickFile = onPickFile,
        )
        CSVStep.Amount -> AmountPage(state, onEvent)
        CSVStep.Type -> TypePage(state, onEvent)
        CSVStep.Date -> DatePage(state, onEvent)
        CSVStep.Account -> AccountPage(state, onEvent)
        CSVStep.Optional -> OptionalPage(state, onEvent)
        CSVStep.Importing -> ImportProcessing(state.progressPercent)
        CSVStep.Result -> if (state.result != null) {
            ImportResultUI(
                result = state.result,
                launchedFromOnboarding = launchedFromOnboarding,
                onOtherFile = { onEvent(CSVEvent.OtherFile) },
                onFinish = onFinish,
            )
        }
    }
}

@Composable
private fun FilePage(isUnreadable: Boolean, launchedFromOnboarding: Boolean, onPickFile: () -> Unit) {
    val nav = navigation()
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("csv_file")) {
            PageTitle(stringResource(R.string.import_csv))
            PageText(stringResource(R.string.csv_pick_description))
            val banner = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
            if (isUnreadable) {
                Banner(
                    icon = R.drawable.ic_outline_clear_24,
                    title = stringResource(R.string.import_failed),
                    text = stringResource(R.string.csv_unreadable),
                    modifier = banner,
                    color = UI.colors.red,
                )
            }
            if (!launchedFromOnboarding) TwiceWarning(banner)
        }
        MainButton(
            text = stringResource(if (isUnreadable) R.string.import_other_file else R.string.import_pick_file),
            onClick = onPickFile,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("csv_pick_file"),
        )
    }
}
