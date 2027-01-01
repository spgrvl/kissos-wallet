package com.spgrvl.kissos.budgets

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class LimitsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    private val dark = theme == PaparazziTheme.Dark

    @Test
    fun limits() {
        snapshot(theme) { LimitsUiTest(dark = dark, empty = false) }
    }

    @Test
    fun `no limits`() {
        snapshot(theme) { LimitsUiTest(dark = dark, empty = true) }
    }

    @Test
    fun form() {
        snapshot(theme) { LimitFormUiTest(dark = dark) }
    }
}
