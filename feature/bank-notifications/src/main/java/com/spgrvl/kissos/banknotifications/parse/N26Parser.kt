package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * N26 announces a card payment once it's done:
 *
 * ```
 * Your payment of €12.50 to TEST BAKERY has been successfully processed.
 * ```
 *
 * Its 3-D Secure requests ("Confirm your Mastercard SecureCode payment of …") aren't payments.
 */
object N26Parser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.N26)

    private val PAID = Regex(
        "^Your payment of (${AmountText.PATTERN}) to (.+?) has been successfully processed\\.?$"
    )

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
