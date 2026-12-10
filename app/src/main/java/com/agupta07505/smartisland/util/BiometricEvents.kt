/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

/**
 * vili-only fork: typed biometric events from the ROM framework hook
 * (AuthenticationStateListeners in frameworks/base sends a protected broadcast per
 * authentication state change). This is the deterministic replacement for scraping
 * biometric log lines: the source type and the request reason come from the
 * framework itself, so keyguard scans and app prompts are told apart exactly,
 * with no regex over log text. The logcat watcher stays as the fallback on
 * installs without the hook (see SmartIslandOverlayService.configureFaceUnlock).
 */
internal enum class BiometricAuthKind { Started, Succeeded, Failed, Ended }

internal data class BiometricAuthEvent(
    val kind: BiometricAuthKind,
    val isFace: Boolean,
    /** False for a keyguard (lock screen) scan, true for an app prompt. */
    val fromApp: Boolean
)

internal object BiometricEventMapping {
    /** The broadcast the framework hook sends; also the receiver's intent action. */
    const val ACTION = "com.agupta07505.smartisland.BIOMETRIC_STATE"

    /** Signature permission the hook requires of receivers; only this priv-app holds it. */
    const val RECEIVER_PERMISSION = "android.permission.USE_BIOMETRIC_INTERNAL"

    // android.hardware.biometrics.BiometricRequestConstants.RequestReason values.
    private const val REASON_AUTH_BP = 3
    private const val REASON_AUTH_KEYGUARD = 4
    private const val REASON_AUTH_OTHER = 5

    /**
     * Maps one framework event to what the island acts on, or null to ignore it.
     * Enrollment/settings/unknown reasons and non face/fingerprint sources never
     * animate; a fingerprint *start* has no consumer (only its success matters).
     */
    fun map(kind: String?, sourceType: String?, requestReason: Int): BiometricAuthEvent? {
        val fromApp = when (requestReason) {
            REASON_AUTH_KEYGUARD -> false
            REASON_AUTH_BP, REASON_AUTH_OTHER -> true
            else -> return null
        }
        val isFace = sourceType == "FACE"
        if (!isFace && sourceType != "FINGERPRINT") return null
        return when (kind) {
            "started" -> if (isFace) BiometricAuthEvent(BiometricAuthKind.Started, true, fromApp) else null
            "succeeded" -> BiometricAuthEvent(BiometricAuthKind.Succeeded, isFace, fromApp)
            "failed" -> if (isFace) BiometricAuthEvent(BiometricAuthKind.Failed, true, fromApp) else null
            // "error" (lockout, cancel, ...) and "stopped" both end a scan without a match.
            "error", "stopped" ->
                if (isFace) BiometricAuthEvent(BiometricAuthKind.Ended, true, fromApp) else null
            else -> null
        }
    }
}
