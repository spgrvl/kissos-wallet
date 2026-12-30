package com.spgrvl.kissos.data.backup

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.spgrvl.kissos.base.legacy.SharedPrefs
import com.spgrvl.kissos.base.legacy.unzip
import com.spgrvl.kissos.base.legacy.zip
import com.spgrvl.kissos.base.threading.DispatchersProvider
import com.spgrvl.kissos.data.DataObserver
import com.spgrvl.kissos.data.DataWriteEvent
import com.spgrvl.kissos.data.db.dao.read.AccountDao
import com.spgrvl.kissos.data.db.dao.read.BudgetDao
import com.spgrvl.kissos.data.db.dao.read.CategoryDao
import com.spgrvl.kissos.data.db.dao.read.ExchangeRatesDao
import com.spgrvl.kissos.data.db.dao.read.LoanDao
import com.spgrvl.kissos.data.db.dao.read.LoanRecordDao
import com.spgrvl.kissos.data.db.dao.read.MerchantDao
import com.spgrvl.kissos.data.db.dao.read.PlannedPaymentRuleDao
import com.spgrvl.kissos.data.db.dao.read.ReceiptDao
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.db.dao.read.TagAssociationDao
import com.spgrvl.kissos.data.db.dao.read.TagDao
import com.spgrvl.kissos.data.db.dao.read.TransactionDao
import com.spgrvl.kissos.data.db.dao.write.BankNotificationDao
import com.spgrvl.kissos.data.db.dao.write.WriteBudgetDao
import com.spgrvl.kissos.data.db.dao.write.WriteCategoryDao
import com.spgrvl.kissos.data.db.dao.write.WriteExchangeRatesDao
import com.spgrvl.kissos.data.db.dao.write.WriteLoanDao
import com.spgrvl.kissos.data.db.dao.write.WriteLoanRecordDao
import com.spgrvl.kissos.data.db.dao.write.WriteMerchantDao
import com.spgrvl.kissos.data.db.dao.write.WritePlannedPaymentRuleDao
import com.spgrvl.kissos.data.db.dao.write.WriteReceiptDao
import com.spgrvl.kissos.data.db.dao.write.WriteSettingsDao
import com.spgrvl.kissos.data.db.dao.write.WriteTagAssociationDao
import com.spgrvl.kissos.data.db.dao.write.WriteTagDao
import com.spgrvl.kissos.data.db.dao.write.WriteTransactionDao
import com.spgrvl.kissos.data.db.entity.IsStartingAmount
import com.spgrvl.kissos.data.file.FileSystem
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.mapper.AccountMapper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

