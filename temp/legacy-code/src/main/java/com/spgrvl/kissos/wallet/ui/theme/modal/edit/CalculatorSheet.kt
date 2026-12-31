package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.notkamui.keval.Keval
import com.spgrvl.kissos.legacy.utils.amountToDoubleOrNull
import com.spgrvl.kissos.legacy.utils.formatInputAmount
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.legacy.utils.normalizeExpression
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KeypadKey
import com.spgrvl.kissos.wallet.ui.theme.components.SheetContent
import com.spgrvl.kissos.wallet.ui.theme.components.SheetWindow
import com.spgrvl.kissos.wallet.ui.theme.modal.KeepButton
import com.spgrvl.kissos.wallet.ui.theme.modal.PrimaryButton
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle

private const val CalculatorDecimals = 2

/** Its main button says the result, and gives it to [onCalculation]. */
@Composable
fun CalculatorSheet(
    initialAmount: Double?,
    currency: String,
    onDismiss: () -> Unit,
    onCalculation: (Double) -> Unit,
    modifier: Modifier = Modifier,
    decimals: Int = CalculatorDecimals,
) {
    var expression by remember {
        mutableStateOf(initialAmount?.takeIf { it != 0.0 }?.typed(currency, decimals).orEmpty())
    }
    val standardKeypad = rememberStandardKeypad()
    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        CalculatorContent(
            expression = expression,
            onExpressionChange = { expression = it },
            currency = currency,
            decimals = decimals,
            standardKeypad = standardKeypad,
            onBack = onDismiss,
            onUse = {
                onCalculation(it)
                onDismiss()
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
internal fun ColumnScope.CalculatorContent(
    expression: String,
    onExpressionChange: (String) -> Unit,
    currency: String,
    decimals: Int,
    standardKeypad: Boolean,
    onBack: () -> Unit,
    onUse: (Double) -> Unit,
) {
    val result = remember(expression) { calculate(expression) }
    SheetTitle(stringResource(R.string.calculator))
    BigAmount(text = expression.ifBlank { "0" }, modifier = Modifier.testTag("calculation"))
    CalculatorKeys(
        expression = expression,
        onExpressionChange = onExpressionChange,
        currency = currency,
        decimals = decimals,
        standardKeypad = standardKeypad,
    )
    PrimaryButton(
        text = if (result == null) {
            stringResource(
                if (expression.isBlank()) R.string.calculator_empty else R.string.calculator_not_finished
            )
        } else {
            stringResource(
                R.string.calculator_use,
                CurrencyDisplay.format(result.typed(currency, decimals), currency),
            )
        },
        enabled = result != null,
        onClick = { result?.let(onUse) },
        modifier = Modifier.testTag("calc_set"),
    )
    KeepButton(text = stringResource(R.string.back), onClick = onBack)
}

@Suppress("LongMethod")
@Composable
private fun CalculatorKeys(
    expression: String,
    onExpressionChange: (String) -> Unit,
    currency: String,
    decimals: Int,
    standardKeypad: Boolean,
) {
    AmountKeyboard(
        forCalculator = true,
        isStandardLayout = standardKeypad,
        zeroRow = {
            KeypadKey(
                text = "C",
                modifier = Modifier.weight(1f).testTag("key_C"),
                isAction = true,
                onClick = {
                    onExpressionChange("")
                }
            )

            KeypadKey(
                text = "(",
                modifier = Modifier.weight(1f).testTag("key_("),
                isAction = true,
                onClick = {
                    onExpressionChange(expression + "(")
                }
            )

            KeypadKey(
                text = ")",
                modifier = Modifier.weight(1f).testTag("key_)"),
                isAction = true,
                onClick = {
                    onExpressionChange(expression + ")")
                }
            )

            KeypadKey(
                text = "÷",
                modifier = Modifier.weight(1f).testTag("key_/"),
                isAction = true,
                onClick = {
                    onExpressionChange(handleOperator(expression, "÷"))
                }
            )
        },
        firstRowExtra = {
            KeypadKey(
                text = "×",
                modifier = Modifier.weight(1f).testTag("key_*"),
                isAction = true,
                onClick = {
                    onExpressionChange(handleOperator(expression, "×"))
                }
            )
        },
        secondRowExtra = {
            KeypadKey(
                text = "−",
                modifier = Modifier.weight(1f).testTag("key_-"),
                isAction = true,
                onClick = {
                    onExpressionChange(handleOperator(expression, "−"))
                }
            )
        },
        thirdRowExtra = {
            KeypadKey(
                text = "+",
                modifier = Modifier.weight(1f).testTag("key_+"),
                isAction = true,
                onClick = {
                    onExpressionChange(handleOperator(expression, "+"))
                }
            )
        },
        fourthRowExtra = {
            KeypadKey(
                text = "=",
                modifier = Modifier.weight(1f).testTag("key_="),
                isAction = true,
                onClick = {
                    calculate(expression)?.let { onExpressionChange(it.typed(currency, decimals)) }
                }
            )
        },

        onNumberPressed = {
            onExpressionChange(formatExpression(expression + it, currency, decimals))
        },
        onDecimalPoint = {
            onExpressionChange(formatExpression(expression + localDecimalSeparator(), currency, decimals))
        },
        onBackspace = {
            if (expression.isNotEmpty()) {
                onExpressionChange(expression.dropLast(1))
            }
        }
    )
}

private fun handleOperator(expression: String, operator: String): String {
    return if (expression.isNotEmpty() && expression.last().isOperator()) {
        expression.dropLast(1) + operator
    } else {
        expression + operator
    }
}

private fun Char.isOperator(): Boolean = when (this) {
    '+', '−', '×', '÷' -> true
    else -> false
}

private fun formatExpression(expression: String, currency: String, decimals: Int): String {
    var formattedExpression = expression

    expression
        .split("(", ")", "÷", "×", "−", "+")
        .ifEmpty {
            // handle only number expression formatting
            listOf(expression)
        }
        .forEach { part ->
            val numberPart = part.amountToDoubleOrNull()
            if (numberPart != null) {
                val formattedPart = formatInputAmount(
                    currency = currency,
                    amount = part,
                    newSymbol = "",
                    decimalCountMax = decimals
                )

                if (formattedPart != null) {
                    formattedExpression = formattedExpression.replace(part, formattedPart)
                }
            }
        }

    return formattedExpression
}

internal fun calculate(expression: String): Double? {
    return try {
        // Keval doesn't support negative numbers, so we add a zero in front of the expression
        val expression = buildString {
            for (char in expression) {
                when (char) {
                    '÷' -> this.append('/')
                    '×' -> this.append('*')
                    '−' -> this.append('-')
                    else -> this.append(char)
                }
            }
        }
        val modifiedExpression = if (expression.startsWith("-")) "0$expression" else expression
        Keval.eval(modifiedExpression.normalizeExpression())
    } catch (e: Exception) {
        null
    }
}

/** For screenshot tests. */
@Composable
internal fun CalculatorSheetUiTest(expression: String) {
    SheetContent {
        CalculatorContent(
            expression = expression,
            onExpressionChange = {},
            currency = "EUR",
            decimals = CalculatorDecimals,
            standardKeypad = false,
            onBack = {},
            onUse = {},
        )
    }
}
