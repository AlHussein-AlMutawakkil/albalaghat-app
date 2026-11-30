package com.example.balaghat_app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.balaghat_app.BuildConfig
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
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AutoCoordinateExtractionMode
import com.example.balaghat_app.domain.model.InsertDateFormat
import com.example.balaghat_app.domain.model.InsertTimeFormat
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.ThemeMode
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.time.DayOfWeek
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class BackupExportOptions(
    val includeAttachments: Boolean = true,
    val includeTrash: Boolean = true,
    val includePreferences: Boolean = true,
    val encryptionPassword: String? = null
)

enum class BackupRestoreMode {
    REPLACE,
    MERGE
}

enum class BackupProgressStep {
    PREPARING,
    WRITING_MANIFEST,
    PROCESSING_ATTACHMENTS,
    ENCRYPTING,
    DECRYPTING,
    VERIFYING,
    RESTORING_DATABASE,
    FINALIZING
}

data class BackupProgress(
    val step: BackupProgressStep,
    val fraction: Float,
    val completedItems: Int = 0,
    val totalItems: Int = 0
)

data class BackupPreview(
    val formatVersion: Int,
    val createdAt: Long?,
    val appVersionName: String?,
    val activeReportsCount: Int,
    val trashedReportsCount: Int,
    val typesCount: Int,
    val sourcesCount: Int,
    val locationsCount: Int,
    val attachmentsCount: Int,
    val totalAttachmentsBytes: Long,
    val includesPreferences: Boolean,
    val missingOrCorruptedFilesCount: Int,
    val archiveSizeBytes: Long
) {
    val totalReportsCount: Int get() = activeReportsCount + trashedReportsCount
    val isIntegrityValid: Boolean get() = missingOrCorruptedFilesCount == 0
}

data class BackupInspectionResult(
    val isEncrypted: Boolean,
    val needsPassword: Boolean,
    val preview: BackupPreview?
)

data class BackupExportResult(
    val reportCount: Int,
    val archiveSizeBytes: Long,
    val createdAtMillis: Long,
    val fingerprint: String
)

data class BackupRestoreResult(
    val restoredReportsCount: Int,
    val skippedDuplicatesCount: Int,
    val restoredAttachmentsCount: Int
)

private class CountingOutputStream(out: OutputStream) : FilterOutputStream(out) {
    var bytesWritten: Long = 0L
        private set

    override fun write(b: Int) {
        out.write(b)
        bytesWritten++
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        out.write(b, off, len)
        bytesWritten += len.toLong()
    }
}

