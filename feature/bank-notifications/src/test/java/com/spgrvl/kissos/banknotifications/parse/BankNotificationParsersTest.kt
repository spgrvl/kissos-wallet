package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.EmailCards
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class BankNotificationParsersTest {
    private val revolut = "com.revolut.revolut"
    private val magentaPay = "gr.payzy"
    private val eurobank = "com.EurobankEFG"

    private fun spent(amount: String, payee: String, hint: String? = null) = DetectedPayment(
        amount = amount.toBigDecimal(),
        currency = "EUR",
        direction = PaymentDirection.OUT,
        payee = payee,
        categoryHint = hint,
        kind = PaymentKind.PAYMENT,
    )

    @Test
    fun `every app suggested as supported has a parser`() {
        BankNotificationParsers.supportedPackages shouldBe SupportedBankApps.packages + EmailCards.all.map { it.id }
    }

    @Test
    fun `reads Magenta Pay payments`() {
        BankNotificationParsers.parse(magentaPay, text("Πλήρωσες 8,80€ σε Pizza Test.")) shouldBe
            spent("8.80", "Pizza Test")
        BankNotificationParsers.parse(magentaPay, text("Πλήρωσες 46,65€ σε PowerCo.")) shouldBe
            spent("46.65", "PowerCo")
        BankNotificationParsers.parse(magentaPay, text("Πλήρωσες 19,51€ σε FoodApp.")) shouldBe
            spent("19.51", "FoodApp")
    }

    @Test
    fun `reads Magenta Pay payments over a thousand`() {
        BankNotificationParsers.parse(magentaPay, text("Πλήρωσες 1.234,56€ σε Κωτσόβολος.")) shouldBe
            spent("1234.56", "Κωτσόβολος")
    }

    @Test
    fun `reads Revolut payments with their category`() {
        // given
        val pharmacy = NotificationText(
            title = "Φαρμακείο Δοκιμή",
            text = "❤️ You spent €3.20",
            bigText = "❤️ You spent €3.20\nEUR balance: €133.04",
        )
        val marina = NotificationText(
            title = "Test Pharmacy",
            text = "❤️ You spent €24.62",
            bigText = "❤️ You spent €24.62\nEUR balance: €136.24",
        )

        // then
        BankNotificationParsers.parse(revolut, pharmacy) shouldBe
            spent("3.20", "Φαρμακείο Δοκιμή", hint = "❤️")
        BankNotificationParsers.parse(revolut, marina) shouldBe spent("24.62", "Test Pharmacy", hint = "❤️")
    }

    @Test
    fun `reads Revolut payments without the expanded text or a category`() {
        BankNotificationParsers.parse(
            revolut,
            NotificationText(title = "Lidl", text = "You spent €1,234.50", bigText = null),
        ) shouldBe spent("1234.50", "Lidl")
    }

    @Test
    fun `reads Revolut payments in another currency`() {
        BankNotificationParsers.parse(
            revolut,
            NotificationText(title = "Amazon", text = "🛍️ You spent $10.99", bigText = null),
        ) shouldBe spent("10.99", "Amazon", hint = "🛍️").copy(currency = "USD")
    }

    @Test
    fun `the balance is not a payment`() {
        BankNotificationParsers.parse(
            revolut,
            NotificationText(title = "Revolut", text = "EUR balance: €136.24", bigText = null),
        ).shouldBeNull()
    }

    @Test
    fun `other notifications are not payments`() {
        BankNotificationParsers.parse(
            revolut,
            NotificationText(title = "Weekly summary", text = "You spent €120.00 last week", bigText = null),
        ).shouldBeNull()
        BankNotificationParsers.parse(
            revolut,
            NotificationText(title = "Test Pharmacy", text = "❤️ Payment of €24.62 declined", bigText = null),
        ).shouldBeNull()
        BankNotificationParsers.parse(revolut, NotificationText(null, "❤️ You spent €3.20", null)).shouldBeNull()
        BankNotificationParsers.parse(magentaPay, text("Ο κωδικός σου είναι 123456")).shouldBeNull()
        BankNotificationParsers.parse(magentaPay, text("Κέρδισες 5€ σε κουπόνια!")).shouldBeNull()
    }

    @Test
    fun `reads Eurobank card payments`() {
        // given
        val pos = NotificationText(
            title = "Αγορά/Πληρωμή σε POS",
            text = "Κάνατε αγορά/πληρωμή 19,11 EUR στην εταιρεία TEST MARKET AEBE GR " +
                "με την κάρτα 1234 56** **** 7890 21/11/2026, 14:47",
            bigText = null,
        )

        // then: without the country code, and nothing of the card
        BankNotificationParsers.parse(eurobank, pos) shouldBe spent("19.11", "TEST MARKET AEBE")
    }

    @Test
    fun `reads Eurobank payments over a thousand and in other currencies`() {
        BankNotificationParsers.parse(
            eurobank,
            eurobankText("Κάνατε αγορά/πληρωμή 1.234,50 EUR στην εταιρεία ONLINE SHOP IE με την κάρτα 1234 56** 7890"),
        ) shouldBe spent("1234.50", "ONLINE SHOP")
        BankNotificationParsers.parse(
            eurobank,
            eurobankText("Κάνατε αγορά/πληρωμή 9,99 USD στην εταιρεία APP STORE US με την κάρτα 1234 56** **** 7890"),
        ) shouldBe spent("9.99", "APP STORE").copy(currency = "USD")
    }

    @Test
    fun `other Eurobank notifications are not payments`() {
        BankNotificationParsers.parse(eurobank, eurobankText("Ο κωδικός μιας χρήσης είναι 123456")).shouldBeNull()
        BankNotificationParsers.parse(
            eurobank,
            eurobankText("Η συναλλαγή 19,11 EUR στην εταιρεία TEST MARKET AEBE GR απορρίφθηκε"),
        ).shouldBeNull()
    }

    @Test
    fun `reads Eurobank account debits`() {
        // given: the debit a card payment gets days later, or a payment without the card
        val debit = NotificationText(
            title = "Κίνηση Λογαριασμού",
            text = "23/11/2026, 15:16: Χρεώθηκε με 19,11 EUR ο λογαριασμός σας με τελευταία ψηφία *1234. " +
                "Αιτιολογία: TEST MARKET GR. Νέο υπόλοιπο: 100,00 EUR.",
            bigText = null,
        )

        // then: the payee without the country code, nothing of the account or the balance
        BankNotificationParsers.parse(eurobank, debit) shouldBe
            spent("19.11", "TEST MARKET").copy(kind = PaymentKind.ACCOUNT_DEBIT)
    }

    @Test
    fun `reads Eurobank account debits wrapped over lines, over a thousand or without the balance`() {
        BankNotificationParsers.parse(
            eurobank,
            NotificationText(
                title = "Κίνηση Λογαριασμού",
                text = "23/11/2026, 15:16: Χρεώθηκε με 1.234,56 EUR",
                bigText = "23/11/2026, 15:16: Χρεώθηκε με 1.234,56 EUR ο λογαριασμός σας\n" +
                    "με τελευταία ψηφία *1234. Αιτιολογία: ΠΑΓΙΑ ΕΝΤΟΛΗ ΔΟΚΙΜΗ.\nΝέο υπόλοιπο: 2.000,00 EUR.",
            ),
        ) shouldBe spent("1234.56", "ΠΑΓΙΑ ΕΝΤΟΛΗ ΔΟΚΙΜΗ").copy(kind = PaymentKind.ACCOUNT_DEBIT)
        BankNotificationParsers.parse(
            eurobank,
            eurobankText("Χρεώθηκε με 5,00 EUR ο λογαριασμός σας με τελευταία ψηφία *1234. Αιτιολογία: ΣΥΝΔΡΟΜΗ"),
        ) shouldBe spent("5.00", "ΣΥΝΔΡΟΜΗ").copy(kind = PaymentKind.ACCOUNT_DEBIT)
    }

    @Test
    fun `Eurobank money in is not a payment`() {
        BankNotificationParsers.parse(
            eurobank,
            eurobankText(
                "23/11/2026, 09:00: Πιστώθηκε με 50,00 EUR ο λογαριασμός σας με τελευταία ψηφία *1234. " +
                    "Αιτιολογία: ΜΕΤΑΦΟΡΑ. Νέο υπόλοιπο: 150,00 EUR."
            ),
        ).shouldBeNull()
    }

    @Test
    fun `reads N26 payments but not its 3-D Secure requests`() {
        BankNotificationParsers.parse(
            SupportedBankApps.N26,
            NotificationText(
                title = null,
                text = "Your payment of €12.50 to TEST BAKERY has been successfully processed.",
                bigText = null,
            ),
        ) shouldBe spent("12.50", "TEST BAKERY")
        BankNotificationParsers.parse(
            SupportedBankApps.N26,
            NotificationText(
                title = null,
                text = "Confirm your Mastercard SecureCode payment of 12.50 EUR to TEST BAKERY",
                bigText = null,
            ),
        ).shouldBeNull()
    }

    @Test
    fun `reads Viva payments from the title without the shop city`() {
        BankNotificationParsers.parse(
            SupportedBankApps.VIVA,
            NotificationText(
                title = "Personal - 💳 Paid €1,234.50 at TEST BAKERY, Springfield Greece",
                text = "Tap to attach receipt",
                bigText = null,
            ),
        ) shouldBe spent("1234.50", "TEST BAKERY")
    }

    @Test
    fun `reads Curve payments but not its 3-D Secure requests`() {
        BankNotificationParsers.parse(
            SupportedBankApps.CURVE,
            NotificationText(
                title = "Curve",
                text = "12.50€ - www.testshop.gr     springfield     grc",
                bigText = "12.50€ - www.testshop.gr     springfield     grc\n💳 Test Card",
            ),
        ) shouldBe spent("12.50", "www.testshop.gr")
        BankNotificationParsers.parse(
            SupportedBankApps.CURVE,
            NotificationText(
                title = "Curve",
                text = "✅ Tap to Accept or Reject your 12.50€ transaction at WWW.TESTSHOP.GR",
                bigText = null,
            ),
        ).shouldBeNull()
    }

    @Test
    fun `reads Next payments without the card number`() {
        BankNotificationParsers.parse(
            SupportedBankApps.NEXT,
            NotificationText(
                title = "Επιτυχημένη συναλλαγή 😊",
                text = "Πληρώσατε €5,00 από την κάρτα *1234 σε TEST BAKERY",
                bigText = null,
            ),
        ) shouldBe spent("5.00", "TEST BAKERY")
    }

    @Test
    fun `reads National Bank charges without a name or the account`() {
        val charge = DetectedPayment(
            amount = "4.20".toBigDecimal(),
            currency = "EUR",
            direction = PaymentDirection.OUT,
            payee = null,
            categoryHint = null,
            kind = PaymentKind.ACCOUNT_DEBIT,
        )
        BankNotificationParsers.parse(
            SupportedBankApps.NBG,
            NotificationText("⬅️Ο λογαριασμός σας χρεώθηκε", "Χρεωθήκατε €4,20 στο λογαριασμό *1234", null),
        ) shouldBe charge
        BankNotificationParsers.parse(
            SupportedBankApps.NEXT,
            NotificationText("✔ Μόλις χρεώθηκες €4,20!", "Έγινε χρέωση €4,20 στον λογαριασμό σου *1234.", null),
        ) shouldBe charge
    }

    @Test
    fun `National Bank interest is announced by both its apps, and by no other`() {
        val nbg = NotificationText("Μόλις πιστώθηκαν οι τόκοι σας!", "Δείτε το νέο υπόλοιπο του λογαριασμού σας", null)
        val next = NotificationText("💰Ka-ching! Μόλις μπήκαν οι τόκοι σου", "Ρίξε μια ματιά", null)

        InterestNotification.matches(SupportedBankApps.NBG, nbg) shouldBe true
        InterestNotification.matches(SupportedBankApps.NEXT, next) shouldBe true
        InterestNotification.matches(eurobank, nbg) shouldBe false
        InterestNotification.matches(SupportedBankApps.NEXT, text("Πληρώσατε")) shouldBe false
    }

    @Test
    fun `what may be a payment has an amount, and isn't a code, an offer, money in or declined`() {
        listOf(
            "Νέα συναλλαγή 12,50 EUR στο TEST SHOP",
            "Your card was used at Test Shop for €12.50",
            "Αγορά 12,50€ από TEST SHOP. Νέο υπόλοιπο: 100,00 EUR",
        ).forEach { MaybePayment.matches(text(it)) shouldBe true }
        listOf(
            "Καλημέρα! Δες τα νέα μας",
            "Κωδικός 123456 για αγορά 12,50 EUR",
            "Η συναλλαγή 12,50 EUR απορρίφθηκε",
            "Payment of €12.50 declined",
            "Κέρδισες 5€ σε κουπόνια!",
            "Πιστώθηκε με 50,00 EUR ο λογαριασμός σας",
            "You received €50 from a friend",
            "Έλαβες 50€ από TEST NAME",
            "EUR balance: €136.24",
            "Το νέο υπόλοιπο: 1.100,00 EUR",
        ).forEach { MaybePayment.matches(text(it)) shouldBe false }
    }

    @Test
    fun `apps without a parser have no payments`() {
        BankNotificationParsers.parse("com.example.chat", text("Πλήρωσες 8,80€ σε Pizza Test.")).shouldBeNull()
    }

    private fun text(text: String) = NotificationText(title = "Magenta Pay", text = text, bigText = null)

    private fun eurobankText(text: String) = NotificationText(title = "Eurobank", text = text, bigText = null)

    @Test
    fun `reads Up Hellas emails, on one line or over several`() {
        val oneLine = NotificationText(
            title = "Up Hellas",
            text = "Up Hellas App: New transaction Hi MARIA, you have made a payment of 9.50€ with your Up Card " +
                "at TEST CAFE (business). Thank you",
            bigText = null,
        )
        val severalLines = NotificationText(
            title = "Up Hellas",
            text = "Up Hellas App: New transaction",
            bigText = "Up Hellas App: New transaction\nHi MARIA,\n\nyou have made a payment of\n9.50€ with your " +
                "Up Card at TEST  CAFE\n(business).",
        )

        BankNotificationParsers.parse(EmailCards.UP_HELLAS, oneLine) shouldBe spent("9.50", "TEST CAFE")
        BankNotificationParsers.parse(EmailCards.UP_HELLAS, severalLines) shouldBe spent("9.50", "TEST CAFE")
    }

    @Test
    fun `reads Up Hellas shops with full stops in their name`() {
        fun email(shop: String) = NotificationText(
            title = "Up Hellas",
            text = "Hi MARIA, you have made a payment of 1.234,56€ with your Up Card at $shop",
            bigText = null,
        )

        BankNotificationParsers.parse(EmailCards.UP_HELLAS, email("TEST A.E. CAFE (business).")) shouldBe
            spent("1234.56", "TEST A.E. CAFE")
        BankNotificationParsers.parse(EmailCards.UP_HELLAS, email("TEST CAFE. Thank you.")) shouldBe
            spent("1234.56", "TEST CAFE")
    }

    @Test
    fun `other Up Hellas emails are not payments`() {
        listOf("Up Hellas App: Your new password", "Your Up Card was charged with 50€ by your company").forEach {
            BankNotificationParsers.parse(EmailCards.UP_HELLAS, NotificationText("Up Hellas", it, null)).shouldBeNull()
        }
    }

    private fun piraeus(title: String, text: String) =
        BankNotificationParsers.parse(SupportedBankApps.PIRAEUS, NotificationText(title, text, bigText = null))

    @Test
    fun `reads Piraeus transfers without the account or the bank's phone`() {
        val phone = "Τηλέφωνο επικοινωνίας Τράπεζας Πειραιώς: +302100000000 από σταθερό/κινητό."

        piraeus(
            "Εκτέλεση μεταφοράς χρημάτων",
            "Εκτελέσατε με επιτυχία μία μεταφορά 12,50 EUR στο λογαριασμό ***123 με δικαιούχο: ΔΟΚΙΜΗ ΜΑΡΙΑ $phone",
        ) shouldBe spent("12.50", "ΔΟΚΙΜΗ ΜΑΡΙΑ")
        piraeus(
            "Εκτέλεση εμβάσματος",
            "Εκτελέσατε με επιτυχία ένα έμβασμα 1.234,56 EUR προς: TEST S.A. με δικαιούχο: Test Company Ltd. $phone",
        ) shouldBe spent("1234.56", "Test Company Ltd")
        piraeus(
            "Εκτέλεση εμβάσματος",
            "Εκτελέσατε με επιτυχία ένα έμβασμα 12,50 EUR\nπρος: TEST BANK\nμε δικαιούχο: Test Company.\n$phone",
        ) shouldBe spent("12.50", "Test Company")
    }

    @Test
    fun `other Piraeus notifications are not payments`() {
        listOf(
            "Η μεταφορά 12,50 EUR στο λογαριασμό ***123 με δικαιούχο: ΔΟΚΙΜΗ ΜΑΡΙΑ δεν εκτελέστηκε",
            "Κωδικός 123456 για έμβασμα 12,50 EUR προς: TEST BANK με δικαιούχο: Test Company",
        ).forEach { piraeus("Piraeus", it).shouldBeNull() }
    }
}
