package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.White
import com.spgrvl.kissos.wallet.ui.theme.components.IconChip
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MenuRow
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.monthInSentence
import com.spgrvl.kissos.wallet.ui.theme.components.periodText

internal enum class PeriodPage { Months, LastN, Dates }

private const val MonthsInRow = 3

@Composable
internal fun PeriodPages(
    page: PeriodPage,
    period: TimePeriod,
    onOpen: (PeriodPage) -> Unit,
    onBack: () -> Unit,
    onPick: (TimePeriod) -> Unit,
) {
    when (page) {
        PeriodPage.Months -> MonthsPage(period = period, onOpen = onOpen, onBack = onBack, onPick = onPick)
        PeriodPage.LastN -> LastNPage(range = period.lastNRange, onBack = onBack, onPick = onPick)
        PeriodPage.Dates -> DatesPage(range = period.fromToRange, onBack = onBack, onPick = onPick)
    }
}

/** A page with its [button], if it has one, always in sight. */
@Composable
internal fun PeriodPageLayout(
    title: String,
    onBack: () -> Unit,
    button: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = onBack, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("period_page")) {
            PageTitle(title)
            content()
            Spacer(Modifier.height(24.dp))
        }
        button()
    }
}

@Composable
private fun MonthsPage(
    period: TimePeriod,
    onOpen: (PeriodPage) -> Unit,
    onBack: () -> Unit,
    onPick: (TimePeriod) -> Unit,
) {
    val thisYear = LocalTimeProvider.current.localDateNow().year
    var year by remember(period) { mutableIntStateOf(period.year ?: thisYear) }
    PeriodPageLayout(title = stringResource(R.string.period_which_month), onBack = onBack) {
        Years(year = year, onChange = { year = it })
        val months = Month.monthsList()
        Tiles(
            texts = months.map { monthInSentence(it.monthValue) },
            selected = months
                .indexOfFirst { it.monthValue == period.month?.monthValue }
                .takeIf { (period.year ?: thisYear) == year },
            inRow = MonthsInRow,
            onPick = { onPick(TimePeriod(month = months[it], year = year)) },
        )
        MenuSection(stringResource(R.string.period_or_else))
        MenuRow(
            icon = R.drawable.ic_vue_main_calendar,
            title = stringResource(R.string.period_whole_year, year.toString()),
            description = stringResource(
                if (period.isWholeYear && period.year == year) {
                    R.string.period_shown_now
                } else {
                    R.string.period_whole_year_description
                }
            ),
            onClick = { onPick(TimePeriod(year = year)) },
        )
        MenuRow(
            icon = R.drawable.ic_vue_main_clock,
            title = stringResource(R.string.period_last_n),
            description = if (period.lastNRange != null) {
                stringResource(R.string.period_now, periodText(period))
            } else {
                stringResource(R.string.period_last_n_example)
            },
            onClick = { onOpen(PeriodPage.LastN) },
        )
        MenuRow(
            icon = R.drawable.ic_vue_messages_edit,
            title = stringResource(R.string.period_dates),
            description = if (period.fromToRange != null) {
                stringResource(R.string.period_now, periodText(period))
            } else {
                stringResource(R.string.period_dates_description)
            },
            onClick = { onOpen(PeriodPage.Dates) },
        )
        MenuRow(
            icon = R.drawable.ic_vue_support_star,
            title = stringResource(R.string.period_everything),
            description = stringResource(
                if (period.isAllTime) R.string.period_shown_now else R.string.period_everything_description
            ),
            onClick = { onPick(TimePeriod(isAllTime = true)) },
        )
    }
}

/** The shown year between the ones before and after it. */
@Composable
private fun Years(year: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(
            icon = R.drawable.ic_back,
            text = (year - 1).toString(),
            onClick = { onChange(year - 1) },
        )
        Text(
            modifier = Modifier.weight(1f).semantics { heading() }.testTag("period_year"),
            text = year.toString(),
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = UI.typo.nB1.style(fontWeight = FontWeight.Black)
        )
        IconChip(
            icon = R.drawable.ic_arrow_right,
            text = (year + 1).toString(),
            onClick = { onChange(year + 1) },
            iconAtEnd = true,
        )
    }
}

/** Choices beside each other: up to [inRow], and fewer when the text is too large to fit. */
@Composable
internal fun Tiles(
    texts: List<String>,
    selected: Int?,
    inRow: Int,
    tileWidth: Dp = TileWidth,
    onPick: (Int) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        val columns = (maxWidth / (tileWidth * fontScale)).toInt().coerceIn(1, inRow)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            texts.withIndex().chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (index, text) ->
                        Tile(
                            text = text,
                            isSelected = index == selected,
                            onClick = { onPick(index) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** What the longest month needs, at the normal text size. */
private val TileWidth = 104.dp

@Composable
private fun Tile(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) UI.colors.primary else UI.colors.medium)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(
                color = if (isSelected) White else UI.colors.pureInverse,
                fontWeight = FontWeight.Bold,
            )
        )
    }
}
