package com.spgrvl.kissos.disclaimer

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.component.KissosPrivacyPolicyUrl
import com.spgrvl.kissos.ui.component.TermsOfUseParagraphs
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

@Composable
fun DisclaimerScreenImpl() {
    val viewModel: DisclaimerViewModel = viewModel()
    DisclaimerScreenUi(viewState = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
internal fun DisclaimerScreenUi(
    viewState: DisclaimerViewState,
    onEvent: (DisclaimerViewEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        if (viewState.accepted) {
            KissosToolbar(onBack = { onEvent(DisclaimerViewEvent.OnBackClick) }, paddingBottom = 8.dp)
        } else {
            Spacer(Modifier.height(16.dp))
        }
        LazyColumn(Modifier.weight(1f).testTag("terms")) {
            item { PageTitle(stringResource(R.string.agreement_title)) }
            item { PageText(stringResource(R.string.agreement_intro), Modifier.padding(bottom = 8.dp)) }
            items(Terms) { TermRow(it) }
            item {
                MenuRow(
                    icon = R.drawable.ic_vue_location_global,
                    title = stringResource(R.string.privacy_policy),
                    onClick = { uriHandler.openUri(KissosPrivacyPolicyUrl) },
                )
            }
        }
        if (!viewState.accepted) {
            MainButton(
                text = stringResource(R.string.agreement_accept),
                onClick = { onEvent(DisclaimerViewEvent.OnAgreeClick) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("accept_terms"),
            )
        }
    }
}

private data class Term(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val text: Int)

/** In the order of [TermsOfUseParagraphs]. */
private val Terms = listOf(
    R.drawable.ic_vue_support_star to R.string.agreement_as_is_title,
    R.drawable.ic_vue_security_lock to R.string.agreement_data_title,
    R.drawable.ic_vue_money_receipt_items to R.string.agreement_accuracy_title,
    R.drawable.ic_vue_security_shield to R.string.agreement_liability_title,
).zip(TermsOfUseParagraphs) { (icon, title), text -> Term(icon = icon, title = title, text = text) }

@Composable
private fun TermRow(term: Term) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(22.dp),
                painter = painterResource(term.icon),
                contentDescription = null,
                tint = UI.colors.pureInverse,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                modifier = Modifier.semantics { heading() },
                text = stringResource(term.title),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(term.text),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    .copy(fontSize = 14.sp)
            )
        }
    }
}
