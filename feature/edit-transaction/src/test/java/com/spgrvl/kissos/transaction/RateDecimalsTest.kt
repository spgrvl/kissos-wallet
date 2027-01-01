package com.spgrvl.kissos.transaction

import io.kotest.matchers.shouldBe
import org.junit.Test

class RateDecimalsTest {
    @Test
    fun `usual rates keep two decimals`() {
        rateDecimals(0.84, "GBP") shouldBe 2
        rateDecimals(161.3, "JPY") shouldBe 2
        rateDecimals(0.0, "GBP") shouldBe 2
    }

    @Test
    fun `small rates show their first three digits`() {
        rateDecimals(0.0062, "EUR") shouldBe 5
        rateDecimals(0.05, "EUR") shouldBe 4
    }

    @Test
    fun `tiny rates stop at twelve decimals`() {
        rateDecimals(1e-15, "EUR") shouldBe 12
    }
}
