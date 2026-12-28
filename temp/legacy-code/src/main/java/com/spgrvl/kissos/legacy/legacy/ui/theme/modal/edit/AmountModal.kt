package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.domain.di.FeaturesEntryPoint
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.amountToDouble
import com.spgrvl.kissos.legacy.utils.amountToDoubleOrNull
import com.spgrvl.kissos.legacy.utils.format
import com.spgrvl.kissos.legacy.utils.formatInputAmount
import com.spgrvl.kissos.legacy.utils.formatInt
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KeypadIconKey
import com.spgrvl.kissos.wallet.ui.theme.components.KeypadKey
import com.spgrvl.kissos.wallet.ui.theme.components.SheetMainButton
import com.spgrvl.kissos.wallet.ui.theme.modal.KissosModal
import com.spgrvl.kissos.wallet.ui.theme.modal.modalPreviewActionRowHeight
import com.spgrvl.kissos.wallet.ui.theme.wallet.MoneyTexts
import dagger.hilt.android.EntryPointAccessors
import java.util.UUID
import kotlin.math.truncate

@SuppressLint("ComposeModifierMissing")
@Suppress("ParameterNaming")
@Deprecated("Old design system. Use `:ivy-design` and Material3")
@Composable
fun BoxWithConstraintsScope.AmountModal(
    id: UUID,
    visible: Boolean,
    currency: String,
    initialAmount: Double?,
    dismiss: () -> Unit,
    showPlusMinus: Boolean = false,
    decimalCountMax: Int = 2,
    Header: (@Composable () -> Unit)? = null,
    amountSpacerTop: Dp = 64.dp,
    onAmountChanged: (Double) -> Unit,
) {
    var amount by remember(id) {
        mutableStateOf(
            if (currency.isNotEmpty()) {
                initialAmount?.takeIf { it != 0.0 }?.format(currency)
                    ?: ""
            } else {
                initialAmount?.takeIf { it != 0.0 }?.format(decimalCountMax)
                    ?: ""
            }
        )
    }

    var calculatorModalVisible by remember(id) {
        mutableStateOf(false)
    }

    KissosModal(
        id = id,
        visible = visible,
        dismiss = dismiss,
        PrimaryAction = {
            SheetMainButton(
                text = stringResource(R.string.enter),
                onClick = {
                    try {
                        onAmountChanged(amount.amountToDouble())
                        dismiss()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            )
        },
        SecondaryActions = {
            if (showPlusMinus) {
                Row {
                    Spacer(modifier = Modifier.width(24.dp))
                    KeypadKey(
                        text = "+/-",
                        modifier = Modifier.width(72.dp).testTag("plus_minus"),
                        onClick = {
                            when {
                                amount.firstOrNull() == '-' -> {
                                    amount = amount.drop(1)
                                }

                                amount.isNotEmpty() -> {
                                    amount = "-$amount"
                                }
                            }
                        }
                    )
                }
            }
        }
    ) {
        Header?.invoke()

        Spacer(Modifier.height(amountSpacerTop))

        val rootView = LocalView.current
        onScreenStart {
            hideKeyboard(rootView)
        }

        AmountCurrency(
            amount = amount,
            currency = currency
        )

        IconChip(
            icon = R.drawable.ic_custom_calculator_m,
            text = stringResource(R.string.calculator),
            onClick = { calculatorModalVisible = true },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("btn_calculator"),
        )

        Spacer(Modifier.height(16.dp))

        AmountInput(
            currency = currency,
            decimalCountMax = decimalCountMax,
            amount = amount
        ) {
            amount = it
        }

        Spacer(Modifier.height(24.dp))
    }

    CalculatorModal(
        visible = calculatorModalVisible,
        initialAmount = amount.amountToDoubleOrNull(),
        currency = currency,
        dismiss = {
            calculatorModalVisible = false
        },
        onCalculation = {
            amount = if (currency.isNotEmpty()) it.format(currency) else it.format(decimalCountMax)
        }
    )
}

@SuppressLint("ComposeModifierMissing")
@Composable
fun AmountCurrency(
    amount: String,
    currency: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.weight(1f))

        MoneyTexts(
            amountText = amount.ifBlank { "0" },
            currency = currency,
            numberStyle = UI.typo.nH2.style(
                fontWeight = FontWeight.Bold,
                color = UI.colors.pureInverse
            ),
            symbolStyle = UI.typo.nH2.style(
                fontWeight = FontWeight.Normal,
                color = UI.colors.pureInverse
            ),
        )

        Spacer(Modifier.weight(1f))
    }
}

