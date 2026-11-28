package com.example.balaghat_app.data.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class StoredAttachmentInfo(
    val filePath: String,
    val displayName: String,
    val sizeBytes: Long
)

/**
 * Manages app-private attachment storage under `filesDir/attachments` so report files
 * remain self-contained and can be cleanly deleted or backed up in a single ZIP archive.
 */
@Singleton
class AttachmentStorageManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    val attachmentsDir: File
        get() = File(context.filesDir, ATTACHMENTS_FOLDER).apply {
            if (!exists()) mkdirs()
        }

    val cameraTempDir: File
        get() = File(context.cacheDir, CAMERA_TEMP_FOLDER).apply {
            if (!exists()) mkdirs()
        }

    fun createTempCameraFile(): File =
        File(cameraTempDir, "cam_${UUID.randomUUID()}.jpg")

    fun createFileProviderUri(file: File): Uri =
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

    fun copyUriToInternalStorage(uri: Uri, fallbackExtension: String): String =
        copyUriToInternalStorageDetailed(uri, fallbackExtension).filePath

    fun copyUriToInternalStorageDetailed(uri: Uri, fallbackExtension: String): StoredAttachmentInfo {
        val resolvedName = resolveFileName(uri).trim()
        val sanitizedExt = extractExtension(resolvedName).ifBlank { fallbackExtension.trimStart('.') }
        val fileName = if (sanitizedExt.isNotBlank()) {
            "${UUID.randomUUID()}.$sanitizedExt"
        } else {
            UUID.randomUUID().toString()
        }
        val targetFile = File(attachmentsDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open input stream for attachment URI")
        val finalDisplayName = resolvedName.ifBlank {
            if (sanitizedExt.isNotBlank()) "file.$sanitizedExt" else fileName
        }
        return StoredAttachmentInfo(
            filePath = targetFile.absolutePath,
            displayName = finalDisplayName,
            sizeBytes = targetFile.length()
        )
    }

    fun copyFileToInternalStorage(sourceFile: File): String =
        copyFileToInternalStorageDetailed(sourceFile).filePath

    fun copyFileToInternalStorageDetailed(
        sourceFile: File,
        preferredDisplayName: String? = null
    ): StoredAttachmentInfo {
        val ext = sourceFile.extension
        val fileName = if (ext.isNotBlank()) "${UUID.randomUUID()}.$ext" else UUID.randomUUID().toString()
        val targetFile = File(attachmentsDir, fileName)
        sourceFile.inputStream().use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fallbackName = if (ext.isNotBlank()) "IMG_$stamp.$ext" else "IMG_$stamp"
        return StoredAttachmentInfo(
            filePath = targetFile.absolutePath,
            displayName = preferredDisplayName?.takeIf { it.isNotBlank() } ?: fallbackName,
            sizeBytes = targetFile.length()
        )
    }

    fun formatFileSize(sizeBytes: Long?): String? {
        if (sizeBytes == null || sizeBytes < 0L) return null
        return when {
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${(sizeBytes / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
    }

    fun deleteFiles(filePaths: Collection<String>) {
        filePaths.forEach { path ->
            runCatching {
                val file = File(path)
                if (file.exists() && file.canonicalPath.startsWith(attachmentsDir.canonicalPath)) {
                    file.delete()
                }
            }
        }
    }

    fun clearAllAttachments() {
        attachmentsDir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    fun resolveMimeType(filePath: String): String {
        val ext = File(filePath).extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    private fun resolveFileName(uri: Uri): String {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            return cursor.getString(idx).orEmpty()
                        }
                    }
                }
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun extractExtension(name: String): String {
        val dotIndex = name.lastIndexOf('.')
        if (dotIndex < 0 || dotIndex == name.lastIndex) return ""
        return name.substring(dotIndex + 1).filter { it.isLetterOrDigit() }.take(10)
    }

    companion object {
        const val ATTACHMENTS_FOLDER = "attachments"
        const val CAMERA_TEMP_FOLDER = "camera_temp"
    }
}
