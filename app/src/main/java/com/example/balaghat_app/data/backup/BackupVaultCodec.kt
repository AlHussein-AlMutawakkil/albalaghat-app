package com.example.balaghat_app.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Encodes and decodes opaque incremental backup snapshots (`.bgsnap`) and deduplicated
 * attachment vault blobs (`.bgf`).
 *
 * Snapshot envelope:
 * - Unencrypted: `"BGS1"` (4 bytes) + GZIP(`manifest.json` UTF-8)
 * - Encrypted: `BackupCrypto` `"BGBK..."` wrapping (`"BGS1"` + GZIP(`manifest.json` UTF-8))
 *
 * Vault blob envelope:
 * - Unencrypted: `"BGF1"` (4 bytes) + raw attachment bytes (prevents MediaStore/Gallery sniffing)
 * - Encrypted: `BackupCrypto` `"BGBK..."` wrapping raw attachment bytes
 */
object BackupVaultCodec {

    private val SNAPSHOT_MAGIC = byteArrayOf('B'.code.toByte(), 'G'.code.toByte(), 'S'.code.toByte(), '1'.code.toByte())
    private val BLOB_MAGIC = byteArrayOf('B'.code.toByte(), 'G'.code.toByte(), 'F'.code.toByte(), '1'.code.toByte())
    private const val STREAM_BUFFER_SIZE = 16 * 1024

    fun isSnapshotMagic(bytes: ByteArray): Boolean {
        if (bytes.size < SNAPSHOT_MAGIC.size) return false
        return SNAPSHOT_MAGIC.indices.all { i -> bytes[i] == SNAPSHOT_MAGIC[i] }
    }

    fun isEncryptedContainer(bytes: ByteArray): Boolean = BackupCrypto.isEncryptedMagic(bytes)

    fun encodeSnapshot(payload: BackupPayload, encryptionPassword: String? = null): ByteArray {
        val jsonBytes = BackupJsonCodec.encode(payload).toByteArray(Charsets.UTF_8)
        val compressed = ByteArrayOutputStream().use { baos ->
            baos.write(SNAPSHOT_MAGIC)
            GZIPOutputStream(baos).use { gzip ->
                gzip.write(jsonBytes)
            }
            baos.toByteArray()
        }
        val cleanPassword = encryptionPassword?.takeIf { it.isNotEmpty() }
        return if (cleanPassword != null) {
            BackupCrypto.encryptBytes(compressed, cleanPassword)
        } else {
            compressed
        }
    }

    fun decodeSnapshot(bytes: ByteArray, password: String? = null): BackupPayload {
        val plainBytes = if (BackupCrypto.isEncryptedMagic(bytes)) {
            val cleanPassword = password?.takeIf { it.isNotEmpty() }
                ?: throw BackupInvalidPasswordException()
            BackupCrypto.decryptBytes(bytes, cleanPassword)
        } else {
            bytes
        }

        if (!isSnapshotMagic(plainBytes)) {
            error("Unsupported snapshot container format")
        }

        val json = ByteArrayInputStream(
            plainBytes,
            SNAPSHOT_MAGIC.size,
            plainBytes.size - SNAPSHOT_MAGIC.size
        ).use { bais ->
            GZIPInputStream(bais).use { gzip ->
                gzip.readBytes().toString(Charsets.UTF_8)
            }
        }
        return BackupJsonCodec.decode(json)
    }

    fun writeVaultBlob(
        sourceFile: File,
        destinationOut: OutputStream,
        encryptionPassword: String? = null
    ) {
        val cleanPassword = encryptionPassword?.takeIf { it.isNotEmpty() }
        if (cleanPassword != null) {
            BackupCrypto.encryptFileToStream(sourceFile, destinationOut, cleanPassword)
        } else {
            destinationOut.write(BLOB_MAGIC)
            sourceFile.inputStream().use { input ->
                val buffer = ByteArray(STREAM_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    destinationOut.write(buffer, 0, read)
                }
            }
            destinationOut.flush()
        }
    }

    fun extractVaultBlobToFile(
        input: InputStream,
        targetFile: File,
        password: String? = null
    ) {
        val prefix = ByteArray(BLOB_MAGIC.size)
        var prefixRead = 0
        while (prefixRead < prefix.size) {
            val r = input.read(prefix, prefixRead, prefix.size - prefixRead)
            if (r < 0) break
            prefixRead += r
        }

        if (prefixRead == prefix.size && BackupCrypto.isEncryptedMagic(prefix)) {
            val cleanPassword = password?.takeIf { it.isNotEmpty() }
                ?: throw BackupInvalidPasswordException()
            val tempEncrypted = File.createTempFile("bg_vault_enc_", ".tmp", targetFile.parentFile)
            try {
                tempEncrypted.outputStream().use { out ->
                    out.write(prefix, 0, prefixRead)
                    input.copyTo(out, STREAM_BUFFER_SIZE)
                }
                BackupCrypto.decryptFileToZip(tempEncrypted, targetFile, cleanPassword)
            } finally {
                tempEncrypted.delete()
            }
            return
        }

        val isVaultMagic = prefixRead == BLOB_MAGIC.size &&
            BLOB_MAGIC.indices.all { i -> prefix[i] == BLOB_MAGIC[i] }

        targetFile.outputStream().use { out ->
            if (!isVaultMagic && prefixRead > 0) {
                out.write(prefix, 0, prefixRead)
            }
            val buffer = ByteArray(STREAM_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                out.write(buffer, 0, read)
            }
        }
    }
}
