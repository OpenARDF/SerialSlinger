package com.openardf.serialslinger.session

import com.openardf.serialslinger.model.CloneSettingsSupport
import com.openardf.serialslinger.model.CloneWorkflowPresentationSupport
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.protocol.FirmwareCloneProtocol
import com.openardf.serialslinger.transport.FakeDeviceTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloneOnDeviceSwapTest {
    private val sourceId = "0123456789ABCDEF0000000000000001"
    private val targetId = "0123456789ABCDEF0000000000000002"
    private val otherId = "0123456789ABCDEF0000000000000003"
    private val clock = "261210101405"
    private val template = DeviceSettings.empty().copy(
        stationId = "K5JGH", eventType = EventType.CLASSIC, idCodeSpeedWpm = 15, patternCodeSpeedWpm = 8,
        defaultFrequencyHz = 3_550_000, lowFrequencyHz = 3_550_000, mediumFrequencyHz = 3_550_000,
        highFrequencyHz = 3_570_000, beaconFrequencyHz = 3_600_000,
        startTimeCompact = "261212080000", finishTimeCompact = "261212160000", daysToRun = 2,
    )

    @Test
    fun midEventClonePreservesTheSpareRoleAndOriginalTwoDayWindow() {
        val now = "261212101405"
        val target = transmitter(targetId, now)
        val spare = requireNotNull(DeviceSessionController.connectAndLoad(target, setDefaultEventIfMissing = false).state.snapshot)
        val source = template.copy(foxRole = FoxRole.CLASSIC_1)
        val settings = CloneSettingsSupport.buildEditableSettings(spare.settings, source, spare.capabilities)
            .toValidatedDeviceSettings()
        assertEquals(FoxRole.CLASSIC_3, settings.foxRole)
        assertTrue(DeviceSessionController.confirmCloneTarget(target, spare, spare, "USB", source, true) { message ->
            assertNoCloneWrites(target)
            assertTrue(message.contains("0.1 V"))
            assertTrue(message.contains("event is in progress"))
            true
        })
        val result = FirmwareCloneSession.cloneFromTemplate(target, settings, { now })
        assertTrue(result.succeeded, result.failureMessage)
        val commands = result.commandsSent
        assertEquals(listOf("GO 0"), commands.filter { it.startsWith("GO ") })
        assertTrue(commands.indexOf("GO 0") < commands.indexOf("MAS P"))
        assertFalse(commands.any { it.startsWith("FOX ") })
        assertEquals(
            listOf(
                "CLK T ${FirmwareCloneProtocol.firmwareEpochFromCompact(now)}",
                "CLK S ${FirmwareCloneProtocol.firmwareEpochFromCompact("261212080000")}",
                "CLK F ${FirmwareCloneProtocol.firmwareEpochFromCompact("261212160000")}",
                "CLK D 2",
            ),
            commands.filter { it.startsWith("CLK ") },
        )
    }

    @Test
    fun incompleteFrequencyOrUnsupportedDayCountStopsBeforeTheHandshake() {
        val target = transmitter(targetId)
        val spare = requireNotNull(DeviceSessionController.connectAndLoad(target, setDefaultEventIfMissing = false).state.snapshot)
        for (incomplete in listOf(
            spare.copy(settings = spare.settings.copy(defaultFrequencyHz = 0L)),
            spare.copy(capabilities = spare.capabilities.copy(supportsDaysToRun = false)),
        )) {
            assertFailsWith<IllegalStateException> {
                DeviceSessionController.confirmCloneTarget(target, spare, incomplete, "USB", template, true) { true }
            }
        }
        assertNoCloneWrites(target)
    }

    @Test
    fun decliningPowerOrSwappingDuringConfirmationPreventsEvenTheStopCommand() {
        val target = transmitter(targetId)
        val spare = requireNotNull(DeviceSessionController.connectAndLoad(target, setDefaultEventIfMissing = false).state.snapshot)
        assertFalse(DeviceSessionController.confirmCloneTarget(target, spare, spare, "USB", template, true) { false })
        assertNoCloneWrites(target)

        // The selected settings still match, but the next INF will come from another unit.
        val swapped = transmitter(otherId)
        assertFailsWith<DeviceIdentityCheckException> {
            DeviceSessionController.confirmCloneTarget(swapped, spare, spare, "USB", template, true) {
                assertTrue(swapped.sentCommands.isEmpty())
                true
            }
        }
        assertNoCloneWrites(swapped)
    }

    @Test
    fun sameAdapterReplacementOnlyReadsUntilTheOperatorRequestsAClone() {
        val target = transmitter(targetId)
        val failures = mutableListOf<Int>()
        val loaded = DeviceSessionController.reloadReplacementSettings(
            transport = target,
            observed = DeviceIdentityObservation(true, targetId),
            beforeRead = {
                // Android's first USB warmup received no reply. The same bounded recovery
                // also handles a silent full read on desktop.
                if (failures.isEmpty()) throw IncompleteDeviceReloadException("No startup reply", emptyList())
                null
            },
            onIncompleteRead = { attempt, _ -> failures += attempt },
        )
        val snapshot = requireNotNull(loaded.state.snapshot)
        val view = CloneWorkflowPresentationSupport.present(true, true, true, template, sourceId, snapshot.settings, targetId)
        assertEquals(listOf(1), failures)
        assertEquals(targetId, snapshot.info.deviceUniqueId)
        assertEquals("261017090000", snapshot.settings.startTimeCompact)
        assertEquals(EventType.NONE, snapshot.settings.eventType)
        assertEquals("261212080000", template.startTimeCompact)
        assertTrue(view.cloneEnabled)
        assertNoCloneWrites(target)

        // This is the explicit request path used by both front ends.
        DeviceSessionController.verifyCloneTarget(target, snapshot, snapshot, "same adapter")
        val result = FirmwareCloneSession.cloneFromTemplate(target, template, { clock })
        assertTrue(result.succeeded)
        assertEquals(1, target.sentCommands.count { it == "MAS P" })
        assertEquals(1, target.sentCommands.count { it.startsWith("MAS Q ") })
        val commandsAfterClone = target.sentCommands.toList()
        DeviceSessionController.verifyCloneTarget(target, snapshot, snapshot, "same adapter", beforeWrite = false)
        assertEquals(commandsAfterClone, target.sentCommands, "Matching readback needs no extra probe when no write is planned")
    }

    @Test
    fun swapAfterClickOrDuringTargetReadRequiresAFreshCloneRequest() {
        val target = transmitter(targetId)
        val selected = requireNotNull(DeviceSessionController.connectAndLoad(target, setDefaultEventIfMissing = false).state.snapshot)
        val other = transmitter(otherId)
        val refreshedOther = requireNotNull(DeviceSessionController.connectAndLoad(other, setDefaultEventIfMissing = false).state.snapshot)
        for (refreshed in listOf(selected, refreshedOther)) {
            val failure = assertFailsWith<DeviceIdentityCheckException> {
                DeviceSessionController.verifyCloneTarget(other, selected, refreshed, "same adapter")
                FirmwareCloneSession.cloneFromTemplate(other, template, { clock })
            }
            assertEquals(DeviceIdentityDecision.RELOAD_AND_CANCEL, failure.decision)
            assertNoCloneWrites(other)
        }
    }

    @Test
    fun silentSettingsReadIsRetriedOnceAndNeverStartsAClone() {
        val silent = FakeDeviceTransport()
        val attempts = mutableListOf<Int>()
        assertFailsWith<IncompleteDeviceReloadException> {
            DeviceSessionController.reloadReplacementSettings(silent, DeviceIdentityObservation(true, targetId)) { attempt, failure ->
                assertTrue(failure.traceEntries.any { it.payload == "VER" })
                attempts += attempt
            }
        }
        assertEquals(listOf(1, 2), attempts)
        assertNoCloneWrites(silent)
    }

    @Test
    fun aSecondSwapDuringReloadCannotPublishTheThirdUnitsSettings() {
        val other = transmitter(otherId)
        assertFailsWith<IllegalStateException> {
            DeviceSessionController.reloadReplacementSettings(other, DeviceIdentityObservation(true, targetId)) { _, _ ->
                error("A different UID is not an incomplete read")
            }
        }
        assertNoCloneWrites(other)
    }

    private fun assertNoCloneWrites(transport: FakeDeviceTransport) {
        val writePrefixes = listOf("MAS ", "GO ", "FUN ", "CLK T ", "CLK S ", "CLK F ", "CLK D ", "EVT ")
        val writes = transport.sentCommands.filter { command -> writePrefixes.any(command::startsWith) }
        assertTrue(writes.isEmpty(), "Unexpected writes during swap: $writes")
    }

    private fun transmitter(uid: String, cloneTime: String = clock): FakeDeviceTransport {
        val plan = FirmwareCloneProtocol.buildPlan(template, cloneTime)
        return FakeDeviceTransport(
            mapOf(
                "VER" to listOf("* SignalSlinger 80m Radio Orienteering Transmitter", "* SW Ver: 2.1.0 HW Build: 3.4"),
                "INF" to identity(uid),
                "EVT" to listOf("* Event:None Set"),
                "FRE" to listOf("* FRE=3550.0 kHz"),
                "FOX" to listOf("""* Fox:Classic Fox 3 "MOS""""),
                "BAT" to listOf("* Ext. Bat =0.1 Volts"),
                "CLK" to listOf("* Time:not set", "* Start:Sat 17-Oct-2026 09:00:00", "* Finish:Sat 17-Oct-2026 17:00:00"),
                "MAS P" to listOf("MAS S"),
            ) + plan.steps.associate { step -> step.command to listOf(step.expectedReply) },
            isSignalSlingerApplicationUsb = true,
        )
    }

    private fun identity(uid: String) = listOf("* INF product=SignalSlinger update=UPD", "* INF uid=$uid")
}
