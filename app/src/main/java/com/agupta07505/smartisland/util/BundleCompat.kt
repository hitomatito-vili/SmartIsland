/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.os.Build
import android.os.Bundle
import android.os.Parcelable

/**
 * Typed [Bundle] parcelable accessors (API 33+). The untyped overloads are
 * deprecated; the fallback below is the only remaining use of them, kept for
 * devices below API 33 in the standalone (Gradle) build.
 */
internal fun Bundle.parcelableArrayCompat(key: String): Array<Parcelable>? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableArray(key, Parcelable::class.java)
    } else {
        @Suppress("DEPRECATION")
        val legacy = getParcelableArray(key)
        legacy
    }

internal fun Bundle.parcelableCompat(key: String): Parcelable? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelable(key, Parcelable::class.java)
    } else {
        @Suppress("DEPRECATION")
        val legacy: Parcelable? = getParcelable(key)
        legacy
    }
