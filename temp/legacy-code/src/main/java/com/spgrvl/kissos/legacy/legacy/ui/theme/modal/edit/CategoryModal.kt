package com.spgrvl.kissos.wallet.ui.theme.modal.edit

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.domain.legacy.ui.ColorRow
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.legacy.utils.consumeClicks
import com.spgrvl.kissos.legacy.utils.hideKeyboard
import com.spgrvl.kissos.legacy.utils.onScreenStart
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.legacy.utils.selectEndTextFieldValue
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import com.spgrvl.kissos.wallet.ui.theme.Kissos
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconMDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.ItemIconSDefaultIcon
import com.spgrvl.kissos.wallet.ui.theme.components.KissosNameTextField
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.dynamicContrast
import com.spgrvl.kissos.wallet.ui.theme.modal.AddModalBackHandling
import com.spgrvl.kissos.wallet.ui.theme.modal.ChooseIconModal
import java.util.UUID

@Deprecated("Old design system. Use `:ivy-design` and Material3")
data class CategoryModalData(
    val category: Category?,
    val id: UUID = UUID.randomUUID(),
    val autoFocusKeyboard: Boolean = true,
)

/** Icons that suit many categories; the others are behind "All". */
private val usualIcons = listOf(
    "gift" to R.string.icon_gifts,
    "coffee" to R.string.icon_coffee,
    "game" to R.string.icon_games,
)

/** From this text size the icons are two in a row. */
private const val LargeText = 1.3f
private const val SelectedAlpha = 0.14f
private const val AboveSheets = 1_200f

