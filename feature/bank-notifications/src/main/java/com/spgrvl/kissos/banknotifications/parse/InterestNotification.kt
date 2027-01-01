package com.spgrvl.kissos.banknotifications.parse

import com.spgrvl.kissos.domain.banknotification.SupportedBankApps

/**
 * National Bank of Greece's two apps announce that they paid interest, but not how much:
 *
 * ```
 * Μόλις πιστώθηκαν οι τόκοι σας!
 * Ka-ching! Μόλις μπήκαν οι τόκοι σου
 * ```
 */
object InterestNotification {
    private val packages = SupportedBankApps.ofSameBank(SupportedBankApps.NBG)
    private val PAID = Regex("Μόλις (?:πιστώθηκαν|μπήκαν) οι τόκοι σ(?:ας|ου)")

    fun matches(packageName: String, notification: NotificationText): Boolean =
        packageName in packages && PAID.containsMatchIn(notification.title.orEmpty())
}
