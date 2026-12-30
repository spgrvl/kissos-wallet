package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.Banner

@Composable
internal fun TwiceWarning(modifier: Modifier = Modifier) {
    Banner(
        icon = R.drawable.ic_vue_edu_note,
        title = stringResource(R.string.import_twice_title),
        text = stringResource(R.string.import_twice),
        modifier = modifier,
        color = UI.colors.orange,
    )
}
