/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * vili-only fork: true when this build runs as the ROM's preinstalled privileged
 * app (the only install that holds WRITE_SECURE_SETTINGS). The UI uses it to
 * hide flows that cannot work there — in-app APK updates never match the ROM
 * signing key, and updates arrive with the next ROM build instead.
 */
object RomSystemInstall {
    fun isSystemInstall(context: Context): Boolean = runCatching {
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)
}
