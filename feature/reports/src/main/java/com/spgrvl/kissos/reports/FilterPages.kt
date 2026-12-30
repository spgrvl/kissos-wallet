package com.spgrvl.kissos.reports

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.ui.component.tags.ShowTagModal
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.periodText
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModal
import com.spgrvl.kissos.wallet.ui.theme.modal.ChoosePeriodModalData
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

private enum class FilterDialog { Types, Amount, IncludedWords, ExcludedWords, IncludedTags, ExcludedTags }

/** The page with all the filters, or the one where the accounts or categories are picked. */
@Composable
internal fun BoxWithConstraintsScope.FilterPages(
    page: ReportPage,
    state: ReportScreenState,
    filter: ReportFilter,
    onEvent: (ReportScreenEvent) -> Unit,
    onOpen: (ReportPage) -> Unit,
) {
    val onChange = { changed: ReportFilter -> onEvent(ReportScreenEvent.SetDraft(changed)) }
    when (page) {
        ReportPage.Accounts -> PickPage(
            title = stringResource(R.string.report_which_accounts),
            allText = R.string.report_pick_all,
            noneText = R.string.report_pick_none,
            options = state.baseData.accounts.map { account ->
                PickOption(id = account.id, name = account.name) {
                    ItemIconSDefaultIcon(
                        iconName = account.icon,
                        defaultIcon = R.drawable.ic_custom_account_s,
                        tint = UI.colors.pureInverse,
                    )
                }
            },
            picked = filter.accounts,
            countText = R.plurals.report_ok_accounts,
            onDone = {
                onChange(filter.copy(accounts = it))
                onOpen(ReportPage.Filters)
            },
        )
        ReportPage.Categories -> PickPage(
            title = stringResource(R.string.report_which_categories),
            allText = R.string.report_pick_all_categories,
            noneText = R.string.report_pick_no_categories,
            options = (state.baseData.categories.map { it.id.value } + null).map { id ->
                PickOption(id = id, name = categoryName(id, state)) {
                    ItemIconSDefaultIcon(
                        iconName = state.baseData.categories.find { it.id.value == id }?.icon?.id,
                        defaultIcon = R.drawable.ic_custom_category_s,
                        tint = UI.colors.pureInverse,
                    )
                }
            },
            picked = filter.categories,
            countText = R.plurals.report_ok_categories,
            onDone = {
                onChange(filter.copy(categories = it))
                onOpen(ReportPage.Filters)
            },
        )
        else -> Filters(state = state, filter = filter, onChange = onChange, onEvent = onEvent, onOpen = onOpen)
    }
}

@Composable
private fun BoxWithConstraintsScope.Filters(
    state: ReportScreenState,
    filter: ReportFilter,
    onChange: (ReportFilter) -> Unit,
    onEvent: (ReportScreenEvent) -> Unit,
    onOpen: (ReportPage) -> Unit,
) {
    val nav = navigation()
    var dialog by remember { mutableStateOf<FilterDialog?>(null) }
    var period by remember { mutableStateOf<ChoosePeriodModalData?>(null) }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("filters")) {
            PageTitle(stringResource(R.string.report_filters))
            DetailRow(
                icon = R.drawable.ic_vue_main_calendar,
                label = stringResource(R.string.report_when),
                value = periodText(filter.period),
                onClick = { period = ChoosePeriodModalData(period = filter.period) },
            )
            DetailRow(
                icon = R.drawable.ic_vue_money_transfer,
                label = stringResource(R.string.report_what),
                value = typesText(filter),
                onClick = { dialog = FilterDialog.Types },
            )
            DetailRow(
                icon = R.drawable.ic_vue_money_wallet,
                label = stringResource(R.string.report_from_where),
                value = accountsText(filter, state),
                onClick = { onOpen(ReportPage.Accounts) },
            )
            DetailRow(
                icon = R.drawable.ic_custom_category_s,
                label = stringResource(R.string.categories),
                value = categoriesText(filter, state),
                onClick = { onOpen(ReportPage.Categories) },
            )
            WordsAndTags(state = state, filter = filter, onOpen = { dialog = it })
        }
        val count = state.draftCount
        MainButton(
            text = if (count == null) {
                stringResource(R.string.report_show)
            } else {
                countText(R.plurals.report_show_count, count)
            },
            onClick = {
                onEvent(ReportScreenEvent.SetFilter(filter))
                onEvent(ReportScreenEvent.SetDraft(null))
                onOpen(ReportPage.Report)
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("apply_filters"),
        )
        if (filter.isChanged) {
            QuietButton(
                text = stringResource(R.string.report_clear_filters),
                onClick = { onChange(ReportFilter(filter.period)) },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
        }
    }
    FilterDialogs(dialog, state = state, filter = filter, onChange = onChange, onClose = { dialog = null })
    Tags(dialog, state = state, filter = filter, onChange = onChange, onEvent = onEvent, onClose = { dialog = null })
    ChoosePeriodModal(modal = period, dismiss = { period = null }) { onChange(filter.copy(period = it)) }
}

