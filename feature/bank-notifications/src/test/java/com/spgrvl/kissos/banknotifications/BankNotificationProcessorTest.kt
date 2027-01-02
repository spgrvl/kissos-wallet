package com.spgrvl.kissos.banknotifications

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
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
import com.spgrvl.kissos.domain.banknotification.SupportedBankApps
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    fun `a one-time code is never kept`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false, keepUnrecognised = true)

        // when
        app.magentaText("Ο κωδικός για την αγορά €20,00 είναι 481920")
        app.magentaText("Κίνηση ποσού €41,20 στην κάρτα σου")

        // then
        app.dao.observeUnparsed().first().map { it.text } shouldBe listOf("Κίνηση ποσού €41,20 στην κάρτα σου")
    }

    @Test
    fun `the same charge from the bank's two apps asks once, even if they add by themselves`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = true)

        // when
        app.nbgCharge()
        app.nextCharge(secondsLater = 60)

        // then
        app.saved.size shouldBe 0
        app.asked.single().title shouldBe "Account charge"
        app.asked.single().canAddDirectly shouldBe true
        app.dao.countPayments(DetectedPaymentStatus.NEW) shouldBe 1
    }

    @Test
    fun `interest reminds once, and isn't counted as unrecognised`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false)

        // when
        app.process(SupportedBankApps.NBG, "Μόλις πιστώθηκαν οι τόκοι σας!", "Δείτε το νέο υπόλοιπο")
        app.process(SupportedBankApps.NEXT, "Ka-ching! Μόλις μπήκαν οι τόκοι σου", "Ρίξε μια ματιά")

        // then
        verify(exactly = 1) { app.notifier.showInterest(any(), any()) }
        app.unread() shouldBe 0
    }

    @Test
    fun `an unrecognised amount is counted once, until it's cleared`() = runBlocking<Unit> {
        // given
        val app = App(autoAdd = false)

        // when
        repeat(2) { app.magentaText("Νέα συναλλαγή 12,50 EUR στο TEST SHOP") }
        app.magentaText("Καλημέρα!")
        app.process("com.example.bank", "Bank", "Νέα συναλλαγή 12,50 EUR")

        // then: and its text isn't kept
        app.unread() shouldBe 1
        app.dao.observeUnparsed().first().size shouldBe 0

        // when: cleared, and read again from the notifications still shown
        app.prefs.clearUnread(now)
        app.magentaText("Νέα συναλλαγή 12,50 EUR στο TEST SHOP")

        // then
        app.unread() shouldBe 0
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
        private val store = MutableStateFlow(emptyPreferences())
        val prefs = BankNotificationPrefs(
            object : DataStore<Preferences> {
                private val lock = Mutex()
                override val data = store
                override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                    lock.withLock { transform(store.value).also { store.value = it } }
            }
        )

        init {
            val id = account.id.value.toString()
            val picked = listOf(
                BankApp(CURVE, id.takeIf { curveAccount }, autoAdd, 0),
                BankApp(MAGENTA, id, autoAdd, 0),
                BankApp(EmailCards.UP_HELLAS, id, autoAdd, 0, EmailApps.GMAIL),
                BankApp(SupportedBankApps.NBG, id, autoAdd, 0),
                BankApp(SupportedBankApps.NEXT, id, autoAdd, 0),
            )
            runBlocking {
                prefs.updateApps { picked }
                prefs.setKeepUnparsed(keepUnrecognised)
            }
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
        private val payments = DetectedPayments(dao, prefs, accounts, transactions, time) { "Account charge" }
        val notifier = mockk<DetectedPaymentNotifier>(relaxed = true) {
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

        suspend fun nbgCharge(): Unit =
            process(SupportedBankApps.NBG, "Ο λογαριασμός σας χρεώθηκε", "Χρεωθήκατε €4,20 στο λογαριασμό *1234")

        suspend fun nextCharge(secondsLater: Long): Unit = process(
            SupportedBankApps.NEXT,
            "Μόλις χρεώθηκες €4,20!",
            "Έγινε χρέωση €4,20 στον λογαριασμό σου *1234.",
            secondsLater,
        )

        suspend fun process(source: String, title: String, text: String, secondsLater: Long = 0): Unit =
            processor.process(source, source, now.plusSeconds(secondsLater), NotificationText(title, text, null))

        suspend fun unread(): Int = prefs.unread(now).first().size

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
