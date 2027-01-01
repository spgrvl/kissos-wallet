package com.spgrvl.kissos.banknotifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.domain.banknotification.DetectedPaymentNotifications
import com.spgrvl.kissos.domain.banknotification.PaymentDraft
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import com.spgrvl.kissos.domain.banknotification.summary
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Kissos's own notification about a payment it detected: add, change or dismiss it, or undo adding it. */
@Singleton
class DetectedPaymentNotifier @Inject constructor(
    @ApplicationContext
    private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    /** For the texts: in the background Android may keep the app's own context in the phone's language. */
    private val texts: Context
        get() = AppLanguage.localized(context)

    fun showDetected(draft: PaymentDraft) {
        val payment = draft.payment
        val texts = texts
        val text = reason(texts, draft)
            ?: texts.getString(R.string.detected_payment_add_to, draft.account?.name?.value.orEmpty())
        val edit = openIntent(payment.id)
        val builder = builder(payment)
            .setContentTitle(title(draft))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            // Shown again when something about it changed, without a sound
            .setOnlyAlertOnce(true)
            .setContentIntent(edit)
        // Android shows three buttons at most
        if (draft.sameAs != null) {
            builder.addAction(0, texts.getString(R.string.same_purchase), action(payment.id, ACTION_SAME))
        }
        when {
            draft.canAddDirectly ->
                builder.addAction(0, texts.getString(R.string.add), action(payment.id, ACTION_ADD))

            draft.canAddAsNew ->
                builder.addAction(0, texts.getString(R.string.add_as_new), action(payment.id, ACTION_ADD_AS_NEW))
        }
        if (draft.sameAs == null || !draft.canAddAsNew) {
            builder.addAction(0, texts.getString(R.string.edit), edit)
        }
        builder.addAction(0, texts.getString(R.string.dismiss), action(payment.id, ACTION_DISMISS))
        notify(payment.id, builder)
    }

    fun showAdded(draft: PaymentDraft) {
        val payment = draft.payment
        val builder = builder(payment)
            .setContentTitle(title(draft))
            .setContentText(texts.getString(R.string.detected_payment_added_to, draft.account?.name?.value.orEmpty()))
            .setSilent(true)
            .setTimeoutAfter(ADDED_TIMEOUT_MS)
            .addAction(0, texts.getString(R.string.undo), action(payment.id, ACTION_UNDO))
        notify(payment.id, builder)
    }

    /** The bank paid interest without saying how much: the user can write it. */
    fun showInterest(sourcePackage: String, postedAt: Instant) {
        val texts = texts
        val text = texts.getString(R.string.bank_interest_text)
        val title = texts.getString(R.string.bank_interest_title, SupportedBankApps.label(context, sourcePackage))
        val write = activity(interestUri, BankNotificationIntents.EXTRA_INTEREST_FROM, sourcePackage)
        val builder = builder(postedAt)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(write)
            .addAction(0, texts.getString(R.string.bank_interest_write), write)
            .addAction(0, texts.getString(R.string.bank_interest_no), broadcast(interestUri, ACTION_DISMISS_INTEREST))
        notify(DetectedPaymentNotifications.INTEREST_TAG, DetectedPaymentNotifications.INTEREST_ID, builder)
    }

    fun cancelInterest() {
        DetectedPaymentNotifications.cancelInterest(context)
    }

    fun cancel(paymentId: UUID) {
        manager.cancel(DetectedPaymentNotifications.TAG, DetectedPaymentNotifications.id(paymentId))
    }

    /** The ids of the notifications about payments that are still shown. */
    fun shown(): Set<Int> = manager.activeNotifications
        .filter { it.tag == DetectedPaymentNotifications.TAG }
        .map { it.id }
        .toSet()

    fun isIn(shown: Set<Int>, paymentId: UUID): Boolean = DetectedPaymentNotifications.id(paymentId) in shown

    private fun title(draft: PaymentDraft): String =
        listOfNotNull(money(texts, draft.payment), draft.title).joinToString(" · ")

    private fun builder(payment: DetectedPaymentEntity): NotificationCompat.Builder = builder(payment.postedAt)

    private fun builder(postedAt: Instant): NotificationCompat.Builder {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(texts.getString(R.string.detected_payments))
                .setDescription(texts.getString(R.string.detected_payments_channel_description))
                .build()
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setWhen(postedAt.toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
    }

    private fun notify(paymentId: UUID, builder: NotificationCompat.Builder) {
        notify(DetectedPaymentNotifications.TAG, DetectedPaymentNotifications.id(paymentId), builder)
    }

    private fun notify(tag: String, id: Int, builder: NotificationCompat.Builder) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) {
            manager.notify(tag, id, builder.build())
        }
    }

    private fun action(paymentId: UUID, action: String): PendingIntent = broadcast(paymentUri(paymentId), action)

    private fun broadcast(uri: Uri, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, DetectedPaymentActionReceiver::class.java)
            .setAction(action)
            .setData(uri),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Opens the expense screen filled in from the payment. */
    private fun openIntent(paymentId: UUID): PendingIntent =
        activity(paymentUri(paymentId), BankNotificationIntents.EXTRA_DETECTED_PAYMENT_ID, paymentId.toString())

    private fun activity(uri: Uri, extra: String, value: String): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .setData(uri)
            .putExtra(extra, value)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Keeps each payment's intents apart, since Intent.filterEquals() ignores extras. */
    private fun paymentUri(paymentId: UUID): Uri = Uri.parse("kissos://detected-payment/$paymentId")

    companion object {
        private const val CHANNEL = "detected_payments"
        private const val ADDED_TIMEOUT_MS = 60_000L

        const val ACTION_ADD = "com.spgrvl.kissos.banknotifications.ADD"
        const val ACTION_ADD_AS_NEW = "com.spgrvl.kissos.banknotifications.ADD_AS_NEW"
        const val ACTION_SAME = "com.spgrvl.kissos.banknotifications.SAME"
        const val ACTION_DISMISS = "com.spgrvl.kissos.banknotifications.DISMISS"
        const val ACTION_UNDO = "com.spgrvl.kissos.banknotifications.UNDO"
        const val ACTION_DISMISS_INTEREST = "com.spgrvl.kissos.banknotifications.DISMISS_INTEREST"

        private val interestUri: Uri = Uri.parse("kissos://bank-interest")

        /** Why it can't be added with one tap, or null if it can. */
        fun reason(context: Context, draft: PaymentDraft): String? {
            val same = draft.sameAs
            val account = draft.account
            return when {
                same is SamePurchase.Saved ->
                    context.getString(R.string.detected_payment_same_as_saved, same.summary(context))

                same is SamePurchase.Announced ->
                    context.getString(R.string.detected_payment_same_as_waiting, same.summary(context))

                account == null -> context.getString(R.string.detected_payment_pick_account)
                account.asset.code != draft.payment.currency ->
                    context.getString(R.string.detected_payment_other_currency)

                else -> null
            }
        }

        /** "18,60 €" / "18.60 €": the symbol after the number, as everywhere in the app. */
        fun money(context: Context, payment: DetectedPaymentEntity): String =
            money(context, payment.amount, payment.currency)

        fun money(context: Context, amount: Double, currency: String): String =
            CurrencyDisplay.money(context, amount, currency)
    }
}
