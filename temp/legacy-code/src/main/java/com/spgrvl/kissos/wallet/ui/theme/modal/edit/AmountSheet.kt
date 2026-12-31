package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.utils.amountToDoubleOrNull
import com.spgrvl.kissos.legacy.utils.format
import com.spgrvl.kissos.legacy.utils.formatInputAmount
import com.spgrvl.kissos.legacy.utils.formatInt
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.SheetContent
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import kotlin.math.truncate

private const val AmountDecimals = 2

/**
 * Asks for an amount, with a calculator for those who have to add things up first.
 *
 * @param currency empty for a number that isn't money, e.g. an exchange rate; it can have up to [decimals]
 * @param canBeNegative whether the user can type less than zero, e.g. for an account that's overdrawn
 * @param aboveAmount something else to do instead of typing
 */
@Suppress("LongParameterList")
@Composable
fun AmountSheet(
    currency: String,
    initialAmount: Double?,
    onDismiss: () -> Unit,
    onPick: (Double) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.amount_question),
    canBeNegative: Boolean = false,
    decimals: Int = AmountDecimals,
    aboveAmount: @Composable ColumnScope.() -> Unit = {},
) {
    var amount by remember {
        mutableStateOf(initialAmount?.takeIf { it != 0.0 }?.typed(currency, decimals).orEmpty())
    }
    var calculating by remember { mutableStateOf(false) }
    val standardKeypad = rememberStandardKeypad()

    val page = LocalView.current
    LaunchedEffect(Unit) { hideKeyboard(page) }

    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        SheetTitle(title)
        aboveAmount()
        AmountContent(
            amount = amount,
            onAmountChange = { amount = it },
            currency = currency,
            decimals = decimals,
            canBeNegative = canBeNegative,
            standardKeypad = standardKeypad,
            onCalculate = { calculating = true },
        )
        PrimaryButton(
            text = stringResource(R.string.ok),
            onClick = {
                onPick(amount.amountToDoubleOrNull() ?: 0.0)
                onDismiss()
            },
            modifier = Modifier.testTag("amount_ok"),
        )
    }
    if (calculating) {
        CalculatorSheet(
            initialAmount = amount.amountToDoubleOrNull(),
            currency = currency,
            decimals = decimals,
            onDismiss = { calculating = false },
            onCalculation = { amount = it.typed(currency, decimals) },
        )
    }
}

/** How the user would have typed it. */
internal fun Double.typed(currency: String, decimals: Int): String =
    if (currency.isNotEmpty()) format(currency) else format(decimals)

@Suppress("LongParameterList")
@Composable
internal fun ColumnScope.AmountContent(
    amount: String,
    onAmountChange: (String) -> Unit,
    currency: String,
    decimals: Int,
    canBeNegative: Boolean,
    standardKeypad: Boolean,
    onCalculate: () -> Unit,
) {
    BigAmount(
        text = CurrencyDisplay.format(amount.ifBlank { "0" }, currency),
        modifier = Modifier.testTag("typed_amount"),
    )
    Row(
        modifier = Modifier.align(Alignment.CenterHorizontally).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconChip(
            icon = R.drawable.ic_vue_edu_calculator,
            text = stringResource(R.string.calculator),
            onClick = onCalculate,
            modifier = Modifier.weight(1f, fill = false).testTag("btn_calculator"),
        )
        if (canBeNegative) PlusMinus(onClick = { onAmountChange(amount.withOtherSign()) })
    }
    AmountInput(
        currency = currency,
        amount = amount,
        decimals = decimals,
        standardKeypad = standardKeypad,
        setAmount = onAmountChange,
    )
}

/** What the user has typed, in the middle of the window. */
@Composable
internal fun BigAmount(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.fillMaxWidth(),
        text = text,
        textAlign = TextAlign.Center,
        style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
    )
}

@Composable
private fun PlusMinus(onClick: () -> Unit) {
    val description = stringResource(R.string.plus_minus)
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.primaryTint)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .widthIn(min = 60.dp)
            .semantics { contentDescription = description }
            .testTag("plus_minus"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            modifier = Modifier.clearAndSetSemantics {},
            text = "+/−",
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
    }
}

private fun String.withOtherSign(): String = when {
    startsWith('-') -> drop(1)
    isNotEmpty() -> "-$this"
    else -> this
}

@Composable
private fun AmountInput(
    currency: String,
    amount: String,
    decimals: Int,
    standardKeypad: Boolean,
    setAmount: (String) -> Unit,
) {
    // The first key replaces the amount there was
    var firstInput by remember { mutableStateOf(true) }

    AmountKeyboard(
        forCalculator = false,
        isStandardLayout = standardKeypad,
        onNumberPressed = {
            if (firstInput) {
                setAmount(it)
                firstInput = false
            } else {
                formatInputAmount(
                    currency = currency,
                    amount = amount,
                    newSymbol = it,
                    decimalCountMax = decimals
                )?.let(setAmount)
            }
        },
        onDecimalPoint = {
            val typed = if (firstInput || amount.isEmpty()) "0" else amount
            firstInput = false
            val withPoint = "$typed${localDecimalSeparator()}"
            if (withPoint.amountToDoubleOrNull() != null) setAmount(withPoint)
        },
        onBackspace = {
            if (firstInput) {
                setAmount("")
                firstInput = false
            } else if (amount.isNotEmpty()) {
                setAmount(formatNumber(amount.dropLast(1), decimals).orEmpty())
            }
        }
    )
}

private fun formatNumber(number: String, decimalCountMax: Int): String? {
    val decimalPartString = number
        .split(localDecimalSeparator())
        .getOrNull(1)
    val newDecimalCount = decimalPartString?.length ?: 0

    val amountDouble = number.amountToDoubleOrNull()

    if (newDecimalCount <= decimalCountMax && amountDouble != null) {
        val intPart = truncate(amountDouble).toInt()
        val decimalFormatted = if (decimalPartString != null) {
            "${localDecimalSeparator()}$decimalPartString"
        } else {
            ""
        }

        return formatInt(intPart) + decimalFormatted
    }

    return null
}

/** For screenshot tests. */
@Composable
internal fun AmountSheetUiTest(amount: String, canBeNegative: Boolean) {
    SheetContent {
        SheetTitle(stringResource(R.string.amount_question))
        AmountContent(
            amount = amount,
            onAmountChange = {},
            currency = "EUR",
            decimals = AmountDecimals,
            canBeNegative = canBeNegative,
            standardKeypad = false,
            onCalculate = {},
        )
        PrimaryButton(text = stringResource(R.string.ok), onClick = {})
    }
}
