package com.spgrvl.kissos.loans.loan.data

import com.spgrvl.kissos.legacy.datamodel.Loan
import com.spgrvl.kissos.legacy.utils.getDefaultFIATCurrency
import com.spgrvl.kissos.wallet.domain.data.Reorderable

data class DisplayLoan(
    val loan: Loan,
    val loanTotalAmount: Double,
    val amountPaid: Double,
    val currencyCode: String? = getDefaultFIATCurrency().currencyCode,
    val percentPaid: Double = 0.0
) : Reorderable {
    /** What hasn't been paid back yet. */
    val left: Double
        get() = (loanTotalAmount - amountPaid).coerceAtLeast(0.0)

    override fun getItemOrderNum(): Double {
        return loan.orderNum
    }

    override fun withNewOrderNum(newOrderNum: Double): Reorderable {
        return this.copy(
            loan = loan.copy(
                orderNum = newOrderNum
            )
        )
    }
}
