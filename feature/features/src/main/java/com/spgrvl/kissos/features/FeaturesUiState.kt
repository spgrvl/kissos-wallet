package com.spgrvl.kissos.features

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableSet

@Immutable
data class FeaturesUiState(
    /** The keys of the settings that are on. */
    val enabled: ImmutableSet<String>,
)
