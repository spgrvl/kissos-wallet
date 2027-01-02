package com.spgrvl.kissos.banknotifications.parse

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import org.junit.Test

class OneTimeCodeTest {
    @Test
    fun `finds one-time codes`() = expect(
        true,
        "Ο κωδικός για την αγορά €20,00 είναι 481920",
        "Ο ΚΩΔΙΚΟΣ ΣΑΣ: 481920.",
        "Κωδικός:4819",
        "Χρησιμοποίησε το 481920 για να συνδεθείς",
        "Για επιβεβαίωση γράψε 48192034",
        "Για έγκριση της αγοράς €20,00 γράψε 481920",
        "Your code is 123 456",
        "123-456 is your passcode",
        "OTP 481920 for EUR 20.00",
        "G-481920 is your verification code",
    )

    @Test
    fun `leaves everything else`() = expect(
        false,
        "Κίνηση ποσού €41,20 στην κάρτα σου",
        "Η πληρωμή €15,00 απορρίφθηκε",
        // Talks about approving or a code, but has no code
        "Έγκριση αγοράς €2000 με την κάρτα *1234",
        "Έγκριση αγοράς € 2000 στις 02/01/2027",
        "Έγκριση αγοράς 2000 EUR στις 2 Ιαν 2027",
        "Approved: EUR 2000 on 2.1.2027",
        "Έγκριση αγοράς 1.234,56 €",
        "Μη δίνεις ποτέ τον κωδικό σου",
        // A number, but nothing about a code
        "Κίνηση 481920 στην κάρτα σου",
    )

    private fun expect(code: Boolean, vararg texts: String) = texts.forEach { text ->
        withClue(text) {
            OneTimeCode.matches(NotificationText("Test Bank", text, null)) shouldBe code
        }
    }
}
