package com.spgrvl.kissos.banknotifications

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.QuietButton
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.ImmutableList
import java.util.UUID

/** The step's content, which scrolls, and its buttons, always in view. */
@Composable
private fun ColumnScope.Step(
    title: String,
    buttons: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
    ) {
        PageTitle(title)
        content()
    }
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = buttons,
    )
}

/** What Kissos will read of this card and what it won't, before anything is turned on. */
@Composable
internal fun ColumnScope.PromiseStep(card: BankCardUi, onContinue: () -> Unit, onLater: () -> Unit) {
    Step(
        title = stringResource(
            if (card.byEmail) R.string.only_its_emails else R.string.only_its_notifications,
            card.name,
        ),
        buttons = {
            MainButton(stringResource(R.string.ok_continue), onContinue)
            QuietButton(stringResource(R.string.not_now), onLater)
        },
    ) {
        when {
            card.byEmail -> EmailPromise(card)
            card.supported -> {
                OnlyThisApp(card.name)
                Point(R.drawable.ic_vue_money_receipt_items, R.string.promise_keeps, R.string.promise_keeps_text)
                Point(R.drawable.ic_vue_security_shield, R.string.promise_stays, R.string.promise_stays_text)
            }

            else -> {
                PageText(stringResource(R.string.promise_unsupported), Modifier.padding(bottom = 16.dp))
                OnlyThisApp(card.name)
                Point(R.drawable.ic_vue_main_archive, R.string.promise_week, R.string.promise_week_text)
                Point(R.drawable.ic_vue_security_shield, R.string.promise_stays, R.string.promise_you_send_text)
            }
        }
    }
}

@Composable
private fun OnlyThisApp(name: String) {
    Point(R.drawable.ic_vue_security_eye, R.string.promise_only_app, R.string.promise_only_app_text, name)
}

@Composable
private fun EmailPromise(card: BankCardUi) {
    Column {
        PageText(stringResource(R.string.promise_email, card.name))
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(UI.colors.medium)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExampleEmail(sender = card.name, read = true)
            ExampleEmail(sender = stringResource(R.string.example_sender_friend), read = false)
            ExampleEmail(sender = stringResource(R.string.example_sender_work), read = false)
        }
        Point(R.drawable.ic_vue_security_eye, R.string.promise_sender, R.string.promise_sender_text, card.name)
        Point(R.drawable.ic_vue_security_lock, R.string.promise_no_password, R.string.promise_no_password_text)
        Point(R.drawable.ic_vue_security_shield, R.string.promise_stays, R.string.promise_stays_email_text)
    }
}

@Composable
private fun ExampleEmail(sender: String, read: Boolean) {
    val color = if (read) UI.colors.green else secondaryTextColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(UI.colors.pure)
            .border(2.dp, if (read) UI.colors.green else Color.Transparent, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_vue_messages_letter), contentDescription = null, tint = color)
        Text(
            modifier = Modifier.weight(1f),
            text = sender,
            style = UI.typo.nB2.style(fontWeight = FontWeight.Bold)
        )
        Text(
            text = stringResource(if (read) R.string.example_read else R.string.example_skipped),
            style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun Point(@DrawableRes icon: Int, title: Int, text: Int, name: String = "") {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = UI.colors.primary)
        Column(Modifier.weight(1f)) {
            Text(text = stringResource(title, name), style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
            Text(
                text = stringResource(text, name),
                style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
            )
        }
    }
}

@Composable
internal fun ColumnScope.EmailAppStep(
    card: BankCardUi,
    apps: ImmutableList<InstalledApp>,
    onContinue: (String) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    Step(
        title = stringResource(R.string.where_do_you_read_emails),
        buttons = {
            MainButton(
                text = stringResource(R.string.bank_notifications_continue),
                enabled = picked != null,
                onClick = { picked?.let(onContinue) },
            )
        },
    ) {
        PageText(
            stringResource(
                if (apps.isEmpty()) R.string.no_email_app else R.string.where_do_you_read_emails_text,
                card.name,
            )
        )
        apps.forEach { app ->
            Option(title = app.label, selected = picked == app.packageName) { picked = app.packageName }
        }
        if (apps.size > 1) {
            PageText(stringResource(R.string.one_email_app_is_enough), Modifier.padding(top = 16.dp))
        }
    }
}

