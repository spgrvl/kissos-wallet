package com.spgrvl.kissos.widget.balance

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.widget.R as WidgetR
import com.spgrvl.kissos.widgets.KissosWidget
import com.spgrvl.kissos.widgets.SoftColor
import com.spgrvl.kissos.widgets.WidgetButton
import com.spgrvl.kissos.widgets.WidgetButtons
import com.spgrvl.kissos.widgets.WidgetCard
import com.spgrvl.kissos.widgets.WidgetColors
import com.spgrvl.kissos.widgets.WidgetIcon
import com.spgrvl.kissos.widgets.WidgetMessage
import com.spgrvl.kissos.widgets.WidgetText
import com.spgrvl.kissos.widgets.appContext
import com.spgrvl.kissos.widgets.expenseButton
import com.spgrvl.kissos.widgets.inAppLanguage
import com.spgrvl.kissos.widgets.openApp
import com.spgrvl.kissos.widgets.shape
import com.spgrvl.kissos.widgets.textGrowth

private val ButtonsPadding = 10.dp
private val TitleHeight = 28.dp
private val RowHeight = 47.dp
private const val AmountPart = 0.32f

/** The categories the user picks most: a tap opens a new expense that has the category already. */
internal class UsualExpensesWidget : KissosWidget<List<UsualCategory>?>() {
    override suspend fun load(context: Context): List<UsualCategory>? =
        context.widgetData.lists().usualExpenses(context)

    @Composable
    override fun Content(data: List<UsualCategory>?) {
        val size = LocalSize.current
        if (data == null) return OpenKissosFirst(size.width - Padding * 2)

        val context = LocalContext.current
        val buttons = data.map {
            WidgetButton(
                icon = it.icon,
                label = it.name,
                color = SoftColor.Neutral,
                onClick = openApp(context) { addExpenseStartIntent(it.id) },
            )
        }
        WidgetCard(onClick = null, padding = ButtonsPadding) {
            WidgetButtons(
                buttons = buttons.ifEmpty { listOf(expenseButton()) },
                width = size.width - ButtonsPadding * 2,
                height = size.height - ButtonsPadding * 2,
                sameTextSize = false,
            )
        }
    }
}

/** What the user has to pay next. */
internal class NextPaymentsWidget : KissosWidget<List<WidgetRow>?>() {
    override suspend fun load(context: Context): List<WidgetRow>? =
        context.widgetData.lists().nextPayments(context, context.inAppLanguage())

    @Composable
    override fun Content(data: List<WidgetRow>?) {
        val texts = appContext()
        RowsWidget(
            title = texts.getString(R.string.widget_next_payments),
            rows = data,
            whenEmpty = texts.getString(R.string.widget_no_payments),
            onClick = openApp(LocalContext.current) { plannedPaymentsStartIntent() },
        )
    }
}

internal class LatestTransactionsWidget : KissosWidget<List<WidgetRow>?>() {
    override suspend fun load(context: Context): List<WidgetRow>? =
        context.widgetData.lists().latestTransactions(context, context.inAppLanguage())

    @Composable
    override fun Content(data: List<WidgetRow>?) {
        val texts = appContext()
        RowsWidget(
            title = texts.getString(R.string.latest_transactions),
            rows = data,
            whenEmpty = texts.getString(R.string.widget_no_transactions),
            onClick = openApp(LocalContext.current) { defaultStartIntent() },
        )
    }
}

/** As many of [rows] as there's room for, without the title when it's low. */
@Composable
private fun RowsWidget(title: String, rows: List<WidgetRow>?, whenEmpty: String, onClick: Action) {
    val size = LocalSize.current
    val width = size.width - Padding * 2
    when {
        rows == null -> OpenKissosFirst(width)
        rows.isEmpty() -> WidgetMessage(title = title, text = whenEmpty, width = width, onClick = onClick)
        else -> WidgetCard(onClick = onClick, padding = Padding) {
            val growth = LocalContext.current.textGrowth()
            val height = size.height - Padding * 2
            val hasTitle = height >= (TitleHeight + RowHeight) * growth
            val room = if (hasTitle) height - TitleHeight * growth else height
            if (hasTitle) {
                Box(GlanceModifier.height(TitleHeight * growth)) {
                    WidgetText(text = title, size = 16f, width = width, bold = true)
                }
            }
            Column(GlanceModifier.fillMaxWidth()) {
                rows.take((room / (RowHeight * growth)).toInt().coerceAtLeast(1)).forEachIndexed { index, row ->
                    if (index > 0 || hasTitle) Line()
                    RowLine(row, width, (RowHeight - 1.dp) * growth)
                }
            }
        }
    }
}

@Composable
private fun RowLine(row: WidgetRow, width: Dp, height: Dp) {
    Row(GlanceModifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = GlanceModifier.size(34.dp).shape(WidgetR.drawable.widget_circle, WidgetColors.soft),
            contentAlignment = Alignment.Center,
        ) {
            WidgetIcon(icon = row.icon, color = WidgetColors.ink, size = 20.dp)
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            WidgetText(text = row.name, size = 15f, bold = true)
            WidgetText(text = row.detail, size = 13f, color = WidgetColors.muted)
        }
        Spacer(GlanceModifier.width(8.dp))
        WidgetText(
            text = row.amount,
            size = 15f,
            width = width * AmountPart,
            color = if (row.isIncome) WidgetColors.green else WidgetColors.ink,
            bold = true,
        )
    }
}
