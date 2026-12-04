package com.spgrvl.kissos.data.receipt

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Parses a document as Primer's API ([ReceiptCode.PRIMER_API]) returns it. It uses myDATA's field names:
 *
 * ```
 * {"status": "200", "message": "OK", "data": {
 *   "mark": 400000000000044,
 *   "issuer": {"vatNumber": "999000044", "name": "ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΙΚΕ", "companyAddress": "ΟΔΟΣ ΔΟΚΙΜΗΣ 4",
 *     "city": "ΑΘΗΝΑ", "companySmallName": "Δοκιμή", …},
 *   "invoiceHeader": {"issueDate": "14/11/2026", "time": "13:38", "series": "Α", "aa": "1044",
 *     "invoiceType": "11.1", …},
 *   "invoiceDetails": [{"netValue": 10.0, "vatCategory": 1, "vatAmount": 2.4, …}],
 *   "paymentMethods": [{"type": 7, "amount": 12.4}],
 *   "invoiceSummary": {"totalGrossValue": 12.4, …}}}
 * ```
 */
object PrimerDocument {
    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")
    private val SPACES = Regex("\\s+")

    /** What Primer's API is asked for the document [id]. */
    fun request(id: String): String = buildJsonObject { put("identifier", id) }.toString()

    fun parse(json: String): AadeLookup {
        val root = try {
            Json.parseToJsonElement(json) as? JsonObject
        } catch (e: SerializationException) {
            null
        }
        val document = root?.get("data") as? JsonObject
            ?: return AadeLookup.Unrecognized("Primer has no document: ${root?.string("message")}")
        return found(document)
    }

    private fun found(document: JsonObject): AadeLookup {
        val issuer = document.obj("issuer")
        val header = document.obj("invoiceHeader")
        val afm = issuer?.string("vatNumber")
        val total = document.obj("invoiceSummary")?.money("totalGrossValue")
        val issuedOn = header?.string("issueDate")?.let(::date)
        if (afm == null || total == null || issuedOn == null) {
            val missing = listOfNotNull(
                "AFM".takeIf { afm == null },
                "total".takeIf { total == null },
                "date".takeIf { issuedOn == null },
            )
            return AadeLookup.Unrecognized("Primer document missing: ${missing.joinToString()}")
        }
        val lines = document.objects("invoiceDetails")
            .mapNotNull { line -> MyDataXml.VAT_CATEGORY_BY_CODE[line.string("vatCategory")]?.let { it to line } }
        val payments = document.objects("paymentMethods")
        return AadeLookup.Found(
            AadeReceipt(
                registerId = header?.string("series"),
                receiptNumber = header?.string("aa")?.toLongOrNull(),
                mark = document.string("mark")?.toLongOrNull(),
                total = total,
                cardAmount = payments.takeIf { it.isNotEmpty() }
                    ?.filter { it.string("type") == MyDataXml.PAYMENT_BY_CARD }
                    ?.sumOf { it.money("amount") ?: BigDecimal.ZERO },
                issuedAt = header?.string("time")?.let(::time)?.let { LocalDateTime.of(issuedOn, it) },
                issuedOn = issuedOn,
                merchantAfm = afm,
                merchantName = issuer?.let {
                    it.string("name") ?: it.string("companyName") ?: it.string("companySmallName")
                },
                address = listOfNotNull(issuer?.string("companyAddress"), issuer?.string("city"))
                    .joinToString(" ").ifEmpty { null },
                documentType = header?.string("invoiceType")?.let(MyDataXml.DOCUMENT_TYPES::get),
                netByVatCategory = lines.groupBy({ it.first }, { it.second.money("netValue") ?: BigDecimal.ZERO })
                    .mapValues { (_, amounts) -> amounts.sumOf { it }.toReceiptMoney() },
                vatByVatCategory = lines.groupBy({ it.first }, { it.second.money("vatAmount") ?: BigDecimal.ZERO })
                    .mapValues { (_, amounts) -> amounts.sumOf { it }.toReceiptMoney() },
            )
        )
    }

    private fun JsonObject.obj(name: String): JsonObject? = get(name) as? JsonObject

    private fun JsonObject.objects(name: String): List<JsonObject> =
        (get(name) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    /** A string or number, with its spaces tidied; null if missing or empty. */
    private fun JsonObject.string(name: String): String? =
        (get(name) as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
            ?.replace(SPACES, " ")?.trim()?.ifEmpty { null }

    private fun JsonObject.money(name: String): BigDecimal? = string(name)?.toBigDecimalOrNull()?.toReceiptMoney()

    private fun date(value: String): LocalDate? = try {
        LocalDate.parse(value, DATE_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }

    private fun time(value: String): LocalTime? = try {
        LocalTime.parse(value, TIME_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }
}
