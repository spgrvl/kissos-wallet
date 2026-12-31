package com.spgrvl.kissos.importdata.csvimport

import android.content.Context
import android.net.Uri
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.getFileName
import com.spgrvl.kissos.data.backup.BackupDataUseCase
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.file.FileSystem
import com.spgrvl.kissos.frp.test.TestIdlingResource
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.CSVImporter
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.legacy.utils.asLiveData
import com.spgrvl.kissos.legacy.utils.ioThread
import com.spgrvl.kissos.legacy.utils.uiThread
import com.spgrvl.kissos.navigation.ImportScreen
import com.spgrvl.kissos.navigation.Navigation
import com.spgrvl.kissos.onboarding.viewmodel.OnboardingViewModel
import com.spgrvl.kissos.wallet.domain.deprecated.logic.csv.CSVMapper
import com.spgrvl.kissos.wallet.domain.deprecated.logic.csv.CSVNormalizer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val kissosContext: com.spgrvl.kissos.legacy.KissosWalletCtx,
    private val nav: Navigation,
    private val fileReader: FileSystem,
    private val csvNormalizer: CSVNormalizer,
    private val csvMapper: CSVMapper,
    private val csvImporter: CSVImporter,
    private val backupDataUseCase: BackupDataUseCase,
    private val settingsDao: SettingsDao,
    private val sharedPrefs: SharedPrefs,
) : ViewModel() {
    private val _importStep = MutableLiveData<ImportStep>()
    val importStep = _importStep.asLiveData()

    private val _importType = MutableLiveData<ImportType>()
    val importType = _importType.asLiveData()

    private val _importProgressPercent = MutableLiveData<Int>()
    val importProgressPercent = _importProgressPercent.asLiveData()

    private val _importResult = MutableLiveData<ImportResult>()
    val importResult = _importResult.asLiveData()

    fun start(screen: ImportScreen) {
        val notStarted = importStep.value.let { it == null || it == ImportStep.IMPORT_FROM }
        if (screen.restoreBackup && notStarted) setImportType(ImportType.KISSOS)

        nav.onBackPressed[screen] = {
            when (importStep.value) {
                ImportStep.IMPORT_FROM -> false
                ImportStep.INSTRUCTIONS -> {
                    _importStep.value = ImportStep.IMPORT_FROM
                    // When restoring, there was no list of apps before this
                    !screen.restoreBackup
                }

                ImportStep.LOADING -> {
                    // do nothing, disable back
                    true
                }

                ImportStep.RESULT -> {
                    _importStep.value = ImportStep.IMPORT_FROM
                    !screen.restoreBackup
                }

                null -> false
            }
        }
    }

    @ExperimentalStdlibApi
    fun uploadFile(context: Context) {
        val importType = importType.value ?: return

        kissosContext.openFile { fileUri ->
            viewModelScope.launch {
                TestIdlingResource.increment()

                _importProgressPercent.value = 0
                _importStep.value = ImportStep.LOADING

                _importResult.value = if (hasCSVExtension(context, fileUri)) {
                    restoreCSVFile(fileUri = fileUri, importType = importType)
                } else {
                    backupDataUseCase.importBackupFile(
                        backupFileUri = fileUri
                    ) { progressPercent ->
                        com.spgrvl.kissos.legacy.utils.uiThread {
                            _importProgressPercent.value =
                                (progressPercent * 100).roundToInt()
                        }
                    }.also { showRestoredColors() }
                }

                _importStep.value = ImportStep.RESULT

                TestIdlingResource.decrement()
            }
        }
    }

    /** Light or dark and the app's color, which came with the backup. */
    private suspend fun showRestoredColors() {
        ioThread { settingsDao.findAll().firstOrNull() }?.let { kissosContext.switchTheme(it.theme) }
        kissosContext.loadColors(sharedPrefs)
    }

    @ExperimentalStdlibApi
    private suspend fun restoreCSVFile(fileUri: Uri, importType: ImportType): ImportResult {
        return com.spgrvl.kissos.legacy.utils.ioThread {
            val rawCSV = fileReader.read(
                uri = fileUri,
                charset = when (importType) {
                    ImportType.KISSOS, ImportType.IVY -> Charsets.UTF_16
                    else -> Charsets.UTF_8
                }
            ).getOrNull()
            if (rawCSV.isNullOrBlank()) {
                return@ioThread ImportResult(
                    rowsFound = 0,
                    transactionsImported = 0,
                    accountsImported = 0,
                    categoriesImported = 0,
                    failedRows = persistentListOf()
                )
            }

            val normalizedCSV = csvNormalizer.normalize(
                rawCSV = rawCSV,
                importType = importType
            )

            val mapping = csvMapper.mapping(
                type = importType,
                headerRow = normalizedCSV.split("\n").getOrNull(0)
            )

            return@ioThread try {
                val result = csvImporter.import(
                    csv = normalizedCSV,
                    rowMapping = mapping,
                    onProgress = { progressPercent ->
                        com.spgrvl.kissos.legacy.utils.uiThread {
                            _importProgressPercent.value =
                                (progressPercent * 100).roundToInt()
                        }
                    }
                )

                if (result.failedRows.isNotEmpty()) {
                    Timber.e("Import failed rows: ${result.failedRows}")
                }

                result
            } catch (e: Exception) {
                e.printStackTrace()
                ImportResult(
                    rowsFound = 0,
                    transactionsImported = 0,
                    accountsImported = 0,
                    categoriesImported = 0,
                    failedRows = persistentListOf()
                )
            }
        }
    }

    fun setImportType(importType: ImportType) {
        _importType.value = importType
        _importStep.value = ImportStep.INSTRUCTIONS
    }

    fun pickAnother() {
        _importStep.value = ImportStep.INSTRUCTIONS
    }

    fun finish(
        screen: ImportScreen,
        onboardingViewModel: OnboardingViewModel
    ) {
        if (screen.launchedFromOnboarding) {
            val importSuccess = importResult.value?.succeeded ?: false
            onboardingViewModel.importFinished(
                success = importSuccess
            )
        }

        nav.back()
        reset()
    }

    /** The next time, it starts again from the list. */
    fun reset() {
        _importStep.value = ImportStep.IMPORT_FROM
    }

    private suspend fun hasCSVExtension(
        context: Context,
        fileUri: Uri
    ): Boolean = com.spgrvl.kissos.legacy.utils.ioThread {
        val fileName = context.getFileName(fileUri)
        fileName?.endsWith(suffix = ".csv", ignoreCase = true) ?: false
    }
}
