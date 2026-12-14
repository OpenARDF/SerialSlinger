package com.openardf.serialslinger.model

import java.time.Duration
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloneTemplateEligibilityTest {
    @Test
    fun midEventTemplateRemainsEligibleThroughTheSecondDayOnTheChosenClock() {
        val settings = sampleSettings().copy(
            startTimeCompact = "261212080000", finishTimeCompact = "261212160000",
            currentTimeCompact = "261212101405", daysToRun = 2,
        )
        assertTrue(CloneTemplateEligibility.hasCompleteTimedEventSettings(settings, 2, "SignalSlinger"))
        val clock = CloneClock()
        val firstDay = LocalDateTime.of(2026, 12, 12, 10, 14, 5)
        assertTrue(clock.eventInProgress(settings, now = firstDay))
        assertFalse(CloneClock(Duration.ofHours(-3)).eventInProgress(settings, now = firstDay))
        // CloneClock forecasts the next whole second used for the firmware write.
        val beforeFinish = LocalDateTime.of(2026, 12, 12, 15, 59, 59)
        assertFalse(clock.eventInProgress(settings, now = beforeFinish))
        assertTrue(clock.eventInProgress(settings, now = LocalDateTime.of(2026, 12, 13, 7, 59, 59)))
        assertTrue(clock.eventInProgress(settings, now = firstDay.plusDays(1)))
        assertFalse(clock.eventInProgress(settings, now = beforeFinish.plusDays(1)))
        assertFalse(clock.eventInProgress(settings, now = firstDay.plusDays(2)))
    }

    @Test
    fun arduconTemplateDoesNotRequireUnsupportedTemplateFields() {
        assertTrue(
            CloneTemplateEligibility.hasCompleteTimedEventSettings(
                settings = sampleSettings().copy(
                    patternCodeSpeedWpm = 0,
                    lowFrequencyHz = null,
                    mediumFrequencyHz = null,
                    highFrequencyHz = null,
                    beaconFrequencyHz = null,
                ),
                daysRemaining = null,
                productName = "Arducon",
            ),
        )
    }

    @Test
    fun signalSlingerClassicTemplateStillRequiresPatternSpeed() {
        assertFalse(
            CloneTemplateEligibility.hasCompleteTimedEventSettings(
                settings = sampleSettings().copy(
                    patternCodeSpeedWpm = 0,
                ),
                daysRemaining = null,
                productName = "SignalSlinger",
            ),
        )
    }

    @Test
    fun signalSlingerClassicTemplateStillRequiresVisibleFrequencyFields() {
        assertFalse(
            CloneTemplateEligibility.hasCompleteTimedEventSettings(
                settings = sampleSettings().copy(
                    lowFrequencyHz = null,
                    beaconFrequencyHz = null,
                ),
                daysRemaining = null,
                productName = "SignalSlinger",
            ),
        )
    }

    @Test
    fun signalSlingerClassicTemplateAcceptsRequiredFrequencyFields() {
        assertTrue(
            CloneTemplateEligibility.hasCompleteTimedEventSettings(
                settings = sampleSettings().copy(
                    lowFrequencyHz = 3_520_000L,
                    mediumFrequencyHz = null,
                    highFrequencyHz = null,
                    beaconFrequencyHz = 3_600_000L,
                ),
                daysRemaining = null,
                productName = "SignalSlinger",
            ),
        )
    }

    private fun sampleSettings(): DeviceSettings {
        return DeviceSettings(
            stationId = "NZ0I",
            eventType = EventType.CLASSIC,
            foxRole = FoxRole.CLASSIC_1,
            arduconFoxRoleCode = 1,
            patternText = "MOE",
            idCodeSpeedWpm = 20,
            patternCodeSpeedWpm = 20,
            currentTimeCompact = "260616114500",
            startTimeCompact = "260616124500",
            finishTimeCompact = "500616174000",
            daysToRun = 1,
            defaultFrequencyHz = 3_520_000L,
            lowFrequencyHz = 3_520_000L,
            mediumFrequencyHz = null,
            highFrequencyHz = null,
            beaconFrequencyHz = 3_600_000L,
            lowBatteryThresholdVolts = 3.8,
            externalBatteryControlMode = null,
            transmissionsEnabled = true,
            dtmfPassword = "1357",
            amToneFrequency = 6,
            pttResetSetting = 0,
        )
    }
}
