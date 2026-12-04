package com.spgrvl.kissos.data.receipt

import com.spgrvl.kissos.data.testResource
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PrimerDocumentTest {
    private val json = testResource("primer/shop.json").readText()

    @Test
    fun `parses a Primer document`() {
        // when
        val lookup = PrimerDocument.parse(json)

        // then
        lookup shouldBe AadeLookup.Found(
            AadeReceipt(
                registerId = "Α",
                receiptNumber = 1044,
                mark = 400000000000044,
                total = money("20.70"),
                cardAmount = money("20.70"),
                issuedAt = LocalDateTime.parse("2026-11-14T13:38"),
                issuedOn = LocalDate.parse("2026-11-14"),
                merchantAfm = "999000044",
                merchantName = "ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΙΚΕ",
                address = "ΟΔΟΣ ΔΟΚΙΜΗΣ 4 ΑΘΗΝΑ",
                documentType = "ΑΛΠ (Απόδειξη Λιανικής Πώλησης)",
                netByVatCategory = mapOf('Γ' to money("12.42"), 'Α' to money("5.00")),
                vatByVatCategory = mapOf('Γ' to money("2.98"), 'Α' to money("0.30")),
            )
        )
    }

    @Test
    fun `an issuer without a legal name goes by their trading name`() {
        // given
        val unnamed = json.replace("\"name\": \"ΔΟΚΙΜΑΣΤΙΚΟ  ΚΑΤΑΣΤΗΜΑ ΙΚΕ\",", "")
            .replace("\"companyName\": \"ΔΟΚΙΜΑΣΤΙΚΟ  ΚΑΤΑΣΤΗΜΑ ΙΚΕ\",", "")

        // when
        val receipt = PrimerDocument.parse(unnamed).shouldBeInstanceOf<AadeLookup.Found>().receipt

        // then
        receipt.merchantName shouldBe "Δοκιμή"
    }

    @Test
    fun `a document without a series or time still counts`() {
        // given
        val bare = json.replace("\"series\": \"Α\"", "\"series\": \"\"").replace("\"time\": \"13:38\",", "")

        // when
        val receipt = PrimerDocument.parse(bare).shouldBeInstanceOf<AadeLookup.Found>().receipt

        // then
        receipt.registerId shouldBe null
        receipt.issuedAt shouldBe null
        receipt.issuedOn shouldBe LocalDate.parse("2026-11-14")
    }

    @Test
    fun `asks for the document by its id`() {
        PrimerDocument.request("0123456789ABCDEF") shouldBe """{"identifier":"0123456789ABCDEF"}"""
    }

    @Test
    fun `a document Primer doesn't have is unrecognized`() {
        // when
        val lookup = PrimerDocument.parse("""{"status": "404", "message": "Not found", "data": null}""")

        // then
        lookup.shouldBeInstanceOf<AadeLookup.Unrecognized>().reason shouldContain "Not found"
    }

    @Test
    fun `an answer that isn't JSON is unrecognized`() {
        PrimerDocument.parse("<!DOCTYPE html><html></html>").shouldBeInstanceOf<AadeLookup.Unrecognized>()
    }
}
