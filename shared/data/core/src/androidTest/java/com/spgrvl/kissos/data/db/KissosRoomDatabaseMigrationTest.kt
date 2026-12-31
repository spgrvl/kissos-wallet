package com.spgrvl.kissos.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.spgrvl.kissos.data.db.migration.Migration130to131_Receipts
import com.spgrvl.kissos.data.db.migration.Migration131to132_MyDataReceipts
import com.spgrvl.kissos.data.db.migration.Migration132to133_BankNotifications
import com.spgrvl.kissos.data.db.migration.Migration133to134_DetectedPaymentKind
import com.spgrvl.kissos.data.db.migration.Migration134to135_TransactionOrigins
import com.spgrvl.kissos.data.db.migration.Migration135to136_StartingAmounts
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class KissosRoomDatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KissosRoomDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate135to136_StartingAmounts() {
        // given: an account with a starting amount and a correction later, and one that was only corrected later
        val (first, second) = List(2) { UUID.randomUUID() }
        helper.createDatabase(TestDb, 135).apply {
            fun insert(account: UUID, type: String, amount: Double, title: String, time: Long) = execSQL(
                "INSERT INTO transactions (accountId, type, amount, title, dateTime, isSynced, isDeleted, id) " +
                    "VALUES ('$account', '$type', $amount, '$title', $time, 0, 0, '${UUID.randomUUID()}')"
            )
            insert(first, "INCOME", 500.0, "Διόρθωση υπολοίπου", time = 1)
            insert(first, "EXPENSE", 20.0, "Bakery", time = 2)
            insert(first, "EXPENSE", 5.0, "Διόρθωση υπολοίπου", time = 3)
            insert(second, "INCOME", 900.0, "Salary", time = 1)
            insert(second, "INCOME", 7.0, "Adjust balance", time = 2)
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(TestDb, 136, true, Migration135to136_StartingAmounts())

        // then: only the starting amount is marked, and nothing is lost
        newDb.query("SELECT amount, title FROM transactions WHERE isStartingAmount = 1").apply {
            count shouldBe 1
            moveToFirst()
            getDouble(0) shouldBe 500.0
            getString(1) shouldBe "Αρχικό ποσό"
            close()
        }
        newDb.query("SELECT COUNT(*) FROM transactions").apply {
            moveToFirst()
            getInt(0) shouldBe 5
            close()
        }
        newDb.close()
    }

    @Test
    fun migrate134to135_TransactionOrigins() {
        // given: a payment added as an expense before the update, and one still waiting
        val transactionId = UUID.randomUUID()
        helper.createDatabase(TestDb, 134).apply {
            execSQL(
                "INSERT INTO detected_payments (id, dedupKey, sourcePackage, postedAt, amount, currency, " +
                    "direction, status, transactionId, createdAt, kind) VALUES ('${UUID.randomUUID()}', 'a', " +
                    "'com.EurobankEFG', 1, 15.4, 'EUR', 'OUT', 'ADDED', '$transactionId', 1, 'PAYMENT')"
            )
            execSQL(
                "INSERT INTO detected_payments (id, dedupKey, sourcePackage, postedAt, amount, currency, " +
                    "direction, status, createdAt, kind) VALUES ('${UUID.randomUUID()}', 'b', 'gr.payzy', 1, 8.8, " +
                    "'EUR', 'OUT', 'NEW', 1, 'PAYMENT')"
            )
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(
            TestDb,
            135,
            true,
            Migration134to135_TransactionOrigins()
        )

        // then: the added one's expense knows its bank app
        newDb.query("SELECT transactionId, sourcePackage FROM transaction_origins").apply {
            count shouldBe 1
            moveToFirst()
            getString(0) shouldBe transactionId.toString()
            getString(1) shouldBe "com.EurobankEFG"
            close()
        }
        newDb.close()
    }

    @Test
    fun migrate133to134_DetectedPaymentKind() {
        // given: a payment detected before the update
        helper.createDatabase(TestDb, 133).apply {
            execSQL(
                "INSERT INTO detected_payments (id, dedupKey, sourcePackage, postedAt, amount, currency, " +
                    "direction, status, createdAt) VALUES ('${UUID.randomUUID()}', 'k', 'gr.payzy', 1, 8.8, 'EUR', " +
                    "'OUT', 'NEW', 1)"
            )
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(
            TestDb,
            134,
            true,
            Migration133to134_DetectedPaymentKind()
        )

        // then: it's a payment, not matched to anything
        newDb.query("SELECT kind, matchedPaymentId FROM detected_payments").apply {
            moveToFirst()
            getString(0) shouldBe "PAYMENT"
            isNull(1) shouldBe true
            close()
        }
        newDb.close()
    }

    @Test
    fun migrate132to133_BankNotifications() {
        // given
        helper.createDatabase(TestDb, 132).apply {
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(
            TestDb,
            133,
            true,
            Migration132to133_BankNotifications()
        )

        // then: a notification counts once
        val insert = "INSERT OR IGNORE INTO detected_payments (id, dedupKey, sourcePackage, postedAt, amount, " +
            "currency, direction, status, createdAt) VALUES (?, 'gr.payzy|0|1', 'gr.payzy', 1, 8.8, 'EUR', " +
            "'OUT', 'NEW', 1)"
        newDb.execSQL(insert, arrayOf(UUID.randomUUID().toString()))
        newDb.execSQL(insert, arrayOf(UUID.randomUUID().toString()))
        newDb.query("SELECT COUNT(*) FROM detected_payments").apply {
            moveToFirst()
            getInt(0) shouldBe 1
            close()
        }
        newDb.close()
    }

    @Test
    fun migrate131to132_MyDataReceipts() {
        // given
        val transactionId = UUID.randomUUID().toString()
        val myDataTransactionId = UUID.randomUUID().toString()
        helper.createDatabase(TestDb, 131).apply {
            listOf(transactionId, myDataTransactionId).forEach { id ->
                execSQL(
                    "INSERT INTO transactions (accountId, type, amount, isSynced, isDeleted, id) " +
                        "VALUES ('${UUID.randomUUID()}', 'EXPENSE', 12.0, 0, 0, '$id')"
                )
            }
            execSQL(
                "INSERT INTO receipts (transactionId, sig, registerId, receiptNumber, total, merchantAfm, " +
                    "netE, status, scannedAt) " +
                    "VALUES ('$transactionId', 'SIG', 'DZZ99000001', 595, 12.0, '999000101', 12.0, 'FOUND', 7)"
            )
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(
            TestDb,
            132,
            true,
            Migration131to132_MyDataReceipts()
        )

        // then: existing receipts are kept
        newDb.query(
            "SELECT sig, registerId, receiptNumber, mark, total, merchantAfm, netE, status, scannedAt FROM receipts"
        ).apply {
            moveToFirst() shouldBe true
            getString(0) shouldBe "SIG"
            getString(1) shouldBe "DZZ99000001"
            getLong(2) shouldBe 595
            isNull(3) shouldBe true
            getDouble(4) shouldBe 12.0
            getString(5) shouldBe "999000101"
            getDouble(6) shouldBe 12.0
            getString(7) shouldBe "FOUND"
            getLong(8) shouldBe 7
        }

        // and: a myDATA receipt needs only its link until AADE is asked
        newDb.execSQL(
            "INSERT INTO receipts (transactionId, sig, status, scannedAt) " +
                "VALUES ('$myDataTransactionId', 'https://mydatapi.aade.gr/myDATA/TimologioQR/QRInfo?q=1', " +
                "'PENDING', 0)"
        )

        // and: receipts are still deleted together with their transaction
        newDb.execSQL("PRAGMA foreign_keys = ON")
        newDb.execSQL("DELETE FROM transactions WHERE id = '$transactionId'")
        newDb.query("SELECT COUNT(*) FROM receipts").apply {
            moveToFirst()
            getInt(0) shouldBe 1
        }
        newDb.close()
    }

    @Test
    fun migrate130to131_Receipts() {
        // given
        val transactionId = UUID.randomUUID().toString()
        helper.createDatabase(TestDb, 130).apply {
            execSQL(
                "INSERT INTO transactions (accountId, type, amount, title, isSynced, isDeleted, id) " +
                    "VALUES ('${UUID.randomUUID()}', 'EXPENSE', 12.0, 'Barber', 0, 0, '$transactionId')"
            )
            close()
        }

        // when
        val newDb = helper.runMigrationsAndValidate(
            TestDb,
            131,
            true,
            Migration130to131_Receipts()
        )

        // then: existing data is kept and receipts can be attached to transactions
        newDb.query("SELECT title FROM transactions WHERE id = ?", arrayOf(transactionId)).apply {
            moveToFirst() shouldBe true
            getString(0) shouldBe "Barber"
        }
        newDb.execSQL(
            "INSERT INTO receipts (transactionId, sig, registerId, receiptNumber, total, status, scannedAt) " +
                "VALUES ('$transactionId', 'SIG', 'DZZ99000001', 595, 12.0, 'PENDING', 0)"
        )
        newDb.execSQL("INSERT INTO merchants (afm, displayName, updatedAt) VALUES ('999000101', 'Barber', 0)")

        // and: a receipt is deleted together with its transaction
        newDb.execSQL("PRAGMA foreign_keys = ON")
        newDb.execSQL("DELETE FROM transactions WHERE id = '$transactionId'")
        newDb.query("SELECT COUNT(*) FROM receipts").apply {
            moveToFirst()
            getInt(0) shouldBe 0
        }
        newDb.query("SELECT COUNT(*) FROM merchants").apply {
            moveToFirst()
            getInt(0) shouldBe 1
        }
        newDb.close()
    }

    @Test
    fun migrateAll() {
        // given:
        // The earliest version of the database, from when it became kissos.db
        helper.createDatabase(TestDb, 130).apply {
            close()
        }

        // then:
        // Open latest version of the database.
        // Room validates and executes all migrations.
        Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            KissosRoomDatabase::class.java,
            TestDb
        ).addMigrations(*KissosRoomDatabase.migrations()).build().apply {
            openHelper.writableDatabase.close()
        }
    }

    companion object {
        private const val TestDb = "migration-test"
    }
}