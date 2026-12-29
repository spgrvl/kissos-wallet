package com.spgrvl.kissos.transaction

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
class NewTransactionPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `new expense`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        NewTransactionUiTest(dark = theme == PaparazziTheme.Dark)
    }

    @Test
    fun details(@TestParameter preview: DetailsPreview, @TestParameter largestText: Boolean) = snapshot(largestText) {
        TransactionDetailsUiTest(preview = preview, dark = theme == PaparazziTheme.Dark)
    }

    @Test
    fun question(@TestParameter preview: QuestionPreview, @TestParameter largestText: Boolean) =
        snapshot(largestText) {
            ReceiptQuestionUiTest(preview = preview, dark = theme == PaparazziTheme.Dark)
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
