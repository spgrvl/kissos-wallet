package com.spgrvl.kissos.main

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.home.HomeTab
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.MainTab
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.navigation.AddScreen
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.MainScreen
import com.spgrvl.kissos.navigation.navigation

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.MainScreen(screen: MainScreen) {
    val viewModel: MainViewModel = viewModel()

    onScreenStart {
        viewModel.start(screen)
    }

    val kissosContext = kissosWalletCtx()
    UI(
        screen = screen,
        tab = kissosContext.mainTab,
        selectTab = viewModel::selectTab,
    )
}

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
private fun BoxWithConstraintsScope.UI(
    screen: MainScreen,
    tab: MainTab,

    selectTab: (MainTab) -> Unit,
) {
    when (tab) {
        MainTab.HOME -> HomeTab()
        MainTab.MORE -> MoreTab()
    }

    val nav = navigation()
    BottomBar(
        tab = tab,
        selectTab = selectTab,

        onAdd = { nav.navigateTo(AddScreen) },
        onAddDirectly = { type ->
            nav.navigateTo(EditTransactionScreen(initialTransactionId = null, type = type))
        },
    )
}

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Preview
@Composable
private fun PreviewMainScreen() {
    KissosWalletPreview {
        UI(
            screen = MainScreen,
            tab = MainTab.HOME,
            selectTab = {},
        )
    }
}
