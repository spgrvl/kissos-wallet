package com.spgrvl.kissos.onboarding.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.legacy.KissosWalletComponentPreview
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.wallet.ui.theme.Orange
import com.spgrvl.kissos.wallet.ui.theme.components.BackButton

private const val StepsCount = 3

/** Back button and progress. [step] counts from 0, the welcome screen. */
@Composable
fun OnboardingToolbar(
    step: Int,
    modifier: Modifier = Modifier,
) {
    val nav = navigation()
    OnboardingToolbar(step = step, onBack = { nav.onBackPressed() }, modifier = modifier)
}

@Composable
private fun OnboardingToolbar(
    step: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 32.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onClick = onBack)
        Spacer(Modifier.width(16.dp))
        Spacer(Modifier.weight(1f))
        OnboardingProgressSlider(
            selectedStep = step,
            stepsCount = StepsCount,
            selectedColor = Orange,
        )
    }
}

@Preview
@Composable
private fun Preview() {
    KissosWalletComponentPreview {
        OnboardingToolbar(step = 1, onBack = {})
    }
}
