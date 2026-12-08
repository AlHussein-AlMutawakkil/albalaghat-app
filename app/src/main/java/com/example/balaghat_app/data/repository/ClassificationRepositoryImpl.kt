package com.example.balaghat_app.data.repository

import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.ClassificationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.entity.ClassificationEntity
import com.example.balaghat_app.data.local.db.toDomain
import com.example.balaghat_app.data.local.db.toEntity
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.repository.ClassificationRepository
import com.example.balaghat_app.domain.repository.DeleteClassificationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClassificationRepositoryImpl @Inject constructor(
    private val database: BalaghatDatabase,
    private val classificationDao: ClassificationDao,
    private val reportDao: ReportDao
) : ClassificationRepository {

    override fun observeClassifications(): Flow<List<ReportClassification>> =
        classificationDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllClassifications(): List<ReportClassification> =
        classificationDao.getAll().map { it.toDomain() }

    override suspend fun getClassificationById(id: Long): ReportClassification? =
        classificationDao.getById(id)?.toDomain()

    override suspend fun createClassification(name: String, color: Long?): Long =
        classificationDao.insert(ClassificationEntity(name = name.trim(), color = color))

    override suspend fun updateClassification(item: ReportClassification) {
        classificationDao.update(item.copy(name = item.name.trim()).toEntity())
    }

    override suspend fun deleteClassification(id: Long): DeleteClassificationResult {
        val count = classificationDao.countReportsByClassification(id)
        if (count > 0) {
            return DeleteClassificationResult.InUse(count)
        }
        classificationDao.deleteById(id)
        return DeleteClassificationResult.Deleted
    }

    override suspend fun reassignAndDeleteClassification(oldId: Long, targetId: Long?) {
        require(targetId != oldId) { "Target classification must differ from deleted classification" }
        database.withTransaction {
            reportDao.reassignClassification(oldClassificationId = oldId, targetClassificationId = targetId)
            classificationDao.deleteById(oldId)
        }
    }
}
