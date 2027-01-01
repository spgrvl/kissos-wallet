package com.spgrvl.kissos.domain.banknotification

import android.content.Context
import android.content.pm.PackageManager

/**
 * The bank apps whose payment notifications Kissos can read. Here rather than with the parsers, so that
 * other screens (e.g. Home) can suggest the feature to people who have one of them.
 */
object SupportedBankApps {
    const val REVOLUT = "com.revolut.revolut"
    const val MAGENTA_PAY = "gr.payzy"
    const val EUROBANK = "com.EurobankEFG"
    const val N26 = "de.number26.android"
    const val VIVA = "com.vivawallet.business"
    const val CURVE = "com.imaginecurve.curve.prd"
    const val NEXT = "gr.nbg.socialpay"
    const val NBG = "mbanking.NBG"
    const val PIRAEUS = "gr.winbank.mobile.redesign"

    val packages: Set<String> = setOf(REVOLUT, MAGENTA_PAY, EUROBANK, N26, VIVA, CURVE, NEXT, NBG, PIRAEUS)

    /** National Bank of Greece's two apps: a charge or interest on an account is announced by both. */
    private val nationalBank = setOf(NEXT, NBG)

    private val names = mapOf(
        REVOLUT to "Revolut",
        MAGENTA_PAY to "Magenta Pay",
        EUROBANK to "Eurobank",
        N26 to "N26",
        VIVA to "Viva",
        CURVE to "Curve",
        NEXT to "Next",
        NBG to "NBG Mobile Banking",
        PIRAEUS to "Piraeus",
    ) + EmailCards.all.associate { it.id to it.name }

    /** The apps of the same bank, with [packageName] itself. */
    fun ofSameBank(packageName: String): Set<String> =
        if (packageName in nationalBank) nationalBank else setOf(packageName)

    /** The app's known name, for one that isn't installed. */
    fun name(packageName: String): String = names[packageName] ?: packageName

    /** The app's name as the phone shows it; once it's uninstalled, its known name or else its package. */
    fun label(context: Context, packageName: String): String = try {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        name(packageName)
    }

    /** The supported apps installed on this phone; visible to Kissos through its launcher `<queries>`. */
    fun installed(context: Context): List<String> =
        packages.filter { context.packageManager.getLaunchIntentForPackage(it) != null }
}
