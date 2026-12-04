package com.spgrvl.kissos.data.receipt

import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Parses an SBZ document page (api.sbz.gr). Its text, one line per HTML text node, reads e.g.:
 *
 * ```
 * ΔΟΚΙΜΑΣΤΙΚΟ ΗΛΕΚΤΡΟΝΙΚΟ ΚΑΤΑΣΤΗΜΑ   (the issuer's name, then their ΑΦΜ)
 * ΑΦΜ: 999000099
 * GR
 * ΣΤΟΙΧΕΙΑ ΠΑΡΑΣΤΑΤΙΚΟΥ
 * ΑΠΟΔΕΙΞΗ ΛΙΑΝΙΚΗΣ ΠΩΛ.
 * Σειρά:
 * ΑΠ
 * Αριθμός:
 * 10099
 * Ημερομηνία / Ώρα:
 * 14/11/2026 18:05
 * ΣΤΟΙΧΕΙΑ ΠΕΛΑΤΗ                     (the customer's details, with "ΑΦΜ / ΔΟΥ:")
 * …
 * ΑΝΑΛΥΣΗ ΦΠΑ
 * Καθαρή Αξία
 * ΦΠΑ %
 * Αξία ΦΠΑ
 * Σύνολο
 * 20,00                               (net, rate, VAT and total of each rate)
 * 24%
 * 4,80
 * 24,80
 * Ανάλυση Συνόλου
 * …
 * Τελική Αξία
 * 24,80
 * Μ.Αρ.Κ.: 400000000000099
 * ```
 */
object SbzPage {
    private val AFM = Regex("^ΑΦΜ:\\s*(\\d{9})$")
    private val MARK = Regex("^Μ\\.Αρ\\.Κ\\.:\\s*(\\d+)$")
    private val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private const val VAT_ROW = 4

    fun parse(html: String): AadeLookup = parse(SimplyCloudPage.lines(html))

    fun parse(lines: List<String>): AadeLookup {
        fun after(label: String) = lines.indexOf(label).takeIf { it >= 0 }?.let { lines.getOrNull(it + 1) }

        val afmAt = lines.indexOfFirst(AFM::matches)
        val afm = lines.getOrNull(afmAt)?.let { AFM.find(it)?.groupValues?.get(1) }
        val total = after("Τελική Αξία")?.let(AadePage::money)
        val issuedAt = after("Ημερομηνία / Ώρα:")?.let(::dateTime)
        if (afm == null || total == null || issuedAt == null) {
            val missing = listOfNotNull(
                "AFM".takeIf { afm == null },
                "total".takeIf { total == null },
                "date".takeIf { issuedAt == null },
            )
            return AadeLookup.Unrecognized("SBZ page missing: ${missing.joinToString()}")
        }
        val vat = vatByCategory(lines)
        return AadeLookup.Found(
            AadeReceipt(
                registerId = after("Σειρά:"),
                receiptNumber = after("Αριθμός:")?.toLongOrNull(),
                mark = lines.firstNotNullOfOrNull { MARK.find(it)?.groupValues?.get(1)?.toLongOrNull() },
                total = total,
                cardAmount = null,
                issuedAt = issuedAt,
                issuedOn = issuedAt.toLocalDate(),
                merchantAfm = afm,
                merchantName = lines.getOrNull(afmAt - 1),
                address = null,
                documentType = after("ΣΤΟΙΧΕΙΑ ΠΑΡΑΣΤΑΤΙΚΟΥ"),
                netByVatCategory = vat.mapValues { it.value.first },
                vatByVatCategory = vat.mapValues { it.value.second },
            )
        )
    }

    /** The VAT analysis is the net amount, rate, VAT and total of each rate in turn. */
    private fun vatByCategory(lines: List<String>): Map<Char, Pair<BigDecimal, BigDecimal>> {
        val section = lines.dropWhile { it != "ΑΝΑΛΥΣΗ ΦΠΑ" }.drop(1)
            .dropWhile { it != "Σύνολο" }.drop(1)
            .takeWhile { it != "Ανάλυση Συνόλου" }
        return section.chunked(VAT_ROW).mapNotNull { row ->
            if (row.size < VAT_ROW) return@mapNotNull null
            val net = AadePage.money(row[0]) ?: return@mapNotNull null
            val rate = AadePage.money(row[1])?.toInt() ?: return@mapNotNull null
            val category = AadePage.VAT_CATEGORY_BY_RATE[rate] ?: return@mapNotNull null
            val vat = AadePage.money(row[2]) ?: return@mapNotNull null
            category to (net to vat)
        }.groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.sumOf { it.first } to amounts.sumOf { it.second } }
    }

    private fun dateTime(value: String): LocalDateTime? = try {
        LocalDateTime.parse(value, DATE_TIME_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }
}
