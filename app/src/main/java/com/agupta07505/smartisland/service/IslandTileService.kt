/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.service

import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * vili fork: Quick Settings tile for the island on/off switch — the system-owned
 * surface for it, instead of hunting the app's own icon. The repository is built
 * directly (plain constructor, same DataStore) so the tile needs no Hilt wiring.
 */
class IslandTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var repository: SmartIslandSettingsRepository? = null

    private fun repo(): SmartIslandSettingsRepository =
        repository ?: SmartIslandSettingsRepository(applicationContext).also { repository = it }

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.icon = Icon.createWithResource(this, R.drawable.ic_qs_island)
        scope.launch {
            val enabled = runCatching { repo().settings.first().enabled }.getOrDefault(false)
            mainHandler.post { refresh(enabled) }
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val repo = repo()
            val current = runCatching { repo.settings.first().enabled }.getOrDefault(false)
            val target = !current
            runCatching { repo.setEnabled(target) }
            mainHandler.post { refresh(target) }
        }
    }

    private fun refresh(enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
