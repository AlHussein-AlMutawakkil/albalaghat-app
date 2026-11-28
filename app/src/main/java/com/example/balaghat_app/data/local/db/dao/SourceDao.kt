package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY id ASC")
    fun observeAll(): Flow<List<ReportSourceEntity>>

    @Query("SELECT * FROM sources ORDER BY id ASC")
    suspend fun getAll(): List<ReportSourceEntity>

    @Query("SELECT * FROM sources WHERE id = :id")
    suspend fun getById(id: Long): ReportSourceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(source: ReportSourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(sources: List<ReportSourceEntity>)

    @Update
    suspend fun update(source: ReportSourceEntity)

    @Query("DELETE FROM sources WHERE id = :sourceId")
    suspend fun deleteById(sourceId: Long)

    @Query("SELECT COUNT(*) FROM reports WHERE sourceId = :sourceId")
    suspend fun countReportsBySource(sourceId: Long): Int

    @Query("DELETE FROM sources")
    suspend fun deleteAll()
}
