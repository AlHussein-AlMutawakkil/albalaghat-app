package com.example.balaghat_app

import com.example.balaghat_app.domain.model.AppLockMode
import com.example.balaghat_app.domain.model.AutoLockTimeout
import com.example.balaghat_app.domain.model.LockCredentialType
import com.example.balaghat_app.domain.security.LockCredentialHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockCredentialHelperTest {

    @Test
    fun pinValidation_allowsFourOrMoreDigitsWithoutUpperCap() {
        assertFalse(LockCredentialHelper.isValidPin(""))
        assertFalse(LockCredentialHelper.isValidPin("123"))
        assertFalse(LockCredentialHelper.isValidPin("12ab"))
        assertTrue(LockCredentialHelper.isValidPin("1234"))
        assertTrue(LockCredentialHelper.isValidPin("123456789012"))
    }

    @Test
    fun appendPatternNode_insertsCollinearMidpointsAutomatically() {
        // Horizontal 0 -> 2 inserts 1
        assertEquals(listOf(0, 1, 2), LockCredentialHelper.appendPatternNode(listOf(0), 2))
        // Diagonal 2 -> 6 inserts 4
        assertEquals(listOf(2, 4, 6), LockCredentialHelper.appendPatternNode(listOf(2), 6))
        // Vertical 0 -> 6 inserts 3
        assertEquals(listOf(0, 3, 6), LockCredentialHelper.appendPatternNode(listOf(0), 6))
        // Knight move 0 -> 5 has no midpoint
        assertEquals(listOf(0, 5), LockCredentialHelper.appendPatternNode(listOf(0), 5))
        // Already visited midpoint is not duplicated
        val afterMid = listOf(0, 4)
        assertEquals(listOf(0, 4, 8), LockCredentialHelper.appendPatternNode(afterMid, 8))
        // Duplicate endpoint is ignored
        assertEquals(listOf(0, 1), LockCredentialHelper.appendPatternNode(listOf(0, 1), 1))
    }

    @Test
    fun patternValidationAndEncoding_checksMinimumFourDistinctNodes() {
        assertFalse(LockCredentialHelper.isValidPattern(listOf(0, 1, 2)))
        assertFalse(LockCredentialHelper.isValidPattern(listOf(0, 1, 2, 1)))
        assertFalse(LockCredentialHelper.isValidPattern(listOf(0, 1, 2, 9)))
        assertTrue(LockCredentialHelper.isValidPattern(listOf(0, 1, 2, 4, 6)))
        assertEquals("0-1-2-4-6", LockCredentialHelper.encodePattern(listOf(0, 1, 2, 4, 6)))
    }

    @Test
    fun appLockModeHelpers_handleTypesBiometricsAndLegacyMapping() {
        assertEquals(AppLockMode.PASSCODE_ONLY, AppLockMode.fromRaw("PASSWORD_ONLY"))
        assertEquals(AppLockMode.BOTH, AppLockMode.fromRaw("BIOMETRIC_AND_PASSWORD"))
        assertEquals(AppLockMode.PIN_ONLY, AppLockMode.forCredential(LockCredentialType.PIN, false))
        assertEquals(AppLockMode.BIOMETRIC_AND_PATTERN, AppLockMode.PATTERN_ONLY.withBiometric(true))
        assertEquals(AppLockMode.PATTERN_ONLY, AppLockMode.BIOMETRIC_AND_PATTERN.withBiometric(false))
        assertTrue(AppLockMode.BIOMETRIC_ONLY.usesBiometric())
        assertNull(AppLockMode.BIOMETRIC_ONLY.credentialType())
        assertEquals(AutoLockTimeout.FIVE_MINUTES, AutoLockTimeout.fromRaw("FIFTEEN_MINUTES"))
    }
}
