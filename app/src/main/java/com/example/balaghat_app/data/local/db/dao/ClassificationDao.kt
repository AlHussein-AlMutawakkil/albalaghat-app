package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.balaghat_app.data.local.db.entity.ClassificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClassificationDao {
    @Query("SELECT * FROM classifications ORDER BY id ASC")
    fun observeAll(): Flow<List<ClassificationEntity>>

    @Query("SELECT * FROM classifications ORDER BY id ASC")
    suspend fun getAll(): List<ClassificationEntity>

    @Query("SELECT * FROM classifications WHERE id = :id")
    suspend fun getById(id: Long): ClassificationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: ClassificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ClassificationEntity>)

    @Update
    suspend fun update(item: ClassificationEntity)

    @Query("DELETE FROM classifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM reports WHERE classificationId = :classificationId")
    suspend fun countReportsByClassification(classificationId: Long): Int

    @Query("DELETE FROM classifications")
    suspend fun deleteAll()
}
