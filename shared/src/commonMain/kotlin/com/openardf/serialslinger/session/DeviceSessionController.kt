package com.openardf.serialslinger.session

import com.openardf.serialslinger.model.ConnectionState
import com.openardf.serialslinger.model.DeviceInfo
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.DeviceSnapshot
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.SettingKey
import com.openardf.serialslinger.model.TargetPowerConfirmation
import com.openardf.serialslinger.model.WritePlan
import com.openardf.serialslinger.platform.platformCurrentTimeMillis
import com.openardf.serialslinger.platform.platformSleep
import com.openardf.serialslinger.protocol.DeviceReportUpdate
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareSupport
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareVersion
import com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec
import com.openardf.serialslinger.transport.DeviceTransport

data class DeviceLoadResult(
    val state: DeviceSessionState,
    val commandsSent: List<String>,
    val linesReceived: List<String>,
    val traceEntries: List<SerialTraceEntry>,
)

class IncompleteDeviceReloadException(
    message: String,
    val traceEntries: List<SerialTraceEntry>,
) : IllegalStateException(message)

data class DeviceLoadInterventionResult(
    val state: DeviceSessionState,
    val commandsSent: List<String>,
    val linesReceived: List<String>,
    val traceEntries: List<SerialTraceEntry>,
)

data class DeviceIdentityProbeResult(
    val deviceUniqueId: String?,
    val recognizedInfoResponse: Boolean,
    val attemptCount: Int,
    val linesReceived: List<String>,
    val traceEntries: List<SerialTraceEntry>,
) {
    val observation: DeviceIdentityObservation
        get() = DeviceIdentityObservation(recognizedInfoResponse, deviceUniqueId)

    fun comparisonWith(expected: DeviceIdentityObservation): DeviceIdentityComparison =
        observation.comparisonWith(expected)
}

data class DeviceIdentityObservation(
    val recognizedInfoResponse: Boolean,
    val deviceUniqueId: String?,
)

fun DeviceIdentityObservation.comparisonWith(expected: DeviceIdentityObservation): DeviceIdentityComparison =
    when {
        !recognizedInfoResponse ->
            DeviceIdentityComparison.UNAVAILABLE
        !expected.recognizedInfoResponse ->
            DeviceIdentityComparison.NEWLY_IDENTIFIED
        expected.deviceUniqueId == null && deviceUniqueId == null ->
            DeviceIdentityComparison.INDISTINGUISHABLE
        expected.deviceUniqueId == deviceUniqueId ->
            DeviceIdentityComparison.MATCH
        else ->
            DeviceIdentityComparison.CHANGED
    }

fun DeviceInfo.deviceIdentityObservation(): DeviceIdentityObservation =
    DeviceIdentityObservation(
        recognizedInfoResponse =
            (identityReportReceived && deviceUniqueId != null &&
                (productName == null || productName.equals("SignalSlinger", ignoreCase = true))) ||
                (
                    productName.equals("SignalSlinger", ignoreCase = true) &&
                        softwareVersion != null &&
                        !SignalSlingerFirmwareSupport.supportsDeviceUniqueId(softwareVersion)
                ),
        deviceUniqueId = deviceUniqueId,
    )

fun DeviceIdentityObservation.deviceIdentityLabel(): String =
    deviceUniqueId?.let { "unit $it" }
        ?: if (recognizedInfoResponse) "a legacy firmware unit" else "an unverified device"

enum class DeviceIdentityComparison {
    MATCH,
    NEWLY_IDENTIFIED,
    CHANGED,
    INDISTINGUISHABLE,
    UNAVAILABLE,
}

enum class DeviceIdentityCheckPurpose {
    PASSIVE,
    BEFORE_OPERATION,
}

enum class DeviceIdentityDecision {
    CONTINUE,
    CANCEL,
    RELOAD_AND_CANCEL,
}

fun DeviceIdentityComparison.decisionFor(purpose: DeviceIdentityCheckPurpose): DeviceIdentityDecision {
    return when (this) {
        DeviceIdentityComparison.MATCH -> DeviceIdentityDecision.CONTINUE
        DeviceIdentityComparison.NEWLY_IDENTIFIED, DeviceIdentityComparison.CHANGED -> DeviceIdentityDecision.RELOAD_AND_CANCEL
        DeviceIdentityComparison.INDISTINGUISHABLE -> DeviceIdentityDecision.CONTINUE
        DeviceIdentityComparison.UNAVAILABLE ->
            if (purpose == DeviceIdentityCheckPurpose.PASSIVE) {
                DeviceIdentityDecision.CONTINUE
            } else {
                DeviceIdentityDecision.CANCEL
            }
    }
}

fun DeviceIdentityObservation.reloadReason(expected: DeviceIdentityObservation, port: String): String =
    if (expected.recognizedInfoResponse) {
        "The SignalSlinger on $port changed from " +
            "${expected.deviceIdentityLabel()} to ${deviceIdentityLabel()}."
    } else {
        "Identified ${deviceIdentityLabel()} on $port. The previous settings load did not establish its identity."
    }

