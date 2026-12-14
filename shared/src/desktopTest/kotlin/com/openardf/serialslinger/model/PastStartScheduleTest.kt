package com.openardf.serialslinger.model

import com.openardf.serialslinger.protocol.FirmwareCloneProtocol
import com.openardf.serialslinger.session.DeviceIdentityCheckException
import com.openardf.serialslinger.session.DeviceSessionController
import com.openardf.serialslinger.transport.DeviceTransport
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PastStartScheduleTest {
    private val start = "261212080314"
    private val finish = "261212140314"
    private val now = "261212100405"
    private val schedule = DeviceSettings.empty().copy(
        currentTimeCompact = now, startTimeCompact = start, finishTimeCompact = finish, daysToRun = 2,
    )

    @Test
    fun earlierSelectionKeepsExactSlotEvenWithinTheCurrentFiveMinutes() {
        val selection = JvmTimeSupport.normalizeStartTimeForChange("261212100301", now, allowPastStart = true)
        assertEquals("261212100301", selection.startTimeCompact)
        assertFalse(selection.wasAdjustedToMinimum)
        val edit = ScheduleSubmitSupport.absoluteStartEdit(
            schedule, start, defaultEventLengthMinutes = 360, requestedDaysToRun = 2, allowPastStart = true,
        )
        assertEquals(start, edit.startTimeCompact)
        assertEquals(finish, edit.finishTimeCompact)
        assertEquals(2, edit.requestedDaysToRun)
        assertEquals("261212101000", JvmTimeSupport.normalizeStartTimeForChange(
            "261212100801", now, allowPastStart = true,
        ).startTimeCompact)
    }

    @Test
    fun runningOvernightAndSecondDayEditsAllRetainOriginalAnchor() {
        for (time in listOf(now, finish, "261213060000", "261213091000")) {
            val settings = schedule.copy(currentTimeCompact = time)
            assertTrue(PastStartSchedule.hasRemainingSchedule(settings))
            val duration = ScheduleSubmitSupport.absoluteDurationEdit(settings, Duration.ofHours(5), 2, true)
            assertEquals(start, duration.startTimeCompact)
            assertEquals("261212130314", duration.finishTimeCompact)
            val absolute = ScheduleSubmitSupport.absoluteFinishEdit(settings, "261212130314", 2, true)
            assertEquals(duration, absolute)
            val days = ScheduleSubmitSupport.daysToRunEdit(settings, 2, "261212130314", true)
            assertEquals(start, days.startTimeCompact)
        }
    }

    @Test
    fun finalFinishIsExclusiveAndReducingDaysCannotExpireRunningSchedule() {
        val last = schedule.copy(currentTimeCompact = "261213140314")
        assertFalse(PastStartSchedule.hasRemainingSchedule(last))
        assertFailsWith<IllegalArgumentException> {
            ScheduleSubmitSupport.absoluteStartEdit(last, start, finish, requestedDaysToRun = 2, allowPastStart = true)
        }
        assertFailsWith<IllegalArgumentException> {
            ScheduleSubmitSupport.absoluteFinishEdit(schedule.copy(currentTimeCompact = "261213091000"), finish, 1, true)
        }
        assertFailsWith<IllegalArgumentException> {
            ScheduleSubmitSupport.absoluteDurationEdit(schedule, Duration.ofDays(1), 2, true)
        }
    }

    @Test
    fun declineUnknownVoltageOrSwappedTargetCannotStartAWrite() {
        val device = Radio()
        val selected = device.load()
        assertTrue(PastStartSchedule.supported(selected))
        assertFalse(PastStartSchedule.supported(selected.copy(info = selected.info.copy(productName = "Arducon"))))
        assertFalse(PastStartSchedule.supported(selected.copy(info = selected.info.copy(deviceUniqueId = null))))
        assertTrue(PastStartSchedule.requiresFirmwareWrite(selected, schedule, now))
        assertFalse(PastStartSchedule.requiresFirmwareWrite(selected, selected.settings, now))
        device.voltage = null
        assertNull(PastStartSchedule.submit(device, selected, "USB", schedule, { text ->
            assertTrue(text.contains("unavailable"))
            false
        }))
        assertNull(PastStartSchedule.submit(device, selected, "USB", schedule, null))
        assertFailsWith<DeviceIdentityCheckException> {
            PastStartSchedule.submit(device, selected, "USB", schedule, {
                device.id = "0123456789ABCDEF0000000000000002"
                true
            })
        }
        device.assertReadOnly()
    }

    @Test
    fun missingHiddenFrequencyOrExpiredRequestCannotWrite() {
        val device = Radio()
        val selected = device.load()
        assertFailsWith<IllegalArgumentException> {
            PastStartSchedule.submit(device, selected, "USB", schedule.copy(finishTimeCompact = start), { true })
        }
        device.omitBeacon = true
        assertFailsWith<IllegalArgumentException> {
            PastStartSchedule.submit(device, selected, "USB", schedule, { true })
        }
        device.assertReadOnly()
    }

    @Test
    fun sameDeviceScheduleUsesLiveSettingsDeviceClockAndVerifiedReadback() {
        val device = Radio()
        val selected = device.load()
        val result = requireNotNull(PastStartSchedule.submit(device, selected, "USB", schedule, { text ->
            device.assertReadOnly()
            assertTrue(text.contains("2026-12-12 08:03:14"))
            assertTrue(text.contains("2026-12-12 14:03:14"))
            assertTrue(text.contains("0.1 V") && text.contains("stale") && text.contains("dummy load"))
            true
        }))
        val writes = result.commandsSent
        assertEquals("GO 0", writes.first())
        assertTrue(writes.contains("CLK S ${FirmwareCloneProtocol.firmwareEpochFromCompact(start)}"))
        assertTrue(writes.contains("CLK F ${FirmwareCloneProtocol.firmwareEpochFromCompact(finish)}"))
        assertTrue(writes.contains("CLK D 2"))
        assertTrue(writes.contains("ID W1FOX"))
        assertTrue(writes.contains("FRE X 3550000") && writes.contains("FRE B 3570000"))
        assertFalse(writes.any { it.startsWith("FOX ") })
        val clock = writes.single { it.startsWith("CLK T ") }.substringAfterLast(" ").toLong()
        assertTrue(clock - FirmwareCloneProtocol.firmwareEpochFromCompact(now) in 1L..10L)
        assertTrue(result.verifications.any { it.fieldKey == SettingKey.START_TIME })
        assertTrue(result.verifications.all { it.verified }, result.verifications.toString())
        assertEquals(FoxRole.CLASSIC_3, result.state.snapshot?.settings?.foxRole)
    }

    @Test
    fun acceptedChecksumAloneDoesNotVerifyTheScheduleOrTheClock() {
        val device = Radio()
        val selected = device.load()
        device.incompleteReadback = true
        val result = requireNotNull(PastStartSchedule.submit(device, selected, "USB", schedule, { true }))
        val failed = result.verifications.filterNot { it.verified }.map { it.fieldKey }.toSet()
        assertEquals(setOf(SettingKey.CURRENT_TIME, SettingKey.START_TIME, SettingKey.DAYS_TO_RUN), failed)
    }

    // Return the original schedule until MAS ACK, then report the new first day.
    private class Radio : DeviceTransport {
        var id = "0123456789ABCDEF0000000000000001"
        var voltage: String? = "0.1"
        var omitBeacon = false
        var incompleteReadback = false
        private var applied = false
        private val commands = mutableListOf<String>()
        private var pending = emptyList<String>()
        override fun connect() {}
        override fun disconnect() {}
        fun load() = requireNotNull(DeviceSessionController.connectAndLoad(this).state.snapshot)
        fun assertReadOnly() {
            assertFalse(commands.any { it.startsWith("GO ") || it.startsWith("MAS ") || it.startsWith("CLK ") })
        }
        override fun readAvailableLines() = pending.also { pending = emptyList() }
        override fun sendCommands(commands: List<String>) {
            val cmd = commands.single()
            this.commands.add(cmd)
            pending = when (cmd) {
                "VER" -> listOf("* SignalSlinger 80m Radio Orienteering Transmitter", "* SW Ver: 2.1.0 HW Build: 3.4")
                "INF" -> listOf("* INF product=SignalSlinger update=UPD", "* INF uid=$id")
                "EVT" -> listOf("* Event:Classic")
                "ID" -> listOf("* ID: W1FOX")
                "FOX" -> listOf("* Fox:Classic Fox 3 \"MOS\"")
                "SPD I" -> listOf("* ID SPD:8 WPM")
                "SPD P" -> listOf("* PAT SPD:12 WPM")
                "CLK" -> if (applied && incompleteReadback) {
                    listOf("* Time:Sat 12-Dec-2026 11:00:00", "* Finish:Sat 12-Dec-2026 14:03:14", "* Days to run: 1")
                } else listOf(
                    if (applied) "* Time:Sat 12-Dec-2026 10:04:08" else "* Time:Sat 12-Dec-2026 10:04:05",
                    if (applied) "* Start:Sat 12-Dec-2026 08:03:14" else "* Start:Sat 12-Dec-2026 11:00:00",
                    "* Finish:Sat 12-Dec-2026 14:03:14", "* Days to run: 2",
                )
                "FRE" -> listOf("* FRE=3550.0 kHz")
                "FRE 1" -> listOf("* FRE 1=3510.0 kHz")
                "FRE 2" -> listOf("* FRE 2=3550.0 kHz")
                "FRE 3" -> listOf("* FRE 3=3590.0 kHz")
                "FRE B" -> if (omitBeacon) emptyList() else listOf("* FRE B=3570.0 kHz")
                "BAT" -> listOfNotNull(voltage?.let { "* Ext. Bat =$it Volts" })
                "GO 0" -> listOf("* Stopped")
                "MAS P" -> listOf("MAS S")
                "FUN A" -> listOf("FUN A")
                else -> when {
                    cmd.startsWith("MAS Q ") -> listOf("MAS ACK").also { applied = true }
                    cmd.startsWith("CLK ") || cmd.startsWith("SPD ") -> listOf(cmd.substringBeforeLast(' '))
                    cmd.startsWith("ID ") || cmd.startsWith("EVT ") || cmd.startsWith("FRE ") -> listOf(cmd.substringBefore(' '))
                    else -> emptyList()
                }
            }
        }
    }
}
