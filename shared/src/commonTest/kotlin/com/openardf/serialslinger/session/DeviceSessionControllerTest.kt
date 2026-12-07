package com.openardf.serialslinger.session

import com.openardf.serialslinger.model.ConnectionState
import com.openardf.serialslinger.model.DeviceInfo
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.ExternalBatteryControlMode
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.model.SettingKey
import com.openardf.serialslinger.model.SettingsField
import com.openardf.serialslinger.transport.FakeDeviceTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DeviceSessionControllerTest {
    @Test
    fun probeDeviceIdentityReadsFactorySerialFromInf() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "INF" to listOf(
                    "* INF product=SignalSlinger update=UPD",
                    "* INF sw=2.0.3 hw=3.5 app=0x2000 baud=115200",
                    "* INF uid=314A323536384E171D00321700000000",
                ),
            ),
        )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF"), transport.sentCommands)
        assertEquals("314A323536384E171D00321700000000", result.deviceUniqueId)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(1, result.attemptCount)
        assertEquals(4, result.traceEntries.size)
        assertEquals(
            DeviceIdentityComparison.MATCH,
            result.comparisonWith(
                DeviceIdentityObservation(
                    recognizedInfoResponse = true,
                    deviceUniqueId = "314A323536384E171D00321700000000",
                ),
            ),
        )
        assertEquals(
            DeviceIdentityComparison.CHANGED,
            result.comparisonWith(
                DeviceIdentityObservation(
                    recognizedInfoResponse = true,
                    deviceUniqueId = "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF",
                ),
            ),
        )
    }

    @Test
    fun probeDeviceIdentityRecognizesLegacyInfWithoutFactorySerial() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "INF" to listOf(
                    "* INF product=SignalSlinger update=UPD",
                    "* INF sw=2.0.2 hw=3.5 app=0x2000 baud=115200",
                ),
            ),
        )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(null, result.deviceUniqueId)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(
            DeviceIdentityComparison.CHANGED,
            result.comparisonWith(
                DeviceIdentityObservation(
                    recognizedInfoResponse = true,
                    deviceUniqueId = "314A323536384E171D00321700000000",
                ),
            ),
        )
    }

    @Test
    fun probeDeviceIdentityTreatsNoInfoReplyAsUnavailable() {
        val transport = FakeDeviceTransport()

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF", "INF", "INF"), transport.sentCommands)
        assertEquals(null, result.deviceUniqueId)
        assertFalse(result.recognizedInfoResponse)
        assertEquals(3, result.attemptCount)
        assertEquals(
            DeviceIdentityComparison.UNAVAILABLE,
            result.comparisonWith(
                DeviceIdentityObservation(
                    recognizedInfoResponse = true,
                    deviceUniqueId = "314A323536384E171D00321700000000",
                ),
            ),
        )
    }

    @Test
    fun probeDeviceIdentityRetriesAfterMalformedInfResponse() {
        val transport =
            FakeDeviceTransport(
                scriptedResponseSequences =
                    mapOf(
                        "INF" to
                            listOf(
                                listOf("I\uFFFD\uFFFDINF"),
                                listOf(
                                    "* INF product=SignalSlinger update=UPD",
                                    "* INF sw=2.0.2 hw=3.5 app=0x2000 baud=115200",
                                ),
                            ),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF", "INF"), transport.sentCommands)
        assertEquals(null, result.deviceUniqueId)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(2, result.attemptCount)
        assertEquals(
            listOf(
                "I\uFFFD\uFFFDINF",
                "* INF product=SignalSlinger update=UPD",
                "* INF sw=2.0.2 hw=3.5 app=0x2000 baud=115200",
            ),
            result.linesReceived,
        )
    }

    @Test
    fun probeDeviceIdentityRecognizesPreUidFirmwareFromLegacyVersionReport() {
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "INF" to
                            listOf(
                                "> SignalSlinger 80m Radio Orienteering Transmitter",
                                "* SW Ver: 2.0.1 HW Build: 3.4",
                                "*   Event: Classic",
                                "*   Fox: Classic Fox 5 \"MO5\"",
                            ),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF"), transport.sentCommands)
        assertEquals(null, result.deviceUniqueId)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(1, result.attemptCount)
        assertEquals(
            DeviceIdentityComparison.CHANGED,
            result.comparisonWith(
                DeviceIdentityObservation(
                    recognizedInfoResponse = true,
                    deviceUniqueId = "42348279800027200104011100000000",
                ),
            ),
        )
    }

    @Test
    fun probeDeviceIdentityRecognizesFirmware202VersionReportAsNoUidIdentity() {
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "INF" to listOf("* SW Ver: 2.0.2 HW Build: 3.5"),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF"), transport.sentCommands)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(null, result.deviceUniqueId)
    }

    @Test
    fun probeDeviceIdentityRecognizesFirmware12sAfterHelpOnlyInfReply() {
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "INF" to
                            listOf(
                                "> INF",
                                "* Commands:",
                                "* > CLK [T|S|F|D [\"YYMMDDhhmmss\"]] - Read/set time/start/finish/days",
                            ),
                        "VER" to
                            listOf(
                                "VER",
                                "* SignalSlinger 80m Radio Orienteering Transmitter",
                                "* SW Ver: 1.2s HW Build: 3.4",
                            ),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF", "VER"), transport.sentCommands)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(null, result.deviceUniqueId)
        assertEquals(1, result.attemptCount)
    }

    @Test
    fun probeDeviceIdentityRecognizesFirmware121AfterHelpOnlyInfReply() {
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "INF" to
                            listOf(
                                "> INF",
                                "* Commands:",
                                "* > ? - List valid commands",
                            ),
                        "VER" to
                            listOf(
                                "VER",
                                "* SignalSlinger 80m Radio Orienteering Transmitter",
                                "* SW Ver: 1.2.1 HW Build: 3.5",
                            ),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF", "VER"), transport.sentCommands)
        assertTrue(result.recognizedInfoResponse)
        assertEquals(null, result.deviceUniqueId)
        assertEquals(1, result.attemptCount)
    }

    @Test
    fun loadedFirmware12SeriesDevicesAreRecognizedAsLegacyIdentities() {
        listOf("1.2s", "1.2.1").forEach { softwareVersion ->
            val observation =
                DeviceInfo(
                    productName = "SignalSlinger",
                    softwareVersion = softwareVersion,
                ).deviceIdentityObservation()

            assertTrue(observation.recognizedInfoResponse, softwareVersion)
            assertEquals(null, observation.deviceUniqueId)
        }

        assertFalse(
            DeviceInfo(
                productName = "SignalSlinger",
                softwareVersion = "2.0.3",
            ).deviceIdentityObservation().recognizedInfoResponse,
        )
    }

    @Test
    fun probeDeviceIdentityDoesNotTreatUidCapableVersionReportAsLegacyIdentity() {
        val transport =
            FakeDeviceTransport(
                scriptedResponseSequences =
                    mapOf(
                        "INF" to
                            listOf(
                                listOf("* SW Ver: 2.0.3 HW Build: 3.5"),
                                listOf(
                                    "* INF product=SignalSlinger update=UPD",
                                    "* INF sw=2.0.3 hw=3.5 app=0x2000 baud=115200",
                                    "* INF uid=42348279800058200110014400000000",
                                ),
                            ),
                    ),
            )

        val result = DeviceSessionController.probeDeviceIdentity(transport)

        assertEquals(listOf("INF", "INF"), transport.sentCommands)
        assertTrue(result.recognizedInfoResponse)
    }

    @Test
    fun deviceIdentityComparisonHandlesUidAndLegacyTransitionsSymmetrically() {
        val uidA =
            DeviceIdentityObservation(
                recognizedInfoResponse = true,
                deviceUniqueId = "314A323536384E171D00321700000000",
            )
        val uidB =
            DeviceIdentityObservation(
                recognizedInfoResponse = true,
                deviceUniqueId = "314A323536384E171D00321700000001",
            )
        val legacy = DeviceIdentityObservation(recognizedInfoResponse = true, deviceUniqueId = null)
        val noResponse = DeviceIdentityObservation(recognizedInfoResponse = false, deviceUniqueId = null)

        assertEquals(DeviceIdentityComparison.MATCH, uidA.comparisonWith(uidA))
        assertEquals(DeviceIdentityComparison.CHANGED, uidB.comparisonWith(uidA))
        assertEquals(DeviceIdentityComparison.CHANGED, legacy.comparisonWith(uidA))
        assertEquals(DeviceIdentityComparison.CHANGED, uidA.comparisonWith(legacy))
        assertEquals(DeviceIdentityComparison.INDISTINGUISHABLE, legacy.comparisonWith(legacy))
        assertEquals(DeviceIdentityComparison.UNAVAILABLE, noResponse.comparisonWith(uidA))
        assertEquals(DeviceIdentityComparison.NEWLY_IDENTIFIED, uidA.comparisonWith(noResponse))
    }

    @Test
    fun deviceIdentityDecisionAllowsTwoLegacyReportsAndFailsClosedForMissingResponses() {
        assertEquals(
            DeviceIdentityDecision.CONTINUE,
            DeviceIdentityComparison.MATCH.decisionFor(DeviceIdentityCheckPurpose.BEFORE_OPERATION),
        )
        assertEquals(
            DeviceIdentityDecision.RELOAD_AND_CANCEL,
            DeviceIdentityComparison.CHANGED.decisionFor(DeviceIdentityCheckPurpose.PASSIVE),
        )
        assertEquals(
            DeviceIdentityDecision.CONTINUE,
            DeviceIdentityComparison.INDISTINGUISHABLE.decisionFor(DeviceIdentityCheckPurpose.BEFORE_OPERATION),
        )
        assertEquals(
            DeviceIdentityDecision.CONTINUE,
            DeviceIdentityComparison.UNAVAILABLE.decisionFor(DeviceIdentityCheckPurpose.PASSIVE),
        )
        assertEquals(
            DeviceIdentityDecision.CANCEL,
            DeviceIdentityComparison.UNAVAILABLE.decisionFor(DeviceIdentityCheckPurpose.BEFORE_OPERATION),
        )
    }

    @Test
    fun connectAndLoadSendsReadPlanAndBuildsEditableState() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf("* SW Ver: 1.2.3 HW Build: 3.5"),
                "ID" to listOf("* ID: W1FOX"),
                "EVT" to listOf("* Event:Classic"),
                """FOX""" to listOf("""* Fox:Classic Fox 1 "MOE""""),
                "PAT" to listOf("* PAT:TEST"),
                "SPD I" to listOf("* ID SPD:8 WPM"),
                "SPD P" to listOf("* PAT SPD:12 WPM"),
                "CLK" to listOf(
                    "* Time:Fri 10-apr-2026 14:22:33",
                    "* Start:Fri 10-apr-2026 15:00:00",
                    "* Finish:Fri 10-apr-2026 17:00:00",
                    "* Days to run: 3",
                ),
                "FRE" to listOf("* FRE=3550.0 kHz"),
                "FRE 1" to listOf("* FRE 1=3510.0 kHz"),
                "FRE 2" to listOf("* FRE 2=3550.0 kHz"),
                "FRE 3" to listOf("* FRE 3=3590.0 kHz"),
                "FRE B" to listOf("* FRE B=3570.0 kHz"),
                "BAT" to listOf(
                    "* Int. Bat = 4.1 Volts",
                    "* thresh   = 3.5 Volts",
                    "* Ext. Bat =12.8 Volts",
                    "* Ext. Bat. Ctrl = ON",
                    "* Transmitter = Enabled",
                ),
                "TMP" to listOf(
                    "* Max Ever: 27.1C",
                    "* Max Temp: 24.2C",
                    "* Temp: 20.9C",
                    "* Min Temp: 18.4C",
                    "* Thermal shutdown threshold: 50C",
                ),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertTrue(transport.isConnected)
        assertEquals(
            listOf("VER") +
                com.openardf.serialslinger.protocol.SignalSlingerFirmwareSupport.resolve("1.2.3").loadCommandsAfterVersion +
                listOf("INF"),
            result.commandsSent,
        )
        assertEquals(result.commandsSent, transport.sentCommands)
        assertEquals("W1FOX", result.state.snapshot?.settings?.stationId)
        assertEquals(FoxRole.CLASSIC_1, result.state.snapshot?.settings?.foxRole)
        assertEquals("TEST", result.state.snapshot?.settings?.patternText)
        assertEquals(3_570_000L, result.state.snapshot?.settings?.beaconFrequencyHz)
        assertEquals(20.9, result.state.snapshot?.status?.temperatureC)
        assertEquals(18.4, result.state.snapshot?.status?.minimumTemperatureC)
        assertEquals(24.2, result.state.snapshot?.status?.maximumTemperatureC)
        assertEquals(27.1, result.state.snapshot?.status?.maximumEverTemperatureC)
        assertEquals(50.0, result.state.snapshot?.status?.thermalShutdownThresholdC)
        assertEquals(4.1, result.state.snapshot?.status?.internalBatteryVolts)
        assertEquals(ConnectionState.CONNECTED, result.state.connectionState)
        assertEquals("W1FOX", result.state.editableSettings?.stationId?.editedValue)
        assertFalse(result.state.editableSettings?.hasDirtyFields ?: true)
        assertEquals(result.commandsSent.size + result.linesReceived.size, result.traceEntries.size)
        assertEquals(SerialTraceDirection.TX, result.traceEntries.first().direction)
    }

    @Test
    fun connectAndLoadUsesArduconReadPlanAfterInfIdentity() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "INF" to listOf(
                    "* INF product=Arducon",
                    "* INF update=UPD",
                    "* INF sw=1.0.1",
                    "* INF hw=ATmega328P-16",
                    "* INF app=0x0000",
                    "* INF appbaud=57600",
                    "* INF baud=115200",
                    "* INF bl=unknown",
                    "* INF proto=stk500v1",
                ),
                "ID" to listOf("ID: NZ0I"),
                "FOX" to listOf("Fox=1"),
                "CLK T" to listOf("Epoch:1779988193"),
                "CLK S" to listOf("Start:0"),
                "CLK F" to listOf("Finish:0"),
                "UTI" to listOf("T=34C", "V=11.31V"),
                "UTI C" to listOf("T Cal= -110"),
                "SET S" to listOf("ID: 20 wpm"),
                "PWD" to listOf("PWD=1357"),
                "AM" to listOf("AM:0"),
                "SET P" to listOf("DRP:0"),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertEquals(
            listOf("VER", "INF", "ID", "FOX", "CLK T", "CLK S", "CLK F", "UTI", "UTI C", "SET S", "PWD", "AM", "SET P", "INF"),
            result.commandsSent,
        )
        val snapshot = assertNotNull(result.state.snapshot)
        assertEquals("Arducon", snapshot.info.productName)
        assertEquals("1.0.1", snapshot.info.softwareVersion)
        assertEquals("ATmega328P-16", snapshot.info.hardwareBuild)
        assertEquals("NZ0I", snapshot.settings.stationId)
        assertEquals(1, snapshot.settings.arduconFoxRoleCode)
        assertEquals(EventType.CLASSIC, snapshot.settings.eventType)
        assertEquals("MOE", snapshot.settings.patternText)
        assertEquals(20, snapshot.settings.idCodeSpeedWpm)
        assertEquals("1357", snapshot.settings.dtmfPassword)
        assertEquals(0, snapshot.settings.amToneFrequency)
        assertEquals(0, snapshot.settings.pttResetSetting)
        assertEquals(-110, snapshot.settings.temperatureCalibration)
        assertEquals(34.0, snapshot.status.temperatureC)
        assertEquals(11.31, snapshot.status.externalBatteryVolts)
        assertTrue(snapshot.capabilities.supportsFirmwareUpdate)
        assertTrue(snapshot.capabilities.supportsStationIdEditing)
        assertFalse(snapshot.capabilities.supportsEventTypeEditing)
        assertTrue(snapshot.capabilities.supportsFoxRoleEditing)
        assertTrue(snapshot.capabilities.supportsIdCodeSpeedEditing)
        assertTrue(snapshot.capabilities.supportsScheduling)
        assertFalse(snapshot.capabilities.supportsDaysToRun)
        assertFalse(snapshot.capabilities.supportsFrequencyProfiles)
        assertTrue(assertNotNull(result.state.editableSettings).writableVisibleFields(snapshot.capabilities).any { it.key == "stationId" })
        assertFalse(assertNotNull(result.state.editableSettings).writableVisibleFields(snapshot.capabilities).any { it.key == "eventType" })
        assertTrue(assertNotNull(result.state.editableSettings).writableVisibleFields(snapshot.capabilities).any { it.key == "foxRole" })
        assertTrue(assertNotNull(result.state.editableSettings).writableVisibleFields(snapshot.capabilities).any { it.key == "idCodeSpeedWpm" })
    }

    @Test
    fun connectAndLoadIncludesDaysForArducon210() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "INF" to listOf(
                    "* INF product=Arducon",
                    "* INF update=UPD",
                    "* INF sw=2.1.0",
                    "* INF hw=ATmega328P-16",
                    "* INF app=0x0000",
                    "* INF appbaud=57600",
                    "* INF baud=115200",
                    "* INF bl=unknown",
                    "* INF proto=stk500v1",
                ),
                "ID" to listOf("ID: NZ0I"),
                "FOX" to listOf("Fox=1"),
                "CLK T" to listOf("Epoch:1779988193"),
                "CLK S" to listOf("Start:0"),
                "CLK F" to listOf("Finish:0"),
                "CLK D" to listOf("CLK D 4"),
                "UTI" to listOf("T=34C", "V=11.31V"),
                "UTI C" to listOf("T Cal= -110"),
                "SET S" to listOf("ID: 20 wpm"),
                "PWD" to listOf("PWD=1357"),
                "AM" to listOf("AM:0"),
                "SET P" to listOf("DRP:0"),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertEquals(
            listOf(
                "VER",
                "INF",
                "ID",
                "FOX",
                "CLK T",
                "CLK S",
                "CLK F",
                "CLK D",
                "UTI",
                "UTI C",
                "SET S",
                "PWD",
                "AM",
                "SET P",
                "INF",
            ),
            result.commandsSent,
        )
        val snapshot = assertNotNull(result.state.snapshot)
        assertEquals("Arducon", snapshot.info.productName)
        assertEquals("2.1.0", snapshot.info.softwareVersion)
        assertEquals(4, snapshot.settings.daysToRun)
        assertTrue(snapshot.capabilities.supportsScheduling)
        assertTrue(snapshot.capabilities.supportsDaysToRun)
        assertTrue(
            assertNotNull(result.state.editableSettings)
                .writableVisibleFields(snapshot.capabilities)
                .any { it.key == "daysToRun" },
        )
    }

    @Test
    fun connectAndLoadCanSuspendArduconTransmissionsOnSameTransport() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "INF" to listOf(
                    "* INF product=Arducon",
                    "* INF update=UPD",
                    "* INF sw=1.0.1",
                    "* INF hw=ATmega328P-16",
                    "* INF app=0x0000",
                    "* INF appbaud=57600",
                    "* INF baud=115200",
                    "* INF bl=unknown",
                    "* INF proto=stk500v1",
                ),
                "ID" to listOf("ID: NZ0I"),
                "FOX" to listOf("Fox=1"),
                "CLK T" to listOf("Epoch:1779988193"),
                "CLK S" to listOf("Start:0"),
                "CLK F" to listOf("Finish:0"),
                "UTI" to listOf("T=34C", "V=11.31V"),
                "SET S" to listOf("ID: 20 wpm"),
                "PWD" to listOf("PWD=1357"),
                "AM" to listOf("AM:0"),
                "SET P" to listOf("DRP:0"),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(
            transport = transport,
            suspendArduconTransmissions = true,
        )

        assertEquals("SYN 0", result.commandsSent.first())
        assertEquals("SYN 2", result.commandsSent.last())
        assertEquals(result.commandsSent, transport.sentCommands)
        assertTrue(result.commandsSent.indexOf("SYN 0") < result.commandsSent.indexOf("INF"))
        assertTrue(result.commandsSent.lastIndexOf("INF") < result.commandsSent.indexOf("SYN 2"))
        assertEquals("Arducon", result.state.snapshot?.info?.productName)
    }

    @Test
    fun submitEditsWritesArduconDaysToRunWithReadbackForVersion210() {
        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(daysToRun = 1),
        )
        val snapshot = assertNotNull(connected.state.snapshot)
        val arducon210State = connected.state.copy(
            snapshot = snapshot.copy(
                info = snapshot.info.copy(
                    productName = "Arducon",
                    softwareVersion = "2.1.0",
                ),
                capabilities = com.openardf.serialslinger.protocol.SignalSlingerFirmwareSupport.resolve(
                    softwareVersion = "2.1.0",
                    productName = "Arducon",
                ).capabilities,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(snapshot.settings).copy(
            daysToRun = SettingsField("daysToRun", "Days To Run", 1, 3),
        )
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "CLK D 3" to listOf("CLK D 3"),
                "CLK D" to listOf("CLK D 3"),
            ),
        )

        val result = DeviceSessionController.submitEdits(arducon210State, editable, transport)

        assertEquals(listOf("CLK D 3"), result.commandsSent)
        assertEquals(listOf("CLK D"), result.readbackCommandsSent)
        assertEquals(3, result.state.snapshot?.settings?.daysToRun)
        assertTrue(result.verifications.all { it.observedInReadback && it.verified })
    }

    @Test
    fun connectAndLoadRunsInterventionBeforeNextLoadCommand() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf("* SW Ver: 1.2.3 HW Build: 3.5"),
                "EVT" to listOf("* Event:Classic", "* In progress"),
                "GO 0" to listOf("* Not scheduled"),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(
            transport = transport,
            afterCommand = { command, state, activeTransport ->
                if (command != "EVT" || state.snapshot?.status?.eventStartsInSummary != "In Progress") {
                    return@connectAndLoad null
                }
                activeTransport.sendCommands(listOf("GO 0"))
                val responseLines = activeTransport.readAvailableLines()
                DeviceLoadInterventionResult(
                    state = DeviceSessionWorkflow.ingestReportLines(state, responseLines),
                    commandsSent = listOf("GO 0"),
                    linesReceived = responseLines,
                    traceEntries = listOf(
                        SerialTraceEntry(1L, SerialTraceDirection.TX, "GO 0"),
                        SerialTraceEntry(2L, SerialTraceDirection.RX, "* Not scheduled"),
                    ),
                )
            },
        )

        val evtIndex = transport.sentCommands.indexOf("EVT")
        val goStopIndex = transport.sentCommands.indexOf("GO 0")
        val foxIndex = transport.sentCommands.indexOf("FOX")
        assertTrue(evtIndex >= 0)
        assertTrue(goStopIndex > evtIndex)
        assertTrue(foxIndex > goStopIndex)
        assertEquals(transport.sentCommands, result.commandsSent)
        assertEquals(false, result.state.snapshot?.status?.eventEnabled)
    }

    @Test
    fun connectAndLoadQueriesAppInfoWhenBootloaderVersionWasNotSupplied() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf("* SW Ver: 2.0.2 HW Build: 3.5"),
                "INF" to listOf(
                    "* INF product=SignalSlinger update=UPD",
                    "* INF sw=2.0.2 hw=3.5 app=0x2000 baud=115200",
                    "* INF bl=BL0.13 proto=1",
                ),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertEquals("INF", result.commandsSent.last())
        assertEquals("BL0.13", result.state.snapshot?.info?.bootloaderVersion)
        assertEquals(1, result.state.snapshot?.info?.bootloaderProtocolVersion)
    }

    @Test
    fun connectAndLoadAlwaysQueriesAppInfoAndStoresUidWhenBootloaderVersionWasAlreadySupplied() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf(
                    "* SW Ver: 2.0.3 HW Build: 3.5",
                    "* Bootloader: BL0.13 protocol 1",
                ),
                "INF" to listOf(
                    "* INF product=SignalSlinger update=UPD",
                    "* INF sw=2.0.3 hw=3.5 app=0x2000 baud=115200",
                    "* INF bl=BL0.13 proto=1",
                    "* INF uid=314A323536384E171D00321700000000",
                ),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)
        val snapshot = assertNotNull(result.state.snapshot)

        assertEquals("INF", result.commandsSent.last())
        assertTrue(snapshot.info.identityReportReceived)
        assertEquals(
            "314A323536384E171D00321700000000",
            snapshot.info.deviceUniqueId,
        )
        assertEquals("BL0.13", snapshot.info.bootloaderVersion)
        assertEquals(1, snapshot.info.bootloaderProtocolVersion)
    }

    @Test
    fun connectAndLoadRetriesInfAfterMalformedEarlyResponse() {
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "FUN" to listOf("* SW Ver: 2.0.2 HW Build: 3.4"),
                    ),
                scriptedResponseSequences =
                    mapOf(
                        "INF" to
                            listOf(
                                listOf("I\uFFFD\uFFFDINF"),
                                listOf(
                                    "* INF product=SignalSlinger update=UPD",
                                    "* INF sw=2.0.2 hw=3.4 app=0x2000 baud=115200",
                                    "* INF bl=BL0.13 proto=1",
                                ),
                            ),
                    ),
            )

        val result = DeviceSessionController.connectAndLoad(transport)
        val snapshot = assertNotNull(result.state.snapshot)

        assertEquals(listOf("INF", "INF"), transport.sentCommands.filter { it == "INF" })
        assertTrue(snapshot.info.identityReportReceived)
        assertEquals(null, snapshot.info.deviceUniqueId)
        assertEquals("2.0.2", snapshot.info.softwareVersion)
        assertEquals("BL0.13", snapshot.info.bootloaderVersion)
    }

    @Test
    fun refreshClearsPreviousUidWhenRecognizedLegacyInfHasNoUid() {
        val previousState =
            DeviceSessionWorkflow.connected().let { connected ->
                connected.copy(
                    snapshot =
                        assertNotNull(connected.snapshot).copy(
                            info =
                                DeviceInfo(
                                    productName = "SignalSlinger",
                                    identityReportReceived = true,
                                    deviceUniqueId = "314A323536384E171D00321700000000",
                                    softwareVersion = "2.0.3",
                                    hardwareBuild = "3.5",
                                    bootloaderVersion = "BL0.13",
                                    bootloaderProtocolVersion = 1,
                                ),
                        ),
                )
            }
        val transport =
            FakeDeviceTransport(
                scriptedResponses =
                    mapOf(
                        "VER" to
                            listOf(
                                "* SW Ver: 2.0.2 HW Build: 3.5",
                                "* Bootloader: BL0.13 protocol 1",
                            ),
                        "INF" to
                            listOf(
                                "* INF product=SignalSlinger update=UPD",
                                "* INF sw=2.0.2 hw=3.5 app=0x2000 baud=115200",
                                "* INF bl=BL0.13 proto=1",
                            ),
                    ),
            )

        val result = DeviceSessionController.refreshFromDevice(previousState, transport)
        val snapshot = assertNotNull(result.state.snapshot)

        assertEquals("INF", result.commandsSent.last())
        assertTrue(snapshot.info.identityReportReceived)
        assertEquals(null, snapshot.info.deviceUniqueId)
        assertEquals("2.0.2", snapshot.info.softwareVersion)
    }

    @Test
    fun connectAndLoadSetsClassicWhenDeviceReportsNoEvent() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf("* SW Ver: 2.0.0 HW Build: 3.4"),
                "ID" to listOf("* ID:"),
                "FOX" to listOf("""* Fox:Classic Fox 5 "MO5""""),
                "PAT" to listOf("* PAT:MO5"),
                "SPD I" to listOf("* ID SPD:10 WPM"),
                "SPD P" to listOf("* PAT SPD:8 WPM"),
                "CLK" to listOf("* Days to run: 1"),
                "FRE" to listOf("* FRE=3530.0 kHz"),
                "FRE 1" to listOf("* FRE 1=3530.0 kHz"),
                "FRE 2" to listOf("* FRE 2=3550.0 kHz"),
                "FRE 3" to listOf("* FRE 3=3570.0 kHz"),
                "FRE B" to listOf("* FRE B=3600.0 kHz"),
                "BAT" to listOf("* Transmitter = Enabled"),
                "TMP" to listOf("* Temp: 24.2C"),
                "INF" to listOf("* INF bl=BL0.13 proto=1"),
                "EVT C" to listOf("* Event:Classic"),
            ),
            scriptedResponseSequences = mapOf(
                "EVT" to listOf(
                    listOf("* Event:None Set", "* Not scheduled"),
                    listOf("* Event:Classic", "* Not scheduled"),
                ),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertTrue("EVT C" in result.commandsSent)
        assertEquals(EventType.CLASSIC, result.state.snapshot?.settings?.eventType)
        assertEquals(FoxRole.CLASSIC_5, result.state.snapshot?.settings?.foxRole)
        assertEquals("MO5", result.state.snapshot?.settings?.patternText)
        assertFalse(result.state.editableSettings?.hasDirtyFields ?: true)
        assertEquals(transport.sentCommands, result.commandsSent)
    }

    @Test
    fun submitEditsSendsMinimalCommandsAndRefreshesState() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "ID W1FOX" to listOf("* ID: W1FOX"),
                "CLK D 3" to listOf("* Days to run: 3"),
                "FRE B 3580000" to listOf("* FRE B=3580.0 kHz"),
                "ID" to listOf("* ID: W1FOX"),
                "CLK" to listOf("* Days to run: 3"),
                "EVT" to listOf("* Event:Classic"),
                "FRE B" to listOf("* FRE B=3580.0 kHz"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings())
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            stationId = SettingsField("stationId", "Station ID", "N0CALL", "W1FOX"),
            daysToRun = SettingsField("daysToRun", "Days To Run", 1, 3),
            beaconFrequencyHz = SettingsField("beaconFrequencyHz", "Beacon Frequency", 3_570_000L, 3_580_000L),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(
            listOf("ID W1FOX", "CLK D 3", "FRE B 3580000"),
            result.commandsSent,
        )
        assertEquals(listOf("ID", "CLK", "EVT", "FRE B"), result.readbackCommandsSent)
        assertEquals(
            listOf("ID W1FOX", "CLK D 3", "FRE B 3580000", "ID", "CLK", "EVT", "FRE B"),
            transport.sentCommands,
        )
        assertEquals("W1FOX", result.state.snapshot?.settings?.stationId)
        assertEquals(3, result.state.snapshot?.settings?.daysToRun)
        assertEquals(3_580_000L, result.state.snapshot?.settings?.beaconFrequencyHz)
        assertEquals(
            listOf(SettingKey.STATION_ID, SettingKey.DAYS_TO_RUN, SettingKey.BEACON_FREQUENCY_HZ),
            result.verifications.map { it.fieldKey },
        )
        assertTrue(result.verifications.all { it.observedInReadback && it.verified })
        assertFalse(result.state.editableSettings?.hasDirtyFields ?: true)
        assertEquals(emptyList(), result.state.pendingSubmitCommands)
        assertEquals(result.commandsSent.size + result.linesReceived.size, result.submitTraceEntries.size)
        assertEquals(result.readbackCommandsSent.size + result.readbackLinesReceived.size, result.readbackTraceEntries.size)
    }

    @Test
    fun submitEditsWritesAndVerifiesArduconDtmfPassword() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "PWD 2468" to listOf("PWD=2468"),
                "PWD" to listOf("PWD=2468"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings().copy(dtmfPassword = "1357"))
        val state = connected.state.copy(
            snapshot = assertNotNull(connected.state.snapshot).copy(info = DeviceInfo(productName = "Arducon")),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(state.snapshot).settings).copy(
            dtmfPassword = SettingsField("dtmfPassword", "DTMF Password", "1357", "2468"),
        )

        val result = DeviceSessionController.submitEdits(state, editable, transport)

        assertEquals(listOf("PWD 2468"), result.commandsSent)
        assertEquals(listOf("PWD"), result.readbackCommandsSent)
        assertEquals(listOf("SYN 0", "PWD 2468", "PWD", "SYN 2"), transport.sentCommands)
        assertEquals("2468", result.state.snapshot?.settings?.dtmfPassword)
        assertEquals(
            SettingVerification(
                fieldKey = SettingKey.DTMF_PASSWORD,
                expectedValue = "2468",
                actualValue = "2468",
                observedInReadback = true,
                verified = true,
            ),
            result.verifications.single(),
        )
    }

    @Test
    fun submitEditsWritesArduconTemperatureCalibrationAndRefreshesTemperature() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "UTI C -125" to listOf("T Cal= -125"),
                "UTI C" to listOf("T Cal= -125"),
                "UTI" to listOf("T=36.5C", "Max=36.5C", "Thermal Shutdown=50C"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(temperatureCalibration = -110),
        )
        val state = connected.state.copy(
            snapshot = assertNotNull(connected.state.snapshot).copy(info = DeviceInfo(productName = "Arducon")),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(state.snapshot).settings).copy(
            temperatureCalibration = SettingsField("temperatureCalibration", "Temperature Calibration", -110, -125),
        )

        val result = DeviceSessionController.submitEdits(state, editable, transport)

        assertEquals(listOf("UTI C -125"), result.commandsSent)
        assertEquals(listOf("UTI C", "UTI"), result.readbackCommandsSent)
        assertEquals(listOf("SYN 0", "UTI C -125", "UTI C", "UTI", "SYN 2"), transport.sentCommands)
        assertEquals(-125, result.state.snapshot?.settings?.temperatureCalibration)
        assertEquals(36.5, result.state.snapshot?.status?.temperatureC)
        assertEquals(36.5, result.state.snapshot?.status?.maximumTemperatureC)
        assertEquals(50.0, result.state.snapshot?.status?.thermalShutdownThresholdC)
        assertEquals(
            SettingVerification(
                fieldKey = SettingKey.TEMPERATURE_CALIBRATION,
                expectedValue = -125,
                actualValue = -125,
                observedInReadback = true,
                verified = true,
            ),
            result.verifications.single(),
        )
    }

    @Test
    fun submitEditsCanForceDaysToRunWriteEvenWhenUnchanged() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "CLK S 260410151000" to listOf("* Start:Fri 10-apr-2026 15:10:00"),
                "CLK F 260410170000" to listOf("* Finish:Fri 10-apr-2026 17:00:00"),
                "CLK D 3" to listOf("* Days to run: 3"),
                "VER" to listOf("* SW Ver: 1.2 HW Build: 3.5"),
                "ID" to listOf("* ID: N0CALL"),
                "CLK" to listOf(
                    "* Start:Fri 10-apr-2026 15:10:00",
                    "* Finish:Fri 10-apr-2026 17:00:00",
                    "* Days to run: 3",
                ),
                "EVT" to listOf("* Event:Classic"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings().copy(
            startTimeCompact = "260410150000",
            finishTimeCompact = "260410170000",
            daysToRun = 3,
        ))
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            startTimeCompact = SettingsField("startTimeCompact", "Start Time", "260410150000", "260410151000"),
            finishTimeCompact = SettingsField("finishTimeCompact", "Finish Time", "260410170000", "260410170000"),
            daysToRun = SettingsField("daysToRun", "Days To Run", 3, 3),
        )

        val result = DeviceSessionController.submitEdits(
            connected.state,
            editable,
            transport,
            forceWriteKeys = setOf(SettingKey.DAYS_TO_RUN),
        )

        assertEquals(
            listOf("CLK S 260410151000", "CLK F 260410170000", "CLK D 3"),
            result.commandsSent,
        )
        assertEquals(3, result.state.snapshot?.settings?.daysToRun)
        assertEquals(
            listOf(SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN),
            result.verifications.map { it.fieldKey },
        )
        assertTrue(result.verifications.all { it.verified })
    }

    @Test
    fun submitEditsAcceptsUppercaseReadbackForLowercaseTextInput() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "ID w1fox" to listOf("* ID: W1FOX"),
                "PAT moe" to listOf("* PAT:MOE"),
                "ID" to listOf("* ID: W1FOX"),
                "PAT" to listOf("* PAT:MOE"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                eventType = EventType.FOXORING,
                foxRole = FoxRole.FOXORING_1,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            stationId = SettingsField("stationId", "Station ID", "N0CALL", "w1fox"),
            patternText = SettingsField("patternText", "Pattern Text", "MOE", "moe"),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("ID w1fox", "PAT moe"), result.commandsSent)
        assertEquals(listOf("ID", "PAT"), result.readbackCommandsSent)
        assertEquals("W1FOX", result.state.snapshot?.settings?.stationId)
        assertEquals("MOE", result.state.snapshot?.settings?.patternText)
        assertEquals(
            listOf(SettingKey.STATION_ID, SettingKey.PATTERN_TEXT),
            result.verifications.map { it.fieldKey },
        )
        assertTrue(result.verifications.all { it.observedInReadback && it.verified })
    }

    @Test
    fun submitEditsUsesReadbackToCatchVerificationMismatch() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "EVT F" to listOf("* Event:Foxoring"),
                "EVT" to listOf("* Event:Classic"),
                "FOX" to listOf("""* Fox:Classic Fox 1 "MOE""""),
                "PAT" to listOf("* PAT:MOE"),
                "SPD F" to listOf("* FOX-O SPD:8 WPM"),
                "FRE" to listOf("* FRE=3510.0 kHz"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings())
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            eventType = SettingsField("eventType", "Event Type", EventType.CLASSIC, EventType.FOXORING),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("EVT F"), result.commandsSent)
        assertEquals(listOf("EVT", "FOX", "PAT", "SPD F", "FRE"), result.readbackCommandsSent)
        assertEquals(EventType.CLASSIC, result.state.snapshot?.settings?.eventType)
        assertEquals(
            SettingVerification(
                fieldKey = SettingKey.EVENT_TYPE,
                expectedValue = EventType.FOXORING,
                actualValue = EventType.CLASSIC,
                observedInReadback = true,
                verified = false,
            ),
            result.verifications.single(),
        )
    }

    @Test
    fun submitEditsRefreshesFoxRoleAfterEventTypeChange() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "EVT C" to listOf(
                    "* Event:Classic",
                    """* Fox:Classic Fox 3 "MOS"""",
                ),
                "EVT" to listOf("* Event:Classic"),
                "FOX" to listOf("""* Fox:Classic Fox 3 "MOS""""),
                "PAT" to listOf("* PAT:MOS"),
                "SPD P" to listOf("* PAT SPD:8 WPM"),
                "FRE" to listOf("* FRE=3520.0 kHz"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings().copy(
            eventType = EventType.FOXORING,
            foxRole = FoxRole.FOXORING_3,
            defaultFrequencyHz = 3_560_000L,
            lowFrequencyHz = 3_520_000L,
            mediumFrequencyHz = 3_540_000L,
            highFrequencyHz = 3_560_000L,
            beaconFrequencyHz = 3_600_000L,
        ))
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            eventType = SettingsField("eventType", "Event Type", EventType.FOXORING, EventType.CLASSIC),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("EVT C"), result.commandsSent)
        assertEquals(listOf("EVT", "FOX", "PAT", "SPD P", "FRE"), result.readbackCommandsSent)
        assertEquals(EventType.CLASSIC, result.state.snapshot?.settings?.eventType)
        assertEquals(FoxRole.CLASSIC_3, result.state.snapshot?.settings?.foxRole)
        assertEquals("MOS", result.state.snapshot?.settings?.patternText)
        assertEquals(8, result.state.snapshot?.settings?.patternCodeSpeedWpm)
        assertEquals(3_520_000L, result.state.snapshot?.settings?.defaultFrequencyHz)
    }

    @Test
    fun submitEditsRefreshesCurrentFrequencyAfterFoxRoleChange() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "FOX 2" to listOf("""* Fox:Foxoring "Medium Freq" Fox"""),
                "FOX" to listOf("""* Fox:Foxoring "Medium Freq" Fox"""),
                "PAT" to listOf("* PAT:MOI"),
                "SPD F" to listOf("* FOX-O SPD:8 WPM"),
                "FRE" to listOf("* FRE=3540.0 kHz"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(FakeDeviceTransport(), sampleSettings().copy(
            eventType = EventType.FOXORING,
            foxRole = FoxRole.FOXORING_1,
            defaultFrequencyHz = 3_520_000L,
            lowFrequencyHz = 3_520_000L,
            mediumFrequencyHz = 3_540_000L,
            highFrequencyHz = 3_560_000L,
            beaconFrequencyHz = 3_600_000L,
        ))
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            foxRole = SettingsField("foxRole", "Fox Role (FOX)", FoxRole.FOXORING_1, FoxRole.FOXORING_2),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("FOX 2"), result.commandsSent)
        assertEquals(listOf("FOX", "PAT", "SPD F", "FRE"), result.readbackCommandsSent)
        assertEquals(FoxRole.FOXORING_2, result.state.snapshot?.settings?.foxRole)
        assertEquals("MOI", result.state.snapshot?.settings?.patternText)
        assertEquals(3_540_000L, result.state.snapshot?.settings?.defaultFrequencyHz)
        assertEquals(
            listOf("FOX 2", "FOX", "PAT", "SPD F", "FRE"),
            transport.sentCommands,
        )
    }

    @Test
    fun connectAndLoadUsesFoxoringPatternSpeedReadCommand() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "VER" to listOf("* SW Ver: 1.2.3 HW Build: 3.5"),
                "ID" to listOf("* ID: W1FOX"),
                "EVT" to listOf("* Event:Foxoring"),
                "FOX" to listOf("""* Fox:Foxoring "High Freq" Fox"""),
                "PAT" to listOf("* PAT:MOH"),
                "SPD I" to listOf("* ID SPD:20 WPM"),
                "SPD F" to listOf("* FOX-O SPD:8 WPM"),
                "CLK" to listOf(
                    "* Start:not set",
                    "* Finish:not set",
                ),
                "FRE" to listOf("* FRE=3560.0 kHz"),
                "FRE 1" to listOf("* FRE 1=3520.0 kHz"),
                "FRE 2" to listOf("* FRE 2=3540.0 kHz"),
                "FRE 3" to listOf("* FRE 3=3560.0 kHz"),
                "FRE B" to listOf("* FRE B=3600.0 kHz"),
                "BAT" to listOf("* thresh   = 3.8 Volts"),
                "TMP" to listOf("* Temp: 20.9C"),
            ),
        )

        val result = DeviceSessionController.connectAndLoad(transport)

        assertTrue("SPD F" in result.commandsSent)
        assertFalse("SPD P" in result.commandsSent)
        assertEquals(8, result.state.snapshot?.settings?.patternCodeSpeedWpm)
    }

    @Test
    fun submitEditsUsesFoxoringPatternSpeedWriteAndReadbackCommands() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "SPD F 8" to listOf("* FOX-O SPD:8 WPM"),
                "SPD F" to listOf("* FOX-O SPD:8 WPM"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                eventType = EventType.FOXORING,
                patternCodeSpeedWpm = 12,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            patternCodeSpeedWpm = SettingsField("patternCodeSpeedWpm", "Pattern Speed", 12, 8),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("SPD F 8"), result.commandsSent)
        assertEquals(listOf("SPD F"), result.readbackCommandsSent)
        assertEquals(listOf("SPD F 8", "SPD F"), transport.sentCommands)
        assertTrue(result.verifications.all { it.observedInReadback && it.verified })
    }

    @Test
    fun submitEditsUsesClassicPatternSpeedWriteAndReadbackCommands() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "SPD P 8" to listOf("* PAT SPD:8 WPM"),
                "SPD P" to listOf("* PAT SPD:8 WPM"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                eventType = EventType.CLASSIC,
                patternCodeSpeedWpm = 12,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            patternCodeSpeedWpm = SettingsField("patternCodeSpeedWpm", "Pattern Speed", 12, 8),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("SPD P 8"), result.commandsSent)
        assertEquals(listOf("SPD P"), result.readbackCommandsSent)
        assertEquals(listOf("SPD P 8", "SPD P"), transport.sentCommands)
        assertTrue(result.verifications.all { it.observedInReadback && it.verified })
    }

    @Test
    fun submitEditsUsesFullReloadVerificationForFinishTime() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "CLK F 260410172000" to listOf("* Finish:Fri 10-apr-2026 17:20:00"),
                "CLK" to listOf(
                    "* Time:Fri 10-apr-2026 14:22:33",
                    "* Start:Fri 10-apr-2026 15:00:00",
                    "* Finish:Fri 10-apr-2026 17:20:00",
                    "* Days to run: 3",
                ),
                "EVT" to listOf("* Event:Classic"),
                "VER" to listOf("* SW Ver: 1.2.3 HW Build: 3.5"),
                "ID" to listOf("* ID: N0CALL"),
                "FOX" to listOf("""* Fox:Classic Fox 1 "TEST""""),
                "PAT" to listOf("* PAT:TEST"),
                "SPD I" to listOf("* ID SPD:8 WPM"),
                "SPD P" to listOf("* PAT SPD:12 WPM"),
                "FRE" to listOf("* FRE=3550.0 kHz"),
                "FRE 1" to listOf("* FRE 1=3510.0 kHz"),
                "FRE 2" to listOf("* FRE 2=3550.0 kHz"),
                "FRE 3" to listOf("* FRE 3=3590.0 kHz"),
                "FRE B" to listOf("* FRE B=3570.0 kHz"),
                "BAT" to listOf(
                    "* Int. Bat = 4.1 Volts",
                    "* thresh   = 3.5 Volts",
                    "* Ext. Bat =12.8 Volts",
                    "* Ext. Bat. Ctrl = OFF",
                    "* Transmitter = Enabled",
                ),
                "TMP" to listOf("* Temp: 20.9C"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                currentTimeCompact = "260410142233",
                startTimeCompact = "260410150000",
                finishTimeCompact = "260410171500",
                daysToRun = 3,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            finishTimeCompact = SettingsField("finishTimeCompact", "Finish Time", "260410171500", "260410172000"),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("CLK F 260410172000"), result.commandsSent)
        assertEquals(
            listOf("CLK", "EVT", "VER") +
                com.openardf.serialslinger.protocol.SignalSlingerFirmwareSupport.resolve("1.2.3").loadCommandsAfterVersion +
                listOf("INF"),
            result.readbackCommandsSent,
        )
        assertTrue("VER" in transport.sentCommands)
        assertEquals("260410172000", result.state.snapshot?.settings?.finishTimeCompact)
        assertEquals(
            SettingVerification(
                fieldKey = SettingKey.FINISH_TIME,
                expectedValue = "260410172000",
                actualValue = "260410172000",
                observedInReadback = true,
                verified = true,
            ),
            result.verifications.single(),
        )
    }

    @Test
    fun submitEditsAllowsSmallClockDriftWhenVerifyingCurrentTime() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "CLK T 260410142233" to listOf("* Time:Fri 10-apr-2026 14:22:33"),
                "CLK" to listOf(
                    "* Time:Fri 10-apr-2026 14:22:35",
                    "* Start:Fri 10-apr-2026 15:00:00",
                    "* Finish:Fri 10-apr-2026 17:15:00",
                    "* Days to run: 3",
                ),
                "EVT" to listOf("* Event:Classic"),
                "VER" to listOf("* SW Ver: 1.2.3 HW Build: 3.5"),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                currentTimeCompact = "260410142230",
                startTimeCompact = "260410150000",
                finishTimeCompact = "260410171500",
                daysToRun = 3,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            currentTimeCompact = SettingsField("currentTimeCompact", "Current Time", "260410142230", "260410142233"),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("CLK T 260410142233"), result.commandsSent)
        assertEquals("260410142235", result.state.snapshot?.settings?.currentTimeCompact)
        assertEquals(
            SettingVerification(
                fieldKey = SettingKey.CURRENT_TIME,
                expectedValue = "260410142233",
                actualValue = "260410142235",
                observedInReadback = true,
                verified = true,
            ),
            result.verifications.single(),
        )
    }

    @Test
    fun submitEditsCanSkipFullReloadVerificationForCurrentTime() {
        val transport = FakeDeviceTransport(
            scriptedResponses = mapOf(
                "CLK T 260410142233" to listOf("* Time:Fri 10-apr-2026 14:22:33"),
                "CLK" to listOf(
                    "* Time:Fri 10-apr-2026 14:22:34",
                    "* Start:Fri 10-apr-2026 15:00:00",
                    "* Finish:Fri 10-apr-2026 17:15:00",
                    "* Days to run: 3",
                ),
                "EVT" to listOf(
                    "* Event:Classic",
                    "* Not scheduled",
                ),
            ),
        )

        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                currentTimeCompact = "260410142230",
                startTimeCompact = "260410150000",
                finishTimeCompact = "260410171500",
                daysToRun = 3,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            currentTimeCompact = SettingsField("currentTimeCompact", "Current Time", "260410142230", "260410142233"),
        )

        val result = DeviceSessionController.submitEdits(
            connected.state,
            editable,
            transport,
            allowFullReloadVerification = false,
        )

        assertEquals(listOf("CLK T 260410142233"), result.commandsSent)
        assertEquals(listOf("CLK", "EVT"), result.readbackCommandsSent)
        assertFalse("VER" in transport.sentCommands)
        assertEquals("260410142234", result.state.snapshot?.settings?.currentTimeCompact)
    }

    @Test
    fun submitEditsReportsUnobservedVerificationWhenDeviceDoesNotAnswer() {
        val transport = FakeDeviceTransport()
        val connected = DeviceSessionController.connectAndLoad(
            FakeDeviceTransport(),
            sampleSettings().copy(
                startTimeCompact = "260427073000",
                finishTimeCompact = "260427080000",
                daysToRun = 1,
            ),
        )
        val editable = EditableDeviceSettings.fromDeviceSettings(assertNotNull(connected.state.snapshot).settings).copy(
            startTimeCompact = SettingsField("startTimeCompact", "Start Time", "260427073000", "260429180000"),
            finishTimeCompact = SettingsField("finishTimeCompact", "Finish Time", "260427080000", "260429183000"),
        )

        val result = DeviceSessionController.submitEdits(connected.state, editable, transport)

        assertEquals(listOf("CLK S 260429180000", "CLK F 260429183000"), result.commandsSent)
        assertEquals(0, result.linesReceived.size)
        assertEquals(0, result.readbackLinesReceived.size)
        assertEquals(
            listOf(
                SettingVerification(
                    fieldKey = SettingKey.START_TIME,
                    expectedValue = "260429180000",
                    actualValue = null,
                    observedInReadback = false,
                    verified = false,
                ),
                SettingVerification(
                    fieldKey = SettingKey.FINISH_TIME,
                    expectedValue = "260429183000",
                    actualValue = null,
                    observedInReadback = false,
                    verified = false,
                ),
            ),
            result.verifications,
        )
    }

    @Test
    fun disconnectMarksStateAsDisconnected() {
        val transport = FakeDeviceTransport()
        val loaded = DeviceSessionController.connectAndLoad(transport, sampleSettings())

        val disconnected = DeviceSessionController.disconnect(loaded.state, transport)

        assertFalse(transport.isConnected)
        assertEquals(ConnectionState.DISCONNECTED, disconnected.connectionState)
        assertEquals(ConnectionState.DISCONNECTED, disconnected.snapshot?.status?.connectionState)
    }

    private fun sampleSettings(): DeviceSettings {
        return DeviceSettings(
            stationId = "N0CALL",
            eventType = EventType.CLASSIC,
            foxRole = FoxRole.CLASSIC_1,
            patternText = "TEST",
            idCodeSpeedWpm = 8,
            patternCodeSpeedWpm = 12,
            currentTimeCompact = null,
            startTimeCompact = null,
            finishTimeCompact = null,
            daysToRun = 1,
            defaultFrequencyHz = 3_550_000L,
            lowFrequencyHz = 3_510_000L,
            mediumFrequencyHz = 3_550_000L,
            highFrequencyHz = 3_590_000L,
            beaconFrequencyHz = 3_570_000L,
            lowBatteryThresholdVolts = 3.5,
            externalBatteryControlMode = ExternalBatteryControlMode.OFF,
            transmissionsEnabled = true,
        )
    }
}
