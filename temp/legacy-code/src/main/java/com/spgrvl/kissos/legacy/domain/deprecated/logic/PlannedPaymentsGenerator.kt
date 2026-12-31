package com.spgrvl.kissos.wallet.domain.deprecated.logic

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.data.db.dao.read.PlannedPaymentRuleDao
import com.spgrvl.kissos.data.db.dao.read.TransactionDao
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.legacy.datamodel.PlannedPaymentRule
import com.spgrvl.kissos.legacy.datamodel.temp.toDomain
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.incrementDate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

private const val GeneratedInstancesLimit = 72
private const val GeneratedSeconds = 94_608_000L
private const val DaysMonthsDiffer = 3L
private const val EnoughInstances = 36
private const val EnoughDays = 365L

/** Editing a payment and adding more of it don't mix. */
private val generating = Mutex()

/**
 * When it's paid, from the [next] payment on. The later ones follow the rule's start, so that something paid on the
 * 31st is paid on the 28th only in February, also when [next] was moved.
 */
internal fun PlannedPaymentRule.dueDates(next: Instant): List<Instant> {
    val start = startDate ?: next
    val every = intervalN?.toLong() ?: 0
    val type = intervalType
    if (oneTime || type == null || every <= 0) return listOf(next)

    val daysDiffer = if (type == IntervalType.MONTH || type == IntervalType.YEAR) DaysMonthsDiffer else 0
    val nextInRule = next.plus(daysDiffer, ChronoUnit.DAYS)
    val end = next.plusSeconds(GeneratedSeconds)
    val later = generateSequence(1L) { it + 1 }
        .map { type.incrementDate(date = start, intervalN = it * every) }
        .dropWhile { it <= nextInRule }
        .takeWhile { it < end }
        .take(GeneratedInstancesLimit - 1)
    return listOf(next) + later
}

/** Its first date from [now] on, for when none of its payments is left. */
fun PlannedPaymentRule.firstDateFrom(now: Instant): Instant? {
    val start = startDate
    val every = intervalN?.toLong() ?: 0
    val type = intervalType
    val repeats = !oneTime && type != null && every > 0
    if (start == null || !repeats) return start
    return generateSequence(0L) { it + 1 }
        .mapNotNull { type?.incrementDate(date = start, intervalN = it * every) }
        .first { it >= now }
}

/** The ones to add so that it never runs out, when its [waiting] payments, those that haven't happened yet, are few. */
internal fun PlannedPaymentRule.moreDueDates(waiting: List<Instant>, now: Instant): List<Instant> {
    val repeats = !oneTime && intervalType != null && (intervalN ?: 0) > 0
    val last = waiting.maxOrNull()
    return when {
        !repeats -> emptyList()
        last == null -> firstDateFrom(now)?.let(::dueDates).orEmpty()
        waiting.count { it > now } >= EnoughInstances -> emptyList()
        last > now.plus(EnoughDays, ChronoUnit.DAYS) -> emptyList()
        else -> dueDates(last).drop(1)
    }
}

/** The ones up to [end] after its [waiting] payments, which aren't made yet: only some are made at a time. */
internal fun PlannedPaymentRule.laterDueDates(waiting: List<Instant>, now: Instant, end: Instant): List<Instant> {
    val repeats = !oneTime && intervalType != null && (intervalN ?: 0) > 0
    if (!repeats) return emptyList()
    val last = waiting.maxOrNull()
    val first = if (last == null) firstDateFrom(now)?.let(::dueDates).orEmpty() else dueDates(last).drop(1)
    return generateSequence(first.takeIf { it.isNotEmpty() }) { dates ->
        dates.last().takeIf { it <= end }?.let { dueDates(it).drop(1) }?.takeIf { it.isNotEmpty() }
    }.flatten().takeWhile { it <= end }.toList()
}

class PlannedPaymentsGenerator @Inject constructor(
    private val transactionMapper: TransactionMapper,
    private val transactionRepository: TransactionRepository,
    private val transactionDao: TransactionDao,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
) {
    /** Makes the payments that haven't happened yet again, starting with the [next] one. */
    suspend fun generate(rule: PlannedPaymentRule, next: Instant) {
        generating.withLock {
            transactionRepository.deletedByRecurringRuleIdAndNoDateTime(
                recurringRuleId = rule.id
            )
            rule.dueDates(next).forEach { generateTransaction(rule = rule, dueDate = it) }
        }
    }

    /** Only some payments are made at a time: adds the later ones before those run out. */
    suspend fun addMore(now: Instant) {
        generating.withLock {
            plannedPaymentRuleDao.findAll().map { it.toLegacyDomain() }.forEach { rule ->
                val waiting = transactionDao.findAllByRecurringRuleId(rule.id)
                    .filter { it.dateTime == null }
                    .mapNotNull { it.dueDate }
                rule.moreDueDates(waiting, now).forEach { generateTransaction(rule = rule, dueDate = it) }
            }
        }
    }

    private suspend fun generateTransaction(rule: PlannedPaymentRule, dueDate: Instant) {
        Transaction(
            type = rule.type,
            accountId = rule.accountId,
            recurringRuleId = rule.id,
            categoryId = rule.categoryId,
            amount = rule.amount.toBigDecimal(),
            title = rule.title,
            description = rule.description,
            dueDate = dueDate,
            dateTime = null,
            toAccountId = null,
            isSynced = false
        ).toDomain(transactionMapper)?.let {
            transactionRepository.save(it)
        }
    }
}
