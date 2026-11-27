package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.ReportType
import kotlinx.coroutines.flow.Flow

sealed interface DeleteTypeResult {
    data object Deleted : DeleteTypeResult
    data class InUse(val reportCount: Int) : DeleteTypeResult
}

interface TypeRepository {
    fun observeTypes(): Flow<List<ReportType>>
    suspend fun getAllTypes(): List<ReportType>
    suspend fun getTypeById(id: Long): ReportType?
    suspend fun getDefaultType(): ReportType
    suspend fun createType(name: String, color: Long?): Long
    suspend fun updateType(type: ReportType)
    suspend fun countReportsForType(typeId: Long): Int
    suspend fun deleteType(typeId: Long): DeleteTypeResult
    suspend fun reassignAndDeleteType(oldTypeId: Long, targetTypeId: Long)
}
