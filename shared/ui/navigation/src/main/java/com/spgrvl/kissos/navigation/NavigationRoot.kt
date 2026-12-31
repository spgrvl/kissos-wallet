package com.spgrvl.kissos.navigation

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

@SuppressLint("ComposeCompositionLocalUsage")
private val LocalNavigation = compositionLocalOf<Navigation> { error("No LocalNavigation") }

@Composable
fun NavigationRoot(
    navigation: Navigation,
    navGraph: @Composable (screen: Screen?) -> Unit
) {
    CompositionLocalProvider(
        LocalNavigation provides navigation,
    ) {
        val viewModelStore = LocalViewModelStoreOwner.current
        DisposableEffect(navigation.currentScreen) {
            onDispose {
                // Destroy viewModels only for non-legacy screens
                if (navigation.lastScreen?.isLegacy == false) {
                    viewModelStore?.viewModelStore?.clear()
                }
            }
        }
        PageWithState(navigation, navGraph)
    }
}

/** Going back to a page finds it as it was, e.g. scrolled to the same place. */
@Composable
private fun PageWithState(navigation: Navigation, navGraph: @Composable (screen: Screen?) -> Unit) {
    val visitId = navigation.currentVisitId
    if (visitId == null) {
        navGraph(null)
        return
    }
    val states = rememberSaveableStateHolder()
    // The key keeps a page from reusing parts of the one before it: lists then stayed without their rows
    key(visitId) {
        states.SaveableStateProvider(visitId) {
            navGraph(navigation.currentScreen)
        }
    }
    DisposableEffect(visitId) {
        onDispose {
            val isLeft = navigation.currentVisitId != visitId && !navigation.isInBackStack(visitId)
            if (isLeft) states.removeState(visitId)
        }
    }
}

@Composable
fun navigation(): Navigation {
    return LocalNavigation.current
}

/**
 * Provides a [ViewModel] instance scoped the screen's life.
 * When the user navigates away from the screen all screen scoped
 * viewModels are destroyed.
 * Does not apply for legacy screens.
 */
@Composable
inline fun <reified T : ViewModel> screenScopedViewModel(
    factory: ViewModelProvider.Factory? = null
): T {
    val viewModelStoreOwner = LocalViewModelStoreOwner.current
    requireNotNull(viewModelStoreOwner) { "No ViewModelStoreOwner provided" }
    val viewModelProvider = factory?.let {
        ViewModelProvider(viewModelStoreOwner, it)
    } ?: ViewModelProvider(viewModelStoreOwner)
    return viewModelProvider[T::class.java]
}
