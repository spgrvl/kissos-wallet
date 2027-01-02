package com.spgrvl.kissos.domain.banknotification

import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.fake.FakeBankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentKind
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.PositiveValue
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.model.TransactionId
import com.spgrvl.kissos.data.model.TransactionMetadata
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.model.primitive.PositiveDouble
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

class DetectedPaymentsTest {
    private val now = Instant.parse("2026-11-21T12:00:00Z")
    private val account = Account(
        id = AccountId(UUID.randomUUID()),
        name = NotBlankTrimmedString.from("Revolut").getOrNull()!!,
        asset = AssetCode.from("EUR").getOrNull()!!,
        color = ColorInt(0),
        icon = null,
        includeInBalance = true,
        orderNum = 0.0,
    )
    private val health = UUID.randomUUID()

    private val dao = FakeBankNotificationDao()
    private val prefs = mockk<BankNotificationPrefs> {
        every { apps } returns flowOf(listOf(BankApp("com.revolut.revolut", account.id.value.toString(), false, 0)))
    }
    private val accountRepository = mockk<AccountRepository> {
        coEvery { findById(account.id) } returns account
    }
    private val transactionRepository = mockk<TransactionRepository>(relaxed = true) {
        coEvery { findAllBetween(any(), any()) } returns emptyList()
    }
    private val timeProvider = mockk<TimeProvider> { every { utcNow() } returns now }
    private val titles = PaymentTitles { "Account charge" }
    private val payments =
        DetectedPayments(dao, prefs, accountRepository, transactionRepository, timeProvider, titles)

    private fun payment(
        amount: Double = 3.20,
        currency: String = "EUR",
        payee: String? = "Φαρμακείο Δοκιμή",
        hint: String? = "❤️",
        postedAt: Instant = now,
        kind: DetectedPaymentKind = DetectedPaymentKind.PAYMENT,
        sourcePackage: String = "com.revolut.revolut",
    ) = DetectedPaymentEntity(
        id = UUID.randomUUID(),
        dedupKey = UUID.randomUUID().toString(),
        sourcePackage = sourcePackage,
        postedAt = postedAt,
        amount = amount,
        currency = currency,
        direction = "OUT",
        payee = payee,
        categoryHint = hint,
        status = DetectedPaymentStatus.NEW,
        transactionId = null,
        createdAt = now,
        kind = kind,
        matchedPaymentId = null,
    )

    private fun debit(amount: Double = 19.11, payee: String = "TEST MARKET", postedAt: Instant = now) =
        payment(
            amount = amount,
            payee = payee,
            hint = null,
            postedAt = postedAt,
            kind = DetectedPaymentKind.ACCOUNT_DEBIT,
        )

    private fun charge(sourcePackage: String, postedAt: Instant = now) = payment(
        payee = null,
        hint = null,
        postedAt = postedAt,
        kind = DetectedPaymentKind.ACCOUNT_DEBIT,
        sourcePackage = sourcePackage,
    )

    private fun curve(amount: Double = 3.20, postedAt: Instant = now) = payment(
        amount = amount,
        payee = "Test Shopping Testville",
        hint = null,
        postedAt = postedAt,
        sourcePackage = SupportedBankApps.CURVE,
    )

    private fun expense(amount: Double) = Expense(
        id = TransactionId(UUID.randomUUID()),
        title = null,
        description = null,
        category = null,
        time = now.minusSeconds(600),
        settled = true,
        metadata = TransactionMetadata(recurringRuleId = null, paidForDateTime = null, loanRecordId = null),
        tags = emptyList(),
        value = PositiveValue(PositiveDouble.from(amount).getOrNull()!!, account.asset),
        account = AccountId(UUID.randomUUID()),
    )

    private fun days(n: Long): Duration = Duration.ofDays(n)

    @Test
    fun `a payment in its account's currency can be added directly`() = runTest {
        // when
        val draft = payments.draft(payment())

        // then
        draft.account shouldBe account
        draft.title shouldBe "Φαρμακείο Δοκιμή"
        draft.canAddDirectly.shouldBeTrue()
    }

