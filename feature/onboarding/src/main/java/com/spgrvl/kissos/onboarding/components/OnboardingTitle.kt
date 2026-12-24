package com.spgrvl.kissos.onboarding.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.wallet.ui.theme.Gray

/** A step's question and one line on what the answer is for. */
@Composable
fun OnboardingTitle(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = 32.dp)) {
        Text(
            text = title,
            style = UI.typo.h2.style(fontWeight = FontWeight.Black),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = UI.typo.b2.style(fontWeight = FontWeight.Medium, color = Gray),
        )
    }
}
