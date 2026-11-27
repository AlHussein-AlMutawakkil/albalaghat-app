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
    @Query("SELECT * FROM reports WHERE id = :id")
    fun observeById(id: Long): Flow<ReportWithRelations?>

    @Transaction
    @Query("SELECT * FROM reports WHERE id = :id")
    suspend fun getById(id: Long): ReportWithRelations?

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE reportDate >= :dayStart AND reportDate <= :dayEnd
          AND (:typeId IS NULL OR typeId = :typeId)
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun observeForDay(
        dayStart: Long,
        dayEnd: Long,
        typeId: Long?,
        query: String,
        onlyWithoutLocation: Boolean
    ): Flow<List<ReportWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE (:startMillis IS NULL OR reportDate >= :startMillis)
          AND (:endMillis IS NULL OR reportDate <= :endMillis)
          AND (:typeId IS NULL OR typeId = :typeId)
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun observeFiltered(
        startMillis: Long?,
        endMillis: Long?,
        typeId: Long?,
        query: String,
        onlyWithoutLocation: Boolean
    ): Flow<List<ReportWithRelations>>

    @Transaction
    @Query(
        """
        SELECT * FROM reports
        WHERE (:startMillis IS NULL OR reportDate >= :startMillis)
          AND (:endMillis IS NULL OR reportDate <= :endMillis)
          AND (:typeId IS NULL OR typeId = :typeId)
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
          AND (:onlyWithoutLocation = 0 OR id NOT IN (SELECT DISTINCT reportId FROM locations))
        ORDER BY reportDate DESC, id DESC
        """
    )
    fun pagingFiltered(
        startMillis: Long?,
        endMillis: Long?,
        typeId: Long?,
        query: String,
        onlyWithoutLocation: Boolean
    ): PagingSource<Int, ReportWithRelations>

    @Query(
        """
        SELECT * FROM reports
        WHERE reportDate >= :rangeStart AND reportDate <= :rangeEnd
          AND (:typeId IS NULL OR typeId = :typeId)
          AND (:query = '' OR INSTR(LOWER(title), LOWER(:query)) > 0 OR INSTR(LOWER(description), LOWER(:query)) > 0)
        ORDER BY reportDate ASC
        """
    )
    fun observeInRange(
        rangeStart: Long,
        rangeEnd: Long,
        typeId: Long?,
        query: String
    ): Flow<List<ReportEntity>>

    @Transaction
    @Query("SELECT * FROM reports WHERE id IN (SELECT DISTINCT reportId FROM locations) ORDER BY reportDate DESC")
    fun observeAllWithLocations(): Flow<List<ReportWithRelations>>

    @Query("SELECT COUNT(*) FROM reports WHERE id NOT IN (SELECT DISTINCT reportId FROM locations)")
    fun observeWithoutLocationCount(): Flow<Int>

    @Transaction
    @Query("SELECT * FROM reports ORDER BY reportDate DESC, id DESC")
    fun observeAll(): Flow<List<ReportWithRelations>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: ReportEntity): Long

    @Update
    suspend fun update(report: ReportEntity)

    @Query("DELETE FROM reports WHERE id = :reportId")
    suspend fun deleteById(reportId: Long)

    @Query("UPDATE reports SET typeId = :targetTypeId WHERE typeId = :oldTypeId")
    suspend fun reassignType(oldTypeId: Long, targetTypeId: Long)

    @Query("DELETE FROM reports")
    suspend fun deleteAll()
}
