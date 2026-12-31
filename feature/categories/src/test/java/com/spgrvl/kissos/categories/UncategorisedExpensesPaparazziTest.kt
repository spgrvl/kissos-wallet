package com.spgrvl.kissos.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.categories.uncategorised.PickCategoryUiTest
import com.spgrvl.kissos.categories.uncategorised.UncategorisedUiTest
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class UncategorisedExpensesPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    private val dark = theme == PaparazziTheme.Dark

    @Test
    fun `by shop`() {
        snapshot(theme) { UncategorisedUiTest(dark = dark) }
    }

    @Test
    fun `picking a category`(@TestParameter oneByOne: Boolean) {
        snapshot(theme) { PickCategoryUiTest(dark = dark, oneByOne = oneByOne) }
    }

    @Test
    fun `by shop, largest text`() {
        snapshot(theme) { LargestText { UncategorisedUiTest(dark = dark) } }
    }

    @Test
    fun `picking a category, largest text`(@TestParameter oneByOne: Boolean) {
        snapshot(theme) { LargestText { PickCategoryUiTest(dark = dark, oneByOne = oneByOne) } }
    }

    @Composable
    private fun LargestText(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f),
            content = content,
        )
    }
}
