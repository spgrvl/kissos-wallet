package com.spgrvl.kissos.transaction

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel

@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.EditTransactionScreen(screen: EditTransactionScreen) {
    val viewModel: EditTransactionViewModel = screenScopedViewModel()
    // False when the screen is only drawn again, e.g. after the app lock screen: nothing restarts
    val opened = remember(screen) { viewModel.onScreenShown(screen) }
    val uiState = viewModel.uiState()

    // Keyed on the screen: the view model is shared, e.g. when opening a duplicate receipt's expense
    LaunchedEffect(screen) {
        if (opened) viewModel.start(screen)
    }

    var onePage by remember(screen) { mutableStateOf(screen.fitsOnePage) }
    val nav = navigation()
    DisposableEffect(screen, onePage) {
        // From everything there is to fill in, back goes to the one page first
        if (screen.fitsOnePage && !onePage) {
            nav.onBackPressed[screen] = {
                onePage = true
                true
            }
        }
        onDispose { nav.onBackPressed.remove(screen) }
    }

    if (onePage) {
        NewTransactionPage(state = uiState, onEvent = viewModel::onEvent, onMore = { onePage = false })
        return
    }

    TransactionDetails(
        screen = screen,
        // The keypad was on the one page
        startNow = opened && !screen.fitsOnePage,
        state = uiState,
        onEvent = viewModel::onEvent,
    )
}

/** A new expense or income that the user types: the others come filled in, or need more than one page has. */
private val EditTransactionScreen.fitsOnePage: Boolean
    get() = initialTransactionId == null && type != TransactionType.TRANSFER &&
        !scanReceipt && receiptQrText == null && detectedPaymentId == null && interestFrom == null
