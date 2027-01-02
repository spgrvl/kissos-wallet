package com.spgrvl.kissos.banknotifications.parse

import java.math.BigDecimal

/**
 * The text of a notification from a bank app the user picked, or of an email about their card. Notifications
 * from other apps are dropped before their text is read, so they never become one of these.
 */
data class NotificationText(
    val title: String?,
    val text: String?,
    /** The whole text when the notification is expanded; [text] can be only its first line. */
    val bigText: String?,
) {
    val lines: List<String>
        get() = (bigText ?: text).orEmpty().lines().map(String::trim).filter(String::isNotEmpty)
}

enum class PaymentDirection { OUT, IN }

enum class PaymentKind {
    /** The payment itself, e.g. a card payment announced as it happens. */
    PAYMENT,

    /**
     * Money taken from the account, announced when it's booked: for a card payment that's a second notification
     * for the same payment, days later; it can also be a payment without the card, e.g. a standing order.
     */
    ACCOUNT_DEBIT,
}

/** A payment as a bank app's notification announced it. */
data class DetectedPayment(
    val amount: BigDecimal,
    /** ISO 4217, e.g. EUR. */
    val currency: String,
    val direction: PaymentDirection,
    /** Who was paid, as the bank names them, e.g. "Test Pharmacy"; null if it doesn't say. */
    val payee: String?,
    /** The bank's own category for the payment, if it shows one, e.g. Revolut's "❤️" for health. */
    val categoryHint: String?,
    val kind: PaymentKind,
)

/** Reads the payments out of one bank app's notifications. */
interface BankNotificationParser {
    /** The app's package names, or the id of the card its emails are about. */
    val packages: Set<String>

    /** @return null for anything that isn't a completed payment, e.g. a declined one, a code or an offer. */
    fun parse(notification: NotificationText): DetectedPayment?
}

object BankNotificationParsers {
    val all: List<BankNotificationParser> = listOf(
        RevolutParser,
        MagentaPayParser,
        EurobankParser,
        N26Parser,
        VivaParser,
        CurveParser,
        NextParser,
        NbgParser,
        PiraeusParser,
        UpHellasParser,
    )

    val supportedPackages: Set<String> = all.flatMap { it.packages }.toSet()

    fun parse(packageName: String, notification: NotificationText): DetectedPayment? =
        all.firstOrNull { packageName in it.packages }?.parse(notification)
}
