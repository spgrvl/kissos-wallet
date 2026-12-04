package com.spgrvl.kissos.data.receipt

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
 */
object LinkingPages {
    data class Document(val myData: ReceiptCode.MyData, val issuer: Issuer?)

    private val MYDATA_LINK = Regex("https://mydatapi\\.aade\\.gr/[^\"'<>\\s]+")
    private val NAME_LABELS = setOf("Επωνυμία επιχείρησης", "ΕΚΔΟΤΗΣ")
    private val AFM_LABEL = Regex("^[AΑ]ΦΜ:?$")
    private val AFM = Regex("^(?:EL)?(\\d{9})$")

    /** @return null if the page doesn't link to myDATA. */
    fun parse(html: String): Document? = myDataLink(html)?.let { Document(it, issuer(SimplyCloudPage.lines(html))) }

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
