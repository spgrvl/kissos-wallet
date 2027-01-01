package com.spgrvl.kissos.widget.balance

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.widget.R as WidgetR
import com.spgrvl.kissos.widgets.KissosWidget
import com.spgrvl.kissos.widgets.WidgetCard
import com.spgrvl.kissos.widgets.WidgetColors
import com.spgrvl.kissos.widgets.WidgetIcon
import com.spgrvl.kissos.widgets.WidgetText
import com.spgrvl.kissos.widgets.appContext
import com.spgrvl.kissos.widgets.inAppLanguage
import com.spgrvl.kissos.widgets.openApp
import com.spgrvl.kissos.widgets.shape
import com.spgrvl.kissos.widgets.textGrowth

private val WithAccounts = 150.dp
private val TotalHeight = 62.dp
private val AccountHeight = 34.dp
private val ChangeWidth = 124.dp

/** All the user's money, how it changed this month, and what is in each account. */
internal class AccountsWidget : KissosWidget<AccountTotals?>() {
    override suspend fun load(context: Context): AccountTotals? =
        context.widgetData.totals().accounts(context, context.inAppLanguage())

    @Composable
    override fun Content(data: AccountTotals?) {
        val size = LocalSize.current
        val width = size.width - Padding * 2
        if (data == null) return OpenKissosFirst(width)

        val isWide = size.width >= WideWidget
        WidgetCard(onClick = openApp(LocalContext.current) { defaultStartIntent() }, padding = Padding) {
            if (isWide) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Total(data, width - ChangeWidth - 8.dp, GlanceModifier.defaultWeight())
                    Change(data, ChangeWidth)
                }
            } else {
                Total(data, width)
            }
            when {
                size.height < WithAccounts -> Unit
                isWide -> {
                    val growth = LocalContext.current.textGrowth()
                    val room = size.height - Padding * 2 - TotalHeight * growth
                    Accounts(data.accounts, width, fitting = (room / (AccountHeight * growth)).toInt())
                }

                else -> {
                    Spacer(GlanceModifier.height(10.dp))
                    Change(data, width)
                }
            }
        }
    }
}

@Composable
private fun Total(totals: AccountTotals, width: Dp, modifier: GlanceModifier = GlanceModifier) {
    val texts = appContext()
    Column(modifier) {
        WidgetText(
            text = texts.getString(R.string.widget_in_accounts),
            size = 14f,
            width = width,
            color = WidgetColors.muted,
        )
        WidgetText(text = totals.total.text(texts), size = 26f, width = width, bold = true)
    }
}

@Composable
private fun Change(totals: AccountTotals, width: Dp) {
    val texts = appContext()
    val textWidth = width - 24.dp
    Column(
        GlanceModifier
            .width(width)
            .shape(WidgetR.drawable.widget_button, WidgetColors.soft)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        WidgetText(text = totals.change.signed(texts), size = 15f, width = textWidth, bold = true)
        WidgetText(
            text = totals.month.inSentence(texts).replaceFirstChar(Char::lowercase),
            size = 13f,
            width = textWidth,
            color = WidgetColors.muted,
        )
    }
}

@Composable
private fun Accounts(accounts: List<WidgetRow>, width: Dp, fitting: Int) {
    val texts = appContext()
    // The last line says how many more there are
    val shown = if (accounts.size <= fitting) accounts else accounts.take((fitting - 1).coerceAtLeast(0))
    val amountWidth = width * AmountPart
    Spacer(GlanceModifier.height(4.dp))
    Column(GlanceModifier.fillMaxWidth()) {
        shown.forEach {
            AccountLine {
                WidgetIcon(icon = it.icon, color = WidgetColors.accent, size = 20.dp)
                Spacer(GlanceModifier.width(10.dp))
                WidgetText(text = it.name, size = 15f, modifier = GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                WidgetText(text = it.amount, size = 15f, width = amountWidth, bold = true)
            }
        }
        val more = accounts.size - shown.size
        if (more > 0 && fitting > 0) {
            AccountLine {
                WidgetText(
                    text = texts.resources.getQuantityString(R.plurals.widget_more_accounts, more, more),
                    size = 14f,
                    color = WidgetColors.muted,
                )
            }
        }
    }
}

private const val AmountPart = 0.45f

@Composable
private fun AccountLine(content: @Composable RowScope.() -> Unit) {
    Column(GlanceModifier.fillMaxWidth()) {
        Line()
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height((AccountHeight - 1.dp) * LocalContext.current.textGrowth()),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun Line() {
    Box(GlanceModifier.fillMaxWidth().height(1.dp).background(WidgetColors.line)) {}
}
