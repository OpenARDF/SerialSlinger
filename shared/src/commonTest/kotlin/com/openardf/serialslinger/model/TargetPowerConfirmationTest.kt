package com.openardf.serialslinger.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TargetPowerConfirmationTest {
    private val scheduled = DeviceSettings.empty().copy(
        startTimeCompact = "261212080000", finishTimeCompact = "261212160000", daysToRun = 2,
    )
    private val target = DeviceSnapshot(info = DeviceInfo(productName = "SignalSlinger"), settings = scheduled)

    @Test
    fun lastMeasurementNeverAuthorizesACloneOrClockWrite() {
        for (volts in listOf(0.0, 0.1, 5.5, 12.0, null, Double.NaN)) {
            val spare = target.copy(status = DeviceStatus(externalBatteryVolts = volts))
            val decline: (String) -> Boolean = { message ->
                if (volts != null && volts.isFinite()) {
                    assertTrue(message.contains("$volts V") && message.contains("stale"))
                } else {
                    assertTrue(message.contains("unavailable"))
                }
                assertTrue(message.contains("disconnect external power"))
                assertTrue(message.contains("suitable dummy load"))
                // Make the required data connection clear before asking about external power.
                val cable = message.indexOf("The Configuration Cable MUST remain connected")
                assertTrue(cable >= 0 && cable < message.indexOf("disconnect external power"))
                assertTrue(message.contains("Disconnecting it will interrupt the operation"))
                false
            }
            assertFalse(TargetPowerConfirmation.confirmClone(spare, scheduled, true, decline))
            assertFalse(TargetPowerConfirmation.confirmClone(spare, scheduled, false, decline))
            assertFalse(TargetPowerConfirmation.confirmClockWrite(spare, decline))
            assertTrue(TargetPowerConfirmation.confirmClockWrite(spare) { true })
        }
    }

    @Test
    fun noOperatorCannotAuthorizeAnUnknownOrScheduledTarget() {
        assertFalse(TargetPowerConfirmation.confirmClone(target, scheduled, true, null))
        assertFalse(TargetPowerConfirmation.confirmClockWrite(target, null))
        assertFalse(TargetPowerConfirmation.confirmClockWrite(target.copy(settings = DeviceSettings.empty()), null))
        assertFalse(TargetPowerConfirmation.confirmClockWrite(target.copy(info = DeviceInfo()), null))
    }

    @Test
    fun disabledScheduleCannotBypassAnActiveTargetOrNewTemplate() {
        val disabled = scheduled.copy(finishTimeCompact = scheduled.startTimeCompact)
        val idle = target.copy(settings = disabled, status = DeviceStatus(eventEnabled = false))
        assertTrue(TargetPowerConfirmation.confirmClone(idle, disabled, false, null))
        assertTrue(TargetPowerConfirmation.confirmClockWrite(idle, null))
        assertFalse(TargetPowerConfirmation.confirmClone(idle, scheduled, false, null))
        assertFalse(TargetPowerConfirmation.confirmClone(target, disabled, false, null))
        assertFalse(TargetPowerConfirmation.confirmClockWrite(idle.copy(status = DeviceStatus(eventEnabled = true)), null))
        assertTrue(TargetPowerConfirmation.confirmClockWrite(target.copy(info = DeviceInfo(productName = "Arducon")), null))
    }
}