class DeviceIdentityCheckException(
    val port: String,
    val expected: DeviceIdentityObservation,
    val result: DeviceIdentityProbeResult,
    val decision: DeviceIdentityDecision,
    eventChange: Boolean,
) : IllegalStateException(
    buildString {
        val label = port.removePrefix("\\\\.\\")
        if (decision == DeviceIdentityDecision.RELOAD_AND_CANCEL) {
            append(result.observation.reloadReason(expected, label))
            append(" Reloading settings. Review the attached transmitter before applying your edit.")
        } else {
            append(
                when {
                    result.linesReceived.none { it.isNotBlank() } -> "No reply was received on $label."
                    result.linesReceived.any {
                        SignalSlingerProtocolCodec.parseReportLine(it)?.deviceInfoPatch?.productName.equals("SignalSlinger", ignoreCase = true)
                    } ->
                        "SignalSlinger answered on $label, but its device ID could not be read."
                    else -> "Serial data was received on $label, but the transmitter could not be identified."
                },
            )
            append(if (eventChange) " Your event change was not sent." else " The requested operation was not performed.")
            append(" Connect the USB cable directly to the transmitter, then select Find Device.")
        }
    },
)

enum class SerialTraceDirection {
    TX,
    RX;

    val label: String
        get() = name
}

data class SerialTraceEntry(
    val timestampMs: Long,
    val direction: SerialTraceDirection,
    val payload: String,
)

data class SettingVerification(
    val fieldKey: SettingKey,
    val expectedValue: Any?,
    val actualValue: Any?,
    val observedInReadback: Boolean,
    val verified: Boolean,
)

data class DeviceSubmitResult(
    val state: DeviceSessionState,
    val commandsSent: List<String>,
    val linesReceived: List<String>,
    val readbackCommandsSent: List<String>,
    val readbackLinesReceived: List<String>,
    val verifications: List<SettingVerification>,
    val submitTraceEntries: List<SerialTraceEntry>,
    val readbackTraceEntries: List<SerialTraceEntry>,
)

object DeviceSessionController {
    fun reloadReplacementSettings(
        transport: DeviceTransport,
        observed: DeviceIdentityObservation,
        beforeRead: (() -> DeviceLoadResult?)? = null,
        onReportReceived: (() -> Unit)? = null,
        afterCommand: ((String, DeviceSessionState, DeviceTransport) -> DeviceLoadInterventionResult?)? = null,
        progress: ((completed: Int, total: Int) -> Unit)? = null,
        onIncompleteRead: (attempt: Int, IncompleteDeviceReloadException) -> Unit,
    ): DeviceLoadResult {
        fun readVerifiedSettings(): DeviceLoadResult {
            // Start from an empty snapshot. A same-port replacement must never inherit the
            // previous transmitter's schedule or default an unconfigured event to Classic.
            val warmup = beforeRead?.invoke()
            val refreshed = refreshFromDevice(
                state = warmup?.state ?: DeviceSessionWorkflow.connected(),
                transport = transport,
                startEditing = true,
                progress = progress,
                onReportReceived = onReportReceived,
                afterCommand = afterCommand,
                setDefaultEventIfMissing = false,
            )
            val info = refreshed.state.snapshot?.info?.deviceIdentityObservation()
            if (info?.recognizedInfoResponse == true) {
                check(info == observed) { "The attached transmitter changed again. Reload device data to review its settings." }
            }
            val hasSettings = refreshed.linesReceived.any {
                val report = SignalSlingerProtocolCodec.parseReportLine(it)
                report?.settingsPatch != null || report?.deviceStatusPatch != null
            }
            if (info?.recognizedInfoResponse != true || !hasSettings) {
                throw IncompleteDeviceReloadException("No verified settings response was received.", warmup?.traceEntries.orEmpty() + refreshed.traceEntries)
            }
            return refreshed.copy(
                commandsSent = warmup?.commandsSent.orEmpty() + refreshed.commandsSent,
                linesReceived = warmup?.linesReceived.orEmpty() + refreshed.linesReceived,
                traceEntries = warmup?.traceEntries.orEmpty() + refreshed.traceEntries,
            )
        }

        // A swap may be detected before a complete read is possible. Only retry incomplete
        // reads, and never turn this automatic recovery into a settings submission.
        try {
            return readVerifiedSettings()
        } catch (failure: IncompleteDeviceReloadException) {
            onIncompleteRead(1, failure)
            platformSleep(DEVICE_IDENTITY_PROBE_RETRY_SETTLE_MS)
        }
        try {
            return readVerifiedSettings()
        } catch (failure: IncompleteDeviceReloadException) {
            onIncompleteRead(2, failure)
            throw failure
        }
    }

    fun confirmCloneTarget(
        transport: DeviceTransport,
        expected: DeviceSnapshot,
        refreshed: DeviceSnapshot,
        port: String,
        template: DeviceSettings,
        eventInProgress: Boolean,
        confirmPower: ((String) -> Boolean)?,
    ): Boolean {
        // Show only the selected unit's report. The adapter can stay connected during a swap
        // while the operator decides, so probe again immediately before GO 0, outside MAS.
        verifyCloneTarget(transport, expected, refreshed, port, beforeWrite = false)
        check(refreshed.capabilities.supportsScheduling && (template.daysToRun == 1 || refreshed.capabilities.supportsDaysToRun)) {
            "This target cannot preserve the saved schedule. Clone cancelled before writing."
        }
        // MAS sends FRE X from the spare. A missed FRE reply otherwise becomes a zero write.
        check(!refreshed.capabilities.supportsFrequencyProfiles || refreshed.settings.defaultFrequencyHz > 0L) {
            "The target did not report its frequency. Reload the attached device and select Clone again."
        }
        if (!TargetPowerConfirmation.confirmClone(refreshed, template, eventInProgress, confirmPower)) return false
        verifyCloneTarget(transport, expected, refreshed, port)
        return true
    }

