package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * Next (National Bank of Greece), titled "Επιτυχημένη συναλλαγή":
 *
 * ```
 * Πληρώσατε €12,50 από την κάρτα *1234 σε TEST BAKERY
 * ```
 *
 * The card number is never kept.
 */
object NextParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.NEXT)

    private val PAID = Regex("^Πληρώσατε (${AmountText.PATTERN})(?: από την κάρτα \\S+)? σε (.+?)\\.?$")

    override fun parse(notification: NotificationText): DetectedPayment? =
        notification.lines.firstNotNullOfOrNull { line ->
            PAID.matchEntire(line)?.let { match ->
                AmountText.parse(match.groupValues[1])?.let { money ->
                    DetectedPayment(
                        amount = money.amount,
                        currency = money.currency,
                        direction = PaymentDirection.OUT,
                        payee = match.groupValues[2].trim(),
                        categoryHint = null,
                        kind = PaymentKind.PAYMENT,
                    )
                }
            }
        }
}