/** The page of a new category, or of one that changes. It covers what's under it. */
@Composable
fun BoxWithConstraintsScope.CategoryModal(
    modal: CategoryModalData?,
    onCreateCategory: (CreateCategoryData) -> Unit,
    onEditCategory: (Category) -> Unit,
    dismiss: () -> Unit,
) {
    AddModalBackHandling(modalId = modal?.id, visible = modal != null, action = dismiss)
    if (modal != null) {
        BoxWithConstraints(
            modifier = Modifier
                .zIndex(AboveSheets)
                .fillMaxSize()
                .background(UI.colors.pure)
                .consumeClicks(rememberInteractionSource())
        ) {
            CategoryPage(
                modal = modal,
                onCreateCategory = onCreateCategory,
                onEditCategory = onEditCategory,
                dismiss = dismiss,
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.CategoryPage(
    modal: CategoryModalData,
    onCreateCategory: (CreateCategoryData) -> Unit,
    onEditCategory: (Category) -> Unit,
    dismiss: () -> Unit,
) {
    val category = modal.category
    var name by remember(modal) { mutableStateOf(selectEndTextFieldValue(category?.name?.value)) }
    var color by remember(modal) { mutableStateOf(category?.color?.let { Color(it.value) } ?: Kissos) }
    var icon by remember(modal) { mutableStateOf(category?.icon?.id) }
    var allIconsVisible by remember(modal) { mutableStateOf(false) }
    val view = LocalView.current
    val close = {
        hideKeyboard(view)
        dismiss()
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        KissosToolbar(onBack = close, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PageTitle(stringResource(if (category == null) R.string.add_new_category else R.string.edit_category))
            ItemIconMDefaultIcon(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(color, CircleShape)
                    .clickable(onClickLabel = stringResource(R.string.choose_icon)) { allIconsVisible = true }
                    .testTag("modal_item_icon"),
                iconName = icon,
                tint = color.dynamicContrast(),
                defaultIcon = R.drawable.ic_custom_category_m,
            )
            MenuSection(stringResource(R.string.transaction_name), spaceAbove = 16.dp)
            CategoryName(name = name, focusFirst = modal.autoFocusKeyboard, onType = { name = it })
            MenuSection(stringResource(R.string.icon), spaceAbove = 20.dp)
            Icons(
                selected = icon,
                onPick = { icon = it },
                onShowAll = {
                    hideKeyboard(view)
                    allIconsVisible = true
                },
            )
            MenuSection(stringResource(R.string.color), spaceAbove = 20.dp)
            ColorRow(
                selectedColor = color,
                onColorSelected = { color = it },
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
        }
        MainButton(
            text = stringResource(R.string.save),
            enabled = name.text.isNotBlank(),
            onClick = {
                val typed = name.text.trim()
                if (category == null) {
                    onCreateCategory(CreateCategoryData(name = typed, color = color, icon = icon))
                } else {
                    NotBlankTrimmedString.from(typed).getOrNull()?.let {
                        onEditCategory(
                            category.copy(
                                name = it,
                                color = ColorInt(color.toArgb()),
                                icon = icon?.let(IconAsset::unsafe),
                            )
                        )
                    }
                }
                close()
            },
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("save_category"),
        )
    }
    ChooseIconModal(
        visible = allIconsVisible,
        initialIcon = icon ?: "category",
        color = color,
        id = remember(icon) { UUID.randomUUID() },
        dismiss = { allIconsVisible = false },
    ) {
        icon = it
    }
}

@Composable
private fun CategoryName(name: TextFieldValue, focusFirst: Boolean, onType: (TextFieldValue) -> Unit) {
    val focus = remember { FocusRequester() }
    val view = LocalView.current
    LaunchedEffect(Unit) {
        if (focusFirst) focus.requestFocus()
    }
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .focusRequester(focus)
            .testTag("category_name"),
        value = name,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        textStyle = UI.typo.b2.style(fontWeight = FontWeight.Bold),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { hideKeyboard(view) }),
        onValueChange = onType,
    )
}

@Composable
private fun Icons(selected: String?, onPick: (String) -> Unit, onShowAll: () -> Unit) {
    // One that isn't among the usual ones shows in the last tile
    val other = selected?.takeIf { icon -> usualIcons.none { it.first == icon } }
    val columns = if (LocalDensity.current.fontScale >= LargeText) 2 else usualIcons.size + 1
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (usualIcons + (other to R.string.all_icons)).chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (icon, label) ->
                    val isAll = label == R.string.all_icons
                    IconTile(
                        icon = icon,
                        label = stringResource(label),
                        isSelected = icon != null && icon == selected,
                        onClick = { if (isAll) onShowAll() else icon?.let(onPick) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun IconTile(
    icon: String?,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val color = if (isSelected) UI.colors.primary else UI.colors.pureInverse
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) UI.colors.primary.copy(alpha = SelectedAlpha) else UI.colors.medium)
            .thenIf(isSelected) { border(2.dp, color, shape) }
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ItemIconSDefaultIcon(iconName = icon, defaultIcon = R.drawable.ic_custom_category_s, tint = color)
        Text(
            text = label,
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun IconNameRow(
    hint: String,
    @DrawableRes defaultIcon: Int,
    color: Color,
    icon: String?,

    autoFocusKeyboard: Boolean,

    nameTextFieldValue: TextFieldValue,
    setNameTextFieldValue: (TextFieldValue) -> Unit,

    showChooseIconModal: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        val nameFocus = remember { FocusRequester() }

        onScreenStart {
            if (autoFocusKeyboard) {
                nameFocus.requestFocus()
            }
        }

        Spacer(Modifier.width(24.dp))

        ItemIconMDefaultIcon(
            modifier = Modifier
                .clip(CircleShape)
                .background(color, CircleShape)
                .clickable {
                    showChooseIconModal()
                }
                .testTag("modal_item_icon"),
            iconName = icon,
            tint = color.dynamicContrast(),
            defaultIcon = defaultIcon
        )

        val view = LocalView.current
        KissosNameTextField(
            modifier = Modifier
                .padding(start = 28.dp, end = 36.dp)
                .focusRequester(nameFocus),
            underlineModifier = Modifier.padding(start = 24.dp, end = 32.dp),
            value = nameTextFieldValue,
            hint = hint,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Text,
                autoCorrect = true
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    hideKeyboard(view)
                }
            ),
        ) { newValue ->
            setNameTextFieldValue(newValue)
        }
    }
}

@Preview
@Composable
private fun PreviewCategoryModal() {
    KissosWalletPreview {
        CategoryModal(
            modal = CategoryModalData(null),
            onCreateCategory = { },
            onEditCategory = { }
        ) {
        }
    }
}
