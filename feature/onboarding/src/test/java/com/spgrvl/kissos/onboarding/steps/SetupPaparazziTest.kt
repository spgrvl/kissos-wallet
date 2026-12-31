package com.spgrvl.kissos.onboarding.steps

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.onboarding.AccountChoice
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.ui.theme.Green
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class SetupPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
    @param:TestParameter
    private val largestText: Boolean,
) : PaparazziScreenshotTest() {
    @Test
    fun terms() = snapshot {
        TermsPage(strings = LocalResources.current, onClose = {})
    }

    @Test
    fun currency() = snapshot {
        OnboardingSetCurrency(
            selected = KissosCurrency(code = "EUR", name = "Euro", isCrypto = false),
            onSelect = {},
            onRestoreBackup = {},
            onNext = {},
        )
    }

    @Test
    fun accounts() = snapshot {
        OnboardingAccounts(
            baseCurrency = "EUR",
            accounts = persistentListOf(
                account("Cash", "cash", balance = 60.0, selected = true),
                account("National Bank", "ic_bank_ethniki", selected = true),
                account("Eurobank", "ic_bank_eurobank", selected = false),
                account("Alpha Bank", "ic_bank_alpha", selected = false),
                account("Piraeus Bank", "ic_bank_piraeus", selected = false),
                account("Revolut", "revolut", selected = false),
            ),
            onToggle = {},
            onSetBalance = { _, _ -> },
            onAddAccount = {},
            onFinish = {},
        )
    }

    private fun account(name: String, icon: String, selected: Boolean, balance: Double = 0.0) =
        AccountChoice(CreateAccountData(name, "EUR", Green, icon, balance), selected = selected)

    private fun snapshot(content: @Composable BoxWithConstraintsScope.() -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) { content() }
            }
        }
    }
}
