package com.spgrvl.kissos.data.backup

import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.spgrvl.kissos.base.TestDispatchersProvider
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.di.KotlinxSerializationModule
import com.spgrvl.kissos.data.DataObserver
import com.spgrvl.kissos.data.db.dao.fake.FakeAccountDao
import com.spgrvl.kissos.data.db.dao.fake.FakeBankNotificationDao
import com.spgrvl.kissos.data.db.dao.fake.FakeBudgetDao
import com.spgrvl.kissos.data.db.dao.fake.FakeCategoryDao
import com.spgrvl.kissos.data.db.dao.fake.FakeLoanDao
import com.spgrvl.kissos.data.db.dao.fake.FakeLoanRecordDao
import com.spgrvl.kissos.data.db.dao.fake.FakeMerchantDao
import com.spgrvl.kissos.data.db.dao.fake.FakePlannedPaymentDao
import com.spgrvl.kissos.data.db.dao.fake.FakeReceiptDao
import com.spgrvl.kissos.data.db.dao.fake.FakeSettingsDao
import com.spgrvl.kissos.data.db.dao.fake.FakeTagAssociationDao
import com.spgrvl.kissos.data.db.dao.fake.FakeTagDao
import com.spgrvl.kissos.data.db.dao.fake.FakeTransactionDao
import com.spgrvl.kissos.data.db.dao.read.ExchangeRatesDao
import com.spgrvl.kissos.data.db.dao.write.WriteExchangeRatesDao
import com.spgrvl.kissos.data.db.entity.AccountEntity
import com.spgrvl.kissos.data.db.entity.CategoryHintMemoryEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentEntity
import com.spgrvl.kissos.data.db.entity.DetectedPaymentKind
import com.spgrvl.kissos.data.db.entity.DetectedPaymentStatus
import com.spgrvl.kissos.data.db.entity.ExchangeRateEntity
import com.spgrvl.kissos.data.db.entity.MerchantEntity
import com.spgrvl.kissos.data.db.entity.PayeeMemoryEntity
import com.spgrvl.kissos.data.db.entity.ReceiptEntity
import com.spgrvl.kissos.data.model.ReceiptStatus
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CurrencyRepository
import com.spgrvl.kissos.data.repository.fake.fakeRepositoryMemoFactory
import com.spgrvl.kissos.data.repository.mapper.AccountMapper
import com.spgrvl.kissos.data.testResource
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.collections.immutable.persistentListOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant
import java.util.UUID

