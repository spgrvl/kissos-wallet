package com.spgrvl.kissos.banknotifications

import com.spgrvl.kissos.domain.banknotification.EmailCards
import com.spgrvl.kissos.domain.banknotification.EmailSource

/** What the user lets Kissos read: decides whether a notification may be read, and which card it's for. */
internal class NotificationSources(
    /** The bank apps, each with when its notifications are read from. */
    val apps: Map<String, Long>,
    val emails: List<EmailSource>,
) {
    /**
     * @param sender reads who an email is from. Only called for the user's email app, and nothing else in the
     * notification is read unless it's from one of the user's cards.
     * @return the bank app's package or the card's id, or null if the notification must be left alone.
     */
    fun sourceOf(packageName: String, postTime: Long, sender: () -> String?): String? {
        val appReadFrom = apps[packageName]
        return if (appReadFrom != null) {
            packageName.takeIf { postTime >= appReadFrom }
        } else {
            emails.filter { it.emailApp == packageName && postTime >= it.readFrom }
                .takeIf { it.isNotEmpty() }
                ?.let { cards ->
                    val from = sender()
                    cards.find { EmailCards.isFrom(it.cardId, from) }?.cardId
                }
        }
    }

    companion object {
        val None = NotificationSources(emptyMap(), emptyList())
    }
}
