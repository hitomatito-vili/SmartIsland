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

class SystemLogcatTest {
    @Test
    fun logcatRunsLocallyOnlyWithReadLogs() {
        val cmd = "logcat -v brief -b main,system -T 1"
        assertEquals(listOf("sh", "-c", cmd), SystemLogcat.localCommand(cmd, readLogs = true))
        assertNull(SystemLogcat.localCommand(cmd, readLogs = false))
    }

    @Test
    fun logMarkerWriteRunsLocallyWithoutExtraPermission() {
        val cmd = "log -t SmartIslandCapture marker"
        assertEquals(listOf("sh", "-c", cmd), SystemLogcat.localCommand(cmd, readLogs = false))
    }

    @Test
    fun anythingElseStaysOnTheShizukuPath() {
        assertNull(SystemLogcat.localCommand("am stack list", readLogs = true))
        assertNull(SystemLogcat.localCommand("dumpsys display", readLogs = true))
        assertNull(SystemLogcat.localCommand("pm grant com.example x", readLogs = true))
    }

    @Test
    fun lmoDisplayNameParsesItsPackage() {
        assertEquals(
            "com.whatsapp",
            LmoFreeform.localDisplayPackage("lmo-freeform:com.whatsapp,com.whatsapp.Home,0"),
        )
        assertNull(LmoFreeform.localDisplayPackage("builtin"))
        assertNull(LmoFreeform.localDisplayPackage("lmo-freeform:"))
    }
}
