package com.example.balaghat_app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AutoBackupRunResult {
    data class Created(val reportCount: Int, val fileName: String, val prunedOldCount: Int) : AutoBackupRunResult
    data object SkippedNoChanges : AutoBackupRunResult
    data object NoFolderConfigured : AutoBackupRunResult
    data class Failed(val error: Throwable) : AutoBackupRunResult
}

private data class SafBackupEntry(
    val documentUri: Uri,
    val displayName: String,
    val lastModified: Long
)

/**
 * Executes automatic backup creation into a persisted Storage Access Framework (SAF) folder URI
 * and enforces the configured retention limit by pruning the oldest auto-backup archives.
 */
@Singleton
class AutoBackupRunner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val backupManager: BackupManager,
    private val preferencesRepository: PreferencesRepository
) {

    fun resolveFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return treeUri.lastPathSegment.orEmpty().ifBlank { "Selected folder" }
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val fromCursor = runCatching {
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull()
        if (fromCursor != null) return fromCursor
        val segment = docId.substringAfter(':', docId).substringAfterLast('/')
        return segment.ifBlank { docId }
    }

    suspend fun runAutoBackup(force: Boolean): AutoBackupRunResult = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesRepository.preferences.first()
            val rawUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }
                ?: return@withContext AutoBackupRunResult.NoFolderConfigured
            val treeUri = Uri.parse(rawUri)
            val hasWritePermission = context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == treeUri && perm.isWritePermission
            }
            if (!hasWritePermission) {
                return@withContext AutoBackupRunResult.NoFolderConfigured
            }

            if (!force && !prefs.lastBackupFingerprint.isNullOrBlank()) {
                val currentFingerprint = backupManager.computeDatabaseFingerprint()
                if (currentFingerprint == prefs.lastBackupFingerprint) {
                    return@withContext AutoBackupRunResult.SkippedNoChanges
                }
            }

            val stamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)
            )
            val fileName = "${AUTO_BACKUP_PREFIX}$stamp.zip"
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val createdDocUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                "application/zip",
                fileName
            ) ?: error("Could not create document inside selected folder")

            val result = try {
                backupManager.exportBackup(
                    destinationUri = createdDocUri,
                    options = BackupExportOptions(
                        includeAttachments = prefs.autoBackupIncludeAttachments,
                        includeTrash = true,
                        includePreferences = true,
                        encryptionPassword = null
                    )
                )
            } catch (t: Throwable) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, createdDocUri) }
                throw t
            }

            val pruned = pruneOldBackups(
                treeUri = treeUri,
                retentionLimit = prefs.autoBackupRetentionCount
            )
            AutoBackupRunResult.Created(
                reportCount = result.reportCount,
                fileName = fileName,
                prunedOldCount = pruned
            )
        }.getOrElse { error ->
            AutoBackupRunResult.Failed(error)
        }
    }

    private fun pruneOldBackups(treeUri: Uri, retentionLimit: Int): Int {
        if (retentionLimit <= 0) return 0
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        val entries = mutableListOf<SafBackupEntry>()
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val mod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                if (name.startsWith(AUTO_BACKUP_PREFIX) && name.endsWith(".zip", ignoreCase = true)) {
                    entries.add(
                        SafBackupEntry(
                            documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                            displayName = name,
                            lastModified = mod
                        )
                    )
                }
            }
        }

        if (entries.size <= retentionLimit) return 0
        val toDelete = entries
            .sortedWith(compareByDescending<SafBackupEntry> { it.lastModified }.thenByDescending { it.displayName })
            .drop(retentionLimit)

        var deletedCount = 0
        toDelete.forEach { oldEntry ->
            val deleted = runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, oldEntry.documentUri)
            }.getOrDefault(false)
            if (deleted) deletedCount++
        }
        return deletedCount
    }

    companion object {
        const val AUTO_BACKUP_PREFIX = "balaghat_auto_"
    }
}
