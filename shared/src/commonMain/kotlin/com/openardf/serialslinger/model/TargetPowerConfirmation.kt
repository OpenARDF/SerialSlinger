package com.openardf.serialslinger.model

/** One decision for the selected target and operation, including its clock adjustments. */
object TargetPowerConfirmation {
    const val title = "Confirm Target Power"

    fun confirmClone(
        target: DeviceSnapshot,
        template: DeviceSettings,
        eventInProgress: Boolean,
        confirm: ((String) -> Boolean)?,
    ): Boolean {
        if (!eventInProgress && template.scheduleDisabled() && !target.clockCanStartEvent()) return true
        val timing = when {
            eventInProgress -> "The event is in progress. The target may transmit after cloning."
            template.scheduleDisabled() -> "Setting the clock may restart the target’s current event."
            else -> "Cloning sets the clock. The target may transmit when the schedule starts."
        }
        return confirm?.invoke(message(target, timing)) == true
    }

    fun confirmClockWrite(target: DeviceSnapshot, confirm: ((String) -> Boolean)?): Boolean {
        if (!target.clockCanStartEvent()) return true
        return confirm?.invoke(message(target, "Setting the clock may start or resume an event.")) == true
    }

    // CLK T can re-arm a saved window in either direction, even if it was previously over.
    // Missing times cannot establish that the schedule is disabled.
    private fun DeviceSnapshot.clockCanStartEvent(): Boolean =
        !info.productName.equals("Arducon", ignoreCase = true) &&
            (status.eventEnabled != false || !settings.scheduleDisabled())

    private fun DeviceSettings.scheduleDisabled() =
        !startTimeCompact.isNullOrBlank() && startTimeCompact == finishTimeCompact

    internal fun message(target: DeviceSnapshot, timing: String): String {
        // BAT returns the last measurement. Even 0.0 V cannot prove the supply is disconnected.
        val voltage = target.status.externalBatteryVolts?.takeIf { it.isFinite() && it >= 0.0 }
        val report = voltage?.let { "The target last reported $it V at the external power input. This reading may be stale." }
            ?: "The target’s external voltage is unavailable."
        // The data connection must stay intact even when the external supply is removed.
        return "$report\n\n" +
            "The Configuration Cable MUST remain connected until SerialSlinger finishes. " +
            "Disconnecting it will interrupt the operation.\n\n$timing\n\n" +
            "Before continuing, disconnect external power from the target or attach a suitable dummy load " +
            "to its antenna connector. " +
            "Connect an antenna or dummy load before restoring external power."
    }
}
