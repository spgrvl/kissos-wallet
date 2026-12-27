package com.spgrvl.kissos.banknotifications

import com.spgrvl.kissos.banknotifications.parse.NotificationText
import com.spgrvl.kissos.base.time.TimeProvider
import com.spgrvl.kissos.data.db.dao.fake.FakeBankNotificationDao
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.model.Account
import com.spgrvl.kissos.data.model.AccountId
import com.spgrvl.kissos.data.model.Expense
import com.spgrvl.kissos.data.model.Transaction
import com.spgrvl.kissos.data.model.primitive.AssetCode
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.domain.banknotification.BankApp
import com.spgrvl.kissos.domain.banknotification.BankNotificationPrefs
import com.spgrvl.kissos.domain.banknotification.DetectedPayments
import com.spgrvl.kissos.domain.banknotification.EmailApps
import com.spgrvl.kissos.domain.banknotification.EmailCards
import com.spgrvl.kissos.domain.banknotification.PaymentDraft
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

class BankNotificationProcessorTest {
    private val now = Instant.parse("2026-12-20T12:00:00Z")

    @Test
    fun `two apps that add by themselves, announcing the same purchase at once, add it once`() = runBlocking<Unit> {
        for (shop in listOf("Test Shop", "CRV*TEST SHO")) {
            repeat(50) {
                val app = App(autoAdd = true)
                listOf(
                    launch(Dispatchers.Default) { app.curve() },
                    launch(Dispatchers.Default) { app.magenta(shop) },
                ).joinAll()
                app.saved.size shouldBe 1
            }
        }
    }

    @Test
    fun `Curve and the card it charged ask once, with the card's account`() = runBlocking<Unit> {
        // given: Curve has no account in Kissos
        val app = App(autoAdd = false, curveAccount = false)

        // when
        app.curve()
        app.magenta("CRV*TEST SHO", secondsLater = 3)

        // then
        app.dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 1
        app.asked.last().title shouldBe "test shop"
        app.asked.last().canAddDirectly shouldBe true
    }

    @Test
    fun `other payments of the same amount are asked about, not dropped`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false)

        // when
        app.curve()
        app.magenta("Test Shop", secondsLater = 3)

        // then
        app.dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 2
        app.asked.first().canAddDirectly shouldBe true
        app.asked.last().canAddDirectly shouldBe false
        app.asked.last().canAddAsNew shouldBe true
    }

    @Test
    fun `an email that isn't a payment is never kept, unlike a bank app's notification`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false, keepUnrecognised = true)

        // when
        app.upHellas("Your new password")
        app.magentaText("Your new password")

        // then
        app.dao.observeUnparsed().first().map { it.sourcePackage } shouldBe listOf(MAGENTA)
    }

    @Test
    fun `a payment by email goes to the card's account`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false)

        // when
        app.upHellas("Hi MARIA, you have made a payment of 9.50€ with your Up Card at TEST CAFE (business).")

        // then
        app.asked.single().title shouldBe "TEST CAFE"
        app.asked.single().payment.sourcePackage shouldBe EmailCards.UP_HELLAS
        app.asked.single().canAddDirectly shouldBe true
    }

    private inner class App(autoAdd: Boolean, curveAccount: Boolean = true, keepUnrecognised: Boolean = false) {
        val saved = CopyOnWriteArrayList<Expense>()
        val asked = CopyOnWriteArrayList<PaymentDraft>()
        val dao = FakeBankNotificationDao()
        private val account = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Bank"),
            asset = AssetCode.unsafe("EUR"),
            color = ColorInt(0),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )
        private val prefs = mockk<BankNotificationPrefs> {
            val id = account.id.value.toString()
            every { apps } returns flowOf(
                listOf(
                    BankApp(CURVE, id.takeIf { curveAccount }, autoAdd, 0),
                    BankApp(MAGENTA, id, autoAdd, 0),
                    BankApp(EmailCards.UP_HELLAS, id, autoAdd, 0, EmailApps.GMAIL),
                )
            )
            every { keepUnparsed } returns flowOf(keepUnrecognised)
        }
        private val accounts = mockk<AccountRepository> { coEvery { findById(any()) } returns account }

        /** Slow enough for the two to overlap. */
        private val transactions = mockk<TransactionRepository> {
            coEvery { findAllBetween(any(), any()) } coAnswers { saved.toList<Transaction>().also { delay(1) } }
            coEvery { save(any()) } coAnswers {
                delay(1)
                saved.add(firstArg<Transaction>() as Expense)
            }
        }
        private val time = mockk<TimeProvider> { every { utcNow() } returns now }
        private val payments = DetectedPayments(dao, prefs, accounts, transactions, time)
        private val notifier = mockk<DetectedPaymentNotifier>(relaxed = true) {
            every { showDetected(any()) } answers { asked += firstArg<PaymentDraft>() }
        }
        private val processor = BankNotificationProcessor(
            dao = dao,
            prefs = prefs,
            payments = payments,
            notifier = notifier,
            refresher = WaitingPaymentRefresher(dao, payments, notifier),
            timeProvider = time,
        )

        suspend fun curve(): Unit = processor.process(
            CURVE,
            "curve",
            now,
            NotificationText("Curve", "12.50€ - test shop     testville     grc", null),
        )

        suspend fun magenta(shop: String, secondsLater: Long = 0): Unit =
            magentaText("Πλήρωσες 12,50€ σε $shop.", secondsLater)

        suspend fun magentaText(text: String, secondsLater: Long = 0): Unit = processor.process(
            MAGENTA,
            "magenta",
            now.plusSeconds(secondsLater),
            NotificationText("Magenta Pay", text, null),
        )

        suspend fun upHellas(text: String): Unit = processor.process(
            EmailCards.UP_HELLAS,
            "gmail",
            now,
            NotificationText("Up Hellas", text, null),
        )
    }

    private companion object {
        const val CURVE = "com.imaginecurve.curve.prd"
        const val MAGENTA = "gr.payzy"
    }
}
