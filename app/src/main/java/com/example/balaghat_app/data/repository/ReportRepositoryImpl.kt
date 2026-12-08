package com.example.balaghat_app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.toDomain
import com.example.balaghat_app.data.local.db.toEntity
import com.example.balaghat_app.data.storage.AttachmentStorageManager
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportLimits
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.repository.ReportRepository
import com.example.balaghat_app.domain.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(
    private val database: BalaghatDatabase,
    private val reportDao: ReportDao,
    private val locationDao: LocationDao,
    private val attachmentDao: AttachmentDao,
    private val attachmentStorage: AttachmentStorageManager
) : ReportRepository {

    override fun observeReportById(id: Long): Flow<ReportWithDetails?> =
        reportDao.observeById(id).map { it?.toDomain() }

    override suspend fun getReportById(id: Long): ReportWithDetails? =
        reportDao.getById(id)?.toDomain()

    private fun Set<Long>.toSqlArgs(): Pair<Boolean, List<Long>> =
        if (isEmpty()) false to listOf(-1L) else true to toList()

    override fun observeReportsForDay(
        dayStartMillis: Long,
        dayEndMillis: Long,
        filter: ReportFilter
    ): Flow<List<ReportWithDetails>> {
        val (hasTypes, typeIds) = filter.typeIds.toSqlArgs()
        val (hasSources, sourceIds) = filter.sourceIds.toSqlArgs()
        val (hasPrimarySources, primarySourceIds) = filter.primarySourceIds.toSqlArgs()
        val (hasClassifications, classificationIds) = filter.classificationIds.toSqlArgs()
        return reportDao.observeForDay(
            dayStart = dayStartMillis,
            dayEnd = dayEndMillis,
            hasTypes = hasTypes,
            typeIds = typeIds,
            hasSources = hasSources,
            sourceIds = sourceIds,
            hasPrimarySources = hasPrimarySources,
            primarySourceIds = primarySourceIds,
            hasClassifications = hasClassifications,
            classificationIds = classificationIds,
            query = filter.query.trim(),
            onlyWithoutLocation = filter.onlyWithoutLocation
        ).map { list -> list.map { it.toDomain() } }
    }

    override fun observeFilteredReports(filter: ReportFilter): Flow<List<ReportWithDetails>> {
        val (hasTypes, typeIds) = filter.typeIds.toSqlArgs()
        val (hasSources, sourceIds) = filter.sourceIds.toSqlArgs()
        val (hasPrimarySources, primarySourceIds) = filter.primarySourceIds.toSqlArgs()
        val (hasClassifications, classificationIds) = filter.classificationIds.toSqlArgs()
        return reportDao.observeFiltered(
            startMillis = filter.startDateMillis,
            endMillis = filter.endDateMillis,
            hasTypes = hasTypes,
            typeIds = typeIds,
            hasSources = hasSources,
            sourceIds = sourceIds,
            hasPrimarySources = hasPrimarySources,
            primarySourceIds = primarySourceIds,
            hasClassifications = hasClassifications,
            classificationIds = classificationIds,
            query = filter.query.trim(),
            onlyWithoutLocation = filter.onlyWithoutLocation
        ).map { list -> list.map { it.toDomain() } }
    }

    override fun observePagedFilteredReports(filter: ReportFilter): Flow<PagingData<ReportWithDetails>> {
        val (hasTypes, typeIds) = filter.typeIds.toSqlArgs()
        val (hasSources, sourceIds) = filter.sourceIds.toSqlArgs()
        val (hasPrimarySources, primarySourceIds) = filter.primarySourceIds.toSqlArgs()
        val (hasClassifications, classificationIds) = filter.classificationIds.toSqlArgs()
        return Pager(
            config = PagingConfig(
                pageSize = 40,
                initialLoadSize = 120,
                enablePlaceholders = false
            )
        ) {
            reportDao.pagingFiltered(
                startMillis = filter.startDateMillis,
                endMillis = filter.endDateMillis,
                hasTypes = hasTypes,
                typeIds = typeIds,
                hasSources = hasSources,
                sourceIds = sourceIds,
                hasPrimarySources = hasPrimarySources,
                primarySourceIds = primarySourceIds,
                hasClassifications = hasClassifications,
                classificationIds = classificationIds,
                query = filter.query.trim(),
                onlyWithoutLocation = filter.onlyWithoutLocation
            )
        }.flow.map { pagingData -> pagingData.map { it.toDomain() } }
    }

    override fun observeReportCountsByDay(
        rangeStartMillis: Long,
        rangeEndMillis: Long,
        filter: ReportFilter
    ): Flow<Map<Long, Int>> {
        val (hasTypes, typeIds) = filter.typeIds.toSqlArgs()
        val (hasSources, sourceIds) = filter.sourceIds.toSqlArgs()
        val (hasPrimarySources, primarySourceIds) = filter.primarySourceIds.toSqlArgs()
        val (hasClassifications, classificationIds) = filter.classificationIds.toSqlArgs()
        return reportDao.observeInRange(
            rangeStart = rangeStartMillis,
            rangeEnd = rangeEndMillis,
            hasTypes = hasTypes,
            typeIds = typeIds,
            hasSources = hasSources,
            sourceIds = sourceIds,
            hasPrimarySources = hasPrimarySources,
            primarySourceIds = primarySourceIds,
            hasClassifications = hasClassifications,
            classificationIds = classificationIds,
            query = filter.query.trim(),
            onlyWithoutLocation = filter.onlyWithoutLocation
        ).map { reports ->
            reports.groupingBy { report ->
                val date = DateTimeUtils.toLocalDate(report.reportDate)
                DateTimeUtils.startOfDayMillis(date)
            }.eachCount()
        }
    }

    override fun observeAllReports(): Flow<List<ReportWithDetails>> =
        reportDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTrashedReports(): Flow<List<ReportWithDetails>> =
        reportDao.observeTrashed().map { list -> list.map { it.toDomain() } }

    override suspend fun saveReport(
        report: Report,
        locations: List<ReportLocation>,
        attachments: List<ReportAttachment>
    ): Long {
        val cappedAttachments = attachments.take(ReportLimits.MAX_ATTACHMENTS_PER_REPORT)
        var removedFilePaths: List<String> = emptyList()

        val savedId = database.withTransaction {
            val reportId = if (report.id == 0L) {
                reportDao.insert(report.toEntity())
            } else {
                reportDao.update(report.toEntity())
                val previousPaths = attachmentDao.getByReportId(report.id).map { it.filePath }.toSet()
                val keptPaths = cappedAttachments.map { it.filePath }.toSet()
                removedFilePaths = previousPaths.filterNot { it in keptPaths }
                locationDao.deleteByReportId(report.id)
                attachmentDao.deleteByReportId(report.id)
                report.id
            }

            if (locations.isNotEmpty()) {
                locations.map { it.copy(id = 0L).toEntity(reportId) }
                    .chunked(100)
                    .forEach { batch -> locationDao.insertAll(batch) }
            }
            if (cappedAttachments.isNotEmpty()) {
                attachmentDao.insertAll(
                    cappedAttachments.map { it.copy(id = 0L).toEntity(reportId) }
                )
            }
            reportId
        }

        if (removedFilePaths.isNotEmpty()) {
            attachmentStorage.deleteFiles(removedFilePaths)
        }
        return savedId
    }

    override suspend fun deleteReport(reportId: Long) {
        reportDao.softDeleteById(reportId = reportId, deletedAt = System.currentTimeMillis())
    }

    override suspend fun deleteReports(reportIds: List<Long>) {
        if (reportIds.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            reportIds.distinct().chunked(500).forEach { batch ->
                reportDao.softDeleteByIds(reportIds = batch, deletedAt = now)
            }
        }
    }

    override suspend fun updateReportsType(reportIds: List<Long>, targetTypeId: Long?) {
        if (reportIds.isEmpty()) return
        database.withTransaction {
            reportIds.distinct().chunked(500).forEach { batch ->
                reportDao.updateTypeForIds(reportIds = batch, targetTypeId = targetTypeId)
            }
        }
    }

    override suspend fun updateReportsSource(reportIds: List<Long>, targetSourceId: Long?) {
        if (reportIds.isEmpty()) return
        database.withTransaction {
            reportIds.distinct().chunked(500).forEach { batch ->
                reportDao.updateSourceForIds(reportIds = batch, targetSourceId = targetSourceId)
            }
        }
    }

    override suspend fun updateReportsPrimarySource(reportIds: List<Long>, targetPrimarySourceId: Long?) {
        if (reportIds.isEmpty()) return
        database.withTransaction {
            reportIds.distinct().chunked(500).forEach { batch ->
                reportDao.updatePrimarySourceForIds(reportIds = batch, targetPrimarySourceId = targetPrimarySourceId)
            }
        }
    }

    override suspend fun updateReportsClassification(reportIds: List<Long>, targetClassificationId: Long?) {
        if (reportIds.isEmpty()) return
        database.withTransaction {
            reportIds.distinct().chunked(500).forEach { batch ->
                reportDao.updateClassificationForIds(reportIds = batch, targetClassificationId = targetClassificationId)
            }
        }
    }

    override suspend fun getReportsByIds(reportIds: List<Long>): List<ReportWithDetails> {
        if (reportIds.isEmpty()) return emptyList()
        return reportIds.distinct().chunked(500).flatMap { batch ->
            reportDao.getByIds(batch).map { it.toDomain() }
        }.sortedWith(compareByDescending<ReportWithDetails> { it.report.reportDate }.thenByDescending { it.report.id })
    }

    override suspend fun restoreReport(reportId: Long) {
        reportDao.restoreById(reportId)
    }

    override suspend fun permanentlyDeleteReport(reportId: Long) {
        val pathsToDelete = database.withTransaction {
            val paths = attachmentDao.getByReportId(reportId).map { it.filePath }
            reportDao.deleteById(reportId)
            paths
        }
        attachmentStorage.deleteFiles(pathsToDelete)
    }

    override suspend fun emptyTrash() {
        val pathsToDelete = database.withTransaction {
            val paths = reportDao.getTrashedAttachmentPaths()
            reportDao.deleteAllTrashed()
            paths
        }
        attachmentStorage.deleteFiles(pathsToDelete)
    }
}