// TODO: Legacy code, needs improvements
class BackupDataUseCase @Inject constructor(
    private val accountDao: AccountDao,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val loanRecordDao: LoanRecordDao,
    private val loanDao: LoanDao,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val settingsDao: SettingsDao,
    private val transactionDao: TransactionDao,
    private val transactionWriter: WriteTransactionDao,
    private val sharedPrefs: SharedPrefs,
    private val accountRepository: AccountRepository,
    private val accountMapper: AccountMapper,
    private val categoryWriter: WriteCategoryDao,
    private val settingsWriter: WriteSettingsDao,
    private val budgetWriter: WriteBudgetDao,
    private val loanWriter: WriteLoanDao,
    private val loanRecordWriter: WriteLoanRecordDao,
    private val plannedPaymentRuleWriter: WritePlannedPaymentRuleDao,
    @ApplicationContext
    private val context: Context,
    private val json: Json,
    private val dispatchersProvider: DispatchersProvider,
    private val fileSystem: FileSystem,
    private val dataObserver: DataObserver,
    private val tagsReader: TagDao,
    private val tagAssociationReader: TagAssociationDao,
    private val tagsWriter: WriteTagDao,
    private val tagAssociationWriter: WriteTagAssociationDao,
    private val receiptReader: ReceiptDao,
    private val receiptWriter: WriteReceiptDao,
    private val merchantReader: MerchantDao,
    private val merchantWriter: WriteMerchantDao,
    private val bankNotificationDao: BankNotificationDao,
    private val exchangeRatesDao: ExchangeRatesDao,
    private val exchangeRatesWriter: WriteExchangeRatesDao,
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun exportToFile(
        zipFileUri: Uri
    ) {
        val jsonString = generateJsonBackup()
        val file = createJsonDataFile(jsonString)
        zip(context = context, zipFileUri, listOf(file))
        clearCacheDir()
    }

    private fun createJsonDataFile(jsonString: String): File {
        val fileNamePrefix = "data"
        val fileNameSuffix = ".json"
        val outputDir = context.cacheDir

        val file = File.createTempFile(fileNamePrefix, fileNameSuffix, outputDir)
        FileOutputStream(file).use { it.write(jsonString.toByteArray(Charsets.UTF_16)) }

        return file
    }

    suspend fun generateJsonBackup(): String {
        return withContext(dispatchersProvider.io) {
            val accounts = async { accountDao.findAll() }
            val budgets = async { budgetDao.findAll() }
            val categories = async { categoryDao.findAll() }
            val loanRecords = async { loanRecordDao.findAll() }
            val loans = async { loanDao.findAll() }
            val plannedPaymentRules =
                async { plannedPaymentRuleDao.findAll() }
            val settings = async { settingsDao.findAll() }
            val transactions = async { transactionDao.findAll() }
            val sharedPrefs = async { getSharedPrefsData() }
            val tags = async { tagsReader.findAll() }
            val tagAssociations = async { tagAssociationReader.findAll() }
            val receipts = async { receiptReader.findAll() }
            val merchants = async { merchantReader.findAll() }
            val payeeMemory = async { bankNotificationDao.findAllPayees() }
            val categoryHintMemory = async { bankNotificationDao.findAllCategoryHints() }
            val transactionOrigins = async { bankNotificationDao.findAllOrigins() }
            // Only the rates the user set; the others are downloaded again
            val exchangeRates = async { exchangeRatesDao.findAllManuallyOverridden() }

            val completeData = KissosWalletCompleteData(
                accounts = accounts.await(),
                budgets = budgets.await(),
                categories = categories.await(),
                loanRecords = loanRecords.await(),
                loans = loans.await(),
                plannedPaymentRules = plannedPaymentRules.await(),
                settings = settings.await(),
                transactions = transactions.await(),
                sharedPrefs = sharedPrefs.await(),
                tags = tags.await(),
                tagAssociations = tagAssociations.await(),
                receipts = receipts.await(),
                merchants = merchants.await(),
                payeeMemory = payeeMemory.await(),
                categoryHintMemory = categoryHintMemory.await(),
                transactionOrigins = transactionOrigins.await(),
                exchangeRates = exchangeRates.await(),
            )

            json.encodeToString(completeData)
        }
    }

    private suspend fun getSharedPrefsData(): HashMap<String, String> {
        val hashmap = HashMap<String, String>()
        hashmap[SharedPrefs.SHOW_NOTIFICATIONS] =
            sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true).toString()

        hashmap[SharedPrefs.APP_LOCK_ENABLED] =
            sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false).toString()

        hashmap[SharedPrefs.HIDE_CURRENT_BALANCE] =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false).toString()

        hashmap[SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED] =
            sharedPrefs.getBoolean(SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED, false).toString()

        hashmap[SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE] =
            sharedPrefs.getBoolean(SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE, false).toString()

        // Added later, so only written when set and only restored when present
        for (key in listOf(SharedPrefs.START_DATE_OF_MONTH, SharedPrefs.CATEGORY_SORT_ORDER)) {
            if (sharedPrefs.has(key)) hashmap[key] = sharedPrefs.getInt(key, 0).toString()
        }
        for (key in listOf(SharedPrefs.HIDE_INCOME, SharedPrefs.SHOW_BALANCE_ON_HOME, SharedPrefs.PHONE_COLORS)) {
            if (sharedPrefs.has(key)) hashmap[key] = sharedPrefs.getBoolean(key, false).toString()
        }
        sharedPrefs.getString(SharedPrefs.APP_COLOR, null)?.let { hashmap[SharedPrefs.APP_COLOR] = it }

        // The switches in Settings → Features, stored as "feature_<key>"
        val stored = dataStore.data.first()
        stored.asMap().forEach { (key, value) ->
            if (key.name.startsWith(FEATURE_PREFIX) && value is Boolean) hashmap[key.name] = value.toString()
        }
        // The bank apps whose notifications Kissos reads, with their accounts. Bank notifications themselves
        // stay off after a restore: they need notification access on the new phone.
        stored[BANK_APPS]?.let { hashmap[BANK_APPS.name] = it }

        return hashmap
    }

    suspend fun importBackupFile(
        backupFileUri: Uri,
        onProgress: suspend (progressPercent: Double) -> Unit
    ): ImportResult = withContext(dispatchersProvider.io) {
        return@withContext try {
            val jsonString = try {
                extractAndReadBackupZip(backupFileUri, onProgress)
            } catch (e: Exception) {
                fileSystem.read(backupFileUri, Charsets.UTF_16).getOrNull()
            } ?: ""

            importJson(jsonString, onProgress, clearCacheDir = true)
        } catch (e: Exception) {
            Timber.e("Import error: $e")
            ImportResult(
                rowsFound = 0,
                transactionsImported = 0,
                accountsImported = 0,
                categoriesImported = 0,
                failedRows = persistentListOf()
            )
        } finally {
            dataObserver.post(DataWriteEvent.AllDataChange)
        }
    }

    private suspend fun extractAndReadBackupZip(
        backupFileUri: Uri,
        onProgress: suspend (progressPercent: Double) -> Unit
    ): String? {
        val folderName = "backup" + System.currentTimeMillis()
        val cacheFolderPath = File(context.cacheDir, folderName)

        unzip(context, backupFileUri, cacheFolderPath)

        val filesArray = cacheFolderPath.listFiles()

        onProgress(0.05)

        if (filesArray == null || filesArray.isEmpty()) {
            error("Couldn't unzip")
        }

        val filesList = filesArray.toList().filter {
            hasJsonExtension(it)
        }

        onProgress(0.1)

        if (filesList.size != 1) {
            error("Didn't unzip exactly one file.")
        }

        return fileSystem.read(filesList[0].toUri(), Charsets.UTF_16).getOrNull()
    }

    suspend fun importJson(
        jsonString: String,
        onProgress: suspend (Double) -> Unit = {},
        clearCacheDir: Boolean = false,
    ): ImportResult {
        val modifiedJsonString = accommodateExistingAccountsAndCategories(jsonString)
        val kissosWalletCompleteData = modifiedJsonString?.let {
            json.decodeFromString<KissosWalletCompleteData>(it)
        } ?: error("Failed to parse backup JSON.")

        onProgress(0.4)
        val bankAppsRestored = insertDataToDb(completeData = kissosWalletCompleteData, onProgress = onProgress)
        // A backup from before they were marked
        if ("\"$IsStartingAmount\"" !in modifiedJsonString) transactionWriter.markStartingAmounts()
        onProgress(1.0)

        if (clearCacheDir) {
            clearCacheDir()
        }

        return ImportResult(
            rowsFound = kissosWalletCompleteData.transactions.size,
            transactionsImported = kissosWalletCompleteData.transactions.size,
            accountsImported = kissosWalletCompleteData.accounts.size,
            categoriesImported = kissosWalletCompleteData.categories.size,
            failedRows = persistentListOf(),
            bankAppsRestored = bankAppsRestored,
        )
    }

    private suspend fun accommodateExistingAccountsAndCategories(jsonString: String?): String? {
        if (jsonString == null) return null

        val kissosWalletCompleteData = json.decodeFromString<KissosWalletCompleteData>(jsonString)
        val replacementPairs = getReplacementPairs(kissosWalletCompleteData)

        var modifiedString = jsonString
        replacementPairs.forEach {
            modifiedString = modifiedString!!.replace(it.first.toString(), it.second.toString())
        }

        return modifiedString
    }

    /** @return how many bank apps were restored */
    private suspend fun insertDataToDb(
        completeData: KissosWalletCompleteData,
        onProgress: suspend (progressPercent: Double) -> Unit = {}
    ): Int {
        return withContext(dispatchersProvider.io) {
            transactionWriter.saveMany(completeData.transactions)
            onProgress(0.6)

            val accounts = async {
                val domainAccounts = with(accountMapper) {
                    completeData.accounts.mapNotNull { entity ->
                        entity.toDomain().getOrNull()
                    }
                }
                accountRepository.saveMany(domainAccounts)
            }
            val budgets = async { budgetWriter.saveMany(completeData.budgets) }
            val categories =
                async { categoryWriter.saveMany(completeData.categories) }
            accounts.await()
            budgets.await()
            categories.await()

            onProgress(0.7)

            val loans = async { loanWriter.saveMany(completeData.loans) }
            val loanRecords =
                async { loanRecordWriter.saveMany(completeData.loanRecords) }

            loans.await()
            loanRecords.await()

            onProgress(0.8)

            val tags = async { tagsWriter.save(completeData.tags) }
            val tagAssociations = async { tagAssociationWriter.save(completeData.tagAssociations) }

            val plannedPayments =
                async { plannedPaymentRuleWriter.saveMany(completeData.plannedPaymentRules) }
            val settings = async {
                if (completeData.settings.isNotEmpty()) settingsWriter.replaceAll(completeData.settings)
            }

            sharedPrefs.putBoolean(
                SharedPrefs.SHOW_NOTIFICATIONS,
                (completeData.sharedPrefs[SharedPrefs.SHOW_NOTIFICATIONS] ?: "true").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.APP_LOCK_ENABLED,
                (completeData.sharedPrefs[SharedPrefs.APP_LOCK_ENABLED] ?: "false").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.HIDE_CURRENT_BALANCE,
                (completeData.sharedPrefs[SharedPrefs.HIDE_CURRENT_BALANCE] ?: "false").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED,
                (completeData.sharedPrefs[SharedPrefs.WIDGET_AMOUNTS_WHEN_LOCKED] ?: "false").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE,
                (
                        completeData.sharedPrefs[SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE]
                            ?: "false"
                        ).toBoolean()
            )

            restoreLaterSettings(completeData.sharedPrefs)
            exchangeRatesWriter.saveMany(completeData.exchangeRates)

            plannedPayments.await()
            settings.await()
            tags.await()
            tagAssociations.await()

            // Receipts reference transactions, so they go in after them.
            receiptWriter.saveMany(completeData.receipts)
            merchantWriter.saveMany(completeData.merchants)
            bankNotificationDao.savePayees(completeData.payeeMemory)
            bankNotificationDao.saveCategoryHints(completeData.categoryHintMemory)
            bankNotificationDao.saveOrigins(completeData.transactionOrigins)
            val bankAppsRestored = restoreBankApps(completeData.sharedPrefs)

            onProgress(0.9)
            bankAppsRestored
        }
    }

    /**
     * Adds the backed-up bank apps that are installed here and not picked already. They count as picked now,
     * so their notifications from before the restore aren't read. Account IDs in them were already switched
     * to the existing accounts' by [accommodateExistingAccountsAndCategories], like the rest of the backup.
     *
     * @return how many were added
     */
    private suspend fun restoreBankApps(prefs: Map<String, String>): Int {
        val backedUp = prefs[BANK_APPS.name]?.let(::decodeBankApps).orEmpty()
            .filter { isInstalled(it.emailApp() ?: it.packageName()) }
        if (backedUp.isEmpty()) return 0

        val now = JsonPrimitive(System.currentTimeMillis())
        var added = 0
        dataStore.edit { stored ->
            val current = stored[BANK_APPS]?.let(::decodeBankApps).orEmpty()
            val picked = current.mapNotNull { it.packageName() }.toSet()
            val restored = backedUp
                .filter { it.packageName() !in picked }
                .distinctBy { it.packageName() }
                .map { JsonObject(it + (BANK_APP_ADDED_AT to now)) }
            added = restored.size
            if (restored.isNotEmpty()) stored[BANK_APPS] = JsonArray(current + restored).toString()
        }
        return added
    }

    private fun decodeBankApps(value: String): List<JsonObject> = try {
        json.parseToJsonElement(value).jsonArray.filterIsInstance<JsonObject>()
    } catch (e: SerializationException) {
        emptyList()
    } catch (e: IllegalArgumentException) {
        emptyList()
    }

    private fun JsonObject.packageName(): String? = this["packageName"]?.jsonPrimitive?.contentOrNull

    private fun JsonObject.emailApp(): String? = this[BANK_APP_EMAIL_APP]?.jsonPrimitive?.contentOrNull

    private fun isInstalled(packageName: String?): Boolean = packageName != null && try {
        context.packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /** This is used to replace account & category Ids in backup data with existing Ids
     *  This removes the problem of duplicate Accounts & Categories.
     *  Accounts in different currencies stay apart: joined, their amounts would change currency.
     *
     *  returns a Pair<A,B> of IDs where A is the UUID that needs to be replaced with B
     */
    private suspend fun getReplacementPairs(
        completeData: KissosWalletCompleteData
    ): List<Pair<UUID, UUID>> {
        return withContext(dispatchersProvider.io) {
            val existingAccountsList = accountDao.findAll()
            val existingCategoryList = categoryDao.findAll()

            val backupAccountsList = completeData.accounts
            val backupCategoryList = completeData.categories

            if (existingAccountsList.isEmpty() && existingCategoryList.isEmpty()) {
                return@withContext emptyList()
            }

            val sumAccountList = existingAccountsList + backupAccountsList
            val currency = settingsDao.findAll().firstOrNull()?.currency
            val backupCurrency = completeData.settings.firstOrNull()?.currency
            val keys = existingAccountsList.associate { it.id to (it.name to (it.currency ?: currency)) } +
                backupAccountsList.associate { it.id to (it.name to (it.currency ?: backupCurrency)) }
            val sumCategoriesList = existingCategoryList + backupCategoryList

            val accountsReplace = async {
                sumAccountList.groupBy { keys[it.id] }.filter { it.value.size == 2 }.map {
                    val accountsZero = it.value[0]
                    val accountsFirst = it.value[1]

                    if (backupAccountsList.contains(accountsZero)) {
                        Pair(accountsZero.id, accountsFirst.id)
                    } else {
                        Pair(accountsFirst.id, accountsZero.id)
                    }
                }
            }

            val categoriesReplace = async {
                sumCategoriesList.groupBy { it.name }.filter { it.value.size == 2 }.map {
                    val categoryZero = it.value[0]
                    val categoryFirst = it.value[1]

                    if (completeData.categories.contains(categoryZero)) {
                        Pair(categoryZero.id, categoryFirst.id)
                    } else {
                        Pair(categoryFirst.id, categoryZero.id)
                    }
                }
            }

            accountsReplace.await() + categoriesReplace.await()
        }
    }

    private suspend fun restoreLaterSettings(prefs: Map<String, String>) {
        for (key in listOf(SharedPrefs.START_DATE_OF_MONTH, SharedPrefs.CATEGORY_SORT_ORDER)) {
            prefs[key]?.toIntOrNull()?.let { sharedPrefs.putInt(key, it) }
        }
        for (key in listOf(SharedPrefs.HIDE_INCOME, SharedPrefs.SHOW_BALANCE_ON_HOME, SharedPrefs.PHONE_COLORS)) {
            prefs[key]?.toBooleanStrictOrNull()?.let { sharedPrefs.putBoolean(key, it) }
        }
        prefs[SharedPrefs.APP_COLOR]?.let { sharedPrefs.putString(SharedPrefs.APP_COLOR, it) }
        val features = prefs.filterKeys { it.startsWith(FEATURE_PREFIX) }
            .mapNotNull { (key, value) -> value.toBooleanStrictOrNull()?.let { key to it } }
        if (features.isNotEmpty()) {
            dataStore.edit { stored ->
                features.forEach { (key, value) -> stored[booleanPreferencesKey(key)] = value }
            }
        }
    }

    private fun hasJsonExtension(file: File): Boolean {
        val name = file.name
        val lastIndexOf = name.lastIndexOf(".")
        if (lastIndexOf == -1) {
            return false
        }

        return (name.substring(lastIndexOf).equals(".json", true))
    }

    private fun clearCacheDir() {
        context.cacheDir.deleteRecursively()
    }

    private companion object {
        const val FEATURE_PREFIX = "feature_"

        /** As in BankNotificationPrefs (shared/domain), which this module can't depend on. */
        val BANK_APPS = stringPreferencesKey("bank_notifications_apps")
        const val BANK_APP_ADDED_AT = "addedAt"

        /** For a card read from emails, the app that shows them. */
        const val BANK_APP_EMAIL_APP = "emailApp"
    }
}
