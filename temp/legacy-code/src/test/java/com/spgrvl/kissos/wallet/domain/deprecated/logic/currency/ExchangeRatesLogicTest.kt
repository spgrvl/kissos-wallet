package com.spgrvl.kissos.wallet.domain.deprecated.logic.currency

import com.spgrvl.kissos.data.db.dao.read.ExchangeRatesDao
import com.spgrvl.kissos.data.db.entity.ExchangeRateEntity
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExchangeRatesLogicTest {
    private val dao = mockk<ExchangeRatesDao> {
        coEvery { findByBaseCurrencyAndCurrency(any(), any()) } returns null
        coEvery { findByBaseCurrencyAndCurrency("EUR", "GBP") } returns rate("GBP", 0.85)
        coEvery { findByBaseCurrencyAndCurrency("EUR", "USD") } returns rate("USD", 0.0)
    }
    private val logic = ExchangeRatesLogic(dao)

    @Test
    fun `a currency without a saved rate lacks it, in both directions`() = runTest {
        logic.lacksRate("EUR", "EUR", "JPY") shouldBe true
        logic.lacksRate("EUR", "JPY", "EUR") shouldBe true
        logic.lacksRate("EUR", "GBP", "JPY") shouldBe true
    }

    @Test
    fun `a rate of zero counts as missing`() = runTest {
        logic.lacksRate("EUR", "EUR", "USD") shouldBe true
    }

    @Test
    fun `a saved rate, or no change of currency, is enough`() = runTest {
        logic.lacksRate("EUR", "EUR", "GBP") shouldBe false
        logic.lacksRate("EUR", "JPY", "JPY") shouldBe false
    }

    private fun rate(currency: String, rate: Double) =
        ExchangeRateEntity(baseCurrency = "EUR", currency = currency, rate = rate)
}
