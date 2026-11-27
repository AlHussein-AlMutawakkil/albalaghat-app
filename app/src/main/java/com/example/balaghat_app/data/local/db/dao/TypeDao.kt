package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TypeDao {
    @Query("SELECT * FROM types ORDER BY id ASC")
    fun observeAll(): Flow<List<ReportTypeEntity>>

    @Query("SELECT * FROM types ORDER BY id ASC")
    suspend fun getAll(): List<ReportTypeEntity>

    @Query("SELECT * FROM types WHERE id = :id")
    suspend fun getById(id: Long): ReportTypeEntity?

    @Query("SELECT * FROM types WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): ReportTypeEntity?

    @Query("SELECT * FROM types ORDER BY id ASC LIMIT 1")
    suspend fun getFirst(): ReportTypeEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(type: ReportTypeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(types: List<ReportTypeEntity>)

    @Update
    suspend fun update(type: ReportTypeEntity)

    @Query("DELETE FROM types WHERE id = :typeId")
    suspend fun deleteById(typeId: Long)

    @Query("SELECT COUNT(*) FROM reports WHERE typeId = :typeId")
    suspend fun countReportsByType(typeId: Long): Int

    @Query("DELETE FROM types")
    suspend fun deleteAll()
}
