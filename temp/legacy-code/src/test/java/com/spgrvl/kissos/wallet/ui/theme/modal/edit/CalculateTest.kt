package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import io.kotest.matchers.shouldBe
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale

class CalculateTest {
    private val phoneLocale = Locale.getDefault()

    @Before
    fun setUp() = Locale.setDefault(Locale.forLanguageTag("el-GR"))

    @After
    fun tearDown() = Locale.setDefault(phoneLocale)

    @Test
    fun `adds up what is typed`() {
        calculate("12,40+8,60") shouldBe 21.0
        calculate("1.200,50−0,50") shouldBe 1200.0
        calculate("(10+5)×2÷4") shouldBe 7.5
        calculate("-45+5") shouldBe -40.0
    }

    @Test
    fun `a single number is its own result`() {
        calculate("12,40") shouldBe 12.4
    }

    @Test
    fun `without a result there is nothing to use`() {
        calculate("") shouldBe null
        calculate("12,40+") shouldBe null
        calculate("(12") shouldBe null
        calculate("5÷0") shouldBe null
    }
}
