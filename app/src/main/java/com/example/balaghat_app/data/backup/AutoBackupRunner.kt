package com.example.balaghat_app.data.backup

import android.net.Uri
import com.example.balaghat_app.domain.model.AutoBackupStatus
import com.example.balaghat_app.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AutoBackupRunResult {
    data class Created(val reportCount: Int, val archiveSizeBytes: Long) : AutoBackupRunResult
    data object SkippedNoChanges : AutoBackupRunResult
    data object NoFolderPermission : AutoBackupRunResult
    data class Failed(val error: Throwable) : AutoBackupRunResult
}

/**
 * Executes incremental backup snapshots into the configured folder (default `Documents/البلاغات`
 * or custom SAF folder) using a deduplicated attachment vault and retention pruning.
 */
@Singleton
class AutoBackupRunner @Inject constructor(
    private val backupManager: BackupManager,
    private val folderStorage: BackupFolderStorage,
    private val keyStore: AutoBackupKeyStore,
    private val preferencesRepository: PreferencesRepository
) {

    fun resolveFolderDisplayName(treeUri: Uri): String =
        folderStorage.resolveFolderDisplayName(treeUri)

    suspend fun runAutoBackup(force: Boolean): AutoBackupRunResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        runCatching {
            val prefs = preferencesRepository.preferences.first()
            val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            if (customUri != null && !folderStorage.hasSafWritePermission(customUri)) {
                preferencesRepository.recordAutoBackupStatus(now, AutoBackupStatus.NO_PERMISSION)
                return@withContext AutoBackupRunResult.NoFolderPermission
            }

            if (!force && !prefs.lastBackupFingerprint.isNullOrBlank()) {
                val currentFingerprint = backupManager.computeDatabaseFingerprint()
                val existingEntries = folderStorage.listBackupEntries()
                if (currentFingerprint == prefs.lastBackupFingerprint && existingEntries.isNotEmpty()) {
                    preferencesRepository.recordAutoBackupStatus(now, AutoBackupStatus.SKIPPED_NO_CHANGES)
                    return@withContext AutoBackupRunResult.SkippedNoChanges
                }
            }

            val password = keyStore.unprotectPassword(prefs.autoBackupEncryptedPassword)
            val result = backupManager.createIncrementalSnapshotInFolder(
                options = BackupExportOptions(
                    includeAttachments = prefs.autoBackupIncludeAttachments,
                    includeTrash = true,
                    includePreferences = true,
                    encryptionPassword = password
                ),
                retentionLimit = prefs.autoBackupRetentionCount,
                autoBackupPassword = password
            )

            preferencesRepository.recordAutoBackupStatus(
                timestampMillis = now,
                status = AutoBackupStatus.CREATED,
                fingerprint = result.fingerprint
            )
            AutoBackupRunResult.Created(
                reportCount = result.reportCount,
                archiveSizeBytes = result.archiveSizeBytes
            )
        }.getOrElse { error ->
            runCatching {
                preferencesRepository.recordAutoBackupStatus(now, AutoBackupStatus.FAILED)
            }
            AutoBackupRunResult.Failed(error)
        }
    }
}
