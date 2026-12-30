package com.spgrvl.kissos.banknotifications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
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
    categories: Map<UUID, UUID>,
    onCategory: (List<UUID>, UUID) -> Unit,
    listState: LazyListState,
    onEvent: (DetectedPaymentsEvent) -> Unit,
    onOpen: (UUID) -> Unit,
) {
    var search by remember { mutableStateOf(selectEndTextFieldValue(state.query)) }
    val (ready, toAnswer) = state.waiting
        .map { it.copy(categoryId = categories[it.id] ?: it.categoryId) }
        .partition { it.canAddDirectly }
    var picking by rememberSaveable { mutableStateOf<UUID?>(null) }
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
                onCategory = { picking = payment.id },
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
    ready.find { it.id == picking }?.let { payment ->
        ChoiceDialog(
            title = stringResource(R.string.category),
            options = state.categories,
            selected = state.categories.find { it.id == payment.categoryId },
            name = { it?.name.orEmpty() },
            onDismiss = { picking = null },
            onPick = { category ->
                picking = null
                // The same shop's other payments most likely go in the same one
                val sameShop = ready.filter { it.categoryId == null && it.payee != null && it.payee == payment.payee }
                category?.let { onCategory((sameShop + payment).map { it.id }.distinct(), it.id) }
            },
        )
    }
    // While searching, some of the payments it would add don't show
    if (ready.isNotEmpty() && !searching) {
        val (add, dismiss) = ready.partition { it.id !in unticked }
        Bottom(add = add, ignored = dismiss.size) {
            onEvent(
                DetectedPaymentsEvent.AddAll(
                    add = add.map { it.id }.toImmutableList(),
                    dismiss = dismiss.map { it.id }.toImmutableList(),
                    categories = categories.toImmutableMap(),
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
        val missing = add.count { it.categoryId == null }
        if (missing > 0) {
            Text(
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                text = pluralStringResource(R.plurals.payments_without_category, missing, missing),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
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
    onCategory: () -> Unit,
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
                colors = CheckboxDefaults.colors(
                    checkedColor = UI.colors.primaryFill,
                    checkmarkColor = UI.colors.onPrimary,
                ),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(text = payment.title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = listOfNotNull(payment.details, account).joinToString(" · "),
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
                CategoryButton(category = category, onClick = onCategory)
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

/** The payment's category, or a way to add one: it can also be added later, so it isn't required. */
@Composable
private fun CategoryButton(category: String?, onClick: () -> Unit) {
    TextButton(contentPadding = PaddingValues(vertical = 4.dp), onClick = onClick) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painterResource(if (category == null) R.drawable.ic_plus else R.drawable.ic_custom_category_s),
            contentDescription = null,
            tint = UI.colors.primary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = category ?: stringResource(R.string.category),
            style = UI.typo.nB2.style(color = UI.colors.primary, fontWeight = FontWeight.Bold)
        )
    }
}
