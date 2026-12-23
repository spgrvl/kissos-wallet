package com.spgrvl.kissos.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.design.utils.thenIf
import com.spgrvl.kissos.legacy.Constants
import com.spgrvl.kissos.legacy.kissosWalletCtx
import com.spgrvl.kissos.legacy.utils.clickableNoIndication
import com.spgrvl.kissos.legacy.utils.colorLerp
import com.spgrvl.kissos.legacy.utils.lerp
import com.spgrvl.kissos.legacy.utils.navigationBarInset
import com.spgrvl.kissos.legacy.utils.openUrl
import com.spgrvl.kissos.legacy.utils.rememberInteractionSource
import com.spgrvl.kissos.legacy.utils.rememberSwipeListenerState
import com.spgrvl.kissos.legacy.utils.springBounce
import com.spgrvl.kissos.legacy.utils.statusBarInset
import com.spgrvl.kissos.legacy.utils.toDensityPx
import com.spgrvl.kissos.legacy.utils.verticalSwipeListener
import com.spgrvl.kissos.navigation.BudgetScreen
import com.spgrvl.kissos.navigation.CategoriesScreen
import com.spgrvl.kissos.navigation.KissosPreview
import com.spgrvl.kissos.navigation.LoansScreen
import com.spgrvl.kissos.navigation.PlannedPaymentsScreen
import com.spgrvl.kissos.navigation.ReportScreen
import com.spgrvl.kissos.navigation.SearchScreen
import com.spgrvl.kissos.navigation.SettingsScreen
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.Blue
import com.spgrvl.kissos.wallet.ui.theme.Gray
import com.spgrvl.kissos.wallet.ui.theme.components.BufferBattery
import com.spgrvl.kissos.wallet.ui.theme.components.CircleButtonFilled
import com.spgrvl.kissos.wallet.ui.theme.components.KissosIcon
import com.spgrvl.kissos.wallet.ui.theme.components.WordPerLineText
import com.spgrvl.kissos.wallet.ui.theme.modal.AddModalBackHandling
import com.spgrvl.kissos.wallet.ui.theme.wallet.AmountCurrencyB1
import java.util.UUID
import kotlin.math.roundToInt

private const val SWIPE_UP_THRESHOLD_CLOSE_MORE_MENU = 300

@Composable
fun BoxWithConstraintsScope.MoreMenu(
    expanded: Boolean,

    balance: Double,
    buffer: Double,
    currency: String,
    theme: Theme,

    setExpanded: (Boolean) -> Unit,
    onSwitchTheme: () -> Unit,
    onBufferClick: () -> Unit,
    onCurrencyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kissosContext = kissosWalletCtx()

    val percentExpanded by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = springBounce(),
        label = ""
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) -180f else 0f,
        animationSpec = springBounce(),
        label = ""
    )

    val buttonSizePx = 40.dp.toDensityPx()

    val xBase = kissosContext.screenWidth - 24.dp.toDensityPx()
    val yBaseCollapsed = 20.dp.toDensityPx() + statusBarInset()
    val yBaseExpanded = kissosContext.screenHeight - 48.dp.toDensityPx() - navigationBarInset()

    val yButton = lerp(
        start = yBaseCollapsed,
        end = yBaseExpanded - buttonSizePx,
        fraction = percentExpanded
    )

    // Background
    val colorMedium = UI.colors.medium
    if (percentExpanded > 0.01f) {
        Canvas(
            modifier = modifier
                .fillMaxSize()
                .clickableNoIndication(rememberInteractionSource()) {
                    // do nothing
                }
                .zIndex(500f)
        ) {
            val radiusCollapsed = buttonSizePx / 2f
            val radiusExpanded = kissosContext.screenHeight * 1.5f
            val radius = lerp(radiusCollapsed, radiusExpanded, percentExpanded)

            val yBackground = lerp(
                start = yBaseCollapsed + radius,
                end = yBaseExpanded,
                fraction = percentExpanded
            )

            drawCircle(
                color = colorMedium,
                center = Offset(
                    x = xBase - buttonSizePx / 2f,
                    y = yBackground
                ),
                radius = radius
            )
        }
    }

    if (percentExpanded > 0.01f) {
        Column(
            modifier = modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .fillMaxSize()
                .alpha(percentExpanded)
                .verticalScroll(rememberScrollState())
                .zIndex(510f)
                .verticalSwipeListener(
                    sensitivity = SWIPE_UP_THRESHOLD_CLOSE_MORE_MENU,
                    state = rememberSwipeListenerState(),
                    onSwipeUp = {
                        setExpanded(false)
                    }
                )
        ) {
            val modalId = remember {
                UUID.randomUUID()
            }

            AddModalBackHandling(
                modalId = modalId,
                visible = expanded
            ) {
                setExpanded(false)
            }

            Content(
                theme = theme,
                onSwitchTheme = onSwitchTheme,
                balance = balance,
                buffer = buffer,
                currency = currency,
                onBufferClick = onBufferClick,
                onCurrencyClick = onCurrencyClick
            )
        }
    }

    CircleButtonFilled(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)

                layout(placeable.width, placeable.height) {
                    placeable.place(
                        x = xBase.roundToInt() - buttonSizePx.roundToInt(),
                        y = yButton.roundToInt()
                    )
                }
            }
            .rotate(iconRotation)
            .thenIf(expanded) {
                zIndex(520f)
            }
            .testTag("home_more_menu_arrow"),
        backgroundColor = colorLerp(UI.colors.medium, UI.colors.pure, percentExpanded),
        icon = R.drawable.ic_expandarrow
    ) {
        setExpanded(!expanded)
    }
}

