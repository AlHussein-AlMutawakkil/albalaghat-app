package com.example.balaghat_app

import com.example.balaghat_app.data.backup.BackupAttachmentRecord
import com.example.balaghat_app.data.backup.BackupInvalidPasswordException
import com.example.balaghat_app.data.backup.BackupLocationRecord
import com.example.balaghat_app.data.backup.BackupPayload
import com.example.balaghat_app.data.backup.BackupPreferencesRecord
import com.example.balaghat_app.data.backup.BackupReportRecord
import com.example.balaghat_app.data.backup.BackupSourceRecord
import com.example.balaghat_app.data.backup.BackupTypeRecord
import com.example.balaghat_app.data.backup.BackupVaultCodec
import com.example.balaghat_app.domain.model.AttachmentKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.file.Files

class BackupVaultCodecTest {

    private fun samplePayload(): BackupPayload = BackupPayload(
        version = BackupPayload.CURRENT_FORMAT_VERSION,
        createdAt = 1795000000000L,
        appVersionName = "1.0.0",
        types = listOf(BackupTypeRecord(1L, "مروري", 0xFF1E88E5L)),
        sources = listOf(BackupSourceRecord(2L, "بلاغ ميداني", 0xFF43A047L)),
        reports = listOf(
            BackupReportRecord(
                id = 10L,
                typeId = 1L,
                sourceId = 2L,
                title = "حادث",
                description = "تفاصيل الحادث",
                reportDate = 1794990000000L,
                deletedAt = null
            )
        ),
        locations = listOf(
            BackupLocationRecord(100L, 10L, 24.7136, 46.6753, "الموقع الأول", "DD", "24.71360, 46.67530")
        ),
        attachments = listOf(
            BackupAttachmentRecord(200L, 10L, "doc1.pdf", AttachmentKind.FILE, "t.pdf", 12L, "abcd1234")
        ),
        preferences = BackupPreferencesRecord(
            themeMode = "SYSTEM",
            language = "ar",
            weekStartDay = 6,
            untitledDisplayMode = "HIDE_TITLE",
            insertTimeFormat = "NUMERIC_24H",
            insertDateFormat = "NUMERIC",
            coordinateExtractionMode = "SUGGEST_CONFIRM"
        )
    )

    @Test
    fun encodeAndDecodeSnapshot_plainAndEncrypted_roundTripsAndVerifiesPassword() {
        val payload = samplePayload()

        val plainBytes = BackupVaultCodec.encodeSnapshot(payload, encryptionPassword = null)
        assertTrue(BackupVaultCodec.isSnapshotMagic(plainBytes))
        assertFalse(BackupVaultCodec.isEncryptedContainer(plainBytes))
        val decodedPlain = BackupVaultCodec.decodeSnapshot(plainBytes)
        assertEquals(payload, decodedPlain)

        val encryptedBytes = BackupVaultCodec.encodeSnapshot(payload, encryptionPassword = "secret-pass")
        assertTrue(BackupVaultCodec.isEncryptedContainer(encryptedBytes))
        assertFalse(BackupVaultCodec.isSnapshotMagic(encryptedBytes))
        val decodedEnc = BackupVaultCodec.decodeSnapshot(encryptedBytes, password = "secret-pass")
        assertEquals(payload, decodedEnc)

        var rejectedMissingPass = false
        try {
            BackupVaultCodec.decodeSnapshot(encryptedBytes, password = null)
        } catch (_: BackupInvalidPasswordException) {
            rejectedMissingPass = true
        }
        assertTrue(rejectedMissingPass)

        var rejectedWrongPass = false
        try {
            BackupVaultCodec.decodeSnapshot(encryptedBytes, password = "wrong")
        } catch (_: BackupInvalidPasswordException) {
            rejectedWrongPass = true
        }
        assertTrue(rejectedWrongPass)
    }

    @Test
    fun vaultBlob_hidesOriginalFileSignatureAndSupportsEncryption() {
        val tempDir = Files.createTempDirectory("vault_codec_test").toFile()
        try {
            val pdfHeaderAndBody = "%PDF-1.7\nSample PDF Document Content\n".toByteArray(Charsets.UTF_8)
            val sourceFile = java.io.File(tempDir, "sample.pdf").apply {
                writeBytes(pdfHeaderAndBody)
            }

            // Unencrypted vault blob hides PDF magic behind BGF1 header
            val plainOut = ByteArrayOutputStream()
            BackupVaultCodec.writeVaultBlob(sourceFile, plainOut, encryptionPassword = null)
            val plainVaultBytes = plainOut.toByteArray()
            assertFalse(plainVaultBytes.copyOfRange(0, 4).contentEquals("%PDF".toByteArray()))
            assertTrue(plainVaultBytes.copyOfRange(0, 4).contentEquals("BGF1".toByteArray()))

            val extractedPlain = java.io.File(tempDir, "restored_plain.pdf")
            BackupVaultCodec.extractVaultBlobToFile(plainVaultBytes.inputStream(), extractedPlain, null)
            assertArrayEquals(pdfHeaderAndBody, extractedPlain.readBytes())

            // Encrypted vault blob uses BGBK AES-256 envelope
            val encOut = ByteArrayOutputStream()
            BackupVaultCodec.writeVaultBlob(sourceFile, encOut, encryptionPassword = "vault-password")
            val encVaultBytes = encOut.toByteArray()
            assertTrue(BackupVaultCodec.isEncryptedContainer(encVaultBytes))

            val extractedEnc = java.io.File(tempDir, "restored_enc.pdf")
            BackupVaultCodec.extractVaultBlobToFile(encVaultBytes.inputStream(), extractedEnc, "vault-password")
            assertArrayEquals(pdfHeaderAndBody, extractedEnc.readBytes())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
