package com.example.balaghat_app.data.backup

import com.example.balaghat_app.domain.security.CryptoHelper
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class BackupInvalidPasswordException : Exception("Invalid backup password or corrupted encrypted archive")

/**
 * Provides authenticated AES-256-GCM encryption/decryption (PBKDF2-HMAC-SHA256 key derivation)
 * and SHA-256 integrity hashing for Balaghat ZIP backup archives.
 *
 * Binary format:
 * `[4B magic "BGBK"] [1B version=1] [16B PBKDF2 salt] [12B GCM IV] [ciphertext + 16B GCM tag]`
 */
object BackupCrypto {

    private val MAGIC = byteArrayOf('B'.code.toByte(), 'G'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_LEN = CryptoHelper.SALT_LENGTH_BYTES
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val HEADER_LEN = 4 + 1 + SALT_LEN + IV_LEN

    fun isEncryptedMagic(prefixBytes: ByteArray): Boolean {
        if (prefixBytes.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (prefixBytes[i] != MAGIC[i]) return false
        }
        return true
    }

    fun isEncryptedFile(file: File): Boolean {
        if (!file.exists() || file.length() < HEADER_LEN) return false
        val header = ByteArray(MAGIC.size)
        file.inputStream().use { input ->
            val read = input.read(header)
            if (read < MAGIC.size) return false
        }
        return isEncryptedMagic(header)
    }

    fun encryptFileToStream(sourceZip: File, out: OutputStream, password: String) {
        require(password.isNotEmpty()) { "Encryption password must not be blank" }
        val salt = CryptoHelper.generateSalt()
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val keyBytes = CryptoHelper.hashSecret(password, salt)
        try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            out.write(MAGIC)
            out.write(FORMAT_VERSION.toInt())
            out.write(salt)
            out.write(iv)
            val cos = CipherOutputStream(out, cipher)
            sourceZip.inputStream().use { input ->
                input.copyTo(cos)
            }
            // Close/flush CipherOutputStream without closing caller's underlying stream prematurely
            cos.flush()
            cos.close()
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decryptFileToZip(encryptedFile: File, targetZip: File, password: String) {
        if (password.isEmpty()) throw BackupInvalidPasswordException()
        encryptedFile.inputStream().use { input ->
            decryptStreamToZip(input, targetZip, password)
        }
    }

    fun decryptStreamToZip(input: InputStream, targetZip: File, password: String) {
        if (password.isEmpty()) throw BackupInvalidPasswordException()
        val header = readExactly(input, HEADER_LEN) ?: throw BackupInvalidPasswordException()
        if (!isEncryptedMagic(header) || header[4] != FORMAT_VERSION) {
            throw BackupInvalidPasswordException()
        }
        val salt = header.copyOfRange(5, 5 + SALT_LEN)
        val iv = header.copyOfRange(5 + SALT_LEN, HEADER_LEN)
        val keyBytes = CryptoHelper.hashSecret(password, salt)
        try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            targetZip.outputStream().use { out ->
                CipherInputStream(input, cipher).use { cis ->
                    try {
                        cis.copyTo(out)
                    } catch (e: Exception) {
                        if (isAuthenticationFailure(e)) {
                            throw BackupInvalidPasswordException()
                        }
                        throw e
                    }
                }
            }
        } catch (e: AEADBadTagException) {
            targetZip.delete()
            throw BackupInvalidPasswordException()
        } catch (e: Exception) {
            targetZip.delete()
            if (isAuthenticationFailure(e)) {
                throw BackupInvalidPasswordException()
            }
            throw e
        } finally {
            keyBytes.fill(0)
        }
    }

    fun encryptBytes(plainBytes: ByteArray, password: String): ByteArray {
        val tempIn = File.createTempFile("bg_enc_in_", ".tmp")
        return try {
            tempIn.writeBytes(plainBytes)
            ByteArrayOutputStream().use { out ->
                encryptFileToStream(tempIn, out, password)
                out.toByteArray()
            }
        } finally {
            tempIn.delete()
        }
    }

    fun decryptBytes(encryptedBytes: ByteArray, password: String): ByteArray {
        val tempOut = File.createTempFile("bg_dec_out_", ".tmp")
        return try {
            ByteArrayInputStream(encryptedBytes).use { input ->
                decryptStreamToZip(input, tempOut, password)
            }
            tempOut.readBytes()
        } finally {
            tempOut.delete()
        }
    }

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readExactly(input: InputStream, count: Int): ByteArray? {
        val buf = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(buf, offset, count - offset)
            if (read < 0) return null
            offset += read
        }
        return buf
    }

    private fun isAuthenticationFailure(t: Throwable): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is AEADBadTagException || cur is BackupInvalidPasswordException) return true
            cur = cur.cause
        }
        return false
    }
}
