package com.spgrvl.kissos.wallet.ui.theme.modal

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.api.LocalTimeProvider
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.testing.PaparazziScreenshotTest
import com.spgrvl.kissos.ui.testing.PaparazziTheme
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
