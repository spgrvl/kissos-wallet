package com.spgrvl.kissos.wallet.ui.theme.modal

import android.icu.util.Currency
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.utils.currencyName
import com.spgrvl.kissos.legacy.utils.forSearch
import com.spgrvl.kissos.legacy.utils.matchesSearch
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageSearch
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import java.text.Collator
import java.util.Date
import java.util.Locale

/** What most people here look for. */
val CommonCurrencies = listOf("EUR", "USD", "GBP", "CHF")

/** No country uses them as money, but people keep savings in them. */
private val Metals = setOf("XAU", "XAG", "XPT", "XPD")

private const val ShortSymbol = 2

@Immutable
internal data class NamedCurrency(val code: String, val name: String, val isCrypto: Boolean)

/** All the currencies with their names in the app's language. Tapping one picks it and closes the page. */
@Composable
fun CurrencyPage(
    selected: String?,
    onBack: () -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.which_currency),
) {
    val locale = LocalConfiguration.current.locales[0]
    var typed by remember { mutableStateOf(TextFieldValue()) }
    val all = remember(locale, selected) { namedCurrencies(locale, selected) }
    val pick = { code: String ->
        onPick(code)
        onBack()
    }
    CoverPage(title = title, onBack = onBack, modifier = modifier, scrolls = false) {
        PageSearch(typed = typed, hint = stringResource(R.string.search_currency_example), onType = { typed = it })
        LazyColumn(Modifier.weight(1f).testTag("currencies"), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (typed.text.isBlank()) {
                currencies(R.string.currencies_common, all.filter { it.code in CommonCurrencies }, selected, pick)
                currencies(
                    title = R.string.currencies_all,
                    shown = all.filter { !it.isCrypto && it.code !in CommonCurrencies },
                    selected = selected,
                    onPick = pick,
                )
                currencies(R.string.currencies_crypto, all.filter { it.isCrypto }, selected, pick)
            } else {
                val found = all.filter { matchesSearch("${it.code} ${it.name}".forSearch(), typed.text) }
                currencies(title = null, shown = found, selected = selected, onPick = pick)
                if (found.isEmpty()) item { PageText(stringResource(R.string.search_nothing_found)) }
            }
        }
    }
}

/** The common ones first, then by name. The ones no longer in use only if [selected]. */
internal fun namedCurrencies(locale: Locale, selected: String? = null): List<NamedCurrency> {
    val names = Collator.getInstance(locale)
    return KissosCurrency.getAvailable()
        .filter { it.isCrypto || it.code == selected || it.code in Metals || isInUse(it.code) }
        .map { NamedCurrency(it.code, if (it.isCrypto) it.name else currencyName(it.code, locale), it.isCrypto) }
        .sortedWith { a, b -> names.compare(a.name, b.name) }
        .sortedBy { currency -> CommonCurrencies.indexOf(currency.code).takeIf { it >= 0 } ?: CommonCurrencies.size }
}

/** Codes for an unknown currency, for tests and for units between banks. The phone says they're in use. */
private val NotMoney = setOf("XXX", "XTS", "XBA", "XBB", "XBC", "XBD", "XSU", "XUA")

/** Not for e.g. the drachma. */
private fun isInUse(code: String): Boolean {
    if (code in NotMoney) return false
    val now = Date()
    return Currency.isAvailable(code, now, now)
}

private fun LazyListScope.currencies(
    @StringRes title: Int?,
    shown: List<NamedCurrency>,
    selected: String?,
    onPick: (String) -> Unit,
) {
    if (title != null) item { MenuSection(stringResource(title), spaceAbove = 16.dp) }
    items(shown) {
        CurrencyRow(code = it.code, name = it.name, selected = it.code == selected, onClick = { onPick(it.code) })
    }
}

/** E.g. "€ Ευρώ, EUR", with a check mark on the selected one. */
@Composable
fun CurrencyRow(
    code: String,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag("currency_$code")
    ) {
        Row(
            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Symbol(code = code, selected = selected)
            Column(Modifier.weight(1f)) {
                Text(text = name, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
                Text(
                    text = code,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
            if (selected) {
                Icon(
                    modifier = Modifier.size(28.dp),
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = UI.colors.primary,
                )
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Composable
private fun Symbol(code: String, selected: Boolean) {
    val symbol = CurrencyDisplay.symbol(code, LocalConfiguration.current.locales[0])
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(if (selected) UI.colors.primary else UI.colors.medium, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            maxLines = 1,
            softWrap = false,
            style = UI.typo.nB2.style(
                color = if (selected) White else UI.colors.pureInverse,
                fontWeight = FontWeight.Bold,
            ).copy(fontSize = if (symbol.length > ShortSymbol) 11.sp else 17.sp)
        )
    }
}
