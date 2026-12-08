package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.ReportPrimarySource
import kotlinx.coroutines.flow.Flow

sealed interface DeletePrimarySourceResult {
    data object Deleted : DeletePrimarySourceResult
    data class InUse(val reportCount: Int) : DeletePrimarySourceResult
}

interface PrimarySourceRepository {
    fun observePrimarySources(): Flow<List<ReportPrimarySource>>
    suspend fun getAllPrimarySources(): List<ReportPrimarySource>
    suspend fun getPrimarySourceById(id: Long): ReportPrimarySource?
    suspend fun createPrimarySource(name: String, color: Long?): Long
    suspend fun updatePrimarySource(item: ReportPrimarySource)
    suspend fun deletePrimarySource(id: Long): DeletePrimarySourceResult
    suspend fun reassignAndDeletePrimarySource(oldId: Long, targetId: Long?)
}
