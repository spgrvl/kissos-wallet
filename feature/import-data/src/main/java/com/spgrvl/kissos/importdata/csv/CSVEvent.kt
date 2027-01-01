package com.spgrvl.kissos.importdata.csv

import android.net.Uri
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel

sealed interface CSVEvent {
    data class FilePicked(val uri: Uri) : CSVEvent

    data class SetFields(val fields: CsvFields) : CSVEvent

    /** Also finds out whether the day or the month is first in it. */
    data class PickDate(val column: Int) : CSVEvent

    data object Next : CSVEvent

    data object OtherFile : CSVEvent

    data class Finish(val onboardingViewModel: OnboardingViewModel?) : CSVEvent
}
