package com.spgrvl.kissos.widget.balance

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.Alignment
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
import com.spgrvl.kissos.widgets.WidgetButtons
import com.spgrvl.kissos.widgets.WidgetCard
import com.spgrvl.kissos.widgets.WidgetColors
import com.spgrvl.kissos.widgets.WidgetMessage
import com.spgrvl.kissos.widgets.WidgetText
import com.spgrvl.kissos.widgets.allAddButtons
import com.spgrvl.kissos.widgets.appContext
import com.spgrvl.kissos.widgets.expenseButton
import com.spgrvl.kissos.widgets.openApp
import com.spgrvl.kissos.widgets.receiptButton
import com.spgrvl.kissos.widgets.shape
import com.spgrvl.kissos.widgets.textGrowth

internal val Padding = 14.dp
internal val WideWidget = 260.dp
private val TallWidget = 230.dp
private val MediumWidget = 130.dp
private val NumberHeight = 58.dp
private val CardsHeight = 56.dp
private val TwoButtons = 160.dp
private val Space = 10.dp

/** Income minus expenses of the month, and buttons to add more: as many as there's room for. */
internal class MonthWidget : KissosWidget<MonthTotals?>() {
    override suspend fun load(context: Context): MonthTotals? = context.widgetData.totals().month()

    @Composable
    override fun Content(data: MonthTotals?) {
        val size = LocalSize.current
        val width = size.width - Padding * 2
        val height = size.height - Padding * 2
        if (data == null) return OpenKissosFirst(width)

        val top = NumberHeight * LocalContext.current.textGrowth()
        val isWide = size.width >= WideWidget
        WidgetCard(onClick = openApp(LocalContext.current) { defaultStartIntent() }, padding = Padding) {
            when {
                size.height >= TallWidget && isWide -> {
                    val cards = CardsHeight * LocalContext.current.textGrowth()
                    Number(data, width, explained = true)
                    Spacer(GlanceModifier.height(Space))
                    IncomeAndExpenses(data, width)
                    Spacer(GlanceModifier.height(Space))
                    WidgetButtons(allAddButtons(), width, height - top - cards - Space * 2)
                }

                size.height >= MediumWidget && isWide -> {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Number(data, width * NumberPart, GlanceModifier.defaultWeight())
                        IncomeOverExpenses(data, width * (1 - NumberPart))
                    }
                    Spacer(GlanceModifier.height(Space))
                    WidgetButtons(allAddButtons(), width, height - top - Space)
                }

                size.height >= MediumWidget -> {
                    Number(data, width)
                    Spacer(GlanceModifier.height(Space))
                    WidgetButtons(listOf(expenseButton(), receiptButton()), width, height - top - Space)
                }

                isWide -> Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Number(data, width - TwoButtons - Space, GlanceModifier.defaultWeight())
                    WidgetButtons(listOf(expenseButton(), receiptButton()), TwoButtons, height)
                }

                else -> Number(data, width)
            }
        }
    }
}

private const val NumberPart = 0.52f

@Composable
private fun Number(
    totals: MonthTotals,
    width: Dp,
    modifier: GlanceModifier = GlanceModifier,
    explained: Boolean = false,
) {
    val texts = appContext()
    val month = totals.month.name(texts)
    Column(modifier) {
        WidgetText(
            text = if (explained) texts.getString(R.string.widget_month_explained, month) else month,
            size = 14f,
            width = width,
            color = WidgetColors.muted,
        )
        WidgetText(text = totals.left.signed(texts), size = 28f, width = width, bold = true)
    }
}

@Composable
private fun IncomeAndExpenses(totals: MonthTotals, width: Dp) {
    val texts = appContext()
    val cardWidth = (width - 8.dp) / 2 - 24.dp
    Row(GlanceModifier.fillMaxWidth()) {
        SumCard(texts.getString(R.string.income), totals.income.text(texts), cardWidth)
        Spacer(GlanceModifier.width(8.dp))
        SumCard(texts.getString(R.string.expenses), totals.expenses.text(texts), cardWidth)
    }
}

@Composable
private fun RowScope.SumCard(label: String, amount: String, width: Dp) {
    Column(
        GlanceModifier
            .defaultWeight()
            .shape(WidgetR.drawable.widget_button, WidgetColors.soft)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        WidgetText(text = label, size = 13f, width = width, color = WidgetColors.muted)
        WidgetText(text = amount, size = 16f, width = width, bold = true)
    }
}

@Composable
private fun IncomeOverExpenses(totals: MonthTotals, width: Dp) {
    val texts = appContext()
    Column(horizontalAlignment = Alignment.End) {
        listOf(R.string.income to totals.income, R.string.expenses to totals.expenses).forEach { (label, amount) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetText(text = texts.getString(label), size = 13f, color = WidgetColors.muted)
                Spacer(GlanceModifier.width(6.dp))
                WidgetText(text = amount.text(texts), size = 14f, width = width * AmountPart, bold = true)
            }
        }
    }
}

private const val AmountPart = 0.58f

/** Before the app is set up there's nothing to show. */
@Composable
internal fun OpenKissosFirst(width: Dp) {
    val texts = appContext()
    WidgetMessage(
        title = "Kissos",
        text = texts.getString(R.string.widget_open_first),
        width = width,
        onClick = openApp(LocalContext.current) { defaultStartIntent() },
    )
}