@Composable
fun AmountInput(
    currency: String,
    amount: String,
    decimalCountMax: Int = 2,
    setAmount: (String) -> Unit,
) {
    var firstInput by remember { mutableStateOf(true) }

    AmountKeyboard(
        forCalculator = false,
        onNumberPressed = {
            if (firstInput) {
                setAmount(it)
                firstInput = false
            } else {
                val formattedAmount = formatInputAmount(
                    currency = currency,
                    amount = amount,
                    newSymbol = it,
                    decimalCountMax = decimalCountMax
                )
                if (formattedAmount != null) {
                    setAmount(formattedAmount)
                }
            }
        },
        onDecimalPoint = {
            if (firstInput) {
                setAmount("0${localDecimalSeparator()}")
                firstInput = false
            } else {
                val newlyEnteredString = if (amount.isEmpty()) {
                    "0${localDecimalSeparator()}"
                } else {
                    "$amount${localDecimalSeparator()}"
                }
                if (newlyEnteredString.amountToDoubleOrNull() != null) {
                    setAmount(newlyEnteredString)
                }
            }
        },
        onBackspace = {
            if (firstInput) {
                setAmount("")
                firstInput = false
            } else {
                if (amount.isNotEmpty()) {
                    val formattedNumber = formatNumber(amount.dropLast(1), decimalCountMax)
                    setAmount(formattedNumber ?: "")
                }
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

@SuppressLint("ComposeModifierMissing")
@Suppress("ParameterNaming")
@Composable
fun AmountKeyboard(
    forCalculator: Boolean,
    onNumberPressed: (String) -> Unit,
    onDecimalPoint: () -> Unit,
    ZeroRow: (@Composable RowScope.() -> Unit)? = null,
    FirstRowExtra: (@Composable RowScope.() -> Unit)? = null,
    SecondRowExtra: (@Composable RowScope.() -> Unit)? = null,
    ThirdRowExtra: (@Composable RowScope.() -> Unit)? = null,
    FourthRowExtra: (@Composable RowScope.() -> Unit)? = null,
    onBackspace: () -> Unit,
) {
    /**
     * Retrieve `features` via EntryPointAccessors. `isStandardLayout` is stable and
     * only changes via settings, so there isn't unnecessary recompositions.
     * `isStandardLayout` doesn't change while the keyboard is shown.
     * `AmountKeyboard` is self-contained, making it easy to reuse without passing parameters.
     * Layout changes are rare, so recomposition has minimal impact on performance.
     **/

    val context = LocalContext.current
    val features = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            FeaturesEntryPoint::class.java
        ).getFeatures()
    }
    val isStandardLayout = features.standardKeypadLayout.asEnabledState()

    // Decide the order of the numbers based on the keypad layout
    val countButtonValues = if (isStandardLayout) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
        )
    } else { // Calculator like numeric keypad layout
        listOf(
            listOf("7", "8", "9"),
            listOf("4", "5", "6"),
            listOf("1", "2", "3"),
        )
    }

    val tagPrefix = if (forCalculator) "calc_key_" else "key_"
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (ZeroRow != null) KeysRow(ZeroRow)
        countButtonValues.forEachIndexed { rowIndex, rowNumbers ->
            KeysRow {
                rowNumbers.forEach { digit ->
                    KeypadKey(
                        text = digit,
                        onClick = { onNumberPressed(digit) },
                        modifier = Modifier.weight(1f).testTag("$tagPrefix$digit"),
                    )
                }
                when (rowIndex) {
                    0 -> FirstRowExtra?.invoke(this)
                    1 -> SecondRowExtra?.invoke(this)
                    2 -> ThirdRowExtra?.invoke(this)
                }
            }
        }
        KeysRow {
            KeypadKey(
                text = localDecimalSeparator(),
                onClick = onDecimalPoint,
                modifier = Modifier.weight(1f).testTag("${tagPrefix}decimal_separator"),
            )
            KeypadKey(
                text = "0",
                onClick = { onNumberPressed("0") },
                modifier = Modifier.weight(1f).testTag("${tagPrefix}0"),
            )
            KeypadIconKey(
                icon = R.drawable.ic_backspace,
                description = stringResource(R.string.backspace),
                onClick = onBackspace,
                modifier = Modifier.weight(1f).testTag("key_del"),
            )
            FourthRowExtra?.invoke(this)
        }
    }
}

@Composable
private fun KeysRow(keys: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = keys,
    )
}

@Preview
@Composable
private fun Preview() {
    KissosWalletPreview {
        BoxWithConstraints(
            modifier = Modifier.padding(bottom = modalPreviewActionRowHeight())
        ) {
            AmountModal(
                id = UUID.randomUUID(),
                visible = true,
                currency = "BGN",
                initialAmount = null,
                dismiss = { }
            ) {
            }
        }
    }
}