class BackupDataUseCaseTest {
    private fun newBackupDataUseCase(
        accountDao: FakeAccountDao = FakeAccountDao(),
        categoryDao: FakeCategoryDao = FakeCategoryDao(),
        transactionDao: FakeTransactionDao = FakeTransactionDao(),
        plannedPaymentDao: FakePlannedPaymentDao = FakePlannedPaymentDao(),
        budgetDao: FakeBudgetDao = FakeBudgetDao(),
        settingsDao: FakeSettingsDao = FakeSettingsDao(),
        loanDao: FakeLoanDao = FakeLoanDao(),
        loanRecordDao: FakeLoanRecordDao = FakeLoanRecordDao(),
        tagDao: FakeTagDao = FakeTagDao(),
        tagAssociationDao: FakeTagAssociationDao = FakeTagAssociationDao(),
        receiptDao: FakeReceiptDao = FakeReceiptDao(),
        merchantDao: FakeMerchantDao = FakeMerchantDao(),
        bankNotificationDao: FakeBankNotificationDao = FakeBankNotificationDao(),
        exchangeRatesDao: FakeExchangeRatesDao = FakeExchangeRatesDao(),
        dataStore: DataStore<Preferences> = InMemoryDataStore(),
        sharedPrefs: SharedPrefs = mockk(relaxed = true),
        context: Context = mockk(relaxed = true),
    ): BackupDataUseCase {
        val accountMapper = AccountMapper(
            CurrencyRepository(
                settingsDao = settingsDao,
                dispatchersProvider = TestDispatchersProvider,
            )
        )
        return BackupDataUseCase(
            accountDao = accountDao,
            accountMapper = accountMapper,
            accountRepository = AccountRepository(
                accountDao = accountDao,
                writeAccountDao = accountDao,
                mapper = accountMapper,
                dispatchersProvider = TestDispatchersProvider,
                memoFactory = fakeRepositoryMemoFactory(),
            ),
            budgetDao = budgetDao,
            categoryDao = categoryDao,
            loanRecordDao = loanRecordDao,
            loanDao = loanDao,
            plannedPaymentRuleDao = plannedPaymentDao,
            transactionDao = transactionDao,
            transactionWriter = transactionDao,
            settingsDao = settingsDao,
            categoryWriter = categoryDao,
            settingsWriter = settingsDao,
            budgetWriter = budgetDao,
            loanWriter = loanDao,
            loanRecordWriter = loanRecordDao,
            plannedPaymentRuleWriter = plannedPaymentDao,

            context = context,
            sharedPrefs = sharedPrefs,
            json = KotlinxSerializationModule.provideJson(),
            dispatchersProvider = TestDispatchersProvider,
            fileSystem = mockk(relaxed = true),
            dataObserver = DataObserver(),
            tagsReader = tagDao,
            tagsWriter = tagDao,
            tagAssociationReader = tagAssociationDao,
            tagAssociationWriter = tagAssociationDao,
            receiptReader = receiptDao,
            receiptWriter = receiptDao,
            merchantReader = merchantDao,
            merchantWriter = merchantDao,
            bankNotificationDao = bankNotificationDao,
            exchangeRatesDao = exchangeRatesDao,
            exchangeRatesWriter = exchangeRatesDao,
            dataStore = dataStore,
        )
    }

    private suspend fun backupTestCase(backupVersion: String) {
        // given
        val originalBackupUseCase = newBackupDataUseCase()
        val backupJsonData = testResource("backups/$backupVersion.json")
            .readText(Charsets.UTF_16)

        // when
        val importedDataRes = originalBackupUseCase.importJson(backupJsonData, onProgress = {})

        // then
        importedDataRes.accountsImported shouldBeGreaterThan 0
        importedDataRes.transactionsImported shouldBeGreaterThan 0
        importedDataRes.categoriesImported shouldBeGreaterThan 0
        importedDataRes.failedRows.size shouldBe 0

        // Also - exporting and re-importing the data should work
        // given
        val exportedJson = originalBackupUseCase.generateJsonBackup()

        // when
        val freshBackupUseCase = newBackupDataUseCase()
        val reImportedDataRes = freshBackupUseCase.importJson(exportedJson, onProgress = {})
        // then
        reImportedDataRes shouldBe importedDataRes

        // Finally, exporting again should yield the same result
        freshBackupUseCase.generateJsonBackup() shouldBe exportedJson
    }

    @Test
    fun `backup compatibility with 450 (150)`() = runTest {
        backupTestCase("450-150")
    }

    @Test
    fun `starting amounts are looked for only in a backup from before they were marked`() = runTest {
        // given
        val old = FakeTransactionDao()
        val useCase = newBackupDataUseCase(transactionDao = old)

        // when
        useCase.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        val new = FakeTransactionDao()
        newBackupDataUseCase(transactionDao = new).importJson(useCase.generateJsonBackup())

        // then
        old.startingAmountsLookedFor shouldBe true
        new.startingAmountsLookedFor shouldBe false
    }

