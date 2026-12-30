package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.GreenDark

private const val GreenAlpha = 0.18f

/** What was received and what was spent, in two cards that can be tapped. */
@Composable
fun IncomeAndExpenses(
    income: String,
    spent: String,
    onIncomeClick: () -> Unit,
    onSpentClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val incomeCard = @Composable { cardModifier: Modifier ->
        AmountCard(
            icon = R.drawable.ic_income,
            label = stringResource(R.string.home_received),
            amount = income,
            background = UI.colors.green.copy(alpha = GreenAlpha),
            color = if (UI.colors.isLight) GreenDark else UI.colors.green,
            onClick = onIncomeClick,
            modifier = cardModifier.testTag("home_card_income"),
        )
    }
    val spentCard = @Composable { cardModifier: Modifier ->
        AmountCard(
            icon = R.drawable.ic_expense,
            label = stringResource(R.string.home_spent),
            amount = spent,
            background = UI.colors.medium,
            color = UI.colors.pureInverse,
            onClick = onSpentClick,
            modifier = cardModifier.testTag("home_card_expense"),
        )
    }
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            incomeCard(Modifier.fillMaxWidth())
            spentCard(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            incomeCard(Modifier.weight(1f).fillMaxHeight())
            spentCard(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AmountCard(
    @DrawableRes icon: Int,
    label: String,
    amount: String,
    background: Color,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KissosIcon(modifier = Modifier.size(20.dp), icon = icon, tint = color)
            Text(text = label, style = UI.typo.b2.style(color = color, fontWeight = FontWeight.Bold))
        }
        Text(text = amount, style = UI.typo.nB1.style(color = color, fontWeight = FontWeight.ExtraBold))
    }
}
