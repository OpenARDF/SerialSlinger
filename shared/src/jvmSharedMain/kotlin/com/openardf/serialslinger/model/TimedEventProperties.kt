package com.openardf.serialslinger.model

import java.util.Properties

// Firmware recovery and saved clones share the race fields. Keep device-only values
// (including credentials), the running clock and the remaining-day counter out of this list.
internal fun Properties.putTimedEventSettings(settings: DeviceSettings) {
    this["stationId"] = settings.stationId
    this["eventType"] = settings.eventType.name
    settings.foxRole?.let { this["foxRole"] = it.name }
    settings.arduconFoxRoleCode?.let { this["arduconFoxRoleCode"] = it.toString() }
    this["idCodeSpeedWpm"] = settings.idCodeSpeedWpm.toString()
    this["patternCodeSpeedWpm"] = settings.patternCodeSpeedWpm.toString()
    settings.startTimeCompact?.let { this["startTimeCompact"] = it }
    settings.finishTimeCompact?.let { this["finishTimeCompact"] = it }
    this["daysToRun"] = settings.daysToRun.toString()
    settings.lowFrequencyHz?.let { this["lowFrequencyHz"] = it.toString() }
    settings.mediumFrequencyHz?.let { this["mediumFrequencyHz"] = it.toString() }
    settings.highFrequencyHz?.let { this["highFrequencyHz"] = it.toString() }
    settings.beaconFrequencyHz?.let { this["beaconFrequencyHz"] = it.toString() }
}

internal fun Properties.timedEventSettings(): DeviceSettings {
    fun required(name: String) = requireNotNull(getProperty(name)) { "Missing $name." }
    fun long(name: String) = getProperty(name)?.toLongOrNull()
    return DeviceSettings.empty().copy(
        stationId = required("stationId"),
        eventType = EventType.valueOf(required("eventType")),
        foxRole = getProperty("foxRole")?.let(FoxRole::valueOf),
        arduconFoxRoleCode = getProperty("arduconFoxRoleCode")?.toIntOrNull(),
        idCodeSpeedWpm = required("idCodeSpeedWpm").toInt(),
        patternCodeSpeedWpm = required("patternCodeSpeedWpm").toInt(),
        startTimeCompact = getProperty("startTimeCompact"),
        finishTimeCompact = getProperty("finishTimeCompact"),
        daysToRun = required("daysToRun").toInt(),
        lowFrequencyHz = long("lowFrequencyHz"),
        mediumFrequencyHz = long("mediumFrequencyHz"),
        highFrequencyHz = long("highFrequencyHz"),
        beaconFrequencyHz = long("beaconFrequencyHz"),
    )
}
