package com.spgrvl.kissos.legacy

import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.Theme
import com.spgrvl.kissos.data.db.dao.write.WriteSettingsDao
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.legacy.datamodel.Settings
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

class LogoutLogicTest {
    private val sharedPrefs = mockk<SharedPrefs>(relaxed = true)
    private val accounts = mockk<AccountRepository>(relaxed = true)
    private val settings = mockk<WriteSettingsDao>(relaxed = true)

    private val logic = LogoutLogic(
        sharedPrefs = sharedPrefs,
        navigation = mockk(relaxed = true),
        dataObserver = mockk(relaxed = true),
        dataStore = mockk(relaxed = true),
        accountRepository = accounts,
        transactionRepository = mockk(relaxed = true),
        categoryRepository = mockk(relaxed = true),
        tagRepository = mockk(relaxed = true),
        userDao = mockk(relaxed = true),
        writeSettingsDao = settings,
        writePlannedPaymentRuleDao = mockk(relaxed = true),
        writeBudgetDao = mockk(relaxed = true),
        writeLoanDao = mockk(relaxed = true),
        writeLoanRecordDao = mockk(relaxed = true),
        exchangeRatesRepository = mockk(relaxed = true),
        writeReceiptDao = mockk(relaxed = true),
        writeMerchantDao = mockk(relaxed = true),
        bankNotificationDao = mockk(relaxed = true),
        kissosContext = mockk(relaxed = true),
    )

    @Before
    fun setup() {
        // The real ones ask Android for the phone's currency
        mockkObject(Settings.Companion)
        every { Settings.initial() } returns Settings(
            theme = Theme.AUTO,
            baseCurrency = "EUR",
            bufferAmount = BigDecimal.ZERO,
            name = "",
        )
    }

    @After
    fun tearDown() {
        unmockkObject(Settings.Companion)
    }

    @Test
    fun `deleting everything never leaves the app without settings`() = runTest {
        logic.logout()

        coVerify(exactly = 1) { settings.replaceAll(match { it.single().name.isEmpty() }) }
        coVerify(exactly = 0) { settings.deleteAll() }
    }

    @Test
    fun `the setup is due before anything is deleted`() = runTest {
        logic.logout()

        coVerifyOrder {
            sharedPrefs.removeAll()
            accounts.deleteAll()
        }
    }
}
