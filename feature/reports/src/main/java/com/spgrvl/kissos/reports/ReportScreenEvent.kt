package com.spgrvl.kissos.reports

import android.content.Context
import com.spgrvl.kissos.base.legacy.Transaction

sealed interface ReportScreenEvent {
    data class SetFilter(val filter: ReportFilter) : ReportScreenEvent

    /** Changes the filters without using them yet; null when their page closes. */
    data class SetDraft(val filter: ReportFilter?) : ReportScreenEvent
    data class Export(val context: Context) : ReportScreenEvent
    data class SkipAll(val transactions: List<Transaction>) : ReportScreenEvent
    data class SearchTags(val text: String) : ReportScreenEvent

    /** The next time it's opened, it starts again from this month. */
    data object Leave : ReportScreenEvent
}
