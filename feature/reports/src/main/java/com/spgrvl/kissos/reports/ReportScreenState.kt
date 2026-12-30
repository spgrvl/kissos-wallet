package com.spgrvl.kissos.reports

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionDay
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Suppress("DataClassDefaultValues")
@Immutable
data class ReportScreenState(
    val baseData: AppBaseData,
    /** Null until it's loaded. */
    val filter: ReportFilter?,
    /** Null while it's being made. */
    val report: Report?,
    /** The filters as they are on their page, before they're used, and how many transactions they'd leave. */
    val draft: ReportFilter? = null,
    val draftCount: Int? = null,
    val tags: ImmutableList<Tag> = persistentListOf(),
    val foundTags: ImmutableList<Tag> = persistentListOf(),
)

@Immutable
data class Report(
    val income: Double,
    val expenses: Double,
    /** How much was moved, for a report with only transfers. */
    val transferred: Double,
    /** The ones that happened, without those that wait to be paid. */
    val count: Int,
    val days: ImmutableList<TransactionDay>,
    val overdue: ImmutableList<Transaction>,
    val upcoming: ImmutableList<Transaction>,
    /** All of them, for the chart. */
    val transactions: ImmutableList<Transaction>,
)
