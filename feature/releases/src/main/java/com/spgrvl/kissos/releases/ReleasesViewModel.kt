package com.spgrvl.kissos.releases

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.resource.ResourceProvider
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.kissosVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

@Stable
@HiltViewModel
class ReleasesViewModel @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val releasesDataSource: ReleasesDataSource,
    private val releasesContentParser: ReleasesContentParser,
    private val resourceProvider: ResourceProvider,
) : ComposeViewModel<ReleasesState, ReleasesEvent>() {
    private val loadingMessage = resourceProvider.getString(R.string.loading)
    private val releaseState = mutableStateOf<ReleasesState>(
        ReleasesState.Loading(loadingMessage)
    )

    /** The app's language, "el" or anything else for English, for the notes bundled in the app. */
    private var language = ""

    @Composable
    override fun uiState(): ReleasesState {
        language = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]?.language.orEmpty()
        LaunchedEffect(Unit) {
            fetchReleaseInfo()
        }

        return releaseState.value
    }

    override fun onEvent(event: ReleasesEvent) {
        when (event) {
            ReleasesEvent.OnTryAgainClick -> onTryAgainClick()
        }
    }

    private fun onTryAgainClick() {
        releaseState.value = ReleasesState.Loading(loadingMessage)

        viewModelScope.launch {
            fetchReleaseInfo()
        }
    }

    private suspend fun fetchReleaseInfo() {
        val response = releasesDataSource.fetchReleaseInfo()

        if (response == null) {
            releaseState.value = ReleasesState.Error(resourceProvider.getString(R.string.error))
            return
        }

        val releaseInfo = withContext(Dispatchers.IO) {
            response.map {
                ReleaseInfo(
                    releaseName = it.releaseName,
                    releaseUrl = it.releaseUrl,
                    releaseDate = releasesContentParser.toReleaseDate(it.releaseDate),
                    releaseCommits = bundledNotes(it.title) ?: releasesContentParser.toCommitsList(it.commits),
                    // Releases are tagged with the version name, e.g. 2026.12.02.1
                    installed = it.releaseName == context.kissosVersion,
                )
            }.toImmutableList()
        }

        releaseState.value = ReleasesState.Success(releasesInfo = releaseInfo)
    }

    /**
     * The release's notes in the app's language, as bundled for "What's new", found by the version code in
     * the release's title, e.g. "2026.12.04.1 (226)". Null for releases without bundled notes, such as one
     * newer than this app, whose English notes from GitHub are shown instead.
     */
    private fun bundledNotes(title: String?): ImmutableList<String>? {
        val code = title?.let { VersionCode.find(it) }?.groupValues?.get(1) ?: return null
        val folder = if (language == "el") "whatsnew/el" else "whatsnew/en"
        return try {
            context.assets.open("$folder/$code.txt").bufferedReader().use { it.readLines() }
                .map { it.trim().removePrefix("•").trim() }
                .filter { it.isNotEmpty() }
                .toImmutableList()
                .takeIf { it.isNotEmpty() }
        } catch (e: IOException) {
            null
        }
    }

    private companion object {
        val VersionCode = Regex("""\((\d+)\)\s*$""")
    }
}
