package com.spgrvl.kissos.transaction

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.design.l0_system.UI
import com.spgrvl.kissos.design.l0_system.style
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import com.spgrvl.kissos.legacy.KissosWalletPreview
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.ui.SupportEmail
import com.spgrvl.kissos.ui.androidVersion
import com.spgrvl.kissos.ui.emailSupport
import com.spgrvl.kissos.ui.kissosVersion
import com.spgrvl.kissos.wallet.ui.theme.components.CategoryRow
import com.spgrvl.kissos.wallet.ui.theme.components.ChoiceDialog
import com.spgrvl.kissos.wallet.ui.theme.components.DetailRow
import com.spgrvl.kissos.wallet.ui.theme.components.LargeText
import com.spgrvl.kissos.wallet.ui.theme.components.MainButton
import com.spgrvl.kissos.wallet.ui.theme.components.PageText
import com.spgrvl.kissos.wallet.ui.theme.components.PageTitle
import com.spgrvl.kissos.wallet.ui.theme.components.SecondButton
import com.spgrvl.kissos.wallet.ui.theme.components.TextDialog
import com.spgrvl.kissos.wallet.ui.theme.components.secondaryTextColor
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

@Immutable
sealed interface ReceiptDialog {
    /** The QR code isn't from a Greek cash register, e.g. an e-invoicing provider's. */
    data class NotAadeReceipt(val qrText: String) : ReceiptDialog

    data class Duplicate(val transaction: TransactionId, val summary: PurchaseSummary?) : ReceiptDialog

    /** An expense of the same amount around then may be the same purchase, e.g. added from the bank's notification. */
    data class PossibleDuplicate(val transaction: TransactionId, val summary: PurchaseSummary) : ReceiptDialog

    /** A payment from a bank app, or a receipt whose payment is waiting, looks like the same purchase as [same]. */
    data class MaybeSame(val same: SamePurchase, val summary: PurchaseSummary) : ReceiptDialog

    /** Asked the first time an expense from this shop is saved. */
    data class RememberMerchant(val suggestedName: String) : ReceiptDialog
}

/** The other purchase in a question. */
@Immutable
data class PurchaseSummary(val name: String, val detail: String, val amount: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReceiptDialogs(
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onEnterManually: () -> Unit,
) {
    val dialog = state.receiptDialog ?: return
    val dismiss = { onEvent(EditTransactionViewEvent.ReceiptEvent.DismissDialog) }
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = UI.colors.pure,
        contentColor = UI.colors.pureInverse,
    ) {
        ReceiptQuestion(
            dialog = dialog,
            state = state,
            onEvent = onEvent,
            onDismiss = dismiss,
            onEnterManually = {
                dismiss()
                onEnterManually()
            },
        )
    }
}

@Composable
private fun ReceiptQuestion(
    dialog: ReceiptDialog,
    state: EditTransactionViewState,
    onEvent: (EditTransactionViewEvent) -> Unit,
    onDismiss: () -> Unit,
    onEnterManually: () -> Unit,
) {
    when (dialog) {
        is ReceiptDialog.NotAadeReceipt -> NotReadable(dialog = dialog, onEnterManually = onEnterManually)
        is ReceiptDialog.Duplicate -> Question(
            title = stringResource(R.string.duplicate_receipt_title),
            text = stringResource(R.string.duplicate_receipt_description),
            yes = stringResource(R.string.see_the_expense),
            no = stringResource(R.string.close),
            onYes = { onEvent(EditTransactionViewEvent.ReceiptEvent.OpenDuplicate(dialog.transaction)) },
            onNo = onDismiss,
        ) {
            dialog.summary?.let { Purchase(it) }
        }

        is ReceiptDialog.PossibleDuplicate -> Question(
            title = stringResource(R.string.same_purchase_title),
            text = stringResource(R.string.same_purchase_same_amount),
            yes = stringResource(R.string.same_purchase_attach),
            no = stringResource(R.string.same_purchase_no),
            onYes = { onEvent(EditTransactionViewEvent.ReceiptEvent.AttachToExisting(dialog.transaction)) },
            onNo = { onEvent(EditTransactionViewEvent.ReceiptEvent.AddAsNew(dialog.transaction.value)) },
        ) {
            Purchase(dialog.summary)
        }

        is ReceiptDialog.MaybeSame -> Question(
            title = stringResource(R.string.same_purchase_title),
            text = stringResource(
                when (dialog.same) {
                    is SamePurchase.Announced -> R.string.same_purchase_waits
                    is SamePurchase.Saved -> R.string.same_purchase_similar
                }
            ),
            yes = stringResource(R.string.same_purchase_yes),
            no = stringResource(R.string.same_purchase_no),
            onYes = { onEvent(EditTransactionViewEvent.ReceiptEvent.MarkSame(dialog.same)) },
            onNo = { onEvent(EditTransactionViewEvent.ReceiptEvent.AddAsNew(dialog.same.id)) },
        ) {
            Purchase(dialog.summary)
        }

        is ReceiptDialog.RememberMerchant -> RememberShop(dialog = dialog, state = state, onAnswer = onEvent)
    }
}

/** One question with two answers under each other, so that both fit in large text. */
@Suppress("LongParameterList")
@Composable
private fun Question(
    title: String,
    text: String,
    yes: String,
    no: String,
    onYes: () -> Unit,
    onNo: () -> Unit,
    content: @Composable () -> Unit = {},
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        PageTitle(title)
        PageText(text = text, color = UI.colors.pureInverse)
        content()
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MainButton(text = yes, onClick = onYes, modifier = Modifier.testTag("question_yes"))
            SecondButton(text = no, onClick = onNo, modifier = Modifier.testTag("question_no"))
        }
    }
}