@Composable
private fun ColumnScope.Content(
    balance: Double,
    buffer: Double,
    currency: String,
    theme: Theme,

    onSwitchTheme: () -> Unit,
    onBufferClick: () -> Unit,
    onCurrencyClick: () -> Unit,
) {
    Spacer(Modifier.height(24.dp))

    val nav = navigation()
    SearchButton {
        nav.navigateTo(
            screen = SearchScreen
        )
    }

    Spacer(Modifier.height(16.dp))

    QuickAccess(
        theme = theme,
        onSwitchTheme = onSwitchTheme
    )

    Spacer(Modifier.height(40.dp))

    Buffer(
        buffer = buffer,
        currency = currency,
        balance = balance,
        onBufferClick = onBufferClick
    )

    Spacer(Modifier.height(16.dp))

    OpenSource()

    Spacer(Modifier.weight(1f))
}

@Composable
private fun SearchButton(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.rFull)
            .background(UI.colors.pure)
            .border(1.dp, Gray, UI.shapes.rFull)
            .clickable {
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(12.dp))

        KissosIcon(icon = R.drawable.ic_search)

        Spacer(Modifier.width(12.dp))

        Text(
            modifier = Modifier.padding(
                vertical = 12.dp,
            ),
            text = stringResource(R.string.search_transactions),
            style = UI.typo.b2.style(
                fontWeight = FontWeight.SemiBold,
                color = UI.colors.pureInverse
            )
        )

        Spacer(Modifier.width(16.dp))
    }
}

@Composable
private fun ColumnScope.OpenSource() {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(UI.shapes.r4)
            .background(UI.colors.pure)
            .clickable {
                openUrl(
                    uriHandler = uriHandler,
                    url = Constants.URL_KISSOS_REPO
                )
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(16.dp))

        KissosIcon(
            icon = R.drawable.github_logo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.kissos_open_source),
                style = UI.typo.b2.style(
                    fontWeight = FontWeight.ExtraBold
                )
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = Constants.URL_KISSOS_REPO,
                style = UI.typo.c.style(
                    fontWeight = FontWeight.ExtraBold,
                    color = Blue
                )
            )
        }
    }
}

@Composable
private fun ColumnScope.Buffer(
    buffer: Double,
    currency: String,
    balance: Double,
    onBufferClick: () -> Unit
) {
    // The amount goes under the title when they don't fit side by side
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoIndication(rememberInteractionSource()) {
                onBufferClick()
            }
            .testTag("savings_goal_row")
            .padding(start = 24.dp, end = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.padding(end = 8.dp),
            text = stringResource(R.string.savings_goal),
            style = UI.typo.b1.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold
            )
        )

        AmountCurrencyB1(
            amount = buffer,
            currency = currency,
            amountFontWeight = FontWeight.ExtraBold
        )
    }

    Spacer(Modifier.height(12.dp))

    BufferBattery(
        modifier = Modifier.padding(horizontal = 16.dp),
        buffer = buffer,
        currency = currency,
        balance = balance,
    ) {
        onBufferClick()
    }
}

