package com.example.balaghat_app.domain.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic helper for app-lock credentials using PBKDF2WithHmacSHA256
 * (10,000 iterations, 256-bit key, 16-byte random salt) and constant-time equality checks.
 */
object CryptoHelper {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 10_000
    const val KEY_LENGTH_BITS = 256
    const val SALT_LENGTH_BYTES = 16

    fun generateSalt(): ByteArray =
        ByteArray(SALT_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }

    fun hashSecret(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun encodeSecretWithSalt(secret: String): Pair<String, String> {
        val salt = generateSalt()
        val hash = hashSecret(secret, salt)
        val encoder = Base64.getEncoder()
        return encoder.encodeToString(hash) to encoder.encodeToString(salt)
    }

    fun verifySecret(
        input: String,
        saltBase64: String?,
        expectedHashBase64: String?
    ): Boolean {
        if (saltBase64.isNullOrBlank() || expectedHashBase64.isNullOrBlank()) return false
        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(saltBase64) }.getOrNull() ?: return false
        val expectedHash = runCatching { decoder.decode(expectedHashBase64) }.getOrNull() ?: return false
        if (salt.isEmpty() || expectedHash.isEmpty()) return false
        val actualHash = hashSecret(input, salt)
        return MessageDigest.isEqual(expectedHash, actualHash)
    }
}
