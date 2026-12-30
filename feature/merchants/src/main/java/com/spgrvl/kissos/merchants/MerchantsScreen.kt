package com.spgrvl.kissos.merchants

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.MerchantsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.navigation.screenScopedViewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.BigMessage
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

@Composable
fun MerchantsScreen() {
    val viewModel: MerchantsViewModel = screenScopedViewModel()
    val nav = navigation()
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        nav.onBackPressed[MerchantsScreen] = {
            val wasOpen = opened != null
            opened = null
            wasOpen
        }
    }
    MerchantsUi(
        state = viewModel.uiState(),
        opened = opened,
        onOpen = { opened = it },
        onEvent = viewModel::onEvent,
    )
}

/** All the shops, or the one whose ΑΦΜ is [opened]. */
@Composable
internal fun MerchantsUi(
    state: MerchantsState,
    opened: String?,
    onOpen: (String?) -> Unit,
    onEvent: (MerchantsEvent) -> Unit,
) {
    val merchant = state.merchants.find { it.afm == opened }
    if (merchant == null) {
        MerchantsList(state = state, onOpen = onOpen)
    } else {
        MerchantDetails(merchant = merchant, state = state, onClose = { onOpen(null) }, onEvent = onEvent)
    }
}

@Composable
private fun MerchantsList(state: MerchantsState, onOpen: (String) -> Unit) {
    val nav = navigation()
    var typed by remember { mutableStateOf(selectEndTextFieldValue("")) }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("merchants")) {
            item { PageTitle(stringResource(R.string.merchants)) }
            when {
                !state.isLoaded -> Unit
                state.merchants.isEmpty() -> item {
                    BigMessage(
                        icon = R.drawable.ic_vue_shop_shop,
                        title = stringResource(R.string.merchants_none),
                        text = stringResource(R.string.merchants_empty),
                        modifier = Modifier.padding(top = 72.dp),
                    )
                }
                else -> {
                    item { PageText(stringResource(R.string.merchants_description)) }
                    item {
                        Box(Modifier.padding(horizontal = 4.dp, vertical = 12.dp)) {
                            SearchInput(
                                searchQueryTextFieldValue = typed,
                                hint = stringResource(R.string.merchants_search),
                                focus = false,
                                showClearIcon = typed.text.isNotEmpty(),
                                onSetSearchQueryTextField = { typed = it },
                            )
                        }
                    }
                    merchants(state = state, query = typed.text, onOpen = onOpen)
                }
            }
        }
        if (state.isLoaded && state.merchants.isEmpty()) {
            MainButton(
                text = stringResource(R.string.merchants_scan),
                onClick = {
                    nav.navigateTo(
                        EditTransactionScreen(
                            initialTransactionId = null,
                            type = TransactionType.EXPENSE,
                            scanReceipt = true,
                        )
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("scan_receipt"),
            )
        }
    }
}

private fun LazyListScope.merchants(state: MerchantsState, query: String, onOpen: (String) -> Unit) {
    val found = state.merchants.filter { matchesSearch("${it.displayName} ${it.afm}".forSearch(), query) }
    items(items = found, key = { it.afm }) { merchant ->
        MerchantRow(merchant = merchant, state = state, onClick = { onOpen(merchant.afm) })
    }
    if (found.isEmpty()) item { PageText(stringResource(R.string.search_nothing_found)) }
}

@Composable
private fun MerchantRow(merchant: MerchantUi, state: MerchantsState, onClick: () -> Unit) {
    val category = state.categories.find { it.id == merchant.category }
    val account = state.accounts.find { it.id == merchant.account }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 66.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = category?.icon?.id,
                    defaultIcon = R.drawable.ic_vue_shop_shop,
                    tint = UI.colors.pureInverse,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(text = merchant.displayName, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = listOfNotNull(
                        category?.name?.value ?: stringResource(R.string.unspecified),
                        account?.let { stringResource(R.string.merchant_from_account, it.name.value) },
                    ).joinToString(),
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = secondaryTextColor,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}
