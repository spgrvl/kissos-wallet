package com.spgrvl.kissos.exchangerates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.Value
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.exchangerates.data.RateUi
import com.spgrvl.kissos.exchangerates.data.unitsFor
import com.spgrvl.kissos.legacy.utils.currencyName
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceCard
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountModal
import java.util.UUID

private const val Decimals = 8

/** One rate: whether it's updated by itself or set by the user. A new one has no [rate] yet. */
@Suppress("LongMethod")
@Composable
internal fun BoxWithConstraintsScope.RateDetails(
    currency: String,
    rate: RateUi?,
    baseCurrency: String,
    onClose: () -> Unit,
    onEvent: (RatesEvent) -> Unit,
) {
    val nav = navigation()
    val locale = LocalConfiguration.current.locales[0]
    var isManual by remember(rate == null) { mutableStateOf(rate?.isManual ?: true) }
    var typed by remember { mutableStateOf<Double?>(null) }
    var typing by remember { mutableStateOf(false) }
    val value = typed?.takeIf { isManual } ?: rate?.value
    val units = value?.let(::unitsFor) ?: 1
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("rate"),
        ) {
            PageTitle(currencyName(currency, locale))
            Value(value = value, units = units, currency = currency, baseCurrency = baseCurrency)
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChoiceCard(
                    title = stringResource(R.string.rate_automatic),
                    description = stringResource(R.string.rate_automatic_description),
                    selected = !isManual,
                    onClick = { isManual = false },
                )
                ChoiceCard(
                    title = stringResource(R.string.rate_mine),
                    description = stringResource(R.string.rate_mine_description),
                    selected = isManual,
                    onClick = { isManual = true },
                )
            }
            if (isManual) {
                ActionButton(
                    icon = R.drawable.ic_vue_messages_edit,
                    text = stringResource(if (value == null) R.string.rate_type_amount else R.string.change_amount),
                    onClick = { typing = true },
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .testTag("change_rate"),
                )
            }
        }
        MainButton(
            text = stringResource(R.string.save),
            enabled = !isManual || value != null,
            onClick = {
                val isChanged = typed != null || rate?.isManual != isManual
                when {
                    !isChanged -> Unit
                    isManual -> onEvent(RatesEvent.SetRate(currency, value ?: return@MainButton))
                    else -> onEvent(RatesEvent.UseAutomatic(currency))
                }
                onClose()
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("save_rate"),
        )
    }
    AmountModal(
        id = remember(value) { UUID.randomUUID() },
        visible = typing,
        currency = "",
        initialAmount = value?.times(units),
        dismiss = { typing = false },
        decimalCountMax = Decimals,
        Header = {
            PageText(
                text = stringResource(R.string.rate_question, rateMoney(units.toDouble(), currency), baseCurrency),
                modifier = Modifier.padding(top = 24.dp),
            )
        },
        amountSpacerTop = 24.dp,
        onAmountChanged = { if (it > 0) typed = it / units },
    )
}

@Composable
private fun Value(value: Double?, units: Int, currency: String, baseCurrency: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val quiet = UI.typo.nB1.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
        Text(text = stringResource(R.string.rate_is, rateMoney(units.toDouble(), currency)), style = quiet)
        Text(
            modifier = Modifier.testTag("rate_value"),
            text = if (value == null) "?" else rateMoney(value * units, baseCurrency),
            textAlign = TextAlign.Center,
            style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
        )
        if (value != null) {
            Text(
                text = stringResource(
                    R.string.rate_the_other_way,
                    rateMoney(1.0, baseCurrency),
                    rateMoney(1 / value, currency),
                ),
                textAlign = TextAlign.Center,
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
        }
    }
}