    @Test
    fun `settings, feature switches and hand-set exchange rates survive a backup`() = runTest {
        // given
        val dataStore = InMemoryDataStore()
        dataStore.edit {
            it[booleanPreferencesKey("feature_compact_accounts_mode")] = true
            it[booleanPreferencesKey("bank_notifications_enabled")] = true
        }
        val prefs = mockk<SharedPrefs>(relaxed = true)
        every { prefs.has(SharedPrefs.START_DATE_OF_MONTH) } returns true
        every { prefs.getInt(SharedPrefs.START_DATE_OF_MONTH, any()) } returns 25
        every { prefs.getString(SharedPrefs.APP_COLOR, any()) } returns "blue"
        every { prefs.has(SharedPrefs.PHONE_COLORS) } returns true
        every { prefs.getBoolean(SharedPrefs.PHONE_COLORS, any()) } returns true
        val rates = FakeExchangeRatesDao()
        val manual = ExchangeRateEntity("EUR", "USD", rate = 1.1, manualOverride = true)
        rates.saveMany(listOf(manual, ExchangeRateEntity("EUR", "GBP", rate = 0.85)))
        val backup = newBackupDataUseCase(exchangeRatesDao = rates, dataStore = dataStore, sharedPrefs = prefs)
            .generateJsonBackup()

        // when
        val freshDataStore = InMemoryDataStore()
        val freshPrefs = mockk<SharedPrefs>(relaxed = true)
        val freshRates = FakeExchangeRatesDao()
        newBackupDataUseCase(exchangeRatesDao = freshRates, dataStore = freshDataStore, sharedPrefs = freshPrefs)
            .importJson(backup)

        // then: the downloaded rate and bank notifications' on/off stay on the old phone
        freshRates.findAllManuallyOverridden() shouldBe listOf(manual)
        freshRates.rates.size shouldBe 1
        val restored = freshDataStore.data.first()
        restored[booleanPreferencesKey("feature_compact_accounts_mode")] shouldBe true
        restored[booleanPreferencesKey("bank_notifications_enabled")] shouldBe null
        verify { freshPrefs.putInt(SharedPrefs.START_DATE_OF_MONTH, 25) }
        verify { freshPrefs.putString(SharedPrefs.APP_COLOR, "blue") }
        verify { freshPrefs.putBoolean(SharedPrefs.PHONE_COLORS, true) }
        verify(exactly = 0) { freshPrefs.putInt(SharedPrefs.CATEGORY_SORT_ORDER, any()) }
    }

    @Test
    fun `picked bank apps survive a backup, only if installed and not picked already`() = runTest {
        // given: Revolut and an app missing on the new phone, both with an account
        val apps = stringPreferencesKey("bank_notifications_apps")
        val account = "11111111-1111-1111-1111-111111111111"
        val oldPhone = InMemoryDataStore()
        oldPhone.edit {
            it[apps] = "[" +
                "{\"packageName\":\"com.revolut.revolut\",\"accountId\":\"$account\",\"autoAdd\":true,\"addedAt\":5}," +
                "{\"packageName\":\"com.example.missing\",\"accountId\":\"$account\",\"addedAt\":5}," +
                "{\"packageName\":\"email:card\",\"addedAt\":5,\"emailApp\":\"com.example.mail\"}," +
                "{\"packageName\":\"email:other\",\"addedAt\":5,\"emailApp\":\"com.example.missing\"}]"
            it[booleanPreferencesKey("bank_notifications_enabled")] = true
        }
        val backup = newBackupDataUseCase(dataStore = oldPhone).generateJsonBackup()

        // and a new phone where Eurobank is already picked and the other app isn't installed
        val newPhone = InMemoryDataStore()
        newPhone.edit { it[apps] = "[{\"packageName\":\"com.EurobankEFG\",\"addedAt\":7}]" }
        val packageManager = mockk<PackageManager>(relaxed = true)
        every { packageManager.getApplicationInfo("com.example.missing", 0) } throws
            mockk<PackageManager.NameNotFoundException>()
        // A card read from emails isn't an app itself, only its email app is
        listOf("email:card", "email:other").forEach {
            every { packageManager.getApplicationInfo(it, 0) } throws mockk<PackageManager.NameNotFoundException>()
        }
        val context = mockk<Context>(relaxed = true)
        every { context.packageManager } returns packageManager
        val before = System.currentTimeMillis()

        // when
        val result = newBackupDataUseCase(dataStore = newPhone, context = context).importJson(backup)

        // then: Revolut and the card are added, as if picked now; bank notifications stay off
        result.bankAppsRestored shouldBe 2
        val restored = KotlinxSerializationModule.provideJson()
            .parseToJsonElement(newPhone.data.first()[apps]!!).toString()
        restored shouldContain "\"packageName\":\"com.EurobankEFG\",\"addedAt\":7"
        restored shouldContain "\"packageName\":\"com.revolut.revolut\",\"accountId\":\"$account\",\"autoAdd\":true"
        restored shouldContain "\"packageName\":\"email:card\""
        restored shouldNotContain "com.example.missing"
        restored shouldNotContain "\"addedAt\":5"
        val addedAt = Regex(""""addedAt":(\d+)""").findAll(restored).map { it.groupValues[1].toLong() }
        addedAt.max() shouldBeGreaterThanOrEqual before
        newPhone.data.first()[booleanPreferencesKey("bank_notifications_enabled")] shouldBe null
    }

