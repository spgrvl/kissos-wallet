package com.spgrvl.kissos.banknotifications

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import timber.log.Timber

/** Turns the notification listener on and off, and checks and asks for the system's notification access. */
object ListenerAccess {
    private fun component(context: Context): ComponentName =
        ComponentName(context, BankNotificationListener::class.java)

    /** Whether the user granted Kissos notification access in the system settings. */
    fun isGranted(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    /**
     * Enables the listener, which is disabled until the user first turns bank notifications on, so that until
     * then Kissos isn't even listed in the system's notification access settings. Turning them off later is done
     * by the listener itself, which unbinds from the system (see BankNotificationListener).
     */
    fun startListening(context: Context) {
        context.packageManager.setComponentEnabledSetting(
            component(context),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        rebind(context)
    }

    /** Asks the system to run the listener again after it unbound itself, if the user allows it. */
    fun rebind(context: Context) {
        if (isGranted(context)) NotificationListenerService.requestRebind(component(context))
    }

    /**
     * Whether Android may block notification access until the user allows restricted settings in App info. Since
     * Android 13 it does that for apps installed from an APK file, not for those from Google Play or adb.
     */
    fun mayBeRestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val source = try {
            context.packageManager.getInstallSourceInfo(context.packageName).packageSource
        } catch (e: PackageManager.NameNotFoundException) {
            PackageInstaller.PACKAGE_SOURCE_UNSPECIFIED
        }
        return source == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE ||
            source == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE
    }

    /** Kissos's App info page, whose menu has "Allow restricted settings". */
    fun appInfoIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** The system page to grant or revoke Kissos's notification access. */
    fun settingsIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component(context).flattenToString())
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** Opens the system page where the user lets Kissos read notifications, or the list of all such apps. */
internal fun openAccessSettings(context: Context) {
    try {
        context.startActivity(ListenerAccess.settingsIntent(context))
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "No settings page for Kissos's notification access")
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
