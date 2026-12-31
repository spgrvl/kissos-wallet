package com.spgrvl.kissos.importdata.csv

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.data.file.FileSystem
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.importdata.csv.domain.CSVImporterV2
import com.spgrvl.kissos.importdata.csv.domain.CSVRow
import com.spgrvl.kissos.importdata.csv.domain.CsvFields
import com.spgrvl.kissos.importdata.csv.domain.dateOrder
import com.spgrvl.kissos.importdata.csv.domain.decodeCsv
import com.spgrvl.kissos.importdata.csv.domain.guessFields
import com.spgrvl.kissos.importdata.csv.domain.parseCsv
import com.spgrvl.kissos.importdata.csv.domain.typeFrom
import com.spgrvl.kissos.importdata.csv.domain.values
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

private const val Percent = 100

@HiltViewModel
class CSVViewModel @Inject constructor(
    private val fileReader: FileSystem,
    private val csvImporter: CSVImporterV2,
    private val accountRepository: AccountRepository,
    private val nav: Navigation,
) : ViewModel() {
    private var step by mutableStateOf(CSVStep.File)
    private var columns by mutableStateOf<List<String>>(emptyList())
    private var rows by mutableStateOf<List<CSVRow>>(emptyList())
    private var fields by mutableStateOf(CsvFields())
    private var accounts by mutableStateOf<ImmutableList<Account>>(persistentListOf())
    private var isUnreadable by mutableStateOf(false)
    private var progressPercent by mutableIntStateOf(0)
    private var result by mutableStateOf<ImportResult?>(null)

    @Composable
    fun uiState(): CSVState {
        LaunchedEffect(Unit) {
            accounts = accountRepository.findAll().toImmutableList()
        }
        val columns = remember(columns, rows) { csvColumns(columns, rows) }
        val checked = remember(rows, fields, step) { csvState(step, rows, fields) }
        return checked.copy(
            columns = columns,
            accounts = accounts,
            isUnreadable = isUnreadable,
            progressPercent = progressPercent,
            result = result,
        )
    }

    fun onEvent(event: CSVEvent) {
        when (event) {
            is CSVEvent.FilePicked -> read(event.uri)
            is CSVEvent.SetFields -> changeFields(event.fields)
            is CSVEvent.PickDate -> {
                val order = dateOrder(rows.values(event.column)) ?: fields.dateOrder
                fields = fields.copy(date = event.column, dateOrder = order)
            }
            CSVEvent.Next -> if (step == CSVStep.Optional) import() else step = CSVStep.entries[step.ordinal + 1]
            CSVEvent.OtherFile -> reset()
            is CSVEvent.Finish -> finish(event.onboardingViewModel)
        }
    }

    /** Goes one question back. False when there's none, so the page closes. */
    fun back(): Boolean = when (step) {
        CSVStep.File -> {
            reset()
            false
        }
        // Stopping halfway would leave only some of the transactions
        CSVStep.Importing -> true
        CSVStep.Result -> {
            reset()
            true
        }
        else -> {
            step = CSVStep.entries[step.ordinal - 1]
            true
        }
    }

    private fun changeFields(changed: CsvFields) {
        fields = if (changed.amount == fields.amount) {
            changed
        } else {
            // The amounts of this column may have a minus when the other's didn't
            changed.copy(typeFrom = typeFrom(amounts = rows.values(changed.amount), type = changed.type))
        }
    }

    private fun read(uri: Uri) {
        viewModelScope.launch {
            val read = withContext(Dispatchers.IO) {
                decodeCsv { charset -> fileReader.read(uri, charset).getOrNull() }?.let(::parseCsv).orEmpty()
            }
            isUnreadable = read.size < 2 || read.first().values.size < 2
            if (isUnreadable) return@launch
            columns = read.first().values
            rows = read.drop(1)
            fields = withContext(Dispatchers.Default) { guessFields(columns, rows) }
            step = CSVStep.Amount
        }
    }

    private fun import() {
        viewModelScope.launch {
            progressPercent = 0
            step = CSVStep.Importing
            result = withContext(Dispatchers.IO) {
                csvImporter.import(rows = rows, fields = fields) { progressPercent = (it * Percent).roundToInt() }
            }
            step = CSVStep.Result
        }
    }

    private fun finish(onboardingViewModel: OnboardingViewModel?) {
        onboardingViewModel?.importFinished(success = result?.succeeded == true)
        // Also closes the page with the list of apps, where this was opened from
        nav.back()
        nav.back()
        reset()
    }

    private fun reset() {
        step = CSVStep.File
        columns = emptyList()
        rows = emptyList()
        fields = CsvFields()
        isUnreadable = false
        result = null
    }
}
