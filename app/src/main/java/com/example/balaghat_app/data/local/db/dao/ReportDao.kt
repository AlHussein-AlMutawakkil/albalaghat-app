package com.example.balaghat_app.data.local.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {
    @Transaction
    @Query("SELECT * FROM reports WHERE id = :id AND deletedAt IS NULL")
    fun observeById(id: Long): Flow<ReportWithRelations?>

    @Transaction
    @Query("SELECT * FROM reports WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): ReportWithRelations?

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE deletedAt IS NULL
          AND reportDate >= :dayStart AND reportDate <= :dayEnd
          AND (:hasTypes = 0 OR typeId IN (:typeIds))
          AND (:hasSources = 0 OR sourceId IN (:sourceIds))
          AND (:hasPrimarySources = 0 OR primarySourceId IN (:primarySourceIds))
          AND (:hasClassifications = 0 OR classificationId IN (:classificationIds))
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun observeForDay(
        dayStart: Long,
        dayEnd: Long,
        hasTypes: Boolean,
        typeIds: List<Long>,
        hasSources: Boolean,
        sourceIds: List<Long>,
        hasPrimarySources: Boolean,
        primarySourceIds: List<Long>,
        hasClassifications: Boolean,
        classificationIds: List<Long>,
        query: String,
        onlyWithoutLocation: Boolean
    ): Flow<List<ReportWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE deletedAt IS NULL
          AND (:startMillis IS NULL OR reportDate >= :startMillis)
          AND (:endMillis IS NULL OR reportDate <= :endMillis)
          AND (:hasTypes = 0 OR typeId IN (:typeIds))
          AND (:hasSources = 0 OR sourceId IN (:sourceIds))
          AND (:hasPrimarySources = 0 OR primarySourceId IN (:primarySourceIds))
          AND (:hasClassifications = 0 OR classificationId IN (:classificationIds))
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun observeFiltered(
        startMillis: Long?,
        endMillis: Long?,
        hasTypes: Boolean,
        typeIds: List<Long>,
        hasSources: Boolean,
        sourceIds: List<Long>,
        hasPrimarySources: Boolean,
        primarySourceIds: List<Long>,
        hasClassifications: Boolean,
        classificationIds: List<Long>,
        query: String,
        onlyWithoutLocation: Boolean
    ): Flow<List<ReportWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE deletedAt IS NULL
          AND (:startMillis IS NULL OR reportDate >= :startMillis)
          AND (:endMillis IS NULL OR reportDate <= :endMillis)
          AND (:hasTypes = 0 OR typeId IN (:typeIds))
          AND (:hasSources = 0 OR sourceId IN (:sourceIds))
          AND (:hasPrimarySources = 0 OR primarySourceId IN (:primarySourceIds))
          AND (:hasClassifications = 0 OR classificationId IN (:classificationIds))
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun pagingFiltered(
        startMillis: Long?,
        endMillis: Long?,
        hasTypes: Boolean,
        typeIds: List<Long>,
        hasSources: Boolean,
        sourceIds: List<Long>,
        hasPrimarySources: Boolean,
        primarySourceIds: List<Long>,
        hasClassifications: Boolean,
        classificationIds: List<Long>,
        query: String,
        onlyWithoutLocation: Boolean
    ): PagingSource<Int, ReportWithRelations>

    @Query(
        """
        SELECT * FROM reports
        WHERE deletedAt IS NULL
          AND reportDate >= :rangeStart AND reportDate <= :rangeEnd
          AND (:hasTypes = 0 OR typeId IN (:typeIds))
          AND (:hasSources = 0 OR sourceId IN (:sourceIds))
          AND (:hasPrimarySources = 0 OR primarySourceId IN (:primarySourceIds))
          AND (:hasClassifications = 0 OR classificationId IN (:classificationIds))
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate ASC
        """
    )
    fun observeInRange(
        rangeStart: Long,
        rangeEnd: Long,
        hasTypes: Boolean,
        typeIds: List<Long>,
        hasSources: Boolean,
        sourceIds: List<Long>,
        hasPrimarySources: Boolean,
        primarySourceIds: List<Long>,
        hasClassifications: Boolean,
        classificationIds: List<Long>,
        query: String,
        onlyWithoutLocation: Boolean
    ): Flow<List<ReportEntity>>

    @Transaction
    @Query("SELECT * FROM reports WHERE deletedAt IS NULL ORDER BY reportDate DESC, id DESC")
    fun observeAll(): Flow<List<ReportWithRelations>>

    @Transaction
    @Query("SELECT * FROM reports ORDER BY reportDate DESC, id DESC")
    fun observeAllIncludingTrashed(): Flow<List<ReportWithRelations>>

    @Transaction
    @Query("SELECT * FROM reports WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC, id DESC")
    fun observeTrashed(): Flow<List<ReportWithRelations>>

    @Query("SELECT filePath FROM attachments WHERE reportId IN (SELECT id FROM reports WHERE deletedAt IS NOT NULL)")
    suspend fun getTrashedAttachmentPaths(): List<String>

    @Transaction
    @Query("SELECT * FROM reports WHERE deletedAt IS NULL AND id IN (:reportIds) ORDER BY reportDate DESC, id DESC")
    suspend fun getByIds(reportIds: List<Long>): List<ReportWithRelations>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: ReportEntity): Long

    @Update
    suspend fun update(report: ReportEntity)

    @Query("UPDATE reports SET deletedAt = :deletedAt WHERE id = :reportId")
    suspend fun softDeleteById(reportId: Long, deletedAt: Long)

    @Query("UPDATE reports SET deletedAt = :deletedAt WHERE id IN (:reportIds)")
    suspend fun softDeleteByIds(reportIds: List<Long>, deletedAt: Long)

    @Query("UPDATE reports SET typeId = :targetTypeId WHERE id IN (:reportIds)")
    suspend fun updateTypeForIds(reportIds: List<Long>, targetTypeId: Long?)

    @Query("UPDATE reports SET sourceId = :targetSourceId WHERE id IN (:reportIds)")
    suspend fun updateSourceForIds(reportIds: List<Long>, targetSourceId: Long?)

    @Query("UPDATE reports SET primarySourceId = :targetPrimarySourceId WHERE id IN (:reportIds)")
    suspend fun updatePrimarySourceForIds(reportIds: List<Long>, targetPrimarySourceId: Long?)

    @Query("UPDATE reports SET classificationId = :targetClassificationId WHERE id IN (:reportIds)")
    suspend fun updateClassificationForIds(reportIds: List<Long>, targetClassificationId: Long?)

    @Query("UPDATE reports SET deletedAt = NULL WHERE id = :reportId")
    suspend fun restoreById(reportId: Long)

    @Query("DELETE FROM reports WHERE id = :reportId")
    suspend fun deleteById(reportId: Long)

    @Query("DELETE FROM reports WHERE deletedAt IS NOT NULL")
    suspend fun deleteAllTrashed()

    @Query("UPDATE reports SET typeId = :targetTypeId WHERE typeId = :oldTypeId")
    suspend fun reassignType(oldTypeId: Long, targetTypeId: Long?)

    @Query("UPDATE reports SET sourceId = :targetSourceId WHERE sourceId = :oldSourceId")
    suspend fun reassignSource(oldSourceId: Long, targetSourceId: Long?)

    @Query("UPDATE reports SET primarySourceId = :targetPrimarySourceId WHERE primarySourceId = :oldPrimarySourceId")
    suspend fun reassignPrimarySource(oldPrimarySourceId: Long, targetPrimarySourceId: Long?)

    @Query("UPDATE reports SET classificationId = :targetClassificationId WHERE classificationId = :oldClassificationId")
    suspend fun reassignClassification(oldClassificationId: Long, targetClassificationId: Long?)

    @Query("DELETE FROM reports")
    suspend fun deleteAll()
}
