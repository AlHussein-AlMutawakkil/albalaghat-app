package com.example.balaghat_app.data.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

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

    fun copyUriToInternalStorage(uri: Uri, fallbackExtension: String): String {
        val displayName = resolveFileName(uri)
        val sanitizedExt = extractExtension(displayName).ifBlank { fallbackExtension.trimStart('.') }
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
        return targetFile.absolutePath
    }

    fun copyFileToInternalStorage(sourceFile: File): String {
        val ext = sourceFile.extension
        val fileName = if (ext.isNotBlank()) "${UUID.randomUUID()}.$ext" else UUID.randomUUID().toString()
        val targetFile = File(attachmentsDir, fileName)
        sourceFile.inputStream().use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return targetFile.absolutePath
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
