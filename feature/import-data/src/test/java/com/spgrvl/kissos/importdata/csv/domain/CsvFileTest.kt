package com.spgrvl.kissos.importdata.csv.domain

import io.kotest.matchers.shouldBe
import org.junit.Test

class CsvFileTest {
    @Test
    fun `finds what's between the columns`() {
        val expected = listOf(
            CSVRow(listOf("Date", "Amount", "Note")),
            CSVRow(listOf("28/12/2026", "24,60", "Μάρκετ, δοκιμή")),
        )
        parseCsv("Date;Amount;Note\n28/12/2026;24,60;Μάρκετ, δοκιμή\n") shouldBe expected
        parseCsv("Date\tAmount\tNote\n28/12/2026\t24,60\tΜάρκετ, δοκιμή\n") shouldBe expected
        parseCsv("Date,Amount,Note\n28/12/2026,\"24,60\",\"Μάρκετ, δοκιμή\"\n") shouldBe expected
        parseCsv("sep=;\nDate;Amount;Note\n28/12/2026;24,60;Μάρκετ, δοκιμή\n") shouldBe expected
    }

    @Test
    fun `skips empty lines`() {
        parseCsv("Date;Amount\n\n;\n28/12/2026;5\n").size shouldBe 2
    }

    @Test
    fun `reads what Excel saves`() {
        val text = "Ημερομηνία;Ποσό\n28/12/2026;24,60\n"
        val files = listOf(
            text.toByteArray(),
            "\uFEFF$text".toByteArray(),
            text.toByteArray(Charsets.UTF_16),
            byteArrayOf(-1, -2) + text.toByteArray(Charsets.UTF_16LE),
            text.toByteArray(Charsets.UTF_16LE),
            text.toByteArray(charset("windows-1253")),
        )
        files.map { bytes -> decodeCsv { String(bytes, it) } } shouldBe files.map { text }
    }

    @Test
    fun `finds the columns by their names`() {
        val rows = parseCsv(
            """
            Ημερομηνία;Ποσό;Λογαριασμός;Κατηγορία;Σημείωση
            28/12/2026;-24,60;Τράπεζα;Φαγητό;Μάρκετ Δοκιμής
            27/12/2026;1.100,00;Τράπεζα;Μισθός;
            """.trimIndent()
        )
        guessFields(rows.first().values, rows.drop(1)) shouldBe CsvFields(
            date = 0,
            amount = 1,
            account = 2,
            category = 3,
            description = 4,
        )
    }

    @Test
    fun `doesn't mix up the two sides of a transfer`() {
        val rows = parseCsv(
            """
            Date,Type,Account,Amount,Account Currency,To Account,To Amount,To Account Currency,Title
            12/28/2026,TRANSFER,Bank,100.00,EUR,Cash,120.00,USD,Trip
            """.trimIndent()
        )
        guessFields(rows.first().values, rows.drop(1)) shouldBe CsvFields(
            date = 0,
            dateOrder = DateOrder.MonthFirst,
            type = 1,
            typeFrom = TypeFrom.Column,
            account = 2,
            amount = 3,
            accountCurrency = 4,
            toAccount = 5,
            toAmount = 6,
            toAccountCurrency = 7,
            title = 8,
        )
    }

    @Test
    fun `amounts without a minus are taken for expenses`() {
        val rows = parseCsv("Date;Amount\n28/12/2026;24,60\n27/12/2026;3,20\n")
        guessFields(rows.first().values, rows.drop(1)).typeFrom shouldBe TypeFrom.AllExpenses
    }
}
