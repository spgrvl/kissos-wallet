package com.spgrvl.kissos.data.db.dao.read

import androidx.room.Dao
import androidx.room.MapColumn
import androidx.room.Query
import com.spgrvl.kissos.data.db.entity.TagAssociationEntity
import java.util.UUID

@Dao
interface TagAssociationDao {
    @Query("SELECT * FROM tags_association")
    suspend fun findAll(): List<TagAssociationEntity>

    @Query("SELECT * FROM tags_association WHERE tagId = :id")
    suspend fun findById(id: UUID): TagAssociationEntity?

    @Query("SELECT * FROM tags_association WHERE associatedId = :associatedId")
    suspend fun findByAssociatedId(associatedId: UUID): TagAssociationEntity?

    @Suppress(
        "ArgumentListWrapping",
        "ParameterListWrapping",
        "AnnotationOnSeparateLine",
        "MaximumLineLength",
        "MaxLineLength"
    )
    @Query("SELECT * FROM tags_association WHERE tagId in (:tagIds)")
    suspend fun findByAllAssociatedIdForTagId(tagIds: List<UUID>): Map<@MapColumn(columnName = "tagId") UUID, List<TagAssociationEntity>>

    /** How many transactions have each tag; those that no transaction has are left out. */
    @Suppress("AnnotationOnSeparateLine")
    @Query(
        "SELECT tagId, COUNT(*) AS uses FROM tags_association " +
                "JOIN transactions ON transactions.id = tags_association.associatedId GROUP BY tagId"
    )
    suspend fun countUses(): Map<@MapColumn(columnName = "tagId") UUID, @MapColumn(columnName = "uses") Int>
}
