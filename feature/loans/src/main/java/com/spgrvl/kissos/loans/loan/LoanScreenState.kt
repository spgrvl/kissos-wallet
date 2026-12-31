package com.spgrvl.kissos.loans.loan

import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.loans.loan.data.DisplayLoan
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanModalData
import kotlinx.collections.immutable.ImmutableList
import java.time.Instant

data class LoanScreenState(
    val baseCurrency: String,
    val completedLoans: ImmutableList<DisplayLoan>,
    val pendingLoans: ImmutableList<DisplayLoan>,
    val accounts: ImmutableList<Account>,
    val selectedAccount: Account?,
    val loanModalData: LoanModalData?,
    val reorderModalVisible: Boolean,
    /** In the main currency, like [totalOwedAmount]. */
    val totalOweAmount: Double,
    val totalOwedAmount: Double,
    val totalsCurrency: String,
    val paidOffLoanVisibility: Boolean,
    val dateTime: Instant,
)