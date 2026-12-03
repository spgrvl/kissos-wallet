package com.spgrvl.kissos.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Remembers which bank app an expense came from, starting with the payments added before the update. */
@Suppress("MagicNumber", "ClassNaming")
class Migration134to135_TransactionOrigins : Migration(134, 135) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transaction_origins` " +
                "(`transactionId` TEXT NOT NULL, `sourcePackage` TEXT NOT NULL, PRIMARY KEY(`transactionId`))"
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `transaction_origins` (`transactionId`, `sourcePackage`) " +
                "SELECT `transactionId`, `sourcePackage` FROM `detected_payments` " +
                "WHERE `status` = 'ADDED' AND `transactionId` IS NOT NULL"
        )
    }
}
