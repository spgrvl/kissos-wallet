package com.spgrvl.kissos.importdata.csvimport.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.domain.RootScreen
import com.spgrvl.kissos.legacy.domain.deprecated.logic.csv.model.ImportType
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor

private const val TwoSteps = 2

/** The steps for one app, with the button of the last one at the bottom. */
@Composable
internal fun ImportInstructions(importType: ImportType, launchedFromOnboarding: Boolean, onPickFile: () -> Unit) {
    val nav = navigation()
    val steps = importType.steps()
    val isBackup = importType == ImportType.KISSOS
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        LazyColumn(Modifier.weight(1f).testTag("import_steps")) {
            item {
                PageTitle(
                    if (isBackup) {
                        stringResource(R.string.backup_restore)
                    } else {
                        stringResource(R.string.import_from_app, importType.appName())
                    }
                )
            }
            item {
                PageText(
                    text = if (steps.size == TwoSteps) {
                        stringResource(R.string.import_two_steps)
                    } else {
                        pluralStringResource(R.plurals.import_steps, steps.size, steps.size)
                    },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            itemsIndexed(steps) { index, step ->
                Step(number = index + 1, step = step) {
                    // The data has to be taken out of the other app first
                    if (index == 0 && !isBackup) OpenApp(importType)
                }
            }
            if (!launchedFromOnboarding) {
                item {
                    TwiceWarning(Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                }
            }
        }
        MainButton(
            text = stringResource(R.string.import_pick_file),
            onClick = onPickFile,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("import_pick_file"),
        )
    }
}

@Composable
private fun Step(number: Int, step: ImportStepText, button: @Composable () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(UI.colors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                style = UI.typo.nB2.style(color = White, fontWeight = FontWeight.ExtraBold)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val quiet = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                .copy(fontSize = 15.sp)
            Text(text = step.title, style = UI.typo.nB1.style(fontWeight = FontWeight.Bold).copy(fontSize = 17.sp))
            step.description?.let { Text(text = it, style = quiet) }
            step.details?.let { Text(text = it, style = quiet) }
            button()
            step.link?.let { StepButton(text = it.text, onClick = { uriHandler.openUri(it.url) }) }
        }
    }
}

@Composable
private fun OpenApp(importType: ImportType) {
    val context = LocalContext.current
    StepButton(
        text = stringResource(R.string.import_open_app, importType.appName()),
        onClick = { (context as RootScreen).openGooglePlayAppPage(appId = importType.appId()) },
    )
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(UI.colors.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
    }
}
