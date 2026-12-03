package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.data.model.TransactionId
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

class ReceiptDuplicatesTest {
    private val zone = ZoneId.of("Europe/Athens")

    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun expense(time: String, fromBank: Boolean = false) =
        SimilarExpense(TransactionId(UUID.randomUUID()), at(time), fromBank)

    @Test
    fun `a receipt with only a date matches a card payment later that day`() {
        // given: the receipt is put at noon, the card payment was at 20:28
        val payment = expense("2026-12-02T20:28", fromBank = true)

        // then
        likelySameExpense(listOf(payment), at("2026-12-02T12:00"), zone) shouldBe payment
    }

    @Test
    fun `an expense on another day doesn't match`() {
        likelySameExpense(listOf(expense("2026-12-01T20:28")), at("2026-12-02T12:00"), zone) shouldBe null
    }

    @Test
    fun `a payment just after midnight matches a receipt from late the evening before`() {
        val payment = expense("2026-12-03T00:20", fromBank = true)

        likelySameExpense(listOf(payment), at("2026-12-02T23:50"), zone) shouldBe payment
    }

    @Test
    fun `prefers an expense from a bank notification, then the closest one`() {
        val manualCloser = expense("2026-12-02T12:05")
        val bankFurther = expense("2026-12-02T18:00", fromBank = true)
        val bankCloser = expense("2026-12-02T13:00", fromBank = true)

        likelySameExpense(listOf(manualCloser, bankFurther, bankCloser), at("2026-12-02T12:00"), zone) shouldBe
            bankCloser
    }

    @Test
    fun `any expense matches when none came from a bank notification`() {
        val manual = expense("2026-12-02T09:00")

        likelySameExpense(listOf(manual), at("2026-12-02T12:00"), zone) shouldBe manual
    }

    @Test
    fun `the search covers the whole day and a few hours around the receipt`() {
        val window = receiptSearchWindow(at("2026-12-02T23:50"), zone)

        window.start shouldBe at("2026-12-02T00:00")
        window.endInclusive shouldBe at("2026-12-03T02:50")
    }
}
