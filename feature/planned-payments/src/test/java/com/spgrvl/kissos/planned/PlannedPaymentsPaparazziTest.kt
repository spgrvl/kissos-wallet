package com.spgrvl.kissos.planned

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.planned.edit.EditPlannedUiTest
import com.spgrvl.kissos.planned.list.PlannedPaymentsUiTest
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class PlannedPaymentsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `new payment`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        EditPlannedUiTest(isNew = true, dark = theme == PaparazziTheme.Dark)
    }

    @Test
    fun `no payments`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        PlannedPaymentsUiTest(isEmpty = true, dark = theme == PaparazziTheme.Dark)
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
