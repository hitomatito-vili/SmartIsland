/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandAutoHideTest {
    private fun card(
        key: String,
        mode: IslandMode = IslandMode.Music,
        playing: Boolean = true
    ) = IslandNotification(
        key = key, packageName = "com.player", appName = "Player", title = key, text = "",
        timeMillis = 1L, mode = mode, mediaIsPlaying = playing
    )

    @Test
    fun playingMusicKeepsThePillVisible() {
        assertTrue(anyMusicPlaying(listOf(card("music"))))
    }

    @Test
    fun playingMusicCountsEvenWhenAnotherCardIsAheadOfIt() {
        // Regression: the exemption used to look only at the selected card, so
        // paging away (or a new alert taking the selection) hid the pill while
        // the music kept playing underneath.
        val stack = listOf(
            card("timer", mode = IslandMode.Timer, playing = false),
            card("music")
        )
        assertTrue(anyMusicPlaying(stack))
    }

    @Test
    fun pausedMusicDoesNotKeepThePillVisible() {
        assertFalse(anyMusicPlaying(listOf(card("music", playing = false))))
    }

    @Test
    fun aPlayingNonMusicCardDoesNotCount() {
        assertFalse(anyMusicPlaying(listOf(card("live", mode = IslandMode.LiveActivity))))
    }

    @Test
    fun emptyStackIsNotPlaying() {
        assertFalse(anyMusicPlaying(emptyList()))
    }
}
