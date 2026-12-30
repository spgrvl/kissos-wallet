package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import kotlinx.collections.immutable.ImmutableList

/** From this text size, buttons and amounts go under each other. */
const val LargeText = 1.3f
private const val SuggestionsShown = 4

/** The amount a page is about; a tap changes it. */
@Composable
fun BigAmount(amount: Double, currency: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.change_amount), role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .testTag("details_amount"),
        text = CurrencyDisplay.money(LocalContext.current, amount, currency),
        textAlign = TextAlign.Center,
        style = UI.typo.nH1.style(fontWeight = FontWeight.ExtraBold)
    )
}

/**
 * One detail: what it is and, under it, what it's set to, or what a tap does when it's [empty].
 * @param isLoading whether an empty one may be filled in by itself any moment
 */
@Suppress("LongParameterList")
@Composable
fun DetailRow(
    @DrawableRes icon: Int,
    label: String,
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    empty: String = "",
    isLoading: Boolean = false,
    iconContent: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
) {
    val isEmpty = value.isNullOrBlank()
    Column(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(UI.colors.medium, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (iconContent != null) {
                    iconContent()
                } else {
                    Icon(
                        modifier = Modifier.size(22.dp),
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = UI.colors.pureInverse,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
                if (isEmpty && isLoading) {
                    LoadingText(Modifier.padding(top = 4.dp))
                } else {
                    Text(
                        text = if (isEmpty) empty else value.orEmpty(),
                        style = UI.typo.nB2.style(
                            color = if (isEmpty) UI.colors.primary else UI.colors.pureInverse,
                            fontWeight = FontWeight.Bold,
                        )
                    )
                }
            }
            if (end != null) {
                end()
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = secondaryTextColor,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

/** In the place of a text, or a [isBig] amount, that isn't known yet. */
@Composable
fun LoadingText(modifier: Modifier = Modifier, isBig: Boolean = false) {
    Box(
        modifier
            .size(width = if (isBig) 180.dp else 140.dp, height = if (isBig) 44.dp else 16.dp)
            .background(UI.colors.medium, RoundedCornerShape(if (isBig) 14.dp else 8.dp))
    )
}

@Composable
fun typeName(type: TransactionType): String = stringResource(
    when (type) {
        TransactionType.INCOME -> R.string.add_income_title
        TransactionType.EXPENSE -> R.string.expense
        TransactionType.TRANSFER -> R.string.transfer
    }
)

@Composable
fun CategoryRow(category: Category?, onClick: () -> Unit, isLoading: Boolean = false) {
    DetailRow(
        icon = R.drawable.ic_custom_category_s,
        label = stringResource(R.string.category),
        value = category?.name?.value,
        empty = stringResource(R.string.add_a_category),
        isLoading = isLoading,
        onClick = onClick,
        iconContent = category?.let {
            {
                ItemIconSDefaultIcon(
                    iconName = category.icon?.id,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    tint = UI.colors.pureInverse,
                )
            }
        },
    )
}

/** Side by side, or one under the other when the text is large. */
@Composable
fun ButtonsRow(modifier: Modifier = Modifier, buttons: @Composable (Modifier) -> Unit) {
    val padding = modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    if (LocalDensity.current.fontScale >= LargeText) {
        Column(modifier = padding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            buttons(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = padding.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            buttons(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Suppress("LongParameterList")
@Composable
fun ActionButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = UI.colors.pureInverse,
    background: Color = UI.colors.medium,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
        )
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = text,
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

/** Types a name or a note, or a number. */
@Suppress("LongParameterList")
@Composable
fun TextDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
    singleLine: Boolean = true,
    isNumber: Boolean = false,
    suggestions: Set<String> = emptySet(),
    onType: (String) -> Unit = {},
) {
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("details_text"),
                    value = value,
                    singleLine = singleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        keyboardType = if (isNumber) KeyboardType.Number else KeyboardType.Text,
                        imeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone(value.text) }),
                    onValueChange = {
                        val typed = it.text != value.text
                        value = it
                        if (typed) onType(it.text)
                    },
                )
                suggestions.filter { it != value.text }.take(SuggestionsShown).forEach { suggestion ->
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onDone(suggestion) }
                            .padding(vertical = 14.dp),
                        text = suggestion,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(value.text) }) { Text(stringResource(R.string.done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

/** Picks one of the [accounts], or adds one. */
@Composable
fun AccountDialog(
    accounts: ImmutableList<Account>,
    selected: Account?,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onPick: (Account) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceDialog(
        modifier = modifier,
        title = stringResource(R.string.pick_an_account),
        options = accounts,
        selected = accounts.find { it.id == selected?.id },
        name = { it?.name.orEmpty() },
        onDismiss = onDismiss,
        more = {
            TextButton(onClick = onAdd) { Text(stringResource(R.string.add_account)) }
        },
        onPick = { account -> account?.let(onPick) },
    )
}
