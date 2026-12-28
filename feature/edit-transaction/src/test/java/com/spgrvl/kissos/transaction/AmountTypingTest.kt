package com.spgrvl.kissos.transaction

import io.kotest.matchers.shouldBe
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.Locale

class AmountTypingTest {
    private val original = Locale.getDefault()

    @Before
    fun greek() = Locale.setDefault(Locale.forLanguageTag("el-GR"))

    @After
    fun restore() = Locale.setDefault(original)

    /** Types the keys one by one; "<" is backspace. */
    private fun type(keys: String, start: String = ""): String = keys.fold(start) { amount, key ->
        when (key) {
            ',' -> AmountTyping.decimalPoint(amount)
            '<' -> AmountTyping.backspace(amount, "EUR")
            else -> AmountTyping.digit(amount, key.toString(), "EUR")
        }
    }

    @Test
    fun `types an amount`() {
        type("23,15") shouldBe "23,15"
        AmountTyping.value("23,15") shouldBe 23.15
        type("1234567,5") shouldBe "1.234.567,5"
        AmountTyping.value("1.234.567,5") shouldBe 1_234_567.5
    }

    @Test
    fun `zeros and decimals`() {
        type("0") shouldBe "0"
        type("05") shouldBe "5"
        type(",5") shouldBe "0,5"
        type("3,,2") shouldBe "3,2"
        type("3,205") shouldBe "3,20"
    }

    @Test
    fun `backspace`() {
        type("23,15<<") shouldBe "23,"
        type("23,15<<<") shouldBe "23"
        type("1234<") shouldBe "123"
        type("12345<") shouldBe "1.234"
        type("5<") shouldBe ""
        type("<") shouldBe ""
    }

    @Test
    fun `an amount that's too big doesn't change`() {
        type("9999999999") shouldBe "999.999.999"
    }

    @Test
    fun `an amount in English`() {
        Locale.setDefault(Locale.US)
        AmountTyping.decimalPoint("1,234") shouldBe "1,234."
        AmountTyping.value("1,234.5") shouldBe 1_234.5
    }

    @Test
    fun `starts from the amount there is`() {
        AmountTyping.start(0.0, "EUR") shouldBe ""
        AmountTyping.start(23.5, "EUR") shouldBe "23,50"
        AmountTyping.start(2305.0, "EUR") shouldBe "2.305"
    }

    @Test
    fun `a calculated amount is one that can be typed`() {
        AmountTyping.value(AmountTyping.calculated(12.5 + 7.4, "EUR")) shouldBe 19.9
        AmountTyping.value(AmountTyping.calculated(10.0 / 3, "EUR")) shouldBe 3.33
        AmountTyping.calculated(5.0 - 8.0, "EUR") shouldBe ""
        AmountTyping.value(AmountTyping.calculated(1e12, "EUR")) shouldBe 999_999_999.0
    }
}
