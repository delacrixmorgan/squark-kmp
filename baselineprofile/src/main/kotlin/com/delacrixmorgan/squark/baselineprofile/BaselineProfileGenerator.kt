package com.delacrixmorgan.squark.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile for Squark.
 *
 * Run with:
 * ```
 * ./gradlew :composeApp:generateReleaseBaselineProfile
 * ```
 * The profile is written to `composeApp/src/androidRelease/generated/baselineProfiles/`
 * and should be committed.
 *
 * Needs a connected device or emulator on API 33+ (or a rooted device on API 28+).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(
        packageName = targetAppId,
        // Also produce a Startup Profile, used to optimise DEX layout for app startup.
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()

        tableJourney()
        currencyPickerJourney()
    }
}
