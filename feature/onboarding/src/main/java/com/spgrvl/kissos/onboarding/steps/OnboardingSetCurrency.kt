package com.spgrvl.kissos.onboarding.steps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.setStatusBarDarkTextCompat
import com.spgrvl.kissos.onboarding.components.OnboardingTitle
import com.spgrvl.kissos.onboarding.components.OnboardingToolbar
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.ui.theme.GradientKissos
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.CurrencyPicker
import com.spgrvl.kissos.wallet.ui.theme.components.OnboardingButton

/** Second setup step: the base currency, or a backup to restore instead of setting up. */
@Composable
fun OnboardingSetCurrency(
    preselectedCurrency: KissosCurrency,
    onRestoreBackup: () -> Unit,
    onSetCurrency: (KissosCurrency) -> Unit,
    modifier: Modifier = Modifier,
) {
    setStatusBarDarkTextCompat(darkText = UI.colors.isLight)

    var currency by remember(preselectedCurrency) { mutableStateOf(preselectedCurrency) }
    val keyboard = LocalSoftwareKeyboardController.current
    var keyboardVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        OnboardingToolbar(step = 1)

        if (!keyboardVisible) {
            Spacer(Modifier.height(24.dp))
            OnboardingTitle(
                title = stringResource(R.string.onboarding_currency_title),
                description = stringResource(R.string.onboarding_currency_hint),
            )
        }

        Spacer(Modifier.height(24.dp))

        // Starts again if the preselected currency changes, e.g. after restoring a backup
        key(preselectedCurrency) {
            CurrencyPicker(
                modifier = Modifier.weight(1f),
                initialSelectedCurrency = null,
                preselectedCurrency = preselectedCurrency,
                includeKeyboardShownInsetSpacer = true,
                lastItemSpacer = 24.dp,
                onKeyboardShown = { keyboardShown ->
                    keyboardVisible = keyboardShown
                }
            ) {
                currency = it
                // Shows the Next button again after a search
                keyboard?.hide()
            }
        }

        Spacer(Modifier.height(12.dp))
        OnboardingButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            text = stringResource(R.string.next),
            textColor = White,
            backgroundGradient = GradientKissos,
            hasNext = true,
            enabled = true
        ) {
            onSetCurrency(currency)
        }
        RestoreBackupLink(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            onClick = onRestoreBackup,
        )
    }
}

@Composable
private fun RestoreBackupLink(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .clip(UI.shapes.rFull)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        text = stringResource(R.string.onboarding_restore_backup),
        style = UI.typo.b2.style(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        ).copy(textDecoration = TextDecoration.Underline)
    )
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        OnboardingSetCurrency(
            preselectedCurrency = KissosCurrency.getDefault(),
            onRestoreBackup = {},
            onSetCurrency = {},
        )
    }
}
