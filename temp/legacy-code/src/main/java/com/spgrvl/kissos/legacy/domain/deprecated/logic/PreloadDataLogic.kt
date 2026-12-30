package com.spgrvl.kissos.wallet.domain.deprecated.logic

import androidx.compose.ui.graphics.toArgb
import arrow.core.raise.either
import com.spgrvl.kissos.base.legacy.stringRes
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.design.l0_system.Blue2Dark
import com.spgrvl.kissos.design.l0_system.Blue3Dark
import com.spgrvl.kissos.design.l0_system.BlueDark
import com.spgrvl.kissos.design.l0_system.Green
import com.spgrvl.kissos.design.l0_system.GreenLight
import com.spgrvl.kissos.design.l0_system.Kissos
import com.spgrvl.kissos.design.l0_system.KissosDark
import com.spgrvl.kissos.design.l0_system.KissosLight
import com.spgrvl.kissos.design.l0_system.Orange
import com.spgrvl.kissos.design.l0_system.Orange3
import com.spgrvl.kissos.design.l0_system.Red
import com.spgrvl.kissos.design.l0_system.RedLight
import com.spgrvl.kissos.design.l0_system.YellowLight
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import javax.inject.Inject

@Deprecated("Legacy, get rid of it.")
class PreloadDataLogic @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    private var categoryOrderNum = 0.0

    /** Cash, the banks most people here have, and Revolut. */
    fun accountSuggestions(baseCurrency: String): ImmutableList<CreateAccountData> = listOf(
        Triple(R.string.cash, "cash", Green),
        Triple(R.string.bank_ethniki, "ic_bank_ethniki", Blue2Dark),
        Triple(R.string.bank_eurobank, "ic_bank_eurobank", Red),
        Triple(R.string.bank_alpha, "ic_bank_alpha", Blue3Dark),
        Triple(R.string.bank_piraeus, "ic_bank_piraeus", Orange3),
        Triple(R.string.revoult, "revolut", KissosDark),
    ).map { (name, icon, color) ->
        CreateAccountData(
            name = stringRes(name),
            currency = baseCurrency,
            color = color,
            icon = icon,
            balance = 0.0,
        )
    }.toImmutableList()

    suspend fun preloadCategories() {
        categoryOrderNum = 0.0

        val categoriesToPreload = preloadCategoriesCreateData()

        for (createData in categoriesToPreload) {
            preloadCategory(createData)
        }
    }

    private fun preloadCategoriesCreateData() = listOf(
        CreateCategoryData(
            name = stringRes(R.string.food_drinks),
            color = Green,
            icon = "fooddrink"
        ),

        CreateCategoryData(
            name = stringRes(R.string.bills_fees),
            color = Red,
            icon = "bills"
        ),

        CreateCategoryData(
            name = stringRes(R.string.transport),
            color = YellowLight,
            icon = "transport"
        ),

        CreateCategoryData(
            name = stringRes(R.string.groceries),
            color = GreenLight,
            icon = "groceries"
        ),

        CreateCategoryData(
            name = stringRes(R.string.entertainment),
            color = Orange,
            icon = "game"
        ),

        CreateCategoryData(
            name = stringRes(R.string.shopping),
            color = Kissos,
            icon = "shopping"
        ),

        CreateCategoryData(
            name = stringRes(R.string.gifts),
            color = RedLight,
            icon = "gift"
        ),

        CreateCategoryData(
            name = stringRes(R.string.health),
            color = KissosLight,
            icon = "health"
        ),

        CreateCategoryData(
            name = stringRes(R.string.investments),
            color = KissosDark,
            icon = "leaf"
        ),

        CreateCategoryData(
            name = stringRes(R.string.loans),
            color = BlueDark,
            icon = "loan"
        ),
    )

    private suspend fun preloadCategory(
        data: CreateCategoryData,
    ) {
        val category: Category? = either {
            Category(
                name = NotBlankTrimmedString.from(data.name).bind(),
                color = ColorInt(data.color.toArgb()),
                icon = data.icon?.let(IconAsset::from)?.getOrNull(),
                orderNum = categoryOrderNum++,
                id = CategoryId(UUID.randomUUID()),
            )
        }.getOrNull()

        if (category != null) {
            categoryRepository.save(category)
        }
    }
}