@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: BalaghatDatabase,
    private val typeDao: TypeDao,
    private val sourceDao: SourceDao,
    private val reportDao: ReportDao,
    private val locationDao: LocationDao,
    private val attachmentDao: AttachmentDao,
    private val attachmentStorage: AttachmentStorageManager,
    private val preferencesRepository: PreferencesRepository
) {

    suspend fun computeDatabaseFingerprint(): String = withContext(Dispatchers.IO) {
        val types = typeDao.getAll()
        val sources = sourceDao.getAll()
        val reports = reportDao.observeAllIncludingTrashed().first()
        val digest = MessageDigest.getInstance("SHA-256")
        val summary = buildString {
            append("t=").append(types.size)
            types.forEach { append(';').append(it.id).append(':').append(it.name).append(':').append(it.color) }
            append("|s=").append(sources.size)
            sources.forEach { append(';').append(it.id).append(':').append(it.name).append(':').append(it.color) }
            append("|r=").append(reports.size)
            reports.forEach { item ->
                append(';').append(item.report.id)
                    .append(':').append(item.report.typeId)
                    .append(':').append(item.report.sourceId)
                    .append(':').append(item.report.reportDate)
                    .append(':').append(item.report.deletedAt)
                    .append(':').append(item.report.title.hashCode())
                    .append(':').append(item.report.description.hashCode())
                    .append(':').append(item.locations.size)
                    .append(':').append(item.attachments.size)
            }
        }
        digest.digest(summary.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    suspend fun exportBackup(
        destinationUri: Uri,
        options: BackupExportOptions = BackupExportOptions(),
        onProgress: (BackupProgress) -> Unit = {}
    ): BackupExportResult = withContext(Dispatchers.IO) {
        onProgress(BackupProgress(BackupProgressStep.PREPARING, 0.05f))
        val createdAt = System.currentTimeMillis()
        val types = typeDao.getAll()
        val sources = sourceDao.getAll()
        val allReports = reportDao.observeAllIncludingTrashed().first()
        val selectedReports = if (options.includeTrash) {
            allReports
        } else {
            allReports.filter { it.report.deletedAt == null }
        }
        val prefsRecord = if (options.includePreferences) {
            val prefs = preferencesRepository.preferences.first()
            BackupPreferencesRecord(
                themeMode = prefs.themeMode.name,
                language = prefs.language.tag,
                weekStartDay = prefs.weekStartDay.value,
                untitledDisplayMode = prefs.untitledDisplayMode.name,
                insertTimeFormat = prefs.insertTimeFormat.name,
                insertDateFormat = prefs.insertDateFormat.name,
                coordinateExtractionMode = prefs.coordinateExtractionMode.name
            )
        } else {
            null
        }

        val attachmentFiles = if (options.includeAttachments) {
            selectedReports
                .flatMap { it.attachments }
                .map { File(it.filePath) }
                .filter { it.exists() && it.isFile }
                .distinctBy { it.name }
        } else {
            emptyList()
        }

        val checksumByFileName = hashAttachmentsWithProgress(attachmentFiles) { done, total ->
            val progressFrac = if (total > 0) 0.1f + 0.35f * (done.toFloat() / total) else 0.4f
            onProgress(
                BackupProgress(
                    step = BackupProgressStep.VERIFYING,
                    fraction = progressFrac,
                    completedItems = done,
                    totalItems = total
                )
            )
        }

        val payload = BackupPayload(
            version = BackupPayload.CURRENT_FORMAT_VERSION,
            createdAt = createdAt,
            appVersionName = BuildConfig.VERSION_NAME,
            types = types.map { t ->
                BackupTypeRecord(id = t.id, name = t.name, color = t.color)
            },
            sources = sources.map { s ->
                BackupSourceRecord(id = s.id, name = s.name, color = s.color)
            },
            reports = selectedReports.map { r ->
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
            locations = selectedReports.flatMap { r ->
                r.locations.map { l ->
                    BackupLocationRecord(
                        id = l.id,
                        reportId = l.reportId,
                        latitude = l.latitude,
                        longitude = l.longitude,
                        name = l.name,
                        formatKind = l.formatKind,
                        formattedText = l.formattedText
                    )
                }
            },
            attachments = if (options.includeAttachments) {
                selectedReports.flatMap { r ->
                    r.attachments.map { a ->
                        val fname = File(a.filePath).name
                        BackupAttachmentRecord(
                            id = a.id,
                            reportId = a.reportId,
                            fileName = fname,
                            kind = a.kind,
                            displayName = a.displayName,
                            sizeBytes = a.sizeBytes,
                            sha256 = checksumByFileName[fname]
                        )
                    }
                }
            } else {
                emptyList()
            },
            preferences = prefsRecord
        )

        val bytesWritten = writeArchive(
            payload = payload,
            attachmentFiles = attachmentFiles,
            destinationUri = destinationUri,
            encryptionPassword = options.encryptionPassword?.takeIf { it.isNotEmpty() },
            onProgress = onProgress
        )

        val fingerprint = computeDatabaseFingerprint()
        preferencesRepository.recordLastBackup(
            timestampMillis = createdAt,
            reportCount = selectedReports.size,
            sizeBytes = bytesWritten,
            fingerprint = fingerprint
        )

        onProgress(BackupProgress(BackupProgressStep.FINALIZING, 1f))
        BackupExportResult(
            reportCount = selectedReports.size,
            archiveSizeBytes = bytesWritten,
            createdAtMillis = createdAt,
            fingerprint = fingerprint
        )
    }

    /**
     * Exports a filtered subset of domain reports as a self-contained ZIP archive
     * compatible with [restoreBackup].
     */
    suspend fun exportFilteredReports(
        reports: List<ReportWithDetails>,
        destinationUri: Uri,
        options: BackupExportOptions = BackupExportOptions(includeTrash = false, includePreferences = false),
        onProgress: (BackupProgress) -> Unit = {}
    ): Int = withContext(Dispatchers.IO) {
        onProgress(BackupProgress(BackupProgressStep.PREPARING, 0.05f))
        val usedTypes = reports.map { it.type }.distinctBy { it.id }.sortedBy { it.id }
        val usedSources = reports.mapNotNull { it.source }.distinctBy { it.id }.sortedBy { it.id }
        val attachmentFiles = if (options.includeAttachments) {
            reports
                .flatMap { it.attachments }
                .map { File(it.filePath) }
                .filter { it.exists() && it.isFile }
                .distinctBy { it.name }
        } else {
            emptyList()
        }
        val checksumByFileName = hashAttachmentsWithProgress(attachmentFiles) { done, total ->
            val progressFrac = if (total > 0) 0.1f + 0.3f * (done.toFloat() / total) else 0.4f
            onProgress(
                BackupProgress(
                    step = BackupProgressStep.VERIFYING,
                    fraction = progressFrac,
                    completedItems = done,
                    totalItems = total
                )
            )
        }

        val payload = BackupPayload(
            version = BackupPayload.CURRENT_FORMAT_VERSION,
            createdAt = System.currentTimeMillis(),
            appVersionName = BuildConfig.VERSION_NAME,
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
                        name = l.name,
                        formatKind = l.formatKind.name,
                        formattedText = l.formattedText
                    )
                }
            },
            attachments = if (options.includeAttachments) {
                reports.flatMap { item ->
                    item.attachments.map { a ->
                        val fname = File(a.filePath).name
                        BackupAttachmentRecord(
                            id = a.id,
                            reportId = item.report.id,
                            fileName = fname,
                            kind = a.kind,
                            displayName = a.displayName,
                            sizeBytes = a.sizeBytes,
                            sha256 = checksumByFileName[fname]
                        )
                    }
                }
            } else {
                emptyList()
            }
        )

        writeArchive(
            payload = payload,
            attachmentFiles = attachmentFiles,
            destinationUri = destinationUri,
            encryptionPassword = options.encryptionPassword?.takeIf { it.isNotEmpty() },
            onProgress = onProgress
        )
        reports.size
    }

    suspend fun inspectBackup(
        sourceUri: Uri,
        password: String? = null,
        onProgress: (BackupProgress) -> Unit = {}
    ): BackupInspectionResult = withContext(Dispatchers.IO) {
        onProgress(BackupProgress(BackupProgressStep.PREPARING, 0.1f))
        val rawTempFile = File(context.cacheDir, "inspect_raw_${UUID.randomUUID()}.tmp")
        val plainZipFile = File(context.cacheDir, "inspect_zip_${UUID.randomUUID()}.zip")
        try {
            copyUriToTempFile(sourceUri, rawTempFile)
            val archiveSizeBytes = rawTempFile.length()
            val encrypted = BackupCrypto.isEncryptedFile(rawTempFile)
            if (encrypted && password.isNullOrEmpty()) {
                return@withContext BackupInspectionResult(
                    isEncrypted = true,
                    needsPassword = true,
                    preview = null
                )
            }

            val zipSource = if (encrypted) {
                onProgress(BackupProgress(BackupProgressStep.DECRYPTING, 0.35f))
                BackupCrypto.decryptFileToZip(rawTempFile, plainZipFile, password.orEmpty())
                plainZipFile
            } else {
                rawTempFile
            }

            onProgress(BackupProgress(BackupProgressStep.VERIFYING, 0.6f))
            var manifestJson: String? = null
            val entryHashes = hashMapOf<String, String>()
            val entrySizes = hashMapOf<String, Long>()

            zipSource.inputStream().use { rawIn ->
                ZipInputStream(rawIn).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == MANIFEST_ENTRY -> {
                                    manifestJson = readManifestBounded(zip)
                                }
                                entry.name.startsWith(ATTACHMENTS_PREFIX) -> {
                                    val safeName = File(entry.name.removePrefix(ATTACHMENTS_PREFIX)).name
                                    if (safeName.isNotBlank()) {
                                        val (bytesCount, hash) = digestZipEntryBounded(zip)
                                        entrySizes[safeName] = bytesCount
                                        entryHashes[safeName] = hash
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }

            val rawManifest = manifestJson ?: error("Missing manifest.json in backup archive")
            val payload = BackupJsonCodec.decode(rawManifest)

            var brokenCount = 0
            var totalAttBytes = 0L
            payload.attachments.forEach { rec ->
                val fname = File(rec.fileName).name
                val actualHash = entryHashes[fname]
                val actualSize = entrySizes[fname]
                if (actualHash == null || actualSize == null) {
                    brokenCount++
                } else {
                    totalAttBytes += actualSize
                    if (!rec.sha256.isNullOrBlank() && !rec.sha256.equals(actualHash, ignoreCase = true)) {
                        brokenCount++
                    }
                }
            }

            val activeCount = payload.reports.count { it.deletedAt == null }
            val trashedCount = payload.reports.size - activeCount

            onProgress(BackupProgress(BackupProgressStep.FINALIZING, 1f))
            BackupInspectionResult(
                isEncrypted = encrypted,
                needsPassword = false,
                preview = BackupPreview(
                    formatVersion = payload.version,
                    createdAt = payload.createdAt,
                    appVersionName = payload.appVersionName,
                    activeReportsCount = activeCount,
                    trashedReportsCount = trashedCount,
                    typesCount = payload.types.size,
                    sourcesCount = payload.sources.size,
                    locationsCount = payload.locations.size,
                    attachmentsCount = payload.attachments.size,
                    totalAttachmentsBytes = totalAttBytes,
                    includesPreferences = payload.preferences != null,
                    missingOrCorruptedFilesCount = brokenCount,
                    archiveSizeBytes = archiveSizeBytes
                )
            )
        } finally {
            rawTempFile.delete()
            plainZipFile.delete()
        }
    }

    suspend fun restoreBackup(
        sourceUri: Uri,
        mode: BackupRestoreMode = BackupRestoreMode.REPLACE,
        password: String? = null,
        restorePreferences: Boolean = false,
        onProgress: (BackupProgress) -> Unit = {}
    ): BackupRestoreResult = withContext(Dispatchers.IO) {
        onProgress(BackupProgress(BackupProgressStep.PREPARING, 0.05f))
        val rawTempFile = File(context.cacheDir, "restore_raw_${UUID.randomUUID()}.tmp")
        val plainZipFile = File(context.cacheDir, "restore_zip_${UUID.randomUUID()}.zip")
        val stagingDir = File(context.cacheDir, "restore_staging_${UUID.randomUUID()}").apply { mkdirs() }
        val rollbackDir = File(context.cacheDir, "restore_rollback_${UUID.randomUUID()}")

        try {
            copyUriToTempFile(sourceUri, rawTempFile)
            val encrypted = BackupCrypto.isEncryptedFile(rawTempFile)
            val zipSource = if (encrypted) {
                if (password.isNullOrEmpty()) throw BackupInvalidPasswordException()
                onProgress(BackupProgress(BackupProgressStep.DECRYPTING, 0.18f))
                BackupCrypto.decryptFileToZip(rawTempFile, plainZipFile, password)
                plainZipFile
            } else {
                rawTempFile
            }

            var manifestJson: String? = null
            onProgress(BackupProgress(BackupProgressStep.PROCESSING_ATTACHMENTS, 0.30f))
            zipSource.inputStream().use { rawIn ->
                ZipInputStream(rawIn).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            when {
                                entry.name == MANIFEST_ENTRY -> {
                                    manifestJson = readManifestBounded(zip)
                                }
                                entry.name.startsWith(ATTACHMENTS_PREFIX) -> {
                                    val safeFileName = File(entry.name.removePrefix(ATTACHMENTS_PREFIX)).name
                                    if (safeFileName.isNotBlank()) {
                                        val stagedFile = File(stagingDir, safeFileName)
                                        if (stagedFile.canonicalPath.startsWith(stagingDir.canonicalPath)) {
                                            copyZipEntryBounded(zip, stagedFile)
                                        }
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }

            onProgress(BackupProgress(BackupProgressStep.VERIFYING, 0.55f))
            val rawManifest = manifestJson ?: error("Missing manifest.json in backup ZIP")
            val payload = BackupJsonCodec.decode(rawManifest)

            // Verify checksums for attachments that have SHA-256 digests recorded
            payload.attachments.forEach { rec ->
                val expectedSha = rec.sha256?.takeIf { it.isNotBlank() } ?: return@forEach
                val stagedFile = File(stagingDir, File(rec.fileName).name)
                if (stagedFile.exists()) {
                    val actualSha = BackupCrypto.sha256Hex(stagedFile)
                    if (!expectedSha.equals(actualSha, ignoreCase = true)) {
                        error("Attachment checksum mismatch for ${rec.fileName}")
                    }
                }
            }

            onProgress(BackupProgress(BackupProgressStep.RESTORING_DATABASE, 0.72f))
            val result = when (mode) {
                BackupRestoreMode.REPLACE -> executeAtomicReplaceRestore(
                    payload = payload,
                    stagingDir = stagingDir,
                    rollbackDir = rollbackDir
                )
                BackupRestoreMode.MERGE -> executeSmartMergeRestore(
                    payload = payload,
                    stagingDir = stagingDir
                )
            }

            if (restorePreferences && payload.preferences != null) {
                applyRestoredPreferences(payload.preferences)
            }

            onProgress(BackupProgress(BackupProgressStep.FINALIZING, 1f))
            result
        } finally {
            rawTempFile.delete()
            plainZipFile.delete()
            stagingDir.deleteRecursively()
            rollbackDir.deleteRecursively()
        }
    }

    private suspend fun executeAtomicReplaceRestore(
        payload: BackupPayload,
        stagingDir: File,
        rollbackDir: File
    ): BackupRestoreResult {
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

        // Move existing attachments to rollbackDir before replacing DB + files
        rollbackDir.mkdirs()
        destDir.listFiles()?.forEach { existing ->
            if (existing.isFile) {
                moveOrCopyFile(existing, File(rollbackDir, existing.name))
            }
        }

        try {
            var copiedAttachmentsCount = 0
            stagingDir.listFiles()?.forEach { staged ->
                if (staged.isFile) {
                    val destFile = File(destDir, staged.name)
                    staged.inputStream().use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    copiedAttachmentsCount++
                }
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
                    payload.locations.map { l ->
                        LocationEntity(
                            id = l.id,
                            reportId = l.reportId,
                            latitude = l.latitude,
                            longitude = l.longitude,
                            name = l.name,
                            formatKind = l.formatKind,
                            formattedText = l.formattedText
                        )
                    }.chunked(100).forEach { batch ->
                        locationDao.insertAll(batch)
                    }
                }
                if (restoredAttachments.isNotEmpty()) {
                    attachmentDao.insertAll(restoredAttachments)
                }
            }

            return BackupRestoreResult(
                restoredReportsCount = payload.reports.size,
                skippedDuplicatesCount = 0,
                restoredAttachmentsCount = copiedAttachmentsCount
            )
        } catch (t: Throwable) {
            // Rollback files back into attachmentsDir if transaction or copy failed
            attachmentStorage.clearAllAttachments()
            rollbackDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile) {
                    runCatching { moveOrCopyFile(oldFile, File(destDir, oldFile.name)) }
                }
            }
            throw t
        }
    }

    private suspend fun executeSmartMergeRestore(
        payload: BackupPayload,
        stagingDir: File
    ): BackupRestoreResult {
        val destDir = attachmentStorage.attachmentsDir
        val newlyCreatedFiles = mutableListOf<File>()

        try {
            val existingTypes = typeDao.getAll()
            val existingSources = sourceDao.getAll()
            val existingReports = reportDao.observeAllIncludingTrashed().first()

            val existingSignatures = existingReports.mapTo(HashSet()) { item ->
                Triple(
                    item.report.title.trim(),
                    item.report.description.trim(),
                    item.report.reportDate
                )
            }

            val locationsByOldReportId = payload.locations.groupBy { it.reportId }
            val attachmentsByOldReportId = payload.attachments.groupBy { it.reportId }

            var restoredCount = 0
            var skippedCount = 0
            var copiedAttachmentsCount = 0

            database.withTransaction {
                val typeByNormalizedName = existingTypes.associateBy { it.name.trim().lowercase() }.toMutableMap()
                val typeIdMap = mutableMapOf<Long, Long>()
                for (rec in payload.types) {
                    val key = rec.name.trim().lowercase()
                    val existing = typeByNormalizedName[key]
                    if (existing != null) {
                        typeIdMap[rec.id] = existing.id
                    } else {
                        val insertedId = typeDao.insert(
                            ReportTypeEntity(id = 0L, name = rec.name.trim(), color = rec.color)
                        )
                        val entity = ReportTypeEntity(id = insertedId, name = rec.name.trim(), color = rec.color)
                        typeByNormalizedName[key] = entity
                        typeIdMap[rec.id] = insertedId
                    }
                }
                val fallbackTypeId = existingTypes.firstOrNull()?.id
                    ?: typeIdMap.values.firstOrNull()
                    ?: typeDao.insert(
                        ReportTypeEntity(
                            id = 0L,
                            name = BalaghatDatabase.DEFAULT_TYPE_NAMES.first(),
                            color = null
                        )
                    )

                val sourceByNormalizedName = existingSources.associateBy { it.name.trim().lowercase() }.toMutableMap()
                val sourceIdMap = mutableMapOf<Long, Long>()
                for (rec in payload.sources) {
                    val key = rec.name.trim().lowercase()
                    val existing = sourceByNormalizedName[key]
                    if (existing != null) {
                        sourceIdMap[rec.id] = existing.id
                    } else {
                        val insertedId = sourceDao.insert(
                            ReportSourceEntity(id = 0L, name = rec.name.trim(), color = rec.color)
                        )
                        val entity = ReportSourceEntity(id = insertedId, name = rec.name.trim(), color = rec.color)
                        sourceByNormalizedName[key] = entity
                        sourceIdMap[rec.id] = insertedId
                    }
                }

                for (r in payload.reports) {
                    val sig = Triple(r.title.trim(), r.description.trim(), r.reportDate)
                    if (!existingSignatures.add(sig)) {
                        skippedCount++
                        continue
                    }

                    val mappedTypeId = typeIdMap[r.typeId] ?: fallbackTypeId
                    val mappedSourceId = r.sourceId?.let { sourceIdMap[it] }
                    val newReportId = reportDao.insert(
                        ReportEntity(
                            id = 0L,
                            typeId = mappedTypeId,
                            sourceId = mappedSourceId,
                            title = r.title,
                            description = r.description,
                            reportDate = r.reportDate,
                            deletedAt = r.deletedAt
                        )
                    )

                    val locs = locationsByOldReportId[r.id].orEmpty().map { l ->
                        LocationEntity(
                            id = 0L,
                            reportId = newReportId,
                            latitude = l.latitude,
                            longitude = l.longitude,
                            name = l.name,
                            formatKind = l.formatKind,
                            formattedText = l.formattedText
                        )
                    }
                    if (locs.isNotEmpty()) {
                        locs.chunked(100).forEach { batch ->
                            locationDao.insertAll(batch)
                        }
                    }

                    val atts = attachmentsByOldReportId[r.id].orEmpty().map { a ->
                        val origName = File(a.fileName).name
                        val stagedFile = File(stagingDir, origName)
                        val ext = stagedFile.extension.ifBlank { File(origName).extension }
                        val newFileName = if (ext.isNotBlank()) {
                            "${UUID.randomUUID()}.$ext"
                        } else {
                            UUID.randomUUID().toString()
                        }
                        val targetFile = File(destDir, newFileName)
                        var size = a.sizeBytes
                        if (stagedFile.exists() && stagedFile.isFile) {
                            stagedFile.inputStream().use { input ->
                                targetFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                            newlyCreatedFiles.add(targetFile)
                            size = targetFile.length()
                            copiedAttachmentsCount++
                        }
                        AttachmentEntity(
                            id = 0L,
                            reportId = newReportId,
                            filePath = targetFile.absolutePath,
                            kind = a.kind,
                            displayName = a.displayName ?: origName,
                            sizeBytes = size
                        )
                    }
                    if (atts.isNotEmpty()) {
                        attachmentDao.insertAll(atts)
                    }

                    restoredCount++
                }
            }

            return BackupRestoreResult(
                restoredReportsCount = restoredCount,
                skippedDuplicatesCount = skippedCount,
                restoredAttachmentsCount = copiedAttachmentsCount
            )
        } catch (t: Throwable) {
            newlyCreatedFiles.forEach { file -> runCatching { file.delete() } }
            throw t
        }
    }

    private suspend fun applyRestoredPreferences(record: BackupPreferencesRecord) {
        val theme = ThemeMode.entries.firstOrNull { it.name == record.themeMode } ?: ThemeMode.SYSTEM
        val language = AppLanguage.fromTag(record.language)
        val weekStart = DayOfWeek.entries.firstOrNull { it.value == record.weekStartDay } ?: DayOfWeek.SATURDAY
        val untitled = UntitledDisplayMode.entries.firstOrNull { it.name == record.untitledDisplayMode }
            ?: UntitledDisplayMode.HIDE_TITLE
        val timeFmt = InsertTimeFormat.entries.firstOrNull { it.name == record.insertTimeFormat }
            ?: InsertTimeFormat.NUMERIC_24H
        val dateFmt = InsertDateFormat.entries.firstOrNull { it.name == record.insertDateFormat }
            ?: InsertDateFormat.NUMERIC
        val extractMode = AutoCoordinateExtractionMode.entries.firstOrNull {
            it.name == record.coordinateExtractionMode
        } ?: AutoCoordinateExtractionMode.SUGGEST_CONFIRM

        preferencesRepository.applyRestoredPreferences(
            themeMode = theme,
            language = language,
            weekStartDay = weekStart,
            untitledDisplayMode = untitled,
            insertTimeFormat = timeFmt,
            insertDateFormat = dateFmt,
            coordinateExtractionMode = extractMode
        )
    }

    private fun hashAttachmentsWithProgress(
        files: List<File>,
        onFileHashed: (done: Int, total: Int) -> Unit
    ): Map<String, String> {
        if (files.isEmpty()) return emptyMap()
        val map = HashMap<String, String>(files.size)
        files.forEachIndexed { index, file ->
            map[file.name] = BackupCrypto.sha256Hex(file)
            onFileHashed(index + 1, files.size)
        }
        return map
    }

    private fun writeArchive(
        payload: BackupPayload,
        attachmentFiles: List<File>,
        destinationUri: Uri,
        encryptionPassword: String?,
        onProgress: (BackupProgress) -> Unit
    ): Long {
        val tempPlainZip = File(context.cacheDir, "export_plain_${UUID.randomUUID()}.zip")
        try {
            onProgress(BackupProgress(BackupProgressStep.WRITING_MANIFEST, 0.45f))
            val manifestBytes = BackupJsonCodec.encode(payload).toByteArray(Charsets.UTF_8)
            tempPlainZip.outputStream().use { fileOut ->
                ZipOutputStream(fileOut).use { zip ->
                    zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                    zip.write(manifestBytes)
                    zip.closeEntry()

                    val total = attachmentFiles.size
                    attachmentFiles.forEachIndexed { index, file ->
                        zip.putNextEntry(ZipEntry("$ATTACHMENTS_PREFIX${file.name}"))
                        file.inputStream().use { input ->
                            input.copyTo(zip)
                        }
                        zip.closeEntry()
                        val frac = if (total > 0) 0.50f + 0.35f * ((index + 1).toFloat() / total) else 0.85f
                        onProgress(
                            BackupProgress(
                                step = BackupProgressStep.PROCESSING_ATTACHMENTS,
                                fraction = frac,
                                completedItems = index + 1,
                                totalItems = total
                            )
                        )
                    }
                }
            }

            if (encryptionPassword != null) {
                onProgress(BackupProgress(BackupProgressStep.ENCRYPTING, 0.90f))
            }

            context.contentResolver.openOutputStream(destinationUri)?.use { rawOut ->
                val counting = CountingOutputStream(rawOut)
                if (encryptionPassword != null) {
                    BackupCrypto.encryptFileToStream(tempPlainZip, counting, encryptionPassword)
                } else {
                    tempPlainZip.inputStream().use { input ->
                        input.copyTo(counting)
                    }
                    counting.flush()
                }
                return counting.bytesWritten
            } ?: error("Cannot open output stream for backup archive")
        } finally {
            tempPlainZip.delete()
        }
    }

    private fun copyUriToTempFile(sourceUri: Uri, targetFile: File) {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            targetFile.outputStream().use { out ->
                input.copyTo(out)
            }
        } ?: error("Cannot open backup archive URI")
    }

    private fun readManifestBounded(zip: ZipInputStream): String {
        val buffer = ByteArray(16 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_MANIFEST_BYTES) {
                error("Manifest exceeds safety size limit")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun digestZipEntryBounded(zip: ZipInputStream): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_ENTRY_BYTES) {
                error("Backup entry exceeds maximum supported size")
            }
            digest.update(buffer, 0, read)
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        return total to hex
    }

    private fun copyZipEntryBounded(zip: ZipInputStream, target: File) {
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        target.outputStream().use { out ->
            while (true) {
                val read = zip.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_ENTRY_BYTES) {
                    error("Backup entry exceeds maximum supported size")
                }
                out.write(buffer, 0, read)
            }
        }
    }

    private fun moveOrCopyFile(source: File, dest: File) {
        if (!source.renameTo(dest)) {
            source.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            source.delete()
        }
    }

    companion object {
        const val MANIFEST_ENTRY = "manifest.json"
        const val ATTACHMENTS_PREFIX = "attachments/"
        private const val MAX_MANIFEST_BYTES = 20L * 1024L * 1024L
        private const val MAX_ENTRY_BYTES = 250L * 1024L * 1024L
    }
}
