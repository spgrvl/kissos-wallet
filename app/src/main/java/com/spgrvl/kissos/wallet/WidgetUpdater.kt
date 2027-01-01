package com.spgrvl.kissos.wallet

import android.content.Context
import com.spgrvl.kissos.data.db.KissosRoomDatabase
import com.spgrvl.kissos.widget.balance.MoneyWidgets
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/** Keeps the widgets' numbers right, wherever a change comes from: a page, a bank payment or an import. */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: Lazy<KissosRoomDatabase>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("SpreadOperator")
    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            database.get().invalidationTracker
                .createFlow(*Tables, emitInitialState = false)
                .debounce(Settled)
                .collect { MoneyWidgets.refresh(context) }
        }
    }

    private companion object {
        val Tables = arrayOf("transactions", "accounts", "categories", "budgets", "settings", "exchange_rates")

        /** Saving a transaction, or importing thousands, is several changes in a row. */
        val Settled = 500.milliseconds
    }
}
