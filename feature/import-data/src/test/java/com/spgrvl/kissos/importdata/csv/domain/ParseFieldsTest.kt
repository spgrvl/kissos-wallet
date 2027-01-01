package com.spgrvl.kissos.importdata.csv.domain

import com.spgrvl.kissos.base.model.TransactionType
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class ParseFieldsTest {
    @Test
    fun `reads amounts however they're written`() {
        val amounts = mapOf(
            "24,60" to 24.6,
            "24.60" to 24.6,
            "-24,60 €" to 24.6,
            "−1.100,00" to 1_100.0,
            "1,100.00" to 1_100.0,
            "1 100,50" to 1_100.5,
            "1\u00A0100,50" to 1_100.5,
            "1'100.50" to 1_100.5,
            "1.100.000" to 1_100_000.0,
            "1.100" to 1_100.0,
            "0,125" to 0.125,
            "Rs.24" to 24.0,
            "$.50" to 0.5,
            "15" to 15.0,
        )
        amounts.mapValues { parseAmount(it.key) } shouldBe amounts
        parseAmount("Μάρκετ") shouldBe null
        parseAmount("") shouldBe null
    }

    @Test
    fun `the other amounts of the column say what a point is`() {
        decimalPoint(listOf("1.100", "24,60")) shouldBe ','
        decimalPoint(listOf("1.100", "2.300")) shouldBe null
        parseAmount("1,125", decimalPoint = decimalPoint(listOf("1,125", "2,50"))) shouldBe 1.125
        parseAmount("1.125", decimalPoint = decimalPoint(listOf("1.125", "2,50"))) shouldBe 1_125.0
    }

    @Test
    fun `corrects amounts without a decimal point`() {
        parseAmount("2460", multiplier = 0.01) shouldBe 24.6
    }

    @Test
    fun `finds what's an expense from the minus`() {
        listOf("-24,60", "−24,60", "€ -24,60", "24,60-", "(24,60)").map(::isNegative) shouldBe List(5) { true }
        listOf("24,60", "+24,60", "").map(::isNegative) shouldBe List(3) { false }
    }

    @Test
    fun `finds what a word means`() {
        guessType("Income") shouldBe TransactionType.INCOME
        guessType("Έξοδο") shouldBe TransactionType.EXPENSE
        guessType("ΧΡΕΩΣΗ") shouldBe TransactionType.EXPENSE
        guessType("Πίστωση") shouldBe TransactionType.INCOME
        guessType("Transfer-Out") shouldBe TransactionType.TRANSFER
        guessType("-5,00") shouldBe TransactionType.EXPENSE
        guessType("Άλλο") shouldBe null
    }

    @Test
    fun `what the user said comes first`() {
        val fields = CsvFields(
            type = 0,
            typeFrom = TypeFrom.Column,
            typeWords = mapOf("Άλλο" to TransactionType.INCOME),
        )
        CSVRow(listOf("Άλλο")).type(fields) shouldBe TransactionType.INCOME
        CSVRow(listOf("Έξοδο")).type(fields) shouldBe TransactionType.EXPENSE
    }

    @Test
    fun `reads dates in either order`() {
        val day = LocalDate.of(2026, 12, 3)
        parseDate("03/12/2026", DateOrder.DayFirst) shouldBe day.atStartOfDay()
        parseDate("12/03/2026", DateOrder.MonthFirst) shouldBe day.atStartOfDay()
        parseDate("3.12.26", DateOrder.DayFirst) shouldBe day.atStartOfDay()
        parseDate("3-12-2026 9:05", DateOrder.DayFirst) shouldBe day.atTime(9, 5)
        parseDate("12/3/2026, 9:05 PM", DateOrder.MonthFirst) shouldBe day.atTime(21, 5)
        parseDate("3/12/2026 9:05 μ.μ.", DateOrder.DayFirst) shouldBe day.atTime(21, 5)
        parseDate("28/12/2026", DateOrder.MonthFirst) shouldBe null
        parseDate("Μάρκετ", DateOrder.DayFirst) shouldBe null
    }

    @Test
    fun `the month is second when the year is first`() {
        val expected = LocalDate.of(2026, 12, 3).atTime(10, 15, 30)
        DateOrder.entries.forEach {
            parseDate("2026-12-03 10:15:30", it) shouldBe expected
            parseDate("2026-12-03T10:15:30.123Z", it) shouldBe expected
            parseDate("2026/12/03 10:15:30", it) shouldBe expected
        }
    }

    @Test
    fun `reads months by their names`() {
        val expected = LocalDate.of(2026, 12, 3).atStartOfDay()
        listOf("3 Dec 2026", "Dec 3, 2026", "2026 Dec 3", "3 December 2026", "03 Δεκ 2026").forEach {
            parseDate(it, DateOrder.DayFirst) shouldBe expected
        }
        parseDate("Dec 3, 2026 14:20", DateOrder.DayFirst) shouldBe expected.withHour(14).withMinute(20)
    }

    @Test
    fun `asks about the order only when it isn't clear`() {
        dateOrder(listOf("03/12/2026", "28/12/2026")) shouldBe DateOrder.DayFirst
        dateOrder(listOf("03/12/2026", "12/28/2026")) shouldBe DateOrder.MonthFirst
        dateOrder(listOf("03/12/2026", "04/12/2026")) shouldBe null
        unclearDate(listOf("12/12/2026", "03/12/2026")) shouldBe "03/12/2026"
        unclearDate(listOf("2026-12-03")) shouldBe null
    }
}
