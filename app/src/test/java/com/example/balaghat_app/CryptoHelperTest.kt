package com.example.balaghat_app

import com.example.balaghat_app.domain.security.CryptoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoHelperTest {

    @Test
    fun encodeAndVerify_succeedsForPinPatternAndPasscode() {
        val secrets = listOf("1234", "4815162342", "0-1-2-4-6", "P@ssw0rd!")
        for (secret in secrets) {
            val (hash, salt) = CryptoHelper.encodeSecretWithSalt(secret)
            assertTrue(CryptoHelper.verifySecret(secret, salt, hash))
            assertFalse(CryptoHelper.verifySecret("${secret}x", salt, hash))
        }
    }

    @Test
    fun generateSalt_createsUnique16ByteSalts() {
        val s1 = CryptoHelper.generateSalt()
        val s2 = CryptoHelper.generateSalt()
        assertEquals(16, s1.size)
        assertEquals(16, s2.size)
        assertFalse(s1.contentEquals(s2))

        val (h1, _) = CryptoHelper.encodeSecretWithSalt("2580")
        val (h2, _) = CryptoHelper.encodeSecretWithSalt("2580")
        assertNotEquals(h1, h2)
    }

    @Test
    fun verifySecret_rejectsMalformedOrMissingInputs() {
        val (hash, salt) = CryptoHelper.encodeSecretWithSalt("998877")
        assertFalse(CryptoHelper.verifySecret("998877", null, hash))
        assertFalse(CryptoHelper.verifySecret("998877", salt, null))
        assertFalse(CryptoHelper.verifySecret("998877", "not_base64!!", hash))
        assertFalse(CryptoHelper.verifySecret("998877", salt, ""))
    }
}
