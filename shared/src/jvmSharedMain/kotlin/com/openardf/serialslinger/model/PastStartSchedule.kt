package com.openardf.serialslinger.model

import com.openardf.serialslinger.session.DeviceLoadResult
import com.openardf.serialslinger.session.DeviceSessionController
import com.openardf.serialslinger.session.DeviceSessionWorkflow
import com.openardf.serialslinger.session.DeviceSubmitResult
import com.openardf.serialslinger.session.FirmwareCloneSession
import com.openardf.serialslinger.transport.DeviceTransport
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.roundToLong

/** Ordinary CLK S rejects past starts. MAS accepts the exact schedule, but also
 * writes the clock and other settings, so it must use this unit's own fresh data. */
object PastStartSchedule {
    const val title = "Start Time Is in the Past"

    fun supported(target: DeviceSnapshot?): Boolean =
        target != null && target.info.productName.equals("SignalSlinger", ignoreCase = true) &&
            !target.info.deviceUniqueId.isNullOrBlank() && target.capabilities.supportsScheduling &&
            target.capabilities.supportsDaysToRun && target.capabilities.supportsFrequencyProfiles

    fun isPast(start: String?, now: String?): Boolean =
        start != null && now != null &&
            JvmTimeSupport.parseCompactTimestamp(start).isBefore(JvmTimeSupport.parseCompactTimestamp(now))

    fun requiresFirmwareWrite(target: DeviceSnapshot, proposed: DeviceSettings, now: String?): Boolean =
        supported(target) && isPast(proposed.startTimeCompact, now) &&
            (target.settings.startTimeCompact != proposed.startTimeCompact ||
                target.settings.finishTimeCompact != proposed.finishTimeCompact ||
                (target.settings.daysToRun != proposed.daysToRun && proposed.startTimeCompact != proposed.finishTimeCompact))

    fun hasRemainingSchedule(settings: DeviceSettings): Boolean =
        isPast(settings.startTimeCompact, settings.currentTimeCompact) && remainingWindow(settings)

    private fun remainingWindow(settings: DeviceSettings): Boolean = with(settings) {
        // The old remaining count belongs to the previous schedule. Derive the
        // last possible finish from the proposed first day and total day count.
        startTimeCompact != finishTimeCompact && JvmTimeSupport.isCloneScheduleEligible(
            startTimeCompact, finishTimeCompact, currentTimeCompact, daysToRun, daysRemaining = null,
        )
    }

    fun requireRemainingWindow(settings: DeviceSettings) {
        val duration = JvmTimeSupport.validEventDuration(settings.startTimeCompact, settings.finishTimeCompact)
        require(duration != null) { "Choose a finish time later than the start time." }
        require(!MultiDayDurationGuardPlanner.requiresPrompt(settings.daysToRun, duration)) {
            "Choose a duration shorter than 24 hours for a multi-day event."
        }
        require(remainingWindow(settings)) {
            "All scheduled days have ended. Choose a later finish or a different start."
        }
    }

    // MAS includes every frequency bank, even those hidden for this event type.
    // A missing reply must never be turned into a default value or a copied frequency.
    private val preservedKeys = setOf(
        SettingKey.STATION_ID, SettingKey.EVENT_TYPE, SettingKey.FOX_ROLE,
        SettingKey.ID_CODE_SPEED_WPM, SettingKey.PATTERN_CODE_SPEED_WPM,
        SettingKey.DEFAULT_FREQUENCY_HZ, SettingKey.LOW_FREQUENCY_HZ,
        SettingKey.MEDIUM_FREQUENCY_HZ, SettingKey.HIGH_FREQUENCY_HZ, SettingKey.BEACON_FREQUENCY_HZ,
    )
    private val scheduleKeys = setOf(SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN)

    private fun DeviceLoadResult.clockSampleTime(): LocalDateTime =
        requireNotNull(JvmTimeSupport.clockSampleTime(traceEntries)) { "Missing device clock sample." }

    private fun read(transport: DeviceTransport, selected: DeviceSnapshot, port: String): DeviceLoadResult {
        val result = DeviceSessionController.refreshFromDevice(
            DeviceSessionWorkflow.connected(), transport, startEditing = true,
            setDefaultEventIfMissing = false, resumeArduconTransmissions = false,
        )
        val target = requireNotNull(result.state.snapshot)
        DeviceSessionController.verifyCloneTarget(transport, selected, target, port, beforeWrite = false)
        return result
    }

