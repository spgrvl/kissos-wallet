package com.spgrvl.kissos.settings

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class SettingsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `delete everything`() {
        snapshot(theme) {
            DeleteEverythingUiTest(dark = theme == PaparazziTheme.Dark)
        }
    }

    @Test
    fun appearance() {
        snapshot(theme) {
            AppearanceUiTest(dark = theme == PaparazziTheme.Dark)
        }
    }
}
