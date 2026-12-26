package com.spgrvl.kissos.transaction

import com.spgrvl.kissos.data.model.TransactionId
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** An expense of a scanned receipt's amount, without a receipt of its own, that may be the same purchase. */
internal data class SimilarExpense(
    val transaction: TransactionId,
    val time: Instant,
    /** Added from a bank app's notification: then it's most likely the card payment for the receipt. */
    val fromBankNotification: Boolean,
)

/**
 * How far from the receipt's time an expense can be and still be the same purchase, when it's on another day.
 * Some receipts only have a date (Kissos puts them at noon), so on the same day any time counts.
 */
private val NEAR: Duration = Duration.ofHours(3)

/** The times to look for a receipt's expense in: the receipt's whole day, and [NEAR] around it. */
internal fun receiptSearchWindow(issuedAt: Instant, zone: ZoneId): ClosedRange<Instant> {
    val day = issuedAt.atZone(zone).toLocalDate()
    val dayStart = day.atStartOfDay(zone).toInstant()
    val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
    return minOf(dayStart, issuedAt - NEAR)..maxOf(dayEnd, issuedAt + NEAR)
}

/** Whether something at [time] can be the purchase of a receipt issued at [issuedAt]. */
internal fun isNearReceipt(time: Instant, issuedAt: Instant, zone: ZoneId): Boolean =
    time.atZone(zone).toLocalDate() == issuedAt.atZone(zone).toLocalDate() ||
        Duration.between(time, issuedAt).abs() <= NEAR

/**
 * Of [candidates], the expense a receipt issued at [issuedAt] is most likely for: on the same day or within [NEAR],
 * one added from a bank notification first, then the closest in time.
 */
internal fun likelySameExpense(candidates: List<SimilarExpense>, issuedAt: Instant, zone: ZoneId): SimilarExpense? {
    return candidates
        .filter { isNearReceipt(it.time, issuedAt, zone) }
        .minWithOrNull(
            compareByDescending<SimilarExpense> { it.fromBankNotification }
                .thenBy { Duration.between(it.time, issuedAt).abs() }
        )
}
