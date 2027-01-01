package com.spgrvl.kissos.transaction

import androidx.compose.runtime.Immutable
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Tag
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.domain.banknotification.SamePurchase
import com.spgrvl.kissos.legacy.data.EditTransactionDisplayLoan
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.wallet.domain.data.CustomExchangeRateState
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateCategoryData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID

@Immutable
data class EditTransactionViewState(
    val transactionType: TransactionType,
    val title: String?,
    val titleSuggestions: ImmutableSet<String>,
    val currency: String,
    val description: String?,
    val dateTime: Instant?,
    val dueDate: Instant?,
    val accounts: ImmutableList<Account>,
    val categories: ImmutableList<Category>,
    val account: Account?,
    val toAccount: Account?,
    val category: Category?,
    val amount: Double,
    val hasChanges: Boolean,
    val displayLoanHelper: EditTransactionDisplayLoan,
    val backgroundProcessingStarted: Boolean,
    val customExchangeRateState: CustomExchangeRateState,
    val tags: ImmutableList<Tag>,
    val tagUses: ImmutableMap<TagId, Int>,
    val transactionAssociatedTags: ImmutableList<TagId>,
    val receiptNote: ReceiptNote?,
    /** E.g. "Bank notification · Eurobank", for an expense added from a bank app's notification. */
    val originCaption: String?,
    val receiptDialog: ReceiptDialog?,
    /** False until the transaction is loaded: until then, what's shown may be of the one before. */
    val ready: Boolean,
    /** All the categories, with the ones used most lately first. */
    val frequentCategories: ImmutableList<Category>,
    /** Whether the keypad starts with 1, 2, 3, as on a phone, and not with 7, 8, 9. */
    val standardKeypad: Boolean,
)

sealed interface EditTransactionViewEvent {
    data class OnAmountChanged(val newAmount: Double) : EditTransactionViewEvent
    data class OnTitleChanged(val newTitle: String?) : EditTransactionViewEvent
    data class OnDescriptionChanged(val newDescription: String?) : EditTransactionViewEvent
    data class OnCategoryChanged(val newCategory: Category?) : EditTransactionViewEvent
    data class OnAccountChanged(val newAccount: Account) : EditTransactionViewEvent
    data class OnToAccountChanged(val newAccount: Account) : EditTransactionViewEvent
    data class OnDueDateChanged(val newDueDate: LocalDateTime?) : EditTransactionViewEvent
    data object OnChangeDate : EditTransactionViewEvent
    data object OnChangeTime : EditTransactionViewEvent
    data class OnSetTransactionType(val newTransactionType: TransactionType) :
        EditTransactionViewEvent

    data object OnPayPlannedPayment : EditTransactionViewEvent
    data object Delete : EditTransactionViewEvent
    data object Duplicate : EditTransactionViewEvent
    data class CreateCategory(val data: CreateCategoryData) : EditTransactionViewEvent
    data class EditCategory(val updatedCategory: Category) : EditTransactionViewEvent
    data class CreateAccount(val data: CreateAccountData) : EditTransactionViewEvent
    data class Save(val closeScreen: Boolean) : EditTransactionViewEvent
    data class SetHasChanges(val hasChangesValue: Boolean) : EditTransactionViewEvent
    data class UpdateExchangeRate(val exRate: Double?) : EditTransactionViewEvent

    /** Tries to get the missing exchange rate from the internet. */
    data object FindRate : EditTransactionViewEvent

    sealed interface ReceiptEvent : EditTransactionViewEvent {
        data class OnScanned(val qrText: String) : ReceiptEvent
        data object OnScannerUnavailable : ReceiptEvent
        data object OnScannerDownloading : ReceiptEvent

        /** The user fills the expense in instead of waiting for the receipt. */
        data object StopReading : ReceiptEvent

        data object DismissDialog : ReceiptEvent
        data class OpenDuplicate(val transaction: TransactionId) : ReceiptEvent

        /** Saves the scanned receipt with this expense, added before, instead of adding a new one. */
        data class AttachToExisting(val transaction: TransactionId) : ReceiptEvent

        /** What's being added is the same purchase as [same]: keeps one expense for both. */
        data class MarkSame(val same: SamePurchase) : ReceiptEvent

        /** What's being added isn't the purchase it looks the same as, [other]. */
        @Suppress("DataClassTypedIDs")
        data class AddAsNew(val other: UUID) : ReceiptEvent

        /** [displayName] is null when the user chose not to remember the shop. */
        data class AnswerRememberMerchant(
            val displayName: String?,
            val category: CategoryId?,
            val account: Account?,
        ) : ReceiptEvent
    }

    sealed interface TagEvent : EditTransactionViewEvent {
        data class SaveTag(val name: String) : TagEvent
        data class OnTagSelect(val selectedTag: Tag) : TagEvent
        data class OnTagDeSelect(val selectedTag: Tag) : TagEvent
        data class OnTagDelete(val selectedTag: Tag) : TagEvent
        data class OnTagEdit(val oldTag: Tag, val newTag: Tag) : TagEvent
    }
}
