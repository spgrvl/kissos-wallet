package com.spgrvl.kissos.wallet.ui.applocked

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.hasLockScreen
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

@SuppressLint("ComposeModifierMissing")
@Composable
@Suppress("LongMethod", "FunctionNaming")
fun BoxWithConstraintsScope.AppLockedScreen(
    onShowOSBiometricsModal: () -> Unit,
    onContinueWithoutAuthentication: () -> Unit
) {
    val latestOnContinueWithoutAuthentication by rememberUpdatedState(onContinueWithoutAuthentication)
    val latestOnShowOSBiometricsModal by rememberUpdatedState(onShowOSBiometricsModal)
    val context = LocalContext.current
    val unlock = {
        osAuthentication(
            context = context,
            onShowOSBiometricsModal = latestOnShowOSBiometricsModal,
            onContinueWithoutAuthentication = latestOnContinueWithoutAuthentication
        )
    }
    // The phone's own window opens by itself
    LaunchedEffect(Unit) { unlock() }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            Box(
                modifier = Modifier.size(104.dp).background(UI.colors.primaryTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(48.dp),
                    painter = painterResource(R.drawable.ic_vue_security_lock),
                    contentDescription = null,
                    tint = UI.colors.primary,
                )
            }
            Text(
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                text = stringResource(R.string.kissos_is_locked),
                style = UI.typo.h2.style(fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            )
            QuietText(stringResource(R.string.locked_why))
        }
        MainButton(text = stringResource(R.string.unlock), onClick = unlock)
        QuietText(stringResource(R.string.unlock_how), Modifier.padding(top = 10.dp, bottom = 20.dp))
    }
}

@Composable
@Suppress("FunctionNaming")
private fun QuietText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = UI.typo.nB2.style(
            color = secondaryTextColor,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
    )
}

private fun osAuthentication(
    context: Context,
    onShowOSBiometricsModal: () -> Unit,
    onContinueWithoutAuthentication: () -> Unit
) {
    if (hasLockScreen(context)) {
        onShowOSBiometricsModal()
    } else {
        onContinueWithoutAuthentication()
    }
}

@Preview
@Composable
@Suppress("FunctionNaming", "UnusedPrivateMember")
private fun Preview_Locked() {
    KissosWalletPreview {
        AppLockedScreen(
            onContinueWithoutAuthentication = {},
            onShowOSBiometricsModal = {}
        )
    }
}
