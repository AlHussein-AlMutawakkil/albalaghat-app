package com.example.balaghat_app

import com.example.balaghat_app.data.backup.BackupCrypto
import com.example.balaghat_app.data.backup.BackupInvalidPasswordException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupCryptoTest {

    @Test
    fun encryptAndDecryptBytes_roundTripsWithCorrectPassword() {
        val sample = "Balaghat Backup Archive Test Content - بيانات تجريبية".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encryptBytes(sample, "Secret#2026")

        assertTrue(BackupCrypto.isEncryptedMagic(encrypted))
        val decrypted = BackupCrypto.decryptBytes(encrypted, "Secret#2026")
        assertArrayEquals(sample, decrypted)
    }

    @Test(expected = BackupInvalidPasswordException::class)
    fun decryptBytes_rejectsWrongPassword() {
        val sample = "Sensitive data".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encryptBytes(sample, "CorrectPass")
        BackupCrypto.decryptBytes(encrypted, "WrongPass")
    }

    @Test
    fun sha256Hex_producesConsistentDigest() {
        val temp = File.createTempFile("hash_test_", ".bin")
        try {
            temp.writeBytes("hello-balaghat".toByteArray(Charsets.UTF_8))
            val h1 = BackupCrypto.sha256Hex(temp)
            val h2 = BackupCrypto.sha256Hex(temp)
            assertEquals(64, h1.length)
            assertEquals(h1, h2)
            assertFalse(BackupCrypto.isEncryptedFile(temp))
        } finally {
            temp.delete()
        }
    }
}
