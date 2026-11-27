package com.example.balaghat_app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.balaghat_app.data.local.db.entity.LocationEntity

@Dao
interface LocationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(locations: List<LocationEntity>)

    @Query("DELETE FROM locations WHERE reportId = :reportId")
    suspend fun deleteByReportId(reportId: Long)

    @Query("DELETE FROM locations")
    suspend fun deleteAll()
}