@Composable
private fun Purchase(summary: PurchaseSummary) {
    val largeText = LocalDensity.current.fontScale >= LargeText
    val amount = @Composable {
        Text(text = summary.amount, style = UI.typo.nB1.style(fontWeight = FontWeight.ExtraBold))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp)
            .background(UI.colors.medium, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = summary.name, style = UI.typo.b2.style(fontWeight = FontWeight.Bold))
            Text(
                text = summary.detail,
                style = UI.typo.nC.style(color = secondaryTextColor, fontWeight = FontWeight.Medium)
            )
            if (largeText) amount()
        }
        if (!largeText) amount()
    }
}

@Composable
private fun NotReadable(dialog: ReceiptDialog.NotAadeReceipt, onEnterManually: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val noEmailMessage = stringResource(R.string.report_receipt_no_email, SupportEmail)
    Question(
        title = stringResource(R.string.not_aade_receipt_title),
        text = stringResource(R.string.not_aade_receipt_description),
        yes = stringResource(R.string.enter_manually),
        no = stringResource(R.string.report_receipt),
        onYes = onEnterManually,
        onNo = {
            if (!context.emailReceiptReport(dialog.qrText)) {
                clipboard.setText(AnnotatedString(dialog.qrText))
                Toast.makeText(context, noEmailMessage, Toast.LENGTH_LONG).show()
            }
        },
    )
}

/** Opens an email to support with the QR text filled in; false when there's no email app. */
private fun Context.emailReceiptReport(qrText: String): Boolean = emailSupport(
    subject = getString(R.string.report_receipt_subject),
    body = getString(R.string.report_receipt_body, qrText, kissosVersion, androidVersion),
)

private enum class ShopDetail { Name, Category, Account }

/** What's filled in the next time, which is also what this expense gets. */
@Composable
private fun RememberShop(
    dialog: ReceiptDialog.RememberMerchant,
    state: EditTransactionViewState,
    onAnswer: (EditTransactionViewEvent.ReceiptEvent) -> Unit,
) {
    var name by remember(dialog) { mutableStateOf(dialog.suggestedName) }
    var category by remember(dialog) { mutableStateOf(state.category) }
    var account by remember(dialog) { mutableStateOf(state.account) }
    var changing by remember(dialog) { mutableStateOf<ShopDetail?>(null) }
    val close = { changing = null }
    Question(
        title = stringResource(R.string.remember_merchant_title),
        text = stringResource(R.string.remember_merchant_description),
        yes = stringResource(R.string.remember_merchant_yes),
        no = stringResource(R.string.not_now),
        onYes = {
            // Without a name there's nothing to remember it by
            if (name.isBlank()) {
                changing = ShopDetail.Name
            } else {
                onAnswer(
                    EditTransactionViewEvent.ReceiptEvent.AnswerRememberMerchant(
                        displayName = name,
                        category = category?.id,
                        account = account,
                    )
                )
            }
        },
        onNo = {
            onAnswer(
                EditTransactionViewEvent.ReceiptEvent.AnswerRememberMerchant(
                    displayName = null,
                    category = null,
                    account = null,
                )
            )
        },
    ) {
        Column(Modifier.padding(top = 8.dp)) {
            DetailRow(
                icon = R.drawable.ic_vue_shop_shop,
                label = stringResource(R.string.shop_name),
                value = name,
                empty = stringResource(R.string.add_a_name),
                onClick = { changing = ShopDetail.Name },
            )
            CategoryRow(category = category, onClick = { changing = ShopDetail.Category })
            DetailRow(
                icon = R.drawable.ic_vue_money_wallet,
                label = stringResource(R.string.from),
                value = account?.name,
                empty = stringResource(R.string.pick_an_account),
                onClick = { changing = ShopDetail.Account },
            )
        }
    }
    when (changing) {
        ShopDetail.Name -> TextDialog(
            title = stringResource(R.string.shop_name),
            text = name,
            onDismiss = close,
            onDone = {
                name = it
                close()
            },
        )

        ShopDetail.Category -> ChoiceDialog(
            title = stringResource(R.string.category),
            options = remember(state.categories) { (listOf(null) + state.categories).toImmutableList() },
            selected = state.categories.find { it.id == category?.id },
            name = { it?.name?.value ?: stringResource(R.string.unspecified) },
            onDismiss = close,
            onPick = {
                category = it
                close()
            },
        )

        ShopDetail.Account -> ChoiceDialog(
            title = stringResource(R.string.pick_an_account),
            options = state.accounts,
            selected = state.accounts.find { it.id == account?.id },
            name = { it?.name.orEmpty() },
            onDismiss = close,
            onPick = {
                account = it
                close()
            },
        )

        null -> Unit
    }
}

enum class QuestionPreview { NotReadable, SamePurchase, RememberShop }

/** For screenshot tests: a sheet isn't drawn in them. */
@Composable
internal fun ReceiptQuestionUiTest(preview: QuestionPreview, dark: Boolean) {
    KissosWalletPreview(if (dark) Theme.DARK else Theme.LIGHT) {
        ReceiptQuestion(
            dialog = when (preview) {
                QuestionPreview.NotReadable -> ReceiptDialog.NotAadeReceipt(qrText = "")
                QuestionPreview.SamePurchase -> ReceiptDialog.PossibleDuplicate(
                    transaction = TransactionId(UUID.randomUUID()),
                    summary = PurchaseSummary(
                        name = "Example Market",
                        detail = "22 Dec, 18:44 · Bank",
                        amount = "24.60 €",
                    ),
                )

                QuestionPreview.RememberShop -> ReceiptDialog.RememberMerchant(suggestedName = "Example Market")
            },
            state = previewState(TransactionType.EXPENSE),
            onEvent = {},
            onDismiss = {},
            onEnterManually = {},
        )
    }
}
