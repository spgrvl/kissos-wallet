package com.spgrvl.kissos.loans

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.loans.loan.LoanScreenUiTest
import com.spgrvl.kissos.loans.loandetails.LoanDetailsUiTest
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanModalUiTest
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanRecordModalUiTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class LoanScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `snapshot loanScreen composable`() {
        snapshot(theme) {
            LoanScreenUiTest(theme == PaparazziTheme.Dark)
        }
    }

    @Test
    fun loan() {
        snapshot(theme) { LoanDetailsUiTest(theme == PaparazziTheme.Dark) }
    }

    @Test
    fun form() {
        snapshot(theme) { LoanModalUiTest(theme == PaparazziTheme.Dark) }
    }

    @Test
    fun `payment without an exchange rate`() {
        snapshot(theme) { LoanRecordModalUiTest(theme == PaparazziTheme.Dark, lacksRate = true) }
    }

    @Test
    fun payment() {
        snapshot(theme) { LoanRecordModalUiTest(theme == PaparazziTheme.Dark) }
    }
}
