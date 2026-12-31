package com.spgrvl.kissos.importdata.csv.domain

import androidx.compose.ui.graphics.toArgb
import arrow.core.raise.either
import com.spgrvl.kissos.base.legacy.Transaction
import com.spgrvl.kissos.base.model.TransactionType
import com.spgrvl.kissos.base.time.TimeConverter
import com.spgrvl.kissos.data.backup.CSVRow
import com.spgrvl.kissos.importdata.csv.domain.CSVRow as CSVRowNew
import com.spgrvl.kissos.data.backup.ImportResult
import com.spgrvl.kissos.data.db.dao.read.AccountDao
import com.spgrvl.kissos.data.db.dao.read.SettingsDao
import com.spgrvl.kissos.data.model.Category
import com.spgrvl.kissos.data.model.CategoryId
import com.spgrvl.kissos.data.model.primitive.ColorInt
import com.spgrvl.kissos.data.model.primitive.IconAsset
import com.spgrvl.kissos.data.model.primitive.NotBlankTrimmedString
import com.spgrvl.kissos.data.repository.AccountRepository
import com.spgrvl.kissos.data.repository.CategoryRepository
import com.spgrvl.kissos.data.repository.CurrencyRepository
import com.spgrvl.kissos.data.repository.TransactionRepository
import com.spgrvl.kissos.data.repository.mapper.TransactionMapper
import com.spgrvl.kissos.design.KISSOS_COLOR_PICKER_COLORS_FREE
import com.spgrvl.kissos.legacy.datamodel.Account
import com.spgrvl.kissos.legacy.datamodel.temp.toDomain
import com.spgrvl.kissos.legacy.datamodel.temp.toLegacyDomain
import com.spgrvl.kissos.legacy.datamodel.toEntity
import com.spgrvl.kissos.legacy.utils.toLowerCaseLocal
import com.spgrvl.kissos.wallet.domain.data.KissosCurrency
import com.spgrvl.kissos.wallet.domain.pure.util.nextOrderNum
import com.spgrvl.kissos.wallet.ui.theme.Green
import com.spgrvl.kissos.wallet.ui.theme.KissosDark
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import javax.inject.Inject

