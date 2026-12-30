package com.spgrvl.kissos.features

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuPage
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow

@Composable
fun FeaturesScreenImpl(
    viewModel: FeaturesViewModel = viewModel()
) {
    FeaturesUi(state = viewModel.uiState(), onEvent = viewModel::onEvent)
}

@Composable
internal fun FeaturesUi(state: FeaturesUiState, onEvent: (FeaturesUiEvent) -> Unit) {
    MenuPage(title = stringResource(R.string.features), modifier = Modifier.testTag("display_settings")) {
        settings(title = R.string.display_when_adding, settings = WhenAdding, state = state, onEvent = onEvent)
        settings(title = R.string.display_on_pages, settings = OnPages, state = state, onEvent = onEvent)
    }
}

private fun LazyListScope.settings(
    @StringRes title: Int,
    settings: List<DisplaySetting>,
    state: FeaturesUiState,
    onEvent: (FeaturesUiEvent) -> Unit,
) {
    item { MenuSection(stringResource(title)) }
    items(settings) { setting ->
        MenuSwitchRow(
            icon = setting.icon,
            title = stringResource(setting.title),
            description = stringResource(setting.description),
            checked = setting.key in state.enabled,
            onCheckedChange = { onEvent(FeaturesUiEvent.ToggleFeature(setting.key)) },
        )
    }
}

private data class DisplaySetting(
    /** The feature's key in the settings that are saved. */
    val key: String,
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
)

private val WhenAdding = listOf(
    DisplaySetting(
        key = "enable_standard_keypad_layout",
        icon = R.drawable.ic_vue_edu_calculator,
        title = R.string.feature_standard_keypad,
        description = R.string.feature_standard_keypad_description,
    ),
    DisplaySetting(
        key = "show_title_suggestions",
        icon = R.drawable.ic_vue_type_text,
        title = R.string.feature_title_suggestions,
        description = R.string.feature_title_suggestions_description,
    ),
    DisplaySetting(
        key = "sort_categories_ascending",
        icon = R.drawable.ic_sort_by_alpha_24,
        title = R.string.feature_sort_categories,
        description = R.string.feature_sort_categories_description,
    ),
)

private val OnPages = listOf(
    DisplaySetting(
        key = "show_account_color",
        icon = R.drawable.ic_vue_design_color_swatch,
        title = R.string.feature_account_colors,
        description = R.string.feature_account_colors_description,
    ),
    DisplaySetting(
        key = "search_categories",
        icon = R.drawable.ic_search,
        title = R.string.feature_search_categories,
        description = R.string.feature_search_categories_description,
    ),
    DisplaySetting(
        key = "compact_account_ui",
        icon = R.drawable.ic_vue_money_wallet_cards,
        title = R.string.feature_compact_accounts,
        description = R.string.feature_compact_accounts_description,
    ),
    DisplaySetting(
        key = "compact_category_ui",
        icon = R.drawable.ic_custom_category_s,
        title = R.string.feature_compact_categories,
        description = R.string.feature_compact_categories_description,
    ),
    DisplaySetting(
        key = "hide_total_balance",
        icon = R.drawable.ic_hide_m,
        title = R.string.feature_hide_total_balance,
        description = R.string.feature_hide_total_balance_description,
    ),
)
