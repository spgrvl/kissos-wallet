package com.spgrvl.kissos.importdata.csvimport

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class ImportPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `where from`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        ImportPages(
            step = ImportStep.IMPORT_FROM,
            importType = ImportType.KISSOS,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `two steps`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        ImportPages(
            step = ImportStep.INSTRUCTIONS,
            importType = ImportType.MONEFY,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `more steps`() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.INSTRUCTIONS,
            importType = ImportType.SPENDEE,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `converting a file`() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.INSTRUCTIONS,
            importType = ImportType.MONEY_MANAGER,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun backup() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.INSTRUCTIONS,
            importType = ImportType.KISSOS,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun waiting() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.LOADING,
            importType = ImportType.MONEFY,
            progressPercent = 64,
            result = null,
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `all of it`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        ImportPages(
            step = ImportStep.RESULT,
            importType = ImportType.KISSOS,
            progressPercent = 64,
            result = ImportResult(
                rowsFound = 1_248,
                transactionsImported = 1_248,
                accountsImported = 4,
                categoriesImported = 17,
                failedRows = persistentListOf(),
                bankAppsRestored = 1,
            ),
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `most of it`() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.RESULT,
            importType = ImportType.MONEFY,
            progressPercent = 64,
            result = ImportResult(
                rowsFound = 1_260,
                transactionsImported = 1_248,
                accountsImported = 4,
                categoriesImported = 17,
                failedRows = persistentListOf(),
                bankAppsRestored = 0,
            ),
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    @Test
    fun `none of it`() = snapshot(largestText = false) {
        ImportPages(
            step = ImportStep.RESULT,
            importType = ImportType.MONEFY,
            progressPercent = 64,
            result = ImportResult(
                rowsFound = 10,
                transactionsImported = 0,
                accountsImported = 0,
                categoriesImported = 0,
                failedRows = persistentListOf(),
                bankAppsRestored = 0,
            ),
            launchedFromOnboarding = false,
            actions = ImportActions(),
        )
    }

    private fun snapshot(largestText: Boolean, content: @Composable () -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) {
                    content()
                }
            }
        }
    }
}
