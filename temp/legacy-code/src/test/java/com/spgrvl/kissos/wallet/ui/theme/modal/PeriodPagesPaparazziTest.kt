package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.model.IntervalType
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.model.FromToTimeRange
import com.spgrvl.kissos.legacy.data.model.LastNTimeRange
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(TestParameterInjector::class)
class PeriodPagesPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun months(@TestParameter largestText: Boolean) = snapshot(
        page = PeriodPage.Months,
        period = TimePeriod(month = Month(monthValue = 12, name = "December"), year = 2026),
        largestText = largestText,
    )

    @Test
    fun `last months`(@TestParameter largestText: Boolean) = snapshot(
        page = PeriodPage.LastN,
        period = TimePeriod(lastNRange = LastNTimeRange(periodN = 3, periodType = IntervalType.MONTH)),
        largestText = largestText,
    )

    @Test
    fun dates(@TestParameter largestText: Boolean) = snapshot(
        page = PeriodPage.Dates,
        period = TimePeriod(
            fromToRange = FromToTimeRange(from = Now.minusDays(20).toInstant(ZoneOffset.UTC), to = null),
        ),
        largestText = largestText,
    )

    private fun snapshot(page: PeriodPage, period: TimePeriod, largestText: Boolean) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) {
                    CompositionLocalProvider(LocalTimeProvider provides FixedTime) {
                        PeriodPages(page = page, period = period, onOpen = {}, onBack = {}, onPick = {})
                    }
                }
            }
        }
    }
}

private val Now = LocalDateTime.of(2026, 12, 30, 10, 0)

internal object FixedTime : TimeProvider {
    override fun getZoneId(): ZoneId = ZoneOffset.UTC
    override fun utcNow(): Instant = Now.toInstant(ZoneOffset.UTC)
    override fun localNow(): LocalDateTime = Now
    override fun localDateNow(): LocalDate = Now.toLocalDate()
    override fun localTimeNow(): LocalTime = Now.toLocalTime()
}
