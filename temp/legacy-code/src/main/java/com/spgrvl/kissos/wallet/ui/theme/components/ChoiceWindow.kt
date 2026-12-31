package com.spgrvl.kissos.wallet.ui.theme.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.modal.SheetTitle
import kotlinx.collections.immutable.ImmutableList

/**
 * How a choice looks in a list.
 *
 * @param iconName one of the app's icons; [defaultIcon] shows when there's none
 * @param color what the icon is on, e.g. the category's color
 * @param detail a few words under the name
 * @param value e.g. how much money an account has
 */
@Immutable
class ChoiceLook(
    @DrawableRes val defaultIcon: Int,
    val iconName: String? = null,
    val color: Color? = null,
    val detail: String? = null,
    val value: String? = null,
)

/** Picks one of a few options; picking one closes it. [more] goes under them, e.g. to add one. */
@Suppress("LongParameterList")
@Composable
fun <T> ChoiceDialog(
    title: String,
    options: ImmutableList<T>,
    selected: T,
    name: @Composable (T) -> String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    look: @Composable (T) -> ChoiceLook? = { null },
    more: (@Composable ColumnScope.() -> Unit)? = null,
    onPick: (T) -> Unit,
) {
    SheetWindow(onDismiss = onDismiss, modifier = modifier) {
        SheetTitle(title)
        Choices(options = options, selected = selected, name = name, look = look, more = more, onPick = onPick)
    }
}

@Suppress("LongParameterList")
@Composable
fun <T> Choices(
    options: ImmutableList<T>,
    selected: T,
    name: @Composable (T) -> String,
    look: @Composable (T) -> ChoiceLook?,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    more: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(modifier.selectableGroup()) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selected
            ChoiceRow(
                name = name(option),
                look = look(option),
                isSelected = isSelected,
                modifier = Modifier.selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = { onPick(option) },
                ),
                isLast = more == null && index == options.lastIndex,
            )
        }
        more?.invoke(this)
    }
}

/** Something in a list that turns on or off, from anywhere on it. */
@Suppress("LongParameterList")
@Composable
fun SwitchChoice(
    @DrawableRes icon: Int,
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isLast: Boolean = false,
) {
    ChoiceRow(
        name = text,
        look = ChoiceLook(defaultIcon = icon, detail = detail),
        isSelected = false,
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        isLast = isLast,
    ) {
        Switch(
            checked = checked,
            // The whole row is the switch
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = UI.colors.primaryFill,
                checkedThumbColor = UI.colors.onPrimary,
            )
        )
    }
}

/** Something else to do from a list, e.g. to add one to it. */
@Composable
fun ChoiceAction(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isLast: Boolean = true,
) {
    ChoiceRow(
        name = text,
        look = ChoiceLook(defaultIcon = icon, color = UI.colors.primaryTint, detail = detail),
        isSelected = false,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        iconColor = UI.colors.primary,
        isLast = isLast,
    )
}

@Composable
private fun ChoiceRow(
    name: String,
    look: ChoiceLook?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    iconColor: Color? = null,
    isLast: Boolean = false,
    end: @Composable () -> Unit = { Tick(isSelected) },
) {
    val valueBelow = LocalDensity.current.fontScale >= LargeText
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (look != null) ChoiceIcon(look = look, isSelected = isSelected, iconColor = iconColor)
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = UI.typo.nB1.style(fontWeight = FontWeight.Bold).copy(fontSize = 17.sp)
                )
                listOfNotNull(look?.detail, look?.value.takeIf { valueBelow }).forEach {
                    Text(
                        text = it,
                        style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    )
                }
            }
            if (!valueBelow) {
                look?.value?.let { Text(text = it, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)) }
            }
            end()
        }
        if (!isLast) HorizontalDivider(color = UI.colors.medium)
    }
}

@Composable
private fun Tick(isSelected: Boolean) {
    if (isSelected) {
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(R.drawable.ic_tick),
            contentDescription = null,
            tint = UI.colors.primary,
        )
    } else {
        Spacer(Modifier.size(24.dp))
    }
}

@Composable
private fun ChoiceIcon(look: ChoiceLook, isSelected: Boolean, iconColor: Color?) {
    val tint = iconColor ?: when {
        look.color != null -> cardTextColor(look.color)
        isSelected -> UI.colors.primary
        else -> UI.colors.pureInverse
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(look.color ?: if (isSelected) UI.colors.primaryTint else UI.colors.medium),
        contentAlignment = Alignment.Center,
    ) {
        if (look.iconName != null) {
            ItemIconSDefaultIcon(iconName = look.iconName, defaultIcon = look.defaultIcon, tint = tint)
        } else {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(look.defaultIcon),
                contentDescription = null,
                tint = tint,
            )
        }
    }
}

/** Picks one of the [accounts], or adds one. */
@Suppress("LongParameterList")
@Composable
fun AccountDialog(
    title: String,
    accounts: ImmutableList<Account>,
    selected: Account?,
    onDismiss: () -> Unit,
    onPick: (Account) -> Unit,
    modifier: Modifier = Modifier,
    onAdd: (() -> Unit)? = null,
) {
    val details = rememberChoiceDetails()
    ChoiceDialog(
        modifier = modifier,
        title = title,
        options = accounts,
        selected = accounts.find { it.id == selected?.id },
        name = { it?.name.orEmpty() },
        look = { details.account(it?.id) },
        onDismiss = onDismiss,
        more = onAdd?.let {
            {
                ChoiceAction(
                    icon = R.drawable.ic_plus_line,
                    text = stringResource(R.string.add_an_account),
                    onClick = it,
                )
            }
        },
        onPick = { account -> account?.let(onPick) },
    )
}

/** "Which account did you pay from?", or the one that fits the [type]. */
@Composable
fun whichAccount(type: TransactionType, isTo: Boolean = false): String = stringResource(
    when (type) {
        TransactionType.EXPENSE -> R.string.paid_from_where
        TransactionType.INCOME -> R.string.received_where
        TransactionType.TRANSFER -> if (isTo) R.string.transfer_to_where else R.string.transfer_from_where
    }
)

@Composable
fun typeLook(type: TransactionType): ChoiceLook = when (type) {
    TransactionType.EXPENSE ->
        ChoiceLook(defaultIcon = R.drawable.ic_expense, detail = stringResource(R.string.type_expense_detail))

    TransactionType.INCOME ->
        ChoiceLook(defaultIcon = R.drawable.ic_income, detail = stringResource(R.string.type_income_detail))

    TransactionType.TRANSFER ->
        ChoiceLook(defaultIcon = R.drawable.ic_transfer, detail = stringResource(R.string.type_transfer_detail))
}