@Composable
private fun WordsAndTags(state: ReportScreenState, filter: ReportFilter, onOpen: (FilterDialog) -> Unit) {
    val words = @Composable { words: List<String>, dialog: FilterDialog ->
        DetailRow(
            icon = R.drawable.ic_vue_type_text,
            label = stringResource(R.string.report_words),
            value = words.joinToString(),
            empty = stringResource(R.string.report_add_word),
            onClick = { onOpen(dialog) },
        )
    }
    val tags = @Composable { tags: List<TagId>, dialog: FilterDialog ->
        DetailRow(
            icon = R.drawable.ic_vue_dev_hashtag,
            label = stringResource(R.string.tags),
            value = state.tags.filter { it.id in tags }.joinToString { it.name.value },
            empty = stringResource(R.string.add_a_tag),
            onClick = { onOpen(dialog) },
        )
    }
    Column {
        MenuSection(stringResource(R.string.report_only_with))
        DetailRow(
            icon = R.drawable.ic_vue_money_coins,
            label = stringResource(R.string.csv_amount),
            value = amountText(filter, state.baseData.baseCurrency),
            empty = stringResource(R.string.report_any_amount),
            onClick = { onOpen(FilterDialog.Amount) },
        )
        words(filter.includedWords, FilterDialog.IncludedWords)
        tags(filter.includedTags, FilterDialog.IncludedTags)
        MenuSection(stringResource(R.string.report_leave_out))
        words(filter.excludedWords, FilterDialog.ExcludedWords)
        tags(filter.excludedTags, FilterDialog.ExcludedTags)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun accountsText(filter: ReportFilter, state: ReportScreenState): String =
    if (filter.accounts.isEmpty()) {
        stringResource(R.string.report_all_accounts)
    } else {
        state.baseData.accounts.filter { it.id in filter.accounts }.joinToString { it.name }
    }

@Composable
private fun categoriesText(filter: ReportFilter, state: ReportScreenState): String =
    if (filter.categories.isEmpty()) {
        stringResource(R.string.report_all_categories)
    } else {
        filter.categories.map { categoryName(it, state) }.joinToString()
    }

@Composable
private fun FilterDialogs(
    dialog: FilterDialog?,
    state: ReportScreenState,
    filter: ReportFilter,
    onChange: (ReportFilter) -> Unit,
    onClose: () -> Unit,
) {
    val onDone = { changed: ReportFilter ->
        onChange(changed)
        onClose()
    }
    when (dialog) {
        FilterDialog.Types -> TypesDialog(filter = filter, onDismiss = onClose, onDone = onDone)
        FilterDialog.Amount -> AmountDialog(
            filter = filter,
            currency = state.baseData.baseCurrency,
            onDismiss = onClose,
            onDone = onDone,
        )
        FilterDialog.IncludedWords -> TextDialog(
            title = stringResource(R.string.report_words_with_commas),
            text = filter.includedWords.joinToString(),
            onDismiss = onClose,
            onDone = { onDone(filter.copy(includedWords = it.toWords())) },
        )
        FilterDialog.ExcludedWords -> TextDialog(
            title = stringResource(R.string.report_words_with_commas),
            text = filter.excludedWords.joinToString(),
            onDismiss = onClose,
            onDone = { onDone(filter.copy(excludedWords = it.toWords())) },
        )
        else -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxWithConstraintsScope.Tags(
    dialog: FilterDialog?,
    state: ReportScreenState,
    filter: ReportFilter,
    onChange: (ReportFilter) -> Unit,
    onEvent: (ReportScreenEvent) -> Unit,
    onClose: () -> Unit,
) {
    val isIncluded = dialog == FilterDialog.IncludedTags
    val selected = if (isIncluded) filter.includedTags else filter.excludedTags
    val onSelect = { tags: List<TagId> ->
        onChange(if (isIncluded) filter.copy(includedTags = tags) else filter.copy(excludedTags = tags))
    }
    ShowTagModal(
        id = remember { UUID.randomUUID() },
        visible = isIncluded || dialog == FilterDialog.ExcludedTags,
        selectOnlyMode = true,
        onDismiss = {
            onClose()
            // The next time, all of them are shown again
            onEvent(ReportScreenEvent.SearchTags(""))
        },
        allTagList = state.foundTags,
        selectedTagList = selected.toImmutableList(),
        onTagAdd = {},
        onTagEdit = { _, _ -> },
        onTagDelete = {},
        onTagSelected = { onSelect(selected + it.id) },
        onTagDeSelected = { onSelect(selected - it.id) },
        onTagSearch = { onEvent(ReportScreenEvent.SearchTags(it)) },
    )
}
