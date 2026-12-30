package com.spgrvl.kissos.data.db.dao.write

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.spgrvl.kissos.data.db.entity.TransactionEntity
import com.spgrvl.kissos.data.db.migration.MarkStartingAmounts
import java.util.UUID

@Dao
interface WriteTransactionDao {
    @Upsert
    suspend fun save(value: TransactionEntity)

    @Upsert
    suspend fun saveMany(value: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE recurringRuleId = :recurringRuleId AND dateTime IS NULL")
    suspend fun deletedByRecurringRuleIdAndNoDateTime(recurringRuleId: UUID)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: UUID)

    @Query("DELETE FROM transactions WHERE accountId = :accountId")
    suspend fun deleteAllByAccountId(accountId: UUID)

    @Query("UPDATE transactions SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun removeCategory(categoryId: UUID)

    @Query("DELETE FROM transactions WHERE accountId = :accountId AND isStartingAmount = 1")
    suspend fun deleteStartingAmount(accountId: UUID)

    @Query(MarkStartingAmounts)
    suspend fun markStartingAmounts()

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
