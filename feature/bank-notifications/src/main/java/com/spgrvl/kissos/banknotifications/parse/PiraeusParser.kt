package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * Piraeus Bank's transfers, titled "Εκτέλεση μεταφοράς χρημάτων" within the bank and "Εκτέλεση εμβάσματος" to
 * another one:
 *
 * ```
 * Εκτελέσατε με επιτυχία μία μεταφορά 12,50 EUR στο λογαριασμό ***123 με δικαιούχο: TEST NAME Τηλέφωνο
 * επικοινωνίας Τράπεζας Πειραιώς: …
 * Εκτελέσατε με επιτυχία ένα έμβασμα 12,50 EUR προς: TEST BANK με δικαιούχο: TEST NAME. Τηλέφωνο …
 * ```
 *
 * The payee is the beneficiary; the account number is never kept. Its card payments aren't read yet.
 */
object PiraeusParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.PIRAEUS)

    private val SENT = Regex(
        "^Εκτελέσατε με επιτυχία (?:μία μεταφορά|μια μεταφορά|ένα έμβασμα) (${AmountText.PATTERN}) " +
            "(?:στον? λογαριασμό|προς:) .+? με δικαιούχο: (.+?)\\.?(?: Τηλέφωνο επικοινωνίας.*)?$"
    )
    private val SPACES = Regex("\\s+")

    override fun parse(notification: NotificationText): DetectedPayment? {
        val text = notification.lines.joinToString(" ").replace(SPACES, " ")
        val match = SENT.matchEntire(text)
        val money = match?.let { AmountText.parse(it.groupValues[1]) } ?: return null
        return DetectedPayment(
            amount = money.amount,
            currency = money.currency,
            direction = PaymentDirection.OUT,
            payee = match.groupValues[2].trim(),
            categoryHint = null,
            kind = PaymentKind.PAYMENT,
        )
    }
}
