package com.spgrvl.kissos.banknotifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.BankCardSetupScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.Loading
import java.util.UUID

enum class SetupStep { PROMISE, EMAIL_APP, ACCOUNT, ACCESS, READY }

/** One question at a time: what Kissos reads, which email app, where the expenses go, and Android's permission. */
@Composable
fun BankCardSetupScreen(screen: BankCardSetupScreen) {
    val viewModel: BankNotificationsViewModel = screenScopedViewModel()
    CheckAccessOnResume(viewModel::onEvent)
    UI(cardId = screen.cardId, state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
private fun UI(
    cardId: String,
    state: BankNotificationsState,
    onEvent: (BankNotificationsEvent) -> Unit,
) {
    val nav = navigation()
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(SetupStep.PROMISE) }
    var helping by rememberSaveable { mutableStateOf(false) }
    var emailApp by rememberSaveable { mutableStateOf<String?>(null) }
    val card = state.card(cardId) ?: state.unsupported(cardId)
    val openAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Kissos's own notifications are optional: the payments also wait inside the app
        openAccessSettings(context)
    }
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val notificationsAllowed = notificationsAllowed(context)

    fun setUp(account: UUID?) {
        onEvent(BankNotificationsEvent.SetUpCard(cardId, emailApp, account))
        step = if (state.accessGranted) SetupStep.READY else SetupStep.ACCESS
        if (state.accessGranted && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun afterEmailApp() {
        if (card?.supported == false) setUp(account = null) else step = SetupStep.ACCOUNT
    }

    fun back() {
        val previous = step.previous(askedEmailApp = card?.byEmail == true && state.emailApps.size != 1)
        if (previous == null) nav.back() else step = previous
    }

    LaunchedEffect(step, state.accessGranted) {
        if (step == SetupStep.ACCESS && state.accessGranted) step = SetupStep.READY
    }
    // The help page closes itself
    BackHandler(enabled = !helping, onBack = ::back)

    SetupPage(
        step = step,
        card = card,
        state = state,
        actions = SetupActions(
            onBack = ::back,
            onLeave = { nav.back() },
            onPromise = {
                emailApp = state.emailApps.singleOrNull()?.packageName.takeIf { card?.byEmail == true }
                if (card?.byEmail == true && emailApp == null) step = SetupStep.EMAIL_APP else afterEmailApp()
            },
            onEmailApp = {
                emailApp = it
                afterEmailApp()
            },
            onAccount = ::setUp,
            onOpenAccess = {
                if (notificationsAllowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    openAccessSettings(context)
                } else {
                    openAccess.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onNoPayments = { helping = true },
        ),
    )
    card?.takeIf { helping }?.let { NoPaymentsPage(card = it, onBack = { helping = false }) }
}

private fun notificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private class SetupActions(
    val onBack: () -> Unit,
    val onLeave: () -> Unit,
    val onPromise: () -> Unit,
    val onEmailApp: (String) -> Unit,
    val onAccount: (UUID?) -> Unit,
    val onOpenAccess: () -> Unit,
    val onNoPayments: () -> Unit,
)

@Composable
private fun SetupPage(step: SetupStep, card: BankCardUi?, state: BankNotificationsState, actions: SetupActions) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = actions.onBack)
        if (card == null) {
            Loading()
            return@Column
        }
        when (step) {
            SetupStep.PROMISE -> PromiseStep(card, onContinue = actions.onPromise, onLater = actions.onLeave)
            SetupStep.EMAIL_APP -> EmailAppStep(card, state.emailApps, onContinue = actions.onEmailApp)
            SetupStep.ACCOUNT -> AccountStep(card, state.accounts, onContinue = actions.onAccount)
            SetupStep.ACCESS -> AccessStep(state, onOpen = actions.onOpenAccess)
            SetupStep.READY -> ReadyStep(card, onDone = actions.onLeave, onNoPayments = actions.onNoPayments)
        }
    }
}

/** Once the card is set up there's nothing to go back to: the rest is changed in its page. */
private fun SetupStep.previous(askedEmailApp: Boolean): SetupStep? = when (this) {
    SetupStep.EMAIL_APP -> SetupStep.PROMISE
    SetupStep.ACCOUNT -> if (askedEmailApp) SetupStep.EMAIL_APP else SetupStep.PROMISE
    SetupStep.PROMISE, SetupStep.ACCESS, SetupStep.READY -> null
}

/** An app Kissos can't read yet, which the user adds to send us an example. */
private fun BankNotificationsState.unsupported(id: String): BankCardUi? =
    unsupportedApps?.find { it.packageName == id }?.let {
        newCard(id = id, name = it.label).copy(supported = false)
    }

@Preview
@Composable
private fun PreviewPromise() {
    BankCardSetupUiTest(dark = false, step = SetupStep.PROMISE)
}

@Preview
@Composable
private fun PreviewAccount() {
    BankCardSetupUiTest(dark = false, step = SetupStep.ACCOUNT)
}

/** For screenshot tests. */
@Composable
internal fun BankCardSetupUiTest(dark: Boolean, step: SetupStep) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        SetupPage(
            step = step,
            card = previewState.card("up"),
            state = previewState,
            actions = SetupActions({}, {}, {}, {}, {}, {}, {}),
        )
    }
}
