package com.spgrvl.kissos.navigation

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant
import java.util.UUID

data object MainScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object AccountsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object OnboardingScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

/** What the "+" opens: an expense, a receipt, or something less common. */
data object AddScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class CSVScreen(
    val launchedFromOnboarding: Boolean
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

@Suppress("DataClassDefaultValues", "DataClassTypedIDs")
data class EditTransactionScreen(
    val initialTransactionId: UUID?,
    val type: TransactionType,
    // extras
    val accountId: UUID? = null,
    val categoryId: UUID? = null,
    /** Opens the receipt scanner right away. */
    val scanReceipt: Boolean = false,
    /** A receipt QR code that was already scanned, e.g. opened from the phone's camera app. */
    val receiptQrText: String? = null,
    /** A payment detected in a bank app's notification, to fill the expense in from. */
    val detectedPaymentId: UUID? = null,
    /** The package of a bank app that announced interest without the amount. */
    val interestFrom: String? = null,
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class TransactionsScreen(
    val accountId: UUID? = null,
    val categoryId: UUID? = null,
    val unspecifiedCategory: Boolean? = false,
    val transactionType: TransactionType? = null,
    val accountIdFilterList: List<UUID> = persistentListOf(),
    val transactions: List<Transaction> = persistentListOf()
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

/** Expenses that aren't in a category, from [from] to [to]; null for the current month. */
@Suppress("DataClassDefaultValues")
data class UncategorisedExpensesScreen(
    val from: Instant? = null,
    val to: Instant? = null,
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class PieChartStatisticScreen(
    val type: TransactionType,
    val filterExcluded: Boolean = true,
    val accountList: ImmutableList<UUID> = persistentListOf(),
    val transactions: ImmutableList<Transaction> = persistentListOf(),
    val treatTransfersAsIncomeExpense: Boolean = false
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class EditPlannedScreen(
    val plannedPaymentRuleId: UUID?,
    val type: TransactionType,
    val amount: Double? = null,
    val accountId: UUID? = null,
    val categoryId: UUID? = null,
    val title: String? = null,
    val description: String? = null,
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object BalanceScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object PlannedPaymentsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object CategoriesScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object SettingsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object AdvancedSettingsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object AboutScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class ImportScreen(
    val launchedFromOnboarding: Boolean,
    /** Goes straight to restoring a Kissos backup, without asking which app the data is from. */
    val restoreBackup: Boolean,
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

/** This month next to the ones before it. */
data class CompareMonthsScreen(val type: TransactionType) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object ReportScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object BudgetScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object LoansScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object SearchScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data class LoanDetailsScreen(
    val loanId: UUID
) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object MerchantsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object BankNotificationsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

/**
 * Sets up a card whose payments Kissos should find.
 *
 * @param cardId the bank app's package, or the id of a card that's read from emails
 */
@Suppress("DataClassTypedIDs")
data class BankCardSetupScreen(val cardId: String) : Screen {
    override val isLegacy: Boolean
        get() = true
}

/** A card that's set up: where its expenses go, and what Kissos kept from it. */
@Suppress("DataClassTypedIDs")
data class BankCardScreen(val cardId: String) : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object MissingBankCardScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object DetectedPaymentsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

/** What happened to the payments that don't wait any more. */
data object DetectedPaymentsHistoryScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object UnrecognisedNotificationsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object ExchangeRatesScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object FeaturesScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object AttributionsScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object ReleasesScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}

data object DisclaimerScreen : Screen {
    override val isLegacy: Boolean
        get() = true
}