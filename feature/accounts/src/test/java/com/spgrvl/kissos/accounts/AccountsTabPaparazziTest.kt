package com.spgrvl.kissos.accounts

import androidx.compose.ui.graphics.toArgb
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AccountModalUiTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class AccountsTabPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun accounts() {
        snapshot(theme) { AccountsUiTest(dark = theme == PaparazziTheme.Dark, compact = false) }
    }

    @Test
    fun `compact accounts`() {
        snapshot(theme) { AccountsUiTest(dark = theme == PaparazziTheme.Dark, compact = true) }
    }

    @Test
    fun `new account`() {
        snapshot(theme) { AccountModalUiTest(dark = theme == PaparazziTheme.Dark, account = null) }
    }

    @Test
    fun `changing an account`() {
        snapshot(theme) {
            AccountModalUiTest(
                dark = theme == PaparazziTheme.Dark,
                account = Account(name = "Bank", color = Kissos.toArgb(), icon = "bank", currency = "EUR"),
            )
        }
    }
}