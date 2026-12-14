package com.openardf.serialslinger.model

import com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec
import java.time.Duration

data class ScheduleEditRequest(
    val startTimeCompact: String?,
    val finishTimeCompact: String?,
    val requestedDaysToRun: Int? = null,
    val forceWriteKeys: Set<SettingKey> = emptySet(),
) {
    /** Keep the selected count as the write and verification target, even after a refresh. */
    fun applyTo(editable: EditableDeviceSettings): EditableDeviceSettings = editable.copy(
        startTimeCompact = editable.startTimeCompact.copy(editedValue = startTimeCompact),
        finishTimeCompact = editable.finishTimeCompact.copy(editedValue = finishTimeCompact),
        daysToRun = editable.daysToRun.copy(editedValue = requestedDaysToRun ?: editable.daysToRun.editedValue),
    )
}

data class DaysToRunEditRequest(
    val daysToRun: Int,
    val startTimeCompact: String?,
    val finishTimeCompact: String?,
    val forceWriteKeys: Set<SettingKey> = emptySet(),
)

object ScheduleSubmitSupport {
    fun sameDeviceForSchedule(expected: DeviceInfo?, actual: DeviceInfo?): Boolean =
        expected != null && actual != null &&
            expected.deviceUniqueId == actual.deviceUniqueId &&
            expected.serialPortName == actual.serialPortName &&
            expected.productName == actual.productName

    /** Only fresh readback can confirm the count; an inherited snapshot is not evidence. */
    fun requireSelectedDaysReadback(requestedDaysToRun: Int?, readbackLines: List<String>) {
        if (requestedDaysToRun == null) return
        val observed = readbackLines.mapNotNull {
            SignalSlingerProtocolCodec.parseReportLine(it)?.settingsPatch?.daysToRun
        }.lastOrNull()
        check(observed == requestedDaysToRun) {
            "Days To Run verification failed: selected=$requestedDaysToRun, readback=${observed ?: "not reported"}."
        }
    }

    fun relativeStartCommands(
        offsetCommand: String,
        finishOffsetCommand: String,
        preservedDaysToRun: Int? = null,
    ): List<String> {
        return buildList {
            add("CLK S $offsetCommand")
            add("CLK F $finishOffsetCommand")
            preservedDaysToRun?.let { add("CLK D $it") }
        }
    }

    fun relativeFinishCommands(
        offsetCommand: String,
        preservedDaysToRun: Int? = null,
    ): List<String> {
        return buildList {
            add("CLK F $offsetCommand")
            preservedDaysToRun?.let { add("CLK D $it") }
        }
    }

    fun disableEventCommands(): List<String> {
        return listOf("CLK S =")
    }

    private fun pastSchedule(
        current: DeviceSettings,
        start: String?,
        finish: String?,
        days: Int?,
    ): ScheduleEditRequest {
        val proposed = current.copy(
            startTimeCompact = JvmTimeSupport.validateStartTimeForWrite(start),
            finishTimeCompact = JvmTimeSupport.validateFinishTimeForWrite(finish),
            daysToRun = DaysToRunSupport.validate(days ?: current.daysToRun),
        )
        PastStartSchedule.requireRemainingWindow(proposed)
        return ScheduleEditRequest(
            proposed.startTimeCompact, proposed.finishTimeCompact, proposed.daysToRun,
            // Submitting an unchanged duration must not reset a running event's day counter.
            forceWriteKeys = if (proposed == current) emptySet() else setOf(SettingKey.DAYS_TO_RUN),
        )
    }

    fun absoluteStartEdit(
        currentSettings: DeviceSettings,
        normalizedStartTime: String,
        requestedFinishTimeCompact: String? = null,
        defaultEventLengthMinutes: Int? = null,
        requestedDaysToRun: Int? = null,
        allowPastStart: Boolean = false,
    ): ScheduleEditRequest {
        if (allowPastStart && PastStartSchedule.isPast(normalizedStartTime, currentSettings.currentTimeCompact)) {
            val finish = requestedFinishTimeCompact ?: defaultEventLengthMinutes?.let {
                JvmTimeSupport.finishTimeCompactFromStart(normalizedStartTime, Duration.ofMinutes(it.toLong()))
            }
            return pastSchedule(currentSettings, normalizedStartTime, finish, requestedDaysToRun)
        }
        val resolvedStartTime = JvmTimeSupport.resolveStartTimeForChange(
            startTimeCompact = normalizedStartTime,
            currentTimeCompact = currentSettings.currentTimeCompact,
        )
        val resolvedFinishTime =
            resolvedStartTime?.let { startTimeCompact ->
                requestedFinishTimeCompact?.let { finishTimeCompact ->
                    JvmTimeSupport.resolveScheduleForFinishTimeChange(
                        startTimeCompact = startTimeCompact,
                        finishTimeCompact = finishTimeCompact,
                        currentTimeCompact = currentSettings.currentTimeCompact,
                    ).finishTimeCompact
                } ?: defaultEventLengthMinutes?.let { defaultMinutes ->
                    JvmTimeSupport.finishTimeCompactFromStart(
                        startTimeCompact = startTimeCompact,
                        duration = Duration.ofMinutes(defaultMinutes.toLong()),
                    )
                }
            }

        return ScheduleEditRequest(
            startTimeCompact = resolvedStartTime,
            finishTimeCompact = resolvedFinishTime,
            requestedDaysToRun = requestedDaysToRun?.let(DaysToRunSupport::validate),
            forceWriteKeys = if (requestedDaysToRun != null) setOf(SettingKey.DAYS_TO_RUN) else emptySet(),
        )
    }

