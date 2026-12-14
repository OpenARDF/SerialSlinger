package com.openardf.serialslinger.model

import java.math.BigDecimal
import java.time.LocalDateTime

/** Only the race is editable. Device identity, fox role and live readings never enter the form. */
enum class CloneField(val label: String) {
    STATION("Station ID"),
    EVENT("Event type"),
    START("Start"),
    FINISH("Finish"),
    DAYS("Days to run"),
    ID_SPEED("ID speed (WPM)"),
    PATTERN_SPEED("Pattern speed (WPM)"),
    LOW(FrequencyBankId.ONE.label),
    MEDIUM(FrequencyBankId.TWO.label),
    HIGH(FrequencyBankId.THREE.label),
    BEACON(FrequencyBankId.BEACON.label),
}

class SavedCloneEdit(val encoded: String, val warning: String?)

/** The native dialogs edit a private draft. Validation and confirmation precede any preference change. */
class SavedCloneEditor(private val record: SavedCloneSettings, private val useKhz: Boolean) {
    private val original = record.settings
    private val signalSlinger = record.sourceProduct.equals("SignalSlinger", ignoreCase = true)
    val events = (EventProfileSupport.selectableEventTypes() + original.eventType).distinct()
    private val frequencyUnit = if (useKhz) "kHz" else "MHz"
    val help = buildList {
        add("Save Changes replaces the local copy only.")
        add("Enter YYYY-MM-DD HH:MM with optional seconds. Equal times disable the schedule.")
        if (signalSlinger) add("Classic requires frequencies 1 and B. Other events require all four.")
    }.joinToString("\n")

    fun label(field: CloneField): String = when (field) {
        CloneField.LOW, CloneField.MEDIUM, CloneField.HIGH, CloneField.BEACON -> "${field.label} ($frequencyUnit)"
        else -> field.label
    }

    val initial = with(original) {
        buildMap {
            put(CloneField.STATION, stationId)
            // Arducon's event comes from its fox role. Preserve that role and its AM tone.
            if (signalSlinger) put(CloneField.EVENT, eventType.name)
            put(CloneField.START, JvmTimeSupport.formatCompactTimestamp(startTimeCompact))
            put(CloneField.FINISH, JvmTimeSupport.formatCompactTimestamp(finishTimeCompact))
            put(CloneField.DAYS, daysToRun.toString())
            put(CloneField.ID_SPEED, idCodeSpeedWpm.toString())
            if (signalSlinger) {
                put(CloneField.PATTERN_SPEED, patternCodeSpeedWpm.takeIf { it in 5..20 }?.toString().orEmpty())
                put(CloneField.LOW, frequencyText(lowFrequencyHz))
                put(CloneField.MEDIUM, frequencyText(mediumFrequencyHz))
                put(CloneField.HIGH, frequencyText(highFrequencyHz))
                put(CloneField.BEACON, frequencyText(beaconFrequencyHz))
            }
        }
    }

    // The ordinary frequency label rounds to kHz. Opening the editor must preserve every Hz.
    private fun frequencyText(hz: Long?): String =
        hz?.let { BigDecimal.valueOf(it, if (useKhz) 3 else 6).stripTrailingZeros().toPlainString() }.orEmpty()

