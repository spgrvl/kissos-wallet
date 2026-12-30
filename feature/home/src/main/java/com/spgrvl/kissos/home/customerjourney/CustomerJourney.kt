package com.spgrvl.kissos.home.customerjourney

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.domain.RootScreen
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.rootScreen
import com.spgrvl.kissos.navigation.KissosPreview
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.EvenDigits
import com.spgrvl.kissos.wallet.ui.theme.components.KissosIcon
import kotlinx.collections.immutable.ImmutableList

private const val CardsShown = 2
private const val CardAlpha = 0.14f

@Composable
fun CustomerJourney(
    customerJourneyCards: ImmutableList<CustomerJourneyCardModel>,
    modifier: Modifier = Modifier,
    onDismiss: (CustomerJourneyCardModel) -> Unit,
) {
    val kissosContext = kissosWalletCtx()
    val nav = navigation()
    // Check is added for Paparazzi Test where context is different
    if (LocalContext.current is RootScreen) {
        val rootScreen = rootScreen()

        // More at once would push the transactions off the screen; the next ones come after these
        for (card in customerJourneyCards.take(CardsShown)) {
            Spacer(Modifier.height(12.dp))

            CustomerJourneyCard(
                modifier = modifier,
                cardData = card,
                onDismiss = {
                    onDismiss(card)
                }
            ) {
                card.onAction(nav, kissosContext, rootScreen)
            }
        }
    } else {
        Box(modifier)
    }
}

@Composable
fun CustomerJourneyCard(
    cardData: CustomerJourneyCardModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCTA: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.primary.copy(alpha = CardAlpha))
            .clickable(role = Role.Button, onClick = onCTA)
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KissosIcon(modifier = Modifier.size(28.dp), icon = cardData.ctaIcon, tint = UI.colors.pureInverse)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (cardData.hasDismiss) 0.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = cardData.title,
                style = UI.typo.b2.style(fontWeight = FontWeight.ExtraBold).copy(fontFeatureSettings = EvenDigits)
            )
            Text(text = cardData.description, style = UI.typo.nB2.style(fontWeight = FontWeight.Normal))
            if (cardData.cta != null) {
                Text(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("cta_prompt_${cardData.id}"),
                    text = cardData.cta,
                    style = UI.typo.b2.style(color = UI.colors.primary, fontWeight = FontWeight.ExtraBold)
                )
            }
        }
        if (cardData.hasDismiss) {
            IconButton(onClick = onDismiss) {
                KissosIcon(
                    icon = R.drawable.ic_dismiss,
                    tint = UI.colors.pureInverse,
                    contentDescription = stringResource(R.string.close),
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewCard() {
    KissosPreview {
        CustomerJourneyCard(
            cardData = CustomerJourneyCardsProvider.adjustBalanceCard(),
            onCTA = { },
            onDismiss = {}
        )
    }
}
