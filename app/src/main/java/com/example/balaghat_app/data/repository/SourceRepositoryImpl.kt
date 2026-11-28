package com.example.balaghat_app.data.repository

import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.toDomain
import com.example.balaghat_app.data.local.db.toEntity
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.repository.DeleteSourceResult
import com.example.balaghat_app.domain.repository.SourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SourceRepositoryImpl @Inject constructor(
    private val database: BalaghatDatabase,
    private val sourceDao: SourceDao,
    private val reportDao: ReportDao
) : SourceRepository {

    override fun observeSources(): Flow<List<ReportSource>> =
        sourceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllSources(): List<ReportSource> {
        ensureDefaultsSeeded()
        return sourceDao.getAll().map { it.toDomain() }
    }

    override suspend fun getSourceById(id: Long): ReportSource? =
        sourceDao.getById(id)?.toDomain()

    override suspend fun createSource(name: String, color: Long?): Long =
        sourceDao.insert(ReportSourceEntity(name = name.trim(), color = color))

    override suspend fun updateSource(source: ReportSource) {
        sourceDao.update(source.copy(name = source.name.trim()).toEntity())
    }

    override suspend fun deleteSource(sourceId: Long): DeleteSourceResult {
        val count = sourceDao.countReportsBySource(sourceId)
        if (count > 0) {
            return DeleteSourceResult.InUse(count)
        }
        sourceDao.deleteById(sourceId)
        return DeleteSourceResult.Deleted
    }

    override suspend fun reassignAndDeleteSource(oldSourceId: Long, targetSourceId: Long?) {
        require(targetSourceId != oldSourceId) { "Target source must differ from deleted source" }
        database.withTransaction {
            reportDao.reassignSource(oldSourceId = oldSourceId, targetSourceId = targetSourceId)
            sourceDao.deleteById(oldSourceId)
        }
    }

    private suspend fun ensureDefaultsSeeded() {
        if (sourceDao.getAll().isEmpty()) {
            sourceDao.insertAll(
                BalaghatDatabase.DEFAULT_SOURCE_NAMES.map { name ->
                    ReportSourceEntity(name = name, color = null)
                }
            )
        }
    }
}
