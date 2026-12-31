package com.spgrvl.kissos.importdata.csv.domain

import com.opencsv.CSVParserBuilder
import com.opencsv.CSVReaderBuilder
import java.io.StringReader
import java.nio.charset.Charset

private val Separators = listOf(',', ';', '\t', '|')
private const val RowsCompared = 30
private const val ByteOrderMark = '\uFEFF'
private const val SwappedByteOrderMark = '\uFFFE'
private const val Unreadable = '\uFFFD'
private const val GreekWindows = "windows-1253"

/** The file's text. Excel saves it in more than one encoding, and doesn't say which. */
internal fun decodeCsv(read: (Charset) -> String?): String? {
    val utf8 = read(Charsets.UTF_8) ?: return null
    val text = if (Unreadable !in utf8 && Char.MIN_VALUE !in utf8) {
        utf8
    } else {
        listOf(Charsets.UTF_16, Charsets.UTF_16LE).takeIf { utf8.looksLikeUtf16() }.orEmpty()
            .firstNotNullOfOrNull { charset -> read(charset)?.takeIf { it.isText() } }
            ?: read(charset(GreekWindows))
    }
    return text?.trimStart(ByteOrderMark)
}

/** Read as UTF-8, its line ends still have an empty half. */
private fun String.looksLikeUtf16(): Boolean = Char.MIN_VALUE in this

private fun String.isText(): Boolean =
    Unreadable !in this && Char.MIN_VALUE !in this && SwappedByteOrderMark !in this && lines().size > 1

/** The rows of a file, whatever is between its columns. The first one has their names. */
internal fun parseCsv(text: String): List<CSVRow> {
    val firstLine = text.lineSequence().firstOrNull().orEmpty().trim()
    // Excel can write what's between the columns in the first line
    val said = firstLine.takeIf { it.startsWith("sep=", ignoreCase = true) }?.substringAfter('=')?.firstOrNull()
    if (said != null) return parseCsv(text.substringAfter('\n'), said)
    return Separators.map { parseCsv(text, it) }.maxBy(::likeness)
}

/** How much the rows look like a table: more columns, and the same in most rows. */
private fun likeness(rows: List<CSVRow>): Int {
    val columns = rows.firstOrNull()?.values?.size ?: 0
    if (columns < 2) return 0
    return columns * rows.take(RowsCompared).count { it.values.size == columns }
}

private fun parseCsv(text: String, separator: Char): List<CSVRow> = runCatching {
    CSVReaderBuilder(StringReader(text))
        .withCSVParser(CSVParserBuilder().withSeparator(separator).build())
        .build()
        .use { it.readAll() }
}.getOrDefault(emptyList())
    .map { row -> CSVRow(row.map { it.orEmpty().trim() }) }
    .filter { row -> row.values.any { it.isNotEmpty() } }
