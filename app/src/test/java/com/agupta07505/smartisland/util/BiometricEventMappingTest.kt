/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BiometricEventMappingTest {
    // BiometricRequestConstants.RequestReason values.
    private val reasonBp = 3
    private val reasonKeyguard = 4
    private val reasonOther = 5
    private val reasonEnroll = 1
    private val reasonSettings = 6
    private val reasonUnknown = 0

    @Test
    fun keyguardFaceScanStartsAndSucceedsAsLockScreenEvents() {
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Started, isFace = true, fromApp = false),
            BiometricEventMapping.map("started", "FACE", reasonKeyguard)
        )
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Succeeded, isFace = true, fromApp = false),
            BiometricEventMapping.map("succeeded", "FACE", reasonKeyguard)
        )
    }

    @Test
    fun appPromptFaceEventsAreMarkedFromApp() {
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Started, isFace = true, fromApp = true),
            BiometricEventMapping.map("started", "FACE", reasonBp)
        )
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Succeeded, isFace = true, fromApp = true),
            BiometricEventMapping.map("succeeded", "FACE", reasonOther)
        )
    }

    @Test
    fun fingerprintSuccessPassesThroughButItsStartDoesNot() {
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Succeeded, isFace = false, fromApp = false),
            BiometricEventMapping.map("succeeded", "FINGERPRINT", reasonKeyguard)
        )
        assertNull(BiometricEventMapping.map("started", "FINGERPRINT", reasonKeyguard))
        assertNull(BiometricEventMapping.map("failed", "FINGERPRINT", reasonKeyguard))
    }

    @Test
    fun errorAndStoppedEndAFaceScan() {
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Ended, isFace = true, fromApp = false),
            BiometricEventMapping.map("error", "FACE", reasonKeyguard)
        )
        assertEquals(
            BiometricAuthEvent(BiometricAuthKind.Ended, isFace = true, fromApp = true),
            BiometricEventMapping.map("stopped", "FACE", reasonBp)
        )
    }

    @Test
    fun enrollmentSettingsAndUnknownReasonsNeverAnimate() {
        assertNull(BiometricEventMapping.map("started", "FACE", reasonEnroll))
        assertNull(BiometricEventMapping.map("succeeded", "FACE", reasonSettings))
        assertNull(BiometricEventMapping.map("succeeded", "FACE", reasonUnknown))
    }

    @Test
    fun irisAndUnknownKindsAreIgnored() {
        assertNull(BiometricEventMapping.map("succeeded", "IRIS", reasonKeyguard))
        assertNull(BiometricEventMapping.map("acquired", "FACE", reasonKeyguard))
        assertNull(BiometricEventMapping.map(null, "FACE", reasonKeyguard))
        assertNull(BiometricEventMapping.map("succeeded", null, reasonKeyguard))
    }
}
