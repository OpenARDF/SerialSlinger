package com.openardf.serialslinger.app

import com.openardf.serialslinger.model.DeviceCapabilities
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.EventProfileSupport
import com.openardf.serialslinger.model.SettingKey
import com.openardf.serialslinger.model.CloneSettingsSupport

object DesktopCloneSupport {
    fun buildEditableSettings(
        targetBaseSettings: DeviceSettings,
        templateSettings: DeviceSettings,
        capabilities: DeviceCapabilities,
    ): EditableDeviceSettings {
        val editable = CloneSettingsSupport.buildEditableSettings(targetBaseSettings, templateSettings, capabilities)
        // Desktop also clones the AM tone on Arducon, outside the SignalSlinger MAS protocol.
        if (!capabilities.supportsAmToneEditing) return editable
        return editable.copy(amToneFrequency = editable.amToneFrequency.copy(editedValue = templateSettings.amToneFrequency))
    }

    fun comparedFieldKeys(
        capabilities: DeviceCapabilities,
        templateSettings: DeviceSettings?,
    ): List<SettingKey> {
        return buildList {
            if (capabilities.supportsStationIdEditing) {
                add(SettingKey.STATION_ID)
            }
            if (capabilities.supportsEventTypeEditing) {
                add(SettingKey.EVENT_TYPE)
            }
            if (capabilities.supportsIdCodeSpeedEditing) {
                add(SettingKey.ID_CODE_SPEED_WPM)
            }
            if (capabilities.supportsAmToneEditing) {
                add(SettingKey.AM_TONE_FREQUENCY)
            }
            if (
                capabilities.supportsPatternEditing &&
                templateSettings?.let { cloneTemplatePatternSpeedFor(it) } != null
            ) {
                add(SettingKey.PATTERN_CODE_SPEED_WPM)
            }
            if (capabilities.supportsScheduling) {
                add(SettingKey.START_TIME)
                add(SettingKey.FINISH_TIME)
            }
            if (capabilities.supportsDaysToRun) {
                add(SettingKey.DAYS_TO_RUN)
            }
            if (capabilities.supportsFrequencyProfiles) {
                add(SettingKey.LOW_FREQUENCY_HZ)
                add(SettingKey.MEDIUM_FREQUENCY_HZ)
                add(SettingKey.HIGH_FREQUENCY_HZ)
                add(SettingKey.BEACON_FREQUENCY_HZ)
            }
        }
    }

    private fun cloneTemplatePatternSpeedFor(settings: DeviceSettings): Int? {
        return if (EventProfileSupport.patternSpeedBelongsToTimedEventSettings(settings.eventType)) {
            settings.patternCodeSpeedWpm
        } else {
            null
        }
    }
}
