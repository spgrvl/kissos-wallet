package com.spgrvl.kissos.data.receipt

import java.net.URI
import java.net.URISyntaxException

/** A scanned receipt QR code, recognised offline. */
sealed interface ReceiptCode {
    /** A code whose details can be fetched directly, from AADE or the provider. */
    sealed interface Fetchable : ReceiptCode {
        /** Unique per receipt, stored as the receipt's `sig`. */
        val key: String
        val lookupUrl: String
    }

    /** A cash-register (ΦΗΜ) receipt. Its code holds the amount. */
    data class CashRegister(val qr: AadeQr) : Fetchable {
        override val key: String get() = qr.sig
        override val lookupUrl: String get() = qr.lookupUrl
    }

    /**
     * A document sent to myDATA, e.g. by a shop's invoicing software. Its code is a link to
     * AADE's page for it, `https://mydatapi.aade.gr/myDATA/TimologioQR/QRInfo?q=…`, and holds nothing else.
     */
    data class MyData(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * A Fiscal Sign receipt. Its code downloads the document as a PDF, which has all the details,
     * e.g. `https://fiscalsign.gr/api/PrintInvoice/download/<id>`.
     */
    data class FiscalSign(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * An invoiceportal.gr (BusinessCloud) page, e.g. `https://invoiceportal.gr/invoices/2026-<uid>`.
     * It offers the document as sent to myDATA, as XML at `<page>/myDATA`, which leaves out the issuer's name,
     * and as UBL (EN 16931) at [ublUrl], which has it.
     */
    data class InvoicePortal(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = "$url/myDATA"
        val ublUrl: String get() = "$url/EN16931"
    }

    /**
     * An Eskap page, e.g. `https://www.eskap.gr/invoice/<id>`. It names the issuer and links to the
     * document's [MyData] page, which has the rest. Unlike most providers' pages, plain HTTP can read it.
     */
    data class Eskap(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * A SimplyCloud page, e.g. `https://app.simplycloud.gr/InvoiceData/v/GR<ΑΦΜ>-<id>`,
     * which shows the whole document but doesn't link to myDATA.
     */
    data class SimplyCloud(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * An ILYDA page, e.g. `https://vs.gr/iv/invoice/download/<tenant>/<tenant>~k1~<id>~<token>`
     * or `https://vs.gr/iv/invoice/<id>?mark=<ΜΑΡΚ>`, which shows the whole document but doesn't link to myDATA.
     */
    data class Ilyda(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * A provider's page that plain HTTP can read, which names the issuer and links to the document's
     * [MyData] page, e.g. `https://einvoice.s1ecos.gr/v/EL<ΑΦΜ>-<number>-<id>-<id>`, `https://www.iview.gr/<id>`
     * or `https://www.iview.gr/EL<ΑΦΜ>-<number>-<id>`.
     */
    data class LinkingPage(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * A Primer page, e.g. `https://primer.gr/mydatasearch/<id>`. The page is built in the browser from
     * Primer's API, which returns the whole document as JSON when asked for [id].
     */
    @Suppress("DataClassTypedIDs")
    data class Primer(val url: String, val id: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = PRIMER_API
    }

    /**
     * A page of the document viewer that Parochos and Epsilon Digital share, e.g.
     * `https://srv2.parochos.gr/fd/<id>:2` or `https://epsilondigital6.epsilonnet.gr/fd/<id>:118`,
     * which the browser builds live. Like [InvoicePortal], it offers the document as sent to myDATA,
     * as XML at [lookupUrl], which leaves out the issuer's name, and often as UBL at [ublUrl], which has it.
     * [documentId] is the page's id as a UUID.
     */
    @Suppress("DataClassTypedIDs")
    data class DocViewer(val url: String, val host: String, val documentId: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = "https://$host/filedocument/getfile?fileType=3&documentId=$documentId"
        val ublUrl: String get() = "https://$host/filedocument/getfile?fileType=4&documentId=$documentId"
    }

    /**
     * An SBZ page, e.g. `https://api.sbz.gr/sign/doc.php/<token>`, which shows the whole document.
     * Its link to myDATA is often left empty.
     */
    data class Sbz(val url: String) : Fetchable {
        override val key: String get() = url
        override val lookupUrl: String get() = url
    }

    /**
     * A page of an e-invoicing provider, which links to the document's [MyData] page.
     * Most providers build these pages in the browser behind bot checks, so only a WebView can open them.
     */
    data class Provider(val url: String) : ReceiptCode

    companion object {
        private const val MYDATA_PATH = "/TimologioQR/QRInfo"

        /** A document's code, which some providers' pages leave empty. */
        private val MYDATA_QUERY = Regex("(?:^|&)q=[^&]")
        private const val FISCAL_SIGN_PATH = "/api/PrintInvoice/download/"
        private val ESCAPE = Regex("%[0-9a-fA-F]{2}")
        private val HTTP_SCHEME = Regex("^http:", RegexOption.IGNORE_CASE)
        private val INVOICE_PORTAL_PATH = Regex("^/invoices/([^/]+)/?$", RegexOption.IGNORE_CASE)
        private const val SIMPLY_CLOUD_PATH = "/InvoiceData/v/"
        private const val ESKAP_PATH = "/invoice/"

        /** A download, `/iv/invoice/download/<tenant>/<id>`, or a view, `/iv/invoice/<hex id>`. */
        private val ILYDA_PATH =
            Regex("^/iv/invoice/(?:download/[^/]+/[^/]+|[0-9a-f]{16,})/?$", RegexOption.IGNORE_CASE)
        private const val LINKING_PAGE_PATH = "/v/"

        /** `/<number>` or `/EL<issuer's ΑΦΜ>-<number>-<UID>`. */
        private val IVIEW_PATH = Regex("^/(?:\\d+|EL\\d{9}-[\\w-]+)/?$", RegexOption.IGNORE_CASE)
        private val PRIMER_PATH = Regex("^(?:/mydatasearch)?/([0-9a-f]{20,})/?$", RegexOption.IGNORE_CASE)
        private const val SBZ_PATH = "/sign/doc.php/"

        /** `/fd/<id>:<n>`, which redirects to `/DocViewer/<id as a UUID>`. */
        private val DOC_VIEWER_PATH =
            Regex("^/(?:fd/([0-9a-f]{32})(?::\\d+)?|DocViewer/([0-9a-f-]{36}))/?$", RegexOption.IGNORE_CASE)
        private val UUID_PARTS = Regex("^(.{8})(.{4})(.{4})(.{4})(.{12})$")

        /** Primer's API for a document, asked with its id as `{"identifier": "<id>"}`. */
        const val PRIMER_API = "https://mydata-backend.primer.gr/api/public/mydatasearch"

        /** Hosts, and where their documents are, of the e-invoicing providers whose pages link to myDATA. */
        private val PROVIDER_PAGES = listOf(
            // Epsilon Digital's other pages; its documents, at /fd/<id>, are a DocViewer
            "epsilonnet.gr" to "/",
            // EntersoftOne, e.g. https://e-invoicing.gr/edocuments/ViewInvoice/-1/<id>
            "e-invoicing.gr" to "/",
            // Impact, e.g. https://einvoice.impact.gr/p/EL<ΑΦΜ>/<id>/<id>, which doesn't name the issuer.
            // Its view pages, /v/, are a LinkingPage.
            "einvoice.impact.gr" to "/p/",
        )

        /** @return null for anything that isn't a supported receipt code. */
        fun parse(qrText: String): ReceiptCode? {
            val text = qrText.trim()
            return AadeQr.parse(text)?.let(::CashRegister) ?: parseUrl(text)
        }

        /** Recognises a stored receipt's [Fetchable.key]. */
        fun fromKey(key: String): Fetchable? = parse(key) as? Fetchable

        @Suppress("ReturnCount")
        private fun parseUrl(text: String): ReceiptCode? {
            if (!text.startsWith("http", ignoreCase = true)) return null
            val uri = try {
                URI(text)
            } catch (e: URISyntaxException) {
                return null
            }
            val host = uri.host?.lowercase() ?: return null
            val path = uri.rawPath.orEmpty()
            // Printed codes can say http, but the app only makes secure connections
            val secureUrl = text.replace(HTTP_SCHEME, "https:")
            return fetchable(uri, host, path, secureUrl)
                ?: Provider(secureUrl).takeIf {
                    PROVIDER_PAGES.any { (domain, pages) -> host.isDomain(domain) && path.startsWith(pages) }
                }
        }

        /** The documents Kissos downloads itself, without a WebView. */
        private fun fetchable(uri: URI, host: String, path: String, secureUrl: String): Fetchable? =
            when {
                host.isDomain("aade.gr") && path.endsWith(MYDATA_PATH, ignoreCase = true) &&
                    uri.rawQuery?.let(MYDATA_QUERY::containsMatchIn) == true ->
                    MyData("https://${uri.rawAuthority}$path?${uri.rawQuery.upperCaseEscapes()}")

                host.isDomain("fiscalsign.gr") && path.startsWith(FISCAL_SIGN_PATH, ignoreCase = true) ->
                    FiscalSign(secureUrl)

                host.isDomain("invoiceportal.gr") && INVOICE_PORTAL_PATH.matches(path) ->
                    InvoicePortal("https://${uri.rawAuthority}${path.removeSuffix("/")}")

                host.isDomain("simplycloud.gr") && path.startsWith(SIMPLY_CLOUD_PATH, ignoreCase = true) ->
                    SimplyCloud(secureUrl)

                host.isDomain("eskap.gr") && path.startsWith(ESKAP_PATH) && path.length > ESKAP_PATH.length ->
                    Eskap(secureUrl)

                else -> providerPage(host, path, secureUrl)
            }

        /** Providers' pages that Kissos reads itself. */
        private fun providerPage(host: String, path: String, secureUrl: String): Fetchable? = when {
            host.isDomain("vs.gr") && ILYDA_PATH.matches(path) -> Ilyda(secureUrl)

            host.isLinkingPage(path) -> LinkingPage(secureUrl)

            host.isDomain("primer.gr") -> PRIMER_PATH.find(path)?.let { Primer(secureUrl, it.groupValues[1]) }

            host.isDomain("sbz.gr") && path.startsWith(SBZ_PATH) && path.length > SBZ_PATH.length -> Sbz(secureUrl)

            host.isDomain("parochos.gr") || host.isDomain("epsilonnet.gr") -> DOC_VIEWER_PATH.find(path)?.let { match ->
                val (hex, uuid) = match.destructured
                val id = uuid.ifEmpty { hex.replace(UUID_PARTS, "\$1-\$2-\$3-\$4-\$5") }
                DocViewer(secureUrl, host, id.lowercase())
            }

            else -> null
        }

        /**
         * The providers whose pages plain HTTP can read and that link to myDATA: the e-invoicing of SoftOne
         * (einvoice.s1ecos.gr, einvoice-portal.s1ecos.gr), Prosvasis (go-einvoicing.prosvasis.com) and Impact
         * (einvoice.impact.gr), which share one layout, and iView.
         */
        private fun String.isLinkingPage(path: String): Boolean = when {
            isDomain("s1ecos.gr") || isDomain("prosvasis.com") || isDomain("einvoice.impact.gr") ->
                path.startsWith(LINKING_PAGE_PATH) && path.length > LINKING_PAGE_PATH.length
            isDomain("iview.gr") -> IVIEW_PATH.matches(path)
            else -> false
        }

        private fun String.isDomain(domain: String): Boolean = this == domain || endsWith(".$domain")

        /** Providers' pages link with `%2f`, printed codes with `%2F`; both are the same document. */
        private fun String.upperCaseEscapes(): String = replace(ESCAPE) { it.value.uppercase() }
    }
}
