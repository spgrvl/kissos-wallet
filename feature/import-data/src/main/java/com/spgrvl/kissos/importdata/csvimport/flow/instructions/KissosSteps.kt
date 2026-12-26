package com.spgrvl.kissos.importdata.csvimport.flow.instructions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.ui.R

/** Restoring a Kissos backup: save one on the phone that has the data, then pick its file here. */
@Composable
fun KissosSteps(
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepTitle(
            number = 1,
            title = stringResource(R.string.backup_save),
            description = stringResource(
                R.string.kissos_backup_step,
                stringResource(R.string.settings),
                stringResource(R.string.settings_backup),
            )
        )
        Column {
            UploadFileStep(
                stepNumber = 2,
                text = stringResource(R.string.upload_backup_step),
                btnTitle = stringResource(R.string.upload_backup_button),
                onUploadClick = onUploadClick
            )
        }
    }
}
