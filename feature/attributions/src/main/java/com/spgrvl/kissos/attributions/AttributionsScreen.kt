package com.spgrvl.kissos.attributions

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageText

@Composable
fun AttributionsScreenImpl(
    viewModel: AttributionsViewModel = viewModel()
) {
    AttributionsUi(viewModel.uiState())
}

@Composable
internal fun AttributionsUi(uiState: AttributionsState) {
    val browser = LocalUriHandler.current
    MenuPage(title = stringResource(R.string.attributions), modifier = Modifier.testTag("attributions")) {
        item { PageText(stringResource(R.string.attributions_description)) }
        items(uiState.attributionItems) { item ->
            when (item) {
                is AttributionItem.Divider -> MenuSection(stringResource(item.sectionName))
                is AttributionItem.Attribution -> MenuRow(
                    icon = R.drawable.ic_vue_location_global,
                    title = item.name,
                    onClick = { browser.openUri(item.link) },
                )
            }
        }
    }
}
