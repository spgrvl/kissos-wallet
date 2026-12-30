package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.Locale

class CurrencyPageTest {
    private val currencies = namedCurrencies(Locale.forLanguageTag("el"))

    @Test
    fun `the common ones are first`() {
        currencies.take(CommonCurrencies.size).map { it.code } shouldBe CommonCurrencies
    }

    @Test
    fun `none is there twice`() {
        currencies.groupBy { it.code }.filterValues { it.size > 1 }.keys.shouldBeEmpty()
    }
}