    @Test
    fun `an account joins the one with the same name only in the same currency`() = runTest {
        // given
        val oldPhone = FakeAccountDao()
        oldPhone.saveMany(
            listOf(
                AccountEntity(name = "Cash", currency = "EUR", color = 1),
                AccountEntity(name = "Card", currency = "EUR", color = 1),
            )
        )
        val backup = newBackupDataUseCase(accountDao = oldPhone).generateJsonBackup()
        val newPhone = FakeAccountDao()
        val cash = AccountEntity(name = "Cash", currency = "GBP", color = 1)
        val card = AccountEntity(name = "Card", currency = "EUR", color = 1)
        newPhone.saveMany(listOf(cash, card))

        // when
        newBackupDataUseCase(accountDao = newPhone).importJson(backup)

        // then
        val restored = newPhone.findAll()
        restored.map { it.name to it.currency }.toSet() shouldBe
            setOf("Cash" to "GBP", "Cash" to "EUR", "Card" to "EUR")
        restored.size shouldBe 3
        restored.single { it.name == "Card" }.id shouldBe card.id
        restored.single { it.currency == "GBP" }.id shouldBe cash.id
    }

    @Test
    fun `a backup without transactions that brings accounts is a success, an empty one isn't`() {
        ImportResult(0, 0, 1, 10, persistentListOf()).succeeded shouldBe true
        ImportResult(0, 0, 0, 0, persistentListOf()).succeeded shouldBe false
        ImportResult(10, 3, 1, 1, persistentListOf()).succeeded shouldBe false
        ImportResult(10, 9, 0, 0, persistentListOf()).succeeded shouldBe true
    }

    @Test
    fun `receipts and merchants survive a backup round trip`() = runTest {
        // given
        val transactionDao = FakeTransactionDao()
        val receiptDao = FakeReceiptDao()
        val merchantDao = FakeMerchantDao()
        val useCase = newBackupDataUseCase(
            transactionDao = transactionDao,
            receiptDao = receiptDao,
            merchantDao = merchantDao,
        )
        useCase.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        val transactionId = transactionDao.findAll().first().id
        val receipt = ReceiptEntity(
            transactionId = transactionId,
            sig = "DZZ9900000100000595A1A1A1A1A1A1A1A1A1A1A1A1A1A1A1261022185912.00",
            registerId = "DZZ99000001",
            receiptNumber = 595,
            total = 12.0,
            issuedAt = Instant.parse("2026-10-22T15:59:00Z"),
            merchantAfm = "999000101",
            merchantName = "ΔΟΚΙΜΗ ΚΟΥΡΕΙΟ",
            netE = 12.0,
            vatE = 0.0,
            status = ReceiptStatus.FOUND,
            scannedAt = Instant.parse("2026-10-22T16:00:00Z"),
        )
        val merchant = MerchantEntity(
            afm = "999000101",
            displayName = "Barber",
            defaultCategoryId = null,
            defaultAccountId = null,
            updatedAt = Instant.parse("2026-10-22T16:00:00Z"),
        )
        receiptDao.save(receipt)
        merchantDao.save(merchant)

        // when
        val exportedJson = useCase.generateJsonBackup()
        val freshReceiptDao = FakeReceiptDao()
        val freshMerchantDao = FakeMerchantDao()
        newBackupDataUseCase(receiptDao = freshReceiptDao, merchantDao = freshMerchantDao)
            .importJson(exportedJson)

        // then
        freshReceiptDao.findAll() shouldBe listOf(receipt)
        freshMerchantDao.findAll() shouldBe listOf(merchant)
    }

