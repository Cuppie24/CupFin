package com.cuppie.cupfin.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records which code the app runs, so it ships compiled ahead of time. Run with
 * `gradlew :app:generateBaselineProfile` (a device or emulator on Android 13+ must be connected);
 * the result lands in app/src/release/generated/baselineProfiles and is committed.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    /** Launch up to Главная: also goes into the startup profile, which puts this code first in the dex. */
    @Test
    fun startup() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        waitForHome()
    }

    /** Everything after launch: compiled ahead of time too, but kept out of the startup dex layout. */
    @Test
    fun everyday() = rule.collect(packageName = PACKAGE, includeInStartupProfile = false) {
        pressHome()
        startActivityAndWait()
        everydayJourney()
    }
}