    @Test
    fun `the category and account the user picks are used, and the category remembered`() = runTest {
        // given
        val other = account.copy(id = AccountId(UUID.randomUUID()))
        val payment = payment(hint = null)
        dao.insertPayment(payment)
        val saved = slot<Transaction>()
        coEvery { transactionRepository.save(capture(saved)) } returns Unit

        // when
        payments.add(payment.id, choice = PaymentChoice(other, CategoryId(health))).shouldBeTrue()

        // then
        (saved.captured as Expense).account shouldBe other.id
        saved.captured.category shouldBe CategoryId(health)
        payments.draft(payment()).categoryId shouldBe CategoryId(health)
    }

    @Test
    fun `an account in another currency can't be picked for a payment`() = runTest {
        // given
        val dollars = account.copy(asset = AssetCode.unsafe("USD"))
        val payment = payment()
        dao.insertPayment(payment)

        // then
        payments.add(payment.id, asNew = true, choice = PaymentChoice(dollars, null)).shouldBeFalse()
    }

    @Test
    fun `a payment in another currency needs the user`() = runTest {
        payments.draft(payment(currency = "USD")).canAddDirectly.shouldBeFalse()
    }

    @Test
    fun `a payment that may already be in, in any account, needs the user`() = runTest {
        // given: e.g. a scanned receipt, saved as cash
        val receiptExpense = expense(3.20)
        coEvery { transactionRepository.findAllBetween(any(), any()) } returns listOf(receiptExpense)

        // when
        val draft = payments.draft(payment())

        // then
        draft.sameAs shouldBe SamePurchase.Saved(receiptExpense)
        draft.canAddDirectly.shouldBeFalse()
        draft.canAddAsNew.shouldBeTrue()
    }

    @Test
    fun `an account debit matches the card payment of the same amount days before it`() = runTest {
        // given: the card payment on Saturday, its debit on Monday
        val card = payment(amount = 19.11, payee = "TEST MARKET AEBE", postedAt = now - days(2))
        dao.insertPayment(card)

        // then
        payments.matchingPayment(debit())?.id shouldBe card.id
    }

    @Test
    fun `each card payment matches one account debit`() = runTest {
        // given: two equal payments in a week, the first one's debit already matched
        val first = payment(amount = 2.50, postedAt = now - days(3))
        val second = payment(amount = 2.50, postedAt = now - days(2))
        dao.insertPayment(first)
        dao.insertPayment(second)
        dao.insertPayment(
            debit(amount = 2.50).copy(status = DetectedPaymentStatus.MATCHED, matchedPaymentId = first.id)
        )

        // then: the second debit matches the other payment, and a third has nothing left to match
        val secondDebit = debit(amount = 2.50)
        payments.matchingPayment(secondDebit)?.id shouldBe second.id
        dao.insertPayment(secondDebit.copy(status = DetectedPaymentStatus.MATCHED, matchedPaymentId = second.id))
        payments.matchingPayment(debit(amount = 2.50)).shouldBeNull()
    }

    @Test
    fun `an account debit doesn't match another amount, an older payment, another app or a later one`() = runTest {
        dao.insertPayment(payment(amount = 19.12, postedAt = now - days(1)))
        dao.insertPayment(payment(amount = 19.11, postedAt = now - days(8)))
        dao.insertPayment(payment(amount = 19.11, postedAt = now - days(1), sourcePackage = "gr.payzy"))
        dao.insertPayment(payment(amount = 19.11, postedAt = now + days(1)))

        payments.matchingPayment(debit()).shouldBeNull()
    }

    @Test
    fun `a card payment is never matched as if it were a debit`() = runTest {
        dao.insertPayment(payment(amount = 19.11, postedAt = now - days(1)))

        payments.matchingPayment(payment(amount = 19.11)).shouldBeNull()
    }

    @Test
    fun `an unmatched account debit can be added directly, unless the payee was just paid another amount`() =
        runTest {
            // given: a standing order, never paid by card
            payments.draft(debit(payee = "ΠΑΓΙΑ ΕΝΤΟΛΗ")).canAddDirectly.shouldBeTrue()

            // when: a card payment to the same payee for another amount, e.g. a fuel pre-authorisation
            dao.insertPayment(payment(amount = 50.00, payee = "TEST FUEL STATION", postedAt = now - days(2)))
            val draft = payments.draft(debit(amount = 43.70, payee = "TEST FUEL"))

            // then
            draft.sameAs.shouldBeInstanceOf<SamePurchase.Announced>()
            draft.canAddDirectly.shouldBeFalse()
        }

