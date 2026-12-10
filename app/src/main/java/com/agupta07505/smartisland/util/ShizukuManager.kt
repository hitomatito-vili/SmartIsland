/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import com.agupta07505.smartisland.service.SmartIslandNotificationListenerService
import com.agupta07505.smartisland.service.SmartIslandOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuProvider
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuManager {

    private val KNOWN_PACKAGES = listOf("moe.shizuku.privileged.api")

    /** The package that declares Shizuku's API permission, or null. Any app declaring it counts (official app, fork or renamed build). */
    fun findPackageName(context: Context): String? = runCatching {
        context.packageManager.getPermissionInfo(ShizukuProvider.PERMISSION, 0).packageName
    }.getOrNull()

    /**
     * Checks if Shizuku is installed. Tried in order, the first hit wins:
     * 1. the app that declares Shizuku's API permission (any fork or renamed build);
     * 2. a known package name (the official app);
     * 3. a live Shizuku service, which can only exist if something provides it (this also covers Sui and phones where package
     *    visibility hides the app from this one).
     * Crash proof against Throwable (including unit test stubs).
     */
    fun isInstalled(context: Context): Boolean {
        if (findPackageName(context) != null) return true
        val byName = KNOWN_PACKAGES.any { name ->
            try {
                context.packageManager.getPackageInfo(name, 0)
                true
            } catch (t: Throwable) {
                false
            }
        }
        return byName || isBinderAvailable()
    }

    /** Catches any Throwable, including DeadObjectException and RemoteException. */
    fun isBinderAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (t: Throwable) {
            false
        }
    }

    fun hasPermission(): Boolean {
        if (!isBinderAvailable()) return false
        return try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (t: Throwable) {
            false
        }
    }

    private fun runShizukuCommands(commands: List<String>): Result<String> {
        if (!hasPermission()) {
            return Result.failure(IllegalStateException("Shizuku permission not granted or service binder offline."))
        }
        return runCatching {
            val fullScript = commands.joinToString("; ")
            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }

            val process = newProcessMethod.invoke(null, arrayOf("sh", "-c", fullScript), null, null) as Process

            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val error = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val exitCode = process.waitFor()

            if (exitCode == 0 || output.isNotBlank() || error.isBlank()) {
                "Permissions auto-granted successfully via Shizuku."
            } else {
                throw RuntimeException("Shizuku command error (exit $exitCode): $error $output")
            }
        }
    }

    /**
     * Runs one shell command through Shizuku and returns its stdout. For read-only dumps such as `dumpsys`; fails
     * when Shizuku is not running or not permitted.
     */
    suspend fun runShellForOutput(command: String): Result<String> = withContext(Dispatchers.IO) {
        if (!hasPermission()) {
            return@withContext Result.failure(IllegalStateException("Shizuku permission not granted or service binder offline."))
        }
        runCatching {
            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            val process = newProcessMethod.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            process.waitFor()
            output
        }
    }

    /**
     * Starts one shell command through Shizuku and returns the running process, so its output can be read line by
     * line while it keeps running (a `logcat` follow).
     */
    fun openShellStream(command: String): Process? {
        if (!hasPermission()) return null
        return runCatching {
            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            newProcessMethod.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        }.getOrNull()
    }

    /**
     * Runs one shell command through Shizuku and returns its raw stdout bytes (at most [maxBytes], else null).
     * Blocking. Used to read a picture file the app itself may not open.
     */
    fun runShellForBytes(command: String, maxBytes: Int): ByteArray? {
        if (!hasPermission()) return null
        return runCatching {
            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            val process = newProcessMethod.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val out = java.io.ByteArrayOutputStream()
            var tooBig = false
            process.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > maxBytes) { tooBig = true; break }
                }
            }
            if (tooBig) process.destroy() else process.waitFor()
            if (tooBig) null else out.toByteArray()
        }.getOrNull()
    }

    internal fun mergeColonSeparated(currentList: String, newEntry: String): String {
        val list = currentList.split(':').filter { it.isNotBlank() }.toMutableList()
        if (!list.contains(newEntry)) {
            list.add(newEntry)
        }
        return list.joinToString(":")
    }

    internal fun getMergedAccessibilityServices(context: Context, serviceComponent: String): String {
        val current = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull().orEmpty()
        return mergeColonSeparated(current, serviceComponent)
    }

    internal fun getMergedNotificationListeners(context: Context, listenerComponent: String): String {
        val current = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        return mergeColonSeparated(current, listenerComponent)
    }

    /** How much the 1-tap setup grants: only what the island needs to work, or that plus every optional permission. */
    enum class SetupScope { Necessary, All }

    private const val SETUP_PREFS = "shizuku_setup"
    private const val SETUP_SCOPE_KEY = "scope"

    private fun savedScope(context: Context): SetupScope? = runCatching {
        val name = context.getSharedPreferences(SETUP_PREFS, Context.MODE_PRIVATE).getString(SETUP_SCOPE_KEY, null)
        SetupScope.entries.firstOrNull { it.name == name }
    }.getOrNull()

    private fun saveScope(context: Context, scope: SetupScope) {
        runCatching {
            context.getSharedPreferences(SETUP_PREFS, Context.MODE_PRIVATE).edit().putString(SETUP_SCOPE_KEY, scope.name).apply()
        }
    }

    /**
     * The shell commands of one setup. Necessary: everything the island needs to work, and the steps that take many
     * screens by hand.
     */
    internal fun setupCommands(
        scope: SetupScope,
        pkg: String,
        accessibilityClass: String,
        notificationClass: String,
        mergedAccessibilityServices: String,
        mergedNotificationListeners: String
    ): List<String> {
        val necessary = listOf(
            // Accessibility and notification access cannot be switched on while this is still restricted.
            "appops set $pkg ACCESS_RESTRICTED_SETTINGS allow",
            "appops set $pkg SYSTEM_ALERT_WINDOW allow",
            // Modify system settings (the brightness slider on the Utilities page).
            "appops set $pkg WRITE_SETTINGS allow",
            "appops set $pkg BIND_ACCESSIBILITY_SERVICE allow",
            "appops set $pkg POST_NOTIFICATION allow",
            "appops set $pkg AUTO_START allow",
            "appops set $pkg RUN_IN_BACKGROUND allow",
            "appops set $pkg RUN_ANY_IN_BACKGROUND allow",
            "settings put secure enabled_accessibility_services $mergedAccessibilityServices",
            "settings put secure accessibility_enabled 1",
            "cmd notification allow_listener $notificationClass",
            "settings put secure enabled_notification_listeners $mergedNotificationListeners",
            "am set-standby-bucket $pkg active",
            "dumpsys deviceidle whitelist +$pkg"
        ) + runtimePermissionCommands(pkg) + sensitiveNotificationCommands(pkg)
        return if (scope == SetupScope.All) necessary + optionalCommands(pkg) else necessary
    }

    /**
     * Permissions only some features use, granted by the "all permissions" setup and never by the necessary one:
     * - Usage access (recent apps in the App Shortcuts)
     * - Do Not Disturb access (the silent ringer, the mode idle widget)
     * - Location, fine and coarse (the weather widget, the Wi-Fi network name)
     * A ROM that lacks one of them just prints an error; the commands are joined with ";" so the rest still run.
     * The VPN consent is a system dialog that cannot be granted from here.
     */
    internal fun optionalCommands(pkg: String): List<String> = listOf(
        "appops set $pkg GET_USAGE_STATS allow",
        "cmd notification allow_dnd $pkg",
        "pm grant $pkg android.permission.ACCESS_FINE_LOCATION",
        "pm grant $pkg android.permission.ACCESS_COARSE_LOCATION"
    )


    /** Applies again the scope the user chose last (the necessary one when none was chosen yet). */
    suspend fun reapplySavedSetup(context: Context): Result<String> = grant(context, savedScope(context) ?: SetupScope.Necessary)

    private suspend fun grant(context: Context, scope: SetupScope): Result<String> = withContext(Dispatchers.IO) {
        val pkg = context.packageName
        val accessibilityClass = "$pkg/${SmartIslandOverlayService::class.java.name}"
        val notificationClass = "$pkg/${SmartIslandNotificationListenerService::class.java.name}"
        val commands = setupCommands(
            scope = scope,
            pkg = pkg,
            accessibilityClass = accessibilityClass,
            notificationClass = notificationClass,
            mergedAccessibilityServices = getMergedAccessibilityServices(context, accessibilityClass),
            mergedNotificationListeners = getMergedNotificationListeners(context, notificationClass)
        )
        runShizukuCommands(commands).onSuccess { saveScope(context, scope) }
    }

    /**
     * Runtime permissions of the necessary setup: nearby devices (Bluetooth connect, for the Bluetooth cards) and
     * notifications.
     */
    internal fun runtimePermissionCommands(pkg: String): List<String> = listOf(
        "pm grant $pkg android.permission.BLUETOOTH_CONNECT",
        "pm grant $pkg android.permission.POST_NOTIFICATIONS"
    )

    /**
     * Shell commands that let this app read notifications Android marked as sensitive. Without them the system hands
     * the listener "Sensitive notification content hidden" instead of the title and text.
     */
    internal fun sensitiveNotificationCommands(pkg: String): List<String> = listOf(
        "pm grant $pkg android.permission.RECEIVE_SENSITIVE_NOTIFICATIONS",
        "appops set $pkg RECEIVE_SENSITIVE_NOTIFICATIONS allow"
    )
}
