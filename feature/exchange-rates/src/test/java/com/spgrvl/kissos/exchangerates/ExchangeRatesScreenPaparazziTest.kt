package com.spgrvl.kissos.exchangerates

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.exchangerates.data.RateUi
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class ExchangeRatesScreenPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun rates(@TestParameter largestText: Boolean) = snapshot(largestText) {
        BoxWithConstraints {
            RatesUi(state = rates, opened = null, onOpen = {}, onEvent = {})
        }
    }

    @Test
    fun `your own rate`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        BoxWithConstraints {
            RatesUi(state = rates, opened = "GBP", onOpen = {}, onEvent = {})
        }
    }

    @Test
    fun `automatic rate`() = snapshot(largestText = false) {
        BoxWithConstraints {
            RatesUi(state = rates, opened = "JPY", onOpen = {}, onEvent = {})
        }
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

private val rates = RatesState(
    baseCurrency = "EUR",
    rates = persistentListOf(
        RateUi(currency = "USD", value = 0.92, isManual = false, isUsed = true),
        RateUi(currency = "GBP", value = 1.2, isManual = true, isUsed = false),
        RateUi(currency = "CHF", value = 1.0638, isManual = false, isUsed = false),
        RateUi(currency = "JPY", value = 0.0061, isManual = false, isUsed = false),
        RateUi(currency = "ADA", value = 0.4312, isManual = false, isUsed = false),
    ),
)
