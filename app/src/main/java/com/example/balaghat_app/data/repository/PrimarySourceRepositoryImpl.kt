package com.example.balaghat_app.data.repository

import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.PrimarySourceDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.entity.PrimarySourceEntity
import com.example.balaghat_app.data.local.db.toDomain
import com.example.balaghat_app.data.local.db.toEntity
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.repository.DeletePrimarySourceResult
import com.example.balaghat_app.domain.repository.PrimarySourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrimarySourceRepositoryImpl @Inject constructor(
    private val database: BalaghatDatabase,
    private val primarySourceDao: PrimarySourceDao,
    private val reportDao: ReportDao
) : PrimarySourceRepository {

    override fun observePrimarySources(): Flow<List<ReportPrimarySource>> =
        primarySourceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllPrimarySources(): List<ReportPrimarySource> =
        primarySourceDao.getAll().map { it.toDomain() }

    override suspend fun getPrimarySourceById(id: Long): ReportPrimarySource? =
        primarySourceDao.getById(id)?.toDomain()

    override suspend fun createPrimarySource(name: String, color: Long?): Long =
        primarySourceDao.insert(PrimarySourceEntity(name = name.trim(), color = color))

    override suspend fun updatePrimarySource(item: ReportPrimarySource) {
        primarySourceDao.update(item.copy(name = item.name.trim()).toEntity())
    }

    override suspend fun deletePrimarySource(id: Long): DeletePrimarySourceResult {
        val count = primarySourceDao.countReportsByPrimarySource(id)
        if (count > 0) {
            return DeletePrimarySourceResult.InUse(count)
        }
        primarySourceDao.deleteById(id)
        return DeletePrimarySourceResult.Deleted
    }

    override suspend fun reassignAndDeletePrimarySource(oldId: Long, targetId: Long?) {
        require(targetId != oldId) { "Target source must differ from deleted source" }
        database.withTransaction {
            reportDao.reassignPrimarySource(oldPrimarySourceId = oldId, targetPrimarySourceId = targetId)
            primarySourceDao.deleteById(oldId)
        }
    }
}
