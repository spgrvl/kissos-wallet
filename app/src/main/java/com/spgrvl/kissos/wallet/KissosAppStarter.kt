package com.spgrvl.kissos.wallet

import android.content.Context
import android.content.Intent
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.domain.AppStarter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject

class KissosAppStarter @Inject constructor(
    @ApplicationContext
    private val context: Context
) : AppStarter {

    override fun getRootIntent(): Intent {
        return Intent(context, RootActivity::class.java)
    }

    override fun defaultStartIntent(): Intent {
        return getRootIntent().apply {
            applyWidgetStartFlags()
        }
    }

    override fun addTransactionStartIntent(type: TransactionType): Intent {
        return getRootIntent().apply {
            // A distinct action per type keeps the widgets' PendingIntents apart,
            // because Intent.filterEquals() ignores extras.
            action = "$ACTION_ADD_TRANSACTION_PREFIX${type.name}"
            putExtra(RootViewModel.EXTRA_ADD_TRANSACTION_TYPE, type)
            applyWidgetStartFlags()
        }
    }

    override fun addExpenseStartIntent(categoryId: UUID): Intent =
        addTransactionStartIntent(TransactionType.EXPENSE)
            .setAction("$ACTION_ADD_TRANSACTION_PREFIX$categoryId")
            .putExtra(RootViewModel.EXTRA_CATEGORY_ID, categoryId.toString())

    override fun scanReceiptStartIntent(): Intent = pageStartIntent(RootViewModel.ACTION_SCAN_RECEIPT)

    override fun limitsStartIntent(): Intent = pageStartIntent(RootViewModel.ACTION_LIMITS)

    override fun plannedPaymentsStartIntent(): Intent = pageStartIntent(RootViewModel.ACTION_PLANNED_PAYMENTS)

    private fun pageStartIntent(page: String): Intent = getRootIntent().apply {
        action = page
        applyWidgetStartFlags()
    }

    private fun Intent.applyWidgetStartFlags() {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    private companion object {
        const val ACTION_ADD_TRANSACTION_PREFIX = "com.spgrvl.kissos.wallet.ACTION_ADD_TRANSACTION_"
    }
}
