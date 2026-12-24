package com.spgrvl.kissos.onboarding

import androidx.compose.ui.graphics.Color
import com.spgrvl.kissos.wallet.domain.deprecated.logic.model.CreateAccountData
import io.kotest.matchers.shouldBe
import org.junit.Test

class AccountChoiceTest {

    @Test
    fun `changing the base currency moves only the accounts that were in it`() {
        val accounts = listOf(account("Cash", "USD"), account("Savings", "GBP"))

        val updated = accounts.withBaseCurrency(old = "USD", new = "EUR")

        updated.map { it.data.currency } shouldBe listOf("EUR", "GBP")
    }

    @Test
    fun `updating an account leaves the others as they were`() {
        val accounts = listOf(account("Cash", "EUR"), account("Bank", "EUR"))

        val updated = accounts.updated(index = 1) { it.copy(selected = false) }

        updated.map(AccountChoice::selected) shouldBe listOf(true, false)
    }

    private fun account(name: String, currency: String) = AccountChoice(
        data = CreateAccountData(
            name = name,
            currency = currency,
            color = Color.Green,
            icon = null,
            balance = 0.0,
        ),
        selected = true,
    )
}
