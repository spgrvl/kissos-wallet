package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

private const val AllPercent = 100f

@Composable
internal fun ImportProcessing(progressPercent: Int) {
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(top = 32.dp).testTag("import_progress"),
    ) {
        PageTitle(stringResource(R.string.import_progress))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = "$progressPercent%",
                style = UI.typo.nH1.style(color = UI.colors.primary, fontWeight = FontWeight.ExtraBold)
                    .copy(fontSize = 56.sp)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(UI.colors.medium, CircleShape)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((progressPercent / AllPercent).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(UI.colors.primaryFill, CircleShape)
                )
            }
            Text(
                text = stringResource(R.string.import_dont_close),
                textAlign = TextAlign.Center,
                style = UI.typo.nB1.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                    .copy(fontSize = 16.sp)
            )
        }
    }
}
