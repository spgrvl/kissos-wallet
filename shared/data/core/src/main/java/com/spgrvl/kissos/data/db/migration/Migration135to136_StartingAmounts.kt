package com.spgrvl.kissos.data.db.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Tells what an account already had from the money received or spent later, also for the accounts from before. */
@Suppress("MagicNumber", "ClassNaming")
class Migration135to136_StartingAmounts : Migration(135, 136) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isStartingAmount` INTEGER NOT NULL DEFAULT 0")
        db.execSQL(MarkStartingAmounts)
    }
}