/** @param onContinue with the account the user picked, or null for a new one */
@Composable
internal fun ColumnScope.AccountStep(
    card: BankCardUi,
    accounts: ImmutableList<AccountChoice>,
    onContinue: (UUID?) -> Unit,
) {
    // Most likely the same card, e.g. when it's set up again
    var picked by rememberSaveable { mutableStateOf(accounts.find { it.name.equals(card.name, true) }?.id) }
    Step(
        title = stringResource(R.string.where_expenses_go),
        buttons = {
            MainButton(stringResource(R.string.bank_notifications_continue), { onContinue(picked) })
        },
    ) {
        PageText(stringResource(R.string.where_expenses_go_text, card.name))
        Option(
            title = stringResource(R.string.new_card_account, card.name),
            description = stringResource(R.string.new_card_account_text),
            selected = picked == null,
        ) { picked = null }
        accounts.forEach { account ->
            Option(title = account.name, selected = picked == account.id) { picked = account.id }
        }
    }
}

@Composable
private fun Option(
    title: String,
    selected: Boolean,
    description: String? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .border(2.dp, if (selected) UI.colors.primary else UI.colors.medium, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
            description?.let {
                Text(
                    text = it,
                    style = UI.typo.nB2.style(color = secondaryTextColor, fontWeight = FontWeight.Normal)
                )
            }
        }
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = UI.colors.primary),
        )
    }
}

/** What Android's own page will say, and what Kissos does with it, before opening it. */
@Composable
internal fun ColumnScope.AccessStep(state: BankNotificationsState, onOpen: () -> Unit) {
    Step(
        title = stringResource(R.string.one_permission),
        buttons = {
            MainButton(stringResource(R.string.open_phone_settings), onOpen)
        },
    ) {
        PageText(text = stringResource(R.string.one_permission_text), color = UI.colors.pureInverse)
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(UI.colors.medium)
                .padding(18.dp),
        ) {
            Text(
                text = stringResource(R.string.all_notifications_title),
                style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold)
            )
            Text(
                text = stringResource(R.string.all_notifications_text),
                style = UI.typo.nB2.style(fontWeight = FontWeight.Normal)
            )
        }
        PageText(stringResource(R.string.kissos_will_read))
        state.cards.forEach { card ->
            Listed(
                text = if (card.byEmail) {
                    stringResource(R.string.reads_card_emails, card.name, card.emailApp?.label.orEmpty())
                } else {
                    stringResource(R.string.reads_card_notifications, card.name)
                },
                icon = R.drawable.ic_check,
                color = UI.colors.green,
            )
        }
        PageText(stringResource(R.string.kissos_wont_read), Modifier.padding(top = 12.dp))
        Listed(
            text = stringResource(R.string.kissos_wont_read_text),
            icon = R.drawable.ic_vue_security_shield,
            color = UI.colors.red,
        )
        PageText(stringResource(R.string.permission_can_be_removed), Modifier.padding(vertical = 12.dp))
        if (state.mayBeRestricted) RestrictedSettings()
    }
}

@Composable
private fun Listed(text: String, @DrawableRes icon: Int, color: Color) {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(28.dp),
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
        )
        Text(text = text, style = UI.typo.nB2.style(fontWeight = FontWeight.Bold))
    }
}

@Composable
internal fun ColumnScope.ReadyStep(card: BankCardUi, onDone: () -> Unit, onNoPayments: () -> Unit) {
    Step(
        title = stringResource(R.string.setup_ready),
        buttons = {
            MainButton(stringResource(R.string.done), onDone)
        },
    ) {
        PageText(
            text = if (card.supported) {
                stringResource(R.string.setup_ready_text, card.name)
            } else {
                stringResource(R.string.setup_ready_unsupported, card.name)
            },
            modifier = Modifier.padding(bottom = 16.dp),
            color = UI.colors.pureInverse,
        )
        card.emailApp?.let {
            PageText(stringResource(R.string.setup_ready_email, it.label), Modifier.padding(bottom = 16.dp))
        }
        if (card.supported) NoPaymentsRow(onClick = onNoPayments)
    }
}
