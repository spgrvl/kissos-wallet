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

    val packages: Set<String> = setOf(REVOLUT, MAGENTA_PAY, EUROBANK)

    private val names = mapOf(REVOLUT to "Revolut", MAGENTA_PAY to "Magenta Pay", EUROBANK to "Eurobank")

    /** The app's name as the phone shows it; once it's uninstalled, its known name or else its package. */
    fun label(context: Context, packageName: String): String = try {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        names[packageName] ?: packageName
    }

    /** The supported apps installed on this phone; visible to Kissos through its launcher `<queries>`. */
    fun installed(context: Context): List<String> =
        packages.filter { context.packageManager.getLaunchIntentForPackage(it) != null }
}
