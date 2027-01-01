package com.spgrvl.kissos.categories

import com.spgrvl.kissos.legacy.data.model.TimePeriod
import com.spgrvl.kissos.wallet.domain.data.SortOrder
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData

sealed interface CategoriesScreenEvent {
    data class OnReorder(val newOrder: List<CategoryData>) : CategoriesScreenEvent
    data class OnSort(val sortOrder: SortOrder) : CategoriesScreenEvent
    data class OnPeriodChange(val period: TimePeriod) : CategoriesScreenEvent
    data class OnCreateCategory(val createCategoryData: CreateCategoryData) : CategoriesScreenEvent
    data class OnSearchQueryUpdate(val queryString: String) : CategoriesScreenEvent
}
