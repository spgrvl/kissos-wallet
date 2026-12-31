package com.spgrvl.kissos.widget.transaction

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import com.spgrvl.kissos.widgets.KissosWidget
import com.spgrvl.kissos.widgets.KissosWidgetReceiver
import com.spgrvl.kissos.widgets.SingleButton
import com.spgrvl.kissos.widgets.WidgetButton
import com.spgrvl.kissos.widgets.WidgetButtons
import com.spgrvl.kissos.widgets.WidgetCard
import com.spgrvl.kissos.widgets.allAddButtons
import com.spgrvl.kissos.widgets.expenseButton
import com.spgrvl.kissos.widgets.receiptButton

// The receivers' names stay as they were, or the widgets already on home screens would disappear

/** Everything that can be added, one button each. */
class AddTransactionWidget : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAdd(padding = 10.dp)
}

/** The same, in less space. */
class AddTransactionWidgetCompact : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAdd(padding = 6.dp)
}

/** Only a button that scans a receipt. */
class ReceiptButtonWidget : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OneButton { receiptButton() }
}

/** Only a button that adds an expense. */
class ExpenseButtonWidget : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OneButton { expenseButton() }
}

val AddWidgets: List<Class<out KissosWidgetReceiver>> = listOf(
    AddTransactionWidget::class.java,
    AddTransactionWidgetCompact::class.java,
    ReceiptButtonWidget::class.java,
    ExpenseButtonWidget::class.java,
)

private class QuickAdd(private val padding: Dp) : KissosWidget<Unit>() {
    override suspend fun load(context: Context): Unit = Unit

    @Composable
    override fun Content(data: Unit) {
        val size = LocalSize.current
        WidgetCard(onClick = null, padding = padding) {
            WidgetButtons(
                buttons = allAddButtons(),
                width = size.width - padding * 2,
                height = size.height - padding * 2,
            )
        }
    }
}

private class OneButton(private val button: @Composable () -> WidgetButton) : KissosWidget<Unit>() {
    override suspend fun load(context: Context): Unit = Unit

    @Composable
    override fun Content(data: Unit) {
        val size = LocalSize.current
        SingleButton(button = button(), width = size.width, height = size.height)
    }
}
