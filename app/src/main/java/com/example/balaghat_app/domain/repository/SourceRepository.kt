package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.ReportSource
import kotlinx.coroutines.flow.Flow

sealed interface DeleteSourceResult {
    data object Deleted : DeleteSourceResult
    data class InUse(val reportCount: Int) : DeleteSourceResult
}

interface SourceRepository {
    fun observeSources(): Flow<List<ReportSource>>
    suspend fun getAllSources(): List<ReportSource>
    suspend fun getSourceById(id: Long): ReportSource?
    suspend fun createSource(name: String, color: Long?): Long
    suspend fun updateSource(source: ReportSource)
    suspend fun deleteSource(sourceId: Long): DeleteSourceResult
    suspend fun reassignAndDeleteSource(oldSourceId: Long, targetSourceId: Long?)
}
