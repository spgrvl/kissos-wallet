package com.spgrvl.kissos.widget.balance

import android.content.Context
import androidx.annotation.Keep
import androidx.glance.appwidget.GlanceAppWidget
import com.spgrvl.kissos.widgets.KissosWidgetReceiver
import com.spgrvl.kissos.widgets.WidgetBase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** The widgets that show the user's data. */
object MoneyWidgets {
    private val receivers = listOf(
        WalletBalanceWidgetReceiver::class.java,
        AccountsWidgetReceiver::class.java,
        LimitWidgetReceiver::class.java,
        UsualExpensesWidgetReceiver::class.java,
        NextPaymentsWidgetReceiver::class.java,
        LatestTransactionsWidgetReceiver::class.java,
    )

    /** Loads their data again. */
    fun refresh(context: Context) {
        receivers.forEach { WidgetBase.updateBroadcast(context, it) }
    }
}

/** The month. Its name stays as it was, or the widgets already on home screens would disappear. */
@Keep
class WalletBalanceWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthWidget()
}

@Keep
class AccountsWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AccountsWidget()
}

@Keep
class LimitWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LimitWidget()
}

@Keep
class UsualExpensesWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UsualExpensesWidget()
}

@Keep
class NextPaymentsWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextPaymentsWidget()
}

@Keep
class LatestTransactionsWidgetReceiver : KissosWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LatestTransactionsWidget()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface MoneyWidgetEntryPoint {
    fun totals(): WidgetTotals
    fun lists(): WidgetLists
}

internal val Context.widgetData: MoneyWidgetEntryPoint
    get() = EntryPointAccessors.fromApplication(applicationContext, MoneyWidgetEntryPoint::class.java)
