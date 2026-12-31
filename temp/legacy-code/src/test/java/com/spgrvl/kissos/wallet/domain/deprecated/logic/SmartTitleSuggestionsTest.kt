package com.spgrvl.kissos.wallet.domain.deprecated.logic

import io.kotest.matchers.shouldBe
import org.junit.Test

class SmartTitleSuggestionsTest {
    @Test
    fun `matches the start of any word, whatever its accents and capitals`() {
        "Μάρκετ Δοκιμής".startsAWordWith("μαρ") shouldBe true
        "Μάρκετ Δοκιμής".startsAWordWith("Δοκ") shouldBe true
        "Test Bakery".startsAWordWith("test b") shouldBe true
    }

    @Test
    fun `leaves out names that only have it inside a word`() {
        "Μάρκετ Δοκιμής".startsAWordWith("ρκετ") shouldBe false
        "Nikos".startsAWordWith("F") shouldBe false
    }

    @Test
    fun `everything matches before anything is typed`() {
        "Nikos".startsAWordWith("") shouldBe true
    }
}
