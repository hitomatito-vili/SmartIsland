/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification

/** vili fork: true while any card in the stack is music that is actually playing. */
internal fun anyMusicPlaying(notifications: List<IslandNotification>): Boolean =
    notifications.any { it.mode == IslandMode.Music && it.mediaIsPlaying }

/**
 * Auto-hide of the collapsed pill: any change of cards or selection counts as a touch, and when the pill stays
 * collapsed for the configured time with auto-hide on, [IslandInteractionState.isAutoHidden] turns on.
 */
@Composable
internal fun AutoHideEffects(
    expanded: Boolean,
    notifications: List<IslandNotification>,
    selectedIndex: Int,
    settings: SmartIslandSettings,
    ui: IslandInteractionState
) {
    LaunchedEffect(notifications.map { it.key }, selectedIndex) {
        ui.isAutoHidden = false
        ui.touch()
    }

    // vili fork: playing music keeps the pill visible. Media reposts keep the same
    // notification key, so the key-change reset above never fires during playback
    // and the timeout hid the pill 5s into a song; playing music is a live card the
    // user is listening to, not an idle alert. Any playing music card counts, not
    // only the selected one: paging to another card (or a new alert taking the
    // selection) must not hide the pill while music keeps sounding underneath.
    val musicPlaying = anyMusicPlaying(notifications)

    LaunchedEffect(expanded, settings.autoHidePill, settings.autoHideTimeoutSeconds, ui.userInteractionTimestamp, ui.widgetIslandOpen, musicPlaying) {
        // An open widget island has its own close timer: the pill underneath stays until the island is gone.
        if (expanded || ui.widgetIslandOpen || !settings.autoHidePill || musicPlaying) {
            ui.isAutoHidden = false
            return@LaunchedEffect
        }
        val timeoutMs = (settings.autoHideTimeoutSeconds.coerceAtLeast(1) * 1000L)
        kotlinx.coroutines.delay(timeoutMs)
        ui.isAutoHidden = true
    }
}
