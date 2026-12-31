package com.spgrvl.kissos.wallet.ui.theme.components

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.component.KissosPrivacyPolicyUrl
import com.spgrvl.kissos.ui.component.TermsOfUseParagraphs

/** The terms of use, in the language of [strings]: the setup shows them before that language is applied. */
@Composable
fun TermsList(strings: Resources, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    LazyColumn(modifier.testTag("terms")) {
        item { PageTitle(strings.getString(R.string.agreement_title)) }
        item { PageText(strings.getString(R.string.agreement_intro), Modifier.padding(bottom = 8.dp)) }
        items(Terms) { TermRow(it, strings) }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_location_global,
                title = strings.getString(R.string.privacy_policy),
                onClick = { uriHandler.openUri(KissosPrivacyPolicyUrl) },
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
private fun TermRow(term: Term, strings: Resources) {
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
                text = strings.getString(term.title),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = strings.getString(term.text),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    .copy(fontSize = 14.sp)
            )
        }
    }
}
