package com.spgrvl.kissos.wallet.ui.theme.modal

import io.kotest.matchers.shouldBe
import org.junit.Test

class TypedAmountTest {
    private val rates = mapOf("EUR" to 1.0, "JPY" to 166.67, "USD" to 1.1)

    @Test
    fun `yen become euro`() {
        TypedAmount(1000.0, "JPY").inCurrency("EUR", rates) shouldBe 6.0
    }

    @Test
    fun `yen have no decimals`() {
        TypedAmount(6.55, "EUR").inCurrency("JPY", rates) shouldBe 1092.0
    }

    @Test
    fun `neither of the two has to be the main currency`() {
        TypedAmount(1000.0, "JPY").inCurrency("USD", rates) shouldBe 6.6
    }

    @Test
    fun `its own currency leaves it as it was typed, even without a rate`() {
        TypedAmount(12.345, "GBP").inCurrency("GBP", rates) shouldBe 12.345
    }

    @Test
    fun `there's no amount without a rate`() {
        TypedAmount(10.0, "GBP").inCurrency("EUR", rates) shouldBe null
        TypedAmount(10.0, "EUR").inCurrency("GBP", rates) shouldBe null
    }
}
