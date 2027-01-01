package com.spgrvl.kissos.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/** A home-screen widget: it lays itself out for the size it has, and loads its data at every update. */
abstract class KissosWidget<T> : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    protected abstract suspend fun load(context: Context): T

    @Composable
    protected abstract fun Content(data: T)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val updates = WidgetUpdates.of(javaClass)
        val first = Loaded(updates.value, load(context))
        provideContent {
            // Glance keeps a widget running for a while: an update then only gets here
            val update by updates.collectAsState()
            val loaded by produceState(first, update) {
                if (update != value.update) value = Loaded(update, load(context))
            }
            key(loaded.update) { Content(loaded.data) }
        }
    }

    private class Loaded<T>(val update: Int, val data: T)
}

abstract class KissosWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdates.of(glanceAppWidget.javaClass).update { it + 1 }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }
}

/** How many times each widget was asked to update. */
private object WidgetUpdates {
    private val counts = ConcurrentHashMap<Class<*>, MutableStateFlow<Int>>()

    fun of(widget: Class<*>): MutableStateFlow<Int> = counts.getOrPut(widget) { MutableStateFlow(0) }
}
