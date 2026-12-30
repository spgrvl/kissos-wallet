package com.spgrvl.kissos.attributions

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
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class AttributionsScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun credits() = snapshot(largestText = false) {
        AttributionsUi(AttributionsState(AttributionsProvider().provideAttributions()))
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
