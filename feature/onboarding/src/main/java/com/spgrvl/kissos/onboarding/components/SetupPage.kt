package com.spgrvl.kissos.onboarding.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle

private const val StepsCount = 3

/** One question of the setup, with its [buttons] always in sight. [step] counts from 1, the welcome page. */
@Suppress("LongParameterList")
@Composable
fun SetupPage(
    step: Int,
    title: String,
    description: String,
    buttons: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val nav = navigation()
    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PageTitle(title)
            Text(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp),
                text = stringResource(R.string.onboarding_step, step, StepsCount),
                style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
            )
            PageText(description, Modifier.padding(bottom = 12.dp))
            content()
        }
        HorizontalDivider(color = UI.colors.medium)
        buttons()
    }
}
