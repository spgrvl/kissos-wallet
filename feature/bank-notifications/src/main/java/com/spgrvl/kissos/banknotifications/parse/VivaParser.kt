package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * Viva puts the payment in the title, after the account's name, and "Tap to attach receipt" in the text:
 *
 * ```
 * Personal - 💳 Paid €12.50 at TEST BAKERY, Springfield Greece
 * ```
 *
 * The payee is the shop, without the city and country after its last comma.
 */
object VivaParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.VIVA)

    private val PAID = Regex("^(?:.*? - )?(?:[^\\p{L}\\p{N}\\s]+\\s+)?Paid (${AmountText.PATTERN}) at (.+?)\\.?$")

    override fun parse(notification: NotificationText): DetectedPayment? =
        (listOfNotNull(notification.title?.trim()) + notification.lines).firstNotNullOfOrNull { line ->
            PAID.matchEntire(line)?.let { match ->
                AmountText.parse(match.groupValues[1])?.let { money ->
                    DetectedPayment(
                        amount = money.amount,
                        currency = money.currency,
                        direction = PaymentDirection.OUT,
                        payee = match.groupValues[2].substringBeforeLast(", ").trim(),
                        categoryHint = null,
                        kind = PaymentKind.PAYMENT,
                    )
                }
            }
        }
}