    @Test
    fun `what was learned from bank notifications survives a backup, the payments don't`() = runTest {
        // given
        val bankNotificationDao = FakeBankNotificationDao()
        val useCase = newBackupDataUseCase(bankNotificationDao = bankNotificationDao)
        useCase.importJson(testResource("backups/450-150.json").readText(Charsets.UTF_16))
        val learnedAt = Instant.parse("2026-11-21T10:00:00Z")
        val payee = PayeeMemoryEntity(
            payee = "powerco",
            title = "Electricity",
            categoryId = null,
            updatedAt = learnedAt,
        )
        val hint = CategoryHintMemoryEntity(
            sourcePackage = "com.revolut.revolut",
            hint = "❤️",
            categoryId = UUID.randomUUID(),
            updatedAt = learnedAt,
        )
        bankNotificationDao.savePayee(payee)
        bankNotificationDao.saveCategoryHint(hint)
        bankNotificationDao.insertPayment(
            DetectedPaymentEntity(
                id = UUID.randomUUID(),
                dedupKey = "gr.payzy|0|1|46.65",
                sourcePackage = "gr.payzy",
                postedAt = learnedAt,
                amount = 46.65,
                currency = "EUR",
                direction = "OUT",
                payee = "PowerCo",
                categoryHint = null,
                status = DetectedPaymentStatus.NEW,
                transactionId = null,
                createdAt = learnedAt,
                kind = DetectedPaymentKind.PAYMENT,
                matchedPaymentId = null,
            )
        )

        // when
        val exportedJson = useCase.generateJsonBackup()
        val fresh = FakeBankNotificationDao()
        newBackupDataUseCase(bankNotificationDao = fresh).importJson(exportedJson)

        // then
        fresh.findAllPayees() shouldBe listOf(payee)
        fresh.findAllCategoryHints() shouldBe listOf(hint)
        fresh.observePayments(DetectedPaymentStatus.NEW).first() shouldBe emptyList()
        exportedJson shouldNotContain "46.65"
    }
}

private class InMemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        transform(state.value).also { state.value = it }
}

class FakeExchangeRatesDao : ExchangeRatesDao, WriteExchangeRatesDao {
    val rates = mutableMapOf<Pair<String, String>, ExchangeRateEntity>()
    private val flow = MutableStateFlow<List<ExchangeRateEntity>>(emptyList())

    override fun findAll(): Flow<List<ExchangeRateEntity>> = flow

    override suspend fun findAllManuallyOverridden(): List<ExchangeRateEntity> =
        rates.values.filter { it.manualOverride }

    override suspend fun findByBaseCurrencyAndCurrency(baseCurrency: String, currency: String): ExchangeRateEntity? =
        rates[baseCurrency to currency]

    override suspend fun save(value: ExchangeRateEntity): Unit = saveMany(listOf(value))

    override suspend fun saveMany(value: List<ExchangeRateEntity>) {
        value.forEach { rates[it.baseCurrency to it.currency] = it }
        flow.value = rates.values.toList()
    }

    override suspend fun deleteByBaseCurrencyAndCurrency(baseCurrency: String, currency: String) {
        rates.remove(baseCurrency to currency)
        flow.value = rates.values.toList()
    }

    override suspend fun deleteAll() {
        rates.clear()
        flow.value = emptyList()
    }
}