class CSVImporterV2 @Inject constructor(
    private val settingsDao: SettingsDao,
    private val transactionRepository: TransactionRepository,
    private val transactionMapper: TransactionMapper,
    private val accountDao: AccountDao,
    private val categoryRepository: CategoryRepository,
    private val currencyRepository: CurrencyRepository,
    private val accountRepository: AccountRepository,
    private val timeConverter: TimeConverter,
) {

    lateinit var accounts: List<Account>
    lateinit var categories: List<Category>

    private var newCategoryColorIndex = 0
    private var newAccountColorIndex = 0

    suspend fun import(
        rows: List<CSVRowNew>,
        fields: CsvFields,
        onProgress: suspend (progress: Double) -> Unit,
    ): ImportResult {
        newCategoryColorIndex = 0
        newAccountColorIndex = 0

        accounts = accountDao.findAll().map { it.toLegacyDomain() }
        val initialAccountsCount = accounts.size

        categories = categoryRepository.findAll()
        val initialCategoriesCount = categories.size

        val reader = RowReader(
            fields = fields,
            baseCurrency = settingsDao.findFirst().currency,
            amountPoint = decimalPoint(rows.values(fields.amount)),
            toAmountPoint = decimalPoint(rows.values(fields.toAmount)),
        )
        val failedRows = mutableListOf<CSVRow>()
        rows.forEachIndexed { index, row ->
            onProgress(index / rows.size.toDouble())
            val transaction = with(transactionMapper) {
                reader.read(row)?.toEntity()?.toDomain()?.getOrNull()
            }
            if (transaction == null) {
                // + 1 because of the header and + 1 because they don't start from zero
                failedRows.add(CSVRow(index = index + 2, content = row.values))
            } else {
                transactionRepository.save(transaction)
            }
        }

        return ImportResult(
            rowsFound = rows.size,
            transactionsImported = rows.size - failedRows.size,
            accountsImported = accounts.size - initialAccountsCount,
            categoriesImported = categories.size - initialCategoriesCount,
            failedRows = failedRows.toImmutableList()
        )
    }

    private inner class RowReader(
        private val fields: CsvFields,
        private val baseCurrency: String,
        private val amountPoint: Char?,
        private val toAmountPoint: Char?,
    ) {
        /** Null when something it needs isn't there. */
        @Suppress("ReturnCount")
        suspend fun read(row: CSVRowNew): Transaction? {
            val type = row.type(fields)
            val dateTime = parseDate(row.value(fields.date), fields.dateOrder)
            val sent = parseAmount(row.value(fields.amount), fields.amountMultiplier, amountPoint).notZero()
            val received = parseAmount(row.value(fields.toAmount), fields.toAmountMultiplier, toAmountPoint).notZero()
            val isTransfer = type == TransactionType.TRANSFER
            // Some files write the amount of a transfer only in one of the two
            val amount = sent ?: received.takeIf { isTransfer }
            if (type == null || dateTime == null || amount == null) return null

            val account = account(row) ?: return null
            val toAccount = if (isTransfer) toAccount(row)?.takeIf { it.id != account.id } else null
            if (isTransfer && toAccount == null) return null

            return Transaction(
                id = UUID.randomUUID(),
                type = type,
                amount = amount.toBigDecimal(),
                accountId = account.id,
                toAccountId = toAccount?.id,
                toAmount = (received.takeIf { isTransfer } ?: amount).toBigDecimal(),
                dateTime = with(timeConverter) { dateTime.toUTC() },
                dueDate = null,
                categoryId = mapCategory(
                    categoryNameString = row.value(fields.category),
                    color = null,
                    icon = null,
                    orderNum = null,
                )?.id?.value,
                title = row.value(fields.title).ifBlank { null },
                description = row.value(fields.description).ifBlank { null },
            )
        }

        private suspend fun account(row: CSVRowNew): Account? =
            if (fields.singleAccount != null) {
                accounts.find { it.id == fields.singleAccount }
            } else {
                account(name = row.value(fields.account), currency = row.value(fields.accountCurrency))
            }

        private suspend fun toAccount(row: CSVRowNew): Account? = account(
            name = row.value(fields.toAccount),
            currency = row.value(fields.toAccountCurrency).ifBlank { row.value(fields.accountCurrency) },
        )

        private suspend fun account(name: String, currency: String): Account? = mapAccount(
            baseCurrency = baseCurrency,
            accountNameString = name,
            currencyRawString = currency,
            color = null,
            icon = null,
            orderNum = null,
        )

        private fun Double?.notZero(): Double? = takeIf { it != 0.0 }
    }

    private suspend fun mapAccount(
        baseCurrency: String,
        accountNameString: String?,
        color: Int?,
        icon: String?,
        orderNum: Double?,
        currencyRawString: String?,
    ): Account? {
        if (accountNameString == null || accountNameString.isBlank()) return null

        val existingAccount = accounts.firstOrNull {
            accountNameString.toLowerCaseLocal() == it.name.toLowerCaseLocal()
        }
        if (existingAccount != null) {
            return existingAccount
        }

        // create new account
        val colorArgb = color ?: when {
            accountNameString.toLowerCaseLocal().contains("cash") -> {
                Green
            }

            accountNameString.toLowerCaseLocal().contains("revolut") -> {
                KissosDark
            }

            else -> KISSOS_COLOR_PICKER_COLORS_FREE.getOrElse(newAccountColorIndex++) {
                newAccountColorIndex = 0
                KISSOS_COLOR_PICKER_COLORS_FREE.first()
            }
        }.toArgb()

        val newAccount = Account(
            name = accountNameString,
            currency = mapCurrency(
                baseCurrency = baseCurrency,
                currencyCode = currencyRawString
            ),
            color = colorArgb,
            icon = icon,
            orderNum = orderNum ?: accountDao.findMaxOrderNum().nextOrderNum()
        )
        val domainAccount = newAccount.toDomainAccount(currencyRepository).getOrNull()
            ?: return null
        accountRepository.save(domainAccount)
        accounts = accountDao.findAll().map { it.toLegacyDomain() }

        return newAccount
    }

    private fun mapCurrency(
        baseCurrency: String,
        currencyCode: String?
    ): String {
        return try {
            if (currencyCode != null && currencyCode.isNotBlank()) {
                KissosCurrency.fromCode(currencyCode)?.code ?: baseCurrency
            } else {
                baseCurrency
            }
        } catch (e: Exception) {
            baseCurrency
        }
    }

    private suspend fun mapCategory(
        categoryNameString: String?,
        color: Int?,
        icon: String?,
        orderNum: Double?
    ): Category? {
        if (categoryNameString == null || categoryNameString.isBlank()) return null

        val existingCategory = categories.firstOrNull {
            categoryNameString.toLowerCaseLocal() == it.name.value.toLowerCaseLocal()
        }
        if (existingCategory != null) {
            return existingCategory
        }

        // create new category
        val colorArgb = color ?: KISSOS_COLOR_PICKER_COLORS_FREE.getOrElse(newCategoryColorIndex++) {
            newCategoryColorIndex = 0
            KISSOS_COLOR_PICKER_COLORS_FREE.first()
        }.toArgb()

        val newCategory: Category? = either {
            Category(
                id = CategoryId(UUID.randomUUID()),
                name = NotBlankTrimmedString.from(categoryNameString).bind(),
                color = ColorInt(colorArgb),
                icon = icon?.let(IconAsset::from)?.getOrNull(),
                orderNum = orderNum ?: categoryRepository.findMaxOrderNum().nextOrderNum(),
            )
        }.getOrNull()

        if (newCategory != null) {
            categoryRepository.save(newCategory)
            categories = categoryRepository.findAll()
        }

        return newCategory
    }
}
