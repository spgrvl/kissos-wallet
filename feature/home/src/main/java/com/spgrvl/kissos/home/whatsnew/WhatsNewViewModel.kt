package com.spgrvl.kissos.home.whatsnew

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.data.datastore.KissosDataStore
import com.spgrvl.kissos.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The release notes of the versions the user hasn't seen yet, newest first; empty when there's nothing to show. */
@Immutable
data class WhatsNewState(val notes: ImmutableList<String>)

sealed interface WhatsNewEvent {
    /** Home is showing, in an app whose language is [language] ("el" or "en"). */
    data class Start(val language: String) : WhatsNewEvent
    data object Dismiss : WhatsNewEvent
}

@Stable
@HiltViewModel
class WhatsNewViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val dataStore: KissosDataStore,
) : ComposeViewModel<WhatsNewState, WhatsNewEvent>() {
    private var notes by mutableStateOf<ImmutableList<String>>(persistentListOf())
    private var started = false

    @Composable
    override fun uiState(): WhatsNewState = WhatsNewState(notes)

    override fun onEvent(event: WhatsNewEvent) {
        viewModelScope.launch {
            when (event) {
                is WhatsNewEvent.Start -> start(event.language)
                WhatsNewEvent.Dismiss -> {
                    notes = persistentListOf()
                    markSeen()
                }
            }
        }
    }

    private suspend fun start(language: String) {
        if (started) return
        started = true
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val current = PackageInfoCompat.getLongVersionCode(packageInfo).toInt()
        val lastSeen = dataStore.data.first()[LastSeenKey]
        val folder = "$Folder/${if (language == "el") "el" else "en"}"
        val shown = withContext(Dispatchers.IO) {
            val available = context.assets.list(folder).orEmpty().mapNotNull { it.removeSuffix(".txt").toIntOrNull() }
            whatsNewVersions(
                available = available,
                lastSeen = lastSeen,
                current = current,
                updated = packageInfo.lastUpdateTime > packageInfo.firstInstallTime,
            ).map { version ->
                context.assets.open("$folder/$version.txt").bufferedReader().use { it.readText().trim() }
            }
        }
        if (shown.isEmpty()) markSeen() else notes = shown.toImmutableList()
    }

    private suspend fun markSeen() {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        dataStore.edit { it[LastSeenKey] = PackageInfoCompat.getLongVersionCode(packageInfo).toInt() }
    }

    private companion object {
        const val Folder = "whatsnew"
        val LastSeenKey = intPreferencesKey("whats_new_last_seen_version")
    }
}
