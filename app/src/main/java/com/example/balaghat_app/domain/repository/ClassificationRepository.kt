package com.example.balaghat_app.domain.repository

import com.example.balaghat_app.domain.model.ReportClassification
import kotlinx.coroutines.flow.Flow

sealed interface DeleteClassificationResult {
    data object Deleted : DeleteClassificationResult
    data class InUse(val reportCount: Int) : DeleteClassificationResult
}

interface ClassificationRepository {
    fun observeClassifications(): Flow<List<ReportClassification>>
    suspend fun getAllClassifications(): List<ReportClassification>
    suspend fun getClassificationById(id: Long): ReportClassification?
    suspend fun createClassification(name: String, color: Long?): Long
    suspend fun updateClassification(item: ReportClassification)
    suspend fun deleteClassification(id: Long): DeleteClassificationResult
    suspend fun reassignAndDeleteClassification(oldId: Long, targetId: Long?)
}
