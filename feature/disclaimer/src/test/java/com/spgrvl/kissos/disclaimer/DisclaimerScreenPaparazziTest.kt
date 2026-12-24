package com.spgrvl.kissos.disclaimer

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class DisclaimerScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {

    @Test
    fun accepted() {
        snapshot(theme) {
            DisclaimerScreenUi(
                viewState = DisclaimerViewState(accepted = true),
                onEvent = {}
            )
        }
    }

    @Test
    fun `not accepted`() {
        snapshot(theme) {
            DisclaimerScreenUi(
                viewState = DisclaimerViewState(accepted = false),
                onEvent = {}
            )
        }
    }
}
