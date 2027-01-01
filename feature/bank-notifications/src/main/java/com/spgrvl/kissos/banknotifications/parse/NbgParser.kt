package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * National Bank of Greece's account charges, titled "Ο λογαριασμός σας χρεώθηκε":
 *
 * ```
 * Χρεωθήκατε €12,50 στο λογαριασμό *1234
 * ```
 *
 * It doesn't say who was paid. The account number is never kept.
 */
object NbgParser : BankNotificationParser {
    override val packages: Set<String> = setOf(SupportedBankApps.NBG)

    private val CHARGED = Regex("^Χρεωθήκατε (${AmountText.PATTERN}) στον? λογαριασμό(?: .*)?$")

    override fun parse(notification: NotificationText): DetectedPayment? =
        notification.lines.firstNotNullOfOrNull { line ->
            CHARGED.matchEntire(line)?.let { accountCharge(it.groupValues[1]) }
        }
}

/** Money the bank took from the account without saying who it went to. */
internal fun accountCharge(amount: String): DetectedPayment? = AmountText.parse(amount)?.let { money ->
    DetectedPayment(
        amount = money.amount,
        currency = money.currency,
        direction = PaymentDirection.OUT,
        payee = null,
        categoryHint = null,
        kind = PaymentKind.ACCOUNT_DEBIT,
    )
}