    fun verifyCloneTarget(
        transport: DeviceTransport,
        expected: DeviceSnapshot,
        refreshed: DeviceSnapshot,
        port: String,
        beforeWrite: Boolean = true,
    ) {
        // Recheck after the settings read and before GO 0 or MAS P. The target is the
        // unit selected by the operator's click, even if the USB adapter stayed connected.
        check(expected.info.productName.equals("SignalSlinger", ignoreCase = true)) {
            "The attached device type changed. Reload its settings, then select Clone again."
        }
        val expectedIdentity = expected.info.deviceIdentityObservation()
        val refreshMatches = refreshed.info.deviceIdentityObservation() == expectedIdentity
        if (!beforeWrite && refreshMatches) return

        withVerifiedDevice(transport, expectedIdentity, port, eventChange = false) {
            check(refreshMatches) {
                "Clone target settings could not be verified. Reload the attached device, then select Clone again."
            }
        }
    }

    fun <T> withVerifiedDevice(
        transport: DeviceTransport,
        expected: DeviceIdentityObservation,
        port: String,
        eventChange: Boolean,
        operation: () -> T,
    ): T {
        val result = probeDeviceIdentity(transport)
        val decision = result.comparisonWith(expected).decisionFor(DeviceIdentityCheckPurpose.BEFORE_OPERATION)
        if (decision != DeviceIdentityDecision.CONTINUE) {
            throw DeviceIdentityCheckException(port, expected, result, decision, eventChange)
        }
        // Only identity reads can retry. Once a write starts, its delivery may be ambiguous.
        return operation()
    }

    fun probeDeviceIdentity(transport: DeviceTransport): DeviceIdentityProbeResult {
        val lines = mutableListOf<String>()
        val trace = mutableListOf<SerialTraceEntry>()
        var attempts = 0

        fun read(command: String): List<String> = exchange(transport, command, trace).also { lines += it }
        fun result(info: DeviceInfo) = DeviceIdentityProbeResult(
            deviceUniqueId = info.deviceUniqueId,
            recognizedInfoResponse = info.deviceIdentityObservation().recognizedInfoResponse,
            attemptCount = attempts,
            linesReceived = lines,
            traceEntries = trace,
        )

        repeat(DEVICE_IDENTITY_PROBE_ATTEMPTS) {
            attempts++
            val response = read("INF")
            val info = reportedInfo(response)
            if (info.deviceIdentityObservation().recognizedInfoResponse) return result(info)

            val helpOnly = response.any { it.trim().equals("* Commands:", ignoreCase = true) }
            if (attempts == 1 && (transport.isSignalSlingerApplicationUsb || helpOnly)) {
                // A previous settings load cannot prove what is on this port now. Require
                // a live SignalSlinger version reply before sending the mesh escape.
                val version = reportedInfo(read("VER"))
                if (version.deviceUniqueId == null && version.deviceIdentityObservation().recognizedInfoResponse) return result(version)
                if (canExitMeshMode(transport, version)) read(EXIT_MESH_MODE)
            }
            if (attempts < DEVICE_IDENTITY_PROBE_ATTEMPTS) platformSleep(DEVICE_IDENTITY_PROBE_RETRY_SETTLE_MS)
        }
        return result(DeviceInfo())
    }

    private fun reportedInfo(lines: List<String>): DeviceInfo =
        requireNotNull(DeviceSessionWorkflow.ingestReportLines(DeviceSessionWorkflow.connected(), lines).snapshot).info

    private fun canExitMeshMode(transport: DeviceTransport, info: DeviceInfo): Boolean =
        transport.isSignalSlingerApplicationUsb && info.productName.equals("SignalSlinger", ignoreCase = true) &&
            SignalSlingerFirmwareVersion.parse(info.softwareVersion) != null &&
            SignalSlingerFirmwareSupport.supportsDeviceUniqueId(info.softwareVersion)

    fun connectAndLoad(
        transport: DeviceTransport,
        baseSettings: DeviceSettings = DeviceSettings.empty(),
        progress: ((completed: Int, total: Int) -> Unit)? = null,
        onReportReceived: (() -> Unit)? = null,
        afterCommand: ((
            command: String,
            state: DeviceSessionState,
            transport: DeviceTransport,
        ) -> DeviceLoadInterventionResult?)? = null,
        suspendArduconTransmissions: Boolean = false,
        resumeArduconTransmissions: Boolean = true,
        setDefaultEventIfMissing: Boolean = true,
    ): DeviceLoadResult {
        transport.connect()
        val connectedState = DeviceSessionWorkflow.connected(baseSettings)
        return refreshFromDevice(
            connectedState,
            transport,
            startEditing = true,
            progress = progress,
            onReportReceived = onReportReceived,
            afterCommand = afterCommand,
            suspendArduconTransmissions = suspendArduconTransmissions,
            resumeArduconTransmissions = resumeArduconTransmissions,
            setDefaultEventIfMissing = setDefaultEventIfMissing,
        )
    }

