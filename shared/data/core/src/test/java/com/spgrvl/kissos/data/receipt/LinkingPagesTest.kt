package com.spgrvl.kissos.data.receipt

import com.spgrvl.kissos.data.testResource
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class LinkingPagesTest {
    @Test
    fun `reads the issuer and the myDATA link of a SoftOne page`() {
        // given
        val html = testResource("linking/softone.html").readText()

        // when
        val document = LinkingPages.parse(html)

        // then
        document shouldBe LinkingPages.Document(
            myData = ReceiptCode.MyData(
                "https://mydatapi.aade.gr/myDATA/TimologioQR/QRInfo" +
                    "?q=AAAAAAAAAAAAAAAAAAAA%2FBBBBBBBBBBBBBBBBBBBB%2BCCCCCCCCCCCCCCCCCCCC%3D"
            ),
            issuer = Issuer(afm = "999000077", name = "ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΟΕ"),
        )
    }

    @Test
    fun `reads the issuer and the myDATA link of an iView page`() {
        // given
        val html = testResource("linking/iview.html").readText()

        // when
        val document = LinkingPages.parse(html)

        // then
        document shouldBe LinkingPages.Document(
            myData = ReceiptCode.MyData(
                "https://mydatapi.aade.gr/myDATA/TimologioQR/QRInfo" +
                    "?q=DDDDDDDDDDDDDDDDDDDD%2FEEEEEEEEEEEEEEEEEEEE%3D&lang=el"
            ),
            issuer = Issuer(afm = "999000088", name = "ΔΟΚΙΜΑΣΤΙΚΗ ΚΑΦΕΤΕΡΙΑ ΟΕ"),
        )
    }

    @Test
    fun `reads the data of an iView page that the browser builds`() {
        // given
        val html = testResource("linking/iview-data.html").readText()

        // when
        val document = LinkingPages.parse(html)

        // then
        document shouldBe LinkingPages.Document(
            myData = ReceiptCode.MyData(
                "https://mydatapi.aade.gr/myDATA/TimologioQR/QRInfo" +
                    "?q=DDDDDDDDDDDDDDDDDDDD%2FEEEEEEEEEEEEEEEEEEEE%3D"
            ),
            issuer = Issuer(afm = "999000088", name = "ΔΟΚΙΜΑΣΤΙΚΗ ΚΑΦΕΤΕΡΙΑ ΟΕ"),
        )
        LinkingPages.parse(html.replace("999000088", ""))?.issuer.shouldBeNull()
        LinkingPages.parse(html.replace("mydatapi.aade.gr", "example.com")).shouldBeNull()
    }

    @Test
    fun `the issuer's name and ΑΦΜ go together`() {
        // given: the "ΑΦΜ:" label in the SoftOne layout's other form
        val lines = listOf(
            "Επωνυμία επιχείρησης",
            "ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΑΕ",
            "Εδρα:",
            "ΟΔΟΣ ΔΟΚΙΜΗΣ 7",
            "ΑΦΜ:",
            "999000077",
        )

        // then
        LinkingPages.issuer(lines) shouldBe Issuer(afm = "999000077", name = "ΔΟΚΙΜΑΣΤΙΚΟ ΚΑΤΑΣΤΗΜΑ ΑΕ")
        LinkingPages.issuer(lines.dropLast(1)).shouldBeNull()
        LinkingPages.issuer(lines.drop(1)).shouldBeNull()
    }

    @Test
    fun `an empty myDATA link is no link`() {
        // given
        val html = "<script>window.open('https://mydatapi.aade.gr/mydata/TimologioQR/QRInfo?q=', '_blank');</script>"

        // then
        LinkingPages.parse(html).shouldBeNull()
    }

    @Test
    fun `a page without a myDATA link is no document`() {
        LinkingPages.parse("<html><body>Δεν βρέθηκε</body></html>").shouldBeNull()
    }
}
