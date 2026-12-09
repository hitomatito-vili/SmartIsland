/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland;

/**
 * Hand-written stand-in for the BuildConfig class AGP generates for the Gradle
 * build. Soong (the vili ROM build) does not generate one, so the source tree
 * carries it — the same pattern DeskClock uses in AOSP. Gradle generation is
 * disabled in app/build.gradle.kts (buildFeatures.buildConfig = false) so the
 * two never clash. Keep VERSION_* in sync with defaultConfig there.
 */
public final class BuildConfig {
    public static final boolean DEBUG = false;
    public static final String APPLICATION_ID = "com.agupta07505.smartisland";
    public static final String BUILD_TYPE = "release";
    public static final String FLAVOR = "";
    public static final int VERSION_CODE = 9;
    public static final String VERSION_NAME = "7.6.0";

    private BuildConfig() {
    }
}
