package com.spgrvl.kissos.piechart

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.piechart.compare.CompareMonthsUiTest
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class StatisticsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    private val dark = theme == PaparazziTheme.Dark

    @Test
    fun statistics() {
        snapshot(theme) { StatisticsUiTest(dark = dark, empty = false) }
    }

    @Test
    fun `nothing spent`() {
        snapshot(theme) { StatisticsUiTest(dark = dark, empty = true) }
    }

    @Test
    fun compare() {
        snapshot(theme) { CompareMonthsUiTest(dark = dark) }
    }
}
