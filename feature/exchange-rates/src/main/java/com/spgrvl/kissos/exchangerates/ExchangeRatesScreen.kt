package com.spgrvl.kissos.exchangerates

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.exchangerates.data.RateUi
import com.spgrvl.kissos.legacy.ui.SearchInput
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.navigation.ExchangeRatesScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.CurrencyModal

@Composable
fun BoxWithConstraintsScope.ExchangeRatesScreen() {
    val viewModel: ExchangeRatesViewModel = viewModel()
    val nav = navigation()
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        nav.onBackPressed[ExchangeRatesScreen] = {
            val wasOpen = opened != null
            opened = null
            wasOpen
        }
    }
    RatesUi(state = viewModel.uiState(), opened = opened, onOpen = { opened = it }, onEvent = viewModel::onEvent)
}

/** All the rates, or the one that's [opened]. */
@Composable
internal fun BoxWithConstraintsScope.RatesUi(
    state: RatesState,
    opened: String?,
    onOpen: (String?) -> Unit,
    onEvent: (RatesEvent) -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    if (opened == null) {
        RatesList(state = state, onOpen = onOpen, onAdd = { adding = true })
    } else {
        RateDetails(
            currency = opened,
            rate = state.rates.find { it.currency == opened },
            baseCurrency = state.baseCurrency,
            onClose = { onOpen(null) },
            onEvent = onEvent,
        )
    }
    CurrencyModal(
        title = stringResource(R.string.rates_add_currency),
        initialCurrency = null,
        visible = adding,
        dismiss = { adding = false },
        onSetCurrency = { if (it != state.baseCurrency) onOpen(it) },
    )
}

@Composable
private fun RatesList(state: RatesState, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val nav = navigation()
    val locale = LocalConfiguration.current.locales[0]
    var typed by remember { mutableStateOf(selectEndTextFieldValue("")) }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("rates")) {
            item { PageTitle(stringResource(R.string.exchange_rates)) }
            item { PageText(stringResource(R.string.rates_description)) }
            item {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 12.dp)) {
                    SearchInput(
                        searchQueryTextFieldValue = typed,
                        hint = stringResource(R.string.search_currency_hint),
                        focus = false,
                        showClearIcon = typed.text.isNotEmpty(),
                        onSetSearchQueryTextField = { typed = it },
                    )
                }
            }
            if (typed.text.isBlank()) {
                val used = state.used
                rates(title = R.string.rates_used, rates = used, baseCurrency = state.baseCurrency, onOpen = onOpen)
                rates(
                    title = if (used.isEmpty()) null else R.string.rates_others,
                    rates = state.rates - used.toSet(),
                    baseCurrency = state.baseCurrency,
                    onOpen = onOpen,
                )
            } else {
                val found = state.rates.filter {
                    matchesSearch("${it.currency} ${currencyName(it.currency, locale)}".forSearch(), typed.text)
                }
                rates(title = null, rates = found, baseCurrency = state.baseCurrency, onOpen = onOpen)
                if (found.isEmpty()) item { PageText(stringResource(R.string.search_nothing_found)) }
            }
        }
        MainButton(
            text = stringResource(R.string.rates_add_currency),
            onClick = onAdd,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("add_rate"),
        )
    }
}

private fun LazyListScope.rates(
    @StringRes title: Int?,
    rates: List<RateUi>,
    baseCurrency: String,
    onOpen: (String) -> Unit,
) {
    if (rates.isEmpty()) return
    if (title != null) item { MenuSection(stringResource(title), spaceAbove = 12.dp) }
    items(items = rates, key = { it.currency }) { rate ->
        RateRow(rate = rate, baseCurrency = baseCurrency, onClick = { onOpen(rate.currency) })
    }
}

@Composable
private fun RateRow(rate: RateUi, baseCurrency: String, onClick: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val largeText = LocalDensity.current.fontScale >= LargeText
    val value = @Composable {
        Text(
            text = comparison(currency = rate.currency, value = rate.value, baseCurrency = baseCurrency),
            style = UI.typo.nB2.style(fontWeight = FontWeight.ExtraBold)
        )
    }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 66.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = currencyName(rate.currency, locale),
                    style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = stringResource(if (rate.isManual) R.string.rate_is_yours else R.string.rate_automatic),
                    style = UI.typo.nC.style(
                        color = if (rate.isManual) UI.colors.primary else secondaryTextColor,
                        fontWeight = if (rate.isManual) FontWeight.Bold else FontWeight.Normal,
                    )
                )
                if (largeText) value()
            }
            if (!largeText) value()
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = secondaryTextColor,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}
