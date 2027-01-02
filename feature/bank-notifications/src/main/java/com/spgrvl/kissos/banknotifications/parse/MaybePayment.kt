package com.spgrvl.kissos.banknotifications.parse

import java.text.Normalizer

/**
 * Whether a notification that no parser understood may be about money that was spent: it has an amount, and doesn't
 * look like a code, an offer, money in or a payment that didn't go through.
 */
object MaybePayment {
    private const val CURRENCY = "(?:[€$£]|\\b(?:EUR|USD|GBP)\\b)"
    private val AMOUNT = Regex("$CURRENCY\\s?\\d|\\d\\s?$CURRENCY", RegexOption.IGNORE_CASE)

    /** "EUR balance: €136.24", "Νέο υπόλοιπο: 100,00 EUR". */
    private val BALANCE = Regex("(?:balance|υπολοιπο)[^\\d\\n]{0,20}[\\d.,]+\\s?$CURRENCY?", RegexOption.IGNORE_CASE)

    /** Without accents, as [plain] leaves them. Some Java versions don't know a `\b` next to a Greek letter. */
    private val OTHER = Regex(
        listOf(
            // Codes and approvals
            "κωδικο", "\\botp\\b", "\\bcode\\b", "εγκριν", "επιβεβαιωσ", "\\bapprove\\b", "\\bconfirm\\b",
            "\\baccept\\b",
            // Didn't go through
            "απορριφθ", "απετυχ", "αποτυχ", "ανεπαρκ", "δεν (?:εκτελεσ|ολοκληρω|πραγματοποιη|εγκριθ)", "ακυρωθ",
            "declined", "rejected", "failed", "insufficient", "cancell?ed",
            // Offers and summaries
            "κερδισ", "προσφορ", "εκπτωσ", "κουπον", "δωρο", "cashback", "\\boffer", "discount", "\\bwin\\b",
            "voucher", "last (?:week|month)",
            // Money in
            "πιστωθ", "πιστωσ", "(?<!\\p{L})ελαβ", "λαβατε", "επιστροφ", "received", "refund", "sent you", "credited",
        ).joinToString("|"),
        RegexOption.IGNORE_CASE,
    )

    fun matches(notification: NotificationText): Boolean {
        val text = notification.plain()
        return AMOUNT.containsMatchIn(text.replace(BALANCE, " ")) && !OTHER.containsMatchIn(text)
    }
}

private val ACCENTS = Regex("\\p{Mn}+")

/** All its text, without accents and in lower case. */
internal fun NotificationText.plain(): String =
    Normalizer.normalize((listOfNotNull(title) + lines).joinToString("\n"), Normalizer.Form.NFD)
        .replace(ACCENTS, "")
        .lowercase()
