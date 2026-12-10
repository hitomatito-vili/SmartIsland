/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.util.ShizukuManager
import com.agupta07505.smartisland.util.runCatchingLogged
import com.agupta07505.smartisland.util.runSuspendCatchingLogged
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint(BroadcastReceiver::class)
class AutostartReceiver : Hilt_AutostartReceiver() {

    @Inject lateinit var settingsRepository: SmartIslandSettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        runCatchingLogged("AutostartReceiver", "Autostart broadcast callback failed") {
            val action = intent.action ?: return@runCatchingLogged
            if (action != Intent.ACTION_BOOT_COMPLETED &&
                action != Intent.ACTION_MY_PACKAGE_REPLACED &&
                action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
                action != Intent.ACTION_USER_PRESENT
            ) return@runCatchingLogged

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    runSuspendCatchingLogged(
                        "AutostartReceiver",
                        "Failed handling autostart broadcast"
                    ) {
                        val settings = settingsRepository.settings.first()
                        if (settings.enabled) {
                            // vili fork: privileged installs re-assert their setup locally
                            // (secure settings + own app ops); a no-op anywhere else. The
                            // Shizuku shell setup is only reapplied off-system: on the ROM
                            // the local setup above is authoritative and no shell runs.
                            // Boot/package-replaced re-assert unconditionally (OTA repair);
                            // on USER_PRESENT only when at least one service is still
                            // enabled in secure settings, mirroring SystemServiceRecovery,
                            // so a manual opt-out in system Settings is not fought on
                            // every unlock.
                            val reinstall = action == Intent.ACTION_BOOT_COMPLETED ||
                                action == Intent.ACTION_MY_PACKAGE_REPLACED
                            if (reinstall || eitherServiceEnabled(context)) {
                                settingsRepository.ensureLocalSetup()
                            }
                            if (!com.agupta07505.smartisland.util.RomSystemInstall.isSystemInstall(context) &&
                                ShizukuManager.hasPermission()
                            ) {
                                ShizukuManager.reapplySavedSetup(context)
                            }
                        }
                    }
                } finally {
                    runCatchingLogged("AutostartReceiver", "goAsync finish failed") {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun eitherServiceEnabled(context: Context): Boolean {
        val resolver = context.contentResolver
        val accessibility = Settings.Secure.getString(
            resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        val listeners = Settings.Secure.getString(
            resolver, "enabled_notification_listeners",
        ).orEmpty()
        return accessibility.contains("SmartIslandOverlayService") ||
            listeners.contains("SmartIslandNotificationListenerService")
    }
}
