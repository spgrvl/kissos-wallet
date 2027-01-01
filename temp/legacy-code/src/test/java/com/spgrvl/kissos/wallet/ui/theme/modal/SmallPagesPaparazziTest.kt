package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceAction
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceLook
import com.spgrvl.kissos.wallet.ui.theme.components.Choices
import com.spgrvl.kissos.wallet.ui.theme.components.SheetContent
import com.spgrvl.kissos.wallet.ui.theme.components.date.DaySheetUiTest
import com.spgrvl.kissos.wallet.ui.theme.components.date.TimeSheetUiTest
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.AmountSheetUiTest
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.CalculatorSheetUiTest
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.ChooseCategoryModal
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.util.UUID

@RunWith(TestParameterInjector::class)
class SmallPagesPaparazziTest(
    @param:TestParameter
    private val theme: PaparazziTheme,
) : PaparazziScreenshotTest() {
    @Test
    fun question(@TestParameter largestText: Boolean) = snapshot(largestText) {
        DeleteModal(
            title = "Delete this expense?",
            description = "Example Market, 24.60 €. The money goes back to “Bank”.",
            visible = true,
            dismiss = {},
            onDelete = {},
        )
    }

    @Test
    fun `please wait`() = snapshot(largestText = false) {
        ProgressModal(description = "Saving your backup.", visible = true)
    }

    @Test
    fun name() = snapshot(largestText = false) {
        NamePage(name = "Eleni", onBack = {}, onNameChanged = {}, focusFirst = false)
    }

    @Test
    fun `start of the month`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CompositionLocalProvider(LocalTimeProvider provides FixedTime) {
            StartOfMonthPage(day = 25, onBack = {}, onPick = {})
        }
    }

    @Test
    fun icons(@TestParameter largestText: Boolean) = snapshot(largestText) {
        IconPage(selected = "coffee", onBack = {}, onPick = {})
    }

    @Test
    fun currency(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CurrencyPage(selected = "EUR", onBack = {}, onPick = {})
    }

    @Test
    fun order() = snapshot(largestText = false) {
        ReorderPage(
            items = listOf("Bank" to "ic_vue_building_bank", "Cash" to "cash", "Holidays" to null),
            row = { (name, icon) -> OrderRow(name, icon, R.drawable.ic_custom_account_s) },
            onBack = {},
            onSave = {},
        )
    }

    @Test
    fun tags(@TestParameter largestText: Boolean) = snapshot(largestText) {
        val tags = listOf("holidays", "work", "presents").map(::tag).toImmutableList()
        TagsPage(
            tags = tags,
            selected = persistentListOf(tags.first().id),
            onToggle = { _, _ -> },
            onDone = {},
            changes = TagChanges(uses = mapOf(), onAdd = {}, onRename = { _, _ -> }, onDelete = {}),
        )
    }

    @Test
    fun day(@TestParameter largestText: Boolean) = snapshot(largestText) {
        DaySheetUiTest()
    }

    @Test
    fun time(@TestParameter largestText: Boolean, @TestParameter is24Hour: Boolean) = snapshot(largestText) {
        TimeSheetUiTest(is24Hour)
    }

    @Test
    fun amount(@TestParameter largestText: Boolean) = snapshot(largestText) {
        AmountSheetUiTest(amount = "420", canBeNegative = false)
    }

    @Test
    fun `below zero`() = snapshot(largestText = false) {
        AmountSheetUiTest(amount = "-1,045.50", canBeNegative = true)
    }

    @Test
    fun calculator(@TestParameter largestText: Boolean) = snapshot(largestText) {
        CalculatorSheetUiTest(expression = "12.40+8.60")
    }

    @Test
    fun `calculation without its end`() = snapshot(largestText = false) {
        CalculatorSheetUiTest(expression = "12.40+")
    }

    @Test
    fun choices(@TestParameter largestText: Boolean) = snapshot(largestText) {
        SheetContent {
            SheetTitle("What did you pay with?")
            Choices(
                options = persistentListOf("Bank", "Cash", "Meal card"),
                selected = "Cash",
                name = { it },
                look = { ChoiceLook(defaultIcon = R.drawable.ic_vue_money_wallet, value = "1,240.00 €") },
                onPick = {},
                more = { ChoiceAction(icon = R.drawable.ic_plus_line, text = "New account", onClick = {}) },
            )
        }
    }

    @Test
    fun `which category`(@TestParameter largestText: Boolean) = snapshot(largestText) {
        val categories = listOf(
            category("Groceries", 0xFFA7F0DC, "groceries"),
            category("Food & Drinks", 0xFF14CC9E, "restaurant"),
            category("Bills & Fees", 0xFFFF5A76, null),
            category("Investments", 0xFF352682, "leaf"),
        )
        ChooseCategoryModal(
            visible = true,
            initialCategory = categories.first(),
            categories = categories,
            showCategoryModal = {},
            onCategoryChanged = {},
            dismiss = {},
        )
    }

    private fun category(name: String, color: Long, icon: String?): Category = Category(
        id = CategoryId(UUID.nameUUIDFromBytes(name.toByteArray())),
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(color.toInt()),
        icon = icon?.let(IconAsset::unsafe),
        orderNum = 0.0,
    )

    private fun tag(name: String): Tag = Tag(
        id = TagId(UUID.nameUUIDFromBytes(name.toByteArray())),
        name = NotBlankTrimmedString.unsafe(name),
        description = null,
        color = ColorInt(0),
        icon = null,
        orderNum = 0.0,
        creationTimestamp = Instant.EPOCH,
    )

    private fun snapshot(largestText: Boolean, content: @Composable BoxWithConstraintsScope.() -> Unit) {
        snapshot(theme) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largestText) 2f else density.fontScale),
            ) {
                KissosWalletPreview(if (theme == PaparazziTheme.Dark) Theme.DARK else Theme.LIGHT) { content() }
            }
        }
    }
}
