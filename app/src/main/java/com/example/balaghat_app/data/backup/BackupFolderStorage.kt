package com.example.balaghat_app.data.backup

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.balaghat_app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

data class BackupPathInfo(
    val isCustomFolder: Boolean,
    val displayName: String,
    val readablePath: String,
    val isWritable: Boolean,
    val needsPermissionRegrant: Boolean,
    val snapshotsCount: Int,
    val vaultFilesCount: Int,
    val snapshotsBytes: Long,
    val vaultBytes: Long,
    val totalBytes: Long,
    val latestSnapshotTimestampMillis: Long?
)

data class FolderBackupEntry(
    val id: String,
    val fileName: String,
    val isLegacyZip: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

data class IncrementalFolderWriteResult(
    val snapshotEntry: FolderBackupEntry,
    val copiedAttachmentsCount: Int,
    val reusedAttachmentsCount: Int,
    val prunedSnapshotsCount: Int,
    val prunedVaultFilesCount: Int
)

private data class VaultFileRef(
    val sha256: String,
    val sizeBytes: Long,
    val uriOrPath: String
)

/**
 * Manages the active backup folder, defaulting automatically to `Documents/البلاغات`
 * while seamlessly supporting any custom SAF folder selected by the user.
 *
 * Inside the folder:
 * - Lightweight snapshots live at root (`balaghat_snap_*.bgsnap`, plus reading legacy `balaghat_auto_*.zip`)
 * - Deduplicated, gallery-hidden attachment blobs live under `Vault/<sha256>.bgf`
 */
@Singleton
class BackupFolderStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository
) {

    fun resolveFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return treeUri.lastPathSegment.orEmpty().ifBlank { DEFAULT_FOLDER_NAME }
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

    fun resolveReadableSafPath(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (docId.isNullOrBlank()) return resolveFolderDisplayName(treeUri)
        val storagePrefix = docId.substringBefore(':', "")
        val relPath = docId.substringAfter(':', docId).trim('/')
        return when {
            storagePrefix.equals("primary", ignoreCase = true) && relPath.isNotBlank() ->
                "$relPath/"
            relPath.isNotBlank() ->
                "${resolveFolderDisplayName(treeUri)} ($relPath)"
            else ->
                resolveFolderDisplayName(treeUri)
        }
    }

    suspend fun inspectPathDetails(): BackupPathInfo = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        if (customUri != null) {
            inspectSafPathDetails(customUri, prefs.autoBackupFolderLabel)
        } else {
            inspectDefaultPathDetails()
        }
    }

    suspend fun listBackupEntries(): List<FolderBackupEntry> = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val entries = if (customUri != null && hasSafWritePermission(customUri)) {
            listSafSnapshots(customUri)
        } else if (customUri == null) {
            listDefaultSnapshots()
        } else {
            emptyList()
        }
        entries.sortedWith(
            compareByDescending<FolderBackupEntry> { it.lastModifiedMillis }
                .thenByDescending { it.fileName }
        )
    }

    suspend fun readEntryBytes(entry: FolderBackupEntry): ByteArray = withContext(Dispatchers.IO) {
        openEntryStream(entry)?.use { it.readBytes() }
            ?: error("Cannot read backup entry ${entry.fileName}")
    }

    fun openEntryStream(entry: FolderBackupEntry): InputStream? {
        return if (entry.id.startsWith("content://") || entry.id.startsWith("file://")) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(entry.id)) }.getOrNull()
        } else {
            runCatching { File(entry.id).inputStream() }.getOrNull()
        }
    }

    suspend fun openVaultBlobStream(sha256: String): InputStream? = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val blobs = if (customUri != null && hasSafWritePermission(customUri)) {
            listSafVaultBlobs(customUri)
        } else if (customUri == null) {
            listDefaultVaultBlobs()
        } else {
            emptyList()
        }
        val found = blobs.firstOrNull { it.sha256.equals(sha256, ignoreCase = true) }
            ?: return@withContext null
        if (found.uriOrPath.startsWith("content://") || found.uriOrPath.startsWith("file://")) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(found.uriOrPath)) }.getOrNull()
        } else {
            runCatching { File(found.uriOrPath).inputStream() }.getOrNull()
        }
    }

    suspend fun existingVaultHashes(): Set<String> = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val blobs = if (customUri != null && hasSafWritePermission(customUri)) {
            listSafVaultBlobs(customUri)
        } else if (customUri == null) {
            listDefaultVaultBlobs()
        } else {
            emptyList()
        }
        blobs.mapTo(HashSet()) { it.sha256.lowercase() }
    }

    suspend fun writeIncrementalSnapshot(
        snapshotFileName: String,
        snapshotBytes: ByteArray,
        attachmentsBySha: Map<String, File>,
        encryptionPassword: String?,
        retentionLimit: Int,
        resolveRetainedRequiredHashes: (retainedEntries: List<FolderBackupEntry>) -> Set<String>?
    ): IncrementalFolderWriteResult = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        if (customUri != null && !hasSafWritePermission(customUri)) {
            throw SecurityException("Missing persisted write permission for backup folder")
        }

        val existingVault = if (customUri != null) {
            listSafVaultBlobs(customUri).associateBy { it.sha256.lowercase() }
        } else {
            listDefaultVaultBlobs().associateBy { it.sha256.lowercase() }
        }

        var copiedCount = 0
        var reusedCount = 0
        attachmentsBySha.forEach { (rawSha, sourceFile) ->
            val sha = rawSha.lowercase()
            if (existingVault.containsKey(sha)) {
                reusedCount++
            } else {
                if (customUri != null) {
                    writeSafVaultBlob(customUri, sha, sourceFile, encryptionPassword)
                } else {
                    writeDefaultVaultBlob(sha, sourceFile, encryptionPassword)
                }
                copiedCount++
            }
        }

        val createdEntry = if (customUri != null) {
            writeSafSnapshot(customUri, snapshotFileName, snapshotBytes)
        } else {
            writeDefaultSnapshot(snapshotFileName, snapshotBytes)
        }

        val allEntries = if (customUri != null) {
            listSafSnapshots(customUri)
        } else {
            listDefaultSnapshots()
        }.sortedWith(
            compareByDescending<FolderBackupEntry> { it.lastModifiedMillis }
                .thenByDescending { it.fileName }
        )

        var prunedSnapshots = 0
        val toKeep: List<FolderBackupEntry>
        if (retentionLimit > 0 && allEntries.size > retentionLimit) {
            toKeep = allEntries.take(retentionLimit)
            val toDelete = allEntries.drop(retentionLimit)
            toDelete.forEach { oldEntry ->
                if (deleteRawEntry(oldEntry)) prunedSnapshots++
            }
        } else {
            toKeep = allEntries
        }

        var prunedVault = 0
        val requiredHashes = resolveRetainedRequiredHashes(toKeep)
        if (requiredHashes != null) {
            val currentVault = if (customUri != null) {
                listSafVaultBlobs(customUri)
            } else {
                listDefaultVaultBlobs()
            }
            currentVault.forEach { blob ->
                if (blob.sha256.lowercase() !in requiredHashes) {
                    if (deleteRawUriOrFile(blob.uriOrPath)) {
                        prunedVault++
                    }
                }
            }
        }

        IncrementalFolderWriteResult(
            snapshotEntry = createdEntry,
            copiedAttachmentsCount = copiedCount,
            reusedAttachmentsCount = reusedCount,
            prunedSnapshotsCount = prunedSnapshots,
            prunedVaultFilesCount = prunedVault
        )
    }

    suspend fun deleteSnapshotAndCleanup(
        entry: FolderBackupEntry,
        resolveRetainedRequiredHashes: (remainingEntries: List<FolderBackupEntry>) -> Set<String>?
    ): Boolean = withContext(Dispatchers.IO) {
        val deleted = deleteRawEntry(entry)
        if (!deleted) return@withContext false

        val prefs = preferencesRepository.preferences.first()
        val customUri = prefs.autoBackupFolderUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val remaining = listBackupEntries()
        val requiredHashes = resolveRetainedRequiredHashes(remaining)
        if (requiredHashes != null) {
            val currentVault = if (customUri != null && hasSafWritePermission(customUri)) {
                listSafVaultBlobs(customUri)
            } else if (customUri == null) {
                listDefaultVaultBlobs()
            } else {
                emptyList()
            }
            currentVault.forEach { blob ->
                if (blob.sha256.lowercase() !in requiredHashes) {
                    deleteRawUriOrFile(blob.uriOrPath)
                }
            }
        }
        true
    }

    // ---- Permission & Folder Checks ----

    fun hasSafWritePermission(treeUri: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isWritePermission && perm.isReadPermission
        }

    // ---- Default Folder Implementation (MediaStore on API 29+, Public/AppExternal File on API 26-28) ----

    private fun inspectDefaultPathDetails(): BackupPathInfo {
        val snapshots = listDefaultSnapshots()
        val vault = listDefaultVaultBlobs()
        val snapsBytes = snapshots.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val vBytes = vault.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val latest = snapshots.maxOfOrNull { it.lastModifiedMillis }?.takeIf { it > 0L }

        val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            DEFAULT_READABLE_PATH
        } else {
            resolveLegacyDefaultDir().absolutePath
        }

        return BackupPathInfo(
            isCustomFolder = false,
            displayName = DEFAULT_DISPLAY_NAME,
            readablePath = readable,
            isWritable = true,
            needsPermissionRegrant = false,
            snapshotsCount = snapshots.size,
            vaultFilesCount = vault.size,
            snapshotsBytes = snapsBytes,
            vaultBytes = vBytes,
            totalBytes = snapsBytes + vBytes,
            latestSnapshotTimestampMillis = latest
        )
    }

    private fun listDefaultSnapshots(): List<FolderBackupEntry> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val dir = resolveLegacyDefaultDir()
            if (!dir.exists()) return emptyList()
            return dir.listFiles().orEmpty()
                .filter { it.isFile && isRecognizedSnapshotFileName(it.name) }
                .map { file ->
                    FolderBackupEntry(
                        id = file.absolutePath,
                        fileName = file.name,
                        isLegacyZip = file.name.endsWith(".zip", ignoreCase = true),
                        sizeBytes = file.length(),
                        lastModifiedMillis = file.lastModified()
                    )
                }
        }

        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("${MEDIASTORE_ROOT_REL.trimEnd('/')}%")
        val results = mutableListOf<FolderBackupEntry>()
        context.contentResolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val modIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
            val relIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val rel = cursor.getString(relIdx).orEmpty().trimEnd('/')
                if (rel != MEDIASTORE_ROOT_REL.trimEnd('/')) continue
                val name = cursor.getString(nameIdx).orEmpty()
                if (!isRecognizedSnapshotFileName(name)) continue
                val id = cursor.getLong(idIdx)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val size = cursor.getLong(sizeIdx)
                val modSec = cursor.getLong(modIdx)
                results.add(
                    FolderBackupEntry(
                        id = contentUri.toString(),
                        fileName = name,
                        isLegacyZip = name.endsWith(".zip", ignoreCase = true),
                        sizeBytes = size,
                        lastModifiedMillis = modSec * 1000L
                    )
                )
            }
        }
        return results
    }

    private fun listDefaultVaultBlobs(): List<VaultFileRef> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val vaultDir = File(resolveLegacyDefaultDir(), VAULT_SUBFOLDER)
            if (!vaultDir.exists()) return emptyList()
            return vaultDir.listFiles().orEmpty()
                .filter { it.isFile && it.name.endsWith(VAULT_EXT, ignoreCase = true) }
                .map { file ->
                    VaultFileRef(
                        sha256 = file.name.removeSuffix(VAULT_EXT).lowercase(),
                        sizeBytes = file.length(),
                        uriOrPath = file.absolutePath
                    )
                }
        }

        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("${MEDIASTORE_VAULT_REL.trimEnd('/')}%")
        val results = mutableListOf<VaultFileRef>()
        context.contentResolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val relIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val rel = cursor.getString(relIdx).orEmpty().trimEnd('/')
                if (rel != MEDIASTORE_VAULT_REL.trimEnd('/')) continue
                val name = cursor.getString(nameIdx).orEmpty()
                if (!name.endsWith(VAULT_EXT, ignoreCase = true)) continue
                val id = cursor.getLong(idIdx)
                val uri = ContentUris.withAppendedId(collection, id)
                results.add(
                    VaultFileRef(
                        sha256 = name.removeSuffix(VAULT_EXT).lowercase(),
                        sizeBytes = cursor.getLong(sizeIdx),
                        uriOrPath = uri.toString()
                    )
                )
            }
        }
        return results
    }

    private fun writeDefaultSnapshot(fileName: String, bytes: ByteArray): FolderBackupEntry {
        val now = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val dir = resolveLegacyDefaultDir().apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeBytes(bytes)
            return FolderBackupEntry(
                id = file.absolutePath,
                fileName = fileName,
                isLegacyZip = false,
                sizeBytes = file.length(),
                lastModifiedMillis = file.lastModified().takeIf { it > 0L } ?: now
            )
        }

        val uri = insertMediaStoreFile(
            relativePath = MEDIASTORE_ROOT_REL,
            displayName = fileName
        ) { out -> out.write(bytes) }
        return FolderBackupEntry(
            id = uri.toString(),
            fileName = fileName,
            isLegacyZip = false,
            sizeBytes = bytes.size.toLong(),
            lastModifiedMillis = now
        )
    }

    private fun writeDefaultVaultBlob(
        sha256: String,
        sourceFile: File,
        encryptionPassword: String?
    ) {
        val fileName = "${sha256.lowercase()}$VAULT_EXT"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val vaultDir = File(resolveLegacyDefaultDir(), VAULT_SUBFOLDER).apply { mkdirs() }
            ensureNomediaFile(vaultDir)
            val target = File(vaultDir, fileName)
            target.outputStream().use { out ->
                BackupVaultCodec.writeVaultBlob(sourceFile, out, encryptionPassword)
            }
            return
        }

        insertMediaStoreFile(
            relativePath = MEDIASTORE_VAULT_REL,
            displayName = fileName
        ) { out ->
            BackupVaultCodec.writeVaultBlob(sourceFile, out, encryptionPassword)
        }
    }

    private fun insertMediaStoreFile(
        relativePath: String,
        displayName: String,
        writer: (java.io.OutputStream) -> Unit
    ): Uri {
        val collection = MediaStore.Files.getContentUri("external")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(collection, values)
            ?: error("Could not create MediaStore entry $displayName")
        try {
            context.contentResolver.openOutputStream(uri, "w")?.use { out ->
                writer(out)
            } ?: error("Cannot open output stream for $displayName")
            val finishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            context.contentResolver.update(uri, finishValues, null, null)
            return uri
        } catch (t: Throwable) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw t
        }
    }

    private fun resolveLegacyDefaultDir(): File {
        val hasWritePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        @Suppress("DEPRECATION")
        val parent = if (hasWritePerm) {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        } else {
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        }
        return File(parent, DEFAULT_FOLDER_NAME)
    }

    private fun ensureNomediaFile(vaultDir: File) {
        runCatching {
            val nomedia = File(vaultDir, ".nomedia")
            if (!nomedia.exists()) nomedia.createNewFile()
        }
    }

    // ---- Custom SAF Tree Folder Implementation ----

    private fun inspectSafPathDetails(treeUri: Uri, cachedLabel: String?): BackupPathInfo {
        val hasPerm = hasSafWritePermission(treeUri)
        val snapshots = if (hasPerm) listSafSnapshots(treeUri) else emptyList()
        val vault = if (hasPerm) listSafVaultBlobs(treeUri) else emptyList()
        val snapsBytes = snapshots.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val vBytes = vault.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val latest = snapshots.maxOfOrNull { it.lastModifiedMillis }?.takeIf { it > 0L }

        return BackupPathInfo(
            isCustomFolder = true,
            displayName = cachedLabel?.takeIf { it.isNotBlank() } ?: resolveFolderDisplayName(treeUri),
            readablePath = resolveReadableSafPath(treeUri),
            isWritable = hasPerm,
            needsPermissionRegrant = !hasPerm,
            snapshotsCount = snapshots.size,
            vaultFilesCount = vault.size,
            snapshotsBytes = snapsBytes,
            vaultBytes = vBytes,
            totalBytes = snapsBytes + vBytes,
            latestSnapshotTimestampMillis = latest
        )
    }

    private fun listSafSnapshots(treeUri: Uri): List<FolderBackupEntry> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        val results = mutableListOf<FolderBackupEntry>()
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                if (!isRecognizedSnapshotFileName(name)) continue
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                results.add(
                    FolderBackupEntry(
                        id = docUri.toString(),
                        fileName = name,
                        isLegacyZip = name.endsWith(".zip", ignoreCase = true),
                        sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L,
                        lastModifiedMillis = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    )
                )
            }
        }
        return results
    }

    private fun findSafVaultDocId(treeUri: Uri): String? {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR && name.equals(VAULT_SUBFOLDER, ignoreCase = true)) {
                    if (idIdx >= 0) return cursor.getString(idIdx)
                }
            }
        }
        return null
    }

    private fun findOrCreateSafVaultDocId(treeUri: Uri): String {
        findSafVaultDocId(treeUri)?.let { return it }
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val createdUri = DocumentsContract.createDocument(
            context.contentResolver,
            parentUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            VAULT_SUBFOLDER
        ) ?: error("Could not create Vault directory in SAF folder")
        val vaultDocId = DocumentsContract.getDocumentId(createdUri)
        runCatching {
            DocumentsContract.createDocument(
                context.contentResolver,
                createdUri,
                "application/octet-stream",
                ".nomedia"
            )
        }
        return vaultDocId
    }

    private fun listSafVaultBlobs(treeUri: Uri): List<VaultFileRef> {
        val vaultDocId = findSafVaultDocId(treeUri) ?: return emptyList()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, vaultDocId)
        val results = mutableListOf<VaultFileRef>()
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                if (!name.endsWith(VAULT_EXT, ignoreCase = true)) continue
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                results.add(
                    VaultFileRef(
                        sha256 = name.removeSuffix(VAULT_EXT).lowercase(),
                        sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L,
                        uriOrPath = docUri.toString()
                    )
                )
            }
        }
        return results
    }

    private fun writeSafSnapshot(treeUri: Uri, fileName: String, bytes: ByteArray): FolderBackupEntry {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val docUri = DocumentsContract.createDocument(
            context.contentResolver,
            parentDocUri,
            "application/octet-stream",
            fileName
        ) ?: error("Could not create snapshot inside selected folder")
        try {
            context.contentResolver.openOutputStream(docUri, "w")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Cannot open output stream for $fileName")
        } catch (t: Throwable) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
            throw t
        }
        val now = System.currentTimeMillis()
        return FolderBackupEntry(
            id = docUri.toString(),
            fileName = fileName,
            isLegacyZip = false,
            sizeBytes = bytes.size.toLong(),
            lastModifiedMillis = now
        )
    }

    private fun writeSafVaultBlob(
        treeUri: Uri,
        sha256: String,
        sourceFile: File,
        encryptionPassword: String?
    ) {
        val vaultDocId = findOrCreateSafVaultDocId(treeUri)
        val vaultDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, vaultDocId)
        val fileName = "${sha256.lowercase()}$VAULT_EXT"
        val docUri = DocumentsContract.createDocument(
            context.contentResolver,
            vaultDocUri,
            "application/octet-stream",
            fileName
        ) ?: error("Could not create vault file $fileName")
        try {
            context.contentResolver.openOutputStream(docUri, "w")?.use { out ->
                BackupVaultCodec.writeVaultBlob(sourceFile, out, encryptionPassword)
            } ?: error("Cannot open output stream for vault file $fileName")
        } catch (t: Throwable) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
            throw t
        }
    }

    private fun deleteRawEntry(entry: FolderBackupEntry): Boolean = deleteRawUriOrFile(entry.id)

    private fun deleteRawUriOrFile(id: String): Boolean {
        return if (id.startsWith("content://") || id.startsWith("file://")) {
            val uri = Uri.parse(id)
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                .getOrElse {
                    runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
                }
        } else {
            runCatching { File(id).delete() }.getOrDefault(false)
        }
    }

    private fun isRecognizedSnapshotFileName(name: String): Boolean =
        (name.startsWith(SNAPSHOT_PREFIX) && name.endsWith(SNAPSHOT_EXT, ignoreCase = true)) ||
            (name.startsWith(LEGACY_AUTO_PREFIX) && name.endsWith(".zip", ignoreCase = true))

    companion object {
        const val DEFAULT_FOLDER_NAME = "البلاغات"
        const val DEFAULT_DISPLAY_NAME = "Documents / البلاغات"
        const val DEFAULT_READABLE_PATH = "Documents/البلاغات"
        const val VAULT_SUBFOLDER = "Vault"
        const val SNAPSHOT_PREFIX = "balaghat_snap_"
        const val SNAPSHOT_EXT = ".bgsnap"
        const val VAULT_EXT = ".bgf"
        const val LEGACY_AUTO_PREFIX = "balaghat_auto_"

        private val MEDIASTORE_ROOT_REL = "${Environment.DIRECTORY_DOCUMENTS}/$DEFAULT_FOLDER_NAME/"
        private val MEDIASTORE_VAULT_REL = "${Environment.DIRECTORY_DOCUMENTS}/$DEFAULT_FOLDER_NAME/$VAULT_SUBFOLDER/"
    }
}
