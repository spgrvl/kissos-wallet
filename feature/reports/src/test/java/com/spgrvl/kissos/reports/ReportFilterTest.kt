package com.spgrvl.kissos.reports

import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.data.model.TagId
import com.spgrvl.kissos.legacy.data.model.TimePeriod
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.util.UUID

class ReportFilterTest {
    private val bank = UUID.randomUUID()
    private val cash = UUID.randomUUID()
    private val food = UUID.randomUUID()
    private val trip = TagId(UUID.randomUUID())
    private val all = ReportFilter(TimePeriod())
    private val lunch = ReportItem(
        type = TransactionType.EXPENSE,
        accounts = listOf(bank),
        category = food,
        amount = 24.6,
        text = "Ψησταριά Δοκιμή\nμε φίλους",
        tags = setOf(trip),
    )

    @Test
    fun `starts with all the income and expenses`() {
        all.matches(lunch) shouldBe true
        all.matches(lunch.copy(category = null)) shouldBe true
        all.matches(lunch.copy(type = TransactionType.TRANSFER)) shouldBe false
        all.isChanged shouldBe false
    }

    @Test
    fun `limits the accounts and categories`() {
        all.copy(accounts = setOf(cash)).matches(lunch) shouldBe false
        all.copy(accounts = setOf(cash)).matches(lunch.copy(accounts = listOf(bank, cash))) shouldBe true
        all.copy(categories = setOf(food)).matches(lunch) shouldBe true
        all.copy(categories = setOf(food)).matches(lunch.copy(category = null)) shouldBe false
        all.copy(categories = setOf(null)).matches(lunch.copy(category = null)) shouldBe true
    }

    @Test
    fun `limits the amount`() {
        all.copy(minAmount = 24.6, maxAmount = 24.6).matches(lunch) shouldBe true
        all.copy(minAmount = 25.0).matches(lunch) shouldBe false
        all.copy(maxAmount = 24.0).matches(lunch) shouldBe false
    }

    @Test
    fun `finds words without accents, also in the note`() {
        all.copy(includedWords = listOf("ψησταρια", "κάτι")).matches(lunch) shouldBe true
        all.copy(includedWords = listOf("ΦΙΛΟΥΣ")).matches(lunch) shouldBe true
        all.copy(includedWords = listOf("κάτι")).matches(lunch) shouldBe false
        all.copy(excludedWords = listOf("δοκιμη")).matches(lunch) shouldBe false
        "μάρκετ, , καφέ ,μάρκετ".toWords() shouldBe listOf("μάρκετ", "καφέ")
    }

    @Test
    fun `limits the tags`() {
        all.copy(includedTags = listOf(trip)).matches(lunch) shouldBe true
        all.copy(includedTags = listOf(trip)).matches(lunch.copy(tags = emptySet())) shouldBe false
        all.copy(excludedTags = listOf(trip)).matches(lunch) shouldBe false
    }
}