    @Test
    fun `undo turns a matched debit into a payment of its own`() = runTest {
        // given
        val card = payment(amount = 19.11, postedAt = now - days(2))
        val matched = debit().copy(status = DetectedPaymentStatus.MATCHED, matchedPaymentId = card.id)
        dao.insertPayment(card)
        dao.insertPayment(matched)

        // when
        payments.undo(matched.id)

        // then
        val undone = dao.findPayment(matched.id)!!
        undone.status shouldBe DetectedPaymentStatus.NEW
        undone.matchedPaymentId.shouldBeNull()
    }

    @Test
    fun `of two apps announcing the same amount, only the later one is asked about`() = runTest {
        // given
        val first = payment(sourcePackage = "gr.payzy")
        val second = payment(postedAt = now.plusSeconds(5))
        dao.insertPayment(first)
        dao.insertPayment(second)

        // then
        payments.draft(first).sameAs.shouldBeNull()
        payments.draft(second).sameAs shouldBe SamePurchase.Announced(first, first.payee)
        payments.add(second.id).shouldBeFalse()
        payments.add(second.id, asNew = true).shouldBeTrue()
    }

    @Test
    fun `a payment isn't the same as itself, saved with less precise times`() = runTest {
        // given
        val payment = payment()
        dao.insertPayment(payment)

        // then
        payments.draft(payment.copy(createdAt = payment.createdAt.plusNanos(500))).sameAs.shouldBeNull()
    }

    @Test
    fun `the same app's daily coffee isn't the same purchase, while announcing one twice is`() = runTest {
        val yesterday = payment(postedAt = now - Duration.ofHours(23))
        val today = payment()
        val again = payment(postedAt = now.plusSeconds(30))
        dao.insertPayment(yesterday)
        dao.insertPayment(today)
        dao.insertPayment(again)

        payments.draft(today).sameAs.shouldBeNull()
        payments.draft(again).sameAs shouldBe SamePurchase.Announced(today, today.payee)
    }

    @Test
    fun `the same purchase as a waiting payment leaves only that one waiting, with either app's account`() = runTest {
        // given: the first app has no account
        val first = payment(sourcePackage = "gr.payzy")
        val second = payment(postedAt = now.plusSeconds(5))
        dao.insertPayment(first)
        dao.insertPayment(second)
        payments.draft(first).canAddDirectly.shouldBeFalse()

        // when
        payments.markSame(second.id).shouldBeTrue()

        // then
        dao.findPayment(second.id)?.status shouldBe DetectedPaymentStatus.MATCHED
        dao.findPayment(second.id)?.matchedPaymentId shouldBe first.id
        payments.draft(first).account shouldBe account
        payments.draft(first).canAddDirectly.shouldBeTrue()
    }

    @Test
    fun `the same purchase as a receipt's expense shows the app on it, until undone`() = runTest {
        // given
        val expense = expense(3.20)
        coEvery { transactionRepository.findAllBetween(any(), any()) } returns listOf(expense)
        val payment = payment()
        dao.insertPayment(payment)

        // when
        payments.markSame(payment.id).shouldBeTrue()

        // then
        dao.findPayment(payment.id)?.status shouldBe DetectedPaymentStatus.MATCHED
        payments.origin(expense.id.value) shouldBe payment.sourcePackage
        coVerify(exactly = 0) { transactionRepository.save(any()) }

        // when
        payments.undo(payment.id)

        // then: waiting again, and the expense stays
        dao.findPayment(payment.id)?.status shouldBe DetectedPaymentStatus.NEW
        payments.origin(expense.id.value).shouldBeNull()
        coVerify(exactly = 0) { transactionRepository.deleteById(any()) }
    }

    @Test
    fun `Curve's payment and the card it charged wait as one, with the shop's name and the card's account`() =
        runTest {
            for (curveFirst in listOf(true, false)) {
                // given
                dao.deleteAllPayments()
                val curve = curve()
                val card = payment(payee = "CRV*TEST SHOPPIN", postedAt = now.plusSeconds(2))

                // when
                val received = (if (curveFirst) listOf(curve, card) else listOf(card, curve))
                    .map { payments.receive(it) }

                // then
                received.last()?.id shouldBe card.id
                dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 1
                val draft = payments.draft(received.last()!!)
                draft.title shouldBe "Test Shopping Testville"
                draft.canAddDirectly.shouldBeTrue()
            }
        }

