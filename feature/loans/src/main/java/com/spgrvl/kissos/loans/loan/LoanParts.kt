package com.spgrvl.kissos.loans.loan

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.spgrvl.kissos.data.model.LoanType
import com.spgrvl.kissos.ui.CurrencyDisplay
import com.spgrvl.kissos.ui.R

@Composable
internal fun money(amount: Double, currency: String): String =
    CurrencyDisplay.money(LocalContext.current, amount, currency)

/** How much of a loan has been paid back, by whoever owes it. */
@Composable
internal fun paidText(type: LoanType, paid: Double, total: Double, currency: String): String {
    val lent = type == LoanType.LEND
    return if (paid > 0) {
        stringResource(
            if (lent) R.string.loan_they_paid_of else R.string.loan_you_paid_of,
            money(paid, currency),
            money(total, currency),
        )
    } else {
        stringResource(if (lent) R.string.loan_they_paid_nothing else R.string.loan_you_paid_nothing)
    }
}
