package com.spgrvl.kissos.onboarding.steps

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.setStatusBarDarkTextCompat
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.component.KissosPrivacyPolicyUrl
import com.spgrvl.kissos.wallet.ui.theme.Gray
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceCard
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.TermsList
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

/**
 * First setup step: the app language, with the terms linked under the button. The screen's own
 * text follows the selected language at once; the language is applied on Next.
 */
@Composable
fun OnboardingWelcome(
    selected: AppLanguage?,
    onSelect: (AppLanguage) -> Unit,
    onNext: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    setStatusBarDarkTextCompat(darkText = UI.colors.isLight)

    val context = LocalContext.current
    val shown = selected ?: remember {
        AppLanguage.current(context).takeIf { it != AppLanguage.SYSTEM } ?: AppLanguage.suggested(context)
    }
    // Not applied yet, so the screen draws its text in the selected language itself
    val strings = remember(shown) { AppLanguage.localized(context, shown).resources }
    var termsVisible by rememberSaveable { mutableStateOf(false) }

    if (termsVisible) {
        TermsPage(strings = strings, onClose = { termsVisible = false }, modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(48.dp))
        Welcome(
            title = strings.getString(R.string.onboarding_welcome_title),
            text = strings.getString(R.string.onboarding_welcome_text),
        )
        Spacer(Modifier.height(24.dp))
        LanguageOptions(strings = strings, shown = shown, onSelect = onSelect)

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(40.dp))

        MainButton(
            text = strings.getString(R.string.onboarding_start),
            onClick = { onNext(shown) },
            modifier = Modifier.padding(horizontal = 20.dp).testTag("welcome_next"),
        )
        Spacer(Modifier.height(16.dp))
        LegalNotice(strings = strings, onShowTerms = { termsVisible = true })
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Welcome(title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            modifier = Modifier.height(88.dp),
            painter = painterResource(R.drawable.kissos_logo),
            contentDescription = null,
        )
        Text(
            modifier = Modifier.semantics { heading() },
            text = title,
            style = UI.typo.h2.style(fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        )
        Text(
            text = text,
            style = UI.typo.nB2.style(
                color = secondaryTextColor,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
        )
    }
}

@Composable
private fun LanguageOptions(
    strings: Resources,
    shown: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 4.dp),
            text = strings.getString(R.string.choose_language),
            style = UI.typo.b2.style(color = secondaryTextColor, fontWeight = FontWeight.Bold)
        )
        ChoiceCard(
            title = stringResource(R.string.language_greek),
            description = null,
            selected = shown == AppLanguage.GREEK,
            onClick = { onSelect(AppLanguage.GREEK) },
        )
        ChoiceCard(
            title = stringResource(R.string.language_english),
            description = null,
            selected = shown == AppLanguage.ENGLISH,
            onClick = { onSelect(AppLanguage.ENGLISH) },
        )
    }
}

@Composable
private fun LegalNotice(
    strings: Resources,
    onShowTerms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val terms = strings.getString(R.string.onboarding_legal_terms)
    val privacy = strings.getString(R.string.privacy_policy)
    val linkStyle = SpanStyle(
        color = UI.colors.pureInverse,
        textDecoration = TextDecoration.Underline,
    )

    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        text = withLinks(
            text = strings.getString(R.string.onboarding_legal, terms, privacy),
            style = linkStyle,
            links = listOf(
                terms to onShowTerms,
                privacy to { uriHandler.openUri(KissosPrivacyPolicyUrl) },
            ),
        ),
        style = UI.typo.c.style(
            fontWeight = FontWeight.Medium,
            color = Gray,
            textAlign = TextAlign.Center,
        )
    )
}

private fun withLinks(
    text: String,
    style: SpanStyle,
    links: List<Pair<String, () -> Unit>>,
): AnnotatedString = buildAnnotatedString {
    append(text)
    links.forEach { (label, onClick) ->
        val start = text.indexOf(label)
        if (start >= 0) {
            addLink(
                clickable = LinkAnnotation.Clickable(
                    tag = label,
                    styles = TextLinkStyles(style = style),
                    linkInteractionListener = { onClick() },
                ),
                start = start,
                end = start + label.length,
            )
        }
    }
}

/** The page the settings have too, over the first step. */
@Composable
internal fun TermsPage(strings: Resources, onClose: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onClose)
    Column(modifier.fillMaxSize().background(UI.colors.pure).statusBarsPadding().navigationBarsPadding()) {
        KissosToolbar(onBack = onClose, paddingBottom = 8.dp)
        TermsList(strings = strings, modifier = Modifier.weight(1f))
        MainButton(
            text = strings.getString(R.string.ok),
            onClick = onClose,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("close_terms"),
        )
    }
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        OnboardingWelcome(selected = AppLanguage.GREEK, onSelect = {}, onNext = {})
    }
}
