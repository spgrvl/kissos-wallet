package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.EmailCards

/**
 * Up Hellas emails each payment of its card: "Hi MARIA, you have made a payment of 9.50€ with your Up Card at
 * TEST CAFE (business)." Email apps show it after the subject, on one line or over several.
 */
object UpHellasParser : BankNotificationParser {
    override val packages: Set<String> = setOf(EmailCards.UP_HELLAS)

    private const val PAID = "you have made a payment of (${AmountText.PATTERN}) with your Up Card at"

    /** The shop's name can have full stops, so what follows it in the email shows where it ends. */
    private val WITH_KIND = Regex("$PAID (.{1,$MAX_PAYEE}?) ?\\(business\\)", RegexOption.IGNORE_CASE)
    private val WITHOUT_KIND = Regex("$PAID (.{1,$MAX_PAYEE}?)(?:\\. |\\.?$)", RegexOption.IGNORE_CASE)
    private const val MAX_PAYEE = 80
    private val SPACES = Regex("\\s+")

    override fun parse(notification: NotificationText): DetectedPayment? {
        val email = notification.lines.joinToString(" ").replace(SPACES, " ")
        val match = WITH_KIND.find(email) ?: WITHOUT_KIND.find(email)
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
