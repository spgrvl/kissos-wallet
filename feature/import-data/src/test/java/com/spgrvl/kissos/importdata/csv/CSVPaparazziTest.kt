package com.spgrvl.kissos.importdata.csv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import com.spgrvl.kissos.importdata.csv.domain.TypeFrom
import com.spgrvl.kissos.importdata.csv.domain.guessFields
import com.spgrvl.kissos.importdata.csv.domain.parseCsv
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class CSVPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `pick a file`() = snapshot(largestText = false) {
        CSVPage(CSVStep.File, CsvFields())
    }

    @Test
    fun amount(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CSVPage(CSVStep.Amount, fields)
    }

    @Test
    fun minus() = snapshot(largestText = false) {
        CSVPage(CSVStep.Type, fields)
    }

    @Test
    fun words() = snapshot(largestText = false) {
        CSVPage(CSVStep.Type, fields.copy(typeFrom = TypeFrom.Column, type = 3))
    }

    @Test
    fun date(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CSVPage(CSVStep.Date, fields)
    }

    @Test
    fun account() = snapshot(largestText = false) {
        CSVPage(CSVStep.Account, fields)
    }

    @Test
    fun optional(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CSVPage(CSVStep.Optional, fields)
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

private val file = parseCsv(
    """
    Date;Amount;Account;Kind;Category;Note
    03/12/2026;-24,60;Τράπεζα;Έξοδο;Food;Μάρκετ Δοκιμής
    04/12/2026;-3,20;Μετρητά;Αγορά;Food;Καφέ Δοκιμή
    05/12/2026;1.100,00;Τράπεζα;Έσοδο;Salary;Μισθός
    """.trimIndent()
)

private val fields = guessFields(file.first().values, file.drop(1)).copy(typeFrom = TypeFrom.Sign)

@Composable
private fun CSVPage(step: CSVStep, fields: CsvFields) {
    val rows = file.drop(1)
    CSVPages(
        state = csvState(step, rows, fields).copy(columns = csvColumns(file.first().values, rows)),
        launchedFromOnboarding = false,
        onPickFile = {},
        onFinish = {},
        onEvent = {},
    )
}
