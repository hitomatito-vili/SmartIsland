/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.content.Context

/**
 * Remembered outcomes of past Shizuku shell-method checks. The check itself was removed
 * with the setup flow that ran it; what remains is the gate the Utilities page asks:
 * a shell method may be used only when Shizuku is ready and the method did not fail
 * a check on this device. On a system install the Utilities page never reaches shell
 * fallbacks at all (see UtilityActions.shellFallbackUsable).
 */
object ShizukuMethodCheck {
    enum class Method(val id: String) {
        Shell("shell"),
        WifiData("wifi_data"),
        ScreenRecorder("screen_recorder"),
        TrimCache("trim_cache"),
        Hotspot("hotspot")
    }

    enum class Outcome { Works, Missing, NotTested }

    private const val PREFS = "shizuku_method_checks"

    /** The outcomes of the last check; every method is [Outcome.NotTested] before the first one. */
    fun saved(context: Context): Map<Method, Outcome> {
        val p = prefs(context)
        return Method.entries.associateWith { m ->
            when (p.getString(m.id, null)) {
                "works" -> Outcome.Works
                "missing" -> Outcome.Missing
                else -> Outcome.NotTested
            }
        }
    }

    /** Whether a shell method may be used: Shizuku is ready and the method did not fail a check. */
    fun usable(context: Context, method: Method): Boolean {
        if (!ShizukuManager.isBinderAvailable() || !ShizukuManager.hasPermission()) return false
        return saved(context)[method] != Outcome.Missing
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