@Composable
private fun QuickAccess(
    theme: Theme,
    onSwitchTheme: () -> Unit
) {
    Column {
        val nav = navigation()

        Text(
            modifier = Modifier.padding(start = 24.dp),
            text = stringResource(R.string.quick_access),
            style = UI.typo.b2.style()
        )

        Spacer(Modifier.height(16.dp))

        // Equal columns, so a long label wraps in its own column instead of crowding its neighbours
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickAccessPadding),
            verticalAlignment = Alignment.Top
        ) {
            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_settings,
                label = stringResource(R.string.settings)
            ) {
                nav.navigateTo(SettingsScreen)
            }

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_categories,
                label = stringResource(R.string.categories)
            ) {
                nav.navigateTo(CategoriesScreen)
            }

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = when (theme) {
                    Theme.LIGHT -> R.drawable.home_more_menu_light_mode
                    Theme.DARK -> R.drawable.home_more_menu_dark_mode
                    Theme.AMOLED_DARK -> R.drawable.home_more_menu_amoled_dark_mode
                    Theme.AUTO -> R.drawable.home_more_menu_auto_mode
                },
                label = when (theme) {
                    Theme.LIGHT -> stringResource(R.string.light_mode)
                    Theme.DARK -> stringResource(R.string.dark_mode)
                    Theme.AMOLED_DARK -> stringResource(R.string.amoled_mode)
                    Theme.AUTO -> stringResource(R.string.auto_mode)
                },
                backgroundColor = when (theme) {
                    Theme.LIGHT -> UI.colors.pure
                    Theme.DARK -> UI.colors.pureInverse
                    Theme.AMOLED_DARK -> UI.colors.pureInverse
                    Theme.AUTO -> UI.colors.pure
                },
                tint = when (theme) {
                    Theme.LIGHT -> UI.colors.pureInverse
                    Theme.DARK -> UI.colors.pure
                    Theme.AMOLED_DARK -> UI.colors.pure
                    Theme.AUTO -> UI.colors.pureInverse
                }
            ) {
                onSwitchTheme()
            }

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_planned_payments,
                label = stringResource(R.string.planned_payments)
            ) {
                nav.navigateTo(PlannedPaymentsScreen)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Second row: three columns as wide as the first row's, centred under them
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickAccessPadding),
            verticalAlignment = Alignment.Top
        ) {
            Spacer(Modifier.weight(HalfColumn))

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_reports,
                label = stringResource(R.string.reports),
            ) {
                nav.navigateTo(ReportScreen)
            }

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_budgets,
                label = stringResource(R.string.budgets),
            ) {
                nav.navigateTo(BudgetScreen)
            }

            MoreMenuButton(
                modifier = Modifier.weight(1f),
                icon = R.drawable.home_more_menu_loans,
                label = stringResource(R.string.loans),
            ) {
                nav.navigateTo(LoansScreen)
            }

            Spacer(Modifier.weight(HalfColumn))
        }
    }
}

private val QuickAccessPadding = 8.dp
private const val HalfColumn = 0.5f

@Composable
private fun MoreMenuButton(
    @DrawableRes icon: Int,
    label: String,
    modifier: Modifier = Modifier,

    backgroundColor: Color = UI.colors.pure,
    tint: Color = UI.colors.pureInverse,
    expandPadding: Dp = 14.dp,

    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircleButtonFilled(
            icon = icon,
            backgroundColor = backgroundColor,
            tint = tint,
            clickAreaPadding = expandPadding,
            onClick = onClick
        )

        Spacer(Modifier.height(8.dp))

        WordPerLineText(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .clickableNoIndication(rememberInteractionSource()) {
                    onClick()
                },
            text = label,
            style = UI.typo.c.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        )
    }
}

@Preview
@Composable
private fun BoxWithConstraintsScope.Preview_Expanded() {
    KissosPreview {
        MoreMenu(
            expanded = true,
            balance = 7523.43,
            buffer = 5000.0,
            currency = "BGN",
            theme = Theme.LIGHT,
            setExpanded = {
            },
            onSwitchTheme = {},
            onBufferClick = {},
            onCurrencyClick = {}
        )
    }
}

@Preview
@Composable
private fun BoxWithConstraintsScope.Preview() {
    KissosPreview {
        var expanded by remember { mutableStateOf(false) }

        MoreMenu(
            expanded = expanded,
            balance = 7523.43,
            buffer = 5000.0,
            currency = "BGN",
            theme = Theme.LIGHT,
            setExpanded = {
                expanded = it
            },
            onSwitchTheme = {},
            onBufferClick = {},
            onCurrencyClick = {}
        )
    }
}
