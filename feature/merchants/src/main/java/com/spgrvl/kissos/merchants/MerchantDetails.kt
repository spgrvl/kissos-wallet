package com.spgrvl.kissos.merchants

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.navigation.navigation
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.ui.theme.components.ActionButton
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryDialog
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryRow
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.KissosToolbar
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.rememberChoiceDetails
import kotlinx.collections.immutable.toImmutableList

private const val DeleteAlpha = 0.12f

private enum class MerchantDialog { Name, Category, Account }

/** What to fill in when a receipt of this shop is scanned. */
@Composable
internal fun MerchantDetails(
    merchant: MerchantUi,
    state: MerchantsState,
    onClose: () -> Unit,
    onEvent: (MerchantsEvent) -> Unit,
) {
    val nav = navigation()
    var edited by remember { mutableStateOf(merchant) }
    var dialog by remember { mutableStateOf<MerchantDialog?>(null) }
    val category = state.categories.find { it.id == edited.category }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        KissosToolbar(onBack = { nav.onBackPressed() }, paddingBottom = 8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("merchant")) {
            PageTitle(merchant.displayName)
            PageText(stringResource(R.string.merchant_description), Modifier.padding(bottom = 8.dp))
            DetailRow(
                icon = R.drawable.ic_vue_messages_edit,
                label = stringResource(R.string.transaction_name),
                value = edited.displayName,
                onClick = { dialog = MerchantDialog.Name },
            )
            CategoryRow(category = category, onClick = { dialog = MerchantDialog.Category })
            DetailRow(
                icon = R.drawable.ic_vue_money_wallet,
                label = stringResource(R.string.account),
                value = state.accounts.find { it.id == edited.account }?.name?.value,
                empty = stringResource(R.string.pick_an_account),
                onClick = { dialog = MerchantDialog.Account },
            )
            PageText(stringResource(R.string.merchant_afm, merchant.afm), Modifier.padding(vertical = 12.dp))
            ActionButton(
                icon = R.drawable.ic_vue_main_trash,
                text = stringResource(R.string.merchant_forget),
                onClick = {
                    onEvent(MerchantsEvent.Delete(merchant.afm))
                    onClose()
                },
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .testTag("forget_merchant"),
                color = UI.colors.red,
                background = UI.colors.red.copy(alpha = DeleteAlpha),
            )
        }
        MainButton(
            text = stringResource(R.string.save),
            onClick = {
                onEvent(
                    MerchantsEvent.Save(
                        afm = edited.afm,
                        displayName = edited.displayName,
                        category = edited.category,
                        account = edited.account,
                    )
                )
                onClose()
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).testTag("save_merchant"),
        )
    }
    Dialogs(
        dialog = dialog,
        merchant = edited,
        state = state,
        onChange = {
            edited = it
            dialog = null
        },
        onDismiss = { dialog = null },
    )
}

@Composable
private fun Dialogs(
    dialog: MerchantDialog?,
    merchant: MerchantUi,
    state: MerchantsState,
    onChange: (MerchantUi) -> Unit,
    onDismiss: () -> Unit,
) {
    val details = rememberChoiceDetails()
    when (dialog) {
        MerchantDialog.Name -> TextDialog(
            title = stringResource(R.string.name_of_shop),
            text = merchant.displayName,
            onDismiss = onDismiss,
            onDone = { onChange(if (it.isBlank()) merchant else merchant.copy(displayName = it.trim())) },
        )
        MerchantDialog.Category -> CategoryDialog(
            categories = state.categories.map { it.id.value to it.name.value }.toImmutableList(),
            selected = merchant.category?.value,
            onDismiss = onDismiss,
            onPick = { id -> onChange(merchant.copy(category = state.categories.find { it.id.value == id }?.id)) },
        )
        MerchantDialog.Account -> ChoiceDialog(
            title = stringResource(R.string.pays_from_where),
            options = (listOf(null) + state.accounts).toImmutableList(),
            selected = state.accounts.find { it.id == merchant.account },
            name = { it?.name?.value ?: stringResource(R.string.merchant_no_account) },
            look = { details.account(it?.id?.value) },
            onDismiss = onDismiss,
            onPick = { onChange(merchant.copy(account = it?.id)) },
        )
        null -> Unit
    }
}