    /** Returns null only on an operator cancellation. Never fall back to a normal
     * submit after a declined or unsuccessful MAS operation. */
    fun submit(
        transport: DeviceTransport,
        selected: DeviceSnapshot,
        port: String,
        proposed: DeviceSettings,
        confirm: ((String) -> Boolean)?,
        clearFragments: () -> Unit = {},
    ): DeviceSubmitResult? {
        require(supported(selected)) { "Past starts require an identified SignalSlinger." }
        val before = read(transport, selected, port)
        val target = requireNotNull(before.state.snapshot)
        val live = target.settings
        val observed = DeviceSessionController.extractObservedSettingKeys(before.linesReceived)
        require(supported(target) && observed.containsAll(preservedKeys + SettingKey.CURRENT_TIME) &&
            live.defaultFrequencyHz > 0 && live.eventType != EventType.NONE) {
            "Incomplete device settings. Reload the attached SignalSlinger before changing this schedule."
        }
        val settings = live.copy(
            startTimeCompact = proposed.startTimeCompact,
            finishTimeCompact = proposed.finishTimeCompact,
            daysToRun = DaysToRunSupport.validate(proposed.daysToRun),
        )
        requireRemainingWindow(settings)
        check(CloneTemplateEligibility.hasCompleteTimedEventSettings(settings, null, target.info.productName)) {
            "The transmitter did not report all required timed event settings."
        }

        // Anchor to the device's CLK sample, not the phone or Mac wall clock. Keep
        // advancing through the modal, stop handshake and any MAS retries.
        val sample = ClockPhaseSample(before.clockSampleTime(), JvmTimeSupport.validateCurrentTimeForWrite(live.currentTimeCompact))
        val errorMillis = requireNotNull(JvmTimeSupport.estimateCoarseClockErrorMillis(sample))
        val offset = Duration.ofSeconds((-errorMillis / 1000.0).roundToLong())
        val clock = CloneClock(offset)
        val deviceNow = clock.compactAt(LocalDateTime.now())
        require(isPast(settings.startTimeCompact, deviceNow)) {
            "Device time changed. Reload the schedule and review the start time."
        }
        val timing = "The selected start is earlier than the transmitter’s current time.\n\n" +
            "Start   ${JvmTimeSupport.formatCompactTimestamp(settings.startTimeCompact)}\n" +
            "Finish   ${JvmTimeSupport.formatCompactTimestamp(settings.finishTimeCompact)}\n" +
            "Device time   ${JvmTimeSupport.formatCompactTimestamp(deviceNow)}\n" +
            "Days to run   ${settings.daysToRun}\n\n" +
            "Applying this schedule stops the current event and rewrites the clock using device time. " +
            "The unit may transmit in its assigned slot. Startup can take about a minute."
        if (confirm?.invoke(TargetPowerConfirmation.message(target, timing)) != true) return null

        clearFragments()
        DeviceSessionController.verifyCloneTarget(transport, selected, target, port)
        requireRemainingWindow(settings.copy(currentTimeCompact = clock.projectedWriteTime()))
        val result = FirmwareCloneSession.cloneFromTemplate(
            transport, settings, clock::nextWriteTime,
            afterPreCloneStop = { FirmwareCloneSession.waitForPreCloneStop(transport) },
            afterStartAttempt = FirmwareCloneSession::settle,
            afterCommandAcknowledged = { FirmwareCloneSession.settle() },
        )
        check(result.succeeded) { result.failureMessage ?: "The transmitter did not acknowledge the schedule." }

        val after = read(transport, selected, port)
        val actual = requireNotNull(after.state.snapshot).settings
        // A checksum acknowledges receipt. Verify the observed schedule, the running
        // clock at the readback sample, and every field sent back to this unit.
        val expected = settings.copy(currentTimeCompact = clock.compactAt(after.clockSampleTime()))
        val plan = WritePlanner.create(live, expected, forceWriteKeys = preservedKeys + scheduleKeys + SettingKey.CURRENT_TIME)
        val verifications = DeviceSessionController.buildVerifications(
            plan, expected, actual, DeviceSessionController.extractObservedSettingKeys(after.linesReceived),
        )
        return DeviceSubmitResult(
            after.state, result.commandsSent, result.linesReceived, after.commandsSent, after.linesReceived,
            verifications, before.traceEntries + result.traceEntries, after.traceEntries,
        )
    }
}
