package com.spgrvl.kissos.search

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class SearchPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `before typing`() {
        snapshot(theme) { SearchUiTest(isDark = theme == PaparazziTheme.Dark, query = "") }
    }

    @Test
    fun found() {
        snapshot(theme) { SearchUiTest(isDark = theme == PaparazziTheme.Dark, query = "market") }
    }

    @Test
    fun `nothing found`() {
        snapshot(theme) { SearchUiTest(isDark = theme == PaparazziTheme.Dark, query = "marktet") }
    }
}