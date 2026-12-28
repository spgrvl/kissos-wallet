package com.spgrvl.kissos.banknotifications

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private const val PanelAlpha = 0.12f

private enum class Picking { ACCOUNT, CATEGORY }

/**
 * Asks about one payment: whether it's the user's expense, or the same purchase as another.
 *
 * @param after how many more wait after it
 */
@Composable
@Suppress("LongMethod")
internal fun OnePayment(
    payment: DetectedPaymentUi,
    state: DetectedPaymentsState,
    after: Int,
    onEvent: (DetectedPaymentsEvent) -> Unit,
    onReport: () -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by rememberSaveable(payment.id) { mutableStateOf<Picking?>(null) }
    var accountId by rememberSaveable(payment.id, payment.accountId) { mutableStateOf(payment.accountId) }
    var categoryId by rememberSaveable(payment.id, payment.categoryId) { mutableStateOf(payment.categoryId) }
    val account = state.accounts.find { it.id == accountId }
    val category = state.categories.find { it.id == categoryId }
    val otherCurrency = account != null && account.currency != payment.currency

    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        PageTitle(
            stringResource(
                if (payment.maybeSame) R.string.is_it_the_same_purchase else R.string.is_it_your_expense
            )
        )
        if (after > 0) {
            PageText(pluralStringResource(R.plurals.payments_after_this, after, after))
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(UI.colors.primary.copy(alpha = PanelAlpha))
                .padding(20.dp),
        ) {
            Text(text = payment.money, style = UI.typo.nH1.style(fontWeight = FontWeight.Bold))
            payment.payee?.let {
                Text(text = it, style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = payment.details,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
            Spacer(Modifier.height(16.dp))
            Choice(
                icon = R.drawable.ic_custom_category_s,
                text = category?.name ?: stringResource(R.string.without_category),
                onClick = { picking = Picking.CATEGORY },
            )
            Spacer(Modifier.height(8.dp))
            Choice(
                icon = R.drawable.ic_custom_account_s,
                text = account?.name ?: stringResource(R.string.pick_card),
                onClick = { picking = Picking.ACCOUNT },
            )
        }
        val note = when {
            payment.maybeSame -> payment.reason
            otherCurrency -> stringResource(R.string.detected_payment_other_currency)
            else -> null
        }
        note?.let { PageText(text = it, modifier = Modifier.padding(bottom = 16.dp), color = UI.colors.pureInverse) }

        Answers(
            payment = payment,
            // Kissos can't fill in these: the user does, in the expense page
            byHand = otherCurrency || !payment.isExpense,
            onEvent = onEvent,
            onAdd = {
                if (account == null) {
                    picking = Picking.ACCOUNT
                } else {
                    onEvent(DetectedPaymentsEvent.Add(payment.id, account.id, categoryId, payment.maybeSame))
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        if (after > 0) QuietButton(stringResource(R.string.show_all_together), onShowAll)
        QuietButton(stringResource(R.string.change_something_else), { onEvent(DetectedPaymentsEvent.Edit(payment.id)) })
        QuietButton(stringResource(R.string.something_is_wrong), onReport)
    }

    when (picking) {
        Picking.ACCOUNT -> ChoiceDialog(
            title = stringResource(R.string.which_card),
            options = state.accounts,
            selected = account,
            name = { it?.name.orEmpty() },
            onDismiss = { picking = null },
            onPick = {
                accountId = it?.id
                picking = null
            },
        )

        Picking.CATEGORY -> ChoiceDialog(
            title = stringResource(R.string.category),
            options = (persistentListOf<CategoryChoice?>(null) + state.categories).toImmutableList(),
            selected = category,
            name = { it?.name ?: stringResource(R.string.without_category) },
            onDismiss = { picking = null },
            onPick = {
                categoryId = it?.id
                picking = null
            },
        )

        null -> Unit
    }
}

@Composable
private fun Answers(
    payment: DetectedPaymentUi,
    byHand: Boolean,
    onEvent: (DetectedPaymentsEvent) -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val add = { if (byHand) onEvent(DetectedPaymentsEvent.Edit(payment.id)) else onAdd() }
        if (payment.maybeSame) {
            MainButton(
                text = stringResource(R.string.yes_same_purchase),
                onClick = { onEvent(DetectedPaymentsEvent.MarkSame(payment.id)) },
            )
            SecondButton(text = stringResource(R.string.no_another_purchase), onClick = add)
        } else {
            MainButton(
                text = stringResource(if (byHand) R.string.yes_fill_it_in else R.string.yes_add_it),
                onClick = add,
            )
        }
        SecondButton(
            text = stringResource(R.string.no_ignore_it),
            onClick = { onEvent(DetectedPaymentsEvent.Dismiss(payment.id)) },
        )
    }
}

@Composable
private fun Choice(@DrawableRes icon: Int, text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.pure)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = UI.colors.primary)
        // "Change" goes under the name when they don't fit side by side, e.g. with large text
        FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                modifier = Modifier.padding(end = 12.dp),
                text = text,
                style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.change),
                style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
            )
        }
    }
}
