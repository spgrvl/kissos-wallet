package com.spgrvl.kissos.importdata.csvimport

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.importdata.csvimport.flow.ImportFrom
import com.spgrvl.kissos.importdata.csvimport.flow.ImportInstructions
import com.spgrvl.kissos.importdata.csvimport.flow.ImportProcessing
import com.spgrvl.kissos.importdata.csvimport.flow.ImportResultUI
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.navigation.CSVScreen
import com.spgrvl.kissos.navigation.ImportScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel

@OptIn(ExperimentalStdlibApi::class)
@Composable
fun ImportCSVScreen(screen: ImportScreen) {
    val viewModel: ImportViewModel = viewModel()
    val onboardingViewModel: OnboardingViewModel = viewModel()
    val nav = navigation()
    val context = LocalContext.current

    val importStep by viewModel.importStep.observeAsState(ImportStep.IMPORT_FROM)
    val importType by viewModel.importType.observeAsState()
    val importProgressPercent by viewModel.importProgressPercent.observeAsState(0)
    val importResult by viewModel.importResult.observeAsState()

    onScreenStart {
        viewModel.start(screen)
    }
    ImportPages(
        step = importStep,
        importType = importType,
        progressPercent = importProgressPercent,
        result = importResult,
        launchedFromOnboarding = screen.launchedFromOnboarding,
        actions = ImportActions(
            onChooseType = viewModel::setImportType,
            onPickFile = { viewModel.uploadFile(context) },
            onOtherFile = viewModel::pickAnother,
            onOpenCsv = {
                viewModel.reset()
                nav.navigateTo(CSVScreen(screen.launchedFromOnboarding))
            },
            onFinish = { viewModel.finish(screen = screen, onboardingViewModel = onboardingViewModel) },
        ),
    )
}

internal class ImportActions(
    val onChooseType: (ImportType) -> Unit = {},
    val onPickFile: () -> Unit = {},
    val onOtherFile: () -> Unit = {},
    val onOpenCsv: () -> Unit = {},
    val onFinish: () -> Unit = {},
)

@Suppress("LongParameterList")
@Composable
internal fun ImportPages(
    step: ImportStep,
    importType: ImportType?,
    progressPercent: Int,
    result: ImportResult?,
    launchedFromOnboarding: Boolean,
    actions: ImportActions,
) {
    when (step) {
        ImportStep.IMPORT_FROM -> ImportFrom(onOpenCsv = actions.onOpenCsv, onImportFrom = actions.onChooseType)
        ImportStep.INSTRUCTIONS -> ImportInstructions(
            importType = importType ?: ImportType.KISSOS,
            launchedFromOnboarding = launchedFromOnboarding,
            onPickFile = actions.onPickFile,
        )
        ImportStep.LOADING -> ImportProcessing(progressPercent)
        ImportStep.RESULT -> if (result != null) {
            ImportResultUI(
                result = result,
                launchedFromOnboarding = launchedFromOnboarding,
                onOtherFile = actions.onOtherFile,
                onFinish = actions.onFinish,
                onShowColumns = actions.onOpenCsv,
            )
        }
    }
}
