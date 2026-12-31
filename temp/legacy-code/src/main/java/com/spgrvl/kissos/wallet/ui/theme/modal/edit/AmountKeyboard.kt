package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.domain.di.FeaturesEntryPoint
import com.spgrvl.kissos.legacy.utils.localDecimalSeparator
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.KeypadIconKey
import com.spgrvl.kissos.wallet.ui.theme.components.KeypadKey
import dagger.hilt.android.EntryPointAccessors

/** Whether the keypads start with 1, 2, 3 like a phone's, instead of 7, 8, 9: the user's own setting. */
@Composable
internal fun rememberStandardKeypad(): Boolean {
    val context = LocalContext.current
    val features = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            FeaturesEntryPoint::class.java
        ).getFeatures()
    }
    return features.standardKeypadLayout.asEnabledState()
}

@Suppress("LongParameterList")
@Composable
internal fun AmountKeyboard(
    forCalculator: Boolean,
    isStandardLayout: Boolean,
    onNumberPressed: (String) -> Unit,
    onDecimalPoint: () -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    zeroRow: (@Composable RowScope.() -> Unit)? = null,
    firstRowExtra: (@Composable RowScope.() -> Unit)? = null,
    secondRowExtra: (@Composable RowScope.() -> Unit)? = null,
    thirdRowExtra: (@Composable RowScope.() -> Unit)? = null,
    fourthRowExtra: (@Composable RowScope.() -> Unit)? = null,
) {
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
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (zeroRow != null) KeysRow(zeroRow)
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
                    0 -> firstRowExtra?.invoke(this)
                    1 -> secondRowExtra?.invoke(this)
                    2 -> thirdRowExtra?.invoke(this)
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
            fourthRowExtra?.invoke(this)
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
