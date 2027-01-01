package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryTile
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryTiles
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceAction
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceLook
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.modal.AddModalBackHandling
import java.util.UUID

/** Under the page of a new category, which opens from this one. */
private const val UnderCategoryPage = AboveSheets - 1

/** The page that picks a category, adds one, or changes the one that's pressed for long. */
@Suppress("LongParameterList")
@Composable
fun BoxWithConstraintsScope.ChooseCategoryModal(
    visible: Boolean,
    initialCategory: Category?,
    categories: List<Category>,
    showCategoryModal: (Category?) -> Unit,
    onCategoryChanged: (Category?) -> Unit,
    dismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AddModalBackHandling(modalId = remember { UUID.randomUUID() }, visible = visible, action = dismiss)
    if (!visible) return
    val view = LocalView.current
    onScreenStart { hideKeyboard(view) }
    val pick = { category: Category? ->
        onCategoryChanged(category)
        dismiss()
    }
    Column(
        modifier = modifier
            .zIndex(UnderCategoryPage)
            .fillMaxSize()
            .background(UI.colors.pure)
            .consumeClicks(rememberInteractionSource())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KissosToolbar(onBack = dismiss, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            PageTitle(stringResource(R.string.which_category_one))
            CategoryTiles(
                tiles = categories.map {
                    CategoryTile(
                        id = it.id.value,
                        name = it.name.value,
                        look = ChoiceLook(
                            defaultIcon = R.drawable.ic_custom_category_s,
                            iconName = it.icon?.id,
                            color = Color(it.color.value),
                        ),
                    )
                },
                selected = initialCategory?.id?.value,
                onPick = { id -> pick(categories.find { it.id.value == id }) },
                onLongPress = { id -> showCategoryModal(categories.find { it.id.value == id }) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            ChoiceAction(
                icon = R.drawable.ic_plus_line,
                text = stringResource(R.string.add_new_category),
                onClick = { showCategoryModal(null) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ChoiceAction(
                icon = R.drawable.ic_vue_money_tag,
                text = stringResource(R.string.without_category),
                onClick = { pick(null) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
