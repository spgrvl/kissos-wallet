package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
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
    fun `the ones no longer in use are left out, unless selected`() {
        val codes = currencies.map { it.code }
        codes shouldContainAll listOf("JPY", "TRY", "ALL", "XAU", "BTC")
        listOf("GRD", "DEM", "AFA", "MXP", "XXX").filter { it in codes }.shouldBeEmpty()

        namedCurrencies(Locale.forLanguageTag("el"), selected = "GRD").map { it.code } shouldContain "GRD"
    }

    @Test
    fun `none is there twice`() {
        currencies.groupBy { it.code }.filterValues { it.size > 1 }.keys.shouldBeEmpty()
    }
}
