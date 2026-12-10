/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuMethodCheckTest {
    @Test
    fun methodIdsAreUnique() {
        val ids = ShizukuMethodCheck.Method.entries.map { it.id }
        assertTrue(ids.size == ids.toSet().size)
    }
}
