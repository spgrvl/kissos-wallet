package com.spgrvl.kissos.reports

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import java.util.UUID

private const val NamesShown = 3

/** Something the report is limited to, and the filter without it. */
internal data class ActiveFilter(val text: String, val without: ReportFilter)

@Composable
internal fun activeFilters(filter: ReportFilter, state: ReportScreenState): List<ActiveFilter> = buildList {
    if (filter.types != ReportFilter.DefaultTypes) {
        add(ActiveFilter(typesText(filter), filter.copy(types = ReportFilter.DefaultTypes, countTransfers = false)))
    }
    val accounts = state.baseData.accounts.filter { it.id in filter.accounts }
    if (accounts.size > NamesShown) {
        add(ActiveFilter(countText(R.plurals.report_accounts, accounts.size), filter.copy(accounts = emptySet())))
    } else {
        accounts.forEach { add(ActiveFilter(it.name, filter.copy(accounts = filter.accounts - it.id))) }
    }
    if (filter.categories.size > NamesShown) {
        add(
            ActiveFilter(
                countText(R.plurals.report_categories, filter.categories.size),
                filter.copy(categories = emptySet()),
            )
        )
    } else {
        filter.categories.forEach { id ->
            add(ActiveFilter(categoryName(id, state), filter.copy(categories = filter.categories - id)))
        }
    }
    amountText(filter, state.baseData.baseCurrency)?.let {
        add(ActiveFilter(it, filter.copy(minAmount = null, maxAmount = null)))
    }
    filter.includedWords.forEach {
        add(ActiveFilter("«$it»", filter.copy(includedWords = filter.includedWords - it)))
    }
    state.tags.filter { it.id in filter.includedTags }.forEach {
        add(ActiveFilter(it.name.value, filter.copy(includedTags = filter.includedTags - it.id)))
    }
    filter.excludedWords.forEach {
        val text = stringResource(R.string.report_without, "«$it»")
        add(ActiveFilter(text, filter.copy(excludedWords = filter.excludedWords - it)))
    }
    state.tags.filter { it.id in filter.excludedTags }.forEach {
        val text = stringResource(R.string.report_without, it.name.value)
        add(ActiveFilter(text, filter.copy(excludedTags = filter.excludedTags - it.id)))
    }
}

@Composable
internal fun countText(@PluralsRes plural: Int, count: Int): String = pluralStringResource(plural, count, count)

@Composable
internal fun categoryName(id: UUID?, state: ReportScreenState): String =
    state.baseData.categories.find { it.id.value == id }?.name?.value ?: stringResource(R.string.unspecified)

@Composable
internal fun typesText(filter: ReportFilter): String = when (filter.types) {
    setOf(TransactionType.EXPENSE) -> stringResource(R.string.report_only_expenses)
    setOf(TransactionType.INCOME) -> stringResource(R.string.report_only_income)
    setOf(TransactionType.TRANSFER) -> stringResource(R.string.report_only_transfers)
    else -> ReportTypes.filter { it.first in filter.types }.map { stringResource(it.second) }.joinToString()
}

/** Null for any amount. */
@Composable
internal fun amountText(filter: ReportFilter, currency: String): String? {
    val context = LocalContext.current
    val min = filter.minAmount?.let { CurrencyDisplay.money(context, it, currency) }
    val max = filter.maxAmount?.let { CurrencyDisplay.money(context, it, currency) }
    return when {
        min != null && max != null -> stringResource(R.string.report_amount_between, min, max)
        min != null -> stringResource(R.string.report_amount_from, min)
        max != null -> stringResource(R.string.report_amount_to, max)
        else -> null
    }
}

internal val ReportTypes = listOf(
    TransactionType.EXPENSE to R.string.expenses,
    TransactionType.INCOME to R.string.incomes,
    TransactionType.TRANSFER to R.string.report_transfers,
)
