package com.spgrvl.kissos.balance

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** The balance after everything that's to be paid and received. */
@Immutable
data class BalanceForecast(
    val now: Double,
    val toReceive: Double,
    val toPay: Double,
    /** When there's less on the way than both now and in the end. */
    val lowest: Lowest?,
) {
    val end: Double = now + toReceive - toPay

    @Immutable
    data class Lowest(val amount: Double, val date: LocalDate)
}

/** @param payments when and how much, negative when it's paid; the late ones count as paid [today] */
internal fun forecast(now: Double, payments: List<Pair<LocalDate, Double>>, today: LocalDate): BalanceForecast {
    val byDay = payments.groupBy(keySelector = { maxOf(it.first, today) }, valueTransform = { it.second })
        .toSortedMap()
    var balance = now
    // At the end of each day, since nobody knows what comes first in it
    val days = byDay.map { (date, amounts) ->
        balance += amounts.sum()
        BalanceForecast.Lowest(amount = balance, date = date)
    }
    val forecast = BalanceForecast(
        now = now,
        toReceive = payments.sumOf { (_, amount) -> amount.coerceAtLeast(0.0) },
        toPay = payments.sumOf { (_, amount) -> (-amount).coerceAtLeast(0.0) },
        lowest = null,
    )
    return forecast.copy(
        lowest = days.minByOrNull { it.amount }?.takeIf { it.amount < minOf(now, forecast.end) - Cent }
    )
}

private const val Cent = 0.005
