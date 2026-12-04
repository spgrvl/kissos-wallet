package com.spgrvl.kissos.data.receipt

import com.spgrvl.kissos.data.testResource
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SbzPageTest {
    private val html = testResource("sbz/electronics.html").readText()

    @Test
    fun `parses an SBZ document`() {
        // when
        val lookup = SbzPage.parse(html)

        // then
        lookup shouldBe AadeLookup.Found(
            AadeReceipt(
                registerId = "ΑΠ",
                receiptNumber = 10099,
                mark = 400000000000099,
                total = money("30.10"),
                cardAmount = null,
                issuedAt = LocalDateTime.parse("2026-11-14T18:05"),
                issuedOn = LocalDate.parse("2026-11-14"),
                merchantAfm = "999000099",
                merchantName = "ΔΟΚΙΜΑΣΤΙΚΟ ΗΛΕΚΤΡΟΝΙΚΟ ΚΑΤΑΣΤΗΜΑ",
                address = null,
                documentType = "ΑΠΟΔΕΙΞΗ ΛΙΑΝΙΚΗΣ ΠΩΛ.",
                netByVatCategory = mapOf('Γ' to money("20.00"), 'Α' to money("5.00")),
                vatByVatCategory = mapOf('Γ' to money("4.80"), 'Α' to money("0.30")),
            )
        )
    }

    @Test
    fun `the customer's details aren't the issuer's`() {
        // given: a customer with an ΑΦΜ of their own
        val withCustomerAfm = html.replace(
            "<td>ΑΦΜ / ΔΟΥ:</td><td></td>",
            "<td>ΑΦΜ / ΔΟΥ:</td><td>999000110 / ΔΟΥ</td>",
        )

        // when
        val receipt = SbzPage.parse(withCustomerAfm).shouldBeInstanceOf<AadeLookup.Found>().receipt

        // then
        receipt.merchantAfm shouldBe "999000099"
    }

    @Test
    fun `an error page is unrecognized`() {
        // when
        val lookup = SbzPage.parse("<html><body>Το έγγραφο δεν βρέθηκε</body></html>")

        // then
        lookup.shouldBeInstanceOf<AadeLookup.Unrecognized>().reason shouldContain "AFM"
    }
}
