package com.spgrvl.kissos.transactions

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.utils.setStatusBarDarkTextCompat
import com.spgrvl.kissos.navigation.TransactionsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.modal.QuestionModal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
fun BoxWithConstraintsScope.TransactionsScreen(screen: TransactionsScreen) {
    val viewModel: TransactionsViewModel = screenScopedViewModel()

    val nav = navigation()
    val uiState = viewModel.uiState()

    val view = LocalView.current
    // The theme can be Auto, so ask the colours whether it's light
    val lightTheme by rememberUpdatedState(UI.colors.isLight)
    LaunchedEffect(Unit) {
        viewModel.start(screen)

        nav.onBackPressed[screen] = {
            setStatusBarDarkTextCompat(
                view = view,
                darkText = lightTheme
            )
            false
        }
    }

    if (screen.accountId != null) {
        AccountDetails(screen = screen, state = uiState, onEvent = viewModel::onEvent)
    } else {
        CategoryDetails(screen = screen, state = uiState, onEvent = viewModel::onEvent)
    }
}

@Composable
internal fun BoxWithConstraintsScope.DeleteModals(
    deleteModal1Visible: Boolean,
    setDeleteModal1Visible: (Boolean) -> Unit,
    account: Account?,
    category: Category?,
    updateAccountNameConfirmation: (String) -> Unit,
    enableDeletionButton: Boolean,
    transactionCount: Int,
    onDelete: () -> Unit,
    skipAllModalVisible: Boolean,
    onSkipAllModalVisible: (Boolean) -> Unit,
    onSkipAllTransactions: (List<Transaction>) -> Unit,
    overdue: ImmutableList<Transaction> = persistentListOf(),
) {
    if (deleteModal1Visible) {
        DeletePage(
            account = account,
            category = category,
            transactionCount = transactionCount,
            canDelete = enableDeletionButton,
            onType = updateAccountNameConfirmation,
            onBack = {
                updateAccountNameConfirmation("")
                setDeleteModal1Visible(false)
            },
            onDelete = {
                onDelete()
                updateAccountNameConfirmation("")
                setDeleteModal1Visible(false)
            },
        )
    }
    QuestionModal(
        visible = skipAllModalVisible,
        title = stringResource(R.string.confirm_skip_all),
        description = stringResource(R.string.confirm_skip_all_description),
        yes = stringResource(R.string.skip_them),
        no = stringResource(R.string.keep_those),
        dismiss = { onSkipAllModalVisible(false) },
    ) {
        onSkipAllTransactions(overdue)
        onSkipAllModalVisible(false)
    }
}
