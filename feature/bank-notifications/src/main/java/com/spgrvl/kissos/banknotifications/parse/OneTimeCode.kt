package com.spgrvl.kissos.banknotifications.parse

/**
 * Whether a notification gives a one-time code, which must never be saved: it talks about a code, signing in or
 * approving something, and has a number that looks like a code ("481920", "123 456").
 *
 * It's better to miss a notification that was useful than to save a code.
 */
object OneTimeCode {
    private const val CURRENCY = "(?:[€$£]|(?:eur|usd|gbp)\\b)"

    /** Without accents and in lower case, as [plain] leaves them. */
    private val ABOUT_CODE = Regex(
        listOf(
            "κωδικ", "\\botp\\b", "\\bpin\\b", "\\b(?:pass)?code\\b",
            "συνδεσ", "συνδεθ", "επιβεβαιω", "εγκρι",
            "\\bconfirm", "\\bapprov", "\\bverif", "\\b(?:log|sign) ?in\\b",
        ).joinToString("|")
    )

    /** "2 ιαν 2027": its year isn't a code. Dates with only numbers are left out by [CODE]. */
    private val DATE = Regex("(?<!\\d)\\d{1,2} \\p{L}{3,}\\.? \\d{4}(?!\\d)")

    /** Not part of a longer number, an amount, a date or a card's last digits ("*1234"). */
    private val CODE = Regex(
        "(?<![\\d*€$£])(?<!\\d[.,/-])(?<![€$£] )(?<!(?:eur|usd|gbp) ?)" +
            "(?:\\d{4,8}|\\d{3}[ -]\\d{3,4})" +
            "(?!\\d|[.,/-]\\d| ?$CURRENCY)"
    )

    fun matches(notification: NotificationText): Boolean {
        val text = notification.plain()
        return ABOUT_CODE.containsMatchIn(text) && CODE.containsMatchIn(text.replace(DATE, " "))
    }
}
