package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.ui.R

private const val ConverterUrl = "https://www.zamzar.com/converters/document/xls-to-csv/"
private const val SpendeeUrl = "https://help.spendee.com/article/137-export-transactions"
private const val WalletUrl =
    "https://support.budgetbakers.com/hc/en-us/articles/209753325-How-to-EXPORT-transactions-from-Wallet"
private const val FortuneCityUrl =
    "https://fourdesire.helpshift.com/hc/en/5-fortune-city/faq/242-can-i-export-my-fortune-city-records/"

@Suppress("DataClassDefaultValues")
internal data class ImportStepText(
    val title: String,
    val description: String? = null,
    /** The settings to choose while exporting. */
    val details: String? = null,
    val link: StepLink? = null,
)

internal data class StepLink(val text: String, val url: String)

/** What to do to bring the data from this app; the last step is to pick the file here. */
@Composable
internal fun ImportType.steps(): List<ImportStepText> = exportSteps() + ImportStepText(
    title = stringResource(R.string.import_step_pick),
    description = stringResource(R.string.import_step_pick_description),
)

@Composable
private fun ImportType.exportSteps(): List<ImportStepText> {
    val app = appName()
    val export = stringResource(R.string.import_step_export, app)
    val howTo = stringResource(R.string.import_step_export_description, app)
    return when (this) {
        ImportType.KISSOS -> listOf(
            ImportStepText(
                title = stringResource(R.string.backup_save),
                description = stringResource(
                    R.string.kissos_backup_step,
                    stringResource(R.string.settings),
                    stringResource(R.string.settings_backup),
                ),
            )
        )
        ImportType.IVY -> listOf(
            ImportStepText(
                title = export,
                description = stringResource(
                    R.string.ivy_backup_step,
                    stringResource(R.string.settings),
                    stringResource(R.string.backup_data),
                    stringResource(R.string.export_to_csv),
                ),
            )
        )
        ImportType.MONEFY -> listOf(
            ImportStepText(
                title = export,
                description = stringResource(R.string.import_step_monefy),
                details = stringResource(R.string.import_step_monefy_settings),
            )
        )
        ImportType.FINANCISTO -> listOf(
            ImportStepText(
                title = export,
                description = howTo,
                details = stringResource(R.string.import_step_financisto_settings),
            )
        )
        ImportType.MONEY_MANAGER -> moneyManagerSteps(app)
        ImportType.SPENDEE -> spendeeSteps(export, howTo)
        ImportType.WALLET_BY_BUDGET_BAKERS -> listOf(ImportStepText(export, howTo, link = guide(WalletUrl)))
        ImportType.FORTUNE_CITY -> listOf(ImportStepText(export, howTo, link = guide(FortuneCityUrl)))
        ImportType.ONE_MONEY, ImportType.BLUE_COINS, ImportType.KTW_MONEY_MANAGER ->
            listOf(ImportStepText(export, howTo))
    }
}

@Composable
private fun guide(url: String): StepLink = StepLink(text = stringResource(R.string.import_step_guide), url = url)

@Composable
private fun moneyManagerSteps(app: String): List<ImportStepText> = listOf(
    ImportStepText(
        title = stringResource(R.string.import_step_export_excel, app),
        description = stringResource(R.string.import_step_export_excel_description, app),
    ),
    ImportStepText(
        title = stringResource(R.string.import_step_convert),
        description = stringResource(R.string.import_step_convert_description),
        details = stringResource(R.string.convert_xls_to_csv_description),
        link = StepLink(text = stringResource(R.string.import_step_converter), url = ConverterUrl),
    ),
)

@Composable
private fun spendeeSteps(export: String, howTo: String): List<ImportStepText> = listOf(
    ImportStepText(export, howTo, link = guide(SpendeeUrl)),
    ImportStepText(
        title = stringResource(R.string.import_step_email),
        description = stringResource(R.string.import_step_email_description),
    ),
    ImportStepText(
        title = stringResource(R.string.import_step_download),
        description = stringResource(R.string.import_step_download_description),
        details = stringResource(R.string.download_email_file_description),
    ),
)
