package com.spgrvl.kissos.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.ui.AppLanguage
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import kotlinx.collections.immutable.toImmutableList

/** The language's name as shown in Settings. */
@Composable
internal fun languageName(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.GREEK -> stringResource(R.string.language_greek)
    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
}

/** Picks the app language: the phone's, Greek or English. */
@Composable
internal fun LanguageDialog(
    current: AppLanguage,
    onDismiss: () -> Unit,
    onPick: (AppLanguage) -> Unit,
) {
    ChoiceDialog(
        title = stringResource(R.string.language),
        options = AppLanguage.entries.toImmutableList(),
        selected = current,
        name = { languageName(it) },
        onDismiss = onDismiss,
        onPick = onPick,
    )
}
