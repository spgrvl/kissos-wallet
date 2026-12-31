package com.spgrvl.kissos.piechart.compare

import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.piechart.CategoryAmount
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList
import org.junit.Test
import java.util.UUID

class CategoryChangesTest {
    private val food = category("Food")
    private val fuel = category("Fuel")

    @Test
    fun `compares each category with the month before, also what's new or gone`() {
        val before = month(food to 50.0, fuel to 90.0)
        val now = month(food to 62.0, null to 10.0)

        val changes = categoryChanges(now, before)

        changes.map { Triple(it.item.category, it.item.amount, it.change) } shouldBe listOf(
            Triple(food, 62.0, 12.0),
            Triple(null, 10.0, 10.0),
            Triple(fuel, 0.0, -90.0),
        )
    }

    private fun month(vararg amounts: Pair<Category?, Double>): MonthAmounts = MonthAmounts(
        monthValue = 1,
        year = 2025,
        total = amounts.sumOf { it.second },
        categories = amounts.map { CategoryAmount(category = it.first, amount = it.second) }.toImmutableList(),
    )

    private fun category(name: String): Category = Category(
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(0),
        icon = null,
        id = CategoryId(UUID.randomUUID()),
        orderNum = 0.0,
    )
}
