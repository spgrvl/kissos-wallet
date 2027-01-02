package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * Next (National Bank of Greece), titled "Επιτυχημένη συναλλαγή":
 *
 * ```
 * Πληρώσατε €12,50 από την κάρτα *1234 σε TEST BAKERY
 * ```
 *
 * and what it takes from the account without saying who was paid, titled "Μόλις χρεώθηκες €12,50!":
 *
 * ```
 * Έγινε χρέωση €12,50 στον λογαριασμό σου *1234.
 * ```
 *
 * The card and account numbers are never kept.
 */
object NextParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.NEXT)

    private val PAID = Regex("^Πληρώσατε (${AmountText.PATTERN})(?: από την κάρτα \\S+)? σε (.+?)\\.?$")
    private val CHARGED = Regex("^Έγινε χρέωση (${AmountText.PATTERN}) στον? λογαριασμό σου(?: .*)?$")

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
            } ?: CHARGED.matchEntire(line)?.let { accountCharge(it.groupValues[1]) }
        }
}
