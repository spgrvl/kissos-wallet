package com.spgrvl.kissos.onboarding.steps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.currencyName
import com.spgrvl.kissos.legacy.utils.setStatusBarDarkTextCompat
import com.spgrvl.kissos.onboarding.components.SetupPage
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.modal.CommonCurrencies
import com.spgrvl.kissos.wallet.ui.theme.modal.CurrencyPage
import com.spgrvl.kissos.wallet.ui.theme.modal.CurrencyRow

/** Second setup step: the base currency, or a backup to restore instead of setting up. */
@Composable
fun OnboardingSetCurrency(
    preselectedCurrency: KissosCurrency,
    onRestoreBackup: () -> Unit,
    onSetCurrency: (KissosCurrency) -> Unit,
    modifier: Modifier = Modifier,
) {
    setStatusBarDarkTextCompat(darkText = UI.colors.isLight)

    // Starts again if the preselected currency changes, e.g. after restoring a backup
    var code by remember(preselectedCurrency) { mutableStateOf(preselectedCurrency.code) }
    var showsAll by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]

    Box(modifier.fillMaxSize()) {
        SetupPage(
            step = 2,
            title = stringResource(R.string.onboarding_currency_title),
            description = stringResource(R.string.onboarding_currency_hint),
            buttons = {
                MenuSection(stringResource(R.string.onboarding_used_before), spaceAbove = 12.dp)
                MenuRow(
                    icon = R.drawable.ic_vue_security_shield,
                    title = stringResource(R.string.onboarding_bring_back),
                    description = stringResource(R.string.onboarding_bring_back_hint),
                    onClick = onRestoreBackup,
                )
                MainButton(
                    text = stringResource(R.string.next),
                    onClick = { onSetCurrency(KissosCurrency.fromCode(code) ?: preselectedCurrency) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("currency_next"),
                )
            },
        ) {
            val shown = if (code in CommonCurrencies) CommonCurrencies else listOf(code) + CommonCurrencies
            shown.forEach {
                CurrencyRow(
                    code = it,
                    name = currencyName(it, locale),
                    selected = it == code,
                    onClick = { code = it },
                )
            }
            MenuRow(
                icon = R.drawable.ic_search,
                title = stringResource(R.string.another_currency),
                description = stringResource(R.string.another_currency_hint),
                onClick = { showsAll = true },
            )
        }
        if (showsAll) {
            CurrencyPage(selected = code, onBack = { showsAll = false }, onPick = { code = it })
        }
    }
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
