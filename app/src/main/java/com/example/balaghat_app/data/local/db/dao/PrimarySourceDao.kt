package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.balaghat_app.data.local.db.entity.PrimarySourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrimarySourceDao {
    @Query("SELECT * FROM primary_sources ORDER BY id ASC")
    fun observeAll(): Flow<List<PrimarySourceEntity>>

    @Query("SELECT * FROM primary_sources ORDER BY id ASC")
    suspend fun getAll(): List<PrimarySourceEntity>

    @Query("SELECT * FROM primary_sources WHERE id = :id")
    suspend fun getById(id: Long): PrimarySourceEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: PrimarySourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PrimarySourceEntity>)

    @Update
    suspend fun update(item: PrimarySourceEntity)

    @Query("DELETE FROM primary_sources WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM reports WHERE primarySourceId = :primarySourceId")
    suspend fun countReportsByPrimarySource(primarySourceId: Long): Int

    @Query("DELETE FROM primary_sources")
    suspend fun deleteAll()
}
