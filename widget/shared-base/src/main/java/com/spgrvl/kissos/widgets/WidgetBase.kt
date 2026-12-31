package com.spgrvl.kissos.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetBase {
    /** Draws [widget] again wherever it's on the home screen. */
    fun updateBroadcast(context: Context, widget: Class<*>) {
        val ids = AppWidgetManager.getInstance(context)
            ?.getAppWidgetIds(ComponentName(context, widget))
            ?.takeIf { it.isNotEmpty() }
            ?: return
        context.sendBroadcast(
            Intent(context, widget)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        )
    }
}
