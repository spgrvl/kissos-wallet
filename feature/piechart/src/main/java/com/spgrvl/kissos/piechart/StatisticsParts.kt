package com.spgrvl.kissos.piechart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.Gray
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.KissosDark
import com.spgrvl.kissos.wallet.ui.theme.Orange
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.cardTextColor
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import com.spgrvl.kissos.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

private const val PlainAlpha = 0.14f

@Composable
internal fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

/** Expenses or income, and what else the page can be set to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Choices(
    type: TransactionType,
    onType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
    more: @Composable () -> Unit = {},
) {
    FlowRow(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(TransactionType.EXPENSE to R.string.expenses, TransactionType.INCOME to R.string.income)
            .forEach { (choice, label) ->
                val selected = choice == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) UI.colors.primary else UI.colors.primary.copy(alpha = PlainAlpha))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onType(choice) })
                        .heightIn(min = 48.dp)
                        .testTag("statistics_${choice.name}")
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(label),
                        style = UI.typo.nB2.style(
                            color = if (selected) White else UI.colors.pureInverse,
                            fontWeight = FontWeight.Bold,
                        )
                    )
                }
            }
        more()
    }
}

/** One category: its icon, what's said about it, and its amount. */
@Suppress("LongParameterList")
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryLine(
    item: CategoryAmount,
    currency: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    under: @Composable () -> Unit = {},
) {
    val background = categoryColor(item)
    Column(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ItemIconSDefaultIcon(
                    iconName = item.category?.icon?.id,
                    defaultIcon = R.drawable.ic_custom_category_s,
                    tint = cardTextColor(background),
                )
            }
            Column(Modifier.weight(1f)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        modifier = Modifier.padding(end = 12.dp),
                        text = categoryName(item),
                        style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = money(item.amount, currency),
                        style = UI.typo.nB2.style(fontWeight = FontWeight.ExtraBold)
                    )
                }
                Text(
                    text = details,
                    style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
                )
                under()
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = UI.colors.medium)
    }
}

@Composable
internal fun categoryName(item: CategoryAmount): String =
    item.category?.name?.value ?: stringResource(R.string.unspecified)

internal fun categoryColor(item: CategoryAmount): Color = item.category?.color?.value?.toComposeColor() ?: Gray

@Suppress("MagicNumber")
internal fun previewAmounts(): ImmutableList<CategoryAmount> = listOf(
    Triple("Home", KissosDark, 460.0),
    Triple("Groceries", Green, 195.3),
    Triple("Food", Orange, 62.65),
).map { (name, color, amount) ->
    CategoryAmount(
        category = Category(
            name = NotBlankTrimmedString.unsafe(name),
            color = ColorInt(color.toArgb()),
            icon = null,
            id = CategoryId(UUID.nameUUIDFromBytes(name.toByteArray())),
            orderNum = 0.0,
        ),
        amount = amount,
    )
}.plus(CategoryAmount(category = null, amount = 22.0, isCategoryUnspecified = true)).toImmutableList()
