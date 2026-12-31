package com.spgrvl.kissos.data.receipt

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Reads a provider's page that links to the document on myDATA ([ReceiptCode.LinkingPage]) for that link
 * and the issuer. SoftOne's and Prosvasis' pages read, one line per HTML text node:
 *
 * ```
 * Επωνυμία επιχείρησης
 * ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΑΕ
 * …
 * ΑΦΜ                                 (or "ΑΦΜ:")
 * EL999000077
 * ```
 *
 * and iView's:
 *
 * ```
 * ΕΚΔΟΤΗΣ
 * ΔΟΚΙΜΑΣΤΙΚΗ ΚΑΦΕΤΕΡΙΑ ΟΕ
 * AΦΜ:                                (with a Latin A)
 * 999000088
 * ```
 *
 * iView's newer pages are built in the browser, from data that comes with them:
 *
 * ```
 * <script data-page="app" type="application/json">{"props": {"document": {
 *   "issuer_name": "ΔΟΚΙΜΑΣΤΙΚΗ ΚΑΦΕΤΕΡΙΑ ΟΕ", "issuer_vat": "999000088",
 *   "mydata_qr_url": "https:\/\/mydatapi.aade.gr\/myDATA\/…", …}, …}, …}</script>
 * ```
 */
object LinkingPages {
    data class Document(val myData: ReceiptCode.MyData, val issuer: Issuer?)

    private val MYDATA_LINK = Regex("https://mydatapi\\.aade\\.gr/[^\"'<>\\s]+")
    private val NAME_LABELS = setOf("Επωνυμία επιχείρησης", "ΕΚΔΟΤΗΣ")
    private val AFM_LABEL = Regex("^[AΑ]ΦΜ:?$")
    private val AFM = Regex("^(?:EL)?(\\d{9})$")

    private val PAGE_DATA =
        Regex("<script[^>]*\\bdata-page=[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)

    /** @return null if the page doesn't link to myDATA. */
    fun parse(html: String): Document? = fromPageData(html)
        ?: myDataLink(html)?.let { Document(it, issuer(SimplyCloudPage.lines(html))) }

    private fun fromPageData(html: String): Document? {
        val data = PAGE_DATA.find(html)?.groupValues?.get(1)?.let(::jsonObject)
        val document = (data?.get("props") as? JsonObject)?.get("document") as? JsonObject
        val myData = document?.string("mydata_qr_url")?.let(ReceiptCode::parse) as? ReceiptCode.MyData
        return myData?.let {
            val afm = document.string("issuer_vat")?.let(AFM::find)?.groupValues?.get(1)
            val name = document.string("issuer_name")
            Document(it, if (afm != null && name != null) Issuer(afm, name) else null)
        }
    }

    private fun jsonObject(json: String): JsonObject? = try {
        Json.parseToJsonElement(json) as? JsonObject
    } catch (e: SerializationException) {
        null
    }

    private fun JsonObject.string(name: String): String? =
        (get(name) as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }

    /** The first link in [html] to a document on myDATA. */
    internal fun myDataLink(html: String): ReceiptCode.MyData? = MYDATA_LINK.findAll(html)
        .firstNotNullOfOrNull { ReceiptCode.parse(it.value.replace("&amp;", "&")) as? ReceiptCode.MyData }

    /** The issuer comes first: the first ΑΦΜ after their name is theirs, the customer's comes later. */
    @Suppress("ReturnCount")
    internal fun issuer(lines: List<String>): Issuer? {
        val nameAt = lines.indexOfFirst { it in NAME_LABELS }.takeIf { it >= 0 } ?: return null
        val name = lines.getOrNull(nameAt + 1)?.takeUnless { AFM_LABEL.matches(it) } ?: return null
        val rest = lines.drop(nameAt + 2)
        val afmAt = rest.indexOfFirst(AFM_LABEL::matches).takeIf { it >= 0 } ?: return null
        val afm = rest.getOrNull(afmAt + 1)?.let { AFM.find(it)?.groupValues?.get(1) } ?: return null
        return Issuer(afm, name)
    }
}
