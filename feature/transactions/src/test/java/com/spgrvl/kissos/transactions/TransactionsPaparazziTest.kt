package com.spgrvl.kissos.transactions

import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class TransactionsPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun account() {
        snapshot(theme) {
            AccountDetailsUiTest(dark = theme == PaparazziTheme.Dark)
        }
    }

    @Test
    fun category() {
        snapshot(theme) {
            CategoryDetailsUiTest(dark = theme == PaparazziTheme.Dark)
        }
    }

    @Test
    fun `snapshot Transactions Screen`() {
        snapshot(theme) {
            TransactionsUiTest(theme == PaparazziTheme.Dark)
        }
    }
}