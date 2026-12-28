package com.spgrvl.kissos.main

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.navigation.EditPlannedScreen
import com.spgrvl.kissos.navigation.EditTransactionScreen
import com.spgrvl.kissos.navigation.Screen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection

private const val ReceiptAlpha = 0.18f

/** What the user wants to add. The two most common ones are big, and each says what it's for. */
@Composable
fun AddScreen(modifier: Modifier = Modifier) {
    val nav = navigation()

    // In place of this page, so that saving goes back to where the user came from
    fun open(screen: Screen) {
        nav.back()
        nav.navigateTo(screen)
    }

    fun new(type: TransactionType) = open(EditTransactionScreen(initialTransactionId = null, type = type))

    MenuPage(title = stringResource(R.string.what_to_add), modifier = modifier) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BigChoice(
                    icon = R.drawable.ic_vue_edu_pen,
                    title = stringResource(R.string.expense),
                    description = stringResource(R.string.add_expense_description),
                    background = UI.colors.primary,
                    color = White,
                    onClick = { new(TransactionType.EXPENSE) },
                )
                BigChoice(
                    icon = R.drawable.ic_scan_receipt,
                    title = stringResource(R.string.receipt),
                    description = stringResource(R.string.add_receipt_description),
                    background = UI.colors.green.copy(alpha = ReceiptAlpha),
                    color = UI.colors.pureInverse,
                    onClick = {
                        open(
                            EditTransactionScreen(
                                initialTransactionId = null,
                                type = TransactionType.EXPENSE,
                                scanReceipt = true,
                            )
                        )
                    },
                )
            }
        }
        item { MenuSection(stringResource(R.string.add_less_often)) }
        item {
            MenuRow(
                icon = R.drawable.ic_income,
                title = stringResource(R.string.add_income_title),
                description = stringResource(R.string.add_income_description),
                onClick = { new(TransactionType.INCOME) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_money_transfer,
                title = stringResource(R.string.add_transfer_title),
                description = stringResource(R.string.add_transfer_description),
                onClick = { new(TransactionType.TRANSFER) },
            )
        }
        item {
            MenuRow(
                icon = R.drawable.ic_vue_main_calendar,
                title = stringResource(R.string.add_monthly_title),
                description = stringResource(R.string.add_monthly_description),
                onClick = {
                    open(
                        EditPlannedScreen(
                            type = TransactionType.EXPENSE,
                            plannedPaymentRuleId = null,
                            typeChosen = true,
                        )
                    )
                },
            )
        }
    }
}

@Composable
private fun BigChoice(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    background: Color,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 88.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(32.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
        )
        Column(Modifier.weight(1f)) {
            Text(text = title, style = UI.typo.b1.style(color = color, fontWeight = FontWeight.ExtraBold))
            Text(text = description, style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Medium))
        }
    }
}

/** For screenshot tests. */
@Composable
internal fun AddScreenUiTest(dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        AddScreen()
    }
}
