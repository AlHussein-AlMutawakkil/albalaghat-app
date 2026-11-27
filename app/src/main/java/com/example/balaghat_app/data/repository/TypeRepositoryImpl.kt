package com.example.balaghat_app.data.repository

import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity
import com.example.balaghat_app.data.local.db.toDomain
import com.example.balaghat_app.data.local.db.toEntity
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.repository.DeleteTypeResult
import com.example.balaghat_app.domain.repository.TypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TypeRepositoryImpl @Inject constructor(
    private val database: BalaghatDatabase,
    private val typeDao: TypeDao,
    private val reportDao: ReportDao
) : TypeRepository {

    override fun observeTypes(): Flow<List<ReportType>> =
        typeDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllTypes(): List<ReportType> {
        ensureDefaultsSeeded()
        return typeDao.getAll().map { it.toDomain() }
    }

    override suspend fun getTypeById(id: Long): ReportType? =
        typeDao.getById(id)?.toDomain()

    override suspend fun getDefaultType(): ReportType {
        ensureDefaultsSeeded()
        val general = typeDao.getByName(BalaghatDatabase.DEFAULT_TYPE_NAMES.first())
        return (general ?: typeDao.getFirst())?.toDomain()
            ?: error("Default report type could not be initialized")
    }

    override suspend fun createType(name: String, color: Long?): Long =
        typeDao.insert(ReportTypeEntity(name = name.trim(), color = color))

    override suspend fun updateType(type: ReportType) {
        typeDao.update(type.copy(name = type.name.trim()).toEntity())
    }

    override suspend fun countReportsForType(typeId: Long): Int =
        typeDao.countReportsByType(typeId)

    override suspend fun deleteType(typeId: Long): DeleteTypeResult {
        val count = typeDao.countReportsByType(typeId)
        if (count > 0) {
            return DeleteTypeResult.InUse(count)
        }
        typeDao.deleteById(typeId)
        return DeleteTypeResult.Deleted
    }

    override suspend fun reassignAndDeleteType(oldTypeId: Long, targetTypeId: Long) {
        require(oldTypeId != targetTypeId) { "Target type must differ from deleted type" }
        database.withTransaction {
            reportDao.reassignType(oldTypeId = oldTypeId, targetTypeId = targetTypeId)
            typeDao.deleteById(oldTypeId)
        }
    }

    private suspend fun ensureDefaultsSeeded() {
        if (typeDao.getAll().isEmpty()) {
            typeDao.insertAll(
                BalaghatDatabase.DEFAULT_TYPE_NAMES.map { name ->
                    ReportTypeEntity(name = name, color = null)
                }
            )
        }
    }
}
