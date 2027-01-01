package com.spgrvl.kissos.wallet.ui.theme.components

import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.legacy.data.AppBaseData
import com.spgrvl.kissos.legacy.datamodel.Account
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import org.junit.Test
import java.math.BigDecimal

class WaitingSumTest {
    private val euros = Account(name = "Test card", currency = "EUR", color = 0)
    private val pounds = Account(name = "Test travel", currency = "GBP", color = 0)
    private val baseData = AppBaseData(
        baseCurrency = "EUR",
        accounts = persistentListOf(euros, pounds),
        categories = persistentListOf(),
    )

    private fun one(type: TransactionType, amount: String, account: Account = euros) =
        Transaction(accountId = account.id, type = type, amount = BigDecimal(amount))

    private fun sum(vararg waiting: Transaction) = waitingSum(waiting.toList(), baseData, paymentsInBase = 99.0)

    @Test
    fun `only payments count when there are some`() {
        sum(
            one(TransactionType.EXPENSE, "420"),
            one(TransactionType.EXPENSE, "18.90"),
            one(TransactionType.INCOME, "1000"),
        ) shouldBe WaitingSum(count = 2, amount = 438.9, currency = "EUR", isIncome = false)
    }

    @Test
    fun `payments in one other currency keep it, in more they're in the main one`() {
        val abroad = one(TransactionType.EXPENSE, "10", pounds)
        sum(abroad) shouldBe WaitingSum(count = 1, amount = 10.0, currency = "GBP", isIncome = false)
        sum(abroad, one(TransactionType.EXPENSE, "5")) shouldBe
            WaitingSum(count = 2, amount = 99.0, currency = "EUR", isIncome = false)
    }

    @Test
    fun `with nothing to pay it's what comes in`() {
        sum(one(TransactionType.INCOME, "1000")) shouldBe
            WaitingSum(count = 1, amount = 1000.0, currency = "EUR", isIncome = true)
        sum(one(TransactionType.TRANSFER, "50")).shouldBeNull()
    }
}
