package com.spgrvl.kissos.releases

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.resource.ResourceProvider
import com.spgrvl.kissos.ui.ComposeViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.kissosVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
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

    @Composable
    override fun uiState(): ReleasesState {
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

        val releaseInfo = response.map {
            ReleaseInfo(
                releaseName = it.releaseName,
                releaseUrl = it.releaseUrl,
                releaseDate = releasesContentParser.toReleaseDate(it.releaseDate),
                releaseCommits = releasesContentParser.toCommitsList(it.commits),
                // Releases are tagged with the version name, e.g. 2026.12.02.1
                installed = it.releaseName == context.kissosVersion,
            )
        }.toImmutableList()

        releaseState.value = ReleasesState.Success(releasesInfo = releaseInfo)
    }
}
