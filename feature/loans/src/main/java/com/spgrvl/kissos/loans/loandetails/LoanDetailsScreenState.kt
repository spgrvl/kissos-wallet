package com.spgrvl.kissos.loans.loandetails

import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.Loan
import com.spgrvl.kissos.loans.loan.data.DisplayLoanRecord
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanModalData
import com.spgrvl.kissos.wallet.ui.theme.modal.LoanRecordModalData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import java.time.Instant

data class LoanDetailsScreenState(
    val baseCurrency: String,
    val loan: Loan?,
    val displayLoanRecords: ImmutableList<DisplayLoanRecord>,
    val loanTotalAmount: Double,
    val amountPaid: Double,
    val loanAmountPaid: Double,
    val accounts: ImmutableList<Account>,
    val selectedLoanAccount: Account?,
    val createLoanTransaction: Boolean,
    val loanModalData: LoanModalData?,
    val loanRecordModalData: LoanRecordModalData?,
    val waitModalVisible: Boolean,
    val isDeleteModalVisible: Boolean,
    val dateTime: Instant,
    /** Currencies of the accounts with no exchange rate on this phone yet. */
    val missingRates: ImmutableSet<String>,
    /** How much one of the main currency is in each of the accounts' currencies that are known. */
    val rates: ImmutableMap<String, Double>,
)
