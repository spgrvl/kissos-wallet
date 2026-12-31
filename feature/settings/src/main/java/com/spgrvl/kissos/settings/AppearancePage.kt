package com.spgrvl.kissos.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.AppColor
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.system.colors.accent
import com.spgrvl.kissos.design.system.colors.hasPhoneColors
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSection
import com.spgrvl.kissos.wallet.ui.theme.components.MenuSwitchRow
import com.spgrvl.kissos.wallet.ui.theme.modal.CoverPage
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.FormTile
import com.spgrvl.kissos.wallet.ui.theme.modal.edit.TileGrid

private const val ExampleAmount = 837.6
private val Themes = listOf(Theme.LIGHT, Theme.DARK, Theme.AMOLED_DARK, Theme.AUTO)

/** Light or dark, and the app's color. Everything changes at once, also behind this page. */
@Composable
internal fun AppearancePage(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    canUsePhoneColors: Boolean = hasPhoneColors,
) {
    CoverPage(title = stringResource(R.string.appearance), onBack = onBack, modifier = modifier) {
        TileGrid(columns = Themes.size, tiles = Themes) { theme, tile ->
            FormTile(
                icon = null,
                defaultIcon = themeIcon(theme),
                label = themeName(theme),
                isSelected = theme == state.currentTheme,
                onClick = { onEvent(SettingsEvent.SetTheme(theme)) },
                modifier = tile.testTag("theme_${theme.name}"),
            )
        }
        MenuSection(stringResource(R.string.color))
        TileGrid(columns = AppColor.entries.size, tiles = AppColor.entries) { color, tile ->
            ColorTile(
                color = color,
                isSelected = color == state.appColor && !(state.phoneColors && canUsePhoneColors),
                onClick = { onEvent(SettingsEvent.SetColor(color)) },
                modifier = tile.testTag("color_${color.key}"),
            )
        }
        if (canUsePhoneColors) {
            Spacer(Modifier.height(8.dp))
            MenuSwitchRow(
                icon = R.drawable.ic_vue_design_color_swatch,
                title = stringResource(R.string.phone_colors),
                description = stringResource(R.string.phone_colors_description),
                checked = state.phoneColors,
                onCheckedChange = { onEvent(SettingsEvent.SetPhoneColors(it)) },
            )
        }
        MenuSection(stringResource(R.string.how_it_will_look))
        Example(currency = state.currencyCode)
    }
}

@Composable
private fun ColorTile(color: AppColor, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = color.accent(dark = !UI.colors.isLight)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .thenIf(isSelected) { border(3.dp, accent.text, CircleShape) }
                .padding(6.dp)
                .background(accent.fill, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null, tint = accent.onFill)
            }
        }
        Text(
            text = stringResource(color.label),
            textAlign = TextAlign.Center,
            style = UI.typo.nC.style(fontWeight = FontWeight.Bold)
        )
    }
}

@get:StringRes
private val AppColor.label: Int
    get() = when (this) {
        AppColor.Purple -> R.string.color_purple
        AppColor.Lavender -> R.string.color_lavender
        AppColor.Blue -> R.string.color_blue
        AppColor.Raspberry -> R.string.color_raspberry
    }

/** A few parts of Home, which only show the colors. */
@Composable
private fun Example(currency: String) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(UI.colors.primaryFill, RoundedCornerShape(28.dp))
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.home_left),
                style = UI.typo.b2.style(color = UI.colors.onPrimary, fontWeight = FontWeight.Bold)
            )
            Text(
                text = CurrencyDisplay.money(LocalContext.current, ExampleAmount, currency),
                style = UI.typo.nH2.style(color = UI.colors.onPrimary, fontWeight = FontWeight.ExtraBold)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(UI.colors.primaryTint, RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.create_first_planned_payment),
                style = UI.typo.b2.style(fontWeight = FontWeight.Bold)
            )
            Text(
                text = stringResource(R.string.add_planned_payment),
                style = UI.typo.b2.style(color = UI.colors.primary, fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

/** For screenshot tests. */
@Composable
internal fun AppearanceUiTest(dark: Boolean) {
    KissosWalletPreview(theme = if (dark) Theme.DARK else Theme.LIGHT) {
        AppearancePage(
            state = previewSettingsState.copy(currentTheme = if (dark) Theme.DARK else Theme.LIGHT),
            onEvent = {},
            onBack = {},
            canUsePhoneColors = true,
        )
    }
}
