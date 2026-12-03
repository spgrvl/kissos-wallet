package com.spgrvl.kissos.data.db.entity

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.spgrvl.kissos.base.kotlinxserilzation.KSerializerUUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Which bank app's notification an expense was added from, shown on the expense. Kept as long as the expense,
 * unlike the detected payment itself, which is deleted a while after it's handled.
 */
@Keep
@Serializable
@Entity(tableName = "transaction_origins")
data class TransactionOriginEntity(
    @PrimaryKey
    @SerialName("transactionId")
    @Serializable(with = KSerializerUUID::class)
    val transactionId: UUID,
    /** The bank app's package, e.g. com.EurobankEFG. */
    @SerialName("sourcePackage")
    val sourcePackage: String,
)
