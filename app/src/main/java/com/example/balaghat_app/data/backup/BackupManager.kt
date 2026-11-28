package com.example.balaghat_app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.AttachmentEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity
import com.example.balaghat_app.data.storage.AttachmentStorageManager
import com.example.balaghat_app.domain.model.ReportWithDetails
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: BalaghatDatabase,
    private val typeDao: TypeDao,
    private val sourceDao: SourceDao,
    private val reportDao: ReportDao,
    private val locationDao: LocationDao,
    private val attachmentDao: AttachmentDao,
    private val attachmentStorage: AttachmentStorageManager
) {

    suspend fun exportBackup(destinationUri: Uri): Int = withContext(Dispatchers.IO) {
        val types = typeDao.getAll()
        val sources = sourceDao.getAll()
        val fullReports = reportDao.observeAllIncludingTrashed().first()
        val payload = BackupPayload(
            types = types.map { t ->
                BackupTypeRecord(id = t.id, name = t.name, color = t.color)
            },
            sources = sources.map { s ->
                BackupSourceRecord(id = s.id, name = s.name, color = s.color)
            },
            reports = fullReports.map { r ->
                BackupReportRecord(
                    id = r.report.id,
                    typeId = r.report.typeId,
                    sourceId = r.report.sourceId,
                    title = r.report.title,
                    description = r.report.description,
                    reportDate = r.report.reportDate,
                    deletedAt = r.report.deletedAt
                )
            },
            locations = fullReports.flatMap { r ->
                r.locations.map { l ->
                    BackupLocationRecord(
                        id = l.id,
                        reportId = l.reportId,
                        latitude = l.latitude,
                        longitude = l.longitude,
                        name = l.name
                    )
                }
            },
            attachments = fullReports.flatMap { r ->
                r.attachments.map { a ->
                    BackupAttachmentRecord(
                        id = a.id,
                        reportId = a.reportId,
                        fileName = File(a.filePath).name,
                        kind = a.kind,
                        displayName = a.displayName,
                        sizeBytes = a.sizeBytes
                    )
                }
            }
        )
        val attachmentFiles = fullReports
            .flatMap { it.attachments }
            .map { File(it.filePath) }
            .filter { it.exists() && it.isFile }
            .distinctBy { it.name }

        writeArchive(payload = payload, attachmentFiles = attachmentFiles, destinationUri = destinationUri)
        fullReports.size
    }

    /**
     * Exports a filtered subset of domain reports as a self-contained ZIP archive
     * compatible with [restoreBackup].
     */
    suspend fun exportFilteredReports(
        reports: List<ReportWithDetails>,
        destinationUri: Uri
    ): Int = withContext(Dispatchers.IO) {
        val usedTypes = reports.map { it.type }.distinctBy { it.id }.sortedBy { it.id }
        val usedSources = reports.mapNotNull { it.source }.distinctBy { it.id }.sortedBy { it.id }
        val payload = BackupPayload(
            types = usedTypes.map { t ->
                BackupTypeRecord(id = t.id, name = t.name, color = t.color)
            },
            sources = usedSources.map { s ->
                BackupSourceRecord(id = s.id, name = s.name, color = s.color)
            },
            reports = reports.map { item ->
                BackupReportRecord(
                    id = item.report.id,
                    typeId = item.report.typeId,
                    sourceId = item.report.sourceId,
                    title = item.report.title,
                    description = item.report.description,
                    reportDate = item.report.reportDate,
                    deletedAt = item.report.deletedAt
                )
            },
            locations = reports.flatMap { item ->
                item.locations.map { l ->
                    BackupLocationRecord(
                        id = l.id,
                        reportId = item.report.id,
                        latitude = l.latitude,
                        longitude = l.longitude,
                        name = l.name
                    )
                }
            },
            attachments = reports.flatMap { item ->
                item.attachments.map { a ->
                    BackupAttachmentRecord(
                        id = a.id,
                        reportId = item.report.id,
                        fileName = File(a.filePath).name,
                        kind = a.kind,
                        displayName = a.displayName,
                        sizeBytes = a.sizeBytes
                    )
                }
            }
        )
        val attachmentFiles = reports
            .flatMap { it.attachments }
            .map { File(it.filePath) }
            .filter { it.exists() && it.isFile }
            .distinctBy { it.name }

        writeArchive(payload = payload, attachmentFiles = attachmentFiles, destinationUri = destinationUri)
        reports.size
    }

    private fun writeArchive(
        payload: BackupPayload,
        attachmentFiles: List<File>,
        destinationUri: Uri
    ) {
        val manifestBytes = BackupJsonCodec.encode(payload).toByteArray(Charsets.UTF_8)
        context.contentResolver.openOutputStream(destinationUri)?.use { rawOut ->
            ZipOutputStream(rawOut).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifestBytes)
                zip.closeEntry()

                attachmentFiles.forEach { file ->
                    zip.putNextEntry(ZipEntry("$ATTACHMENTS_PREFIX${file.name}"))
                    file.inputStream().use { input ->
                        input.copyTo(zip)
                    }
                    zip.closeEntry()
                }
            }
        } ?: error("Cannot open output stream for backup archive")
    }

    suspend fun restoreBackup(sourceUri: Uri): Int = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "restore_staging_${UUID.randomUUID()}").apply {
            mkdirs()
        }
        try {
            var manifestJson: String? = null

            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == MANIFEST_ENTRY -> {
                                    manifestJson = zip.readBytes().toString(Charsets.UTF_8)
                                }
                                entry.name.startsWith(ATTACHMENTS_PREFIX) -> {
                                    val safeFileName = File(entry.name.removePrefix(ATTACHMENTS_PREFIX)).name
                                    if (safeFileName.isNotBlank()) {
                                        val stagedFile = File(stagingDir, safeFileName)
                                        if (stagedFile.canonicalPath.startsWith(stagingDir.canonicalPath)) {
                                            stagedFile.outputStream().use { out ->
                                                zip.copyTo(out)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Cannot open backup ZIP archive")

            val rawManifest = manifestJson ?: error("Missing manifest.json in backup ZIP")
            val payload = BackupJsonCodec.decode(rawManifest)

            val typesToRestore = if (payload.types.isEmpty()) {
                BalaghatDatabase.DEFAULT_TYPE_NAMES.mapIndexed { idx, name ->
                    ReportTypeEntity(id = (idx + 1).toLong(), name = name, color = null)
                }
            } else {
                payload.types.map { ReportTypeEntity(id = it.id, name = it.name, color = it.color) }
            }

            val sourcesToRestore = if (payload.sources.isEmpty()) {
                BalaghatDatabase.DEFAULT_SOURCE_NAMES.mapIndexed { idx, name ->
                    ReportSourceEntity(id = (idx + 1).toLong(), name = name, color = null)
                }
            } else {
                payload.sources.map { ReportSourceEntity(id = it.id, name = it.name, color = it.color) }
            }

            val destDir = attachmentStorage.attachmentsDir
            val restoredAttachments = payload.attachments.map { rec ->
                val targetFile = File(destDir, File(rec.fileName).name)
                AttachmentEntity(
                    id = rec.id,
                    reportId = rec.reportId,
                    filePath = targetFile.absolutePath,
                    kind = rec.kind,
                    displayName = rec.displayName,
                    sizeBytes = rec.sizeBytes
                )
            }

            database.withTransaction {
                attachmentDao.deleteAll()
                locationDao.deleteAll()
                reportDao.deleteAll()
                sourceDao.deleteAll()
                typeDao.deleteAll()

                typeDao.insertAll(typesToRestore)
                sourceDao.insertAll(sourcesToRestore)
                payload.reports.forEach { r ->
                    reportDao.insert(
                        ReportEntity(
                            id = r.id,
                            typeId = r.typeId,
                            sourceId = r.sourceId,
                            title = r.title,
                            description = r.description,
                            reportDate = r.reportDate,
                            deletedAt = r.deletedAt
                        )
                    )
                }
                if (payload.locations.isNotEmpty()) {
                    locationDao.insertAll(
                        payload.locations.map { l ->
                            LocationEntity(
                                id = l.id,
                                reportId = l.reportId,
                                latitude = l.latitude,
                                longitude = l.longitude,
                                name = l.name
                            )
                        }
                    )
                }
                if (restoredAttachments.isNotEmpty()) {
                    attachmentDao.insertAll(restoredAttachments)
                }
            }

            attachmentStorage.clearAllAttachments()
            stagingDir.listFiles()?.forEach { staged ->
                if (staged.isFile) {
                    val destFile = File(destDir, staged.name)
                    staged.inputStream().use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }

            payload.reports.size
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    companion object {
        const val MANIFEST_ENTRY = "manifest.json"
        const val ATTACHMENTS_PREFIX = "attachments/"
    }
}
