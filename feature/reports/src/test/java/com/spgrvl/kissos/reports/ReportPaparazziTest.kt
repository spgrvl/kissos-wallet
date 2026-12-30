package com.spgrvl.kissos.reports

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.data.model.Month
import com.spgrvl.kissos.legacy.data.model.Month.Companion.fromMonthValue
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import com.spgrvl.kissos.wallet.ui.theme.components.TransactionDay
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(TestParameterInjector::class)
class ReportPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun `this month`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Report,
                state = reportState(),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    @Test
    fun `with filters`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Report,
                state = reportState(filtered),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    @Test
    fun `nothing found`() = snapshot(largestText = false) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Report,
                state = reportState(filtered).copy(report = Empty),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    @Test
    fun filters(@TestParameter largestText: Boolean) = snapshot(largestText) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Filters,
                state = reportState().copy(draft = ReportFilter(month), draftCount = 23),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    @Test
    fun `chosen filters`() = snapshot(largestText = false) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Filters,
                state = reportState(filtered).copy(draft = filtered, draftCount = 2),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    @Test
    fun categories() = snapshot(largestText = false) {
        BoxWithConstraints {
            ReportPages(
                page = ReportPage.Categories,
                state = reportState(filtered).copy(draft = filtered),
                onEvent = {},
                onOpen = {},
            )
        }
    }

    private fun snapshot(largestText: Boolean, content: @Composable () -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) {
                    content()
                }
            }
        }
    }
}

private val month = TimePeriod(month = Month.fromMonthValue(12), year = 2026)

private val groceries = Category(
    id = CategoryId(UUID.fromString("00000000-0000-0000-0000-000000000001")),
    name = NotBlankTrimmedString.unsafe("Σούπερ μάρκετ"),
    color = ColorInt(0),
    icon = IconAsset.unsafe("groceries"),
    orderNum = 0.0,
)

private val bank = Account(name = "Τράπεζα", color = 0)

private val filtered = ReportFilter(
    period = month,
    types = setOf(TransactionType.EXPENSE),
    categories = setOf(groceries.id.value),
    minAmount = 20.0,
)

private val Empty = Report(
    income = 0.0,
    expenses = 0.0,
    transferred = 0.0,
    count = 0,
    days = persistentListOf(),
    overdue = persistentListOf(),
    upcoming = persistentListOf(),
    transactions = persistentListOf(),
)

private fun reportState(filter: ReportFilter = ReportFilter(month)): ReportScreenState {
    val transactions = listOf("Παράδειγμα Μάρκετ" to 24.6, "Μάρκετ Δοκιμής" to 47.25).map { (shop, amount) ->
        Transaction(
            accountId = bank.id,
            type = TransactionType.EXPENSE,
            amount = amount.toBigDecimal(),
            title = shop,
            categoryId = groceries.id.value,
        )
    }.toImmutableList()
    val spent = transactions.sumOf { it.amount }.toDouble()
    return ReportScreenState(
        baseData = AppBaseData(
            baseCurrency = "EUR",
            accounts = persistentListOf(bank),
            categories = persistentListOf(groceries),
        ),
        filter = filter,
        report = Empty.copy(
            income = if (filter.isChanged) 0.0 else 1_100.0,
            expenses = spent,
            count = transactions.size,
            days = persistentListOf(
                TransactionDay(
                    date = LocalDate.of(2026, 12, 12),
                    income = 0.0,
                    expenses = spent,
                    transactions = transactions,
                )
            ),
        ),
    )
}
