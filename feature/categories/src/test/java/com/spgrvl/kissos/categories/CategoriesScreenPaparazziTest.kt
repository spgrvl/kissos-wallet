package com.spgrvl.kissos.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class CategoriesScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    private val dark = theme == PaparazziTheme.Dark

    @Test
    fun categories(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CategoriesScreenUiTest(dark = dark, compact = false, searchBar = false)
    }

    @Test
    fun `compact with search bar`() = snapshot(largestText = false) {
        CategoriesScreenUiTest(dark = dark, compact = true, searchBar = true)
    }

    @Test
    fun `edit category`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        NewCategoryUiTest(dark = dark)
    }

    private fun snapshot(largestText: Boolean, content: @Composable () -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
                content = content,
            )
        }
    }
}
