package com.spgrvl.kissos.banknotifications

import android.content.Context
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentRefresher
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.PaymentTitles
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.R
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class LocalizedPaymentTitles @Inject constructor(
    @ApplicationContext
    private val context: Context,
) : PaymentTitles {
    override fun accountCharge(): String = AppLanguage.localized(context).getString(R.string.account_charge)
}

/** Keeps the notifications still shown in step: no "Add it?" for a purchase that was added meanwhile. */
class WaitingPaymentRefresher @Inject constructor(
    private val dao: BankNotificationDao,
    private val payments: DetectedPayments,
    private val notifier: DetectedPaymentNotifier,
) : DetectedPaymentRefresher {
    override suspend fun refresh() {
        val shown = notifier.shown()
        if (shown.isEmpty()) return
        dao.observeAllPayments().first().forEach { payment ->
            when {
                !notifier.isIn(shown, payment.id) -> Unit
                payment.status == DetectedPaymentStatus.NEW -> notifier.showDetected(payments.draft(payment))
                payment.status == DetectedPaymentStatus.MATCHED -> notifier.cancel(payment.id)
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface BankNotificationsBindingsModule {
    @Binds
    fun bindRefresher(refresher: WaitingPaymentRefresher): DetectedPaymentRefresher

    @Binds
    fun bindTitles(titles: LocalizedPaymentTitles): PaymentTitles
}
