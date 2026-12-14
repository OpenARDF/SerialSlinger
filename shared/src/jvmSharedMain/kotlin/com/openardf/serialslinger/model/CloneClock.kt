package com.openardf.serialslinger.model

import java.time.Duration
import java.time.LocalDateTime

/** Keep the operator's clock choice consistent between the warning and every MAS attempt. */
class CloneClock(private val offset: Duration = Duration.ZERO) {
    // A template can outlive the entire event. Its original day count, not a
    // saved countdown, defines the last possible finish on the selected clock.
    fun scheduleAvailable(settings: DeviceSettings, now: LocalDateTime = LocalDateTime.now()): Boolean =
        JvmTimeSupport.isCloneScheduleEligible(
            settings.startTimeCompact, settings.finishTimeCompact, projectedWriteTime(now),
            settings.daysToRun, daysRemaining = null,
        )

    fun requireAvailableSchedule(settings: DeviceSettings) {
        check(scheduleAvailable(settings)) { "All scheduled days have ended. Load new clone settings." }
    }

    fun eventInProgress(
        settings: DeviceSettings,
        daysRemaining: Int? = null,
        now: LocalDateTime = LocalDateTime.now(),
    ): Boolean = JvmTimeSupport.isCloneScheduleAlreadyRunning(
        startTimeCompact = settings.startTimeCompact,
        finishTimeCompact = settings.finishTimeCompact,
        cloneClockCompact = projectedWriteTime(now),
        daysToRun = settings.daysToRun,
        daysRemaining = daysRemaining,
    )

    fun projectedWriteTime(now: LocalDateTime = LocalDateTime.now()): String = compactAt(nextSecond(now))

    fun nextWriteTime(): String {
        // Wait only after the handshake so the operator's decision time cannot skew CLK T.
        val target = nextSecond(LocalDateTime.now())
        val nanos = Duration.between(LocalDateTime.now(), target).toNanos().coerceAtLeast(0L)
        if (nanos > 0L) Thread.sleep(nanos / 1_000_000L, (nanos % 1_000_000L).toInt())
        return compactAt(target)
    }

    private fun nextSecond(now: LocalDateTime) = now.withNano(0).plusSeconds(1)
    internal fun compactAt(time: LocalDateTime) = JvmTimeSupport.formatCompactTimestamp(time.plus(offset))
}