    fun prepare(input: Map<CloneField, String>, now: LocalDateTime = LocalDateTime.now()): SavedCloneEdit {
        fun value(field: CloneField) = input.getValue(field).trim()
        fun speed(field: CloneField) = requireNotNull(value(field).toIntOrNull()?.takeIf { it in 5..20 }) {
            "${field.label} must be between 5 and 20."
        }
        fun timestamp(field: CloneField): String {
            val raw = value(field)
            // Reject an out-of-century year before reducing the timestamp to two digits.
            val compact = runCatching {
                require(raw.startsWith("20") && raw.getOrNull(4) == '-')
                requireNotNull(JvmTimeSupport.parseOptionalCompactTimestamp(raw)).also { JvmTimeSupport.parseCompactTimestamp(it) }
            }.getOrNull()
            return requireNotNull(compact) { "Enter a valid ${field.label.lowercase()} as YYYY-MM-DD HH:MM or YYYY-MM-DD HH:MM:SS." }
        }
        val start = requireNotNull(JvmTimeSupport.validateStartTimeForWrite(timestamp(CloneField.START)))
        val finish = requireNotNull(JvmTimeSupport.validateFinishTimeForWrite(timestamp(CloneField.FINISH)))
        val days = DaysToRunSupport.validate(requireNotNull(value(CloneField.DAYS).toIntOrNull()) { "Enter a whole number of days." })
        val duration = JvmTimeSupport.validEventDuration(start, finish)
        require(duration != null || start == finish) { "Finish must be later than start, or equal to disable the schedule." }
        require(!MultiDayDurationGuardPlanner.requiresPrompt(days, duration)) {
            "Choose a duration shorter than 24 hours for a multi-day event."
        }

        val id = value(CloneField.STATION).uppercase()
        // SignalSlinger reserves one of 20 characters for the leading word break and
        // reads at most two ID words. Truncation would change the firmware checksum.
        require(id.all { it in ' '..'~' } && !id.startsWith("\"\"") &&
            (!signalSlinger || (id.length <= 19 && id.count { it == ' ' } <= 1))) {
            "Use a printable station ID of up to two words and 19 characters, or leave it blank."
        }
        val event = if (signalSlinger) {
            requireNotNull(events.find { it.name == value(CloneField.EVENT) }) { "Choose an event type." }
        } else original.eventType
        var revised = original.copy(
            stationId = id, eventType = event, startTimeCompact = start, finishTimeCompact = finish,
            daysToRun = days, idCodeSpeedWpm = speed(CloneField.ID_SPEED),
        )
        if (signalSlinger) {
            val required = EventProfileSupport.timedEventFrequencyVisibility(event)
            fun frequency(field: CloneField, needed: Boolean): Long? {
                val raw = value(field)
                if (!needed && raw.isEmpty() && initial[field].isNullOrEmpty()) return null
                // Honor the displayed unit instead of inferring the scale from the magnitude.
                val hz = FrequencySupport.parseFrequencyHz("$raw $frequencyUnit")
                return requireNotNull(hz?.takeIf { it == FrequencySupport.coerceTimedEventFrequencyHz(it) }) {
                    val range = if (useKhz) "3500–3700 kHz" else "3.500–3.700 MHz"
                    "Enter ${field.label} in the range $range."
                }
            }
            revised = revised.copy(
                patternCodeSpeedWpm = if (EventProfileSupport.patternSpeedBelongsToTimedEventSettings(event)) {
                    speed(CloneField.PATTERN_SPEED)
                } else original.patternCodeSpeedWpm,
                lowFrequencyHz = frequency(CloneField.LOW, required.showFrequency1),
                mediumFrequencyHz = frequency(CloneField.MEDIUM, required.showFrequency2),
                highFrequencyHz = frequency(CloneField.HIGH, required.showFrequency3),
                beaconFrequencyHz = frequency(CloneField.BEACON, required.showFrequencyB),
            )
        }
        require(revised != original) { "No changes to save." }
        val warning = when {
            start == finish && original.startTimeCompact != original.finishTimeCompact ->
                "Start and finish are equal. Saving will disable the timed schedule."
            !CloneClock().scheduleAvailable(revised, now) ->
                "All scheduled days have ended. You can save this record for reference, but cannot clone it until you update the schedule."
            start != original.startTimeCompact && start != finish && JvmTimeSupport.parseCompactTimestamp(start).isBefore(now) ->
                "The start is in the past. A transmitter cloned later may join an event already in progress."
            else -> null
        }
        return SavedCloneEdit(record.encodeEdit(revised, now), warning)
    }

    companion object {
        const val title = "Edit Clone Settings"
        const val save = "Save Changes"
        const val failed = "Could not save the edited settings. Check local storage and try again."
        const val changed = "The saved race changed while you were editing. Reopen Saved Clone to review it."
    }
}
