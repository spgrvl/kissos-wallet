package com.spgrvl.kissos.legacy.domain.pure.transaction

import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Income
import com.spgrvl.kissos.data.model.PositiveValue
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.TransactionMetadata
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.wallet.domain.pure.transaction.expenses
import com.spgrvl.kissos.wallet.domain.pure.transaction.incomes
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class StartingAmountTest {
    private val account = UUID.randomUUID()

    @Test
    fun `what the account already had is in its balance, but isn't income`() {
        val starting = income(isStartingAmount = true)

        AccountValueFunctions.balance(starting, account).toDouble() shouldBe Amount
        AccountValueFunctions.income(starting, account) shouldBe BigDecimal.ZERO
        AccountValueFunctions.income(income(isStartingAmount = false), account).toDouble() shouldBe Amount
    }

    @Test
    fun `what was already owed is in the balance, but isn't an expense`() {
        val starting = expense(isStartingAmount = true)

        AccountValueFunctions.balance(starting, account).toDouble() shouldBe -Amount
        AccountValueFunctions.expense(starting, account) shouldBe BigDecimal.ZERO
        AccountValueFunctions.expense(expense(isStartingAmount = false), account).toDouble() shouldBe Amount
    }

    @Test
    fun `a day's sums leave it out`() {
        val all = listOf(true, false).flatMap { listOf(income(it), expense(it)) }

        incomes(all) shouldBe listOf(all[2])
        expenses(all) shouldBe listOf(all[3])
    }

    private fun income(isStartingAmount: Boolean) = Income(
        id = TransactionId(UUID.randomUUID()),
        title = null,
        description = null,
        category = null,
        time = Instant.EPOCH,
        settled = true,
        metadata = metadata(isStartingAmount),
        tags = emptyList(),
        value = PositiveValue(PositiveDouble.unsafe(Amount), AssetCode.unsafe("EUR")),
        account = AccountId(account),
    )

    private fun expense(isStartingAmount: Boolean) = income(isStartingAmount).run {
        Expense(id, title, description, category, time, settled, metadata, tags, value, account)
    }

    private fun metadata(isStartingAmount: Boolean) = TransactionMetadata(
        recurringRuleId = null,
        paidForDateTime = null,
        loanRecordId = null,
        isStartingAmount = isStartingAmount,
    )

    private companion object {
        const val Amount = 500.0
    }
}
