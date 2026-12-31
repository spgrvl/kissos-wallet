package com.spgrvl.kissos.releases

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class ReleasesScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun loaded(@TestParameter largestText: Boolean) = snapshot(largestText) {
        ReleasesUi(
            uiState = ReleasesState.Success(
                persistentListOf(release("2026-12-24", installed = true), release("2026-12-06", installed = false))
            ),
            onEvent = {},
        )
    }

    @Test
    fun error() = snapshot(largestText = false) {
        ReleasesUi(uiState = ReleasesState.Error(""), onEvent = {})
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

private fun release(day: String, installed: Boolean): ReleaseInfo = ReleaseInfo(
    releaseName = day.replace('-', '.'),
    releaseDate = day,
    releaseCommits = persistentListOf("Easier setup", "The same purchase isn't added twice any more"),
    installed = installed,
)
