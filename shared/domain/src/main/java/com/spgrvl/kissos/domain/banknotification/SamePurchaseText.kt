package com.spgrvl.kissos.domain.banknotification

import android.content.Context
import android.text.format.DateUtils
import java.time.Instant

/** What it is, for a question about it, e.g. "Test Shop · 23 Dec, 20:58" or "Curve · Test Shop · 23 Dec, 20:58". */
fun SamePurchase.summary(context: Context): String = when (this) {
    is SamePurchase.Saved -> listOf(expense.title?.value, time(context, expense.time))
    is SamePurchase.Announced -> listOf(
        SupportedBankApps.label(context, payment.sourcePackage),
        payee,
        time(context, payment.postedAt),
    )
}.filterNotNull().joinToString(" · ")

private fun time(context: Context, time: Instant): String = DateUtils.formatDateTime(
    context,
    time.toEpochMilli(),
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_TIME,
)
