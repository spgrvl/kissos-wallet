package com.spgrvl.kissos.domain.banknotification

/**
 * A card whose payments are only announced by email, so they're read from the email app's notifications.
 *
 * @param id what stands for the card where a bank app has its package, e.g. in [BankApp.packageName]
 * @param senders the names its emails come from, as an email app shows them
 */
@Suppress("DataClassTypedIDs")
data class EmailCard(val id: String, val name: String, val senders: Set<String>)

object EmailCards {
    const val UP_HELLAS = "email:up-hellas"

    val all: List<EmailCard> = listOf(
        EmailCard(id = UP_HELLAS, name = "Up Hellas", senders = setOf("Up Hellas")),
    )

    fun find(id: String): EmailCard? = all.find { it.id == id }

    fun isEmailCard(id: String): Boolean = find(id) != null

    /** Whether an email from [sender] is the card's; the only thing Kissos looks at in other emails. */
    fun isFrom(cardId: String, sender: String?): Boolean {
        val name = sender?.trim() ?: return false
        return find(cardId)?.senders.orEmpty().any { it.equals(name, ignoreCase = true) }
    }
}

/** Email apps are never read as a bank app would be, only for the cards of [EmailCards]. */
object EmailApps {
    const val GMAIL = "com.google.android.gm"
    const val EM_CLIENT = "com.emclient.mailclient"

    val packages: Set<String> = setOf(
        GMAIL,
        EM_CLIENT,
        "com.google.android.gm.lite",
        "com.microsoft.office.outlook",
        "com.samsung.android.email.provider",
        "com.yahoo.mobile.client.android.mail",
        "ch.protonmail.android",
        "net.thunderbird.android",
        "com.fsck.k9",
        "me.bluemail.mail",
        "com.readdle.spark",
        "com.my.mail",
        "eu.faircode.email",
        "de.gmx.mobile.android.mail",
        "com.easilydo.mail",
        "com.syntomo.email",
        "com.tutao.tutanota",
        "com.zoho.mail",
    )
}