    fun refreshFromDevice(
        state: DeviceSessionState,
        transport: DeviceTransport,
        startEditing: Boolean = false,
        progress: ((completed: Int, total: Int) -> Unit)? = null,
        onReportReceived: (() -> Unit)? = null,
        afterCommand: ((
            command: String,
            state: DeviceSessionState,
            transport: DeviceTransport,
        ) -> DeviceLoadInterventionResult?)? = null,
        suspendArduconTransmissions: Boolean = false,
        resumeArduconTransmissions: Boolean = true,
        setDefaultEventIfMissing: Boolean = true,
    ): DeviceLoadResult {
        val commands = mutableListOf<String>()
        val lines = mutableListOf<String>()
        val traceEntries = mutableListOf<SerialTraceEntry>()
        var updatedState = state.copy(connectionState = ConnectionState.CONNECTED)
        var identityReportReceivedDuringLoad = false
        val bootstrapCommands = SignalSlingerFirmwareSupport.bootstrapLoadCommands()
        var reportReceived = false
        fun notifyReportReceived(responseLines: List<String>) {
            if (!reportReceived && responseLines.any { SignalSlingerProtocolCodec.parseReportLine(it) != null }) {
                reportReceived = true
                onReportReceived?.invoke()
            }
        }
        progress?.invoke(0, bootstrapCommands.size.coerceAtLeast(1))

        if (suspendArduconTransmissions) {
            val intervention = stopArduconTransmissions(updatedState, transport)
            commands += intervention.commandsSent
            lines += intervention.linesReceived
            traceEntries += intervention.traceEntries
            notifyReportReceived(intervention.linesReceived)
            updatedState = intervention.state
        }

        for (command in bootstrapCommands) {
            updatedState = sendCommandAndIngest(
                command = command,
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
            afterCommand?.invoke(command, updatedState, transport)?.let { intervention ->
                commands += intervention.commandsSent
                lines += intervention.linesReceived
                traceEntries += intervention.traceEntries
                notifyReportReceived(intervention.linesReceived)
                updatedState = intervention.state
            }
            progress?.invoke(commands.size, bootstrapCommands.size.coerceAtLeast(1))
        }

        // Use this load's live bootstrap reply. A refresh may have started with a stale snapshot.
        val bootstrapInfo = reportedInfo(lines)

        if (updatedState.snapshot?.info?.softwareVersion.isNullOrBlank() && updatedState.snapshot?.info?.productName.isNullOrBlank()) {
            val command = "INF"
            updatedState = updatedState.preparingForIdentityReport()
            updatedState = sendCommandAndIngest(
                command = command,
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
            afterCommand?.invoke(command, updatedState, transport)?.let { intervention ->
                commands += intervention.commandsSent
                lines += intervention.linesReceived
                traceEntries += intervention.traceEntries
                notifyReportReceived(intervention.linesReceived)
                updatedState = intervention.state
            }
            identityReportReceivedDuringLoad =
                updatedState.snapshot?.info?.identityReportReceived == true
        }

        val firmwareProfile = SignalSlingerFirmwareSupport.resolve(
            softwareVersion = updatedState.snapshot?.info?.softwareVersion,
            productName = updatedState.snapshot?.info?.productName,
        )
        updatedState = updatedState.copy(
            snapshot = updatedState.snapshot?.copy(capabilities = firmwareProfile.capabilities),
        )
        val totalCommands = bootstrapCommands.size + firmwareProfile.loadCommandsAfterVersion.size + 1
        progress?.invoke(commands.size, totalCommands.coerceAtLeast(1))
        for (command in firmwareProfile.loadCommandsAfterVersion) {
            val resolvedCommand = resolvePatternSpeedReadCommand(
                command = command,
                eventType = updatedState.snapshot?.settings?.eventType,
            )
            updatedState = sendCommandAndIngest(
                command = resolvedCommand,
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
            afterCommand?.invoke(resolvedCommand, updatedState, transport)?.let { intervention ->
                commands += intervention.commandsSent
                lines += intervention.linesReceived
                traceEntries += intervention.traceEntries
                notifyReportReceived(intervention.linesReceived)
                updatedState = intervention.state
            }
            progress?.invoke(commands.size, totalCommands.coerceAtLeast(1))
        }

        val signalSlingerLoaded =
            updatedState.snapshot?.info?.productName.equals("SignalSlinger", ignoreCase = true)
        if (
            (signalSlingerLoaded && !identityReportReceivedDuringLoad) ||
            (!signalSlingerLoaded && updatedState.snapshot?.info?.bootloaderVersion.isNullOrBlank())
        ) {
            val command = "INF"
            updatedState = updatedState.preparingForIdentityReport()
            updatedState = sendCommandAndIngest(
                command = command,
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
            afterCommand?.invoke(command, updatedState, transport)?.let { intervention ->
                commands += intervention.commandsSent
                lines += intervention.linesReceived
                traceEntries += intervention.traceEntries
                notifyReportReceived(intervention.linesReceived)
                updatedState = intervention.state
            }
            progress?.invoke(commands.size, totalCommands.coerceAtLeast(1))
        }

        if (signalSlingerLoaded && updatedState.snapshot?.info?.deviceUniqueId == null &&
            canExitMeshMode(transport, bootstrapInfo)
        ) {
            commands += EXIT_MESH_MODE
            lines += exchange(transport, EXIT_MESH_MODE, traceEntries)
            updatedState = sendCommandAndIngest(
                "INF", updatedState.preparingForIdentityReport(), transport, commands, lines, traceEntries, ::notifyReportReceived,
            )
            progress?.invoke(commands.size, commands.size)
        }

        // Selecting Classic writes EVT C. A reload for review must show the attached
        // transmitter's settings even when it genuinely has no event selected.
        if (setDefaultEventIfMissing &&
            (!signalSlingerLoaded || updatedState.snapshot?.info?.deviceIdentityObservation()?.recognizedInfoResponse == true)
        ) {
            updatedState = normalizeMissingEventType(
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
        }

        // A probe without a UID cannot establish ownership of history from an earlier load.
        updatedState.snapshot?.let { snapshot ->
            if (snapshot.info.deviceUniqueId == null &&
                (snapshot.status.sessionHistoryDeviceUniqueId != null || snapshot.status.hardwareFaultDeviceUniqueId != null)
            ) {
                updatedState = updatedState.copy(snapshot = snapshot.copy(status = snapshot.status.copy(
                    sessionReport = null, sessionHistory = emptyList(), sessionHistoryDeviceUniqueId = null,
                    hardwareFaults = emptyList(), hardwareFaultDeviceUniqueId = null,
                )))
            }
        }

        // EVT precedes CLK/INF in the load plan because later reads depend on its event type.
        // Initial schedule discovery or a changed device can invalidate that early session
        // report. Read a fresh outcome after the schedule and identity have been established.
        if (updatedState.snapshot?.status?.sessionReport == null && lines.any {
                SignalSlingerProtocolCodec.parseReportLine(it)?.deviceStatusPatch?.sessionReport != null
            }) {
            updatedState = sendCommandAndIngest(
                command = "EVT",
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = ::notifyReportReceived,
            )
            afterCommand?.invoke("EVT", updatedState, transport)?.let { intervention ->
                commands += intervention.commandsSent
                lines += intervention.linesReceived
                traceEntries += intervention.traceEntries
                notifyReportReceived(intervention.linesReceived)
                updatedState = intervention.state
            }
            progress?.invoke(commands.size, commands.size)
        }

        if (startEditing && updatedState.editableSettings == null) {
            updatedState = DeviceSessionWorkflow.startEditing(updatedState)
        }

        if (suspendArduconTransmissions && resumeArduconTransmissions) {
            val intervention = resumeArduconClockControlledEvent(updatedState, transport)
            commands += intervention.commandsSent
            lines += intervention.linesReceived
            traceEntries += intervention.traceEntries
            notifyReportReceived(intervention.linesReceived)
            updatedState = intervention.state
        }

        return DeviceLoadResult(
            state = updatedState,
            commandsSent = commands,
            linesReceived = lines,
            traceEntries = traceEntries,
        )
    }

    // CR terminates any partial input so '@' is the first byte on a fresh firmware line.
    private const val EXIT_MESH_MODE = "\r@"
    private const val DEVICE_IDENTITY_PROBE_ATTEMPTS = 3
    private const val DEVICE_IDENTITY_PROBE_RETRY_SETTLE_MS = 150L

    private fun DeviceSessionState.preparingForIdentityReport(): DeviceSessionState =
        copy(
            snapshot =
                snapshot?.copy(
                    info =
                        snapshot.info.copy(
                            identityReportReceived = false,
                            deviceUniqueId = null,
                        ),
                ),
        )

    private fun normalizeMissingEventType(
        state: DeviceSessionState,
        transport: DeviceTransport,
        commands: MutableList<String>,
        lines: MutableList<String>,
        traceEntries: MutableList<SerialTraceEntry>,
        notifyReportReceived: (List<String>) -> Unit,
    ): DeviceSessionState {
        if (state.snapshot?.settings?.eventType != EventType.NONE || !observedEventTypeNone(lines)) {
            return state
        }

        var updatedState = sendCommandAndIngest(
            command = "EVT C",
            state = state,
            transport = transport,
            commands = commands,
            lines = lines,
            traceEntries = traceEntries,
            notifyReportReceived = notifyReportReceived,
        )

        val readbackCommands = listOf("EVT", "FOX", "PAT", "SPD P", "FRE")
        for (command in readbackCommands) {
            val resolvedCommand = resolvePatternSpeedReadCommand(
                command = command,
                eventType = updatedState.snapshot?.settings?.eventType,
            )
            updatedState = sendCommandAndIngest(
                command = resolvedCommand,
                state = updatedState,
                transport = transport,
                commands = commands,
                lines = lines,
                traceEntries = traceEntries,
                notifyReportReceived = notifyReportReceived,
            )
        }

        return updatedState
    }

    private fun observedEventTypeNone(lines: List<String>): Boolean {
        return lines.any { line ->
            SignalSlingerProtocolCodec.parseReportLine(line)?.settingsPatch?.eventType == EventType.NONE
        }
    }

    private fun exchange(
        transport: DeviceTransport,
        command: String,
        traceEntries: MutableList<SerialTraceEntry>,
    ): List<String> {
        val sentAtMs = platformCurrentTimeMillis()
        transport.sendCommands(listOf(command))
        traceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command.replace("\r", "\\r"))
        if (command == EXIT_MESH_MODE) platformSleep(DEVICE_IDENTITY_PROBE_RETRY_SETTLE_MS)
        val responseLines = transport.readAvailableLines()
        val receivedAtMs = platformCurrentTimeMillis()
        traceEntries += responseLines.map { line ->
            SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
        }
        return responseLines
    }

    private fun sendCommandAndIngest(
        command: String,
        state: DeviceSessionState,
        transport: DeviceTransport,
        commands: MutableList<String>,
        lines: MutableList<String>,
        traceEntries: MutableList<SerialTraceEntry>,
        notifyReportReceived: (List<String>) -> Unit,
    ): DeviceSessionState {
        val responseLines = exchange(transport, command, traceEntries)
        commands += command
        lines += responseLines
        notifyReportReceived(responseLines)
        return DeviceSessionWorkflow.ingestReportLines(state, responseLines)
    }

    fun stopArduconTransmissions(
        state: DeviceSessionState,
        transport: DeviceTransport,
    ): DeviceLoadInterventionResult =
        sendInterventionCommand("SYN 0", state, transport)

    fun resumeArduconClockControlledEvent(
        state: DeviceSessionState,
        transport: DeviceTransport,
    ): DeviceLoadInterventionResult =
        sendInterventionCommand("SYN 2", state, transport)

    fun sendInterventionCommand(
        command: String,
        state: DeviceSessionState,
        transport: DeviceTransport,
    ): DeviceLoadInterventionResult {
        val commands = mutableListOf<String>()
        val lines = mutableListOf<String>()
        val traceEntries = mutableListOf<SerialTraceEntry>()
        val updatedState = sendCommandAndIngest(
            command = command,
            state = state,
            transport = transport,
            commands = commands,
            lines = lines,
            traceEntries = traceEntries,
            notifyReportReceived = {},
        )
        return DeviceLoadInterventionResult(
            state = updatedState,
            commandsSent = commands,
            linesReceived = lines,
            traceEntries = traceEntries,
        )
    }

    fun submitEdits(
        state: DeviceSessionState,
        editedSettings: EditableDeviceSettings,
        transport: DeviceTransport,
        forceWriteKeys: Set<SettingKey> = emptySet(),
        allowFullReloadVerification: Boolean = true,
        manageArduconTransmissions: Boolean = true,
        progress: ((completed: Int, total: Int) -> Unit)? = null,
    ): DeviceSubmitResult {
        val submission = DeviceSessionWorkflow.submitChanges(state, editedSettings, forceWriteKeys = forceWriteKeys)
        val submitLines = mutableListOf<String>()
        val submitTraceEntries = mutableListOf<SerialTraceEntry>()
        val validatedSettings = editedSettings.toValidatedDeviceSettings()
        val submissionSnapshot = requireNotNull(submission.state.snapshot) {
            "Cannot submit changes before a device snapshot has been loaded."
        }
        val firmwareProfile = SignalSlingerFirmwareSupport.resolve(
            softwareVersion = submissionSnapshot.info.softwareVersion,
            productName = submissionSnapshot.info.productName,
        )
        val shouldManageArduconTransmissions =
            manageArduconTransmissions &&
                submissionSnapshot.info.productName.equals("Arducon", ignoreCase = true)
        val requiresFullReloadVerification =
            allowFullReloadVerification &&
                requiresFullReloadVerification(submission.writePlan)
        val readbackCommands = buildVerificationReadbackCommands(
            writePlan = submission.writePlan,
            expectedSettings = validatedSettings,
            firmwareProfile = firmwareProfile,
        )
        val reportedReadbackCommands = mutableListOf<String>()
        val totalCommands = (
            submission.commands.size +
                readbackCommands.size +
                if (requiresFullReloadVerification) firmwareProfile.fullLoadCommands.size else 0
        ).coerceAtLeast(1)
        progress?.invoke(0, totalCommands)

        if (shouldManageArduconTransmissions) {
            val intervention = stopArduconTransmissions(submission.state, transport)
            submitTraceEntries += intervention.traceEntries
        }

        for (command in submission.commands) {
            val sentAtMs = platformCurrentTimeMillis()
            transport.sendCommands(listOf(command))
            submitTraceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = platformCurrentTimeMillis()
            submitLines += responseLines
            submitTraceEntries += responseLines.map { line ->
                SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
            }
            progress?.invoke(submitTraceEntries.count { it.direction == SerialTraceDirection.TX }, totalCommands)
        }
        val baseSnapshot = requireNotNull(submission.state.snapshot) {
            "Cannot finalize submission without a loaded snapshot."
        }

        var nextState = submission.state.copy(
            snapshot = baseSnapshot.copy(
                status = baseSnapshot.status.copy(connectionState = ConnectionState.CONNECTED),
                settings = validatedSettings,
            ),
            editableSettings = EditableDeviceSettings.fromDeviceSettings(validatedSettings),
            pendingSubmitCommands = emptyList(),
        )

        if (submitLines.isNotEmpty()) {
            nextState = DeviceSessionWorkflow.ingestReportLines(nextState, submitLines)
        }

        val readbackLines = mutableListOf<String>()
        val readbackTraceEntries = mutableListOf<SerialTraceEntry>()
        val observedReadbackKeys = linkedSetOf<SettingKey>()

        for (command in readbackCommands) {
            reportedReadbackCommands += command
            val sentAtMs = platformCurrentTimeMillis()
            transport.sendCommands(listOf(command))
            readbackTraceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = platformCurrentTimeMillis()
            readbackLines += responseLines
            readbackTraceEntries += responseLines.map { line ->
                SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
            }
            observedReadbackKeys += extractObservedSettingKeys(responseLines)
            nextState = DeviceSessionWorkflow.ingestReportLines(nextState, responseLines)
            progress?.invoke(
                submission.commands.size + readbackTraceEntries.count { it.direction == SerialTraceDirection.TX },
                totalCommands,
            )
        }

        if (requiresFullReloadVerification) {
            val reloadResult = refreshFromDevice(
                nextState,
                transport,
                startEditing = false,
                suspendArduconTransmissions = false,
            )
            reportedReadbackCommands += reloadResult.commandsSent
            readbackLines += reloadResult.linesReceived
            readbackTraceEntries += reloadResult.traceEntries
            observedReadbackKeys += extractObservedSettingKeys(reloadResult.linesReceived)
            nextState = reloadResult.state
            progress?.invoke(totalCommands, totalCommands)
        }

        if (shouldManageArduconTransmissions) {
            val intervention = resumeArduconClockControlledEvent(nextState, transport)
            readbackTraceEntries += intervention.traceEntries
            nextState = intervention.state
        }

        nextState = nextState.copy(
            editableSettings = EditableDeviceSettings.fromDeviceSettings(
                nextState.snapshot?.settings ?: validatedSettings,
            ),
            pendingSubmitCommands = emptyList(),
        )

        val actualSettings = nextState.snapshot?.settings ?: validatedSettings
        val verifications = buildVerifications(
            writePlan = submission.writePlan,
            expectedSettings = validatedSettings,
            actualSettings = actualSettings,
            observedReadbackKeys = observedReadbackKeys,
        )

        return DeviceSubmitResult(
            state = nextState,
            commandsSent = submission.commands,
            linesReceived = submitLines,
            readbackCommandsSent = reportedReadbackCommands,
            readbackLinesReceived = readbackLines,
            verifications = verifications,
            submitTraceEntries = submitTraceEntries,
            readbackTraceEntries = readbackTraceEntries,
        )
    }

    fun disconnect(state: DeviceSessionState, transport: DeviceTransport): DeviceSessionState {
        transport.disconnect()
        val snapshot = state.snapshot ?: DeviceSnapshot()

        return state.copy(
            connectionState = ConnectionState.DISCONNECTED,
            snapshot = snapshot.copy(
                status = snapshot.status.copy(connectionState = ConnectionState.DISCONNECTED),
            ),
            pendingSubmitCommands = emptyList(),
        )
    }

    private fun buildVerificationReadbackCommands(
        writePlan: WritePlan,
        expectedSettings: DeviceSettings,
        firmwareProfile: com.openardf.serialslinger.protocol.SignalSlingerFirmwareProfile,
    ): List<String> {
        val commands = linkedSetOf<String>()

        for (change in writePlan.changes.sortedBy { it.writeOrder }) {
            if (!change.requiresVerification) {
                continue
            }

            commands += verificationCommandsFor(
                fieldKey = change.fieldKey,
                expectedSettings = expectedSettings,
                firmwareProfile = firmwareProfile,
            )
        }

        return commands.toList()
    }

    private fun verificationCommandsFor(
        fieldKey: SettingKey,
        expectedSettings: DeviceSettings,
        firmwareProfile: com.openardf.serialslinger.protocol.SignalSlingerFirmwareProfile,
    ): List<String> {
        val commands = firmwareProfile.verificationReadbackCommands[fieldKey].orEmpty()
        return commands.map { command ->
            resolvePatternSpeedReadCommand(command, expectedSettings.eventType)
        }
    }

    private fun requiresFullReloadVerification(writePlan: WritePlan): Boolean {
        return writePlan.changes.any { change ->
            change.requiresVerification &&
                when (change.fieldKey) {
                    SettingKey.CURRENT_TIME,
                    SettingKey.START_TIME,
                    SettingKey.FINISH_TIME,
                    -> true

                    else -> false
                }
        }
    }

    private fun resolvePatternSpeedReadCommand(
        command: String,
        eventType: EventType?,
    ): String {
        return if (command == "SPD P" && eventType == EventType.FOXORING) {
            "SPD F"
        } else {
            command
        }
    }

    internal fun extractObservedSettingKeys(lines: List<String>): Set<SettingKey> {
        return buildSet {
            for (line in lines) {
                val update = SignalSlingerProtocolCodec.parseReportLine(line) ?: continue
                addAll(extractObservedSettingKeys(update))
            }
        }
    }

    private fun extractObservedSettingKeys(update: DeviceReportUpdate): Set<SettingKey> {
        val patch = update.settingsPatch ?: return emptySet()

        return buildSet {
            if (patch.stationId != null) add(SettingKey.STATION_ID)
            if (patch.eventType != null) add(SettingKey.EVENT_TYPE)
            if (patch.foxRole != null) add(SettingKey.FOX_ROLE)
            if (patch.arduconFoxRoleCode != null) add(SettingKey.ARDUCON_FOX_ROLE)
            if (patch.patternText != null) add(SettingKey.PATTERN_TEXT)
            if (patch.idCodeSpeedWpm != null) add(SettingKey.ID_CODE_SPEED_WPM)
            if (patch.patternCodeSpeedWpm != null) add(SettingKey.PATTERN_CODE_SPEED_WPM)
            if (patch.currentTimeCompact != null) add(SettingKey.CURRENT_TIME)
            if (patch.startTimeCompact != null) add(SettingKey.START_TIME)
            if (patch.finishTimeCompact != null) add(SettingKey.FINISH_TIME)
            if (patch.daysToRun != null) add(SettingKey.DAYS_TO_RUN)
            if (patch.defaultFrequencyHz != null) add(SettingKey.DEFAULT_FREQUENCY_HZ)
            if (patch.lowFrequencyHz != null) add(SettingKey.LOW_FREQUENCY_HZ)
            if (patch.mediumFrequencyHz != null) add(SettingKey.MEDIUM_FREQUENCY_HZ)
            if (patch.highFrequencyHz != null) add(SettingKey.HIGH_FREQUENCY_HZ)
            if (patch.beaconFrequencyHz != null) add(SettingKey.BEACON_FREQUENCY_HZ)
            if (patch.lowBatteryThresholdVolts != null) add(SettingKey.LOW_BATTERY_THRESHOLD_VOLTS)
            if (patch.externalBatteryControlMode != null) add(SettingKey.EXTERNAL_BATTERY_CONTROL_MODE)
            if (patch.transmissionsEnabled != null) add(SettingKey.TRANSMISSIONS_ENABLED)
            if (patch.dtmfPassword != null) add(SettingKey.DTMF_PASSWORD)
            if (patch.amToneFrequency != null) add(SettingKey.AM_TONE_FREQUENCY)
            if (patch.pttResetSetting != null) add(SettingKey.PTT_RESET_SETTING)
            if (patch.temperatureCalibration != null) add(SettingKey.TEMPERATURE_CALIBRATION)
        }
    }

    internal fun buildVerifications(
        writePlan: WritePlan,
        expectedSettings: DeviceSettings,
        actualSettings: DeviceSettings,
        observedReadbackKeys: Set<SettingKey>,
    ): List<SettingVerification> {
        return writePlan.changes
            .sortedBy { it.writeOrder }
            .filter { it.requiresVerification }
            .map { change ->
                val expectedValue = readSettingValue(expectedSettings, change.fieldKey)
                val observedInReadback = change.fieldKey in observedReadbackKeys
                val actualValue = if (observedInReadback) {
                    readSettingValue(actualSettings, change.fieldKey)
                } else {
                    null
                }

                SettingVerification(
                    fieldKey = change.fieldKey,
                    expectedValue = expectedValue,
                    actualValue = actualValue,
                    observedInReadback = observedInReadback,
                    verified = observedInReadback && valuesMatchForVerification(
                        fieldKey = change.fieldKey,
                        expectedValue = expectedValue,
                        actualValue = actualValue,
                    ),
                )
            }
    }

    private fun valuesMatchForVerification(
        fieldKey: SettingKey,
        expectedValue: Any?,
        actualValue: Any?,
    ): Boolean {
        if (expectedValue == actualValue) {
            return true
        }

        return when (fieldKey) {
            SettingKey.STATION_ID,
            SettingKey.PATTERN_TEXT,
            -> {
                val expectedText = expectedValue as? String
                val actualText = actualValue as? String
                expectedText != null &&
                    actualText != null &&
                    expectedText.uppercase() == actualText.uppercase()
            }

            SettingKey.CURRENT_TIME -> {
                val expectedTime = expectedValue as? String
                val actualTime = actualValue as? String
                expectedTime != null &&
                    actualTime != null &&
                    compactTimestampWithinTolerance(expectedTime, actualTime, toleranceSeconds = 5)
            }

            else -> false
        }
    }

    private fun compactTimestampWithinTolerance(
        expected: String,
        actual: String,
        toleranceSeconds: Int,
    ): Boolean {
        if (expected.length != 12 || actual.length != 12 || toleranceSeconds < 0) {
            return false
        }

        if (expected.substring(0, 6) != actual.substring(0, 6)) {
            return false
        }

        val expectedSecondsOfDay = compactTimestampSecondsOfDay(expected) ?: return false
        val actualSecondsOfDay = compactTimestampSecondsOfDay(actual) ?: return false
        return kotlin.math.abs(expectedSecondsOfDay - actualSecondsOfDay) <= toleranceSeconds
    }

    private fun compactTimestampSecondsOfDay(value: String): Int? {
        val hour = value.substring(6, 8).toIntOrNull() ?: return null
        val minute = value.substring(8, 10).toIntOrNull() ?: return null
        val second = value.substring(10, 12).toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) {
            return null
        }
        return hour * 3600 + minute * 60 + second
    }

    private fun readSettingValue(settings: DeviceSettings, fieldKey: SettingKey): Any? {
        return when (fieldKey) {
            SettingKey.STATION_ID -> settings.stationId
            SettingKey.EVENT_TYPE -> settings.eventType
            SettingKey.FOX_ROLE -> settings.foxRole
            SettingKey.ARDUCON_FOX_ROLE -> settings.arduconFoxRoleCode
            SettingKey.PATTERN_TEXT -> settings.patternText
            SettingKey.ID_CODE_SPEED_WPM -> settings.idCodeSpeedWpm
            SettingKey.PATTERN_CODE_SPEED_WPM -> settings.patternCodeSpeedWpm
            SettingKey.CURRENT_TIME -> settings.currentTimeCompact
            SettingKey.START_TIME -> settings.startTimeCompact
            SettingKey.FINISH_TIME -> settings.finishTimeCompact
            SettingKey.DAYS_TO_RUN -> settings.daysToRun
            SettingKey.DEFAULT_FREQUENCY_HZ -> settings.defaultFrequencyHz
            SettingKey.LOW_FREQUENCY_HZ -> settings.lowFrequencyHz
            SettingKey.MEDIUM_FREQUENCY_HZ -> settings.mediumFrequencyHz
            SettingKey.HIGH_FREQUENCY_HZ -> settings.highFrequencyHz
            SettingKey.BEACON_FREQUENCY_HZ -> settings.beaconFrequencyHz
            SettingKey.LOW_BATTERY_THRESHOLD_VOLTS -> settings.lowBatteryThresholdVolts
            SettingKey.EXTERNAL_BATTERY_CONTROL_MODE -> settings.externalBatteryControlMode
            SettingKey.TRANSMISSIONS_ENABLED -> settings.transmissionsEnabled
            SettingKey.DTMF_PASSWORD -> settings.dtmfPassword
            SettingKey.AM_TONE_FREQUENCY -> settings.amToneFrequency
            SettingKey.PTT_RESET_SETTING -> settings.pttResetSetting
            SettingKey.TEMPERATURE_CALIBRATION -> settings.temperatureCalibration
        }
    }
}
