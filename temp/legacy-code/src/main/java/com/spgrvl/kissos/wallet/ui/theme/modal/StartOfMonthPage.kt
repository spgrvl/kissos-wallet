package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private const val LastDay = 31
private const val DaysInRow = 5
private val DayWidth = 60.dp

/** Picks the [day] that months start from, and shows what it means for this one. */
@Composable
fun StartOfMonthPage(
    day: Int,
    onBack: () -> Unit,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picked by remember { mutableIntStateOf(day) }
    CoverPage(
        title = stringResource(R.string.start_of_month_question),
        onBack = onBack,
        modifier = modifier,
        buttons = {
            MainButton(
                text = if (picked == 1) {
                    stringResource(R.string.start_of_month_first)
                } else {
                    stringResource(R.string.start_of_month_pick, picked)
                },
                onClick = {
                    onPick(picked)
                    onBack()
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("save_start_of_month"),
            )
        },
    ) {
        PageText(stringResource(R.string.start_of_month_hint))
        Tiles(
            texts = (1..LastDay).map { it.toString() },
            selected = picked - 1,
            inRow = DaysInRow,
            tileWidth = DayWidth,
            onPick = { picked = it + 1 },
        )
        val month = YearMonth.from(LocalTimeProvider.current.localDateNow())
        val (from, to) = monthFrom(month, picked)
        val locale = LocalConfiguration.current.locales[0]
        val format = remember(locale) { DateTimeFormatter.ofPattern("d MMMM", locale) }
        Text(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            text = stringResource(
                R.string.start_of_month_example,
                month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                from.format(format),
                to.format(format),
            ),
            textAlign = TextAlign.Center,
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
    }
}

/** The first and the last day of a [month] that starts on [day], or on its last day when it's shorter. */
internal fun monthFrom(month: YearMonth, day: Int): Pair<LocalDate, LocalDate> {
    val start = { of: YearMonth -> of.atDay(day.coerceAtMost(of.lengthOfMonth())) }
    return start(month) to start(month.plusMonths(1)).minusDays(1)
}
