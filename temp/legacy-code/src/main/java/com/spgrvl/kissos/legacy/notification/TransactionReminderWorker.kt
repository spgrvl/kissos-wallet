package com.spgrvl.kissos.wallet.domain.deprecated.logic.notification

import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.read.TransactionDao
import com.spgrvl.kissos.domain.AppStarter
import com.spgrvl.kissos.legacy.utils.atEndOfDay
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.android.notification.KissosNotificationChannel
import com.spgrvl.kissos.wallet.android.notification.NotificationService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class TransactionReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val transactionDao: TransactionDao,
    private val notificationService: NotificationService,
    private val sharedPrefs: SharedPrefs,
    private val appStarter: AppStarter,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) : CoroutineWorker(appContext, params) {

    companion object {
        const val MINIMUM_TRANSACTIONS_PER_DAY = 1
    }

    override suspend fun doWork() = withContext(Dispatchers.IO) {
        val transactionsToday = with(timeConverter) {
            transactionDao.findAllBetween(
                startDate = timeProvider.localDateNow().atStartOfDay().toUTC(),
                endDate = timeProvider.localDateNow().atEndOfDay().toUTC(),
            )
        }

        val showNotifications = fetchShowNotifications()

        // Double check is needed because the user can switch off notifications in settings after it has been scheduled to show notifications for the next day
        if (transactionsToday.size < MINIMUM_TRANSACTIONS_PER_DAY && showNotifications) {
            // Have less than 1 two transactions today, remind them

            val notification = notificationService
                .defaultKissosNotification(
                    channel = KissosNotificationChannel.TRANSACTION_REMINDER,
                    priority = NotificationCompat.PRIORITY_HIGH
                )
                .setContentTitle("Kissos")
                .setContentText(randomText())
                .setContentIntent(
                    PendingIntent.getActivity(
                        applicationContext,
                        1,
                        appStarter.getRootIntent(),
                        PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_UPDATE_CURRENT
                                or PendingIntent.FLAG_IMMUTABLE
                    )
                )

            notificationService.showNotification(notification, 1)
        }

        return@withContext Result.success()
    }

    /** In the app's language: in the background Android may keep the context in the phone's. */
    private fun randomText(): String =
        AppLanguage.localized(applicationContext).getString(
            listOf(R.string.notification_1, R.string.notification_2, R.string.notification_3).random()
        )

    private fun fetchShowNotifications(): Boolean =
        sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true)
}
