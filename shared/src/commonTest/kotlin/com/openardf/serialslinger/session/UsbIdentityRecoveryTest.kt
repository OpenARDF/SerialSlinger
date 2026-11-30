package com.openardf.serialslinger.session

import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.transport.FakeDeviceTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class UsbIdentityRecoveryTest {
    // Substitute factory IDs while preserving the format and ordering of the captured replies.
    private val beaconId = "0123456789ABCDEF0000000000000001"
    private val otherId = "0123456789ABCDEF0000000000000002"
    private val port = """\\.\COM7"""
    private val startCommand = "CLK S 261130162500"
    private val finishCommand = "CLK F 261130192500"
    private val version = listOf("* SW Ver: 2.1.0 HW Build: 3.4", "* Bootloader: BL0.13 protocol 1")
    private val clock = listOf("* Start:Mon 30-Nov-2026 13:00:00", "* Finish:Mon 30-Nov-2026 16:00:00")
    private val changedClock = listOf("* Start:Mon 30-Nov-2026 16:25:00", "* Finish:Mon 30-Nov-2026 19:25:00")

    // The Windows log includes the echoed command joined to the first report line.
    private fun identity(uid: String) = listOf(
        "> INF* INF product=SignalSlinger update=UPD",
        "* INF sw=2.1.0 hw=3.4 app=0x2000 baud=115200",
        "* INF bl=BL0.13 proto=1",
        "* INF uid=$uid",
        "",
    )

    private fun usbBeacon(
        uid: String,
        vararg initialInf: List<String>,
        clockReads: List<List<String>> = listOf(clock),
    ) = FakeDeviceTransport(
        scriptedResponses = mapOf(
            "VER" to version,
            "EVT" to listOf("* Event:Classic", "* Not scheduled"),
            "FOX" to listOf("* Fox:Beacon \"MO\""),
            "CLK" to changedClock,
            "INF" to identity(uid),
            // Exit chatter is drained separately and cannot establish identity.
            "\r@" to listOf(">"),
        ),
        scriptedResponseSequences = mapOf("INF" to initialInf.toList(), "CLK" to clockReads),
        isSignalSlingerApplicationUsb = true,
    )

    private fun applySchedule(state: DeviceSessionState, transport: FakeDeviceTransport): DeviceSubmitResult {
        val snapshot = assertNotNull(state.snapshot)
        val editable = assertNotNull(state.editableSettings)
        return DeviceSessionController.withVerifiedDevice(transport, snapshot.info.deviceIdentityObservation(), port, true) {
            DeviceSessionController.submitEdits(
                state,
                editable.copy(
                    startTimeCompact = editable.startTimeCompact.copy(editedValue = "261130162500"),
                    finishTimeCompact = editable.finishTimeCompact.copy(editedValue = "261130192500"),
                ),
                transport,
            )
        }
    }

    @Test
    fun meshBeaconRecoversDuringLoadAndAgainBeforeOneVerifiedScheduleWrite() {
        val transport = usbBeacon(beaconId, emptyList(), identity(beaconId), emptyList(), identity(beaconId))
        val load = DeviceSessionController.connectAndLoad(transport)
        assertEquals(FoxRole.BEACON, load.state.snapshot?.settings?.foxRole)
        assertEquals(beaconId, load.state.snapshot?.info?.deviceUniqueId)
        assertEquals(listOf("INF", "\r@", "INF"), load.commandsSent.takeLast(3))

        val result = applySchedule(load.state, transport)
        val sent = transport.sentCommands.drop(load.commandsSent.size)
        assertEquals(listOf("INF", "VER", "\r@", "INF"), sent.take(4))
        assertEquals(1, sent.count { it == startCommand })
        assertEquals(1, sent.count { it == finishCommand })
        assertTrue(result.verifications.isNotEmpty() && result.verifications.all { it.verified })
    }

    @Test
    fun beaconThatStillOmitsInfReportsUsbRecoveryAndSendsNoEdit() {
        val transport = usbBeacon(beaconId, *Array(5) { emptyList() })
        val load = DeviceSessionController.connectAndLoad(transport)
        assertEquals(FoxRole.BEACON, load.state.snapshot?.settings?.foxRole)
        assertEquals(null, load.state.snapshot?.info?.deviceUniqueId)

        val failure = assertFailsWith<DeviceIdentityCheckException> { applySchedule(load.state, transport) }
        assertEquals(
            "SignalSlinger answered on COM7, but its device ID could not be read. Your event change was not sent. " +
                "Connect the USB cable directly to the transmitter, then select Find Device.",
            failure.message,
        )
        assertEquals(listOf("INF", "VER", "\r@", "INF", "INF"), transport.sentCommands.drop(load.commandsSent.size))
    }

    @Test
    fun completeLateIdentityRequiresReloadAndReviewBeforeANewWrite() {
        val transport = usbBeacon(otherId, emptyList(), emptyList(), clockReads = listOf(clock, clock))
        val load = DeviceSessionController.connectAndLoad(transport)
        val failure = assertFailsWith<DeviceIdentityCheckException> { applySchedule(load.state, transport) }
        assertEquals(identity(otherId), failure.result.linesReceived)
        assertTrue(failure.message.orEmpty().contains(otherId))
        assertTrue(failure.message.orEmpty().contains("previous settings load"))
        assertEquals(DeviceIdentityDecision.RELOAD_AND_CANCEL, failure.decision)
        assertEquals(listOf("INF"), transport.sentCommands.drop(load.commandsSent.size))

        val reloaded = DeviceSessionController.connectAndLoad(transport, setDefaultEventIfMissing = false)
        val snapshot = assertNotNull(reloaded.state.snapshot)
        assertEquals(otherId, snapshot.info.deviceUniqueId)
        assertFalse(startCommand in transport.sentCommands)
        // Only a fresh user submission from the reviewed snapshot may send the edit.
        val submitted = applySchedule(reloaded.state, transport)
        assertTrue(submitted.verifications.isNotEmpty() && submitted.verifications.all { it.verified })
        assertEquals(1, transport.sentCommands.count { it == startCommand })
        assertEquals(1, transport.sentCommands.count { it == finishCommand })
    }

    @Test
    fun recoveredDifferentTransmitterOnSameComPortNeverGetsOriginalWrite() {
        val transport = usbBeacon(otherId, identity(beaconId), emptyList())
        val load = DeviceSessionController.connectAndLoad(transport)
        val failure = assertFailsWith<DeviceIdentityCheckException> { applySchedule(load.state, transport) }
        assertEquals(beaconId, failure.expected.deviceUniqueId)
        assertEquals(otherId, failure.result.deviceUniqueId)
        assertEquals(DeviceIdentityComparison.CHANGED, failure.result.comparisonWith(failure.expected))
        assertEquals(listOf("INF", "VER", "\r@", "INF"), transport.sentCommands.drop(load.commandsSent.size))
    }

    @Test
    fun silentDeviceGetsOnlyReadCommandsAndDistinctGuidance() {
        val transport = FakeDeviceTransport(isSignalSlingerApplicationUsb = true)
        val failure = assertFailsWith<DeviceIdentityCheckException> {
            DeviceSessionController.withVerifiedDevice(transport, DeviceIdentityObservation(true, beaconId), port, true) {
                transport.sendCommands(listOf(startCommand))
            }
        }
        assertTrue(failure.message.orEmpty().startsWith("No reply was received on COM7."))
        assertTrue(failure.message.orEmpty().contains("Find Device"))
        assertEquals(listOf("INF", "VER", "INF", "INF"), transport.sentCommands)
    }

    @Test
    fun partialModernInfCannotAuthorizeLegacyWriteButConfirmedLegacyCan() {
        val legacy = DeviceIdentityObservation(true, null)
        val partial = FakeDeviceTransport(
            mapOf("INF" to identity("truncated"), "VER" to version),
            isSignalSlingerApplicationUsb = true,
        )
        val failure = assertFailsWith<DeviceIdentityCheckException> {
            DeviceSessionController.withVerifiedDevice(partial, legacy, port, true) { partial.sendCommands(listOf(startCommand)) }
        }
        assertFalse(failure.result.recognizedInfoResponse)
        assertFalse(startCommand in partial.sentCommands)

        val old = FakeDeviceTransport(
            mapOf("INF" to listOf("* Commands:"), "VER" to listOf("* SW Ver: 1.2s HW Build: 3.4")),
            isSignalSlingerApplicationUsb = true,
        )
        DeviceSessionController.withVerifiedDevice(old, legacy, port, true) { old.sendCommands(listOf(startCommand)) }
        assertEquals(listOf("INF", "VER", startCommand), old.sentCommands)
    }

    @Test
    fun reloadForReviewLeavesAnUnsetEventForTheOperator() {
        val transport = FakeDeviceTransport(
            mapOf("VER" to version, "INF" to identity(otherId), "EVT" to listOf("* Event:None Set")),
            isSignalSlingerApplicationUsb = true,
        )
        val reload = DeviceSessionController.connectAndLoad(transport, setDefaultEventIfMissing = false)
        assertEquals(EventType.NONE, reload.state.snapshot?.settings?.eventType)
        assertFalse("EVT C" in transport.sentCommands)
    }

    @Test
    fun lostAcknowledgementAfterVerifiedWriteNeverReplaysIt() {
        val transport = usbBeacon(beaconId, emptyList(), identity(beaconId))
        assertFailsWith<IllegalStateException> {
            DeviceSessionController.withVerifiedDevice(transport, DeviceIdentityObservation(true, beaconId), port, true) {
                transport.sendCommands(listOf(startCommand))
                error("Disconnected before readback")
            }
        }
        assertEquals(listOf("INF", "VER", "\r@", "INF", startCommand), transport.sentCommands)
    }

    @Test
    fun meshEscapeRequiresBothApplicationUsbAndLiveSignalSlingerEvidence() {
        val serial = FakeDeviceTransport(mapOf("VER" to version))
        val other = FakeDeviceTransport(
            mapOf("VER" to listOf("* INF product=Arducon sw=2.1.0")),
            isSignalSlingerApplicationUsb = true,
        )
        for (transport in listOf(serial, other)) {
            DeviceSessionController.probeDeviceIdentity(transport)
            assertFalse("\r@" in transport.sentCommands)
        }
    }
}