    @Test
    fun `nothing new when Curve's payment or the card's was already added`() = runTest {
        for (curveAdded in listOf(true, false)) {
            dao.deleteAllPayments()
            val card = payment(payee = "CRV*TEST SHOPPIN")
            val (added, later) = if (curveAdded) curve() to card else card to curve()
            dao.insertPayment(added)
            payments.markAdded(added.id, UUID.randomUUID())

            payments.receive(later).shouldBeNull()
            dao.findPayment(later.id)?.status shouldBe DetectedPaymentStatus.MATCHED
        }
    }

    @Test
    fun `two equal purchases with Curve stay two`() = runTest {
        // when
        payments.receive(curve())
        payments.receive(payment(payee = "CRV*TEST SHOPPIN"))
        payments.receive(curve(postedAt = now.plusSeconds(60)))
        payments.receive(payment(payee = "CRV*TEST SHOPPIN", postedAt = now.plusSeconds(61)))

        // then
        dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 2
        dao.countPayments(DetectedPaymentStatus.MATCHED) shouldBe 2
    }

    @Test
    fun `payments that were waiting twice since before are merged`() = runTest {
        // given
        val curve = curve()
        val card = payment(payee = "CRV*TEST SHOPPIN")
        val other = payment(amount = 7.77, payee = "CRV*OTHER")
        listOf(curve, card, other).forEach { dao.insertPayment(it) }

        // then
        payments.mergeWaiting() shouldBe listOf(curve.id)
        dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 2
        payments.mergeWaiting() shouldBe emptyList()
    }

    @Test
    fun `a card payment merged with Curve's still matches its own account debit`() = runTest {
        // given
        val card = payment(amount = 19.11, payee = "CRV*TEST SHOPPIN", postedAt = now - days(2))
        payments.receive(card)
        payments.receive(curve(amount = 19.11, postedAt = now - days(2)))

        // then
        payments.matchingPayment(debit())?.id shouldBe card.id
    }

    @Test
    fun `the same purchase announced by two apps at once is added once`() = runBlocking<Unit> {
        // given
        val saved = CopyOnWriteArrayList<Expense>()
        coEvery { transactionRepository.findAllBetween(any(), any()) } coAnswers { saved.toList().also { delay(1) } }
        coEvery { transactionRepository.save(any()) } coAnswers {
            delay(1)
            saved.add(firstArg<Transaction>() as Expense)
        }
        val both = listOf(payment(), payment(payee = "TEST PHARMACY"))
        both.forEach { dao.insertPayment(it) }

        // when
        both.map { launch(Dispatchers.Default) { payments.add(it.id) } }.joinAll()

        // then
        saved.size shouldBe 1
    }

    @Test
    fun `learns the user's name and category for a payee, and the category for the bank's own`() = runTest {
        // given
        payments.learn(payment(payee = "Test Pharmacy"), title = "Pharmacy", categoryId = health)

        // when: the same payee, and another one with the same bank category
        val samePayee = payments.draft(payment(payee = "TEST  PHARMACY "))
        val sameHint = payments.draft(payment(payee = "Another pharmacy"))

        // then
        samePayee.title shouldBe "Pharmacy"
        samePayee.categoryId shouldBe CategoryId(health)
        sameHint.title shouldBe "Another pharmacy"
        sameHint.categoryId shouldBe CategoryId(health)
    }

    @Test
    fun `learns only the shop's category, and keeps the name the user gave it`() = runTest {
        payments.learn(payment(payee = "Test Pharmacy", hint = null), title = "Pharmacy", categoryId = null)

        payments.learnShop(payment = null, title = "TEST PHARMACY", categoryId = health)

        val samePayee = payments.draft(payment(payee = "Test Pharmacy"))
        samePayee.title shouldBe "Pharmacy"
        samePayee.categoryId shouldBe CategoryId(health)
        payments.draft(payment(payee = "Another pharmacy")).categoryId shouldBe null
    }

