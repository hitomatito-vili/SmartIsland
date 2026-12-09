/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs the log commands the face-unlock watcher and capture screen need.
 *
 * A normally installed app can only read its own log lines, so upstream this goes
 * through Shizuku's shell. The vili-only fork installs as a privileged system app,
 * where the ROM can grant READ_LOGS (signature|privileged) directly; then a local
 * process is enough and Shizuku is not required. Local execution is restricted to
 * `logcat ...` (needs READ_LOGS) and `log ...` marker writes (own-tag, allowed for
 * any app). Everything else still delegates to Shizuku.
 */
object SystemLogcat {

    fun hasReadLogs(context: Context): Boolean =
        runCatching {
            context.checkSelfPermission(Manifest.permission.READ_LOGS) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    /** True when log lines can be read somehow: READ_LOGS grant or Shizuku shell. */
    fun available(context: Context): Boolean = hasReadLogs(context) || ShizukuManager.hasPermission()

    internal fun localCommand(command: String, readLogs: Boolean): List<String>? = when {
        command.startsWith("logcat ") || command == "logcat" ->
            if (readLogs) listOf("sh", "-c", command) else null
        command.startsWith("log ") -> listOf("sh", "-c", command)
        else -> null
    }

    fun openStream(context: Context, command: String): Process? {
        val local = localCommand(command, hasReadLogs(context))
        if (local != null) {
            return runCatching { ProcessBuilder(local).start() }.getOrNull()
        }
        return ShizukuManager.openShellStream(command)
    }

    suspend fun runForOutput(context: Context, command: String): Result<String> =
        withContext(Dispatchers.IO) {
            val local = localCommand(command, hasReadLogs(context))
            if (local != null) {
                runCatching {
                    val process = ProcessBuilder(local).start()
                    val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
                    process.waitFor()
                    output
                }
            } else {
                ShizukuManager.runShellForOutput(command)
            }
        }
}
