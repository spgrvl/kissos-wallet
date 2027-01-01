package com.spgrvl.kissos.banknotifications

import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import io.kotest.matchers.shouldBe
import org.junit.Test

class NotificationSearchTest {
    private val payment =
        "1.032,70 € · Φούρνος Δοκιμής Magenta Pay · 24 Δεκ 2026, 11:06 1032.70 CRV*TEST BAKE".forSearch()

    @Test
    fun `finds the shop without accents, capitals or the final sigma`() {
        for (query in listOf("φουρνος", "ΦΟΥΡΝΟΣ", "Φούρνοσ", "δοκιμης φουρνος", "crv*test")) {
            matchesSearch(payment, query) shouldBe true
        }
    }

    @Test
    fun `finds the amount as people type it`() {
        for (query in listOf("1032,70", "1032.7", "1.032,70 €", "32,70€", "1032,")) {
            matchesSearch(payment, query) shouldBe true
        }
    }

    @Test
    fun `needs every word`() {
        matchesSearch(payment, "φουρνος revolut") shouldBe false
        matchesSearch(payment, "33,70") shouldBe false
    }

    @Test
    fun `everything matches an empty search`() {
        matchesSearch(payment, "") shouldBe true
        matchesSearch(payment, "  ") shouldBe true
    }
}
