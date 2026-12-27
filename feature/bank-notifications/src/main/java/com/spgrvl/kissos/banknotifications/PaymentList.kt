package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

/**
 * All the waiting payments: the ones that are ready have a tick the user can take off, and the others open on
 * their own because there's something to answer first.
 */
@Composable
@Suppress("LongMethod")
internal fun ColumnScope.PaymentList(
    state: DetectedPaymentsState,
    unticked: List<UUID>,
    onUnticked: (List<UUID>) -> Unit,
    listState: LazyListState,
    onEvent: (DetectedPaymentsEvent) -> Unit,
    onOpen: (UUID) -> Unit,
) {
    var search by remember { mutableStateOf(selectEndTextFieldValue(state.query)) }
    val (ready, toAnswer) = state.waiting.partition { it.canAddDirectly }
    val searching = state.query.isNotBlank()

    LazyColumn(modifier = Modifier.weight(1f), state = listState) {
        item {
            PageTitle(stringResource(R.string.new_payments))
            if (ready.isNotEmpty()) PageText(stringResource(R.string.new_payments_untick))
            Spacer(Modifier.height(16.dp))
        }
        item(key = "search") {
            SearchInput(
                searchQueryTextFieldValue = search,
                hint = stringResource(R.string.search_payments),
                focus = false,
                showClearIcon = search.text.isNotEmpty(),
            ) {
                search = it
                onEvent(DetectedPaymentsEvent.Search(it.text))
            }
            Spacer(Modifier.height(8.dp))
        }
        if (state.waiting.isEmpty()) {
            item { NothingFound() }
        }
        items(items = ready, key = { it.id }) { payment ->
            TickedPayment(
                payment = payment,
                state = state,
                ticked = payment.id !in unticked,
                onTick = { onUnticked(if (it) unticked - payment.id else unticked + payment.id) },
                onOpen = { onOpen(payment.id) },
            )
        }
        if (toAnswer.isNotEmpty()) {
            item(key = "to-answer") { MenuSection(stringResource(R.string.new_payments_to_answer)) }
        }
        items(items = toAnswer, key = { it.id }) { payment ->
            MenuRow(
                icon = R.drawable.ic_vue_main_notification,
                title = payment.title,
                description = payment.reason ?: payment.details,
                onClick = { onOpen(payment.id) },
            )
        }
    }
    // While searching, some of the payments it would add don't show
    if (ready.isNotEmpty() && !searching) {
        val (add, dismiss) = ready.partition { it.id !in unticked }
        Bottom(add = add, ignored = dismiss.size) {
            onEvent(
                DetectedPaymentsEvent.AddAll(
                    add = add.map { it.id }.toImmutableList(),
                    dismiss = dismiss.map { it.id }.toImmutableList(),
                )
            )
        }
    }
}

@Composable
private fun Bottom(add: List<DetectedPaymentUi>, ignored: Int, onDone: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)) {
        val currency = add.map { it.currency }.distinct().singleOrNull()
        if (currency != null) {
            Text(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                text = stringResource(
                    R.string.total,
                    DetectedPaymentNotifier.money(context, add.sumOf { it.amount }, currency),
                ),
                style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold)
            )
        }
        val ignore = pluralStringResource(R.plurals.ignore_payments, ignored, ignored)
        val text = when {
            add.isEmpty() -> ignore
            ignored == 0 -> pluralStringResource(R.plurals.add_payments, add.size, add.size)
            else -> stringResource(
                R.string.add_and_ignore,
                pluralStringResource(R.plurals.add_payments, add.size, add.size),
                ignore.replaceFirstChar(Char::lowercase),
            )
        }
        MainButton(text = text, onClick = onDone)
    }
}

@Composable
private fun TickedPayment(
    payment: DetectedPaymentUi,
    state: DetectedPaymentsState,
    ticked: Boolean,
    onTick: (Boolean) -> Unit,
    onOpen: () -> Unit,
) {
    val category = state.categories.find { it.id == payment.categoryId }?.name
    val account = state.accounts.find { it.id == payment.accountId }?.name
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = ticked, role = Role.Checkbox, onValueChange = onTick)
                .heightIn(min = 64.dp)
                .padding(start = 24.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = ticked,
                // The whole row is the checkbox
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = UI.colors.primary, checkmarkColor = White),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(text = payment.title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = listOfNotNull(payment.details, category, account).joinToString(" · "),
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = stringResource(R.string.change),
                    tint = secondaryTextColor,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}