    fun absoluteFinishEdit(
        currentSettings: DeviceSettings,
        normalizedFinishTime: String,
        requestedDaysToRun: Int? = null,
        allowPastStart: Boolean = false,
    ): ScheduleEditRequest {
        if (allowPastStart && PastStartSchedule.hasRemainingSchedule(currentSettings)) {
            return pastSchedule(currentSettings, currentSettings.startTimeCompact, normalizedFinishTime, requestedDaysToRun)
        }
        val resolvedSchedule = JvmTimeSupport.resolveScheduleForFinishTimeChange(
            startTimeCompact = currentSettings.startTimeCompact,
            finishTimeCompact = normalizedFinishTime,
            currentTimeCompact = currentSettings.currentTimeCompact,
        )
        return ScheduleEditRequest(
            startTimeCompact = resolvedSchedule.startTimeCompact,
            finishTimeCompact = resolvedSchedule.finishTimeCompact,
            requestedDaysToRun = requestedDaysToRun?.let(DaysToRunSupport::validate),
            forceWriteKeys = if (requestedDaysToRun != null) setOf(SettingKey.DAYS_TO_RUN) else emptySet(),
        )
    }

    fun absoluteFinishEditWithDurationOverride(
        currentSettings: DeviceSettings,
        normalizedFinishTime: String,
        requestedDurationOverride: Duration? = null,
        requestedDaysToRun: Int? = null,
        allowPastStart: Boolean = false,
    ): ScheduleEditRequest {
        return if (requestedDurationOverride != null) {
            absoluteDurationEdit(
                currentSettings = currentSettings,
                requestedDuration = requestedDurationOverride,
                requestedDaysToRun = requestedDaysToRun,
                allowPastStart = allowPastStart,
            )
        } else {
            absoluteFinishEdit(
                currentSettings = currentSettings,
                normalizedFinishTime = normalizedFinishTime,
                requestedDaysToRun = requestedDaysToRun,
                allowPastStart = allowPastStart,
            )
        }
    }

    fun absoluteDurationEdit(
        currentSettings: DeviceSettings,
        requestedDuration: Duration,
        requestedDaysToRun: Int? = null,
        allowPastStart: Boolean = false,
    ): ScheduleEditRequest {
        require(!requestedDuration.isNegative && !requestedDuration.isZero) {
            "Event duration must be positive."
        }
        // Keep the first day's anchor even between windows. Only a completely
        // expired schedule uses the existing future-start default for a new duration.
        if (allowPastStart && PastStartSchedule.hasRemainingSchedule(currentSettings)) {
            val start = requireNotNull(currentSettings.startTimeCompact)
            return pastSchedule(currentSettings, start,
                JvmTimeSupport.finishTimeCompactFromStart(start, requestedDuration), requestedDaysToRun)
        }
        val normalizedStartTime = JvmTimeSupport.normalizeStartTimeForFinishChange(
            startTimeCompact = currentSettings.startTimeCompact,
            currentTimeCompact = currentSettings.currentTimeCompact,
        )
            ?: error("Set a valid Start Time first before changing Duration.")
        return absoluteFinishEdit(
            currentSettings = currentSettings.copy(startTimeCompact = normalizedStartTime),
            normalizedFinishTime = JvmTimeSupport.finishTimeCompactFromStart(normalizedStartTime, requestedDuration),
            requestedDaysToRun = requestedDaysToRun,
        )
    }

    fun daysToRunEdit(
        currentSettings: DeviceSettings,
        requestedDaysToRun: Int,
        requestedFinishTimeCompact: String? = null,
        allowPastStart: Boolean = false,
    ): DaysToRunEditRequest {
        require(requestedDaysToRun >= 1) {
            "Days To Run must be at least 1."
        }
        val normalizedRequestedFinishTime = requestedFinishTimeCompact
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val scheduleEdit = normalizedRequestedFinishTime?.let { finishTimeCompact ->
            absoluteFinishEdit(
                currentSettings = currentSettings,
                normalizedFinishTime = finishTimeCompact,
                requestedDaysToRun = requestedDaysToRun,
                allowPastStart = allowPastStart,
            )
        }
        return DaysToRunEditRequest(
            daysToRun = requestedDaysToRun,
            startTimeCompact = scheduleEdit?.startTimeCompact ?: currentSettings.startTimeCompact,
            finishTimeCompact = scheduleEdit?.finishTimeCompact ?: currentSettings.finishTimeCompact,
            forceWriteKeys = scheduleEdit?.forceWriteKeys ?: emptySet(),
        )
    }
}
