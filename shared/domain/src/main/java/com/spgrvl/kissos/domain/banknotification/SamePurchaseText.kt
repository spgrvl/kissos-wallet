package com.spgrvl.kissos.domain.banknotification

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date

/** What it is, for a question about it, e.g. "Test Shop · 23 Dec, 20:58" or "Curve · Test Shop · 23 Dec, 20:58". */
fun SamePurchase.summary(context: Context): String = when (this) {
    is SamePurchase.Saved -> listOf(expense.title?.value, time(context, expense.time))
    is SamePurchase.Announced -> listOf(
        SupportedBankApps.label(context, payment.sourcePackage),
        payee,
        time(context, payment.postedAt),
    )
}.filterNotNull().joinToString(" · ")

/** In [context]'s language; DateUtils always uses the default one, which can be the phone's in the background. */
private fun time(context: Context, time: Instant): String {
    val locale = context.resources.configuration.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(context)) "dMMMHm" else "dMMMhm"
    return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(Date.from(time))
}
