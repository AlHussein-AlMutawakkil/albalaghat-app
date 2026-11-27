package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.balaghat_app.data.local.db.entity.AttachmentEntity

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE reportId = :reportId")
    suspend fun getByReportId(reportId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE reportId = :reportId")
    suspend fun deleteByReportId(reportId: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()
}
