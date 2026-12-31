package com.spgrvl.kissos.widgets

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.domain.AppStarter
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.widget.R as WidgetR
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

private const val LabelSize = 14f
private val Gap = 8.dp
private val LabelMargin = 4.dp

/** Under this width four labels don't fit side by side. */
private val FourInARow = 230.dp

/** Under this height a button has only its label. */
private val ButtonWithIcon = 46.dp

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun appStarter(): AppStarter
}

/** Opens a page directly: since Android 15 a widget may not do it through a broadcast. */
fun openApp(context: Context, intent: AppStarter.() -> Intent): Action {
    val entryPoint = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    return actionStartActivity(entryPoint.appStarter().intent())
}

/** The rounded card that every widget but the single buttons is on. */
@Composable
fun WidgetCard(onClick: Action?, padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val card = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .shape(WidgetR.drawable.widget_card, WidgetColors.card)
        .padding(padding)
    Column(
        modifier = if (onClick != null) card.clickable(onClick) else card,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** What a widget says when it has nothing to show. */
@Composable
fun WidgetMessage(title: String, text: String, width: Dp, onClick: Action) {
    WidgetCard(onClick) {
        WidgetText(text = title, size = 16f, width = width, bold = true)
        WidgetText(text = text, size = 14f, width = width, color = WidgetColors.muted)
    }
}

class WidgetButton(
    @DrawableRes val icon: Int,
    val label: String,
    val color: SoftColor,
    val onClick: Action,
)

@Composable
fun expenseButton(): WidgetButton = WidgetButton(
    icon = R.drawable.ic_expense,
    label = appContext().getString(R.string.expense),
    color = SoftColor.Expense,
    onClick = openApp(LocalContext.current) { addTransactionStartIntent(TransactionType.EXPENSE) },
)

@Composable
fun receiptButton(): WidgetButton = WidgetButton(
    icon = R.drawable.ic_scan_receipt,
    label = appContext().getString(R.string.receipt),
    color = SoftColor.Receipt,
    onClick = openApp(LocalContext.current) { scanReceiptStartIntent() },
)

@Composable
fun allAddButtons(): List<WidgetButton> {
    val context = LocalContext.current
    val texts = appContext()
    return listOf(
        expenseButton(),
        receiptButton(),
        WidgetButton(
            icon = R.drawable.ic_income,
            label = texts.getString(R.string.income_transaction),
            color = SoftColor.Income,
            onClick = openApp(context) { addTransactionStartIntent(TransactionType.INCOME) },
        ),
        WidgetButton(
            icon = R.drawable.ic_transfer,
            label = texts.getString(R.string.transfer),
            color = SoftColor.Transfer,
            onClick = openApp(context) { addTransactionStartIntent(TransactionType.TRANSFER) },
        ),
    )
}

/**
 * [buttons] side by side in [width] × [height], or two by two where their labels wouldn't fit. The labels
 * are all as small as the longest needs, unless [sameTextSize] is off.
 */
@Composable
fun WidgetButtons(buttons: List<WidgetButton>, width: Dp, height: Dp, sameTextSize: Boolean = true) {
    val rows = if (width < FourInARow && buttons.size > 2) buttons.chunked(2) else listOf(buttons)
    val rowHeight = (height - Gap * (rows.size - 1)) / rows.size
    Column(GlanceModifier.width(width).height(height)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) Spacer(GlanceModifier.height(Gap))
            ButtonRow(
                buttons = row,
                width = width,
                height = rowHeight,
                sameSizeAs = if (sameTextSize) buttons.map { it.label } else emptyList(),
            )
        }
    }
}

@Composable
private fun ButtonRow(buttons: List<WidgetButton>, width: Dp, height: Dp, sameSizeAs: List<String>) {
    val buttonWidth = (width - Gap * (buttons.size - 1)) / buttons.size
    val context = LocalContext.current
    Row(GlanceModifier.fillMaxWidth().height(height)) {
        buttons.forEachIndexed { index, button ->
            if (index > 0) Spacer(GlanceModifier.width(Gap))
            SoftButton(
                button = button,
                textSize = context.fittingText(
                    texts = sameSizeAs + button.label,
                    width = buttonWidth - LabelMargin * 2,
                    max = LabelSize,
                ),
                height = height,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                shape = WidgetR.drawable.widget_button,
            )
        }
    }
}

/** A widget that is one button. */
@Composable
fun SingleButton(button: WidgetButton, width: Dp, height: Dp) {
    SoftButton(
        button = button,
        textSize = LocalContext.current.fittingText(listOf(button.label), width - LabelMargin * 2, LabelSize),
        height = height,
        modifier = GlanceModifier.fillMaxSize().appWidgetBackground(),
        shape = WidgetR.drawable.widget_card,
    )
}

@Composable
private fun SoftButton(
    button: WidgetButton,
    textSize: Float?,
    height: Dp,
    modifier: GlanceModifier,
    @DrawableRes shape: Int,
) {
    Column(
        modifier = modifier.shape(shape, button.color.background).clickable(button.onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (height >= ButtonWithIcon) {
            WidgetIcon(icon = button.icon, color = button.color.text, size = 24.dp)
        }
        WidgetText(
            text = button.label,
            size = textSize ?: MinText,
            color = button.color.text,
            bold = true,
            align = TextAlign.Center,
        )
    }
}

@Composable
fun WidgetIcon(@DrawableRes icon: Int, color: ColorProvider, size: Dp) {
    Image(
        provider = ImageProvider(icon),
        contentDescription = null,
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}

/** Rounded on every Android version, unlike a corner radius. */
fun GlanceModifier.shape(@DrawableRes shape: Int, color: ColorProvider): GlanceModifier =
    background(ImageProvider(shape), colorFilter = ColorFilter.tint(color))
