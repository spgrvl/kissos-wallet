package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * Curve's card payments, titled "Curve", give the amount and the shop, its city and country apart by spaces,
 * then the card Curve charged:
 *
 * ```
 * 12.50€ - www.testshop.gr     springfield     grc
 * 💳 Test Card
 * ```
 *
 * Its 3-D Secure requests ("Tap to Accept or Reject your 12.50€ transaction at …") aren't payments.
 */
object CurveParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.CURVE)

    private val PAID = Regex("^(${AmountText.PATTERN}) - (.+)$")

    /** The gap between the shop, its city and its country. */
    private val GAP = Regex("\\s{2,}")

    override fun parse(notification: NotificationText): DetectedPayment? =
        notification.lines.firstNotNullOfOrNull { line ->
            PAID.matchEntire(line)?.let { match ->
                AmountText.parse(match.groupValues[1])?.let { money ->
                    DetectedPayment(
                        amount = money.amount,
                        currency = money.currency,
                        direction = PaymentDirection.OUT,
                        payee = match.groupValues[2].split(GAP).first().trim(),
                        categoryHint = null,
                        kind = PaymentKind.PAYMENT,
                    )
                }
            }
        }
}
