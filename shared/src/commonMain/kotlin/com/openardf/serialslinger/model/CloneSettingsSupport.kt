package com.openardf.serialslinger.model

object CloneSettingsSupport {
    fun buildEditableSettings(
        targetBaseSettings: DeviceSettings,
        templateSettings: DeviceSettings,
        capabilities: DeviceCapabilities,
    ): EditableDeviceSettings {
        // A spare keeps its assigned fox role. The original start anchors its slot on every
        // day, so never substitute the clone time or the source's remaining day count.
        val target = EditableDeviceSettings.fromDeviceSettings(targetBaseSettings)
        fun <T> SettingsField<T>.fromTemplate(value: T, supported: Boolean) =
            if (supported) copy(editedValue = value) else this

        return with(capabilities) {
            target.copy(
                stationId = target.stationId.fromTemplate(templateSettings.stationId, supportsStationIdEditing),
                eventType = target.eventType.fromTemplate(templateSettings.eventType, supportsEventTypeEditing),
                idCodeSpeedWpm = target.idCodeSpeedWpm.fromTemplate(templateSettings.idCodeSpeedWpm, supportsIdCodeSpeedEditing),
                startTimeCompact = target.startTimeCompact.fromTemplate(templateSettings.startTimeCompact, supportsScheduling),
                finishTimeCompact = target.finishTimeCompact.fromTemplate(templateSettings.finishTimeCompact, supportsScheduling),
                daysToRun = target.daysToRun.fromTemplate(templateSettings.daysToRun, supportsScheduling && supportsDaysToRun),
                patternCodeSpeedWpm = target.patternCodeSpeedWpm.fromTemplate(
                    templateSettings.patternCodeSpeedWpm,
                    supportsPatternEditing && EventProfileSupport.patternSpeedBelongsToTimedEventSettings(templateSettings.eventType),
                ),
                lowFrequencyHz = target.lowFrequencyHz.fromTemplate(templateSettings.lowFrequencyHz, supportsFrequencyProfiles),
                mediumFrequencyHz = target.mediumFrequencyHz.fromTemplate(templateSettings.mediumFrequencyHz, supportsFrequencyProfiles),
                highFrequencyHz = target.highFrequencyHz.fromTemplate(templateSettings.highFrequencyHz, supportsFrequencyProfiles),
                beaconFrequencyHz = target.beaconFrequencyHz.fromTemplate(templateSettings.beaconFrequencyHz, supportsFrequencyProfiles),
            )
        }
    }
}
