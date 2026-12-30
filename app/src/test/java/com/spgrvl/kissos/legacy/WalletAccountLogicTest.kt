package com.spgrvl.kissos.legacy

import com.spgrvl.kissos.base.TestDispatchersProvider
import com.spgrvl.kissos.base.legacy.stringRes
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.fake.FakeTransactionDao
import com.spgrvl.kissos.data.db.entity.TransactionEntity
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.ui.R
import com.spgrvl.kissos.wallet.domain.deprecated.logic.WalletAccountLogic
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.util.UUID

class WalletAccountLogicTest {
    private val account = Account(name = "Bank", currency = "EUR", color = 0, id = UUID.randomUUID())
    private val dao = FakeTransactionDao()
    private val accounts = mockk<AccountRepository> {
        coEvery { findById(any()) } returns com.spgrvl.kissos.data.model.Account(
            id = AccountId(account.id),
            name = NotBlankTrimmedString.unsafe("Bank"),
            asset = AssetCode.unsafe("EUR"),
            color = ColorInt(0),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )
    }
    private val mapper = TransactionMapper(accounts)
    private val logic = WalletAccountLogic(
        transactionRepository = TransactionRepository(
            mapper = mapper,
            transactionDao = dao,
            writeTransactionDao = dao,
            dispatchersProvider = TestDispatchersProvider,
            tagRepository = mockk(relaxed = true),
        ),
        transactionMapper = mapper,
        accountDataAct = mockk(),
        sharedPrefs = mockk(),
        currencyRepository = mockk(),
        timeProvider = mockk<TimeProvider> { every { utcNow() } returns Instant.EPOCH },
    )

    @Before
    fun setUp() {
        mockkStatic(::stringRes)
        every { stringRes(R.string.starting_amount) } returns "Starting"
        every { stringRes(R.string.adjust_balance) } returns "Correction"
    }

    @After
    fun tearDown() = unmockkStatic(::stringRes)

    @Test
    fun `correcting the amount of a new account changes the same entry`() = runTest {
        logic.adjustBalance(account, actualBalance = 0.0, newBalance = 500.0)
        logic.adjustBalance(account, actualBalance = 500.0, newBalance = 450.0)
        dao.findAll().map { it.summary() } shouldBe listOf("INCOME 450.0 Starting true")

        logic.adjustBalance(account, actualBalance = 450.0, newBalance = -20.0)
        dao.findAll().map { it.summary() } shouldBe listOf("EXPENSE 20.0 Starting true")

        logic.adjustBalance(account, actualBalance = -20.0, newBalance = 0.0)
        dao.findAll() shouldBe emptyList()
    }

    @Test
    fun `after an expense, the difference is an income or an expense`() = runTest {
        logic.adjustBalance(account, actualBalance = 0.0, newBalance = 500.0)
        dao.save(
            TransactionEntity(accountId = account.id, type = TransactionType.EXPENSE, amount = 30.0, title = "Bakery")
        )
        logic.adjustBalance(account, actualBalance = 470.0, newBalance = 480.0)

        dao.findAll().map { it.summary() }.toSet() shouldBe setOf(
            "INCOME 500.0 Starting true",
            "EXPENSE 30.0 Bakery false",
            "INCOME 10.0 Correction false",
        )
    }

    @Test
    fun `without a change nothing is saved`() = runTest {
        logic.adjustBalance(account, actualBalance = 500.0, newBalance = 500.0)

        dao.findAll() shouldBe emptyList()
    }

    private fun TransactionEntity.summary() = "$type $amount $title $isStartingAmount"
}