    @Test
    fun `learns the shop of a payment by the bank's name for it, until it's forgotten`() = runTest {
        val payment = payment(payee = "Test Pharmacy")

        payments.learnShop(payment, title = "Pharmacy", categoryId = health)
        payments.draft(payment(payee = "Test Pharmacy")).title shouldBe "Pharmacy"
        payments.draft(payment(payee = "Test Pharmacy")).categoryId shouldBe CategoryId(health)
        payments.draft(payment(payee = "Another pharmacy")).categoryId shouldBe null

        payments.learnShop(payment, title = "Pharmacy", categoryId = null)
        payments.draft(payment(payee = "Test Pharmacy")).categoryId shouldBe null
    }

    @Test
    fun `adding saves an expense and marks the payment added, once`() = runTest {
        // given
        val payment = payment()
        dao.insertPayment(payment)
        val saved = slot<Expense>()
        coEvery { transactionRepository.save(capture(saved)) } returns Unit

        // when
        val added = payments.add(payment.id)
        val addedAgain = payments.add(payment.id)

        // then
        added.shouldBeTrue()
        addedAgain.shouldBeFalse()
        saved.captured.value.amount.value shouldBe 3.20
        saved.captured.account shouldBe account.id
        saved.captured.time shouldBe now
        dao.findPayment(payment.id)?.status shouldBe DetectedPaymentStatus.ADDED
        dao.findPayment(payment.id)?.transactionId shouldBe saved.captured.id.value
        payments.origin(saved.captured.id.value) shouldBe payment.sourcePackage
        coVerify(exactly = 1) { transactionRepository.save(any()) }
    }

    @Test
    fun `saving it from the expense screen remembers which app it came from`() = runTest {
        // given
        val payment = payment()
        dao.insertPayment(payment)
        val transactionId = UUID.randomUUID()

        // when
        payments.markAdded(payment.id, transactionId)

        // then
        payments.origin(transactionId) shouldBe payment.sourcePackage
    }

    @Test
    fun `undo removes the expense and puts the payment back`() = runTest {
        // given
        val payment = payment()
        dao.insertPayment(payment)
        payments.add(payment.id)
        val transactionId = dao.findPayment(payment.id)?.transactionId!!

        // when
        payments.undo(payment.id)

        // then
        coVerify { transactionRepository.deleteById(TransactionId(transactionId)) }
        dao.findPayment(payment.id).shouldBeInstanceOf<DetectedPaymentEntity>().status shouldBe
            DetectedPaymentStatus.NEW
        payments.origin(transactionId) shouldBe null
    }

    @Test
    fun `a charge from the bank's two apps is one, and two from the same app are two`() = runTest {
        // when
        val first = payments.receive(charge(SupportedBankApps.NBG))
        val other = payments.receive(charge(SupportedBankApps.NEXT, now.plusSeconds(120)))
        val second = payments.receive(charge(SupportedBankApps.NBG, now.plusSeconds(240)))

        // then
        payments.draft(first!!).title shouldBe "Account charge"
        other.shouldBeNull()
        second?.status shouldBe DetectedPaymentStatus.NEW
    }

    @Test
    fun `a charge for a card payment of the bank's other app is the same payment`() = runTest {
        // given
        val paid = payments.receive(payment(sourcePackage = SupportedBankApps.NEXT))!!

        // when: both apps announce the charge
        val charges = listOf(charge(SupportedBankApps.NEXT, now.plusSeconds(60)), charge(SupportedBankApps.NBG))
        charges.forEach { payments.receive(it).shouldBeNull() }

        // then
        charges.forEach { dao.findPayment(it.id)?.matchedPaymentId shouldBe paid.id }
    }

    @Test
    fun `a card payment stands for the charges that came just before it`() = runTest {
        // given
        val charges = listOf(charge(SupportedBankApps.NEXT), charge(SupportedBankApps.NBG))
        charges.forEach { payments.receive(it) }

        // when
        val paid = payments.receive(payment(sourcePackage = SupportedBankApps.NEXT, postedAt = now.plusSeconds(5)))

        // then
        paid?.status shouldBe DetectedPaymentStatus.NEW
        charges.forEach { dao.findPayment(it.id)?.matchedPaymentId shouldBe paid?.id }
    }

    @Test
    fun `a charge isn't the same as another bank's payment`() = runTest {
        payments.receive(payment())

        payments.receive(charge(SupportedBankApps.NBG, now.plusSeconds(5)))?.status shouldBe DetectedPaymentStatus.NEW
    }
}
