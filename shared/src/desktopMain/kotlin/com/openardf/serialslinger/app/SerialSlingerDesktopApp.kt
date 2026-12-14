package com.openardf.serialslinger.app

import com.openardf.serialslinger.model.JvmTimeSupport

import com.openardf.serialslinger.model.ConnectionState
import com.openardf.serialslinger.model.ArduconFoxRole
import com.openardf.serialslinger.model.ChampionshipSettingsSupport
import com.openardf.serialslinger.model.CloneSourceRestore
import com.openardf.serialslinger.model.CloneTemplateEligibility
import com.openardf.serialslinger.model.SavedCloneSettings
import com.openardf.serialslinger.model.SavedCloneEditor
import com.openardf.serialslinger.model.CloneClockReadback
import com.openardf.serialslinger.model.CloneTemplateLoadMode
import com.openardf.serialslinger.model.CloneWorkflowPresentation
import com.openardf.serialslinger.model.CloneWorkflowPresentationSupport
import com.openardf.serialslinger.model.CloneClock
import com.openardf.serialslinger.model.TargetPowerConfirmation
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.DeviceSnapshot
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.EventProfileSupport
import com.openardf.serialslinger.model.ExternalBatteryControlMode
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.model.FrequencySupport
import com.openardf.serialslinger.model.FirmwareUpdateOfferSupport
import com.openardf.serialslinger.model.FirmwareSettingsBackupStore
import com.openardf.serialslinger.model.FirmwareUpdateTimeSyncDecision
import com.openardf.serialslinger.model.FirmwareUpdateTimeSyncPolicy
import com.openardf.serialslinger.model.FIRMWARE_SETTINGS_REBOOT_RETRY_DELAY_MS
import com.openardf.serialslinger.model.FIRMWARE_SETTINGS_REBOOT_VERIFICATION_ATTEMPTS
import com.openardf.serialslinger.model.HardwareFaultPresentation
import com.openardf.serialslinger.model.MultiDayDurationGuardChoice
import com.openardf.serialslinger.model.MultiDayDurationGuardOption
import com.openardf.serialslinger.model.MultiDayDurationGuardPlanner
import com.openardf.serialslinger.model.RfFrequencyCalibrationSupport
import com.openardf.serialslinger.model.ScheduleDurationGuardSupport
import com.openardf.serialslinger.model.SchedulePresentation
import com.openardf.serialslinger.model.PastStartSchedule
import com.openardf.serialslinger.model.ScheduleSubmitSupport
import com.openardf.serialslinger.model.SettingKey
import com.openardf.serialslinger.model.SettingsField
import com.openardf.serialslinger.model.StartTimeAdjustmentOption
import com.openardf.serialslinger.model.StartTimeAdjustmentOptionKind
import com.openardf.serialslinger.model.StartTimeAdjustmentPlanner
import com.openardf.serialslinger.model.StartTimeDaysToRunChoice
import com.openardf.serialslinger.model.StartTimeDaysToRunPlanner
import com.openardf.serialslinger.model.TemperatureAlertLevel
import com.openardf.serialslinger.model.TemperatureAlertSupport
import com.openardf.serialslinger.model.TemperatureCalibrationSupport
import com.openardf.serialslinger.model.ThermalShutdownSupport
import com.openardf.serialslinger.model.TimedEventDefaultFrequencies
import com.openardf.serialslinger.model.WritePlan
import com.openardf.serialslinger.model.WritePlanner
import com.openardf.serialslinger.model.hasWallClockTimeSet
import com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec
import com.openardf.serialslinger.protocol.ArduconAlreadyCurrentException
import com.openardf.serialslinger.protocol.ArduconFirmwareUpdate
import com.openardf.serialslinger.protocol.ArduconReleaseInfo
import com.openardf.serialslinger.protocol.ArduconReleaseCache
import com.openardf.serialslinger.protocol.ArduconReleaseSelection
import com.openardf.serialslinger.protocol.ArduconReleaseSelectionSource
import com.openardf.serialslinger.protocol.ArduconRestartHandoffException
import com.openardf.serialslinger.protocol.ArduconWorkshopSetup
import com.openardf.serialslinger.protocol.SignalSlingerAppInfo
import com.openardf.serialslinger.protocol.SignalSlingerBootloaderIdentity
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdate
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdateTransport
import com.openardf.serialslinger.protocol.SignalSlingerAlreadyCurrentException
import com.openardf.serialslinger.protocol.SignalSlingerReleaseCache
import com.openardf.serialslinger.protocol.SignalSlingerReleaseInfo
import com.openardf.serialslinger.protocol.SignalSlingerReleaseSelection
import com.openardf.serialslinger.protocol.SignalSlingerReleaseSelectionSource
import com.openardf.serialslinger.session.DeviceIdentityCheckException
import com.openardf.serialslinger.session.DeviceIdentityCheckPurpose
import com.openardf.serialslinger.session.DeviceIdentityDecision
import com.openardf.serialslinger.session.DeviceIdentityObservation
import com.openardf.serialslinger.session.DeviceLoadInterventionResult
import com.openardf.serialslinger.session.DeviceLoadResult
import com.openardf.serialslinger.session.DeviceSessionController
import com.openardf.serialslinger.session.DeviceSessionState
import com.openardf.serialslinger.session.DeviceSessionWorkflow
import com.openardf.serialslinger.session.DeviceSubmitResult
import com.openardf.serialslinger.session.FirmwareCloneSession
import com.openardf.serialslinger.session.SerialTraceDirection
import com.openardf.serialslinger.session.SerialTraceEntry
import com.openardf.serialslinger.session.SettingVerification
import com.openardf.serialslinger.session.decisionFor
import com.openardf.serialslinger.session.deviceIdentityObservation
import com.openardf.serialslinger.session.reloadReason
import com.openardf.serialslinger.transport.DesktopFirmwareUpdateTransport
import com.openardf.serialslinger.transport.DesktopSerialPortInfo
import com.openardf.serialslinger.transport.DesktopSerialStopBits
import com.openardf.serialslinger.transport.DesktopSerialTransport
import com.openardf.serialslinger.transport.DeviceTransport
import com.openardf.serialslinger.transport.arduconStopBitsForBaudRate
import java.awt.AWTEvent
import java.awt.Desktop
import java.awt.Dialog
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Container
import java.awt.Dimension
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Insets
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.awt.Point
import java.awt.RenderingHints
import java.awt.Taskbar
import java.awt.Toolkit
import java.awt.Window
import java.awt.datatransfer.StringSelection
import java.awt.desktop.QuitResponse
import java.awt.event.AWTEventListener
import java.awt.event.FocusAdapter
import java.awt.event.FocusEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import javax.imageio.ImageIO
import javax.swing.border.Border
import javax.swing.AbstractButton
import javax.swing.BoundedRangeModel
import javax.swing.BorderFactory
import javax.swing.BoxLayout
import javax.swing.Box
import javax.swing.AbstractAction
import javax.swing.ButtonGroup
import javax.swing.JCheckBoxMenuItem
import javax.swing.DefaultComboBoxModel
import javax.swing.DefaultListCellRenderer
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JDialog
import javax.swing.JFrame
import javax.swing.JList
import javax.swing.JLabel
import javax.swing.JFileChooser
import javax.swing.JOptionPane
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.ListSelectionModel
import javax.swing.JSplitPane
import javax.swing.KeyStroke
import javax.swing.JSpinner
import javax.swing.JFormattedTextField
import javax.swing.JEditorPane
import javax.swing.JRadioButtonMenuItem
import javax.swing.JProgressBar
import javax.swing.SpinnerNumberModel
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.JTextPane
import javax.swing.UIManager
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.WindowConstants
import javax.swing.SpinnerDateModel
import javax.swing.border.TitledBorder
import javax.swing.filechooser.FileFilter
import javax.swing.text.SimpleAttributeSet
import javax.swing.text.StyleConstants
import javax.swing.filechooser.FileNameExtensionFilter

private object ArduconReleaseInfoFileFilter : FileFilter() {
    override fun accept(file: File): Boolean {
        return file.isDirectory ||
            (
                file.isFile &&
                    file.name.startsWith("Arducon-Release-Info-", ignoreCase = true) &&
                    file.extension.equals("json", ignoreCase = true)
                )
    }

    override fun getDescription(): String = "Arducon release info folder or JSON (*.json)"
}

internal object DesktopLocalReleaseSelectionSupport {
    fun resolveArduconUpdateManifestSelection(selection: File): File {
        require(selection.exists()) {
            "Selected Arducon update path `${selection.path}` does not exist."
        }
        if (selection.isFile) {
            validateArduconUpdateManifest(selection)
            return selection
        }
        require(selection.isDirectory) {
            "Selected Arducon update path `${selection.path}` is not a file or folder."
        }
        val candidates = Files.walk(selection.toPath()).use { paths ->
            paths
                .iterator()
                .asSequence()
                .filter { Files.isRegularFile(it) }
                .filter { path ->
                    val name = path.fileName.toString()
                    name.startsWith("Arducon-Release-Info-", ignoreCase = true) &&
                        name.endsWith(".json", ignoreCase = true)
                }
                .mapNotNull { path ->
                    runCatching {
                        val release = validateArduconUpdateManifest(path.toFile())
                        ArduconUpdateManifestCandidate(
                            manifestFile = path.toFile(),
                            version = release.version,
                        )
                    }.getOrNull()
                }
                .toList()
        }
        val selected = candidates.maxWithOrNull { first, second ->
            SignalSlingerFirmwareUpdate.compareVersionStrings(first.version, second.version)
        }
        return requireNotNull(selected?.manifestFile) {
            "Selected folder `${selection.path}` does not contain a valid Arducon release info JSON."
        }
    }

    private fun validateArduconUpdateManifest(manifestFile: File): ArduconReleaseInfo {
        require(manifestFile.isFile) {
            "Selected Arducon update file `${manifestFile.path}` was not found."
        }
        require(manifestFile.extension.equals("json", ignoreCase = true)) {
            "Selected Arducon update file must be a release info JSON."
        }
        val release = ArduconFirmwareUpdate.parseReleaseInfo(manifestFile.readText())
        ArduconFirmwareUpdate.validateReleaseManifest(release)
        return release
    }

    private data class ArduconUpdateManifestCandidate(
        val manifestFile: File,
        val version: String,
    )
}

fun main(args: Array<String>) {
    if (DesktopInstalledPackageSmoke.runIfRequested(args)) {
        return
    }
    System.setProperty("apple.laf.useScreenMenuBar", shouldUseMacScreenMenuBar().toString())
    System.setProperty("apple.awt.application.name", "SerialSlinger")
    System.setProperty("com.apple.mrj.application.apple.menu.about.name", "SerialSlinger")
    SwingUtilities.invokeLater {
        SerialSlingerDesktopFrame().apply {
            installExternalTerminationProtection()
            isVisible = true
            SwingUtilities.invokeLater {
                requestFindDeviceFocus()
            }
        }
    }
}

private data class DesktopControlSnapshot(
    val version: String,
    val deviceMode: String,
    val busy: Boolean,
    val exitProtected: Boolean,
    val protectedOperation: String?,
    val connectionState: String,
    val connectionIndicator: String,
    val status: String,
    val connectedPort: String?,
    val selectedPort: String?,
    val product: String?,
    val softwareVersion: String?,
    val hardwareBuild: String?,
    val windowVisible: Boolean,
    val windowDisplayable: Boolean,
    val windowX: Int,
    val windowY: Int,
    val windowWidth: Int,
    val windowHeight: Int,
)

private data class DesktopControlCommandResult(
    val accepted: Boolean,
    val message: String,
)

private class DesktopControlServer private constructor(
    private val frame: SerialSlingerDesktopFrame,
    private val server: HttpServer,
    val discoveryFile: Path,
) {
    val baseUrl: String = "http://127.0.0.1:${server.address.port}"

    fun stop() {
        runCatching { server.stop(0) }
        runCatching { Files.deleteIfExists(discoveryFile) }
    }

    private fun handle(exchange: HttpExchange) {
        try {
            val path = exchange.requestURI.path.orEmpty()
            val params = queryParams(exchange.requestURI.rawQuery.orEmpty())
            when (path) {
                "/status" -> respondJson(exchange, HttpURLConnection.HTTP_OK, snapshotJson(runOnEdt { frame.controlSnapshot() }))
                "/device-mode" -> {
                    val mode = params["mode"] ?: readBodyParam(exchange, "mode")
                    if (mode.isNullOrBlank()) {
                        respondJson(exchange, HttpURLConnection.HTTP_BAD_REQUEST, errorJson("Missing `mode`."))
                    } else {
                        val result = runOnEdt { frame.controlSetDeviceMode(mode) }
                        respondJson(exchange, if (result.accepted) HttpURLConnection.HTTP_OK else 409, commandJson(result))
                    }
                }
                "/find-device" -> {
                    val result = runOnEdt { frame.controlFindDevice() }
                    respondJson(exchange, if (result.accepted) HttpURLConnection.HTTP_ACCEPTED else 409, commandJson(result))
                }
                "/show-window" -> {
                    val result = runOnEdt {
                        frame.controlShowWindow(
                            x = params["x"]?.toIntOrNull(),
                            y = params["y"]?.toIntOrNull(),
                        )
                    }
                    respondJson(exchange, if (result.accepted) HttpURLConnection.HTTP_OK else 409, commandJson(result))
                }
                "/raw-command" -> {
                    val command = params["command"] ?: readBodyParam(exchange, "command")
                    if (command.isNullOrBlank()) {
                        respondJson(exchange, HttpURLConnection.HTTP_BAD_REQUEST, errorJson("Missing `command`."))
                    } else {
                        val result = runOnEdt { frame.controlSendRawCommand(command) }
                        respondJson(exchange, if (result.accepted) HttpURLConnection.HTTP_ACCEPTED else 409, commandJson(result))
                    }
                }
                "/help" -> respondJson(exchange, HttpURLConnection.HTTP_OK, helpJson())
                else -> respondJson(exchange, HttpURLConnection.HTTP_NOT_FOUND, errorJson("Unknown endpoint `$path`."))
            }
        } catch (exception: Exception) {
            respondJson(
                exchange,
                HttpURLConnection.HTTP_INTERNAL_ERROR,
                errorJson(exception.message ?: exception::class.simpleName.orEmpty()),
            )
        } finally {
            exchange.close()
        }
    }

    private fun readBodyParam(exchange: HttpExchange, name: String): String? {
        val body = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (body.isBlank()) {
            return null
        }
        val params = queryParams(body)
        return params[name] ?: parseSimpleJsonStringField(body, name)
    }

    private fun respondJson(exchange: HttpExchange, statusCode: Int, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
        exchange.responseBody.use { stream ->
            stream.write(bytes)
        }
    }

    private fun helpJson(): String {
        return """{"endpoints":["GET /status","POST /show-window?x=-1354&y=71","POST /device-mode?mode=SignalSlinger|Arducon","POST /find-device","POST /raw-command?command=INF"]}"""
    }

    private fun snapshotJson(snapshot: DesktopControlSnapshot): String {
        return buildString {
            append("{")
            appendJsonField("version", snapshot.version)
            append(",")
            appendJsonField("deviceMode", snapshot.deviceMode)
            append(",\"busy\":").append(snapshot.busy)
            append(",\"exitProtected\":").append(snapshot.exitProtected)
            append(",")
            appendJsonField("protectedOperation", snapshot.protectedOperation)
            append(",")
            appendJsonField("connectionState", snapshot.connectionState)
            append(",")
            appendJsonField("connectionIndicator", snapshot.connectionIndicator)
            append(",")
            appendJsonField("status", snapshot.status)
            append(",")
            appendJsonField("connectedPort", snapshot.connectedPort)
            append(",")
            appendJsonField("selectedPort", snapshot.selectedPort)
            append(",")
            appendJsonField("product", snapshot.product)
            append(",")
            appendJsonField("softwareVersion", snapshot.softwareVersion)
            append(",")
            appendJsonField("hardwareBuild", snapshot.hardwareBuild)
            append(",\"windowVisible\":").append(snapshot.windowVisible)
            append(",\"windowDisplayable\":").append(snapshot.windowDisplayable)
            append(",\"windowX\":").append(snapshot.windowX)
            append(",\"windowY\":").append(snapshot.windowY)
            append(",\"windowWidth\":").append(snapshot.windowWidth)
            append(",\"windowHeight\":").append(snapshot.windowHeight)
            append("}")
        }
    }

    private fun commandJson(result: DesktopControlCommandResult): String {
        return buildString {
            append("{\"accepted\":").append(result.accepted).append(",")
            appendJsonField("message", result.message)
            append("}")
        }
    }

    private fun errorJson(message: String): String {
        return buildString {
            append("{")
            appendJsonField("error", message)
            append("}")
        }
    }

    private fun StringBuilder.appendJsonField(name: String, value: String?) {
        append('"').append(jsonEscape(name)).append('"').append(":")
        if (value == null) {
            append("null")
        } else {
            append('"').append(jsonEscape(value)).append('"')
        }
    }

    private fun jsonEscape(value: String): String {
        return buildString {
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }

    private fun queryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) {
            return emptyMap()
        }
        return rawQuery.split('&')
            .mapNotNull { part ->
                val keyValue = part.split('=', limit = 2)
                val key = urlDecode(keyValue.firstOrNull().orEmpty()).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val value = urlDecode(keyValue.getOrNull(1).orEmpty())
                key to value
            }
            .toMap()
    }

    private fun urlDecode(value: String): String {
        return URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8)
    }

    private fun parseSimpleJsonStringField(body: String, name: String): String? {
        val pattern = """"${Regex.escape(name)}"\s*:\s*"([^"]*)"""".toRegex()
        return pattern.find(body)?.groupValues?.getOrNull(1)
    }

    private fun <T> runOnEdt(action: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) {
            return action()
        }
        var result: Result<T>? = null
        val latch = CountDownLatch(1)
        SwingUtilities.invokeLater {
            result = runCatching(action)
            latch.countDown()
        }
        check(latch.await(5, TimeUnit.SECONDS)) {
            "Timed out waiting for the desktop UI thread."
        }
        return requireNotNull(result).getOrThrow()
    }

    companion object {
        private const val ENABLE_PROPERTY = "serialslinger.desktopControl"
        private const val ENABLE_ENV = "SERIALSLINGER_DESKTOP_CONTROL"
        private const val PORT_PROPERTY = "serialslinger.desktopControl.port"
        private const val PORT_ENV = "SERIALSLINGER_DESKTOP_CONTROL_PORT"

        fun shouldEnable(): Boolean {
            val configured = System.getProperty(ENABLE_PROPERTY)
                ?: System.getenv(ENABLE_ENV)
                ?: return false
            return configured.equals("true", ignoreCase = true) ||
                configured == "1" ||
                configured.equals("yes", ignoreCase = true)
        }

        fun start(frame: SerialSlingerDesktopFrame): DesktopControlServer {
            val requestedPort = (
                System.getProperty(PORT_PROPERTY)
                    ?: System.getenv(PORT_ENV)
                )?.toIntOrNull()?.coerceIn(0, 65_535) ?: 0
            val address = InetSocketAddress(InetAddress.getLoopbackAddress(), requestedPort)
            val server = HttpServer.create(address, 0)
            val discoveryFile = Path.of(
                System.getProperty("java.io.tmpdir"),
                "serialslinger-desktop-control-${ProcessHandle.current().pid()}.json",
            )
            val controlServer = DesktopControlServer(frame, server, discoveryFile)
            server.createContext("/") { exchange -> controlServer.handle(exchange) }
            server.executor = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "SerialSlinger Desktop Control").apply {
                    isDaemon = true
                }
            }
            server.start()
            Files.writeString(
                discoveryFile,
                """{"pid":${ProcessHandle.current().pid()},"baseUrl":"${controlServer.baseUrl}","port":${server.address.port}}""",
            )
            return controlServer
        }
    }
}

private fun shouldUseMacScreenMenuBar(): Boolean {
    // Keep the menu attached to the app window so it is discoverable in both
    // shell-launched and bundled desktop runs.
    return false
}

private object SerialSlingerAppVersion {
    const val value = SerialSlingerVersion.displayVersion
}

private object SerialSlingerAppIcon {
    private const val resourcePath = "/icons/serialslinger-icon-256.png"

    val image by lazy {
        SerialSlingerAppIcon::class.java.getResourceAsStream(resourcePath)?.use(ImageIO::read)
    }

    fun install(frame: JFrame) {
        val loadedImage = image ?: return
        frame.iconImage = loadedImage

        runCatching {
            if (Taskbar.isTaskbarSupported()) {
                Taskbar.getTaskbar().iconImage = loadedImage
            }
        }
    }
}

private data class StartTimeFinishAdjustmentChoice(
    val label: String,
    val duration: Duration? = null,
    val disablesEvent: Boolean = false,
)

private class SignalSlingerUpdateCancelledException(message: String, cause: Throwable? = null) : Exception(message, cause)

private class FieldAwareSpinnerDateModel(
    initialValue: Date,
    private val defaultCalendarField: Int,
    private val selectedCalendarFieldProvider: () -> Int,
    private val steppingProvider: (LocalDateTime, Int, Boolean) -> LocalDateTime?,
) : SpinnerDateModel(initialValue, null, null, defaultCalendarField) {
    override fun getNextValue(): Any {
        return steppedValue(forward = true)
    }

    override fun getPreviousValue(): Any {
        return steppedValue(forward = false)
    }

    private fun steppedValue(forward: Boolean): Date {
        val currentDate = value as? Date ?: return initialDate()
        val currentDateTime = currentDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
        val stepped = steppingProvider(
            currentDateTime,
            selectedCalendarFieldProvider(),
            forward,
        ) ?: currentDateTime
        return Date.from(stepped.atZone(ZoneId.systemDefault()).toInstant())
    }

    private fun initialDate(): Date {
        val now = LocalDateTime.now()
        return Date.from(DesktopInputSupport.truncateToMinute(now).atZone(ZoneId.systemDefault()).toInstant())
    }
}

private class SerialSlingerDesktopFrame : JFrame("SerialSlinger ${SerialSlingerAppVersion.value}") {
    private enum class ScheduleTimeField {
        START,
        FINISH,
    }

    private enum class ClockWarningChoice {
        CANCEL,
        SYNC_THEN_CONTINUE,
        CONTINUE,
    }

    private data class DeviceProductUiProfile(
        val productLabel: String,
        val connectionStatusSubject: String,
        val supportsFirmwareUpdate: Boolean,
        val supportsAutomaticFirmwareUpdates: Boolean,
        val supportsBootloaderInstall: Boolean,
        val supportsBarePcbBootloaderInstall: Boolean,
    )

    private enum class DeviceMode(
        val label: String,
        val productName: String,
        val probeOrder: PortProbeOrder,
        val uiProfile: DeviceProductUiProfile,
    ) {
        SIGNALSLINGER(
            "SignalSlinger",
            "SignalSlinger",
            PortProbeOrder.SIGNALSLINGER_ONLY,
            DeviceProductUiProfile(
                productLabel = "SignalSlinger",
                connectionStatusSubject = "SignalSlinger",
                supportsFirmwareUpdate = true,
                supportsAutomaticFirmwareUpdates = true,
                supportsBootloaderInstall = true,
                supportsBarePcbBootloaderInstall = true,
            ),
        ),
        ARDUCON(
            "Arducon",
            "Arducon",
            PortProbeOrder.ARDUCON_ONLY,
            DeviceProductUiProfile(
                productLabel = "Arducon",
                connectionStatusSubject = "device",
                supportsFirmwareUpdate = true,
                supportsAutomaticFirmwareUpdates = true,
                supportsBootloaderInstall = true,
                supportsBarePcbBootloaderInstall = false,
            ),
        ),
        ;

        override fun toString(): String = label
    }

    private val cloneAccentColor = Color(0x1E, 0x40, 0xAF)
    private val cloneAccentBorderColor = Color(0x93, 0xC5, 0xFD)
    private val cloneAccentBackground = Color(0xEF, 0xF6, 0xFF)
    private val cloneSessionAccentColor = Color(0xB9, 0x1C, 0x1C)
    private val cloneSessionRolloverColor = Color(0xDC, 0x26, 0x26)
    private val applyAccentColor = Color(0x16, 0x65, 0x34)
    private val applyAccentRolloverColor = Color(0x15, 0x80, 0x3D)
    private val unreadFieldForeground = Color(0x6B, 0x72, 0x80)
    private val warningForeground = Color(0x9A, 0x34, 0x12)
    private val alertForeground = Color(0xB9, 0x1C, 0x1C)
    private val synchronizedForeground = Color(0x16, 0x65, 0x34)
    private val portModel = DefaultComboBoxModel<SignalSlingerPortProbe>()
    private val portComboBox = JComboBox(portModel)
    private val deviceModeCombo = JComboBox(DefaultComboBoxModel(DeviceMode.entries.toTypedArray()))
    private val autoDetectButton = JButton("Find Device")
    private var cloneSessionTemplateLocked: Boolean = false
    private val loadCloneTemplateButton = createAccentButton(
        title = "Load Clone Settings",
        accentColor = cloneAccentColor,
        rolloverColor = cloneAccentColor.brighter(),
    )
    private val submitButton = createAccentButton(
        title = "Clone",
        accentColorProvider = ::cloneButtonAccentColor,
        rolloverColorProvider = ::cloneButtonRolloverColor,
    )
    private val applyButton = createAccentButton(
        title = "Apply",
        accentColor = applyAccentColor,
        rolloverColor = applyAccentRolloverColor,
    ).apply {
        isEnabled = false
    }
    private val savedCloneButton = JButton("Saved Clone…").apply {
        toolTipText = "Review or reuse the last saved clone settings, even without a connected device."
        addActionListener { showSavedCloneSettings() }
    }
    private val cloneTemplateLabel = JLabel("Clone template not set")
    private val headlineLabel = JLabel(" ")
    private val statusLabel = JLabel("Idle")
    private var connectionIndicatorState: ConnectionIndicatorState = ConnectionIndicatorState.DISCONNECTED
    private var connectionIndicatorMessage: String = "Not Connected"
    private var thermalHeadlineWarningMessage: String? = null
    private var busyDialog: JDialog? = null
    private var busyDialogStatusLabel: JTextArea? = null
    private var busyDialogProgressBar: JProgressBar? = null
    private var busyDialogProgressPanel: JPanel? = null
    private var busyDialogShowTimer: Timer? = null
    private var busyProgressActivityTimer: Timer? = null
    private var pendingImmediateEdit: PendingImmediateEdit? = null
    @Volatile private var busyProgressState: BusyProgressState? = null
    @Volatile private var busyDialogTitleText: String = "Please Wait"
    @Volatile private var busyDialogPrimaryText: String? = null
    private var cachedManualWriteDelayMillis: Long? = null
    private val rawCommandField = JTextField()
    private val rawSerialRowPanel = JPanel(BorderLayout(8, 0)).apply {
        add(JLabel("Command to send:"), BorderLayout.WEST)
        add(rawCommandField, BorderLayout.CENTER)
    }
    private val logPane = JTextPane()
    private val formScroll by lazy { JScrollPane(buildFormPanel()) }
    private val logScroll by lazy {
        JScrollPane(logPane).apply {
            border = BorderFactory.createTitledBorder("Session Log")
        }
    }
    private val contentSplitPane by lazy { JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formScroll, JPanel()) }
    private var deviceSettingsSectionPanel: JPanel? = null
    private var timedEventSettingsPanel: JPanel? = null
    private var deviceDataSectionPanel: JPanel? = null

    private fun codeSpeedOptions(): List<String> = (5..20).map { DesktopInputSupport.formatCodeSpeedWpm(it) }

    private fun batteryThresholdOptions(): List<String> = (35..41).map { "%.1f V".format(it / 10.0) }

    private fun amToneOptions(): List<String> = listOf("OFF", "1", "2", "3", "4", "5", "6")

    private fun pttResetOptions(): List<String> = listOf("PTT Resets OFF", "PTT Resets ON")

    private val stationIdField = JTextField()
    private val timedEventTypeRowLabel = JLabel("Event Type")
    private val eventTypeCombo =
        JComboBox(DefaultComboBoxModel(DesktopInputSupport.selectableEventTypes().toTypedArray()))
    private val arduconEventTypeRowLabel = JLabel("Event Type")
    private val arduconEventTypeField = JTextField()
    private val foxRoleCombo = JComboBox<Any>()
    private val patternTextField = JTextField()
    private val idSpeedField = JComboBox(DefaultComboBoxModel(codeSpeedOptions().toTypedArray()))
    private val devicePatternSpeedLabel = JLabel("Pattern Speed")
    private val devicePatternSpeedField = JComboBox(DefaultComboBoxModel(codeSpeedOptions().toTypedArray()))
    private val timedPatternSpeedLabel = JLabel("Pattern Speed")
    private val timedPatternSpeedField = JComboBox(DefaultComboBoxModel(codeSpeedOptions().toTypedArray()))
    private val currentTimeField = JTextField()
    private val systemTimeField = JTextField()
    private val manualTimeSpinner = createDateTimeSpinner(pattern = "yyyy-MM-dd HH:mm:ss", calendarField = Calendar.SECOND)
    private val startTimeSpinner = createFieldAwareDateTimeSpinner { current, field, forward ->
        stepStartTimeSelection(current, field, forward)
    }
    private val startTimeStatusLabel = JLabel(" ")
    private val startTimeRelativeField = createRelativeScheduleField("Start Time")
    private val startTimeAbsoluteMirrorField = createReadOnlySummaryValueLabel()
    private val startTimeAbsoluteMirrorLabel = JLabel("Current setting:")
    private val startTimeEditorHost = createScheduleTimeEditorHost()
    private val finishTimeSpinner = createFieldAwareDateTimeSpinner { current, field, forward ->
        stepFinishTimeSelection(current, field, forward)
    }
    private val finishTimeStatusLabel = JLabel(" ")
    private val finishTimeRelativeField = createRelativeScheduleField("Finish Time")
    private val finishTimeAbsoluteMirrorField = createReadOnlySummaryValueLabel()
    private val finishTimeAbsoluteMirrorLabel = JLabel("Current setting:")
    private val finishTimeEditorHost = createScheduleTimeEditorHost()
    private val daysField = JSpinner(SpinnerNumberModel(1, 1, 255, 1))
    private val daysToRunRowLabel = JLabel("Days To Run")
    private val daysRemainingLabel = JLabel(" ")
    private val scheduleSummaryArea = JTextArea(4, 32).apply { isEditable = false }
    private val sessionHistoryView = DesktopSessionHistoryView {
        showAppMessageDialog(
            JvmTimeSupport.describeSessionHistoryDetails(loadedSnapshot?.status?.sessionHistory.orEmpty()),
            "Transmitter run history",
        )
    }
    private val sessionStopArea = sessionHistoryView.summary
    private val hardwareFaultWarningText = JTextArea(2, 32).apply {
        isEditable = false
        lineWrap = true
        wrapStyleWord = true
        foreground = Color(0x9E, 0x1C, 0x1C)
        background = Color(0xFF, 0xEE, 0xEE)
        font = font.deriveFont(java.awt.Font.BOLD)
    }
    private val clearHardwareFaultsButton = JButton(HardwareFaultPresentation.clearLabel).apply {
        addActionListener { clearHardwareFaultHistory() }
    }
    private val hardwareFaultWarningPanel = JPanel(BorderLayout(12, 6)).apply {
        alignmentX = Component.LEFT_ALIGNMENT
        background = Color(0xFF, 0xEE, 0xEE)
        border = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color(0xB9, 0x1C, 0x1C), 2),
            HardwareFaultPresentation.title,
        ).apply { titleColor = Color(0xB9, 0x1C, 0x1C) }
        add(hardwareFaultWarningText, BorderLayout.CENTER)
        add(clearHardwareFaultsButton, BorderLayout.EAST)
        isVisible = false
    }

    private val startsInField = JTextField()
    private val lastsField = JTextField()
    private val lastsRowLabel = JLabel("Duration")
    private val disableEventButton = JButton("Disable Event")
    private val currentFrequencyField = JTextField()
    private val currentBankField = JTextField()
    private val frequency1Field = createFrequencySpinner()
    private val frequency2Field = createFrequencySpinner()
    private val frequency3Field = createFrequencySpinner()
    private val frequencyBField = createFrequencySpinner()
    private val frequency1Label = JLabel("Frequency 1")
    private val frequency2Label = JLabel("Frequency 2")
    private val frequency3Label = JLabel("Frequency 3")
    private val frequencyBLabel = JLabel("Frequency B")
    private val batteryThresholdField = JComboBox(DefaultComboBoxModel(batteryThresholdOptions().toTypedArray()))
    private val batteryModeCombo = JComboBox(DefaultComboBoxModel(ExternalBatteryControlMode.entries.toTypedArray()))
    private val dtmfPasswordRowLabel = JLabel("DTMF Password")
    private val dtmfPasswordField = JTextField()
    private val amToneRowLabel = JLabel("AM Tone")
    private val amToneField = JComboBox(DefaultComboBoxModel(amToneOptions().toTypedArray()))
    private val pttResetRowLabel = JLabel("PTT Reset")
    private val pttResetField = JComboBox(DefaultComboBoxModel(pttResetOptions().toTypedArray()))
    private val transmissionsField = JTextField()
    private val rfFrequencyCalibrationField = JTextField()
    private val versionInfoField = JTextField()
    private val internalBatteryField = JTextField()
    private val externalBatteryField = JTextField()
    private val currentTemperatureField = JTextField()
    private val minimumTemperatureField = JTextField()
    private val maximumTemperatureField = JTextField()
    private val maximumEverTemperatureField = JTextField()
    private val thermalShutdownThresholdField = JTextField()
    private val temperatureCalibrationField = JTextField()
    private val syncTimeButton = JButton("Sync").apply {
        val buttonWidth = maxOf(
            preferredSize.width,
            JButton("Auto").preferredSize.width,
        )
        val stableSize = Dimension(buttonWidth, preferredSize.height)
        preferredSize = stableSize
        minimumSize = stableSize
        maximumSize = stableSize
    }
    private val setTimeButton = JButton("Set Time")
    private val currentTimeRowLabel = JLabel("Device Time")
    private val systemTimeRowLabel = JLabel("System Time")
    private val manualTimeRowLabel = JLabel("Set Device Time")
    private val startTimeRowLabel = JLabel("Start Time")
    private val finishTimeRowLabel = JLabel("Finish Time")
    private val currentFrequencyRowLabel = JLabel("Frequency")
    private val currentBankRowLabel = JLabel("Memory Bank")
    private val internalBatteryRowLabel = JLabel("Internal Battery")
    private val currentTemperatureRowLabel = JLabel("Current Temperature")
    private val minimumTemperatureRowLabel = JLabel("Minimum Temperature")
    private val maximumTemperatureRowLabel = JLabel("Maximum Temperature")
    private val maximumEverTemperatureRowLabel = JLabel("Maximum Ever Temperature")
    private val thermalShutdownThresholdRowLabel = JLabel("Thermal Shutdown Threshold")
    private val temperatureCalibrationRowLabel = JLabel("Temperature Calibration")
    private val rfFrequencyCalibrationRowLabel = JLabel("RF Frequency Calibration")
    private val externalBatteryControlRowLabel = JLabel("Ext. Bat. Ctrl")
    private val lowBatteryThresholdRowLabel = JLabel("Low Battery Threshold")
    private val transmissionsRowLabel = JLabel("External device being controlled")
    private val defaultRowLabelForeground = currentTimeRowLabel.foreground
    private val currentTimeRowPanel by lazy { buildCurrentTimeRow() }
    private val manualTimeRowPanel by lazy { buildManualTimeRow() }
    private val startTimeAbsoluteEditorRow by lazy { buildDateTimeEditorRow(startTimeSpinner, startTimeStatusLabel) }
    private val finishTimeAbsoluteEditorRow by lazy { buildDateTimeEditorRow(finishTimeSpinner, finishTimeStatusLabel) }
    private val startTimeRelativeEditorPanel by lazy {
        buildRelativeScheduleEditorPanel(
            startTimeRelativeField,
            startTimeAbsoluteMirrorField,
            startTimeAbsoluteMirrorLabel,
        )
    }
    private val finishTimeRelativeEditorPanel by lazy {
        buildRelativeScheduleEditorPanel(
            finishTimeRelativeField,
            finishTimeAbsoluteMirrorField,
            finishTimeAbsoluteMirrorLabel,
        )
    }

    private var currentTransport: DesktopSerialTransport? = null
    private var currentState: DeviceSessionState? = null
    private var currentConnectedPortPath: String? = null
    private var loadedSnapshot: DeviceSnapshot? = null
    private var updatingForm: Boolean = false
    private var backgroundWorkInProgress: Boolean = false
    @Volatile
    private var exitProtectedOperation: String? = null
    private var exitBlockedDialogVisible: Boolean = false
    private var passiveProbeInProgress: Boolean = false
    private var logVisible: Boolean = false
    private var logAutoScroll: Boolean = true
    private var suppressLogAutoScrollTracking: Boolean = false
    private var suppressPortSelectionHandling: Boolean = false
    private var autoDetectNoDeviceFound: Boolean = false
    private var deviceTimeOffset: Duration? = null
    private var lastDeviceTimeCheckAtMs: Long = 0L
    private var consecutiveDeviceTimeCheckNoResponseCount: Int = 0
    private var cloneTemplateSettings: DeviceSettings? = null
    private var cloneTemplateSourceDeviceUniqueId: String? = null
    private var cloneTemplateDaysRemaining: Int? = null
    private var cloneTemplateSourceProductName: String? = null
    private var clockDisplayTimer: Timer? = null
    private var automaticDeviceTimeSyncTimer: Timer? = null
    private var automaticDeviceTimeSyncFailureSuppressed: Boolean = false
    private var clockPhaseWarningActive: Boolean = false
    private var lastClockPhaseErrorMillis: Long? = null
    private var autoDetectButtonLongPressTimer: Timer? = null
    private var suppressNextAutoDetectAction: Boolean = false
    private var suppressScheduleInteractionUntilMs: Long = 0L
    private var relativeStartDisplaySelectionOverride: DesktopInputSupport.RelativeTimeSelection? = null
    private var relativeFinishDisplaySelectionOverride: DesktopInputSupport.RelativeTimeSelection? = null
    private var startTimeFinishAdjustmentDialogOpen: Boolean = false
    private var startTimeDaysToRunDialogOpen: Boolean = false
    private var multiDayDurationGuardDialogOpen: Boolean = false
    private var lastsDurationDialogOpen: Boolean = false
    private var automaticFirmwareUpdateCheckInProgress: Boolean = false
    private var automaticFirmwareUpdatePromptVisible: Boolean = false
    private var appMessageDialogDepth: Int = 0
    private var rawCommandReplyDialog: JDialog? = null
    private var lastAutomaticFirmwareOfferSnapshotKey: String? = null
    private var connectedDeviceIdentityReloadInProgress: Boolean = false
    private var lastConnectedDeviceIdentityProbeAtMs: Long = 0L
    private var displayPreferences: DesktopDisplayPreferences = PreferencesDesktopDisplayPreferencesStore.load()
    private val knownProbeResults = linkedMapOf<String, SignalSlingerPortProbe>()
    private val portMemory: DesktopPortMemory = PreferencesDesktopPortMemory
    private val displayPreferencesStore: DesktopDisplayPreferencesStore = PreferencesDesktopDisplayPreferencesStore
    private val sessionLog = DesktopSessionLog()
    private var desktopControlServer: DesktopControlServer? = null
    private lateinit var showLogMenuItem: JCheckBoxMenuItem
    private lateinit var showRawSerialMenuItem: JCheckBoxMenuItem
    private lateinit var updateFirmwareMenuItem: JMenuItem
    private lateinit var recoveryUpdateFirmwareMenuItem: JMenuItem
    private lateinit var automaticFirmwareUpdatesMenuItem: JCheckBoxMenuItem
    private lateinit var serialSlingerUpdateChecksMenuItem: JCheckBoxMenuItem
    private lateinit var frequencyKhzMenuItem: JRadioButtonMenuItem
    private lateinit var frequencyMhzMenuItem: JRadioButtonMenuItem
    private lateinit var temperatureCMenuItem: JRadioButtonMenuItem
    private lateinit var temperatureFMenuItem: JRadioButtonMenuItem
    private lateinit var timeSetAutomaticMenuItem: JRadioButtonMenuItem
    private lateinit var timeSetSemiAutomaticMenuItem: JRadioButtonMenuItem
    private lateinit var timeSetManualMenuItem: JRadioButtonMenuItem
    private lateinit var scheduleTimeAbsoluteMenuItem: JRadioButtonMenuItem
    private lateinit var scheduleTimeRelativeMenuItem: JRadioButtonMenuItem
    private lateinit var defaultEventLengthMenuItem: JMenuItem
    private lateinit var championshipSettingsMenuItem: JMenuItem
    private lateinit var advancedModeMenuItem: JMenuItem
    private lateinit var installBootloaderMenuItem: JMenuItem
    private lateinit var installBootloaderBarePcbMenuItem: JMenuItem
    private lateinit var resetVolatileTemperatureExtremaMenuItem: JMenuItem
    private lateinit var resetMaximumEverTemperatureMenuItem: JMenuItem
    private lateinit var temperatureLogsMenuItem: JMenuItem
    private lateinit var temperatureLogMenuItem: JCheckBoxMenuItem
    private var temperatureResetCommandsSupported: Boolean? = null
    private var temperatureLogTimer: Timer? = null
    private val temperatureLogSampleInProgress = AtomicBoolean(false)
    private val connectedDeviceIdentityProbeInProgress = AtomicBoolean(false)
    private var advancedDeviceDataTimer: Timer? = null
    private val headerLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x11, 0x18, 0x27))
        StyleConstants.setBold(this, true)
    }
    private val appLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x0B, 0x3D, 0x91))
    }
    private val serialLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x16, 0x65, 0x34))
    }
    private val deviceLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x9A, 0x34, 0x12))
    }
    private val userLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x7A, 0x28, 0x5B))
    }
    private val neutralLogStyle = SimpleAttributeSet().apply {
        StyleConstants.setForeground(this, Color(0x1F, 0x29, 0x37))
    }
    private var desktopUserActionLoggingInstalled: Boolean = false
    private val desktopUserActionEventListener =
        AWTEventListener { event ->
            handleDesktopUserActionMouseEvent(event as? MouseEvent ?: return@AWTEventListener)
        }
    private val editableTextFieldBackground = patternTextField.background
    private val editableTextFieldForeground = patternTextField.foreground
    private val readOnlyTextFieldBackground = UIManager.getColor("TextField.inactiveBackground") ?: editableTextFieldBackground
    private val readOnlyTextFieldForeground = UIManager.getColor("TextField.inactiveForeground") ?: Color.GRAY
    private val editableTextFieldBorder: Border = patternTextField.border
    private val informationalTextFieldBorder: Border = BorderFactory.createEmptyBorder(2, 0, 2, 0)
    private val defaultInformationalFieldForeground = currentTimeField.foreground

    init {
        defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
        minimumSize = Dimension(1200, 780)
        layout = BorderLayout(12, 12)
        jMenuBar = buildMenuBar()
        SerialSlingerAppIcon.install(this)
        installDesktopQuitHandler()
        addWindowListener(
            object : WindowAdapter() {
                override fun windowOpened(event: WindowEvent) {
                    maybeStartDesktopControlServer()
                }

                override fun windowClosing(event: WindowEvent) {
                    requestApplicationExit("window close")
                }
            },
        )

        add(buildHeader(), BorderLayout.NORTH)
        add(configuredContentSplitPane(), BorderLayout.CENTER)
        add(buildFooter(), BorderLayout.SOUTH)

        logPane.isEditable = false
        logPane.background = Color(0xFC, 0xFC, 0xFC)
        headlineLabel.isOpaque = true
        headlineLabel.border = BorderFactory.createEmptyBorder(6, 12, 6, 12)
        cloneTemplateLabel.foreground = Color(0x55, 0x65, 0x73)
        currentTimeField.isEditable = false
        systemTimeField.isEditable = false
        currentFrequencyField.isEditable = false
        currentBankField.isEditable = false
        arduconEventTypeField.isEditable = false
        startsInField.isEditable = false
        lastsField.isEditable = false
        rfFrequencyCalibrationField.isEditable = false
        versionInfoField.isEditable = false
        internalBatteryField.isEditable = false
        externalBatteryField.isEditable = false
        currentTemperatureField.isEditable = false
        minimumTemperatureField.isEditable = false
        maximumTemperatureField.isEditable = false
        maximumEverTemperatureField.isEditable = false
        thermalShutdownThresholdField.isEditable = false
        temperatureCalibrationField.isEditable = false
        transmissionsField.isEditable = false
        configureInformationalField(currentTimeField)
        configureInformationalField(systemTimeField)
        configureInformationalField(currentFrequencyField)
        configureInformationalField(currentBankField)
        configureInformationalField(arduconEventTypeField)
        configureInformationalField(startsInField)
        configureInformationalField(lastsField)
        configureInteractiveSelectionField(lastsField)
        configureInformationalField(rfFrequencyCalibrationField)
        configureInformationalField(versionInfoField)
        configureInformationalField(internalBatteryField)
        configureInformationalField(externalBatteryField)
        configureInformationalField(currentTemperatureField)
        configureInformationalField(minimumTemperatureField)
        configureInformationalField(maximumTemperatureField)
        configureInformationalField(maximumEverTemperatureField)
        configureInformationalField(thermalShutdownThresholdField)
        configureInformationalField(temperatureCalibrationField)
        thermalShutdownThresholdField.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (displayPreferences.advancedModeEnabled && thermalShutdownThresholdField.isEnabled) {
                        showThermalShutdownThresholdDialog()
                    }
                }
            },
        )
        thermalShutdownThresholdRowLabel.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (displayPreferences.advancedModeEnabled && thermalShutdownThresholdField.isEnabled) {
                        showThermalShutdownThresholdDialog()
                    }
                }
            },
        )
        val temperatureCalibrationMouseListener =
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (displayPreferences.advancedModeEnabled && temperatureCalibrationField.isEnabled) {
                        showTemperatureCalibrationDialog()
                    }
                }
            }
        temperatureCalibrationField.addMouseListener(temperatureCalibrationMouseListener)
        temperatureCalibrationRowLabel.addMouseListener(temperatureCalibrationMouseListener)
        configureInformationalField(transmissionsField)
        configureNullableDateTimeSpinner(startTimeSpinner, startTimeStatusLabel)
        configureNullableDateTimeSpinner(finishTimeSpinner, finishTimeStatusLabel)
        configureDateTimeSpinnerArrowFieldPreservation(manualTimeSpinner)
        configureDateTimeSpinnerKeyboardFieldPreservation(manualTimeSpinner)
        setDateTimeSpinnerValue(
            manualTimeSpinner,
            DesktopInputSupport.nextSyncTargetTime(minimumLeadMillis = 2_500L),
        )
        installTrimmedComboRenderer(eventTypeCombo)
        installTrimmedComboRenderer(foxRoleCombo)
        installTrimmedComboRenderer(deviceModeCombo)
        deviceModeCombo.selectedItem = preferredDeviceMode()
        installTrimmedComboRenderer(idSpeedField)
        installTrimmedComboRenderer(devicePatternSpeedField)
        installTrimmedComboRenderer(timedPatternSpeedField)
        installTrimmedComboRenderer(batteryThresholdField)
        installTrimmedComboRenderer(batteryModeCombo)
        spinnerEditorTextField(daysField).horizontalAlignment = JFormattedTextField.LEFT
        configureFrequencySpinner(frequency1Field)
        configureFrequencySpinner(frequency2Field)
        configureFrequencySpinner(frequency3Field)
        configureFrequencySpinner(frequencyBField)
        configureLogAutoScroll()
        showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "Not Connected")
        appendRenderedLog(sessionLog.loadCurrentLogText())
        installDesktopUserActionLogging()
        setRawSerialVisible(displayPreferences.rawSerialVisible)
        setLogVisible(displayPreferences.logVisible)
        applyTimeSetMode(displayPreferences.timeSetMode)
        refreshScheduleTimeEditorPresentation(loadedSnapshot)
        clearFormForUnread()
        submitButton.margin = Insets(
            autoDetectButton.margin.top,
            14,
            autoDetectButton.margin.bottom,
            14,
        )
        loadCloneTemplateButton.margin = submitButton.margin
        applyButton.margin = submitButton.margin
        val autoDetectPreferredSize = autoDetectButton.preferredSize
        val applyPreferredSize = applyButton.preferredSize
        val matchedApplySize = Dimension(applyPreferredSize.width, autoDetectPreferredSize.height)
        applyButton.preferredSize = matchedApplySize
        applyButton.minimumSize = matchedApplySize
        applyButton.maximumSize = matchedApplySize

        autoDetectButton.toolTipText = "Click to scan ports. Press and hold to reload the current/selected port as the active device."
        installAutoDetectButtonLongPressHandler()
        autoDetectButton.addActionListener {
            if (suppressNextAutoDetectAction) {
                suppressNextAutoDetectAction = false
                return@addActionListener
            }
            autoDetectPorts()
        }
        loadCloneTemplateButton.addActionListener { reloadCloneTemplateFromAttachedDevice() }
        // Only the Clone button captures a target for this operator request.
        submitButton.addActionListener { loadedSnapshot?.let { cloneTimedEventSettings(it) } }
        updateCloneWorkflowControls()
        applyButton.toolTipText = "Make a change in a field, then click Apply."
        applyButton.addActionListener { commitFocusedEditorThenPendingImmediateEdit() }
        syncTimeButton.addActionListener { syncDeviceTimeToSystem() }
        setTimeButton.addActionListener { setDeviceTimeToSelection() }
        spinnerEditorTextField(manualTimeSpinner).addActionListener {
            if (!updatingForm) {
                setDeviceTimeToSelection()
            }
        }
        startTimeRelativeField.addActionListener { showRelativeTimePickerDialog(ScheduleTimeField.START) }
        startTimeRelativeField.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (consumeLongPressClick(startTimeRelativeField)) {
                        return
                    }
                    if (isScheduleInteractionSuppressed()) {
                        return
                    }
                    if (event.button == MouseEvent.BUTTON1 && !backgroundWorkInProgress && startTimeRelativeField.isEnabled) {
                        showRelativeTimePickerDialog(ScheduleTimeField.START)
                    }
                }
            },
        )
        finishTimeRelativeField.addActionListener { showRelativeTimePickerDialog(ScheduleTimeField.FINISH) }
        finishTimeRelativeField.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (consumeLongPressClick(finishTimeRelativeField)) {
                        return
                    }
                    if (isScheduleInteractionSuppressed()) {
                        return
                    }
                    if (event.button == MouseEvent.BUTTON1 && !backgroundWorkInProgress && finishTimeRelativeField.isEnabled) {
                        showRelativeTimePickerDialog(ScheduleTimeField.FINISH)
                    }
                }
            },
        )
        lastsField.toolTipText = "Click to choose event duration."
        lastsRowLabel.toolTipText = lastsField.toolTipText
        lastsField.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (event.button == MouseEvent.BUTTON1) {
                        showLastsDurationDialog()
                    }
                }
            },
        )
        lastsRowLabel.addMouseListener(
            object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    if (event.button == MouseEvent.BUTTON1) {
                        showLastsDurationDialog()
                    }
                }
            },
        )
        disableEventButton.addActionListener { disableProgrammedEvent() }
        rawCommandField.addActionListener { sendRawSerialCommand() }
        deviceModeCombo.addActionListener {
            if (!updatingForm && !backgroundWorkInProgress) {
                handleDeviceModeChanged()
            }
        }
        portComboBox.addActionListener {
            if (suppressPortSelectionHandling || backgroundWorkInProgress || updatingForm) {
                return@addActionListener
            }
            val selectedPath = selectedProbe()?.portInfo?.systemPortPath ?: return@addActionListener
            if (selectedPath == currentConnectedPortPath && currentState?.connectionState == ConnectionState.CONNECTED) {
                autoDetectNoDeviceFound = false
                showConnectionIndicator(ConnectionIndicatorState.CONNECTED, connectionIndicatorText(loadedSnapshot, selectedPath))
                refreshAvailablePorts(silent = true)
                setStatus("Connected to ${selectedPath}.")
                return@addActionListener
            }
            autoDetectNoDeviceFound = false
            showConnectionIndicator(ConnectionIndicatorState.SEARCHING, "Connecting to ${selectedPath}...")
            connectAndLoadSelectedPort()
        }
        eventTypeCombo.addActionListener {
            if (!updatingForm) {
                updatingForm = true
                try {
                    val eventType = eventTypeCombo.selectedItem as? EventType
                    if (eventType != null) {
                        syncFoxRoleOptions(eventType, foxRoleCombo.selectedItem as? FoxRole)
                        updateTimedEventFrequencyVisibility(eventType)
                    }
                } finally {
                    updatingForm = false
                }
            }
        }
        installImmediateApplyHandlers()
        installSettingsShortcutLongPressHandlers()

        Timer(3_000) { smartPollPorts() }.start()
        updateDisplayedClockFields()
        scheduleClockDisplayTick()
        refreshAvailablePorts(silent = true)
        appendLog(
            "Session Started",
            listOf(
                DesktopLogEntry("Desktop UI launched.", DesktopLogCategory.APP),
                DesktopLogEntry("SerialSlinger app version ${SerialSlingerAppVersion.value}.", DesktopLogCategory.APP),
                DesktopLogEntry("Connected device type: none.", DesktopLogCategory.APP),
                DesktopLogEntry("Process ID: ${ProcessHandle.current().pid()}.", DesktopLogCategory.APP),
                DesktopLogEntry("Launch directory: ${System.getProperty("user.dir")}.", DesktopLogCategory.APP),
                DesktopLogEntry("Current log file: ${sessionLog.currentLogFile()}", DesktopLogCategory.APP),
            ),
        )
        SwingUtilities.invokeLater {
            DesktopStartupActions.run(
                checkForAppUpdates = ::maybeShowSerialSlingerUpdateNotice,
                logAutomaticDeviceDetection = {
                    appendLog(
                        "Startup Device Detection",
                        listOf(
                            DesktopLogEntry(
                                "Automatically searching for an attached device.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                },
                findAttachedDevice = ::autoDetectPorts,
            )
        }
    }

    fun requestFindDeviceFocus() {
        // A neutral button accepts focus without allowing an accidental keypress to alter settings.
        autoDetectButton.requestFocusInWindow()
    }

    private fun installDesktopQuitHandler() {
        runCatching {
            if (Desktop.isDesktopSupported()) {
                val desktop = Desktop.getDesktop()
                if (desktop.isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
                    desktop.setQuitHandler { _, response ->
                        requestApplicationExit("application quit", response)
                    }
                }
            }
        }
    }

    fun installExternalTerminationProtection() {
        DesktopTerminationSignalSupport.install {
            SwingUtilities.invokeLater {
                requestApplicationExit("external termination request")
            }
        }
    }

    private fun requestApplicationExit(
        source: String,
        quitResponse: QuitResponse? = null,
    ) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater {
                requestApplicationExit(source, quitResponse)
            }
            return
        }
        val decision = DesktopExitProtection.decision(exitProtectedOperation)
        if (!decision.mayExit) {
            quitResponse?.cancelQuit()
            appendLog(
                "Exit Blocked",
                listOf(
                    DesktopLogEntry(
                        "Ignored $source while ${exitProtectedOperation.orEmpty()} was in progress.",
                        DesktopLogCategory.APP,
                    ),
                ),
            )
            toFront()
            requestFocus()
            if (!exitBlockedDialogVisible) {
                exitBlockedDialogVisible = true
                try {
                    JOptionPane.showMessageDialog(
                        this,
                        decision.message,
                        "Operation Still in Progress",
                        JOptionPane.WARNING_MESSAGE,
                    )
                } finally {
                    exitBlockedDialogVisible = false
                }
            }
            return
        }

        stopTemperatureLoggingForShutdown()
        desktopControlServer?.stop()
        desktopControlServer = null
        if (quitResponse != null) {
            quitResponse.performQuit()
        } else {
            dispose()
            System.exit(0)
        }
    }

    private fun buildHeader(): JPanel {
        return JPanel(BorderLayout()).apply {
            add(buildToolbar(), BorderLayout.NORTH)
            add(headlineLabel, BorderLayout.SOUTH)
        }
    }

    private fun buildToolbar(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(12, 12, 0, 12)
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    alignmentX = Component.LEFT_ALIGNMENT
                    add(JLabel("Serial Port"))
                    add(Box.createHorizontalStrut(8))
                    add(portComboBox)
                    add(Box.createHorizontalStrut(12))
                    add(JLabel("Device Mode"))
                    add(Box.createHorizontalStrut(8))
                    add(deviceModeCombo)
                    add(Box.createHorizontalStrut(8))
                    add(autoDetectButton)
                },
            )
            add(Box.createVerticalStrut(8))
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    alignmentX = Component.LEFT_ALIGNMENT
                    add(savedCloneButton)
                    add(Box.createHorizontalStrut(8))
                    add(loadCloneTemplateButton)
                    add(Box.createHorizontalStrut(8))
                    add(submitButton)
                    add(Box.createHorizontalStrut(12))
                    add(cloneTemplateLabel)
                    add(Box.createHorizontalGlue())
                },
            )
        }
    }

    private fun buildMenuBar(): JMenuBar {
        return JMenuBar().apply {
            add(
                JMenu("Settings").apply {
                    add(
                        JMenu("Device Time Setting").apply {
                            val group = ButtonGroup()
                            timeSetAutomaticMenuItem = JRadioButtonMenuItem(
                                "Automatic",
                                displayPreferences.timeSetMode == TimeSetMode.AUTOMATIC,
                            ).apply {
                                addActionListener { setTimeSetMode(TimeSetMode.AUTOMATIC) }
                            }
                            timeSetSemiAutomaticMenuItem = JRadioButtonMenuItem(
                                "Semi-Automatic",
                                displayPreferences.timeSetMode == TimeSetMode.SEMI_AUTOMATIC,
                            ).apply {
                                addActionListener { setTimeSetMode(TimeSetMode.SEMI_AUTOMATIC) }
                            }
                            timeSetManualMenuItem = JRadioButtonMenuItem(
                                "Manual",
                                displayPreferences.timeSetMode == TimeSetMode.MANUAL,
                            ).apply {
                                addActionListener { setTimeSetMode(TimeSetMode.MANUAL) }
                            }
                            group.add(timeSetAutomaticMenuItem)
                            group.add(timeSetSemiAutomaticMenuItem)
                            group.add(timeSetManualMenuItem)
                            add(timeSetAutomaticMenuItem)
                            add(timeSetSemiAutomaticMenuItem)
                            add(timeSetManualMenuItem)
                        },
                    )
                    add(
                        JMenu("Event Schedule Setting Method").apply {
                            val group = ButtonGroup()
                            scheduleTimeAbsoluteMenuItem = JRadioButtonMenuItem(
                                "Absolute",
                                displayPreferences.scheduleTimeInputMode == ScheduleTimeInputMode.ABSOLUTE,
                            ).apply {
                                addActionListener { setScheduleTimeInputMode(ScheduleTimeInputMode.ABSOLUTE) }
                            }
                            scheduleTimeRelativeMenuItem = JRadioButtonMenuItem(
                                "Relative",
                                displayPreferences.scheduleTimeInputMode == ScheduleTimeInputMode.RELATIVE,
                            ).apply {
                                addActionListener { setScheduleTimeInputMode(ScheduleTimeInputMode.RELATIVE) }
                            }
                            group.add(scheduleTimeAbsoluteMenuItem)
                            group.add(scheduleTimeRelativeMenuItem)
                            add(scheduleTimeAbsoluteMenuItem)
                            add(scheduleTimeRelativeMenuItem)
                        },
                    )
                    defaultEventLengthMenuItem = JMenuItem().apply {
                        addActionListener { showDefaultEventLengthDialog() }
                    }
                    updateDefaultEventLengthMenuItem()
                    add(defaultEventLengthMenuItem)
                    add(
                        JMenuItem("Timed Event Default Frequencies...").apply {
                            addActionListener { showTimedEventDefaultFrequenciesDialog() }
                        },
                    )
                    add(
                        JMenuItem("Set Frequencies to Defaults").apply {
                            addActionListener { applyTimedEventDefaultFrequenciesFromMenu() }
                        },
                    )
                    addSeparator()
                    serialSlingerUpdateChecksMenuItem = JCheckBoxMenuItem(
                        "Check For SerialSlinger Updates",
                        displayPreferences.serialSlingerUpdateChecksEnabled,
                    ).apply {
                        addActionListener { setSerialSlingerUpdateChecksEnabled(isSelected) }
                    }
                    add(serialSlingerUpdateChecksMenuItem)
                    add(
                        JMenuItem("SerialSlinger Update Status...").apply {
                            addActionListener { showSerialSlingerUpdateStatusDialog() }
                        },
                    )
                    addSeparator()
                    add(
                        JMenu("Frequency Units").apply {
                            val group = ButtonGroup()
                            frequencyKhzMenuItem = JRadioButtonMenuItem(
                                "kHz",
                                displayPreferences.frequencyDisplayUnit == FrequencyDisplayUnit.KHZ,
                            ).apply {
                                addActionListener { setFrequencyDisplayUnit(FrequencyDisplayUnit.KHZ) }
                            }
                            frequencyMhzMenuItem = JRadioButtonMenuItem(
                                "MHz",
                                displayPreferences.frequencyDisplayUnit == FrequencyDisplayUnit.MHZ,
                            ).apply {
                                addActionListener { setFrequencyDisplayUnit(FrequencyDisplayUnit.MHZ) }
                            }
                            group.add(frequencyKhzMenuItem)
                            group.add(frequencyMhzMenuItem)
                            add(frequencyKhzMenuItem)
                            add(frequencyMhzMenuItem)
                        },
                    )
                    add(
                        JMenu("Temperature Units").apply {
                            val group = ButtonGroup()
                            temperatureCMenuItem = JRadioButtonMenuItem(
                                "Celsius",
                                displayPreferences.temperatureDisplayUnit == TemperatureDisplayUnit.CELSIUS,
                            ).apply {
                                addActionListener { setTemperatureDisplayUnit(TemperatureDisplayUnit.CELSIUS) }
                            }
                            temperatureFMenuItem = JRadioButtonMenuItem(
                                "Fahrenheit",
                                displayPreferences.temperatureDisplayUnit == TemperatureDisplayUnit.FAHRENHEIT,
                            ).apply {
                                addActionListener { setTemperatureDisplayUnit(TemperatureDisplayUnit.FAHRENHEIT) }
                            }
                            group.add(temperatureCMenuItem)
                            group.add(temperatureFMenuItem)
                            add(temperatureCMenuItem)
                            add(temperatureFMenuItem)
                        },
                    )
                    addSeparator()
                    championshipSettingsMenuItem = JMenuItem("Set Events to Championships Settings").apply {
                        isEnabled = false
                        addActionListener { applyChampionshipSettingsFromMenu() }
                    }
                    add(championshipSettingsMenuItem)
                    add(
                        JMenuItem("About SerialSlinger").apply {
                            addActionListener { showAboutDialog() }
                        },
                    )
                },
            )
            add(
                JMenu("Tools").apply {
                    showRawSerialMenuItem = JCheckBoxMenuItem("Show Manual Command Line", displayPreferences.rawSerialVisible).apply {
                        addActionListener { setRawSerialVisible(isSelected) }
                    }
                    add(showRawSerialMenuItem)
                    updateFirmwareMenuItem = JMenuItem().apply {
                        addActionListener { chooseFirmwareUpdatePackageForSelectedProduct() }
                    }
                    add(updateFirmwareMenuItem)
                    recoveryUpdateFirmwareMenuItem = JMenuItem("Recovery Update SignalSlinger...").apply {
                        addActionListener { chooseSignalSlingerRecoveryUpdatePackage() }
                    }
                    add(recoveryUpdateFirmwareMenuItem)
                    automaticFirmwareUpdatesMenuItem = JCheckBoxMenuItem(
                        "",
                        displayPreferences.automaticFirmwareUpdatesEnabled,
                    ).apply {
                        addActionListener { setAutomaticFirmwareUpdatesEnabled(isSelected) }
                    }
                    add(automaticFirmwareUpdatesMenuItem)
                    add(
                        JMenuItem("Install Bootloader on SignalSlinger...").apply {
                            installBootloaderMenuItem = this
                            addActionListener { chooseBootloaderInstallPackageForSelectedProduct() }
                        },
                    )
                    add(
                        JMenuItem("Install Bootloader on Bare PCB...").apply {
                            installBootloaderBarePcbMenuItem = this
                            addActionListener { chooseSignalSlingerWorkshopSetupPackage(serialVerification = false) }
                        },
                    )
                    addSeparator()
                    showLogMenuItem = JCheckBoxMenuItem("Show Session Log", displayPreferences.logVisible).apply {
                        addActionListener { setLogVisible(isSelected) }
                    }
                    add(showLogMenuItem)
                    add(
                        JMenuItem("Open Log Folder").apply {
                            addActionListener { openLogFolder() }
                        },
                    )
                    add(
                        JMenuItem("Copy Current Log").apply {
                            addActionListener { copyCurrentLogToClipboard() }
                        },
                    )
                    add(
                        JMenuItem("Clear Current Log...").apply {
                            addActionListener { confirmAndClearCurrentLog() }
                        },
                    )
                    add(
                        JMenuItem("Delete All Log Files...").apply {
                            addActionListener { confirmAndDeleteAllLogs() }
                        },
                    )
                    temperatureLogsMenuItem = JMenuItem("Temperature Logs").apply {
                        addActionListener { showTemperatureLogsDialog() }
                    }
                    add(temperatureLogsMenuItem)
                    temperatureLogMenuItem = JCheckBoxMenuItem("Start New Temperature Log").apply {
                        addActionListener { setTemperatureLoggingEnabled(isSelected) }
                    }
                    add(temperatureLogMenuItem)
                    addSeparator()
                    resetVolatileTemperatureExtremaMenuItem = JMenuItem("Reset Volatile Max/Min Temperature...").apply {
                        addActionListener { confirmAndResetVolatileTemperatureExtrema() }
                    }
                    add(resetVolatileTemperatureExtremaMenuItem)
                    advancedModeMenuItem = JMenuItem().apply {
                        addActionListener {
                            if (displayPreferences.advancedModeEnabled) {
                                setAdvancedModeEnabled(false)
                            } else {
                                showEnableAdvancedModeDialog()
                            }
                        }
                    }
                    add(advancedModeMenuItem)
                    resetMaximumEverTemperatureMenuItem = JMenuItem("Reset EEPROM Max Ever Temperature...").apply {
                        addActionListener { confirmAndResetMaximumEverTemperature() }
                    }
                    add(resetMaximumEverTemperatureMenuItem)
                    updateAdvancedMenuItems()
                },
            )
        }
    }

    private fun showAboutDialog() {
        JOptionPane.showMessageDialog(
            this,
            JEditorPane(
                "text/html",
                buildString {
                    append("<html><body style='font-family:sans-serif;'>")
                    append("<div>App Version: ${SerialSlingerVersion.displayVersion}</div>")
                    append("<div>Build Date (UTC): ${SerialSlingerVersion.buildDateUtc}</div>")
                    append("<div>Platform: Desktop</div>")
                    append("<div>Project: <a href='${SerialSlingerVersion.projectUrl}'>${SerialSlingerVersion.projectUrl}</a></div>")
                    append("<div>License: <a href='${SerialSlingerVersion.licenseUrl}'>${SerialSlingerVersion.licenseLabel}</a></div>")
                    append("<div>Updates: <a href='${DesktopAppUpdateSupport.aboutUpdateCheckHref}'>Check for updates</a></div>")
                    append("</body></html>")
                },
            ).apply {
                isEditable = false
                isOpaque = false
                addHyperlinkListener { event ->
                    if (event.eventType != javax.swing.event.HyperlinkEvent.EventType.ACTIVATED) {
                        return@addHyperlinkListener
                    }
                    if (event.description == DesktopAppUpdateSupport.aboutUpdateCheckHref) {
                        showSerialSlingerUpdateStatusDialog()
                        return@addHyperlinkListener
                    }
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        event.url?.let { url ->
                            runCatching {
                                Desktop.getDesktop().browse(URI(url.toString()))
                            }
                        }
                    }
                }
            },
            "About SerialSlinger",
            JOptionPane.INFORMATION_MESSAGE,
        )
    }

    private fun maybeShowSerialSlingerUpdateNotice() {
        if (!displayPreferences.serialSlingerUpdateChecksEnabled) {
            return
        }
        val status = DesktopAppUpdateSupport.status(currentVersion = SerialSlingerAppVersion.value)
        if (DesktopAppUpdateSupport.shouldShowAutomaticNotice(status)) {
            showSerialSlingerUpdateStatusDialog(status)
        }
    }

    private fun showSerialSlingerUpdateStatusDialog(
        status: DesktopAppUpdateStatus = DesktopAppUpdateSupport.status(currentVersion = SerialSlingerAppVersion.value),
    ) {
        val options = arrayOf("Open Update Page", "OK")
        val choice = JOptionPane.showOptionDialog(
            this,
            DesktopAppUpdateSupport.dialogMessage(status),
            "SerialSlinger Updates",
            JOptionPane.DEFAULT_OPTION,
            if (status.jdeployUpdatesAvailable == true) JOptionPane.INFORMATION_MESSAGE else JOptionPane.PLAIN_MESSAGE,
            null,
            options,
            options[0],
        )
        if (choice == 0) {
            runCatching { openSerialSlingerUpdatePage() }
                .onFailure { error ->
                    JOptionPane.showMessageDialog(
                        this,
                        error.message ?: "Could not open the SerialSlinger update page.",
                        "SerialSlinger Updates",
                        JOptionPane.WARNING_MESSAGE,
                    )
                }
        }
        appendLog(
            "SerialSlinger Update Check",
            listOf(
                DesktopLogEntry(
                    when (status.jdeployUpdatesAvailable) {
                        true -> "jDeploy reported a SerialSlinger update is available."
                        false -> "jDeploy did not report a SerialSlinger update at launch."
                        null -> "jDeploy update status was unavailable in this run."
                    },
                    DesktopLogCategory.APP,
                ),
            ),
        )
    }

    private fun openSerialSlingerUpdatePage() {
        require(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            "Desktop browser integration is not supported on this system. Open ${DesktopAppUpdateSupport.updatePageUrl} manually."
        }
        Desktop.getDesktop().browse(URI(DesktopAppUpdateSupport.updatePageUrl))
        setStatus("Opened SerialSlinger update page.")
    }

    private fun showAppMessageDialog(
        message: String,
        title: String = this.title,
        messageType: Int = JOptionPane.INFORMATION_MESSAGE,
    ) {
        val displayMessage = plainTextDialogMessage(message)
        appMessageDialogDepth += 1
        try {
            if (!messageContainsSelectableCommandSuggestions(message)) {
                val component =
                    if (messageNeedsWrappedDialog(displayMessage)) {
                        val rows = wrappedDialogRows(displayMessage)
                        JScrollPane(
                            wrappedDialogTextArea(
                                message = displayMessage,
                                rows = rows,
                                columns = 54,
                                monospaced = false,
                            ),
                        ).apply {
                            preferredSize = wrappedDialogPreferredSize(rows)
                            border = BorderFactory.createEmptyBorder()
                        }
                    } else {
                        displayMessage
                    }
                JOptionPane.showMessageDialog(this, component, title, messageType)
            } else {
                val textArea = wrappedDialogTextArea(
                    message = displayMessage,
                    rows = 14,
                    columns = 76,
                    monospaced = true,
                )
                val scrollPane =
                    JScrollPane(textArea).apply {
                        preferredSize = Dimension(760, 320)
                    }
                JOptionPane.showMessageDialog(this, scrollPane, title, messageType)
            }
        } finally {
            appMessageDialogDepth = (appMessageDialogDepth - 1).coerceAtLeast(0)
        }
    }

    private val appMessageDialogVisible: Boolean
        get() = appMessageDialogDepth > 0

    private fun plainTextDialogMessage(message: String): String {
        if (!message.trimStart().startsWith("<html", ignoreCase = true)) {
            return message
        }
        return message
            .replace(Regex("(?i)<\\s*br\\s*/?\\s*>"), "\n")
            .replace(Regex("(?i)</\\s*(div|p|li|tr|h[1-6])\\s*>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun messageNeedsWrappedDialog(message: String): Boolean =
        message.contains('\n') || message.lineSequence().any { it.length > 76 }

    private fun wrappedDialogRows(message: String, maximum: Int = 10): Int =
        message.lineSequence()
            .sumOf { line -> ((line.length + 53) / 54).coerceAtLeast(1) }
            .coerceIn(3, maximum)

    private fun wrappedDialogPreferredSize(rows: Int): Dimension =
        Dimension(520, (72 + rows.coerceIn(3, 10) * 18).coerceIn(126, 252))

    private fun wrappedDialogTextArea(
        message: String,
        rows: Int,
        columns: Int,
        monospaced: Boolean,
    ): JTextArea =
        JTextArea(message).apply {
            isEditable = false
            lineWrap = true
            wrapStyleWord = true
            this.rows = rows
            this.columns = columns
            caretPosition = 0
            if (monospaced) {
                font = java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, font.size)
            }
            border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
        }

    private fun messageContainsSelectableCommandSuggestions(message: String): Boolean {
        val commandPattern = Regex("^(python(?:3)?|pipx|pip|brew|adb|pwsh|powershell)(\\s|$)", RegexOption.IGNORE_CASE)
        return message
            .lineSequence()
            .map(String::trim)
            .any { line -> commandPattern.containsMatchIn(line) }
    }

    private fun showDefaultEventLengthDialog() {
        val initialMinutes = displayPreferences.defaultEventLengthMinutes
        val initialHours = initialMinutes / 60
        val initialRemainderMinutes = initialMinutes % 60
        val hourSpinner = JSpinner(SpinnerNumberModel(initialHours, 0, 24, 1))
        val minuteSpinner = JSpinner(SpinnerNumberModel(initialRemainderMinutes, 0, 55, 5))
        val summaryLabel = JLabel().apply {
            foreground = cloneAccentColor
        }

        fun selectedMinutes(): Int {
            val hours = (hourSpinner.value as? Number)?.toInt()?.coerceIn(0, 24) ?: 0
            val minutes = (minuteSpinner.value as? Number)?.toInt()?.coerceIn(0, 55) ?: 0
            return (hours * 60) + minutes
        }

        fun refreshSummary() {
            val totalMinutes = selectedMinutes()
            summaryLabel.text = if (totalMinutes in 10..(24 * 60)) {
                "Default finish offset: ${DesktopInputSupport.formatDefaultEventLength(totalMinutes)}"
            } else {
                "Choose between 10 minutes and 24 hours."
            }
        }

        hourSpinner.addChangeListener { refreshSummary() }
        minuteSpinner.addChangeListener { refreshSummary() }
        refreshSummary()

        val panel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(summaryLabel)
            add(Box.createVerticalStrut(10))
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    isOpaque = false
                    add(JLabel("Hours"))
                    add(Box.createHorizontalStrut(6))
                    add(hourSpinner)
                    add(Box.createHorizontalStrut(12))
                    add(JLabel("Minutes"))
                    add(Box.createHorizontalStrut(6))
                    add(minuteSpinner)
                },
            )
            add(Box.createVerticalStrut(10))
            add(JLabel("Range: 10 minutes to 24 hours."))
        }

        val result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Default Event Length",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE,
        )
        if (result != JOptionPane.OK_OPTION) {
            return
        }

        try {
            setDefaultEventLengthMinutes(selectedMinutes())
        } catch (exception: IllegalArgumentException) {
            JOptionPane.showMessageDialog(
                this,
                exception.message ?: "Invalid Default Event Length.",
                "Default Event Length",
                JOptionPane.WARNING_MESSAGE,
            )
        }
    }

    private fun showTimedEventDefaultFrequenciesDialog() {
        val initialDefaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(displayPreferences.timedEventDefaultFrequencies)
        val frequency1Spinner = createFrequencySpinner()
        val frequency2Spinner = createFrequencySpinner()
        val frequency3Spinner = createFrequencySpinner()
        val frequencyBSpinner = createFrequencySpinner()
        configureFrequencySpinner(frequency1Spinner, initialDefaults.frequency1Hz)
        configureFrequencySpinner(frequency2Spinner, initialDefaults.frequency2Hz)
        configureFrequencySpinner(frequency3Spinner, initialDefaults.frequency3Hz)
        configureFrequencySpinner(frequencyBSpinner, initialDefaults.frequencyBHz)

        val summaryLabel = JLabel().apply {
            foreground = cloneAccentColor
            alignmentX = Component.LEFT_ALIGNMENT
        }

        fun selectedDefaults(): TimedEventDefaultFrequencies {
            return FrequencySupport.sanitizeTimedEventDefaultFrequencies(
                TimedEventDefaultFrequencies(
                    frequency1Hz = selectedFrequencyHz(frequency1Spinner),
                    frequency2Hz = selectedFrequencyHz(frequency2Spinner),
                    frequency3Hz = selectedFrequencyHz(frequency3Spinner),
                    frequencyBHz = selectedFrequencyHz(frequencyBSpinner),
                ),
            )
        }

        fun refreshSummary() {
            val selected = selectedDefaults()
            summaryLabel.text =
                "Saved defaults: ${FrequencySupport.formatFrequencyMhz(selected.frequency1Hz)}, " +
                    "${FrequencySupport.formatFrequencyMhz(selected.frequency2Hz)}, " +
                    "${FrequencySupport.formatFrequencyMhz(selected.frequency3Hz)}, " +
                    "${FrequencySupport.formatFrequencyMhz(selected.frequencyBHz)}"
        }

        listOf(frequency1Spinner, frequency2Spinner, frequency3Spinner, frequencyBSpinner).forEach { spinner ->
            spinner.addChangeListener { refreshSummary() }
        }
        refreshSummary()

        fun frequencyRow(label: String, spinner: JSpinner): JPanel {
            return JPanel().apply {
                layout = BoxLayout(this, BoxLayout.X_AXIS)
                isOpaque = false
                alignmentX = Component.LEFT_ALIGNMENT
                add(JLabel(label))
                add(Box.createHorizontalStrut(10))
                add(spinner)
            }
        }

        val panel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(summaryLabel)
            add(Box.createVerticalStrut(10))
            add(frequencyRow("Frequency 1", frequency1Spinner))
            add(Box.createVerticalStrut(6))
            add(frequencyRow("Frequency 2", frequency2Spinner))
            add(Box.createVerticalStrut(6))
            add(frequencyRow("Frequency 3", frequency3Spinner))
            add(Box.createVerticalStrut(6))
            add(frequencyRow("Frequency B", frequencyBSpinner))
            add(Box.createVerticalStrut(10))
            add(JLabel("Range: 3.500 MHz to 3.700 MHz. Shared values are allowed.").apply {
                alignmentX = Component.LEFT_ALIGNMENT
            })
        }

        val result = JOptionPane.showConfirmDialog(
            this,
            panel,
            "Timed Event Default Frequencies",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE,
        )
        if (result != JOptionPane.OK_OPTION) {
            return
        }

        displayPreferences = displayPreferences.copy(timedEventDefaultFrequencies = selectedDefaults())
        persistDisplayPreferences()
        setStatus("Saved timed event default frequencies.")
    }

    private fun applyTimedEventDefaultFrequenciesFromMenu() {
        val defaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(displayPreferences.timedEventDefaultFrequencies)
        val existingTemplate = cloneTemplateSettings ?: loadedSnapshot?.settings
        if (existingTemplate == null) {
            JOptionPane.showMessageDialog(this, "Load Timed Event Settings first.")
            return
        }

        if (cloneTemplateSettings == null) {
            cloneTemplateSourceDeviceUniqueId = loadedSnapshot?.info?.deviceUniqueId
            cloneTemplateDaysRemaining = loadedSnapshot?.status?.daysRemaining
            cloneTemplateSourceProductName = loadedSnapshot?.info?.productName
        }
        cloneTemplateSettings = FrequencySupport.applyTimedEventDefaultFrequencies(existingTemplate, defaults)
        setCloneSessionTemplateLocked(false)
        updateCloneTemplateLabel(
            "Clone template frequencies set to defaults.",
            Color(0x0B, 0x3D, 0x91),
        )

        if (currentTransport == null || currentState == null || loadedSnapshot == null) {
            setStatus("Applied default frequencies to the clone template.")
            return
        }

        applyImmediateEdit("timed event default frequencies", updatesTimedEventTemplate = true) { base ->
            val updatedSettings = FrequencySupport.applyTimedEventDefaultFrequencies(base, defaults)
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                lowFrequencyHz = SettingsField(
                    "lowFrequencyHz",
                    "Frequency 1 (FRE 1)",
                    base.lowFrequencyHz,
                    updatedSettings.lowFrequencyHz,
                ),
                mediumFrequencyHz = SettingsField(
                    "mediumFrequencyHz",
                    "Frequency 2 (FRE 2)",
                    base.mediumFrequencyHz,
                    updatedSettings.mediumFrequencyHz,
                ),
                highFrequencyHz = SettingsField(
                    "highFrequencyHz",
                    "Frequency 3 (FRE 3)",
                    base.highFrequencyHz,
                    updatedSettings.highFrequencyHz,
                ),
                beaconFrequencyHz = SettingsField(
                    "beaconFrequencyHz",
                    "Frequency B (FRE B)",
                    base.beaconFrequencyHz,
                    updatedSettings.beaconFrequencyHz,
                ),
            )
        }
    }

    private fun configuredContentSplitPane(): JSplitPane {
        return contentSplitPane.apply {
            resizeWeight = 0.60
            border = BorderFactory.createEmptyBorder(12, 12, 12, 12)
        }
    }

    private fun buildFooter(): JPanel {
        return JPanel(BorderLayout(8, 8)).apply {
            border = BorderFactory.createEmptyBorder(0, 12, 12, 12)
            add(rawSerialRowPanel, BorderLayout.NORTH)
            add(
                JPanel(BorderLayout(8, 0)).apply {
                    isOpaque = false
                    add(statusLabel, BorderLayout.CENTER)
                    add(applyButton, BorderLayout.EAST)
                },
                BorderLayout.SOUTH,
            )
        }
    }

    private fun installTrimmedComboRenderer(comboBox: JComboBox<*>) {
        comboBox.renderer = object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(
                list: JList<*>?,
                value: Any?,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean,
            ): java.awt.Component {
                val component = super.getListCellRendererComponent(
                    list,
                    value?.toString()?.trim(),
                    index,
                    isSelected,
                    cellHasFocus,
                )
                border = BorderFactory.createEmptyBorder(0, 0, 0, 0)
                text = value?.toString()?.trim().orEmpty()
                return component
            }
        }
    }

    private fun buildFormPanel(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(0, 0, 12, 0)
            add(hardwareFaultWarningPanel)
            add(Box.createVerticalStrut(12))
            add(buildSectionPanel(
                title = "Device Settings",
                helperText = "These settings are individual to each device. They are not applied when Clone is used.",
            ) { section ->
                deviceSettingsSectionPanel = section
                var row = 0
                row = addSectionNote(section, row)
                row = addRow(section, row, "Fox Role", foxRoleCombo)
                row = addRow(section, row, arduconEventTypeRowLabel, arduconEventTypeField)
                row = addRow(section, row, "Pattern Text", patternTextField)
                row = addRow(section, row, devicePatternSpeedLabel, devicePatternSpeedField)
                row = addRow(section, row, currentTimeRowLabel, currentTimeRowPanel)
                row = addRow(section, row, systemTimeRowLabel, systemTimeField)
                row = addRow(section, row, manualTimeRowLabel, manualTimeRowPanel)
                row = addRow(section, row, currentFrequencyRowLabel, currentFrequencyField)
                row = addRow(section, row, currentBankRowLabel, currentBankField)
                row = addRow(section, row, dtmfPasswordRowLabel, dtmfPasswordField)
                row = addRow(section, row, pttResetRowLabel, pttResetField)
                row = addRow(section, row, externalBatteryControlRowLabel, batteryModeCombo)
                row = addRow(section, row, transmissionsRowLabel, transmissionsField)
                addRow(section, row, lowBatteryThresholdRowLabel, batteryThresholdField)
            })
            add(Box.createVerticalStrut(12))
            add(
                buildSectionPanel(
                    title = "Timed Event Settings",
                    titleColor = cloneAccentColor,
                    borderColor = cloneAccentBorderColor,
                    helperText = "These settings are written to the connected device when Clone is used.",
                    helperForeground = cloneAccentColor,
                    helperBackground = cloneAccentBackground,
                ) { section ->
                    timedEventSettingsPanel = section
                    var row = 0
                    row = addSectionNote(section, row)
                    row = addRow(section, row, timedEventTypeRowLabel, eventTypeCombo)
                    row = addRow(section, row, "Station ID", stationIdField)
                    row = addRow(section, row, "ID Speed", idSpeedField)
                    row = addRow(section, row, amToneRowLabel, amToneField)
                    row = addRow(section, row, timedPatternSpeedLabel, timedPatternSpeedField)
                    row = addRow(section, row, startTimeRowLabel, startTimeEditorHost)
                    row = addRow(section, row, finishTimeRowLabel, finishTimeEditorHost)
                    row = addRow(section, row, "Event Status", buildEventStatusRow())
                    row = addRow(section, row, lastsRowLabel, lastsField)
                    row = addRow(section, row, daysToRunRowLabel, buildDaysToRunRow())
                    row = addRow(section, row, "Schedule dates", DesktopNestedScrollPane(scheduleSummaryArea))
                    row = addRow(section, row, frequency1Label, frequency1Field)
                    row = addRow(section, row, frequency2Label, frequency2Field)
                    row = addRow(section, row, frequency3Label, frequency3Field)
                    addRow(section, row, frequencyBLabel, frequencyBField)
                },
            )
            add(Box.createVerticalStrut(12))
            add(buildSectionPanel("Device Data") { section ->
                deviceDataSectionPanel = section
                var row = 0
                row = addRow(section, row, internalBatteryRowLabel, internalBatteryField)
                row = addRow(section, row, "External Battery", externalBatteryField)
                row = addRow(section, row, maximumEverTemperatureRowLabel, maximumEverTemperatureField)
                row = addRow(section, row, maximumTemperatureRowLabel, maximumTemperatureField)
                row = addRow(section, row, currentTemperatureRowLabel, currentTemperatureField)
                row = addRow(section, row, minimumTemperatureRowLabel, minimumTemperatureField)
                row = addRow(section, row, thermalShutdownThresholdRowLabel, thermalShutdownThresholdField)
                row = addRow(section, row, temperatureCalibrationRowLabel, temperatureCalibrationField)
                row = addRow(section, row, sessionHistoryView.label, sessionHistoryView.panel)
                row = addRow(section, row, rfFrequencyCalibrationRowLabel, rfFrequencyCalibrationField)
                addRow(section, row, "Version", versionInfoField)
            })
            add(Box.createVerticalGlue())
            updatePatternSpeedVisibility(EventType.NONE)
        }
    }

    private fun buildSectionPanel(
        title: String,
        titleColor: Color? = null,
        borderColor: Color? = null,
        helperText: String? = null,
        helperForeground: Color? = null,
        helperBackground: Color? = null,
        buildRows: (JPanel) -> Unit,
    ): JPanel {
        return JPanel(GridBagLayout()).apply {
            alignmentX = Component.LEFT_ALIGNMENT
            border = BorderFactory.createTitledBorder(
                borderColor?.let(BorderFactory::createLineBorder),
                title,
            ).apply {
                titleColor?.let { this.titleColor = it }
            }
            helperText?.let {
                putClientProperty("sectionHelperText", it)
                putClientProperty("sectionHelperForeground", helperForeground)
                putClientProperty("sectionHelperBackground", helperBackground)
            }
            buildRows(this)
        }
    }

    private fun updateProductSectionTitles(snapshot: DeviceSnapshot?) {
        updateProductSectionTitles(productLabel(snapshot))
        updateProductSpecificRowVisibility(snapshot)
    }

    private fun updateProductSectionTitles(productLabel: String) {
        setSectionTitle(deviceSettingsSectionPanel, "$productLabel Settings")
        setSectionTitle(deviceDataSectionPanel, "$productLabel Data")
    }

    private fun productLabel(snapshot: DeviceSnapshot?): String {
        return when {
            snapshot == null -> "Device"
            snapshot.info.productName.equals("Arducon", ignoreCase = true) -> "Arducon"
            snapshot.info.productName.equals("SignalSlinger", ignoreCase = true) -> "SignalSlinger"
            snapshot.info.productName.isNullOrBlank() -> "SignalSlinger"
            else -> snapshot.info.productName.orEmpty()
        }
    }

    private fun connectedDeviceRequiredMessage(): String {
        return "Connect and load ${activeProductUiProfile().productLabel} first."
    }

    private fun updateProductSpecificRowVisibility(snapshot: DeviceSnapshot?) {
        val showArduconOnlyRows =
            snapshot?.info?.productName.equals("Arducon", ignoreCase = true) ||
                (snapshot == null && selectedDeviceMode() == DeviceMode.ARDUCON)
        val showDaysToRunRow = snapshot?.capabilities?.supportsDaysToRun != false &&
            !(snapshot == null && selectedDeviceMode() == DeviceMode.ARDUCON)
        val showFrequencyProfileRows = snapshot?.capabilities?.supportsFrequencyProfiles != false &&
            !(snapshot == null && selectedDeviceMode() == DeviceMode.ARDUCON)
        setRowVisible(dtmfPasswordRowLabel, dtmfPasswordField, showArduconOnlyRows)
        setRowVisible(arduconEventTypeRowLabel, arduconEventTypeField, showArduconOnlyRows)
        setRowVisible(timedEventTypeRowLabel, eventTypeCombo, !showArduconOnlyRows)
        setRowVisible(amToneRowLabel, amToneField, showArduconOnlyRows)
        setRowVisible(pttResetRowLabel, pttResetField, showArduconOnlyRows)
        setRowVisible(externalBatteryControlRowLabel, batteryModeCombo, !showArduconOnlyRows)
        setRowVisible(lowBatteryThresholdRowLabel, batteryThresholdField, !showArduconOnlyRows)
        setRowVisible(daysToRunRowLabel, daysField.parent ?: daysField, showDaysToRunRow)
        setRowVisible(currentFrequencyRowLabel, currentFrequencyField, showFrequencyProfileRows)
        setRowVisible(currentBankRowLabel, currentBankField, showFrequencyProfileRows)
        updateTimedEventFrequencyVisibility(snapshot?.settings?.eventType ?: loadedSnapshot?.settings?.eventType ?: EventType.NONE)
        deviceSettingsSectionPanel?.revalidate()
        deviceSettingsSectionPanel?.repaint()
        timedEventSettingsPanel?.revalidate()
        timedEventSettingsPanel?.repaint()
    }

    private fun setRowVisible(label: JLabel, component: Component, visible: Boolean) {
        label.isVisible = visible
        component.isVisible = visible
    }

    private fun selectedDeviceMode(): DeviceMode {
        return deviceModeCombo.selectedItem as? DeviceMode ?: DeviceMode.SIGNALSLINGER
    }

    private fun preferredDeviceMode(): DeviceMode {
        return DeviceMode.entries.firstOrNull { it.name == displayPreferences.deviceModeName }
            ?: DeviceMode.SIGNALSLINGER
    }

    private fun activeProductUiProfile(): DeviceProductUiProfile {
        val snapshotProduct = loadedSnapshot?.info?.productName
        return productUiProfileFor(snapshotProduct)
    }

    private fun productUiProfileFor(productName: String?): DeviceProductUiProfile {
        return DeviceMode.entries.firstOrNull { mode ->
            productName.equals(mode.productName, ignoreCase = true)
        }?.uiProfile ?: selectedDeviceMode().uiProfile
    }

    private fun connectionIndicatorText(snapshot: DeviceSnapshot?, portPath: String): String {
        val subject = productUiProfileFor(snapshot?.info?.productName).connectionStatusSubject
        return "Connected to $subject on $portPath"
    }

    private fun connectionClockWarningText(snapshot: DeviceSnapshot?, portPath: String): String {
        return "${connectionIndicatorText(snapshot, portPath)}. Device clock appears out of sync with system time."
    }

    private fun acceptsProduct(productName: String?): Boolean {
        return productName.equals(selectedDeviceMode().productName, ignoreCase = true)
    }

    private fun acceptsProbeResult(probe: SignalSlingerPortProbe): Boolean {
        return probe.state == PortProbeState.DETECTED && acceptsProduct(probe.productName)
    }

    private fun acceptedProbeOrder(): PortProbeOrder = selectedDeviceMode().probeOrder

    private fun connectedDeviceLogEntry(snapshot: DeviceSnapshot?, portPath: String? = currentConnectedPortPath): DesktopLogEntry {
        val port = portPath?.takeIf { it.isNotBlank() } ?: "unknown port"
        val unit = snapshot?.info?.deviceUniqueId
            ?.takeIf { it.isNotBlank() }
            ?.let { " unit $it" }
            .orEmpty()
        return DesktopLogEntry(
            "Connected device type: ${productLabel(snapshot)}$unit on $port.",
            DesktopLogCategory.DEVICE,
        )
    }

    private fun setSectionTitle(panel: JPanel?, title: String) {
        (panel?.border as? TitledBorder)?.title = title
        panel?.revalidate()
        panel?.repaint()
    }

    private fun addSectionNote(panel: JPanel, row: Int): Int {
        val helperText = panel.getClientProperty("sectionHelperText") as? String ?: return row
        val helperForeground = panel.getClientProperty("sectionHelperForeground") as? Color ?: Color(0x1F, 0x29, 0x37)
        val helperBackground = panel.getClientProperty("sectionHelperBackground") as? Color ?: Color(0xF3, 0xF4, 0xF6)
        val helperLabel = JLabel(helperText).apply {
            foreground = helperForeground
            border = BorderFactory.createEmptyBorder(6, 8, 6, 8)
        }
        val helperPanel = JPanel(BorderLayout()).apply {
            isOpaque = true
            background = helperBackground
            border = BorderFactory.createLineBorder(helperBackground.darker())
            add(helperLabel, BorderLayout.CENTER)
        }
        val helperConstraints = GridBagConstraints().apply {
            gridx = 0
            gridy = row
            gridwidth = 2
            weightx = 1.0
            fill = GridBagConstraints.HORIZONTAL
            insets = Insets(4, 8, 8, 8)
        }
        panel.add(helperPanel, helperConstraints)
        return row + 1
    }

    private fun createAccentButton(
        title: String,
        accentColor: Color = cloneAccentColor,
        rolloverColor: Color = accentColor,
        accentColorProvider: (() -> Color)? = null,
        rolloverColorProvider: (() -> Color)? = null,
    ): JButton {
        return object : JButton(title) {
            override fun paintComponent(graphics: Graphics) {
                val graphics2d = graphics.create() as Graphics2D
                try {
                    val activeAccentColor = accentColorProvider?.invoke() ?: accentColor
                    val activeRolloverColor = rolloverColorProvider?.invoke() ?: rolloverColor
                    graphics2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                    val referenceInsets = autoDetectButton.border.getBorderInsets(autoDetectButton)
                    val topInset = referenceInsets.top.coerceAtLeast(2)
                    val bottomInset = referenceInsets.bottom.coerceAtLeast(2)
                    val fillY = topInset
                    val fillHeight = (height - topInset - bottomInset).coerceAtLeast(10)
                    val fillColor = when {
                        !isEnabled -> Color(0xD1, 0xD5, 0xDB)
                        model.isPressed -> activeAccentColor.darker()
                        model.isRollover -> activeRolloverColor
                        else -> activeAccentColor
                    }
                    graphics2d.color = fillColor
                    graphics2d.fillRoundRect(1, fillY, width - 2, fillHeight, 12, 12)
                } finally {
                    graphics2d.dispose()
                }
                super.paintComponent(graphics)
            }

            override fun paintBorder(graphics: Graphics) {
                val graphics2d = graphics.create() as Graphics2D
                try {
                    val activeAccentColor = accentColorProvider?.invoke() ?: accentColor
                    graphics2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                    val referenceInsets = autoDetectButton.border.getBorderInsets(autoDetectButton)
                    val topInset = referenceInsets.top.coerceAtLeast(2)
                    val bottomInset = referenceInsets.bottom.coerceAtLeast(2)
                    val borderY = topInset
                    val borderHeight = (height - topInset - bottomInset).coerceAtLeast(10)
                    graphics2d.color = if (isEnabled) activeAccentColor.darker() else Color(0x9C, 0xA3, 0xAF)
                    graphics2d.drawRoundRect(1, borderY, width - 3, borderHeight - 1, 12, 12)
                } finally {
                    graphics2d.dispose()
                }
            }
        }.apply {
            foreground = Color.WHITE
            isOpaque = false
            isContentAreaFilled = false
            isBorderPainted = false
            isFocusPainted = false
            isRolloverEnabled = true
        }
    }

    private fun cloneButtonAccentColor(): Color {
        return if (cloneSessionTemplateLocked) cloneSessionAccentColor else cloneAccentColor
    }

    private fun cloneButtonRolloverColor(): Color {
        return if (cloneSessionTemplateLocked) cloneSessionRolloverColor else cloneAccentColor
    }

    private fun setCloneSessionTemplateLocked(locked: Boolean) {
        cloneSessionTemplateLocked = locked
        updateCloneWorkflowControls()
    }

    private fun cloneWorkflowPresentation(isBusy: Boolean = backgroundWorkInProgress): CloneWorkflowPresentation {
        val snapshot = loadedSnapshot
        val connected = currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED
        return CloneWorkflowPresentationSupport.present(
            templateLoaded = cloneSessionTemplateLocked,
            canLoadTemplate = !isBusy && connected && snapshot?.capabilities?.supportsScheduling == true,
            canClone =
                !isBusy &&
                    connected &&
                    cloneTemplateSettings?.let { template ->
                        CloneTemplateEligibility.hasCompleteTimedEventSettings(
                            settings = template,
                            daysRemaining = cloneTemplateDaysRemaining,
                            productName = cloneTemplateSourceProductName,
                        )
                    } == true,
            templateSettings = cloneTemplateSettings,
            templateSourceDeviceUniqueId = cloneTemplateSourceDeviceUniqueId,
            attachedSettings = snapshot?.settings,
            attachedDeviceUniqueId = snapshot?.info?.deviceUniqueId,
        )
    }

    private fun updateCloneWorkflowControls(isBusy: Boolean = backgroundWorkInProgress) {
        val presentation = cloneWorkflowPresentation(isBusy)
        savedCloneButton.isEnabled = !isBusy
        loadCloneTemplateButton.text = presentation.loadLabel
        loadCloneTemplateButton.toolTipText = presentation.loadContentDescription
        loadCloneTemplateButton.isEnabled = presentation.loadEnabled
        submitButton.text = presentation.cloneLabel
        submitButton.toolTipText = presentation.cloneContentDescription
        submitButton.isEnabled = presentation.cloneEnabled
        loadCloneTemplateButton.repaint()
        submitButton.repaint()
        revalidate()
    }

    private fun buildCurrentTimeRow(): JPanel {
        return JPanel(BorderLayout(8, 0)).apply {
            isOpaque = false
            add(currentTimeField, BorderLayout.CENTER)
            add(syncTimeButton, BorderLayout.EAST)
        }
    }

    private fun buildManualTimeRow(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            isOpaque = false
            add(manualTimeSpinner)
            add(Box.createHorizontalStrut(8))
            add(setTimeButton)
        }
    }

    private fun buildEventStatusRow(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            isOpaque = false
            add(startsInField)
            add(Box.createHorizontalStrut(8))
            add(disableEventButton)
        }
    }

    private fun createScheduleTimeEditorHost(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
        }
    }

    private fun createRelativeScheduleField(fieldLabel: String): JTextField {
        return JTextField().apply {
            isEditable = false
            cursor = java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
            toolTipText = "Click to choose $fieldLabel."
        }
    }

    private fun createReadOnlySummaryValueLabel(): JLabel {
        return JLabel("Not Set").apply {
            foreground = currentTimeField.foreground
            border = BorderFactory.createEmptyBorder(2, 0, 2, 0)
        }
    }

    private fun buildRelativeScheduleEditorPanel(
        relativeField: JTextField,
        absoluteMirrorField: JLabel,
        absoluteMirrorLabel: JLabel,
    ): JPanel {
        configureInteractiveSelectionField(relativeField)
        absoluteMirrorField.font = absoluteMirrorField.font.deriveFont(absoluteMirrorField.font.size2D - 1f)
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            add(relativeField)
            add(Box.createVerticalStrut(4))
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    isOpaque = false
                    add(absoluteMirrorLabel)
                    add(Box.createHorizontalStrut(8))
                    add(absoluteMirrorField)
                },
            )
        }
    }

    private fun configureInteractiveSelectionField(field: JTextField) {
        field.border = editableTextFieldBorder
        field.background = editableTextFieldBackground
        field.isOpaque = true
        field.disabledTextColor = field.foreground
    }

    private fun buildDateTimeEditorRow(spinner: JSpinner, statusLabel: JLabel): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            isOpaque = false
            add(spinner)
            add(Box.createHorizontalStrut(8))
            add(statusLabel)
        }
    }

    private fun buildDaysToRunRow(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            isOpaque = false
            add(daysField)
            add(Box.createHorizontalStrut(8))
            add(daysRemainingLabel)
        }
    }

    private fun updateDaysToRunDisplay(snapshot: DeviceSnapshot) {
        val settings = snapshot.settings
        scheduleSummaryArea.text = SchedulePresentation.scheduleLines(settings).joinToString("\n")
        scheduleSummaryArea.caretPosition = 0
        sessionStopArea.text = JvmTimeSupport.describeSessionHistory(snapshot.status.sessionHistory)
        sessionStopArea.caretPosition = 0
        daysField.value = settings.daysToRun.coerceAtLeast(1)
        daysRemainingLabel.text = JvmTimeSupport.formatDaysToRunRemainingSummary(
            totalDaysToRun = settings.daysToRun,
            daysToRunRemaining = snapshot.status.daysRemaining,
            currentTimeCompact = settings.currentTimeCompact,
            startTimeCompact = settings.startTimeCompact,
            finishTimeCompact = settings.finishTimeCompact,
        )
        daysRemainingLabel.toolTipText = if (daysRemainingLabel.text.isBlank()) {
            null
        } else {
            "Remaining scheduled windows; elapsed windows do not prove completed sessions."
        }
    }

    private fun updateHardwareFaultWarning(
        snapshot: DeviceSnapshot?,
        isBusy: Boolean = backgroundWorkInProgress,
    ) {
        val faults = snapshot?.status?.hardwareFaults.orEmpty()
        hardwareFaultWarningPanel.isVisible = faults.isNotEmpty()
        hardwareFaultWarningText.text = if (faults.isEmpty()) "" else HardwareFaultPresentation.summary(faults)
        clearHardwareFaultsButton.isEnabled = DesktopAutomaticWorkPolicy.hardwareFaultClearEnabled(
            hasFaults = faults.isNotEmpty(),
            isBusy = isBusy,
            transportAvailable = currentTransport != null,
        )
        hardwareFaultWarningPanel.revalidate()
        hardwareFaultWarningPanel.repaint()
    }

    private fun clearHardwareFaultHistory() {
        val transport = currentTransport ?: return
        val state = currentState ?: return
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            HardwareFaultPresentation.clearConfirmation,
            HardwareFaultPresentation.clearDialogTitle,
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.YES_OPTION) return

        runInBackground("Clearing hardware failure log...") {
            transport.sendCommands(listOf(HardwareFaultPresentation.clearCommand))
            val responseLines = transport.readAvailableLines()
            val nextState = DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            currentState = nextState
            loadedSnapshot = nextState.snapshot
            SwingUtilities.invokeLater {
                applySnapshotToForm(nextState.snapshot, recalculateClockOffset = false)
                val remaining = nextState.snapshot?.status?.hardwareFaults.orEmpty()
                setStatus(if (remaining.isEmpty()) "Hardware failure log cleared." else "Active hardware failure remains recorded.")
            }
        }
    }

    private fun installImmediateApplyHandlers() {
        installTextCommitHandler(stationIdField, "Station ID") { applyStationIdChange() }
        installTextCommitHandler(patternTextField, "Pattern Text") { applyPatternTextChange() }
        installComboCommitHandler(idSpeedField) { applyIdSpeedChange() }
        installComboCommitHandler(devicePatternSpeedField) { applyPatternSpeedChange() }
        installComboCommitHandler(timedPatternSpeedField) { applyPatternSpeedChange() }
        installComboCommitHandler(batteryThresholdField) { applyBatteryThresholdChange() }
        installTextCommitHandler(dtmfPasswordField, "DTMF Password") { applyDtmfPasswordChange() }
        installComboCommitHandler(amToneField) { applyAmToneChange() }
        installComboCommitHandler(pttResetField) { applyPttResetChange() }
        installSpinnerCommitHandler(daysField, "Days To Run", hasMeaningfulChange = { true }) { applyDaysToRunChange() }
        installSpinnerCommitHandler(
            frequency1Field,
            "Frequency 1",
            hasMeaningfulChange = { selectedFrequencyHz(frequency1Field) != currentConnectedTimedSettings().lowFrequencyHz },
        ) { applyFrequency1Change() }
        installSpinnerCommitHandler(
            frequency2Field,
            "Frequency 2",
            hasMeaningfulChange = { selectedFrequencyHz(frequency2Field) != currentConnectedTimedSettings().mediumFrequencyHz },
        ) { applyFrequency2Change() }
        installSpinnerCommitHandler(
            frequency3Field,
            "Frequency 3",
            hasMeaningfulChange = { selectedFrequencyHz(frequency3Field) != currentConnectedTimedSettings().highFrequencyHz },
        ) { applyFrequency3Change() }
        installSpinnerCommitHandler(
            frequencyBField,
            "Frequency B",
            hasMeaningfulChange = { selectedFrequencyHz(frequencyBField) != currentConnectedTimedSettings().beaconFrequencyHz },
        ) { applyFrequencyBChange() }

        eventTypeCombo.addActionListener {
            if (!updatingForm) {
                (eventTypeCombo.selectedItem as? EventType)?.let { eventType ->
                    appendUserActionLog("Selected Event Type: ${formatEventTypeLabel(eventType)}.")
                }
                applyEventTypeChange()
            }
        }
        foxRoleCombo.addActionListener {
            if (!updatingForm) {
                foxRoleCombo.selectedItem?.let { foxRole ->
                    appendUserActionLog("Selected Fox Role: $foxRole.")
                }
                applyFoxRoleChange()
            }
        }
        batteryModeCombo.addActionListener {
            if (!updatingForm) {
                applyBatteryModeChange()
            }
        }
        installDateTimeCommitHandler(
            startTimeSpinner,
            "Start Time",
        ) { applyStartTimeChange() }
        installDateTimeCommitHandler(
            finishTimeSpinner,
            "Finish Time",
        ) { applyFinishTimeChange() }
    }

    private fun installTextCommitHandler(field: JTextField, description: String, onCommit: () -> Unit) {
        field.document.addDocumentListener(
            object : javax.swing.event.DocumentListener {
                override fun insertUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                override fun removeUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                override fun changedUpdate(event: javax.swing.event.DocumentEvent?) = markPending()

                private fun markPending() {
                    if (!updatingForm && field.isEditable && field.isEnabled) {
                        rememberPendingImmediateEdit(description, field, onCommit)
                    }
                }
            },
        )
        field.addActionListener {
            if (!updatingForm && field.isEditable && field.isEnabled) {
                commitPendingImmediateEdit(orElse = onCommit)
            }
        }
        field.addFocusListener(
            object : FocusAdapter() {
                override fun focusLost(event: FocusEvent?) {
                    if (!updatingForm && field.isEditable && field.isEnabled) {
                        commitPendingImmediateEdit(orElse = onCommit)
                    }
                }
            },
        )
    }

    private fun installComboCommitHandler(comboBox: JComboBox<*>, onCommit: () -> Unit) {
        comboBox.addActionListener {
            if (!updatingForm && comboBox.isEnabled) {
                onCommit()
            }
        }
    }

    private fun installSpinnerCommitHandler(
        spinner: JSpinner,
        description: String,
        hasMeaningfulChange: () -> Boolean = { true },
        onCommit: () -> Unit,
    ) {
        fun markPending() {
            if (!updatingForm && spinner.isEnabled) {
                rememberPendingImmediateEdit(description, spinner, onCommit)
            }
        }

        fun attachEditorHandlers() {
            val textField = spinnerEditorTextField(spinner)
            if (textField.getClientProperty(SPINNER_COMMIT_HANDLER_INSTALLED_KEY) == true) {
                return
            }
            textField.putClientProperty(SPINNER_COMMIT_HANDLER_INSTALLED_KEY, true)
            textField.document.addDocumentListener(
                object : javax.swing.event.DocumentListener {
                    override fun insertUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                    override fun removeUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                    override fun changedUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                },
            )
            val commitAction = {
                commitSpinnerEditorAndPendingEdit(
                    spinner = spinner,
                    source = spinner,
                    onCommit = onCommit,
                    canCommit = { !updatingForm && spinner.isEnabled },
                    hasMeaningfulChange = hasMeaningfulChange,
                )
            }
            registerSpinnerEditorCommitAction(textField, commitAction)
            textField.addActionListener { commitAction() }
            textField.addFocusListener(
                object : FocusAdapter() {
                    override fun focusLost(event: FocusEvent?) {
                        if (!updatingForm && spinner.isEnabled) {
                            commitAction()
                        }
                    }
                },
            )
        }

        attachEditorHandlers()
        spinner.addPropertyChangeListener("editor") {
            attachEditorHandlers()
        }
        spinner.addChangeListener {
            markPending()
        }
    }

    private fun installDateTimeCommitHandler(
        spinner: JSpinner,
        description: String,
        hasMeaningfulChange: () -> Boolean = { true },
        onCommit: () -> Unit,
    ) {
        val textField = spinnerEditorTextField(spinner)
        textField.document.addDocumentListener(
            object : javax.swing.event.DocumentListener {
                override fun insertUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                override fun removeUpdate(event: javax.swing.event.DocumentEvent?) = markPending()
                override fun changedUpdate(event: javax.swing.event.DocumentEvent?) = markPending()

                private fun markPending() {
                    if (!updatingForm && !isDateTimeCommitSuppressed(spinner) && !shouldSuppressScheduleCommit(spinner)) {
                        rememberPendingImmediateEdit(description, spinner, onCommit)
                    }
                }
            },
        )
        val commitAction = {
            commitSpinnerEditorAndPendingEdit(
                spinner = spinner,
                source = spinner,
                onCommit = onCommit,
                canCommit = {
                    !updatingForm && !isDateTimeCommitSuppressed(spinner) && !shouldSuppressScheduleCommit(spinner)
                },
                hasMeaningfulChange = hasMeaningfulChange,
            )
        }
        registerSpinnerEditorCommitAction(textField, commitAction)
        textField.addActionListener { commitAction() }
        textField.addFocusListener(
            object : FocusAdapter() {
                override fun focusLost(event: FocusEvent?) {
                    if (!updatingForm && !isDateTimeCommitSuppressed(spinner) && !shouldSuppressScheduleCommit(spinner)) {
                        commitAction()
                    }
                }
            },
        )
    }

    private fun registerSpinnerEditorCommitAction(textField: JFormattedTextField, commitAction: () -> Unit) {
        textField.inputMap.put(KeyStroke.getKeyStroke("ENTER"), SPINNER_EDITOR_COMMIT_ACTION_KEY)
        textField.actionMap.put(
            SPINNER_EDITOR_COMMIT_ACTION_KEY,
            object : AbstractAction() {
                override fun actionPerformed(event: java.awt.event.ActionEvent?) {
                    commitAction()
                }
            },
        )
    }

    private fun commitSpinnerEditorAndPendingEdit(
        spinner: JSpinner,
        source: Any,
        onCommit: () -> Unit,
        canCommit: () -> Boolean,
        hasMeaningfulChange: () -> Boolean,
    ) {
        if (!canCommit()) {
            return
        }
        try {
            spinner.commitEdit()
        } catch (_: Exception) {
            // Let the existing field validation path surface the actual problem.
        }
        if (!hasMeaningfulChange()) {
            clearPendingImmediateEdit(source)
            return
        }
        commitPendingImmediateEdit(orElse = onCommit)
    }

    private fun commitFocusedEditorThenPendingImmediateEdit() {
        val focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
        val commitAction = (focusOwner as? JFormattedTextField)
            ?.actionMap
            ?.get(SPINNER_EDITOR_COMMIT_ACTION_KEY)
        if (commitAction != null) {
            commitAction.actionPerformed(null)
            return
        }
        commitPendingImmediateEdit()
    }

    private fun shouldSuppressScheduleCommit(spinner: JSpinner): Boolean {
        return spinner in listOf(startTimeSpinner, finishTimeSpinner) &&
            (
                isScheduleInteractionSuppressed() ||
                    startTimeFinishAdjustmentDialogOpen ||
                    startTimeDaysToRunDialogOpen ||
                    multiDayDurationGuardDialogOpen ||
                    lastsDurationDialogOpen
                )
    }

    private fun rememberPendingImmediateEdit(description: String, source: Any, onCommit: () -> Unit) {
        if (backgroundWorkInProgress) {
            return
        }
        pendingImmediateEdit = PendingImmediateEdit(description, source, onCommit)
        updateApplyButtonState()
    }

    private fun clearPendingImmediateEdit(source: Any? = null) {
        if (source != null && pendingImmediateEdit?.source !== source) {
            return
        }
        pendingImmediateEdit = null
        updateApplyButtonState()
    }

    private fun commitPendingImmediateEdit(orElse: (() -> Unit)? = null) {
        if (backgroundWorkInProgress) {
            return
        }
        val pending = pendingImmediateEdit
        clearPendingImmediateEdit()
        (pending?.onCommit ?: orElse)?.invoke()
    }

    private fun updateApplyButtonState() {
        val pending = pendingImmediateEdit
        applyButton.isEnabled =
            pending != null &&
            !backgroundWorkInProgress &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED
        applyButton.toolTipText = pending?.let {
            "Apply pending ${it.description.lowercase()} change."
        } ?: "Make a change in a field, then click Apply."
    }

    private fun addRow(panel: JPanel, row: Int, label: String, component: Component): Int {
        return addRow(panel, row, JLabel(label), component)
    }

    private fun addRow(panel: JPanel, row: Int, labelComponent: JLabel, component: Component): Int {
        val labelConstraints = GridBagConstraints().apply {
            gridx = 0
            gridy = row
            anchor = GridBagConstraints.WEST
            insets = Insets(2, 8, 2, 8)
        }
        val fieldConstraints = GridBagConstraints().apply {
            gridx = 1
            gridy = row
            weightx = 1.0
            fill = GridBagConstraints.HORIZONTAL
            insets = Insets(2, 8, 2, 8)
        }
        panel.add(labelComponent, labelConstraints)
        panel.add(component, fieldConstraints)
        return row + 1
    }

    fun controlSnapshot(): DesktopControlSnapshot {
        require(SwingUtilities.isEventDispatchThread())
        return DesktopControlSnapshot(
            version = SerialSlingerAppVersion.value,
            deviceMode = selectedDeviceMode().label,
            busy = backgroundWorkInProgress,
            exitProtected = exitProtectedOperation != null,
            protectedOperation = exitProtectedOperation,
            connectionState = currentState?.connectionState?.name ?: ConnectionState.DISCONNECTED.name,
            connectionIndicator = connectionIndicatorMessage,
            status = statusLabel.text.orEmpty(),
            connectedPort = currentConnectedPortPath,
            selectedPort = selectedProbe()?.portInfo?.systemPortPath,
            product = loadedSnapshot?.info?.productName,
            softwareVersion = loadedSnapshot?.info?.softwareVersion,
            hardwareBuild = loadedSnapshot?.info?.hardwareBuild,
            windowVisible = isVisible,
            windowDisplayable = isDisplayable,
            windowX = location.x,
            windowY = location.y,
            windowWidth = width,
            windowHeight = height,
        )
    }

    fun controlSetDeviceMode(modeLabel: String): DesktopControlCommandResult {
        require(SwingUtilities.isEventDispatchThread())
        val mode = DeviceMode.entries.firstOrNull {
            it.label.equals(modeLabel, ignoreCase = true) ||
                it.productName.equals(modeLabel, ignoreCase = true) ||
                it.name.equals(modeLabel, ignoreCase = true)
        } ?: return DesktopControlCommandResult(false, "Unknown device mode `$modeLabel`.")
        if (backgroundWorkInProgress) {
            return DesktopControlCommandResult(false, "Busy: ${statusLabel.text.orEmpty()}")
        }
        if (selectedDeviceMode() != mode) {
            deviceModeCombo.selectedItem = mode
        }
        return DesktopControlCommandResult(true, "Device Mode set to ${mode.label}.")
    }

    fun controlFindDevice(): DesktopControlCommandResult {
        require(SwingUtilities.isEventDispatchThread())
        if (backgroundWorkInProgress) {
            return DesktopControlCommandResult(false, "Busy: ${statusLabel.text.orEmpty()}")
        }
        autoDetectPorts()
        return DesktopControlCommandResult(true, "Find Device started.")
    }

    fun controlSendRawCommand(command: String): DesktopControlCommandResult {
        require(SwingUtilities.isEventDispatchThread())
        val trimmed = command.trim()
        if (trimmed.isBlank()) {
            return DesktopControlCommandResult(false, "Raw command is blank.")
        }
        if (backgroundWorkInProgress) {
            return DesktopControlCommandResult(false, "Busy: ${statusLabel.text.orEmpty()}")
        }
        rawCommandField.text = trimmed
        sendRawSerialCommand()
        return DesktopControlCommandResult(true, "Raw command started: $trimmed")
    }

    fun controlShowWindow(x: Int?, y: Int?): DesktopControlCommandResult {
        require(SwingUtilities.isEventDispatchThread())
        if (x != null && y != null) {
            setLocation(x, y)
        }
        extendedState = extendedState and Frame.ICONIFIED.inv()
        isVisible = true
        toFront()
        requestFocus()
        return DesktopControlCommandResult(true, "Window shown at ${location.x},${location.y}.")
    }

    private fun maybeStartDesktopControlServer() {
        if (desktopControlServer != null) {
            return
        }
        if (!DesktopControlServer.shouldEnable()) {
            return
        }
        desktopControlServer = DesktopControlServer.start(this).also { server ->
            appendLog(
                "Desktop Control",
                listOf(
                    DesktopLogEntry(
                        "Desktop control server listening at ${server.baseUrl}; discovery file: ${server.discoveryFile}",
                        DesktopLogCategory.APP,
                    ),
                ),
            )
        }
    }

    private fun handleDeviceModeChanged() {
        val mode = selectedDeviceMode()
        displayPreferences = displayPreferences.copy(deviceModeName = mode.name)
        persistDisplayPreferences()
        appendLog(
            "Device Mode",
            listOf(DesktopLogEntry("Device mode set to ${mode.label}. Other device types will be ignored.", DesktopLogCategory.APP)),
        )
        val wasUpdatingForm = updatingForm
        updatingForm = true
        try {
            clearDeviceStateForDeviceModeChange()
            clearFormForUnread()
            updateProductSectionTitles(null)
            updateAdvancedDeviceDataRefreshTimer()
        } finally {
            updatingForm = wasUpdatingForm
        }
        showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "Not Connected")
        setStatus("${mode.label} mode selected.")
        knownProbeResults.clear()
        autoDetectNoDeviceFound = false
        updateAdvancedMenuItems()
        refreshAvailablePorts(silent = true)
    }

    private fun clearDeviceStateForDeviceModeChange() {
        stopAdvancedDeviceDataRefreshTimer()
        if (temperatureLogTimer != null) {
            setTemperatureLoggingEnabled(false)
        }
        try {
            currentTransport?.disconnect()
        } catch (_: Exception) {
        }
        currentTransport = null
        currentConnectedPortPath = null
        currentState = null
        loadedSnapshot = null
        lastConnectedDeviceIdentityProbeAtMs = 0L
        temperatureResetCommandsSupported = null
        cloneTemplateSettings = null
        cloneTemplateSourceDeviceUniqueId = null
        cloneTemplateDaysRemaining = null
        cloneTemplateSourceProductName = null
        setCloneSessionTemplateLocked(false)
        updateCloneTemplateLabel("Clone template not set")
    }

    private fun smartPollPorts() {
        if (backgroundWorkInProgress) {
            return
        }
        val freshPorts = SignalSlingerPortDiscovery.listAvailablePorts()
        refreshAvailablePorts(freshPorts, silent = true)
        maybeScheduleConnectedDeviceIdentityProbe()
        maybeSchedulePassiveProbe(freshPorts.map { it.portInfo })
    }

    private fun maybeScheduleConnectedDeviceIdentityProbe() {
        if (
            DesktopAutomaticWorkPolicy.shouldDeferIdentityProbe(
                backgroundWorkInProgress = backgroundWorkInProgress,
                identityReloadInProgress = connectedDeviceIdentityReloadInProgress,
                firmwarePromptVisible = automaticFirmwareUpdatePromptVisible,
                appMessageDialogVisible = appMessageDialogVisible,
                deviceDataSampleInProgress = temperatureLogSampleInProgress.get(),
            )
        ) {
            return
        }
        val snapshot = loadedSnapshot ?: return
        if (!snapshot.info.productName.equals(DeviceMode.SIGNALSLINGER.productName, ignoreCase = true)) {
            return
        }
        val expectedIdentity = snapshot.info.deviceIdentityObservation()
        val nowMs = System.currentTimeMillis()
        if ((nowMs - lastConnectedDeviceIdentityProbeAtMs) < CONNECTED_DEVICE_IDENTITY_PROBE_INTERVAL_MS) {
            return
        }
        val probeTransport = currentTransport ?: return
        val probeState = currentState ?: return
        val portPath = currentConnectedPortPath ?: return
        if (probeState.connectionState != ConnectionState.CONNECTED) {
            return
        }
        if (!connectedDeviceIdentityProbeInProgress.compareAndSet(false, true)) {
            return
        }
        if (
            DesktopAutomaticWorkPolicy.shouldDeferIdentityProbe(
                backgroundWorkInProgress = backgroundWorkInProgress,
                identityReloadInProgress = connectedDeviceIdentityReloadInProgress,
                firmwarePromptVisible = automaticFirmwareUpdatePromptVisible,
                appMessageDialogVisible = appMessageDialogVisible,
                deviceDataSampleInProgress = temperatureLogSampleInProgress.get(),
            )
        ) {
            connectedDeviceIdentityProbeInProgress.set(false)
            return
        }
        lastConnectedDeviceIdentityProbeAtMs = nowMs

        Thread {
            try {
                val result = DeviceSessionController.probeDeviceIdentity(probeTransport)
                if (
                    result
                        .comparisonWith(expectedIdentity)
                        .decisionFor(DeviceIdentityCheckPurpose.PASSIVE) != DeviceIdentityDecision.RELOAD_AND_CANCEL
                ) {
                    return@Thread
                }

                SwingUtilities.invokeLater {
                    if (
                        currentTransport !== probeTransport ||
                        currentState !== probeState ||
                        currentConnectedPortPath != portPath ||
                        loadedSnapshot?.info?.deviceIdentityObservation() != expectedIdentity
                    ) {
                        return@invokeLater
                    }
                    handleConnectedDeviceIdentityChanged(
                        portPath = portPath,
                        expectedIdentity = expectedIdentity,
                        observedIdentity = result.observation,
                    )
                }
            } catch (_: Exception) {
                // A transient failed identity probe must not replace the normal
                // connected-port communication-failure handling.
            } finally {
                connectedDeviceIdentityProbeInProgress.set(false)
            }
        }.apply {
            name = "serialslinger-connected-device-identity-probe"
            isDaemon = true
            start()
        }
    }

    private fun handleConnectedDeviceIdentityChanged(
        portPath: String,
        expectedIdentity: DeviceIdentityObservation,
        observedIdentity: DeviceIdentityObservation,
    ) {
        if (
            currentConnectedPortPath != portPath ||
            loadedSnapshot?.info?.deviceIdentityObservation() != expectedIdentity ||
            connectedDeviceIdentityReloadInProgress
        ) {
            return
        }
        // Swing continues dispatching USB-monitor events while a modal reply dialog is open.
        // Close the stale reply immediately so it cannot cover the replacement-device reload
        // or a firmware update offered after that reload.
        dismissRawCommandReplyDialog()
        if (backgroundWorkInProgress || appMessageDialogVisible) {
            Timer(250) {
                handleConnectedDeviceIdentityChanged(portPath, expectedIdentity, observedIdentity)
            }.apply {
                isRepeats = false
                start()
            }
            return
        }

        connectedDeviceIdentityReloadInProgress = true
        val reason = observedIdentity.reloadReason(expectedIdentity, portPath)
        appendLog(
            "Device Change",
            listOf(
                DesktopLogEntry(
                    reason,
                    DesktopLogCategory.DEVICE,
                ),
                DesktopLogEntry(
                    "Discarding cached settings, reloading the attached device, and checking its firmware.",
                    DesktopLogCategory.APP,
                ),
            ),
        )
        showConnectionIndicator(ConnectionIndicatorState.SEARCHING, "Reloading the identified SignalSlinger...")
        runInBackground(
            status = "Reloading SignalSlinger settings...",
            verifyConnectedIdentity = false,
            onFailure = {
                markConnectedPortAsUnresponsive("Settings could not be reloaded. Select Find Device to try again.")
                applySnapshotToForm(null)
                updateCloneWorkflowControls()
            },
        ) {
            try {
                val connection = loadPort(portPath, resetConnectedState = true, replacementIdentity = observedIdentity).copy(
                    loadLogTitle = "Device Change Reload",
                    loadLogLeadEntries = listOf(
                        DesktopLogEntry(
                            "Reloaded settings from the attached transmitter.",
                            DesktopLogCategory.DEVICE,
                        ),
                    ),
                )
                SwingUtilities.invokeLater {
                    applyLoadedConnection(connection)
                    setStatus("Reloaded settings from $portPath. Review them before applying your edit.")
                }
            } finally {
                SwingUtilities.invokeLater {
                    connectedDeviceIdentityReloadInProgress = false
                }
            }
        }
    }

    private fun refreshAvailablePorts(
        freshPorts: List<SignalSlingerPortProbe> = SignalSlingerPortDiscovery.listAvailablePorts(),
        silent: Boolean = false,
    ) {
        if (connectedPortMissingFrom(freshPorts.map { it.portInfo })) {
            handleConnectedPortRemoved()
        }

        val selectedPath = selectedProbe()?.portInfo?.systemPortPath
        val connectedAliasGroup = connectedAliasGroupKey()
        knownProbeResults.keys.retainAll(freshPorts.map { it.portInfo.systemPortPath }.toSet())
        val connectedPortPath = currentConnectedPortPath.takeIf {
            currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED
        }
        val merged = freshPorts.map { fresh ->
            val mergedProbe = if (fresh.portInfo.systemPortPath == connectedPortPath) {
                connectedDeviceProbe(fresh.portInfo).also { knownProbeResults[fresh.portInfo.systemPortPath] = it }
            } else {
                knownProbeResults[fresh.portInfo.systemPortPath] ?: fresh
            }
            if (
                connectedAliasGroup != null &&
                fresh.portInfo.systemPortPath != currentConnectedPortPath &&
                DesktopSmartPollingPolicy.aliasGroupKey(fresh.portInfo.systemPortPath) == connectedAliasGroup
            ) {
                mergedProbe.copy(
                    state = PortProbeState.DETECTED,
                    summary = "Paired alias of connected device",
                    productName = currentState?.snapshot?.info?.productName,
                )
            } else {
                mergedProbe
            }
        }.toMutableList()
        if (autoDetectNoDeviceFound) {
            merged.add(0, noConnectedDeviceProbe())
        }

        suppressPortSelectionHandling = true
        try {
            portModel.removeAllElements()
            merged.forEach { portModel.addElement(it) }

            val preferredPath = DesktopAutoDetectPolicy.defaultSelectionPath(
                availablePorts = merged.map { it.portInfo },
                currentSelectionPath = selectedPath,
                lastWorkingPortPath = portMemory.loadLastWorkingPortPath(),
            )
            val selectedIndex = merged.indexOfFirst { it.portInfo.systemPortPath == preferredPath }
            if (selectedIndex >= 0) {
                portComboBox.selectedIndex = selectedIndex
            } else if (autoDetectNoDeviceFound && merged.isNotEmpty()) {
                portComboBox.selectedIndex = 0
            } else if (merged.isNotEmpty()) {
                portComboBox.selectedIndex = 0
            }
        } finally {
            suppressPortSelectionHandling = false
        }

        if (!silent) {
            setStatus("Found ${merged.size} serial port(s).")
        }
    }

    private fun connectedPortMissingFrom(availablePorts: List<DesktopSerialPortInfo>): Boolean {
        val connectedPortPath = currentConnectedPortPath ?: return false
        val connectedAliasGroup = connectedAliasGroupKey()
        return availablePorts.none { portInfo ->
            portInfo.systemPortPath == connectedPortPath ||
                (
                    connectedAliasGroup != null &&
                        DesktopSmartPollingPolicy.aliasGroupKey(portInfo.systemPortPath) == connectedAliasGroup
                    )
        }
    }

    private fun handleConnectedPortRemoved() {
        val removedPortPath = currentConnectedPortPath ?: return
        try {
            currentTransport?.disconnect()
        } catch (_: Exception) {
        }
        currentTransport = null
        currentConnectedPortPath = null
        val updatedState = currentState?.let { state ->
            state.copy(
                connectionState = ConnectionState.DISCONNECTED,
                snapshot = state.snapshot?.copy(
                    status = state.snapshot.status.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        lastCommunicationError = "Connected serial port was removed.",
                    ),
                ),
                lastError = "Connected serial port was removed.",
            )
        }
        currentState = updatedState
        loadedSnapshot = updatedState?.snapshot
        updateProductSectionTitles(loadedSnapshot)
        updateAdvancedDeviceDataRefreshTimer()
        consecutiveDeviceTimeCheckNoResponseCount = 0
        clockPhaseWarningActive = false
        lastClockPhaseErrorMillis = null
        appendLog(
            "Port Monitor",
            listOf(
                DesktopLogEntry(
                    "Connected serial port $removedPortPath was removed.",
                    DesktopLogCategory.DEVICE,
                ),
            ),
        )
        showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "Connected device was removed")
        setStatus("Connected serial port was removed.")
        updateDisplayedClockFields()
    }

    private fun maybeSchedulePassiveProbe(availablePorts: List<DesktopSerialPortInfo>) {
        if (backgroundWorkInProgress || passiveProbeInProgress) {
            return
        }

        val connectedAliasGroup = connectedAliasGroupKey()
        val candidatePorts = if (currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED) {
            availablePorts.filterNot { portInfo ->
                portInfo.systemPortPath == currentConnectedPortPath ||
                    (
                        connectedAliasGroup != null &&
                            DesktopSmartPollingPolicy.aliasGroupKey(portInfo.systemPortPath) == connectedAliasGroup
                        )
            }
        } else {
            availablePorts
        }
        val candidate = DesktopSmartPollingPolicy.nextProbeCandidate(
            availablePorts = candidatePorts,
            knownProbes = knownProbeResults,
            connectedPortPath = currentConnectedPortPath,
        ) ?: return

        passiveProbeInProgress = true
        Thread {
            val result = SignalSlingerPortDiscovery.probePort(candidate, probeOrder = acceptedProbeOrder())

            SwingUtilities.invokeLater {
                passiveProbeInProgress = false
                applyPassiveProbeResult(result)
            }
        }.start()
    }

    private fun applyPassiveProbeResult(result: SignalSlingerPortProbe) {
        val previous = knownProbeResults[result.portInfo.systemPortPath]
        if (result.state == PortProbeState.DETECTED && !acceptsProbeResult(result)) {
            knownProbeResults[result.portInfo.systemPortPath] = result.copy(
                state = PortProbeState.NOT_DETECTED,
                summary = "Ignored ${result.detectedProductLabel()} in ${selectedDeviceMode().label} mode",
            )
            refreshAvailablePorts(silent = true)
            return
        }
        knownProbeResults[result.portInfo.systemPortPath] = result
        if (result.state == PortProbeState.DETECTED && previous?.state != PortProbeState.DETECTED) {
            dismissRawCommandReplyDialog()
        }
        if (
            result.state != PortProbeState.DETECTED &&
            result.portInfo.systemPortPath == currentConnectedPortPath &&
            currentState?.connectionState == ConnectionState.CONNECTED
        ) {
            markConnectedPortAsUnresponsive(
                reason = "Connected device probe failed: ${result.summary}.",
                probeSummary = result.summary,
            )
            return
        }

        if (backgroundWorkInProgress) {
            return
        }

        if (previous?.state == result.state && previous.summary == result.summary) {
            refreshAvailablePorts(silent = true)
            return
        }

        when (result.state) {
            PortProbeState.DETECTED -> {
                if (currentConnectedPortPath == null || autoDetectNoDeviceFound) {
                    autoDetectNoDeviceFound = false
                }
                if (currentConnectedPortPath == null || result.portInfo.systemPortPath == currentConnectedPortPath) {
                    updateProductSectionTitles(result.detectedProductLabel())
                }
                refreshAvailablePorts(silent = true)
                appendLog(
                    "Port Monitor",
                    listOf(
                        DesktopLogEntry(
                            "${result.detectedProductLabel()} is responding on ${result.portInfo.systemPortPath}.",
                            DesktopLogCategory.DEVICE,
                        ),
                        DesktopLogEntry(
                            "Detected device type: ${result.detectedProductLabel()} on ${result.portInfo.systemPortPath}.",
                            DesktopLogCategory.DEVICE,
                        ),
                    ),
                )
                if (currentConnectedPortPath == null) {
                    val preferredDetectedPath = preferredDetectedPortPath(result.portInfo.systemPortPath)
                    if (preferredDetectedPath != null) {
                        selectPort(preferredDetectedPath)
                    }
                    showConnectionIndicator(
                        ConnectionIndicatorState.SEARCHING,
                        "${result.detectedProductLabel()} detected on ${result.portInfo.systemPortPath}. Select it or click Find Device.",
                    )
                    setStatus("${result.detectedProductLabel()} detected on ${result.portInfo.systemPortPath}.")
                }
            }
            PortProbeState.NOT_DETECTED,
            PortProbeState.ERROR,
            -> {
                refreshAvailablePorts(silent = true)
                if (previous?.state == PortProbeState.DETECTED) {
                    appendLog(
                        "Port Monitor",
                        listOf(
                            DesktopLogEntry(
                                "Device is no longer responding on ${result.portInfo.systemPortPath}.",
                                DesktopLogCategory.DEVICE,
                            ),
                        ),
                    )
                }

            }
            PortProbeState.UNCHECKED -> refreshAvailablePorts(silent = true)
        }
    }

    private fun autoDetectPorts() {
        showConnectionIndicator(ConnectionIndicatorState.SEARCHING, "Looking for attached devices...")
        refreshAvailablePorts(silent = true)
        val ports = SignalSlingerPortDiscovery.listAvailablePorts().map { it.portInfo }
        val lastWorkingPortPath = portMemory.loadLastWorkingPortPath()
        val selectedPortPath = selectedProbe()?.portInfo?.systemPortPath
        val connectedPortPath = currentConnectedPortPath.takeIf {
            currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED
        }
        val orderedPorts = DesktopAutoDetectPolicy.detectionOrder(
            availablePorts = ports,
            lastWorkingPortPath = lastWorkingPortPath,
            connectedPortPath = connectedPortPath,
        )

        if (orderedPorts.isEmpty()) {
            if (connectedPortPath != null) {
                runInBackground(
                    status = "Reloading the connected device...",
                    verifyConnectedIdentity = false,
                ) {
                    val connection = loadPort(connectedPortPath, resetConnectedState = true).copy(
                        loadLogTitle = "Find Device Reload",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "No additional serial ports were available; reloaded the connected device.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                    SwingUtilities.invokeLater {
                        applyLoadedConnection(connection)
                        setStatus("Reloaded the connected device on $connectedPortPath.")
                    }
                }
                return
            }
            val fallbackPath = DesktopAutoDetectPolicy.defaultSelectionPath(
                availablePorts = ports,
                currentSelectionPath = connectedPortPath,
                lastWorkingPortPath = lastWorkingPortPath,
            )
            if (fallbackPath != null) {
                selectPort(fallbackPath)
            }
            setStatus("No additional serial ports are available to probe.")
            showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "No Connected Device Found")
            return
        }

        runInBackground(
            status = "Looking for attached devices...",
            verifyConnectedIdentity = false,
        ) {
            val preferredProbeAttempt =
                if (connectedPortPath == null && shouldTryPreferredPortRecovery(selectedPortPath, lastWorkingPortPath, ports)) {
                    attemptAutoDetectPreferredPortRecovery(
                        initialAvailablePorts = ports,
                        selectedPortPath = selectedPortPath,
                        lastWorkingPortPath = lastWorkingPortPath,
                    )
                } else {
                    PreferredProbeAttempt(
                        probeResult = null,
                        loadResult = null,
                        attemptCount = 0,
                        probedPath = null,
                    )
                }
            val preferredProbeResult = preferredProbeAttempt.probeResult
            val preferredLoadResult = preferredProbeAttempt.loadResult
            if (preferredLoadResult != null) {
                SwingUtilities.invokeLater {
                    preferredProbeResult?.let { result ->
                        knownProbeResults[result.portInfo.systemPortPath] = result
                    }
                    refreshAvailablePorts(silent = true)
                    appendLog("Auto Detect", buildList {
                        add(DesktopLogEntry("Trying remembered device port first.", DesktopLogCategory.APP))
                        preferredProbeResult?.let { result ->
                            add(DesktopLogEntry(result.displayLabel, DesktopLogCategory.DEVICE))
                            result.evidenceLines.take(3).forEach { line ->
                                add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL))
                            }
                        }
                    })
                    autoDetectNoDeviceFound = false
                    selectPort(preferredLoadResult.portPath)
                    applyLoadedConnection(preferredLoadResult)
                    setStatus("Detected and loaded device on ${preferredLoadResult.portPath}.")
                }
                return@runInBackground
            }

            val scannedPorts = if (preferredProbeAttempt.probedPath != null) {
                orderedPorts.filterNot { it.systemPortPath == preferredProbeAttempt.probedPath }
            } else {
                orderedPorts
            }
            val scanResult = SignalSlingerPortDiscovery.findFirstDetectedPort(
                ports = scannedPorts,
                probeOrder = acceptedProbeOrder(),
                onProbeComplete = { result ->
                    knownProbeResults[result.portInfo.systemPortPath] = result
                    SwingUtilities.invokeLater {
                        if (result.state == PortProbeState.DETECTED) {
                            dismissRawCommandReplyDialog()
                        }
                        refreshAvailablePorts(silent = true)
                        selectPort(result.portInfo.systemPortPath)
                        setStatus(
                            if (result.state == PortProbeState.DETECTED) {
                                updateProductSectionTitles(result.detectedProductLabel())
                                "Detected ${result.detectedProductLabel()} on ${result.portInfo.systemPortPath}. Loading settings..."
                            } else {
                                "Probed ${result.portInfo.systemPortPath}. Continuing search..."
                            },
                        )
                    }
                },
            )
            val finalPorts = ports
            val finalScanResult = scanResult
            val detected = finalScanResult.detected
            val loadPortPath = detected?.portInfo?.systemPortPath
            val loadResult = loadPortPath?.let { resolvedPortPath ->
                loadPort(resolvedPortPath).let { connection ->
                    connection.copy(
                        loadLogTitle = "Auto Detect Load",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                            "Detected ${detected.detectedProductLabel()} on ${detected.portInfo.systemPortPath}; loading settings from $resolvedPortPath.",
                            DesktopLogCategory.APP,
                        ),
                            DesktopLogEntry(
                                "Loaded ${connection.result.commandsSent.size} command(s) and received ${connection.result.linesReceived.size} line(s).",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                }
            }
            val currentConnectionStillOpen = connectedPortPath != null &&
                currentTransport != null &&
                currentState?.connectionState == ConnectionState.CONNECTED
            val connectedPortVerification = connectedPortPath
                ?.takeUnless { currentConnectionStillOpen }
                ?.takeIf { path -> finalPorts.any { it.systemPortPath == path } }
                ?.let { path ->
                    val preferredPath = DesktopSmartPollingPolicy.preferredPortPath(finalPorts, path) ?: path
                    SignalSlingerPortDiscovery.probePort(resolvePortInfoFor(preferredPath), probeOrder = acceptedProbeOrder())
                }
            val connectedPortStillAvailable = currentConnectionStillOpen ||
                connectedPortVerification?.state == PortProbeState.DETECTED
            val connectedPortReload =
                if (detected == null && connectedPortStillAvailable) {
                    loadPort(requireNotNull(connectedPortPath), resetConnectedState = true).copy(
                        loadLogTitle = "Find Device Reload",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "No additional device was found; reloaded the device on the existing serial port.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                } else {
                    null
                }

            SwingUtilities.invokeLater {
                preferredProbeResult?.let { result ->
                    knownProbeResults[result.portInfo.systemPortPath] = result
                }
                connectedPortVerification?.let { result ->
                    knownProbeResults[result.portInfo.systemPortPath] = result
                }
                refreshAvailablePorts(silent = true)
                appendLog("Auto Detect", buildList {
                    add(DesktopLogEntry("Scanning ${scannedPorts.size} serial port(s).", DesktopLogCategory.APP))
                    if (
                        preferredProbeResult != null &&
                        finalScanResult.probes.none { it.portInfo.systemPortPath == preferredProbeResult.portInfo.systemPortPath }
                    ) {
                        val preferredProbeIntro = if (preferredProbeAttempt.attemptCount > 1) {
                            "Trying remembered device port first (${preferredProbeAttempt.attemptCount} attempts)."
                        } else {
                            "Trying remembered device port first."
                        }
                        add(DesktopLogEntry(preferredProbeIntro, DesktopLogCategory.APP))
                        add(DesktopLogEntry(preferredProbeResult.displayLabel, DesktopLogCategory.DEVICE))
                        preferredProbeResult.evidenceLines.take(3).forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL))
                        }
                    }
                    scanResult.probes.forEach { result ->
                        add(DesktopLogEntry(result.displayLabel, DesktopLogCategory.DEVICE))
                        result.evidenceLines.take(3).forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL))
                        }
                    }
                    if (
                        connectedPortVerification != null &&
                        finalScanResult.probes.none { it.portInfo.systemPortPath == connectedPortVerification.portInfo.systemPortPath }
                    ) {
                        add(
                            DesktopLogEntry(
                                connectedPortVerification.displayLabel,
                                DesktopLogCategory.DEVICE,
                            ),
                        )
                        connectedPortVerification.evidenceLines.take(3).forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL))
                        }
                    }
                })

                if (detected != null && loadResult != null) {
                    autoDetectNoDeviceFound = false
                    selectPort(loadResult.portPath)
                    applyLoadedConnection(loadResult)
                    setStatus("Detected and loaded device on ${loadResult.portPath}.")
                    return@invokeLater
                }

                if (connectedPortReload != null) {
                    autoDetectNoDeviceFound = false
                    selectPort(connectedPortReload.portPath)
                    applyLoadedConnection(connectedPortReload)
                    setStatus("No additional device found. Reloaded ${connectedPortReload.portPath}.")
                    return@invokeLater
                }

                val fallbackPath = DesktopAutoDetectPolicy.defaultSelectionPath(
                    availablePorts = finalPorts,
                    currentSelectionPath = connectedPortPath,
                    lastWorkingPortPath = lastWorkingPortPath,
                )
                if (fallbackPath != null) {
                    selectPort(fallbackPath)
                }

                if (connectedPortStillAvailable) {
                    autoDetectNoDeviceFound = false
                    showConnectionIndicator(ConnectionIndicatorState.CONNECTED, connectionIndicatorText(loadedSnapshot, connectedPortPath.orEmpty()))
                    refreshAvailablePorts(silent = true)
                    appendLog(
                        "Auto Detect",
                        listOf(
                            DesktopLogEntry(
                                "No additional device found. Keeping ${connectedPortPath} connected.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                    setStatus("No additional device found. Keeping ${connectedPortPath} selected.")
                } else {
                    autoDetectNoDeviceFound = true
                    refreshAvailablePorts(silent = true)
                    appendLog(
                        "Auto Detect Failed",
                        listOf(
                            DesktopLogEntry(
                                "No connected device was found on the available serial ports.",
                                DesktopLogCategory.DEVICE,
                            ),
                        ),
                    )
                    showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "No Connected Device Found")
                    setStatus(
                        if (lastWorkingPortPath != null && finalPorts.any { it.systemPortPath == lastWorkingPortPath }) {
                            "No device found. Restored last working port ${lastWorkingPortPath}."
                        } else {
                            "No device found on current serial ports."
                        },
                    )
                }
            }
        }
    }

    private fun preferredAutoDetectProbePath(
        availablePorts: List<DesktopSerialPortInfo>,
        selectedPortPath: String?,
        lastWorkingPortPath: String?,
    ): String? {
        val preferredLastWorkingPath = DesktopSmartPollingPolicy.preferredPortPath(availablePorts, lastWorkingPortPath)
        if (preferredLastWorkingPath != null) {
            return preferredLastWorkingPath
        }
        return DesktopSmartPollingPolicy.preferredPortPath(availablePorts, selectedPortPath)
    }

    private fun shouldTryPreferredPortRecovery(
        selectedPortPath: String?,
        lastWorkingPortPath: String?,
        availablePorts: List<DesktopSerialPortInfo>,
    ): Boolean {
        val preferredPath = preferredAutoDetectProbePath(
            availablePorts = availablePorts,
            selectedPortPath = selectedPortPath,
            lastWorkingPortPath = lastWorkingPortPath,
        ) ?: return false
        return DesktopSmartPollingPolicy.aliasCandidates(preferredPath).any { candidatePath ->
            acceptsProduct(knownProbeResults[candidatePath]?.productName)
        }
    }

    private fun isTransientAutoDetectProbeFailure(result: SignalSlingerPortProbe?): Boolean {
        val summary = result?.summary?.lowercase().orEmpty()
        return summary.contains("error code 2") ||
            summary.contains("failed to write complete payload") ||
            summary.contains("invalid port descriptor")
    }

    private fun attemptAutoDetectPreferredPortRecovery(
        initialAvailablePorts: List<DesktopSerialPortInfo>,
        selectedPortPath: String?,
        lastWorkingPortPath: String?,
    ): PreferredProbeAttempt {
        var availablePorts = initialAvailablePorts
        var preferredPath = preferredAutoDetectProbePath(
            availablePorts = availablePorts,
            selectedPortPath = selectedPortPath,
            lastWorkingPortPath = lastWorkingPortPath,
        )
        var lastResult: SignalSlingerPortProbe? = null
        var attemptCount = 0

        repeat(4) { attemptIndex ->
            if (preferredPath == null) {
                if (attemptIndex == 3) {
                    return PreferredProbeAttempt(
                        probeResult = lastResult,
                        loadResult = null,
                        attemptCount = attemptCount,
                        probedPath = null,
                    )
                }
                Thread.sleep(600L)
                availablePorts = SignalSlingerPortDiscovery.listAvailablePorts().map { it.portInfo }
                preferredPath = preferredAutoDetectProbePath(
                    availablePorts = availablePorts,
                    selectedPortPath = selectedPortPath,
                    lastWorkingPortPath = lastWorkingPortPath,
                )
                return@repeat
            }

            val candidatePaths = DesktopSmartPollingPolicy.aliasCandidates(preferredPath)
            var shouldRetryAfterCandidates = false

            for (candidatePath in candidatePaths) {
                attemptCount += 1
                try {
                    val connection = loadPort(candidatePath)
                    val productName = connection.result.state.snapshot?.info?.productName ?: "SignalSlinger"
                    val probeResult = SignalSlingerPortProbe(
                        portInfo = resolvePortInfoFor(candidatePath),
                        state = PortProbeState.DETECTED,
                        summary = "$productName detected",
                        evidenceLines = connection.result.linesReceived.take(3),
                        productName = productName,
                        appBaud = connection.result.state.snapshot?.info?.appBaud,
                        lastProbedAtMs = System.currentTimeMillis(),
                    )
                    if (!acceptsProduct(productName)) {
                        connection.transport.disconnect()
                        return PreferredProbeAttempt(
                            probeResult = probeResult.copy(
                                state = PortProbeState.NOT_DETECTED,
                                summary = "Ignored $productName in ${selectedDeviceMode().label} mode",
                            ),
                            loadResult = null,
                            attemptCount = attemptCount,
                            probedPath = candidatePath,
                        )
                    }
                    return PreferredProbeAttempt(
                        probeResult = probeResult,
                        loadResult = connection.copy(
                            loadLogTitle = "Auto Detect Load",
                            loadLogLeadEntries = listOf(
                                DesktopLogEntry(
                                    "Tried remembered port $candidatePath first; loading settings from $candidatePath.",
                                    DesktopLogCategory.APP,
                                ),
                                DesktopLogEntry(
                                    "Loaded ${connection.result.commandsSent.size} command(s) and received ${connection.result.linesReceived.size} line(s).",
                                    DesktopLogCategory.APP,
                                ),
                            ),
                        ),
                        attemptCount = attemptCount,
                        probedPath = candidatePath,
                    )
                } catch (exception: Exception) {
                    val failure = SignalSlingerPortProbe(
                        portInfo = resolvePortInfoFor(candidatePath),
                        state = PortProbeState.ERROR,
                        summary = exception.message ?: "Probe failed",
                        lastProbedAtMs = System.currentTimeMillis(),
                    )
                    lastResult = failure
                    if (!isTransientAutoDetectProbeFailure(failure)) {
                        return PreferredProbeAttempt(
                            probeResult = failure,
                            loadResult = null,
                            attemptCount = attemptCount,
                            probedPath = candidatePath,
                        )
                    }
                    shouldRetryAfterCandidates = true
                }
            }

            if (!shouldRetryAfterCandidates || attemptIndex == 3) {
                return PreferredProbeAttempt(
                    probeResult = lastResult,
                    loadResult = null,
                    attemptCount = attemptCount,
                    probedPath = preferredPath,
                )
            }

            Thread.sleep(600L)
            availablePorts = SignalSlingerPortDiscovery.listAvailablePorts().map { it.portInfo }
            preferredPath = preferredAutoDetectProbePath(
                availablePorts = availablePorts,
                selectedPortPath = selectedPortPath,
                lastWorkingPortPath = lastWorkingPortPath,
            )
        }

        return PreferredProbeAttempt(
            probeResult = lastResult,
            loadResult = null,
            attemptCount = attemptCount,
            probedPath = preferredPath,
        )
    }

    private fun installAutoDetectButtonLongPressHandler() {
        autoDetectButton.addMouseListener(
            object : MouseAdapter() {
                override fun mousePressed(event: MouseEvent) {
                    if (event.button != MouseEvent.BUTTON1 || !autoDetectButton.isEnabled) {
                        return
                    }
                    autoDetectButtonLongPressTimer?.stop()
                    autoDetectButtonLongPressTimer = Timer(AUTO_DETECT_BUTTON_LONG_PRESS_MS) {
                        autoDetectButtonLongPressTimer = null
                        if (
                            autoDetectButton.model.isPressed &&
                            autoDetectButton.model.isArmed &&
                            !backgroundWorkInProgress
                        ) {
                            suppressNextAutoDetectAction = true
                            reloadCurrentPortAsDetected()
                        }
                    }.apply {
                        isRepeats = false
                        start()
                    }
                }

                override fun mouseReleased(event: MouseEvent) {
                    autoDetectButtonLongPressTimer?.stop()
                    autoDetectButtonLongPressTimer = null
                }

                override fun mouseExited(event: MouseEvent) {
                    autoDetectButtonLongPressTimer?.stop()
                    autoDetectButtonLongPressTimer = null
                }
            },
        )
    }

    private fun installSettingsShortcutLongPressHandlers() {
        installSettingLongPressShortcut(
            targets = listOf(currentTimeField, currentTimeRowLabel),
            animatedTargets = timeSetToggleAnimatedTargets(),
        ) { toggleTimeSetMode() }
        installTimeSetSpinnerLongPressShortcut()
        installSettingLongPressShortcut(
            targets = listOf(systemTimeField, systemTimeRowLabel),
            animatedTargets = timeSetToggleAnimatedTargets(),
        ) { toggleTimeSetMode() }
        installSettingLongPressShortcut(
            targets = listOf(manualTimeRowLabel, manualTimeRowPanel, setTimeButton),
            animatedTargets = timeSetToggleAnimatedTargets(),
        ) { toggleTimeSetMode() }
        installSettingLongPressShortcut(
            targets = listOf(currentFrequencyField, currentFrequencyRowLabel),
            animatedTargets = frequencyToggleAnimatedTargets(),
        ) { toggleFrequencyDisplayUnit() }
        installFrequencySpinnerLongPressShortcut(frequency1Field, frequency1Label)
        installFrequencySpinnerLongPressShortcut(frequency2Field, frequency2Label)
        installFrequencySpinnerLongPressShortcut(frequency3Field, frequency3Label)
        installFrequencySpinnerLongPressShortcut(frequencyBField, frequencyBLabel)
        installSettingLongPressShortcut(
            targets = listOf(currentTemperatureField, currentTemperatureRowLabel),
            animatedTargets = listOf(currentTemperatureField, currentTemperatureRowLabel),
        ) { toggleTemperatureDisplayUnit() }
    }

    private fun installTimeSetSpinnerLongPressShortcut() {
        installSettingLongPressShortcut(
            targets = listOf(manualTimeSpinner, spinnerEditorTextField(manualTimeSpinner)),
            animatedTargets = timeSetToggleAnimatedTargets(),
        ) { toggleTimeSetMode() }
        manualTimeSpinner.addPropertyChangeListener("editor") {
            installSettingLongPressShortcut(
                targets = listOf(spinnerEditorTextField(manualTimeSpinner)),
                animatedTargets = timeSetToggleAnimatedTargets(),
            ) { toggleTimeSetMode() }
        }
    }

    private fun installFrequencySpinnerLongPressShortcut(spinner: JSpinner, label: JLabel) {
        installSettingLongPressShortcut(
            targets = listOf(spinner, label, spinnerEditorTextField(spinner)),
            animatedTargets = frequencyToggleAnimatedTargets(),
        ) { toggleFrequencyDisplayUnit() }
        spinner.addPropertyChangeListener("editor") {
            installSettingLongPressShortcut(
                targets = listOf(spinnerEditorTextField(spinner)),
                animatedTargets = frequencyToggleAnimatedTargets(),
            ) { toggleFrequencyDisplayUnit() }
        }
    }

    private fun timeSetToggleAnimatedTargets(): List<Component> {
        return buildList {
            add(currentTimeRowLabel)
            add(currentTimeField)
            if (displayPreferences.timeSetMode == TimeSetMode.MANUAL) {
                add(manualTimeRowLabel)
                add(manualTimeSpinner)
                add(spinnerEditorTextField(manualTimeSpinner))
            } else {
                add(systemTimeRowLabel)
                add(systemTimeField)
            }
        }
    }

    private fun frequencyToggleAnimatedTargets(): List<Component> {
        return buildList {
            add(currentFrequencyRowLabel)
            add(currentFrequencyField)
            if (frequency1Label.isVisible && frequency1Field.isVisible) {
                add(frequency1Label)
                add(frequency1Field)
            }
            if (frequency2Label.isVisible && frequency2Field.isVisible) {
                add(frequency2Label)
                add(frequency2Field)
            }
            if (frequency3Label.isVisible && frequency3Field.isVisible) {
                add(frequency3Label)
                add(frequency3Field)
            }
            if (frequencyBLabel.isVisible && frequencyBField.isVisible) {
                add(frequencyBLabel)
                add(frequencyBField)
            }
        }
    }

    private fun installSettingLongPressShortcut(
        targets: List<Component>,
        animatedTargets: List<Component>,
        onLongPress: () -> Unit,
    ) {
        val uniqueTargets = targets.distinct()
        uniqueTargets.forEach { component ->
            val installable = component as? javax.swing.JComponent ?: return@forEach
            if (installable.getClientProperty(SETTING_LONG_PRESS_HANDLER_INSTALLED_KEY) == true) {
                return@forEach
            }
            installable.putClientProperty(SETTING_LONG_PRESS_HANDLER_INSTALLED_KEY, true)
            component.addMouseListener(
                object : MouseAdapter() {
                    private var longPressTimer: Timer? = null

                    override fun mousePressed(event: MouseEvent) {
                        if (event.button != MouseEvent.BUTTON1 || !component.isEnabled) {
                            return
                        }
                        longPressTimer?.stop()
                        longPressTimer = Timer(SETTING_TOGGLE_LONG_PRESS_MS) {
                            longPressTimer = null
                            if (!backgroundWorkInProgress && component.isEnabled) {
                                markLongPressTriggered(component)
                                performAnimatedToggle(animatedTargets.distinct(), onLongPress)
                            }
                        }.apply {
                            isRepeats = false
                            start()
                        }
                    }

                    override fun mouseReleased(event: MouseEvent) {
                        longPressTimer?.stop()
                        longPressTimer = null
                    }

                    override fun mouseExited(event: MouseEvent) {
                        longPressTimer?.stop()
                        longPressTimer = null
                    }
                },
            )
        }
    }

    private fun performAnimatedToggle(targets: List<Component>, onToggle: () -> Unit) {
        animateToggleFeedback(targets)
        Timer(SETTING_TOGGLE_FEEDBACK_MS) {
            onToggle()
        }.apply {
            isRepeats = false
            start()
        }
    }

    private fun animateToggleFeedback(targets: List<Component>) {
        targets.distinct().forEach { component ->
            when (component) {
                is JLabel -> {
                    val originalForeground = component.foreground
                    val originalFont = component.font
                    component.foreground = cloneAccentColor
                    component.font = originalFont.deriveFont(java.awt.Font.BOLD)
                    Timer(SETTING_TOGGLE_ANIMATION_MS) {
                        component.foreground = originalForeground
                        component.font = originalFont
                    }.apply {
                        isRepeats = false
                        start()
                    }
                }
                is javax.swing.JComponent -> {
                    val originalOpaque = component.isOpaque
                    val originalBackground = component.background
                    val originalBorder = component.border
                    component.isOpaque = true
                    component.background = Color(0xE0, 0xEC, 0xFF)
                    component.border = BorderFactory.createLineBorder(cloneAccentColor, 2, true)
                    component.repaint()
                    Timer(SETTING_TOGGLE_ANIMATION_MS) {
                        component.isOpaque = originalOpaque
                        component.background = originalBackground
                        component.border = originalBorder
                        component.repaint()
                    }.apply {
                        isRepeats = false
                        start()
                    }
                }
            }
        }
    }

    private fun markLongPressTriggered(component: Component) {
        (component as? javax.swing.JComponent)?.putClientProperty(SETTING_LONG_PRESS_TRIGGERED_KEY, true)
    }

    private fun consumeLongPressClick(component: Component): Boolean {
        val installable = component as? javax.swing.JComponent ?: return false
        val triggered = installable.getClientProperty(SETTING_LONG_PRESS_TRIGGERED_KEY) == true
        if (triggered) {
            installable.putClientProperty(SETTING_LONG_PRESS_TRIGGERED_KEY, false)
        }
        return triggered
    }

    private fun reloadCurrentPortAsDetected() {
        val selectedPath = preferredReloadPortPath()
        if (selectedPath == null) {
            JOptionPane.showMessageDialog(this, "Select or connect a serial port first.")
            return
        }

        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Reloading $selectedPath as the active device...",
        )
        runInBackground(
            status = "Reloading $selectedPath...",
            verifyConnectedIdentity = false,
        ) {
            val reloadedConnection = loadPort(selectedPath)
            val loadResult = reloadedConnection.copy(
                loadLogTitle = "Auto Detect Reload",
                loadLogLeadEntries = listOf(
                    DesktopLogEntry(
                        "Reloading $selectedPath as the active device without scanning other ports.",
                        DesktopLogCategory.APP,
                    ),
                    DesktopLogEntry(
                        "Loaded ${reloadedConnection.result.commandsSent.size} command(s) and received ${reloadedConnection.result.linesReceived.size} line(s).",
                        DesktopLogCategory.APP,
                    ),
                ),
            )
            SwingUtilities.invokeLater {
                autoDetectNoDeviceFound = false
                selectPort(selectedPath)
                applyLoadedConnection(loadResult)
                setStatus("Reloaded settings from $selectedPath.")
            }
        }
    }

    private fun preferredReloadPortPath(): String? {
        val selectedPath = selectedProbe()?.portInfo?.systemPortPath
        val selectedProbeState = selectedPath?.let { knownProbeResults[it]?.state }
        if (selectedPath != null && selectedProbeState == PortProbeState.DETECTED) {
            return preferredDetectedPortPath(selectedPath)
        }

        val connectedPath = currentConnectedPortPath
        if (connectedPath != null) {
            return preferredDetectedPortPath(connectedPath) ?: connectedPath
        }

        return firstKnownDetectedPortPath()
            ?: selectedPath
    }

    private fun firstKnownDetectedPortPath(): String? {
        val availablePorts = DesktopSmartPollingPolicy.canonicalizePorts(
            SignalSlingerPortDiscovery.listAvailablePorts().map { it.portInfo },
        )
        val detectedPath = availablePorts.firstOrNull { portInfo ->
            knownProbeResults[portInfo.systemPortPath]?.state == PortProbeState.DETECTED
        }?.systemPortPath
        return preferredDetectedPortPath(detectedPath)
    }

    private fun preferredDetectedPortPath(path: String?): String? {
        val availablePorts = DesktopSmartPollingPolicy.canonicalizePorts(
            SignalSlingerPortDiscovery.listAvailablePorts().map { it.portInfo },
        )
        return DesktopSmartPollingPolicy.preferredPortPath(availablePorts, path)
    }

    private fun connectAndLoadSelectedPort() {
        val probe = selectedProbe()
        if (probe == null) {
            JOptionPane.showMessageDialog(this, "Select a serial port first.")
            return
        }

        runInBackground(
            status = "Loading settings from ${probe.portInfo.systemPortPath}...",
            verifyConnectedIdentity = false,
        ) {
            val loadResult = loadPortWithAliasFallback(probe.portInfo.systemPortPath)
            if (!acceptsProduct(loadResult.result.state.snapshot?.info?.productName)) {
                loadResult.transport.disconnect()
                SwingUtilities.invokeLater {
                    setStatus("Ignored ${productLabel(loadResult.result.state.snapshot)} because ${selectedDeviceMode().label} mode is selected.")
                    showConnectionIndicator(ConnectionIndicatorState.DISCONNECTED, "Not Connected")
                }
                return@runInBackground
            }
            SwingUtilities.invokeLater {
                applyLoadedConnection(loadResult)
                setStatus("Loaded settings from ${loadResult.portPath}.")
            }
        }
    }

    private fun cloneTimedEventSettings(
        selectedSnapshot: DeviceSnapshot,
        skipClockWarning: Boolean = false,
        approvedRestore: CloneSourceRestore? = null,
    ) {
        if (!cloneSessionTemplateLocked) {
            JOptionPane.showMessageDialog(this, "Load Clone Settings from a source device before cloning.")
            return
        }
        val transport = currentTransport
        val state = currentState
        val snapshot = loadedSnapshot
        val templateSettings = cloneTemplateSettings
        val templateSourceDeviceUniqueId = cloneTemplateSourceDeviceUniqueId
        val templateProduct = cloneTemplateSourceProductName
        if (transport == null || state == null || snapshot == null || templateSettings == null) {
            JOptionPane.showMessageDialog(this, "Connect and load a supported device first.")
            return
        }
        if (connectedDeviceIdentityReloadInProgress || state.connectionState != ConnectionState.CONNECTED ||
            snapshot.info.deviceIdentityObservation() != selectedSnapshot.info.deviceIdentityObservation()
        ) {
            setStatus("The attached device changed. Review its settings, then select Clone again.")
            return
        }
        // Ask before any clock adjustment. Only the same click can carry approval
        // through the optional Arducon sync and subsequent target read.
        val restore = approvedRestore ?: CloneSourceRestore.forTarget(
            templateSourceDeviceUniqueId, templateSettings, selectedSnapshot.info,
        )?.also {
            if (!confirmTargetPower(it.message, CloneSourceRestore.action, title = CloneSourceRestore.title)) {
                automaticDeviceTimeSyncFailureSuppressed = true
                setStatus("Clone cancelled before writing.")
                return
            }
        }
        val isArducon = snapshot.info.productName.equals("Arducon", ignoreCase = true)
        val deviceClock = CloneClock(deviceTimeOffset ?: Duration.ZERO)
        if (isArducon && deviceClock.eventInProgress(templateSettings)) {
            JOptionPane.showMessageDialog(
                this,
                "Clone cancelled because the source event would already be in progress.\n\n" +
                    "Change the Start Time to a future time before cloning.",
                "Clone Cancelled",
                JOptionPane.WARNING_MESSAGE,
            )
            setStatus("Clone cancelled because the source event would already be in progress.")
            return
        }
        val clock = if (!skipClockWarning) {
            when (
                maybeShowCloneClockReminder(
                    message = "Device time is not synchronized with system time.\n\n" +
                        "Use system time to synchronize the target clock.",
                    title = "Clone Reminder",
                    continueActionLabel = "Continue Clone",
                    syncActionLabel = if (isArducon) "Sync then Clone" else "Clone and Sync Clock",
                )
            ) {
                ClockWarningChoice.CONTINUE -> deviceClock
                ClockWarningChoice.SYNC_THEN_CONTINUE -> {
                    // The clock dialog can dispatch USB monitoring events before the choice returns.
                    if (loadedSnapshot?.info?.deviceIdentityObservation() != selectedSnapshot.info.deviceIdentityObservation()) {
                        setStatus("The attached device changed. Review its settings, then select Clone again.")
                        return
                    }
                    if (isArducon) {
                        syncDeviceTimeToSystem {
                            if (it) {
                                Timer(1) { cloneTimedEventSettings(selectedSnapshot, skipClockWarning = true, approvedRestore = restore) }.apply {
                                    isRepeats = false
                                    start()
                                }
                            }
                        }
                        return
                    }
                    // The firmware clone writes the clock after the target power check and GO 0.
                    CloneClock()
                }
                ClockWarningChoice.CANCEL -> {
                    setStatus("Clone cancelled so device time can be synchronized first.")
                    return
                }
            }
        } else {
            deviceClock
        }
        updateCloneTemplateLabel(
            cloneTemplateCloningInProgressMessage(),
            Color(0x9A, 0x67, 0x11),
        )
        setCloneSessionTemplateLocked(true)

        runInBackground(
            status = "Cloning Timed Event Settings...",
            // SignalSlinger is verified again after the target settings read, at the write boundary.
            verifyConnectedIdentity = false,
        ) {
            clock.requireAvailableSchedule(templateSettings)
            val targetRefresh = DeviceSessionController.refreshFromDevice(
                if (isArducon) state else DeviceSessionWorkflow.connected(),
                transport,
                startEditing = true,
                progress = { completed, total ->
                    setBusyProgressRange(0, 20, completed, total, commandProgressLabel(completed, total))
                },
                suspendArduconTransmissions = isArducon,
                resumeArduconTransmissions = false,
                setDefaultEventIfMissing = false,
            )
            val targetSnapshot = requireNotNull(targetRefresh.state.snapshot)
            requireLoadResponses(requireNotNull(currentConnectedPortPath), targetRefresh)
            CloneSourceRestore.requireCompatibleTarget(
                templateProduct, templateSourceDeviceUniqueId, templateSettings, targetSnapshot.info, restore,
            )
            val editable = DesktopCloneSupport.buildEditableSettings(targetSnapshot.settings, templateSettings, targetSnapshot.capabilities)
            val validated = editable.toValidatedDeviceSettings()
            val writePlan = WritePlanner.create(targetSnapshot.settings, validated)

            if (isArducon && targetSnapshot.info.productName.equals("Arducon", ignoreCase = true)) {
                setBusyProgress(20, 100, "Writing Arducon clone settings")
                val submitResult = DeviceSessionController.submitEdits(
                    targetRefresh.state,
                    editable,
                    transport,
                    manageArduconTransmissions = false,
                    progress = { completed, total ->
                        setBusyProgressRange(20, 62, completed, total, commandProgressLabel(completed, total))
                    },
                )
                setBusyProgress(70, 100, "Refreshing cloned settings")
                val refreshed = DeviceSessionController.refreshFromDevice(
                    submitResult.state,
                    transport,
                    startEditing = true,
                    progress = { completed, total ->
                        setBusyProgressRange(70, 92, completed, total, commandProgressLabel(completed, total))
                    },
                )
                requireLoadResponses(currentConnectedPortPath.orEmpty(), refreshed)
                setBusyProgress(94, 100, "Checking device time")
                val clockSample = postLoadClockSample(transport, refreshed.state.snapshot)
                val refreshedWithClock = mergeLoadResults(refreshed, clockSample?.first)
                val syncResult =
                    if (clockSample?.second?.phaseErrorMillis?.let(::hasClockPhaseWarning) == true) {
                        performAlignedTimeSync(
                            transport = transport,
                            state = refreshedWithClock.state,
                            snapshot = requireNotNull(refreshedWithClock.state.snapshot),
                        )
                    } else {
                        null
                    }
                // The most recent clock write determines the readback, even if an earlier attempt measured better.
                val lastSyncAttempt = syncResult?.attempts?.lastOrNull()
                val finalRefresh =
                    lastSyncAttempt?.let { attempt ->
                        mergeLoadResults(
                            refreshedWithClock,
                            DeviceLoadResult(
                                state = attempt.state,
                                commandsSent = emptyList(),
                                linesReceived = emptyList(),
                                traceEntries = buildSyncTraceEntries(requireNotNull(syncResult)),
                            ),
                        )
                    } ?: refreshedWithClock
                val resume = DeviceSessionController.resumeArduconClockControlledEvent(finalRefresh.state, transport)
                val finalRefreshWithResume = mergeLoadResults(
                    finalRefresh,
                    DeviceLoadResult(
                        state = resume.state,
                        commandsSent = resume.commandsSent,
                        linesReceived = resume.linesReceived,
                        traceEntries = resume.traceEntries,
                    ),
                )
                val clockReadback = CloneClockReadback.from(
                    timeWasWritten = false,
                    lines = lastSyncAttempt?.let { it.submitResult.readbackLinesReceived + it.verificationSamples.flatMap { sample -> sample.responseLines } }
                        ?: refreshedWithClock.linesReceived,
                    phaseErrorMillis = if (lastSyncAttempt == null) clockSample?.second?.phaseErrorMillis else lastSyncAttempt.phaseErrorMillis,
                    fineAdjustmentAttempts = syncResult?.attempts?.size ?: 0,
                )
                setBusyProgress(100, 100, "Done")

                currentState = finalRefreshWithResume.state
                loadedSnapshot = finalRefreshWithResume.state.snapshot

                SwingUtilities.invokeLater {
                    if (lastSyncAttempt != null) {
                        deviceTimeOffset = clockReadback.phaseErrorMillis?.let { Duration.ofMillis(-it) }
                        lastDeviceTimeCheckAtMs = System.currentTimeMillis()
                    } else {
                        clockSample?.second?.let(::applyClockDisplayAnchor)
                    }
                    applySnapshotToForm(
                        finalRefreshWithResume.state.snapshot,
                        recalculateClockOffset = clockSample == null && syncResult == null,
                    )
                    appendWriteLog(
                        title = "Clone",
                        writePlan = writePlan,
                        result = submitResult,
                        leadEntries = listOf(
                            DesktopLogEntry(
                                message = "Using Arducon serial command clone writes.",
                                category = DesktopLogCategory.APP,
                                timestampMs = submitResult.submitTraceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
                            ),
                        ) + clockReadback.summaryLines.map { DesktopLogEntry(it, DesktopLogCategory.APP) },
                        preRefreshResult = targetRefresh,
                        refreshResult = finalRefreshWithResume,
                        comparedFieldKeys = DesktopCloneSupport.comparedFieldKeys(targetSnapshot.capabilities, templateSettings),
                    )
                    updateClockPhaseWarning(clockReadback.phaseErrorMillis)
                    updateCloneTemplateLabel(
                        cloneTemplateAttachedDeviceStateMessage(),
                        Color(0x9A, 0x67, 0x11),
                    )
                    showConnectionIndicator(
                        ConnectionIndicatorState.CONNECTED,
                        if (!clockReadback.alignmentVerified) {
                            clockReadback.cloneStatus
                        } else if (writePlan.changes.isEmpty()) {
                            "Clone succeeded. Timed Event Settings already matched ${currentConnectedPortPath.orEmpty()}."
                        } else {
                            "Clone succeeded on ${currentConnectedPortPath.orEmpty()}."
                        },
                    )
                    setStatus(clockReadback.cloneStatus)
                }
                return@runInBackground
            }

            val targetPort = requireNotNull(currentConnectedPortPath)
            val confirmed = DeviceSessionController.confirmCloneTarget(
                transport, selectedSnapshot, targetSnapshot, targetPort, templateSettings,
                eventInProgress = clock.eventInProgress(templateSettings),
            ) { message ->
                confirmTargetPower(message, "Continue Clone", "Cloning Timed Event Settings...")
            }
            if (!confirmed) {
                SwingUtilities.invokeLater {
                    automaticDeviceTimeSyncFailureSuppressed = true
                    updateCloneTemplateLabel(cloneTemplateAttachedDeviceStateMessage(), Color(0x9A, 0x67, 0x11))
                    setStatus("Clone cancelled before writing.")
                }
                return@runInBackground
            }
            check(currentTransport === transport && currentConnectedPortPath == targetPort) {
                "The connection changed. Review the attached device settings and select Clone again."
            }
            // The last scheduled day may have ended while the power dialog was open.
            clock.requireAvailableSchedule(templateSettings)
            setBusyProgress(20, 100, "Starting firmware clone")
            val firmwareCloneResult = FirmwareCloneSession.cloneFromTemplate(
                transport = transport,
                templateSettings = validated,
                currentTimeCompact = clock::nextWriteTime,
                includeDaysToRun = targetSnapshot.capabilities.supportsDaysToRun,
                includeFrequencyProfiles = targetSnapshot.capabilities.supportsFrequencyProfiles,
                afterPreCloneStop = { FirmwareCloneSession.waitForPreCloneStop(transport) },
                afterStartAttempt = FirmwareCloneSession::settle,
                afterCommandAcknowledged = { FirmwareCloneSession.settle() },
            )
            if (firmwareCloneResult.succeeded) {
                setBusyProgress(70, 100, "Refreshing cloned settings")
                val refreshed = DeviceSessionController.refreshFromDevice(
                    DeviceSessionWorkflow.connected(),
                    transport,
                    startEditing = true,
                    setDefaultEventIfMissing = false,
                    progress = { completed, total ->
                        setBusyProgressRange(70, 92, completed, total, commandProgressLabel(completed, total))
                    },
                )
                requireLoadResponses(currentConnectedPortPath.orEmpty(), refreshed)
                setBusyProgress(94, 100, "Checking device time")
                val clockSample = postLoadClockSample(transport, refreshed.state.snapshot)
                val refreshedWithClock = mergeLoadResults(refreshed, clockSample?.first)
                val verifiedReadback = requireNotNull(refreshedWithClock.state.snapshot)
                val portPath = requireNotNull(currentConnectedPortPath)
                // A replacement after MAS ACK must not supply readback for the original target.
                val adjustClock = clockSample?.second?.phaseErrorMillis?.let(::hasClockPhaseWarning) == true
                DeviceSessionController.verifyCloneTarget(transport, selectedSnapshot, verifiedReadback, portPath, beforeWrite = adjustClock)
                val syncResult =
                    if (adjustClock) {
                        performAlignedTimeSync(
                            transport = transport,
                            state = refreshedWithClock.state,
                            snapshot = verifiedReadback,
                        )
                    } else {
                        null
                    }
                val lastSyncAttempt = syncResult?.attempts?.lastOrNull()
                val finalRefresh =
                    lastSyncAttempt?.let { attempt ->
                        mergeLoadResults(
                            refreshedWithClock,
                            DeviceLoadResult(
                                state = attempt.state,
                                commandsSent = emptyList(),
                                linesReceived = emptyList(),
                                traceEntries = buildSyncTraceEntries(requireNotNull(syncResult)),
                            ),
                        )
                    } ?: refreshedWithClock
                val clockReadback = CloneClockReadback.from(
                    timeWasWritten = true,
                    lines = lastSyncAttempt?.let { it.submitResult.readbackLinesReceived + it.verificationSamples.flatMap { sample -> sample.responseLines } }
                        ?: refreshedWithClock.linesReceived,
                    phaseErrorMillis = if (lastSyncAttempt == null) clockSample?.second?.phaseErrorMillis else lastSyncAttempt.phaseErrorMillis,
                    fineAdjustmentAttempts = syncResult?.attempts?.size ?: 0,
                )
                setBusyProgress(100, 100, "Done")

                currentState = finalRefresh.state
                loadedSnapshot = finalRefresh.state.snapshot

                SwingUtilities.invokeLater {
                    if (lastSyncAttempt != null) {
                        deviceTimeOffset = clockReadback.phaseErrorMillis?.let { Duration.ofMillis(-it) }
                        lastDeviceTimeCheckAtMs = System.currentTimeMillis()
                    } else {
                        clockSample?.second?.let(::applyClockDisplayAnchor)
                    }
                    applySnapshotToForm(
                        finalRefresh.state.snapshot,
                        recalculateClockOffset = clockSample == null && syncResult == null,
                    )
                    appendFirmwareCloneLog(
                        title = "Clone",
                        writePlan = writePlan,
                        targetRefreshResult = targetRefresh,
                        firmwareTraceEntries = firmwareCloneResult.traceEntries,
                        refreshResult = refreshedWithClock,
                        comparedFieldKeys = DesktopCloneSupport.comparedFieldKeys(targetSnapshot.capabilities, templateSettings),
                        checksum = firmwareCloneResult.plan?.checksum,
                        clockReadback = clockReadback,
                        syncResult = syncResult,
                    )
                    updateClockPhaseWarning(clockReadback.phaseErrorMillis)
                    updateCloneTemplateLabel(
                        cloneTemplateAttachedDeviceStateMessage(),
                        Color(0x9A, 0x67, 0x11),
                    )
                    showConnectionIndicator(
                        ConnectionIndicatorState.CONNECTED,
                        if (!clockReadback.alignmentVerified) {
                            clockReadback.cloneStatus
                        } else if (writePlan.changes.isEmpty()) {
                            "Clone succeeded. Timed Event Settings already matched ${currentConnectedPortPath.orEmpty()}."
                        } else {
                            "Clone succeeded on ${currentConnectedPortPath.orEmpty()}."
                        },
                    )
                    setStatus(clockReadback.cloneStatus)
                }
                return@runInBackground
            }

            error(firmwareCloneResult.failureMessage ?: "Firmware clone failed.")
        }
    }

    private fun confirmTargetPower(
        message: String,
        action: String,
        resumeStatus: String? = null,
        title: String = TargetPowerConfirmation.title,
    ): Boolean {
        if (!SwingUtilities.isEventDispatchThread()) {
            val confirmed = AtomicBoolean(false)
            SwingUtilities.invokeAndWait { confirmed.set(confirmTargetPower(message, action, resumeStatus, title)) }
            return confirmed.get()
        }
        // Swing can dispatch automatic sync timers during a modal prompt.
        appMessageDialogDepth++
        try {
            if (resumeStatus != null) hideBusyDialog()
            // Keep the full power instructions accessible even with larger system
            // fonts or a multi-line schedule summary.
            val rows = wrappedDialogRows(message, maximum = 18)
            val warning = wrappedDialogTextArea(message, rows = rows + 2, columns = 54, monospaced = false)
            warning.isOpaque = false
            val choice = JOptionPane.showOptionDialog(
                this,
                JScrollPane(warning).apply {
                    border = BorderFactory.createEmptyBorder()
                    isOpaque = false
                    viewport.isOpaque = false
                },
                title,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf(action, "Cancel"),
                "Cancel",
            )
            if (choice != JOptionPane.YES_OPTION) return false
            if (resumeStatus != null) scheduleBusyDialog(resumeStatus)
            return true
        } finally {
            appMessageDialogDepth--
        }
    }

    private fun confirmClockPower(snapshot: DeviceSnapshot, transport: DesktopSerialTransport): Boolean {
        if (!TargetPowerConfirmation.confirmClockWrite(snapshot) { confirmTargetPower(it, "Set Clock") }) {
            automaticDeviceTimeSyncFailureSuppressed = true
            setStatus("Clock update cancelled before writing.")
            return false
        }
        if (transport !== currentTransport || loadedSnapshot?.info?.deviceIdentityObservation() != snapshot.info.deviceIdentityObservation()) {
            setStatus("The attached device changed. Review its settings before setting the clock.")
            return false
        }
        return true
    }

    private fun showSavedCloneSettings() {
        // Block automatic clock sync while either modal owns the Swing event loop.
        appMessageDialogDepth++
        val record = try {
            reviewOrEditSavedClone()
        } finally {
            appMessageDialogDepth--
        } ?: return
        if (backgroundWorkInProgress) return
        record.unavailableReason(selectedDeviceMode().productName)?.let {
            setStatus(it)
            return
        }
        // Keep the connected device's form, time offset and identity completely separate.
        cloneTemplateSettings = record.settings
        cloneTemplateSourceDeviceUniqueId = record.sourceUid
        cloneTemplateSourceProductName = record.sourceProduct
        cloneTemplateDaysRemaining = null
        setCloneSessionTemplateLocked(true)
        updateCloneTemplateLabel(cloneTemplateAttachedDeviceStateMessage(), Color(0x0B, 0x3D, 0x91))
        setStatus("Using saved clone settings from ${record.sourceLabel}.")
    }

    private fun reviewOrEditSavedClone(): SavedCloneSettings? {
        val store = PreferencesDesktopDisplayPreferencesStore
        while (true) {
            val encoded = runCatching { store.readSavedClone() }.getOrElse {
                JOptionPane.showMessageDialog(this, SavedCloneSettings.unreadableMessage)
                return null
            }
            val review = SavedCloneSettings.review(
                encoded, selectedDeviceMode().productName, formatFrequency = ::formatFrequencyForDisplay,
            )
            val actions = buildList {
                if (review.usable != null) add(SavedCloneSettings.useLabel)
                if (review.editable != null) add(SavedCloneEditor.title)
                add("Close")
            }
            val choice = JOptionPane.showOptionDialog(
                this, review.message, SavedCloneSettings.title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, actions.toTypedArray(), "Close",
            )
            when (actions.getOrNull(choice)) {
                SavedCloneSettings.useLabel -> return review.usable
                SavedCloneEditor.title -> {
                    val editor = SavedCloneEditor(
                        requireNotNull(review.editable), displayPreferences.frequencyDisplayUnit == FrequencyDisplayUnit.KHZ,
                    )
                    val saved = DesktopCloneEditor(editor).show(this) { updated ->
                        check(store.readSavedClone() == encoded) { SavedCloneEditor.changed }
                        runCatching { store.saveClone(updated) }.getOrElse { error(SavedCloneEditor.failed) }
                    }
                    if (!saved) return null
                    // Do not leave Clone pointing at the pre-edit race. Show the new
                    // record and let the operator explicitly select Use for Cloning.
                    setCloneSessionTemplateLocked(false)
                    updateCloneTemplateLabel("Saved clone updated. Select Use for Cloning in Saved Clone.")
                    setStatus("Saved clone settings updated locally.")
                }
                else -> return null
            }
        }
    }

    private fun reloadCloneTemplateFromAttachedDevice(replacementConfirmed: Boolean = false) {
        val portPath = currentConnectedPortPath
        if (portPath == null || currentState?.connectionState != ConnectionState.CONNECTED) {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val presentation = cloneWorkflowPresentation()
        if (!replacementConfirmed && presentation.loadMode == CloneTemplateLoadMode.REPLACE) {
            val choice = JOptionPane.showConfirmDialog(
                this,
                presentation.replacementConfirmationMessage,
                "Replace Clone Settings",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
            )
            if (choice != JOptionPane.YES_OPTION) {
                setStatus("Clone settings replacement cancelled.")
                return
            }
        }
        when (
            maybeShowCloneClockReminder(
                message = "Device time is not synchronized with system time.\n\n" +
                    "Syncing before loading clone settings is typical protocol and strongly recommended.",
                title = "Clone Template Reminder",
                continueActionLabel = "Continue Load",
                syncActionLabel = "Sync then Load",
            )
        ) {
            ClockWarningChoice.CONTINUE -> Unit
            ClockWarningChoice.SYNC_THEN_CONTINUE -> {
                syncDeviceTimeToSystem {
                    if (it) {
                        Timer(1) { reloadCloneTemplateFromAttachedDevice(replacementConfirmed = true) }.apply {
                            isRepeats = false
                            start()
                        }
                    }
                }
                return
            }
            ClockWarningChoice.CANCEL -> {
                setStatus("Loading clone settings cancelled so device time can be synchronized first.")
                return
            }
        }

        runInBackground(
            status = "Loading clone settings from attached device...",
            verifyConnectedIdentity = false,
        ) {
            val refreshedConnection = loadPort(portPath).copy(
                loadLogTitle = "Load Clone Settings",
                loadLogLeadEntries = listOf(
                    DesktopLogEntry(
                        "Loading clone settings from the attached device.",
                        DesktopLogCategory.APP,
                    ),
                ),
            )

            SwingUtilities.invokeLater {
                applyLoadedConnection(refreshedConnection)
                val sourceSnapshot = refreshedConnection.result.state.snapshot
                val sourceEligible =
                    sourceSnapshot?.let { snapshot ->
                        CloneTemplateEligibility.hasCompleteTimedEventSettings(
                            settings = snapshot.settings,
                            daysRemaining = snapshot.status.daysRemaining,
                            productName = snapshot.info.productName,
                        )
                    } == true
                if (!sourceEligible) {
                    val message =
                        "Clone settings were not loaded because the attached device has incomplete timed-event settings."
                    updateCloneWorkflowControls()
                    setStatus(message)
                    JOptionPane.showMessageDialog(this, message, "Clone Settings Not Loaded", JOptionPane.WARNING_MESSAGE)
                    return@invokeLater
                }
                val loadedSourceSnapshot = requireNotNull(sourceSnapshot)
                replaceCloneTemplateFrom(loadedSourceSnapshot)
                setCloneSessionTemplateLocked(true)
                val sourceLabel = CloneWorkflowPresentationSupport.deviceLabel(
                    settings = loadedSourceSnapshot.settings,
                    deviceUniqueId = loadedSourceSnapshot.info.deviceUniqueId,
                    fallback = "the attached device",
                )
                updateCloneTemplateLabel(
                    "Clone settings loaded from $sourceLabel.",
                    Color(0x0B, 0x3D, 0x91),
                )
                // A failed reload or an automatic probe must preserve any offline edits.
                runCatching {
                    PreferencesDesktopDisplayPreferencesStore.saveClone(SavedCloneSettings.encode(loadedSourceSnapshot))
                }.onSuccess {
                    setStatus("Clone settings loaded and saved from $sourceLabel.")
                }.onFailure {
                    setStatus(SavedCloneSettings.saveFailedMessage)
                    JOptionPane.showMessageDialog(this, SavedCloneSettings.saveFailedMessage, SavedCloneSettings.title, JOptionPane.WARNING_MESSAGE)
                }
            }
        }
    }

    private fun applyImmediateEdit(
        description: String,
        updatesTimedEventTemplate: Boolean,
        forceWriteKeys: Set<SettingKey> = emptySet(),
        showBusyDialog: Boolean = true,
        sourceSnapshot: DeviceSnapshot? = loadedSnapshot,
        buildEditable: (DeviceSettings) -> EditableDeviceSettings,
    ) {
        if (updatingForm || backgroundWorkInProgress) {
            return
        }

        val transport = currentTransport ?: return
        val state = currentState ?: return
        val snapshot = sourceSnapshot ?: return
        val baseSettings = snapshot.settings
        val submitState = state.copy(snapshot = snapshot)

        val editable = try {
            buildEditable(baseSettings)
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Invalid input.")
            applySnapshotToForm(snapshot)
            return
        }

        val validatedSettings = try {
            editable.toValidatedDeviceSettings()
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Invalid input.")
            applySnapshotToForm(snapshot)
            return
        }

        val writePlan = WritePlanner.create(baseSettings, validatedSettings, forceWriteKeys = forceWriteKeys)
        if (writePlan.changes.isEmpty()) {
            return
        }
        if (updatesTimedEventTemplate) {
            setCloneSessionTemplateLocked(false)
        }

        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Applying $description on ${currentConnectedPortPath.orEmpty()} and waiting for confirmation...",
        )
        runInBackground(
            "Applying $description...",
            showBusyDialog = showBusyDialog,
            operationSnapshot = snapshot,
            operationTransport = transport,
            eventChange = writePlan.changes.any {
                it.fieldKey in setOf(SettingKey.EVENT_TYPE, SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN)
            },
        ) {
            val result = if (PastStartSchedule.requiresFirmwareWrite(snapshot, validatedSettings, displayedDeviceTimeCompact())) {
                val port = requireNotNull(currentConnectedPortPath)
                val submitted = PastStartSchedule.submit(
                    transport, snapshot, port, validatedSettings,
                    confirm = { message ->
                        val approved = confirmTargetPower(message, "Apply Schedule", "Applying $description...", PastStartSchedule.title)
                        check(currentTransport === transport && currentConnectedPortPath == port) {
                            "The connection changed. Review the schedule before trying again."
                        }
                        approved
                    },
                )
                if (submitted == null) {
                    SwingUtilities.invokeLater {
                        automaticDeviceTimeSyncFailureSuppressed = true
                        clearRelativeScheduleDisplayOverrides()
                        applySnapshotToForm(snapshot, recalculateClockOffset = false)
                        showConnectionIndicator(ConnectionIndicatorState.CONNECTED, "Schedule unchanged.")
                        setStatus("Schedule change cancelled.")
                    }
                    return@runInBackground
                }
                submitted
            } else {
                DeviceSessionController.submitEdits(
                    submitState,
                    editable,
                    transport,
                    forceWriteKeys = forceWriteKeys,
                    progress = { completed, total ->
                        setBusyProgressRange(0, 75, completed, total, commandProgressLabel(completed, total))
                    },
                )
            }
            val verificationFailures = result.verifications.filter { !it.verified }
            val changeSucceeded = verificationFailures.isEmpty()
            val scheduleEdit = writePlan.changes.any {
                it.fieldKey in setOf(SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN)
            }
            // Schedule writes already include shared readback verification. Keep that observed snapshot.
            val refreshed = if (updatesTimedEventTemplate && changeSucceeded && !scheduleEdit) {
                DeviceSessionController.refreshFromDevice(
                    result.state,
                    transport,
                    startEditing = true,
                    progress = { completed, total ->
                        setBusyProgressRange(75, 95, completed, total, commandProgressLabel(completed, total))
                    },
                )
            } else {
                null
            }
            if (refreshed == null) {
                setBusyProgress(100, 100, "Done")
            } else {
                setBusyProgress(97, 100, "Checking device time")
            }
            val refreshClockSample = refreshed?.let { postLoadClockSample(transport, it.state.snapshot) }
            if (refreshClockSample != null) {
                setBusyProgress(100, 100, "Done")
            }
            val refreshedWithClock = refreshed?.let { mergeLoadResults(it, refreshClockSample?.first) }
            val finalState = refreshedWithClock?.state ?: result.state
            val finalSnapshot = if (changeSucceeded && !scheduleEdit) {
                mergeSnapshotWithVerifiedWrite(
                    snapshot = finalState.snapshot,
                    expectedSettings = validatedSettings,
                    writePlan = writePlan,
                )
            } else {
                finalState.snapshot
            }
            val renderedState = if (finalSnapshot != finalState.snapshot) {
                finalState.copy(snapshot = finalSnapshot)
            } else {
                finalState
            }
            currentState = renderedState
            loadedSnapshot = renderedState.snapshot

            if (updatesTimedEventTemplate && changeSucceeded) {
                renderedState.snapshot?.let(::rememberCloneTemplateFrom)
            }

            SwingUtilities.invokeLater {
                refreshClockSample?.second?.let(::applyClockDisplayAnchor)
                applySnapshotToForm(
                    renderedState.snapshot,
                    recalculateClockOffset =
                        refreshClockSample == null && writePlan.changes.any { it.fieldKey == SettingKey.CURRENT_TIME },
                )
                if (updatesTimedEventTemplate && changeSucceeded) {
                    updateCloneTemplateLabel(
                        "Clone template updated from current device.",
                        Color(0x0B, 0x3D, 0x91),
                    )
                }
                appendWriteLog("Apply $description", writePlan, result, refreshResult = refreshedWithClock)
                if (changeSucceeded) {
                    showConnectionIndicator(
                        ConnectionIndicatorState.CONNECTED,
                        "Applied $description on ${currentConnectedPortPath.orEmpty()}.",
                    )
                    setStatus("Applied $description.")
                } else {
                    showConnectionIndicator(
                        ConnectionIndicatorState.DISCONNECTED,
                        "Change failed verification: $description",
                    )
                    setStatus("Change failed verification: $description.")
                }
            }
        }
    }

    private fun mergeSnapshotWithVerifiedWrite(
        snapshot: DeviceSnapshot?,
        expectedSettings: DeviceSettings,
        writePlan: WritePlan,
    ): DeviceSnapshot? {
        if (snapshot == null || writePlan.changes.isEmpty()) {
            return snapshot
        }

        val changedKeys = writePlan.changes.mapTo(linkedSetOf()) { it.fieldKey }
        val mergedSettings = mergeExpectedSettings(snapshot.settings, expectedSettings, changedKeys)
        val mergedStatus = when {
            SettingKey.START_TIME in changedKeys || SettingKey.FINISH_TIME in changedKeys -> {
                val eventDisabled = mergedSettings.startTimeCompact != null &&
                    mergedSettings.startTimeCompact == mergedSettings.finishTimeCompact
                if (eventDisabled) {
                    snapshot.status.copy(
                        eventEnabled = false,
                        eventStateSummary = "Disabled",
                        eventStartsInSummary = null,
                        eventDurationSummary = "Disabled",
                    )
                } else {
                    snapshot.status
                }
            }

            else -> snapshot.status
        }

        return snapshot.copy(
            status = mergedStatus,
            settings = mergedSettings,
        )
    }

    private fun mergeExpectedSettings(
        current: DeviceSettings,
        expected: DeviceSettings,
        changedKeys: Set<SettingKey>,
    ): DeviceSettings {
        return current.copy(
            stationId = if (SettingKey.STATION_ID in changedKeys) expected.stationId else current.stationId,
            eventType = if (SettingKey.EVENT_TYPE in changedKeys) expected.eventType else current.eventType,
            foxRole = if (SettingKey.FOX_ROLE in changedKeys) expected.foxRole else current.foxRole,
            arduconFoxRoleCode = if (SettingKey.ARDUCON_FOX_ROLE in changedKeys) expected.arduconFoxRoleCode else current.arduconFoxRoleCode,
            patternText = if (SettingKey.PATTERN_TEXT in changedKeys) expected.patternText else current.patternText,
            idCodeSpeedWpm = if (SettingKey.ID_CODE_SPEED_WPM in changedKeys) expected.idCodeSpeedWpm else current.idCodeSpeedWpm,
            patternCodeSpeedWpm = if (SettingKey.PATTERN_CODE_SPEED_WPM in changedKeys) {
                expected.patternCodeSpeedWpm
            } else {
                current.patternCodeSpeedWpm
            },
            currentTimeCompact = if (SettingKey.CURRENT_TIME in changedKeys) {
                expected.currentTimeCompact
            } else {
                current.currentTimeCompact
            },
            startTimeCompact = if (SettingKey.START_TIME in changedKeys) expected.startTimeCompact else current.startTimeCompact,
            finishTimeCompact = if (SettingKey.FINISH_TIME in changedKeys) expected.finishTimeCompact else current.finishTimeCompact,
            daysToRun = if (SettingKey.DAYS_TO_RUN in changedKeys) expected.daysToRun else current.daysToRun,
            defaultFrequencyHz = if (SettingKey.DEFAULT_FREQUENCY_HZ in changedKeys) {
                expected.defaultFrequencyHz
            } else {
                current.defaultFrequencyHz
            },
            lowFrequencyHz = if (SettingKey.LOW_FREQUENCY_HZ in changedKeys) expected.lowFrequencyHz else current.lowFrequencyHz,
            mediumFrequencyHz = if (SettingKey.MEDIUM_FREQUENCY_HZ in changedKeys) {
                expected.mediumFrequencyHz
            } else {
                current.mediumFrequencyHz
            },
            highFrequencyHz = if (SettingKey.HIGH_FREQUENCY_HZ in changedKeys) expected.highFrequencyHz else current.highFrequencyHz,
            beaconFrequencyHz = if (SettingKey.BEACON_FREQUENCY_HZ in changedKeys) {
                expected.beaconFrequencyHz
            } else {
                current.beaconFrequencyHz
            },
            lowBatteryThresholdVolts = if (SettingKey.LOW_BATTERY_THRESHOLD_VOLTS in changedKeys) {
                expected.lowBatteryThresholdVolts
            } else {
                current.lowBatteryThresholdVolts
            },
            externalBatteryControlMode = if (SettingKey.EXTERNAL_BATTERY_CONTROL_MODE in changedKeys) {
                expected.externalBatteryControlMode
            } else {
                current.externalBatteryControlMode
            },
            transmissionsEnabled = if (SettingKey.TRANSMISSIONS_ENABLED in changedKeys) {
                expected.transmissionsEnabled
            } else {
                current.transmissionsEnabled
            },
            dtmfPassword = if (SettingKey.DTMF_PASSWORD in changedKeys) expected.dtmfPassword else current.dtmfPassword,
            amToneFrequency = if (SettingKey.AM_TONE_FREQUENCY in changedKeys) expected.amToneFrequency else current.amToneFrequency,
            pttResetSetting = if (SettingKey.PTT_RESET_SETTING in changedKeys) expected.pttResetSetting else current.pttResetSetting,
            temperatureCalibration = if (SettingKey.TEMPERATURE_CALIBRATION in changedKeys) {
                expected.temperatureCalibration
            } else {
                current.temperatureCalibration
            },
        )
    }

    private fun applyStationIdChange() {
        applyImmediateEdit("Station ID", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                stationId = SettingsField("stationId", "Station ID", base.stationId, stationIdField.text.trim()),
            )
        }
    }

    private fun applyEventTypeChange() {
        applyImmediateEdit("Event Type", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                eventType = SettingsField("eventType", "Event Type", base.eventType, eventTypeCombo.selectedItem as EventType),
            )
        }
    }

    private fun applyFoxRoleChange() {
        applyImmediateEdit("Fox Role", updatesTimedEventTemplate = false) { base ->
            val selectedArduconRole = foxRoleCombo.selectedItem as? ArduconFoxRole
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                foxRole = SettingsField("foxRole", "Fox Role (FOX)", base.foxRole, foxRoleCombo.selectedItem as? FoxRole),
                arduconFoxRoleCode = SettingsField(
                    "arduconFoxRoleCode",
                    "Arducon Fox Role",
                    base.arduconFoxRoleCode,
                    selectedArduconRole?.numericalDesignator ?: base.arduconFoxRoleCode,
                ),
            )
        }
    }

    private fun applyPatternTextChange() {
        val eventType = loadedSnapshot?.settings?.eventType ?: (eventTypeCombo.selectedItem as? EventType ?: EventType.NONE)
        val foxRole = loadedSnapshot?.settings?.foxRole ?: foxRoleCombo.selectedItem as? FoxRole
        if (!DesktopInputSupport.patternTextIsEditable(eventType, foxRole)) {
            return
        }
        applyImmediateEdit("Pattern Text", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                patternText = SettingsField(
                    "patternText",
                    "Pattern Text",
                    base.patternText,
                    patternTextField.text.trim().ifBlank { null },
                ),
            )
        }
    }

    private fun applyIdSpeedChange() {
        applyImmediateEdit("ID Speed", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                idCodeSpeedWpm = SettingsField(
                    "idCodeSpeedWpm",
                    "ID Speed",
                    base.idCodeSpeedWpm,
                    DesktopInputSupport.parseCodeSpeedWpm(idSpeedField.selectedItem as String),
                ),
            )
        }
    }

    private fun applyPatternSpeedChange() {
        val updatesCloneTemplate = DesktopInputSupport.patternSpeedBelongsToTimedEventSettings(
            currentConnectedTimedSettings().eventType,
        )
        applyImmediateEdit("Pattern Speed", updatesTimedEventTemplate = updatesCloneTemplate) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                patternCodeSpeedWpm = SettingsField(
                    "patternCodeSpeedWpm",
                    "Pattern Speed",
                    base.patternCodeSpeedWpm,
                    DesktopInputSupport.parseCodeSpeedWpm(currentPatternSpeedField().selectedItem as String),
                ),
            )
        }
    }

    private fun applyDtmfPasswordChange() {
        applyImmediateEdit("DTMF Password", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                dtmfPassword = SettingsField(
                    "dtmfPassword",
                    "DTMF Password",
                    base.dtmfPassword,
                    dtmfPasswordField.text.trim(),
                ),
            )
        }
    }

    private fun applyAmToneChange() {
        applyImmediateEdit("AM Tone", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                amToneFrequency = SettingsField(
                    "amToneFrequency",
                    "AM Tone",
                    base.amToneFrequency,
                    selectedAmToneValue(),
                ),
            )
        }
    }

    private fun applyPttResetChange() {
        applyImmediateEdit("PTT Reset", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                pttResetSetting = SettingsField(
                    "pttResetSetting",
                    "PTT Reset",
                    base.pttResetSetting,
                    selectedPttResetValue(),
                ),
            )
        }
    }

    private fun applyTemperatureCalibrationChange(calibration: Int) {
        TemperatureCalibrationSupport.validate(calibration)
        applyImmediateEdit("Temperature Calibration", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                temperatureCalibration = SettingsField(
                    "temperatureCalibration",
                    "Temperature Calibration",
                    base.temperatureCalibration,
                    calibration,
                ),
            )
        }
    }

    private fun selectedPttResetValue(): Int? {
        return when (pttResetField.selectedItem as? String) {
            "PTT Resets OFF" -> 0
            "PTT Resets ON" -> 1
            else -> null
        }
    }

    private fun selectedAmToneValue(): Int? {
        return when (val selected = amToneField.selectedItem as? String) {
            "OFF" -> 0
            else -> selected?.toIntOrNull()?.takeIf { it in 1..6 }
        }
    }

    private fun formatAmToneSetting(value: Int?): String {
        return when (value) {
            0 -> "OFF"
            in 1..6 -> value.toString()
            else -> "OFF"
        }
    }

    private fun formatPttResetSetting(value: Int?): String {
        return when (value) {
            0 -> "PTT Resets OFF"
            1 -> "PTT Resets ON"
            else -> "Not Set"
        }
    }

    private fun applyChampionshipSettingsFromMenu() {
        if (updatingForm || backgroundWorkInProgress) {
            return
        }
        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val settings = loadedSnapshot?.settings ?: run {
            JOptionPane.showMessageDialog(this, "Load Timed Event Settings first.")
            return
        }
        if (!ChampionshipSettingsSupport.canOfferChampionshipSettings(settings)) {
            return
        }

        val continueChoice = JOptionPane.showOptionDialog(
            this,
            "Set all event speed settings to those used in most championships competitions?",
            "Championships Speed Settings",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            arrayOf("Cancel", "Continue"),
            "Continue",
        )
        if (continueChoice != 1) {
            setStatus("Championships speed settings cancelled.")
            return
        }

        if (ChampionshipSettingsSupport.shouldWarnAboutFrequencies(settings)) {
            JOptionPane.showMessageDialog(
                this,
                "The current frequency settings do not adhere to championships rules for all events.",
                "Frequency Settings Warning",
                JOptionPane.WARNING_MESSAGE,
            )
        }

        val sortFrequencies =
            if (ChampionshipSettingsSupport.frequencySortRequired(settings)) {
                val sortChoice = JOptionPane.showOptionDialog(
                    this,
                    "Sort frequencies from lowest to highest?",
                    "Sort Frequencies",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    arrayOf("Sort", "Leave Unchanged"),
                    "Sort",
                )
                sortChoice == 0
            } else {
                false
            }

        val plan = ChampionshipSettingsSupport.buildCommandPlan(settings, sortFrequencies)
        setCloneSessionTemplateLocked(false)
        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Applying championships settings on ${currentConnectedPortPath.orEmpty()} and waiting for confirmation...",
        )
        runInBackground("Applying championships settings...", operationSnapshot = state.snapshot, operationTransport = transport) {
            setBusyProgress(0, 100, "Sending championships settings")
            val sentAtMs = System.currentTimeMillis()
            transport.sendCommands(plan.commands)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = System.currentTimeMillis()
            extractDeviceError(responseLines)?.let { error ->
                throw IllegalStateException(error)
            }

            val updatedState = if (responseLines.isNotEmpty()) {
                DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            } else {
                state
            }

            val refreshed = DeviceSessionController.refreshFromDevice(
                updatedState,
                transport,
                startEditing = true,
                progress = { completed, total ->
                    setBusyProgressRange(20, 95, completed, total, commandProgressLabel(completed, total))
                },
            )
            setBusyProgress(97, 100, "Checking device time")
            val refreshClockSample = postLoadClockSample(transport, refreshed.state.snapshot)
            setBusyProgress(100, 100, "Done")
            val refreshedWithClock = mergeLoadResults(refreshed, refreshClockSample?.first)
            currentState = refreshedWithClock.state
            loadedSnapshot = refreshedWithClock.state.snapshot
            refreshedWithClock.state.snapshot?.let(::rememberCloneTemplateFrom)

            SwingUtilities.invokeLater {
                refreshClockSample?.second?.let(::applyClockDisplayAnchor)
                applySnapshotToForm(
                    refreshedWithClock.state.snapshot,
                    recalculateClockOffset = refreshClockSample == null,
                )
                updateCloneTemplateLabel(
                    "Clone template updated from current device.",
                    Color(0x0B, 0x3D, 0x91),
                )
                appendRelativeScheduleLog(
                    title = "Apply Championships Settings",
                    commands = plan.commands,
                    sentAtMs = sentAtMs,
                    responseLines = responseLines,
                    receivedAtMs = receivedAtMs,
                    refreshResult = refreshedWithClock,
                    reloadMessage = "Reloaded settings after championships settings change.",
                )
                showConnectionIndicator(
                    ConnectionIndicatorState.CONNECTED,
                    "Applied championships settings on ${currentConnectedPortPath.orEmpty()}.",
                )
                setStatus("Applied championships settings.")
            }
        }
    }

    private fun applyStartTimeChange() {
        if (isScheduleInteractionSuppressed()) {
            return
        }
        val snapshot = loadedSnapshot ?: return
        val transport = currentTransport ?: return
        val state = currentState ?: return
        val connectedTimedSettings = snapshot.settings
        val selectedStartTimeCompact = selectedDateTimeCompactForComparison(
            startTimeSpinner,
            connectedTimedSettings.startTimeCompact,
        )
        if (selectedStartTimeCompact == connectedTimedSettings.startTimeCompact) {
            clearPendingImmediateEdit(startTimeSpinner)
            return
        }
        clearRelativeScheduleDisplayOverrides()
        val normalizedStartTime = normalizedStartTimeSelectionForCommit(
            originalStartTimeCompact = connectedTimedSettings.startTimeCompact,
            selectedCompact = selectedStartTimeCompact,
        ) ?: return
        val currentDurationFinishTime = currentFinishTimeCompactForStartAdjustment(connectedTimedSettings.finishTimeCompact)
        chooseStartTimeFinishAdjustmentDuration(
            currentStartTimeCompact = connectedTimedSettings.startTimeCompact,
            currentFinishTimeCompact = currentDurationFinishTime,
            proposedStartTimeCompact = normalizedStartTime,
            onCancel = {
                restoreAbsoluteStartTimeEditor(connectedTimedSettings.startTimeCompact)
            },
        ) { choice ->
            if (choice.disablesEvent) {
                disableEventViaStartTimeCommand(transport, state)
                return@chooseStartTimeFinishAdjustmentDuration
            }
            val chosenDuration = choice.duration ?: return@chooseStartTimeFinishAdjustmentDuration
            chooseScheduleChangeDurationResolution(
                currentDaysToRun = connectedTimedSettings.daysToRun,
                proposedDuration = chosenDuration,
                onCancel = {
                    restoreAbsoluteStartTimeEditor(connectedTimedSettings.startTimeCompact)
                },
            ) { requestedDaysToRun, effectiveDuration ->
                val editRequest = ScheduleSubmitSupport.absoluteStartEdit(
                    currentSettings = connectedTimedSettings.copy(currentTimeCompact = displayedDeviceTimeCompact()),
                    allowPastStart = PastStartSchedule.supported(snapshot),
                    normalizedStartTime = normalizedStartTime,
                    requestedFinishTimeCompact = DesktopInputSupport.finishTimeCompactFromStart(
                        startTimeCompact = normalizedStartTime,
                        duration = effectiveDuration ?: chosenDuration,
                    ),
                    requestedDaysToRun = requestedDaysToRun,
                )
                applyImmediateEdit(
                    "Start Time",
                    updatesTimedEventTemplate = true,
                    sourceSnapshot = snapshot,
                    forceWriteKeys = editRequest.forceWriteKeys,
                ) { base ->
                    editRequest.applyTo(EditableDeviceSettings.fromDeviceSettings(base))
                }
            }
        }
    }

    private fun applyFinishTimeChange() {
        if (isScheduleInteractionSuppressed()) {
            return
        }
        val snapshot = loadedSnapshot ?: return
        val connectedTimedSettings = snapshot.settings
        val selectedFinishTimeCompact = selectedDateTimeCompactForComparison(
            finishTimeSpinner,
            connectedTimedSettings.finishTimeCompact,
        )
        if (selectedFinishTimeCompact == connectedTimedSettings.finishTimeCompact) {
            clearPendingImmediateEdit(finishTimeSpinner)
            return
        }
        clearRelativeScheduleDisplayOverrides()
        val normalizedFinishTime = normalizedFinishTimeSelectionForCommit(
            originalStartTimeCompact = connectedTimedSettings.startTimeCompact,
            originalFinishTimeCompact = connectedTimedSettings.finishTimeCompact,
            selectedCompact = selectedFinishTimeCompact,
        ) ?: return
        val proposedDuration = DesktopInputSupport.validEventDuration(
            connectedTimedSettings.startTimeCompact,
            normalizedFinishTime,
        )
        chooseScheduleChangeDurationResolution(
            currentDaysToRun = connectedTimedSettings.daysToRun,
            proposedDuration = proposedDuration,
            onCancel = {
                restoreAbsoluteFinishTimeEditor(connectedTimedSettings.finishTimeCompact)
            },
        ) { requestedDaysToRun, effectiveDuration ->
            val editRequest = ScheduleSubmitSupport.absoluteFinishEditWithDurationOverride(
                currentSettings = connectedTimedSettings.copy(currentTimeCompact = displayedDeviceTimeCompact()),
                allowPastStart = PastStartSchedule.supported(snapshot),
                normalizedFinishTime = normalizedFinishTime,
                requestedDurationOverride = effectiveDuration?.takeIf { it != proposedDuration },
                requestedDaysToRun = requestedDaysToRun,
            )
            applyImmediateEdit(
                "Finish Time",
                updatesTimedEventTemplate = true,
                sourceSnapshot = snapshot,
                forceWriteKeys = editRequest.forceWriteKeys,
            ) { base ->
                editRequest.applyTo(EditableDeviceSettings.fromDeviceSettings(base))
            }
        }
    }

    private fun showLastsDurationDialog() {
        if (isScheduleInteractionSuppressed() || !canEditDuration()) {
            return
        }
        val snapshot = loadedSnapshot ?: return
        val initialDuration =
            DesktopInputSupport.validEventDuration(
                snapshot.settings.startTimeCompact,
                snapshot.settings.finishTimeCompact,
            ) ?: Duration.ofMinutes(displayPreferences.defaultEventLengthMinutes.toLong())
        val initialMinutes = DesktopInputSupport.roundDurationMinutesToNearestFive(initialDuration).toMinutes()
        val hourSpinner = JSpinner(SpinnerNumberModel((initialMinutes / 60).toInt().coerceIn(0, 480), 0, 480, 1))
        val minuteSpinner = JSpinner(SpinnerNumberModel((initialMinutes % 60).toInt().coerceIn(0, 55), 0, 55, 5))
        val summaryLabel = JLabel().apply {
            foreground = cloneAccentColor
        }

        fun selectedMinutes(): Int {
            val hours = (hourSpinner.value as? Number)?.toInt()?.coerceIn(0, 480) ?: 0
            val minutes = (minuteSpinner.value as? Number)?.toInt()?.coerceIn(0, 59) ?: 0
            return (hours * 60) + minutes
        }

        fun refreshSummary() {
            val totalMinutes = selectedMinutes()
            summaryLabel.text = if (totalMinutes > 0) {
                "Event duration: ${DesktopInputSupport.formatDurationHoursMinutesCompact(Duration.ofMinutes(totalMinutes.toLong()))}"
            } else {
                "Choose at least 5 minutes."
            }
        }

        hourSpinner.addChangeListener { refreshSummary() }
        minuteSpinner.addChangeListener { refreshSummary() }
        refreshSummary()

        val panel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(summaryLabel)
            add(Box.createVerticalStrut(10))
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    isOpaque = false
                    add(JLabel("Hours"))
                    add(Box.createHorizontalStrut(6))
                    add(hourSpinner)
                    add(Box.createHorizontalStrut(12))
                    add(JLabel("Minutes"))
                    add(Box.createHorizontalStrut(6))
                    add(minuteSpinner)
                },
            )
        }

        lastsDurationDialogOpen = true
        val result =
            try {
                JOptionPane.showConfirmDialog(
                    this,
                    panel,
                    "Duration",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                )
            } finally {
                lastsDurationDialogOpen = false
            }
        if (result != JOptionPane.OK_OPTION) {
            return
        }

        val requestedMinutes = selectedMinutes()
        if (requestedMinutes <= 0) {
            JOptionPane.showMessageDialog(
                this,
                "Event duration must be at least 5 minutes.",
                "Duration",
                JOptionPane.WARNING_MESSAGE,
            )
            return
        }

        val requestedDuration = Duration.ofMinutes(requestedMinutes.toLong())
        applyDurationChange(
            snapshot = snapshot,
            requestedDuration = requestedDuration,
        )
    }

    private fun applyDurationChange(
        snapshot: DeviceSnapshot,
        requestedDuration: Duration,
    ) {
        chooseScheduleChangeDurationResolution(
            currentDaysToRun = snapshot.settings.daysToRun,
            proposedDuration = requestedDuration,
            onCancel = {},
        ) { requestedDaysToRun, resolvedDuration ->
            val editRequest = try {
                ScheduleSubmitSupport.absoluteDurationEdit(
                    currentSettings = snapshot.settings.copy(currentTimeCompact = displayedDeviceTimeCompact()),
                    allowPastStart = PastStartSchedule.supported(snapshot),
                    requestedDuration = resolvedDuration ?: requestedDuration,
                    requestedDaysToRun = requestedDaysToRun,
                )
            } catch (exception: Exception) {
                JOptionPane.showMessageDialog(this, exception.message ?: "Invalid Duration value.", "Duration", JOptionPane.WARNING_MESSAGE)
                return@chooseScheduleChangeDurationResolution
            }
            clearRelativeScheduleDisplayOverrides()
            applyImmediateEdit(
                "Duration",
                sourceSnapshot = snapshot,
                updatesTimedEventTemplate = true,
                forceWriteKeys = editRequest.forceWriteKeys,
            ) { base ->
                editRequest.applyTo(EditableDeviceSettings.fromDeviceSettings(base))
            }
        }
    }

    private fun normalizedStartTimeSelectionForCommit(
        originalStartTimeCompact: String?,
        selectedCompact: String? = null,
    ): String? {
        val selectedCompact = selectedCompact
            ?: takePendingDateTimeCompact(startTimeSpinner)
            ?: selectedDateTimeCompact(startTimeSpinner, originalStartTimeCompact)
        val validatedSelected = try {
            DesktopInputSupport.validateStartTimeForWrite(selectedCompact)
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Invalid Start Time.")
            return null
        } ?: return null

        val validatedDeviceTime = try {
            DesktopInputSupport.validateCurrentTimeForWrite(displayedDeviceTimeCompact())
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Set Device Time first before changing Start Time.")
            return null
        }
        if (validatedDeviceTime == null) {
            JOptionPane.showMessageDialog(this, "Set Device Time first before changing Start Time.")
            return null
        }

        val normalizedSelection = try {
            JvmTimeSupport.normalizeStartTimeForChange(
                allowPastStart = PastStartSchedule.supported(loadedSnapshot),
                startTimeCompact = validatedSelected,
                currentTimeCompact = validatedDeviceTime,
                stepMinutes = 5,
            )
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Invalid Start Time.")
            return null
        }

        val normalizedStart = normalizedSelection.startTimeCompact ?: return null
        if (normalizedSelection.wasAdjustedToMinimum) {
            JOptionPane.showMessageDialog(this, DesktopInputSupport.startTimeBeforeDeviceTimeMessage())
            setDateTimeSpinnerValue(startTimeSpinner, DesktopInputSupport.parseCompactTimestamp(normalizedStart))
        }
        return normalizedStart
    }

    private fun normalizedFinishTimeSelectionForCommit(
        originalStartTimeCompact: String?,
        originalFinishTimeCompact: String?,
        selectedCompact: String? = null,
    ): String? {
        val validatedDeviceTime = try {
            DesktopInputSupport.validateCurrentTimeForWrite(displayedDeviceTimeCompact())
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Set Device Time first before changing Finish Time.")
            return null
        }
        if (validatedDeviceTime == null) {
            JOptionPane.showMessageDialog(this, "Set Device Time first before changing Finish Time.")
            return null
        }

        val selectedCompact = selectedCompact
            ?: takePendingDateTimeCompact(finishTimeSpinner)
            ?: selectedDateTimeCompact(finishTimeSpinner, originalFinishTimeCompact)
        val validatedSelected = try {
            DesktopInputSupport.validateFinishTimeForWrite(selectedCompact)
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Invalid Finish Time.")
            return null
        } ?: return null

        // A later day can still be scheduled when both first-day timestamps are past.
        if (canEditRunningSchedule()) return validatedSelected
        val normalizedStart = normalizedStartTimeSelectionForCommit(originalStartTimeCompact) ?: return null
        val minimumFinish = DesktopInputSupport.minimumFinishTimeBoundary(
            currentTimeCompact = validatedDeviceTime,
            startTimeCompact = normalizedStart,
        )
        val selectedFinish = DesktopInputSupport.parseCompactTimestamp(validatedSelected)
        return if (selectedFinish.isBefore(minimumFinish)) {
            JOptionPane.showMessageDialog(this, finishTimeLowerBoundMessage(
                deviceTime = DesktopInputSupport.parseCompactTimestamp(validatedDeviceTime),
                startTime = normalizedStart.let(DesktopInputSupport::parseCompactTimestamp),
            ))
            setDateTimeSpinnerValue(finishTimeSpinner, minimumFinish)
            DesktopInputSupport.formatCompactTimestamp(minimumFinish)
        } else {
            validatedSelected
        }
    }

    private fun applyDaysToRunChange() {
        val snapshot = loadedSnapshot ?: return
        val connectedTimedSettings = snapshot.settings
        val selectedDaysToRun = (daysField.value as? Number)?.toInt() ?: connectedTimedSettings.daysToRun
        val currentDuration = DesktopInputSupport.validEventDuration(
            connectedTimedSettings.startTimeCompact,
            connectedTimedSettings.finishTimeCompact,
        )
        chooseMultiDayDurationGuardHandling(
            options = ScheduleDurationGuardSupport.planForDirectDaysToRunChange(
                selectedDaysToRun = selectedDaysToRun,
                currentDuration = currentDuration,
            ),
            onCancel = {
                restoreDaysToRunEditor(connectedTimedSettings.daysToRun)
            },
        ) { option ->
            val resolution = ScheduleDurationGuardSupport.resolveDirectDaysToRunChange(
                selectedDaysToRun = selectedDaysToRun,
                currentDuration = currentDuration,
                selectedOption = option,
            )
            when (option?.choice) {
                MultiDayDurationGuardChoice.SHORTEN_DURATION -> {
                    clearRelativeScheduleDisplayOverrides()
                    val startTimeCompact = connectedTimedSettings.startTimeCompact ?: return@chooseMultiDayDurationGuardHandling
                    val editRequest = try {
                        ScheduleSubmitSupport.daysToRunEdit(
                            currentSettings = connectedTimedSettings.copy(currentTimeCompact = displayedDeviceTimeCompact()),
                            allowPastStart = PastStartSchedule.supported(snapshot),
                            requestedDaysToRun = resolution.resultingDaysToRun,
                            requestedFinishTimeCompact = DesktopInputSupport.finishTimeCompactFromStart(
                                startTimeCompact = startTimeCompact,
                                duration = resolution.resultingDuration ?: return@chooseMultiDayDurationGuardHandling,
                            ),
                        )
                    } catch (error: IllegalArgumentException) {
                        restoreDaysToRunEditor(connectedTimedSettings.daysToRun)
                        JOptionPane.showMessageDialog(this, error.message, "Schedule", JOptionPane.WARNING_MESSAGE)
                        return@chooseMultiDayDurationGuardHandling
                    }
                    applyImmediateEdit("Days To Run", updatesTimedEventTemplate = true, sourceSnapshot = snapshot) { base ->
                        EditableDeviceSettings.fromDeviceSettings(base).copy(
                            daysToRun = SettingsField("daysToRun", "Days To Run", base.daysToRun, editRequest.daysToRun),
                            startTimeCompact = SettingsField(
                                "startTimeCompact",
                                "Start Time",
                                base.startTimeCompact,
                                editRequest.startTimeCompact,
                            ),
                            finishTimeCompact = SettingsField(
                                "finishTimeCompact",
                                "Finish Time",
                                base.finishTimeCompact,
                                editRequest.finishTimeCompact,
                            ),
                        )
                    }
                }
                MultiDayDurationGuardChoice.SET_DAYS_TO_ONE -> {
                    val editRequest = ScheduleSubmitSupport.daysToRunEdit(
                        currentSettings = connectedTimedSettings,
                        requestedDaysToRun = resolution.resultingDaysToRun,
                    )
                    applyImmediateEdit("Days To Run", updatesTimedEventTemplate = true, sourceSnapshot = snapshot) { base ->
                        EditableDeviceSettings.fromDeviceSettings(base).copy(
                            daysToRun = SettingsField("daysToRun", "Days To Run", base.daysToRun, editRequest.daysToRun),
                        )
                    }
                }
                null -> {
                    val editRequest = ScheduleSubmitSupport.daysToRunEdit(
                        currentSettings = connectedTimedSettings,
                        requestedDaysToRun = resolution.resultingDaysToRun,
                    )
                    applyImmediateEdit("Days To Run", updatesTimedEventTemplate = true, sourceSnapshot = snapshot) { base ->
                        EditableDeviceSettings.fromDeviceSettings(base).copy(
                            daysToRun = SettingsField("daysToRun", "Days To Run", base.daysToRun, editRequest.daysToRun),
                        )
                    }
                }
            }
        }
    }

    private fun applyFrequency1Change() {
        val selectedFrequency = selectedFrequencyHz(frequency1Field)
        if (selectedFrequency == currentConnectedTimedSettings().lowFrequencyHz) {
            clearPendingImmediateEdit(frequency1Field)
            return
        }
        applyImmediateEdit("Frequency 1", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                lowFrequencyHz = SettingsField(
                    "lowFrequencyHz",
                    "Frequency 1 (FRE 1)",
                    base.lowFrequencyHz,
                    selectedFrequency,
                ),
            )
        }
    }

    private fun applyFrequency2Change() {
        val selectedFrequency = selectedFrequencyHz(frequency2Field)
        if (selectedFrequency == currentConnectedTimedSettings().mediumFrequencyHz) {
            clearPendingImmediateEdit(frequency2Field)
            return
        }
        applyImmediateEdit("Frequency 2", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                mediumFrequencyHz = SettingsField(
                    "mediumFrequencyHz",
                    "Frequency 2 (FRE 2)",
                    base.mediumFrequencyHz,
                    selectedFrequency,
                ),
            )
        }
    }

    private fun applyFrequency3Change() {
        val selectedFrequency = selectedFrequencyHz(frequency3Field)
        if (selectedFrequency == currentConnectedTimedSettings().highFrequencyHz) {
            clearPendingImmediateEdit(frequency3Field)
            return
        }
        applyImmediateEdit("Frequency 3", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                highFrequencyHz = SettingsField(
                    "highFrequencyHz",
                    "Frequency 3 (FRE 3)",
                    base.highFrequencyHz,
                    selectedFrequency,
                ),
            )
        }
    }

    private fun applyFrequencyBChange() {
        val selectedFrequency = selectedFrequencyHz(frequencyBField)
        if (selectedFrequency == currentConnectedTimedSettings().beaconFrequencyHz) {
            clearPendingImmediateEdit(frequencyBField)
            return
        }
        applyImmediateEdit("Frequency B", updatesTimedEventTemplate = true) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                beaconFrequencyHz = SettingsField(
                    "beaconFrequencyHz",
                    "Frequency B (FRE B)",
                    base.beaconFrequencyHz,
                    selectedFrequency,
                ),
            )
        }
    }

    private fun applyBatteryThresholdChange() {
        applyImmediateEdit("Low Battery Threshold", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                lowBatteryThresholdVolts = SettingsField(
                    "lowBatteryThresholdVolts",
                    "Low Battery Threshold",
                    base.lowBatteryThresholdVolts,
                    (batteryThresholdField.selectedItem as? String)
                        ?.removeSuffix("V")
                        ?.trim()
                        ?.toDouble(),
                ),
            )
        }
    }

    private fun applyBatteryModeChange() {
        applyImmediateEdit("Battery Mode", updatesTimedEventTemplate = false) { base ->
            EditableDeviceSettings.fromDeviceSettings(base).copy(
                externalBatteryControlMode = SettingsField(
                    "externalBatteryControlMode",
                    "External Battery Control",
                    base.externalBatteryControlMode,
                    batteryModeCombo.selectedItem as ExternalBatteryControlMode,
                ),
            )
        }
    }

    private fun refreshScheduleTimeEditorPresentation(snapshot: DeviceSnapshot?) {
        startTimeEditorHost.removeAll()
        finishTimeEditorHost.removeAll()

        if (displayPreferences.scheduleTimeInputMode == ScheduleTimeInputMode.RELATIVE) {
            startTimeRelativeField.text = DesktopInputSupport.formatRelativeTimeSelection(
                relativeEditorSelectionFor(ScheduleTimeField.START, snapshot),
            )
            startTimeAbsoluteMirrorField.text = DesktopInputSupport.formatCompactTimestampOrNotSet(snapshot?.settings?.startTimeCompact)
            finishTimeRelativeField.text = DesktopInputSupport.formatRelativeTimeSelection(
                relativeEditorSelectionFor(ScheduleTimeField.FINISH, snapshot),
            )
            finishTimeAbsoluteMirrorField.text = DesktopInputSupport.formatCompactTimestampOrNotSet(snapshot?.settings?.finishTimeCompact)
            startTimeEditorHost.add(startTimeRelativeEditorPanel)
            finishTimeEditorHost.add(finishTimeRelativeEditorPanel)
        } else {
            startTimeEditorHost.add(startTimeAbsoluteEditorRow)
            finishTimeEditorHost.add(finishTimeAbsoluteEditorRow)
        }

        startTimeEditorHost.revalidate()
        startTimeEditorHost.repaint()
        finishTimeEditorHost.revalidate()
        finishTimeEditorHost.repaint()
    }

    private fun relativeEditorSelectionFor(
        field: ScheduleTimeField,
        snapshot: DeviceSnapshot?,
    ): DesktopInputSupport.RelativeTimeSelection {
        return when (field) {
            ScheduleTimeField.START -> relativeStartDisplaySelectionOverride ?: relativeTimeSelectionFor(field, snapshot)
            ScheduleTimeField.FINISH -> relativeFinishDisplaySelectionOverride ?: defaultEventLengthRelativeSelection()
        }
    }

    private fun relativeTimeSelectionFor(
        field: ScheduleTimeField,
        snapshot: DeviceSnapshot?,
    ): DesktopInputSupport.RelativeTimeSelection {
        return DesktopInputSupport.deriveRelativeTimeSelection(
            baseCompact = relativeBaseCompact(field, snapshot),
            targetCompact = relativeTargetCompact(field, snapshot),
        )
    }

    private fun relativeBaseCompact(
        field: ScheduleTimeField,
        snapshot: DeviceSnapshot? = loadedSnapshot,
    ): String? {
        return when (field) {
            ScheduleTimeField.START -> displayedDeviceTimeCompact()
            ScheduleTimeField.FINISH -> snapshot?.settings?.startTimeCompact
        }
    }

    private fun relativeTargetCompact(
        field: ScheduleTimeField,
        snapshot: DeviceSnapshot? = loadedSnapshot,
    ): String? {
        return when (field) {
            ScheduleTimeField.START -> snapshot?.settings?.startTimeCompact
            ScheduleTimeField.FINISH -> snapshot?.settings?.finishTimeCompact
        }
    }

    private fun showRelativeTimePickerDialog(field: ScheduleTimeField) {
        if (isScheduleInteractionSuppressed()) {
            return
        }
        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val snapshot = loadedSnapshot ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!snapshot.capabilities.supportsScheduling) {
            JOptionPane.showMessageDialog(this, "Scheduling is not supported by the loaded snapshot.")
            return
        }

        val initialSelection = relativeEditorSelectionFor(field, snapshot)
        val hoursSpinner = JSpinner(SpinnerNumberModel(initialSelection.hours, 0, 480, 1))
        val minuteOptions = listOf("TOTH") + (0..55 step 5).map { it.toString().padStart(2, '0') }
        val minuteCombo = JComboBox(DefaultComboBoxModel(minuteOptions.toTypedArray())).apply {
            selectedItem = if (initialSelection.useTopOfHour) {
                "TOTH"
            } else {
                initialSelection.minutes.toString().padStart(2, '0')
            }
        }
        val previewLabel = JLabel().apply {
            foreground = cloneAccentColor
        }

        fun currentSelection(): DesktopInputSupport.RelativeTimeSelection {
            val hours = (hoursSpinner.value as? Number)?.toInt()?.coerceIn(0, 480) ?: 0
            val minuteChoice = minuteCombo.selectedItem as? String ?: "TOTH"
            return DesktopInputSupport.RelativeTimeSelection(
                hours = hours,
                minutes = if (minuteChoice == "TOTH") 0 else minuteChoice.toInt(),
                useTopOfHour = minuteChoice == "TOTH",
            )
        }

        fun refreshPreview() {
            previewLabel.text = DesktopInputSupport.formatRelativeTimeSelection(currentSelection())
        }

        hoursSpinner.addChangeListener { refreshPreview() }
        minuteCombo.addActionListener { refreshPreview() }
        refreshPreview()

        val panel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(previewLabel)
            add(Box.createVerticalStrut(10))
            add(
                JPanel().apply {
                    layout = BoxLayout(this, BoxLayout.X_AXIS)
                    isOpaque = false
                    add(JLabel("+"))
                    add(Box.createHorizontalStrut(6))
                    add(hoursSpinner)
                    add(Box.createHorizontalStrut(6))
                    add(JLabel("hours"))
                    add(Box.createHorizontalStrut(10))
                    add(minuteCombo)
                    add(Box.createHorizontalStrut(6))
                    add(JLabel("minutes"))
                },
            )
            add(Box.createVerticalStrut(10))
            add(JLabel("TOTH = Top of the Hour"))
        }

        val result = JOptionPane.showConfirmDialog(
            this,
            panel,
            when (field) {
                ScheduleTimeField.START -> "Relative Start Time"
                ScheduleTimeField.FINISH -> "Relative Finish Time"
            },
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE,
        )
        if (result == JOptionPane.OK_OPTION) {
            applyRelativeScheduleTimeChange(field, currentSelection(), transport, state, snapshot)
        }
    }

    private fun applyRelativeScheduleTimeChange(
        field: ScheduleTimeField,
        selection: DesktopInputSupport.RelativeTimeSelection,
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
    ) {
        if (updatingForm || backgroundWorkInProgress || isScheduleInteractionSuppressed()) {
            return
        }

        val description = when (field) {
            ScheduleTimeField.START -> "Relative Start Time"
            ScheduleTimeField.FINISH -> "Relative Finish Time"
        }
        if (field == ScheduleTimeField.START) {
            val proposedStartTimeCompact = DesktopInputSupport.relativeTargetTimeCompact(
                baseCompact = displayedDeviceTimeCompact(),
                selection = selection,
            )
            chooseStartTimeFinishAdjustmentDuration(
                currentStartTimeCompact = snapshot.settings.startTimeCompact,
                currentFinishTimeCompact = snapshot.settings.finishTimeCompact,
                proposedStartTimeCompact = proposedStartTimeCompact,
                onCancel = {
                    restoreRelativeStartTimeEditor()
                },
            ) { choice ->
                if (choice.disablesEvent) {
                    clearRelativeScheduleDisplayOverrides()
                    disableEventViaStartTimeCommand(transport, state)
                    return@chooseStartTimeFinishAdjustmentDuration
                }
                val chosenStartDuration = choice.duration ?: return@chooseStartTimeFinishAdjustmentDuration
                chooseScheduleChangeDurationResolution(
                    currentDaysToRun = snapshot.settings.daysToRun,
                    proposedDuration = chosenStartDuration,
                    onCancel = {
                        restoreRelativeStartTimeEditor()
                    },
                ) { requestedDaysToRun, effectiveDuration ->
                    applyRelativeStartTimeChange(
                        selection = selection,
                        chosenDuration = effectiveDuration ?: chosenStartDuration,
                        transport = transport,
                        state = state,
                        preservedDaysToRun = requestedDaysToRun,
                    )
                }
            }
            return
        }
        val proposedFinishTimeCompact = DesktopInputSupport.relativeTargetTimeCompact(
            baseCompact = snapshot.settings.startTimeCompact,
            selection = selection,
        )
        val proposedDuration = DesktopInputSupport.validEventDuration(
            snapshot.settings.startTimeCompact,
            proposedFinishTimeCompact,
        )
        chooseScheduleChangeDurationResolution(
            currentDaysToRun = snapshot.settings.daysToRun,
            proposedDuration = proposedDuration,
            onCancel = {
                restoreRelativeFinishTimeEditor()
            },
        ) { requestedDaysToRun, effectiveDuration ->
            val effectiveSelection = if (effectiveDuration != null && effectiveDuration != proposedDuration) {
                DesktopInputSupport.relativeTimeSelectionForDuration(effectiveDuration)
            } else {
                selection
            }
            // The relative CLK F command would reset the day index while running.
            if (canEditRunningSchedule()) {
                val finish = DesktopInputSupport.relativeTargetTimeCompact(snapshot.settings.startTimeCompact, effectiveSelection)
                val request = ScheduleSubmitSupport.absoluteFinishEdit(
                    snapshot.settings.copy(currentTimeCompact = displayedDeviceTimeCompact()),
                    requireNotNull(finish), requestedDaysToRun, allowPastStart = true,
                )
                applyImmediateEdit(description, true, request.forceWriteKeys, sourceSnapshot = snapshot) { base ->
                    request.applyTo(EditableDeviceSettings.fromDeviceSettings(base))
                }
                return@chooseScheduleChangeDurationResolution
            }
            val commands = ScheduleSubmitSupport.relativeFinishCommands(
                offsetCommand = DesktopInputSupport.formatRelativeTimeCommand(effectiveSelection),
                preservedDaysToRun = requestedDaysToRun,
            )

            setCloneSessionTemplateLocked(false)
            showConnectionIndicator(
                ConnectionIndicatorState.SEARCHING,
                "Applying $description on ${currentConnectedPortPath.orEmpty()} and waiting for confirmation...",
            )
            runInBackground(
                "Applying $description...",
                operationSnapshot = state.snapshot,
                operationTransport = transport,
                eventChange = true,
            ) {
                setBusyProgress(0, 100, "Sending relative schedule command")
                val sentAtMs = System.currentTimeMillis()
                transport.sendCommands(commands)
                val responseLines = transport.readAvailableLines()
                val receivedAtMs = System.currentTimeMillis()
                extractDeviceError(responseLines)?.let { error ->
                    throw IllegalStateException(error)
                }

                val updatedState = if (responseLines.isNotEmpty()) {
                    DeviceSessionWorkflow.ingestReportLines(state, responseLines)
                } else {
                    state
                }

                val refreshed = DeviceSessionController.refreshFromDevice(
                    updatedState,
                    transport,
                    startEditing = true,
                    progress = { completed, total ->
                        setBusyProgressRange(20, 95, completed, total, commandProgressLabel(completed, total))
                    },
                )
                ScheduleSubmitSupport.requireSelectedDaysReadback(requestedDaysToRun, refreshed.linesReceived)
                setBusyProgress(97, 100, "Checking device time")
                val refreshClockSample = postLoadClockSample(transport, refreshed.state.snapshot)
                setBusyProgress(100, 100, "Done")
                val refreshedWithClock = mergeLoadResults(refreshed, refreshClockSample?.first)
                currentState = refreshedWithClock.state
                loadedSnapshot = refreshedWithClock.state.snapshot
                refreshedWithClock.state.snapshot?.let(::rememberCloneTemplateFrom)

                SwingUtilities.invokeLater {
                    relativeFinishDisplaySelectionOverride = effectiveSelection
                    refreshClockSample?.second?.let(::applyClockDisplayAnchor)
                    applySnapshotToForm(
                        refreshedWithClock.state.snapshot,
                        recalculateClockOffset = refreshClockSample == null,
                    )
                    updateCloneTemplateLabel(
                        "Clone template updated from current device.",
                        Color(0x0B, 0x3D, 0x91),
                    )
                    appendRelativeScheduleLog(
                        title = "Apply $description",
                        commands = commands,
                        sentAtMs = sentAtMs,
                        responseLines = responseLines,
                        receivedAtMs = receivedAtMs,
                        refreshResult = refreshedWithClock,
                    )
                    showConnectionIndicator(
                        ConnectionIndicatorState.CONNECTED,
                        "Applied $description on ${currentConnectedPortPath.orEmpty()}.",
                    )
                    setStatus("Applied $description.")
                }
            }
        }
    }

    private fun chooseStartTimeFinishAdjustmentDuration(
        currentStartTimeCompact: String?,
        currentFinishTimeCompact: String?,
        proposedStartTimeCompact: String?,
        onCancel: () -> Unit,
        onSelected: (StartTimeFinishAdjustmentChoice) -> Unit,
    ) {
        val plannedOptions = StartTimeAdjustmentPlanner.plan(
            currentStartTimeCompact = currentStartTimeCompact,
            currentFinishTimeCompact = currentFinishTimeCompact,
            proposedStartTimeCompact = proposedStartTimeCompact,
            defaultEventLengthMinutes = displayPreferences.defaultEventLengthMinutes,
        )
        if (plannedOptions.size == 1) {
            onSelected(plannedOptions.single().toDesktopStartTimeFinishAdjustmentChoice())
            return
        }
        if (startTimeFinishAdjustmentDialogOpen) {
            return
        }
        startTimeFinishAdjustmentDialogOpen = true
        val selectedDuration = try {
            val options = plannedOptions.map { it.toDesktopStartTimeFinishAdjustmentChoice() }
            showStartTimeFinishAdjustmentDialog(options)
        } finally {
            startTimeFinishAdjustmentDialogOpen = false
        }
        if (selectedDuration != null) {
            onSelected(selectedDuration)
        } else {
            onCancel()
        }
    }

    private fun showStartTimeFinishAdjustmentDialog(
        options: List<StartTimeFinishAdjustmentChoice>,
    ): StartTimeFinishAdjustmentChoice? {
        var selectedChoice: StartTimeFinishAdjustmentChoice? = null
        val dialog = JDialog(this, "Adjust Finish Time", true).apply {
            defaultCloseOperation = WindowConstants.DISPOSE_ON_CLOSE
            isResizable = false
        }

        val content = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(14, 14, 14, 14)
            add(JLabel("Choose desired event duration:").apply {
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(12))
            options.forEach { option ->
                add(
                    JButton(option.label).apply {
                        alignmentX = Component.LEFT_ALIGNMENT
                        maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                        addActionListener {
                            selectedChoice = option
                            dialog.dispose()
                        }
                    },
                )
                add(Box.createVerticalStrut(8))
            }
            add(
                JButton("Cancel").apply {
                    alignmentX = Component.LEFT_ALIGNMENT
                    maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                    addActionListener { dialog.dispose() }
                },
            )
        }

        dialog.contentPane.add(content)
        dialog.pack()
        dialog.setLocationRelativeTo(this)
        dialog.isVisible = true
        return selectedChoice
    }

    private fun StartTimeAdjustmentOption.toDesktopStartTimeFinishAdjustmentChoice(): StartTimeFinishAdjustmentChoice {
        return when (kind) {
            StartTimeAdjustmentOptionKind.KEEP_EXISTING_DURATION -> StartTimeFinishAdjustmentChoice(
                label = "Keep ${DesktopInputSupport.formatDurationCompact(duration!!)}",
                duration = duration,
            )
            StartTimeAdjustmentOptionKind.ADJUST_FOR_DEFAULT_DURATION -> StartTimeFinishAdjustmentChoice(
                label = "Adjust for ${DesktopInputSupport.formatDefaultEventLength(displayPreferences.defaultEventLengthMinutes)}",
                duration = duration,
            )
            StartTimeAdjustmentOptionKind.LEAVE_FINISH_UNCHANGED -> StartTimeFinishAdjustmentChoice(
                label = "Leave Finish unchanged (${DesktopInputSupport.formatDurationCompact(duration!!)})",
                duration = duration,
            )
            StartTimeAdjustmentOptionKind.DISABLE_EVENT -> StartTimeFinishAdjustmentChoice(
                label = "Disable Event",
                disablesEvent = true,
            )
        }
    }

    private fun chooseStartTimeDaysToRunHandling(
        currentDaysToRun: Int,
        onCancel: () -> Unit,
        onSelected: (StartTimeDaysToRunChoice) -> Unit,
    ) {
        val plan = StartTimeDaysToRunPlanner.plan(currentDaysToRun)
        if (plan.autoChoice != null) {
            runAfterModalUiSettles {
                onSelected(plan.autoChoice)
            }
            return
        }
        val selectedChoiceIndex = showStartTimeDaysToRunDialog(plan.options.map { it.label })
        if (selectedChoiceIndex != null) {
            runAfterModalUiSettles {
                onSelected(plan.options[selectedChoiceIndex].choice)
            }
        } else {
            runAfterModalUiSettles {
                onCancel()
            }
        }
    }

    private fun chooseMultiDayDurationGuardHandling(
        options: List<MultiDayDurationGuardOption>,
        onCancel: () -> Unit,
        onSelected: (MultiDayDurationGuardOption?) -> Unit,
    ) {
        if (options.isEmpty()) {
            onSelected(null)
            return
        }
        val selectedChoiceIndex = showMultiDayDurationGuardDialog(options)
        if (selectedChoiceIndex != null) {
            runAfterModalUiSettles {
                onSelected(options[selectedChoiceIndex])
            }
        } else {
            runAfterModalUiSettles {
                onCancel()
            }
        }
    }

    private fun resolveMultiDayDurationGuardForScheduleChange(
        currentDaysToRun: Int,
        daysChoice: StartTimeDaysToRunChoice,
        proposedDuration: Duration?,
        onCancel: () -> Unit,
        onResolved: (requestedDaysToRun: Int, resultingDuration: Duration?) -> Unit,
    ) {
        val options = ScheduleDurationGuardSupport.planForScheduleChange(
            currentDaysToRun = currentDaysToRun,
            daysChoice = daysChoice,
            proposedDuration = proposedDuration,
        )
        chooseMultiDayDurationGuardHandling(
            options = options,
            onCancel = onCancel,
        ) { option ->
            val resolution = ScheduleDurationGuardSupport.resolveScheduleChange(
                currentDaysToRun = currentDaysToRun,
                daysChoice = daysChoice,
                proposedDuration = proposedDuration,
                selectedOption = option,
            )
            onResolved(resolution.resultingDaysToRun, resolution.resultingDuration)
        }
    }

    private fun chooseScheduleChangeDurationResolution(
        currentDaysToRun: Int,
        proposedDuration: Duration?,
        onCancel: () -> Unit,
        onResolved: (requestedDaysToRun: Int, effectiveDuration: Duration?) -> Unit,
    ) {
        val selectedDevice = loadedSnapshot?.info
        chooseStartTimeDaysToRunHandling(
            currentDaysToRun = currentDaysToRun,
            onCancel = onCancel,
        ) { daysChoice ->
            resolveMultiDayDurationGuardForScheduleChange(
                currentDaysToRun = currentDaysToRun,
                daysChoice = daysChoice,
                proposedDuration = proposedDuration,
                onCancel = onCancel,
            ) { requestedDaysToRun, resolvedDuration ->
                if (!ScheduleSubmitSupport.sameDeviceForSchedule(selectedDevice, loadedSnapshot?.info)) {
                    JOptionPane.showMessageDialog(this, "Device changed. Review the schedule and select the days again.")
                    onCancel()
                    return@resolveMultiDayDurationGuardForScheduleChange
                }
                try {
                    onResolved(requestedDaysToRun, resolvedDuration ?: proposedDuration)
                } catch (error: IllegalArgumentException) {
                    clearRelativeScheduleDisplayOverrides()
                    applySnapshotToForm(loadedSnapshot, recalculateClockOffset = false)
                    JOptionPane.showMessageDialog(this, error.message, "Schedule", JOptionPane.WARNING_MESSAGE)
                }
            }
        }
    }

    private fun runAfterModalUiSettles(action: () -> Unit) {
        SwingUtilities.invokeLater {
            SwingUtilities.invokeLater {
                action()
            }
        }
    }

    private fun showStartTimeDaysToRunDialog(optionLabels: List<String>): Int? {
        var selectedChoiceIndex: Int? = null
        val dialog = JDialog(this, "Days To Run", true).apply {
            defaultCloseOperation = WindowConstants.DISPOSE_ON_CLOSE
            isResizable = false
        }
        startTimeDaysToRunDialogOpen = true

        val content = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(14, 14, 14, 14)
            add(JLabel("Choose Days To Run handling:").apply {
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(12))
            optionLabels.forEachIndexed { index, label ->
                add(
                    JButton(label).apply {
                        alignmentX = Component.LEFT_ALIGNMENT
                        maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                        addActionListener {
                            selectedChoiceIndex = index
                            dialog.dispose()
                        }
                    },
                )
                add(Box.createVerticalStrut(8))
            }
            add(
                JButton("Cancel").apply {
                    alignmentX = Component.LEFT_ALIGNMENT
                    maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                    addActionListener { dialog.dispose() }
                },
            )
        }

        dialog.contentPane.add(content)
        dialog.pack()
        dialog.setLocationRelativeTo(this)
        try {
            dialog.isVisible = true
        } finally {
            startTimeDaysToRunDialogOpen = false
        }
        return selectedChoiceIndex
    }

    private fun showMultiDayDurationGuardDialog(options: List<MultiDayDurationGuardOption>): Int? {
        var selectedChoiceIndex: Int? = null
        val dialog = JDialog(this, "Invalid Multi-Day Event", true).apply {
            defaultCloseOperation = WindowConstants.DISPOSE_ON_CLOSE
            isResizable = false
        }
        multiDayDurationGuardDialogOpen = true

        val content = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(14, 14, 14, 14)
            add(JLabel("Multi-day events must last less than 24 hours. Choose how to proceed:").apply {
                alignmentX = Component.LEFT_ALIGNMENT
            })
            add(Box.createVerticalStrut(12))
            options.forEachIndexed { index, option ->
                add(
                    JButton(option.label).apply {
                        alignmentX = Component.LEFT_ALIGNMENT
                        maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                        addActionListener {
                            selectedChoiceIndex = index
                            dialog.dispose()
                        }
                    },
                )
                add(Box.createVerticalStrut(8))
            }
            add(
                JButton("Cancel").apply {
                    alignmentX = Component.LEFT_ALIGNMENT
                    maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
                    addActionListener { dialog.dispose() }
                },
            )
        }

        dialog.contentPane.add(content)
        dialog.pack()
        dialog.setLocationRelativeTo(this)
        try {
            dialog.isVisible = true
        } finally {
            multiDayDurationGuardDialogOpen = false
        }
        return selectedChoiceIndex
    }

    private fun restoreDaysToRunEditor(daysToRun: Int) {
        daysField.value = daysToRun
        clearPendingImmediateEdit(daysField)
    }

    private fun disableEventViaStartTimeCommand(
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
    ) {
        if (updatingForm || backgroundWorkInProgress) {
            return
        }
        val description = "Disable Event"
        val commands = ScheduleSubmitSupport.disableEventCommands()
        setCloneSessionTemplateLocked(false)
        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Applying $description on ${currentConnectedPortPath.orEmpty()} and waiting for confirmation...",
        )
        runInBackground(
            "Applying $description...",
            operationSnapshot = state.snapshot,
            operationTransport = transport,
            eventChange = true,
        ) {
            setBusyProgress(0, 100, "Sending schedule command")
            val sentAtMs = System.currentTimeMillis()
            transport.sendCommands(commands)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = System.currentTimeMillis()
            extractDeviceError(responseLines)?.let { error ->
                throw IllegalStateException(error)
            }

            val updatedState = if (responseLines.isNotEmpty()) {
                DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            } else {
                state
            }

            val refreshed = DeviceSessionController.refreshFromDevice(
                updatedState,
                transport,
                startEditing = true,
                progress = { completed, total ->
                    setBusyProgressRange(20, 95, completed, total, commandProgressLabel(completed, total))
                },
            )
            setBusyProgress(97, 100, "Checking device time")
            val refreshClockSample = postLoadClockSample(transport, refreshed.state.snapshot)
            setBusyProgress(100, 100, "Done")
            val refreshedWithClock = mergeLoadResults(refreshed, refreshClockSample?.first)
            currentState = refreshedWithClock.state
            loadedSnapshot = refreshedWithClock.state.snapshot
            refreshedWithClock.state.snapshot?.let(::rememberCloneTemplateFrom)

            SwingUtilities.invokeLater {
                clearRelativeScheduleDisplayOverrides()
                refreshClockSample?.second?.let(::applyClockDisplayAnchor)
                applySnapshotToForm(
                    refreshedWithClock.state.snapshot,
                    recalculateClockOffset = refreshClockSample == null,
                )
                updateCloneTemplateLabel(
                    "Clone template updated from current device.",
                    Color(0x0B, 0x3D, 0x91),
                )
                appendRelativeScheduleLog(
                    title = description,
                    commands = commands,
                    sentAtMs = sentAtMs,
                    responseLines = responseLines,
                    receivedAtMs = receivedAtMs,
                    refreshResult = refreshedWithClock,
                )
                showConnectionIndicator(
                    ConnectionIndicatorState.CONNECTED,
                    "Applied $description on ${currentConnectedPortPath.orEmpty()}.",
                )
                setStatus("Event disabled.")
            }
        }
    }

    private fun currentFinishTimeCompactForStartAdjustment(originalFinishTimeCompact: String?): String? {
        if (displayPreferences.scheduleTimeInputMode != ScheduleTimeInputMode.ABSOLUTE) {
            return originalFinishTimeCompact
        }
        return runCatching {
            selectedDateTimeCompact(finishTimeSpinner, originalFinishTimeCompact)
        }.getOrDefault(originalFinishTimeCompact)
    }

    private fun restoreAbsoluteStartTimeEditor(startTimeCompact: String?) {
        clearPendingDateTimeCompact(startTimeSpinner)
        setDateTimeEditorValue(startTimeSpinner, startTimeStatusLabel, startTimeCompact)
        clearPendingImmediateEdit()
    }

    private fun restoreRelativeStartTimeEditor() {
        relativeStartDisplaySelectionOverride = null
        refreshScheduleTimeEditorPresentation(loadedSnapshot)
        clearPendingImmediateEdit()
    }

    private fun restoreAbsoluteFinishTimeEditor(finishTimeCompact: String?) {
        clearPendingDateTimeCompact(finishTimeSpinner)
        setDateTimeEditorValue(finishTimeSpinner, finishTimeStatusLabel, finishTimeCompact)
        clearPendingImmediateEdit()
    }

    private fun restoreRelativeFinishTimeEditor() {
        relativeFinishDisplaySelectionOverride = null
        refreshScheduleTimeEditorPresentation(loadedSnapshot)
        clearPendingImmediateEdit()
    }

    private fun applyRelativeStartTimeChange(
        selection: DesktopInputSupport.RelativeTimeSelection,
        chosenDuration: Duration,
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
        preservedDaysToRun: Int? = null,
    ) {
        val description = "Relative Start Time"
        val chosenFinishSelection = DesktopInputSupport.relativeTimeSelectionForDuration(chosenDuration)
        val commands = ScheduleSubmitSupport.relativeStartCommands(
            offsetCommand = DesktopInputSupport.formatRelativeTimeCommand(selection),
            finishOffsetCommand = DesktopInputSupport.formatRelativeDurationCommand(chosenDuration),
            preservedDaysToRun = preservedDaysToRun,
        )

        setCloneSessionTemplateLocked(false)
        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Applying $description on ${currentConnectedPortPath.orEmpty()} and waiting for confirmation...",
        )
        runInBackground(
            "Applying $description...",
            operationSnapshot = state.snapshot,
            operationTransport = transport,
            eventChange = true,
        ) {
            setBusyProgress(0, 100, "Sending relative schedule command")
            val sentAtMs = System.currentTimeMillis()
            transport.sendCommands(commands)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = System.currentTimeMillis()
            extractDeviceError(responseLines)?.let { error ->
                throw IllegalStateException(error)
            }

            val updatedState = if (responseLines.isNotEmpty()) {
                DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            } else {
                state
            }

            val refreshed = DeviceSessionController.refreshFromDevice(
                updatedState,
                transport,
                startEditing = true,
                progress = { completed, total ->
                    setBusyProgressRange(20, 95, completed, total, commandProgressLabel(completed, total))
                },
            )
            ScheduleSubmitSupport.requireSelectedDaysReadback(preservedDaysToRun, refreshed.linesReceived)
            setBusyProgress(97, 100, "Checking device time")
            val refreshClockSample = postLoadClockSample(transport, refreshed.state.snapshot)
            setBusyProgress(100, 100, "Done")
            val refreshedWithClock = mergeLoadResults(refreshed, refreshClockSample?.first)
            currentState = refreshedWithClock.state
            loadedSnapshot = refreshedWithClock.state.snapshot
            refreshedWithClock.state.snapshot?.let(::rememberCloneTemplateFrom)

            SwingUtilities.invokeLater {
                relativeStartDisplaySelectionOverride = selection
                relativeFinishDisplaySelectionOverride = chosenFinishSelection
                refreshClockSample?.second?.let(::applyClockDisplayAnchor)
                applySnapshotToForm(
                    refreshedWithClock.state.snapshot,
                    recalculateClockOffset = refreshClockSample == null,
                )
                updateCloneTemplateLabel(
                    "Clone template updated from current device.",
                    Color(0x0B, 0x3D, 0x91),
                )
                appendRelativeScheduleLog(
                    title = "Apply $description",
                    commands = commands,
                    sentAtMs = sentAtMs,
                    responseLines = responseLines,
                    receivedAtMs = receivedAtMs,
                    refreshResult = refreshedWithClock,
                )
                showConnectionIndicator(
                    ConnectionIndicatorState.CONNECTED,
                    "Applied $description on ${currentConnectedPortPath.orEmpty()}.",
                )
                setStatus("Applied $description.")
            }
        }
    }

    private fun appendRelativeScheduleLog(
        title: String,
        commands: List<String>,
        sentAtMs: Long,
        responseLines: List<String>,
        receivedAtMs: Long,
        refreshResult: DeviceLoadResult,
        reloadMessage: String = "Reloaded settings after relative schedule change.",
    ) {
        appendLog(title, buildList {
            refreshResult.state.snapshot?.settings?.let { settings ->
                addAll(SchedulePresentation.scheduleLines(settings).map { DesktopLogEntry(it, DesktopLogCategory.DEVICE) })
            }
            commands.forEach { command ->
                add(DesktopLogEntry("TX $command", DesktopLogCategory.SERIAL, sentAtMs))
            }
            responseLines.forEach { line ->
                add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, receivedAtMs))
            }
            refreshResult.traceEntries.forEach { entry ->
                add(
                    DesktopLogEntry(
                        message = "${entry.direction.label} ${entry.payload}",
                        category = DesktopLogCategory.SERIAL,
                        timestampMs = entry.timestampMs,
                    ),
                )
            }
            add(
                DesktopLogEntry(
                    message = reloadMessage,
                    category = DesktopLogCategory.APP,
                ),
            )
        })
    }

    private fun extractDeviceError(responseLines: List<String>): String? {
        return responseLines.firstOrNull { it.contains("* Err:") }?.removePrefix("* ")?.trim()
    }

    private fun applySnapshotToForm(snapshot: DeviceSnapshot?, recalculateClockOffset: Boolean = true) {
        clearPendingImmediateEdit()
        if (snapshot == null) {
            updateHardwareFaultWarning(null)
            updateProductSectionTitles(null)
            clearFormForUnread()
            return
        }

        updateProductSectionTitles(snapshot)
        updateHardwareFaultWarning(snapshot)
        val settings = snapshot.settings
        val timedSettings = snapshot.settings
        val frequencies = FrequencySupport.describeFrequencies(settings)
        val stationIdEditingSupported = snapshot.capabilities.supportsStationIdEditing
        val eventTypeEditingSupported = snapshot.capabilities.supportsEventTypeEditing
        val foxRoleEditingSupported = snapshot.capabilities.supportsFoxRoleEditing
        val idCodeSpeedEditingSupported = snapshot.capabilities.supportsIdCodeSpeedEditing
        val dtmfPasswordEditingSupported = snapshot.capabilities.supportsDtmfPasswordEditing
        val amToneEditingSupported = snapshot.capabilities.supportsAmToneEditing
        val pttResetEditingSupported = snapshot.capabilities.supportsPttResetEditing
        val temperatureCalibrationEditingSupported = snapshot.capabilities.supportsTemperatureCalibrationEditing
        val schedulingSupported = snapshot.capabilities.supportsScheduling
        val daysToRunSupported = snapshot.capabilities.supportsDaysToRun
        val patternEditingSupported = snapshot.capabilities.supportsPatternEditing
        val frequencyProfilesSupported = snapshot.capabilities.supportsFrequencyProfiles
        val externalBatteryControlSupported = snapshot.capabilities.supportsExternalBatteryControl
        val temperatureReadbackSupported = snapshot.capabilities.supportsTemperatureReadback
        val extendedTemperatureReadbackSupported = snapshot.capabilities.supportsExtendedTemperatureReadback
        updatingForm = true
        try {
            val arduconRole = EventProfileSupport.arduconFoxRoleForDesignator(settings.arduconFoxRoleCode)
            stationIdField.text = timedSettings.stationId
            syncEventTypeOptions(timedSettings.eventType, snapshot)
            eventTypeCombo.selectedItem = timedSettings.eventType
            setInformationalFieldText(
                arduconEventTypeField,
                formatEventTypeLabel(timedSettings.eventType),
                unreadPlaceholder = false,
            )
            syncFoxRoleOptions(settings.eventType, settings.foxRole, arduconRole)
            patternTextField.text = arduconRole?.morsePatternSent
                ?: DesktopInputSupport.displayPatternText(
                    eventType = settings.eventType,
                    foxRole = settings.foxRole,
                    storedPatternText = settings.patternText,
                )
            updatePatternTextEditability(settings.eventType, settings.foxRole, !backgroundWorkInProgress)
            idSpeedField.selectedItem = DesktopInputSupport.formatCodeSpeedWpm(timedSettings.idCodeSpeedWpm)
            devicePatternSpeedField.selectedItem = DesktopInputSupport.formatCodeSpeedWpm(settings.patternCodeSpeedWpm)
            timedPatternSpeedField.selectedItem = DesktopInputSupport.formatCodeSpeedWpm(settings.patternCodeSpeedWpm)
            setDateTimeEditorValue(startTimeSpinner, startTimeStatusLabel, timedSettings.startTimeCompact)
            setDateTimeEditorValue(finishTimeSpinner, finishTimeStatusLabel, timedSettings.finishTimeCompact)
            applyDateTimeEditorCapability(startTimeSpinner, schedulingSupported)
            applyDateTimeEditorCapability(finishTimeSpinner, schedulingSupported)
            refreshScheduleTimeEditorPresentation(snapshot)
            daysField.isEnabled = schedulingSupported && daysToRunSupported
            updateDaysToRunDisplay(snapshot)
            if (frequencyProfilesSupported) {
                setInformationalFieldText(currentFrequencyField, formatFrequencyForDisplay(frequencies.currentFrequencyHz), unreadPlaceholder = false)
                setInformationalFieldText(currentBankField, frequencies.currentBankId?.label ?: "Unknown", unreadPlaceholder = false)
                setFrequencySpinnerValue(frequency1Field, timedSettings.lowFrequencyHz)
                setFrequencySpinnerValue(frequency2Field, timedSettings.mediumFrequencyHz)
                setFrequencySpinnerValue(frequency3Field, timedSettings.highFrequencyHz)
                setFrequencySpinnerValue(frequencyBField, timedSettings.beaconFrequencyHz)
            } else {
                setInformationalFieldText(currentFrequencyField, "Not supported", unreadPlaceholder = false)
                setInformationalFieldText(currentBankField, "Not supported", unreadPlaceholder = false)
                clearFrequencySpinner(frequency1Field)
                clearFrequencySpinner(frequency2Field)
                clearFrequencySpinner(frequency3Field)
                clearFrequencySpinner(frequencyBField)
            }
            updateTimedEventFrequencyVisibility(timedSettings.eventType)
            updatePatternSpeedVisibility(settings.eventType)
            dtmfPasswordField.text = settings.dtmfPassword.orEmpty()
            amToneField.selectedItem = formatAmToneSetting(settings.amToneFrequency)
            pttResetField.selectedItem = formatPttResetSetting(settings.pttResetSetting)
            if (externalBatteryControlSupported) {
                batteryThresholdField.selectedItem = settings.lowBatteryThresholdVolts?.let { "%.1f V".format(it) }
                batteryModeCombo.selectedItem = settings.externalBatteryControlMode ?: ExternalBatteryControlMode.OFF
            } else {
                batteryThresholdField.selectedItem = null
                batteryModeCombo.selectedItem = null
            }
            updateTransmissionsField(settings.transmissionsEnabled)
            updateUnsupportedCapabilityHints(
                stationIdEditingSupported = stationIdEditingSupported,
                eventTypeEditingSupported = eventTypeEditingSupported,
                foxRoleEditingSupported = foxRoleEditingSupported,
                idCodeSpeedEditingSupported = idCodeSpeedEditingSupported,
                dtmfPasswordEditingSupported = dtmfPasswordEditingSupported,
                amToneEditingSupported = amToneEditingSupported,
                pttResetEditingSupported = pttResetEditingSupported,
                temperatureCalibrationEditingSupported = temperatureCalibrationEditingSupported,
                patternEditingSupported = patternEditingSupported,
                frequencyProfilesSupported = frequencyProfilesSupported,
                externalBatteryControlSupported = externalBatteryControlSupported,
            )
            updateDeviceDataVisibility(snapshot)
            setInformationalFieldText(
                rfFrequencyCalibrationField,
                RfFrequencyCalibrationSupport.format(
                    correctionPpb = snapshot.info.rfFrequencyCalibrationPpb,
                    operatingFrequencyHz = snapshot.settings.defaultFrequencyHz,
                    supported = snapshot.capabilities.supportsRfFrequencyCalibrationReadback,
                ),
                unreadPlaceholder = false,
            )
            setInformationalFieldText(versionInfoField, DesktopInputSupport.formatReportedVersion(
                softwareVersion = snapshot.info.softwareVersion,
                hardwareBuild = snapshot.info.hardwareBuild,
                bootloaderVersion = snapshot.info.bootloaderVersion,
                bootloaderProtocolVersion = snapshot.info.bootloaderProtocolVersion,
                bootloaderProtocol = snapshot.info.bootloaderProtocol,
            ), unreadPlaceholder = false)
            setInformationalFieldText(internalBatteryField, DesktopInputSupport.formatVoltageOrWaiting(snapshot.status.internalBatteryVolts), unreadPlaceholder = false)
            setInformationalFieldText(externalBatteryField, DesktopInputSupport.formatVoltageOrWaiting(snapshot.status.externalBatteryVolts), unreadPlaceholder = false)
            updateTemperatureRow(
                rowLabel = maximumEverTemperatureRowLabel,
                field = maximumEverTemperatureField,
                temperatureC = snapshot.status.maximumEverTemperatureC,
                supported = extendedTemperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = maximumTemperatureRowLabel,
                field = maximumTemperatureField,
                temperatureC = snapshot.status.maximumTemperatureC,
                supported = temperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = currentTemperatureRowLabel,
                field = currentTemperatureField,
                temperatureC = snapshot.status.temperatureC,
                supported = temperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = minimumTemperatureRowLabel,
                field = minimumTemperatureField,
                temperatureC = snapshot.status.minimumTemperatureC,
                supported = temperatureReadbackSupported,
            )
            setInformationalFieldText(
                thermalShutdownThresholdField,
                formatThermalShutdownThreshold(snapshot),
                unreadPlaceholder = false,
            )
            thermalShutdownThresholdRowLabel.foreground = defaultRowLabelForeground
            thermalShutdownThresholdField.foreground = defaultInformationalFieldForeground
            setInformationalFieldText(
                temperatureCalibrationField,
                TemperatureCalibrationSupport.format(settings.temperatureCalibration),
                unreadPlaceholder = false,
            )
            temperatureCalibrationRowLabel.foreground = defaultRowLabelForeground
            temperatureCalibrationField.foreground = defaultInformationalFieldForeground
            updateThermalHeadlineWarning(snapshot.status.temperatureC)
            if (recalculateClockOffset) {
                updateDeviceClockOffset(settings.currentTimeCompact)
            }
            updateDisplayedClockFields()
            updateWritableControlAvailability(backgroundWorkInProgress)
            updateAdvancedMenuItems()
        } finally {
            updatingForm = false
        }
        currentConnectedPortPath?.let(::maybeOfferAutomaticFirmwareUpdate)
    }

    private fun refreshLiveDeviceDataFields(snapshot: DeviceSnapshot?) {
        if (snapshot == null) {
            return
        }
        val temperatureReadbackSupported = snapshot.capabilities.supportsTemperatureReadback
        val extendedTemperatureReadbackSupported = snapshot.capabilities.supportsExtendedTemperatureReadback
        updateDeviceDataVisibility(snapshot)
        updatingForm = true
        try {
            setInformationalFieldText(
                internalBatteryField,
                DesktopInputSupport.formatVoltageOrWaiting(snapshot.status.internalBatteryVolts),
                unreadPlaceholder = false,
            )
            setInformationalFieldText(
                externalBatteryField,
                DesktopInputSupport.formatVoltageOrWaiting(snapshot.status.externalBatteryVolts),
                unreadPlaceholder = false,
            )
            updateTemperatureRow(
                rowLabel = maximumEverTemperatureRowLabel,
                field = maximumEverTemperatureField,
                temperatureC = snapshot.status.maximumEverTemperatureC,
                supported = extendedTemperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = maximumTemperatureRowLabel,
                field = maximumTemperatureField,
                temperatureC = snapshot.status.maximumTemperatureC,
                supported = temperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = currentTemperatureRowLabel,
                field = currentTemperatureField,
                temperatureC = snapshot.status.temperatureC,
                supported = temperatureReadbackSupported,
            )
            updateTemperatureRow(
                rowLabel = minimumTemperatureRowLabel,
                field = minimumTemperatureField,
                temperatureC = snapshot.status.minimumTemperatureC,
                supported = temperatureReadbackSupported,
            )
            setInformationalFieldText(
                thermalShutdownThresholdField,
                formatThermalShutdownThreshold(snapshot),
                unreadPlaceholder = false,
            )
            thermalShutdownThresholdRowLabel.foreground = defaultRowLabelForeground
            thermalShutdownThresholdField.foreground = defaultInformationalFieldForeground
            setInformationalFieldText(
                temperatureCalibrationField,
                TemperatureCalibrationSupport.format(snapshot.settings.temperatureCalibration),
                unreadPlaceholder = false,
            )
            temperatureCalibrationRowLabel.foreground = defaultRowLabelForeground
            temperatureCalibrationField.foreground = defaultInformationalFieldForeground
            updateThermalHeadlineWarning(snapshot.status.temperatureC)
            updateWritableControlAvailability(backgroundWorkInProgress)
        } finally {
            updatingForm = false
        }
    }

    private fun formatThermalShutdownThreshold(snapshot: DeviceSnapshot): String {
        if (!snapshot.capabilities.supportsExtendedTemperatureReadback) {
            return "Not supported"
        }
        val formattedThreshold = DesktopInputSupport.formatTemperatureOrWaiting(
            snapshot.status.thermalShutdownThresholdC,
            displayPreferences.temperatureDisplayUnit,
        )
        return if (snapshot.capabilities.supportsThermalShutdownMode) {
            when (snapshot.status.thermalShutdownEnabled) {
                true -> "Enabled at $formattedThreshold"
                false -> "Disabled"
                null -> "Not read"
            }
        } else {
            formattedThreshold
        }
    }

    private fun updateDeviceDataVisibility(snapshot: DeviceSnapshot?) {
        val isArducon = snapshot?.info?.productName.equals("Arducon", ignoreCase = true)
        internalBatteryRowLabel.isVisible = !isArducon
        internalBatteryField.isVisible = !isArducon
        minimumTemperatureRowLabel.isVisible = !isArducon
        minimumTemperatureField.isVisible = !isArducon
        temperatureCalibrationRowLabel.isVisible = isArducon
        temperatureCalibrationField.isVisible = isArducon
        rfFrequencyCalibrationRowLabel.isVisible = !isArducon
        rfFrequencyCalibrationField.isVisible = !isArducon
        revalidate()
        repaint()
    }

    private fun updateTransmissionsField(isEnabled: Boolean) {
        val showWarning = !isEnabled
        transmissionsRowLabel.isVisible = showWarning
        transmissionsField.isVisible = showWarning
        transmissionsRowLabel.foreground = if (showWarning) alertForeground else defaultInformationalFieldForeground
        setInformationalFieldText(
            transmissionsField,
            if (showWarning) "Transmissions disabled" else "",
            unreadPlaceholder = false,
            alert = showWarning,
        )
    }

    private fun updateUnsupportedCapabilityHints(
        stationIdEditingSupported: Boolean,
        eventTypeEditingSupported: Boolean,
        foxRoleEditingSupported: Boolean,
        idCodeSpeedEditingSupported: Boolean,
        dtmfPasswordEditingSupported: Boolean,
        amToneEditingSupported: Boolean,
        pttResetEditingSupported: Boolean,
        temperatureCalibrationEditingSupported: Boolean,
        patternEditingSupported: Boolean,
        frequencyProfilesSupported: Boolean,
        externalBatteryControlSupported: Boolean,
    ) {
        setUnsupportedCapabilityHint(
            stationIdField,
            stationIdEditingSupported,
            "This device does not support Station ID editing in SerialSlinger.",
        )

        val patternTooltip = "This device does not support pattern editing in SerialSlinger."
        setUnsupportedCapabilityHint(eventTypeCombo, eventTypeEditingSupported, "This device does not support Event Type editing in SerialSlinger.")
        setUnsupportedCapabilityHint(foxRoleCombo, foxRoleEditingSupported, "This device does not support Fox Role editing in SerialSlinger.")
        setUnsupportedCapabilityHint(dtmfPasswordField, dtmfPasswordEditingSupported, "This device does not support DTMF Password editing in SerialSlinger.")
        setUnsupportedCapabilityHint(amToneField, amToneEditingSupported, "This device does not support AM Tone editing in SerialSlinger.")
        setUnsupportedCapabilityHint(pttResetField, pttResetEditingSupported, "This device does not support PTT Reset editing in SerialSlinger.")
        setUnsupportedCapabilityHint(
            temperatureCalibrationField,
            temperatureCalibrationEditingSupported,
            "This device does not support Temperature Calibration editing in SerialSlinger.",
        )
        setUnsupportedCapabilityHint(patternTextField, patternEditingSupported, patternTooltip)
        setUnsupportedCapabilityHint(idSpeedField, idCodeSpeedEditingSupported, "This device does not support ID Speed editing in SerialSlinger.")
        setUnsupportedCapabilityHint(devicePatternSpeedField, patternEditingSupported, patternTooltip)
        setUnsupportedCapabilityHint(timedPatternSpeedField, patternEditingSupported, patternTooltip)

        val frequencyTooltip = "This device does not support frequency editing in SerialSlinger."
        listOf(
            currentFrequencyRowLabel,
            currentBankRowLabel,
            frequency1Label,
            frequency2Label,
            frequency3Label,
            frequencyBLabel,
        ).forEach { it.isEnabled = frequencyProfilesSupported }
        setUnsupportedCapabilityHint(currentFrequencyField, frequencyProfilesSupported, frequencyTooltip)
        setUnsupportedCapabilityHint(currentBankField, frequencyProfilesSupported, frequencyTooltip)
        setUnsupportedCapabilityHint(frequency1Field, frequencyProfilesSupported, frequencyTooltip)
        setUnsupportedCapabilityHint(frequency2Field, frequencyProfilesSupported, frequencyTooltip)
        setUnsupportedCapabilityHint(frequency3Field, frequencyProfilesSupported, frequencyTooltip)
        setUnsupportedCapabilityHint(frequencyBField, frequencyProfilesSupported, frequencyTooltip)

        val batteryTooltip = "This device does not support external battery control in SerialSlinger."
        setUnsupportedCapabilityHint(batteryThresholdField, externalBatteryControlSupported, batteryTooltip)
        setUnsupportedCapabilityHint(batteryModeCombo, externalBatteryControlSupported, batteryTooltip)
    }

    private fun setUnsupportedCapabilityHint(component: JComponent, supported: Boolean, unsupportedTooltip: String) {
        component.toolTipText = if (supported) null else unsupportedTooltip
    }

    private fun syncFoxRoleOptions(
        eventType: EventType,
        selectedRole: FoxRole?,
        selectedArduconRole: ArduconFoxRole? = null,
    ) {
        if (loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            val options = EventProfileSupport.arduconFoxRoles
            foxRoleCombo.model = DefaultComboBoxModel(options.toTypedArray<Any>())
            foxRoleCombo.selectedItem = selectedArduconRole ?: options.firstOrNull()
            return
        }
        val options = DesktopInputSupport.foxRoleOptions(eventType)
        val model = DefaultComboBoxModel(options.toTypedArray<Any>())
        foxRoleCombo.model = model
        foxRoleCombo.selectedItem = selectedRole?.takeIf { it in options } ?: options.firstOrNull()
    }

    private fun syncEventTypeOptions(
        eventType: EventType,
        snapshot: DeviceSnapshot,
    ) {
        val selectableTypes = DesktopInputSupport.selectableEventTypes()
        val options =
            if (!snapshot.capabilities.supportsEventTypeEditing && eventType !in selectableTypes) {
                listOf(eventType) + selectableTypes
            } else {
                selectableTypes
            }
        eventTypeCombo.model = DefaultComboBoxModel(options.toTypedArray())
    }

    private fun updateTimedEventFrequencyVisibility(eventType: EventType) {
        val visibility = DesktopInputSupport.timedEventFrequencyVisibility(eventType)
        val frequencyProfilesSupported = loadedSnapshot?.capabilities?.supportsFrequencyProfiles != false &&
            !(loadedSnapshot == null && selectedDeviceMode() == DeviceMode.ARDUCON)
        frequency1Label.isVisible = frequencyProfilesSupported && visibility.showFrequency1
        frequency1Field.isVisible = frequencyProfilesSupported && visibility.showFrequency1
        frequency2Label.isVisible = frequencyProfilesSupported && visibility.showFrequency2
        frequency2Field.isVisible = frequencyProfilesSupported && visibility.showFrequency2
        frequency3Label.isVisible = frequencyProfilesSupported && visibility.showFrequency3
        frequency3Field.isVisible = frequencyProfilesSupported && visibility.showFrequency3
        frequencyBLabel.isVisible = frequencyProfilesSupported && visibility.showFrequencyB
        frequencyBField.isVisible = frequencyProfilesSupported && visibility.showFrequencyB
        revalidate()
        repaint()
    }

    private fun updatePatternSpeedVisibility(eventType: EventType) {
        if (loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            devicePatternSpeedLabel.isVisible = false
            devicePatternSpeedField.isVisible = false
            timedPatternSpeedLabel.isVisible = false
            timedPatternSpeedField.isVisible = false
            revalidate()
            repaint()
            return
        }
        val timedEventOwned = DesktopInputSupport.patternSpeedBelongsToTimedEventSettings(eventType)
        devicePatternSpeedLabel.isVisible = !timedEventOwned
        devicePatternSpeedField.isVisible = !timedEventOwned
        timedPatternSpeedLabel.isVisible = timedEventOwned
        timedPatternSpeedField.isVisible = timedEventOwned
        revalidate()
        repaint()
    }

    private fun displayedTimedEventSettings(snapshot: DeviceSnapshot): DeviceSettings {
        return snapshot.settings
    }

    private fun rememberCloneTemplateFrom(sourceSnapshot: DeviceSnapshot) {
        rememberCloneTemplateFrom(sourceSnapshot.settings)
        cloneTemplateDaysRemaining = sourceSnapshot.status.daysRemaining
        cloneTemplateSourceProductName = sourceSnapshot.info.productName
    }

    private fun replaceCloneTemplateFrom(sourceSnapshot: DeviceSnapshot) {
        // Replace the entire template, including the source clock and Arducon tone.
        // A merge would retain fields from the previously saved race.
        cloneTemplateSettings = sourceSnapshot.settings
        cloneTemplateDaysRemaining = sourceSnapshot.status.daysRemaining
        cloneTemplateSourceProductName = sourceSnapshot.info.productName
        cloneTemplateSourceDeviceUniqueId = sourceSnapshot.info.deviceUniqueId
    }

    private fun rememberCloneTemplateFrom(sourceSettings: DeviceSettings) {
        val existingTemplate = cloneTemplateSettings
        cloneTemplateSettings = if (existingTemplate == null) {
            sourceSettings
        } else {
            existingTemplate.copy(
                stationId = sourceSettings.stationId,
                eventType = sourceSettings.eventType,
                foxRole = sourceSettings.foxRole,
                arduconFoxRoleCode = sourceSettings.arduconFoxRoleCode,
                idCodeSpeedWpm = sourceSettings.idCodeSpeedWpm,
                patternCodeSpeedWpm = sourceSettings.patternCodeSpeedWpm,
                startTimeCompact = sourceSettings.startTimeCompact,
                finishTimeCompact = sourceSettings.finishTimeCompact,
                daysToRun = sourceSettings.daysToRun,
                lowFrequencyHz = sourceSettings.lowFrequencyHz,
                mediumFrequencyHz = sourceSettings.mediumFrequencyHz,
                highFrequencyHz = sourceSettings.highFrequencyHz,
                beaconFrequencyHz = sourceSettings.beaconFrequencyHz,
            )
        }
    }

    private fun updateCloneTemplateLabel(
        message: String,
        foreground: Color = Color(0x55, 0x65, 0x73),
    ) {
        cloneTemplateLabel.text = message
        cloneTemplateLabel.foreground = foreground
    }

    private fun cloneTemplateAttachedDeviceStateMessage(): String {
        return cloneWorkflowPresentation().templateSummary.orEmpty()
    }

    private fun cloneTemplateCloningInProgressMessage(): String {
        return "Clone in progress. Display will update after the attached device refresh completes."
    }

    private fun currentConnectedTimedSettings(): DeviceSettings {
        return (loadedSnapshot ?: error("No device snapshot is loaded.")).settings
    }

    private fun hasDifferentTimedEventSettings(
        currentSettings: DeviceSettings?,
        displayedSettings: DeviceSettings,
    ): Boolean {
        val current = currentSettings ?: return false
        return current.stationId != displayedSettings.stationId ||
            current.eventType != displayedSettings.eventType ||
            current.idCodeSpeedWpm != displayedSettings.idCodeSpeedWpm ||
            cloneTemplatePatternSpeedFor(current) != cloneTemplatePatternSpeedFor(displayedSettings) ||
            current.startTimeCompact != displayedSettings.startTimeCompact ||
            current.finishTimeCompact != displayedSettings.finishTimeCompact ||
            current.daysToRun != displayedSettings.daysToRun ||
            current.lowFrequencyHz != displayedSettings.lowFrequencyHz ||
            current.mediumFrequencyHz != displayedSettings.mediumFrequencyHz ||
            current.highFrequencyHz != displayedSettings.highFrequencyHz ||
            current.beaconFrequencyHz != displayedSettings.beaconFrequencyHz
    }

    private fun appendLoadLog(result: DeviceLoadResult) {
        appendLoadLog(title = "Load", result = result)
    }

    private fun appendLoadLog(
        title: String,
        result: DeviceLoadResult,
        leadEntries: List<DesktopLogEntry> = emptyList(),
    ) {
        val entries = buildList {
            addAll(leadEntries)
            addAll(traceEntriesToLogEntries(result.traceEntries))
            add(
                DesktopLogEntry(
                    message =
                        "Device settings loaded. " +
                            "Accepted ${DesktopLoadValidationSupport.settingsOrStatusResponseCount(result)} settings/status response(s).",
                    category = DesktopLogCategory.DEVICE,
                    timestampMs = latestTraceTimestamp(result.traceEntries),
                ),
            )
        }
        appendLog(title, entries)
    }

    private fun appendFirmwareCloneLog(
        title: String,
        writePlan: WritePlan,
        targetRefreshResult: DeviceLoadResult,
        firmwareTraceEntries: List<SerialTraceEntry>,
        refreshResult: DeviceLoadResult,
        comparedFieldKeys: List<SettingKey>,
        checksum: Long?,
        clockReadback: CloneClockReadback,
        syncResult: TimeSyncOperationResult? = null,
    ) {
        val entries = mutableListOf<DesktopLogEntry>()
        entries += DesktopLogEntry(
            message = "Refreshing attached device snapshot before comparing clone settings.",
            category = DesktopLogCategory.APP,
            timestampMs = targetRefreshResult.traceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
        )
        entries += traceEntriesToLogEntries(targetRefreshResult.traceEntries, suffix = "(target)")
        entries += DesktopLogEntry(
            message = buildString {
                append("Using firmware MAS P clone protocol")
                if (checksum != null) {
                    append(" with checksum $checksum")
                }
                append(".")
            },
            category = DesktopLogCategory.APP,
            timestampMs = firmwareTraceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
        )
        entries += traceEntriesToLogEntries(firmwareTraceEntries)
        entries += DesktopLogEntry(
            message = "Refreshing device snapshot after clone.",
            category = DesktopLogCategory.APP,
            timestampMs = refreshResult.traceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
        )
        entries += traceEntriesToLogEntries(refreshResult.traceEntries, suffix = "(refresh)")
        entries += clockReadback.summaryLines.map { DesktopLogEntry(it, DesktopLogCategory.APP) }
        syncResult?.let { sync ->
            entries += buildSyncLogEntries(sync.attempts, sync.latencySamples)
        }
        entries += buildWriteSummaryEntries(
            writePlan = writePlan,
            comparedFieldKeys = comparedFieldKeys,
            changedFieldKeys = writePlan.changes.map { it.fieldKey },
            timestampMs = latestTimestamp(
                refreshResult.traceEntries,
                firmwareTraceEntries,
                targetRefreshResult.traceEntries,
            ),
        )
        appendLog(title, entries)
    }

    private fun chooseFirmwareUpdatePackageForSelectedProduct() {
        when (selectedDeviceMode()) {
            DeviceMode.SIGNALSLINGER -> chooseSignalSlingerUpdatePackage()
            DeviceMode.ARDUCON -> chooseArduconUpdatePackage()
        }
    }

    private fun chooseSignalSlingerUpdatePackage() {
        val portPath = currentConnectedPortPath ?: selectedProbe()?.portInfo?.systemPortPath
        if (portPath.isNullOrBlank()) {
            JOptionPane.showMessageDialog(this, "Connect SignalSlinger to the USB port before starting an update.")
            return
        }

        val sourceChoice = JOptionPane.showOptionDialog(
            this,
            "Choose the update package.",
            "Update SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            arrayOf("Choose Local File", "Download Latest", "Download Version", "Cancel"),
            "Choose Local File",
        )
        if (sourceChoice == 3 || sourceChoice == JOptionPane.CLOSED_OPTION) {
            return
        }
        when (sourceChoice) {
            1 -> {
                updateSignalSlingerFromLatestGitHubRelease(
                    portPath = portPath,
                    recoverAlreadyWaiting = false,
                    overrideBoard = null,
                )
            }
            2 -> {
                val version = chooseSignalSlingerGitHubReleaseVersion() ?: return
                updateSignalSlingerFromGitHubReleaseVersion(
                    portPath = portPath,
                    recoverAlreadyWaiting = false,
                    overrideBoard = null,
                    requestedVersion = version,
                )
            }
            else -> {
                val chooser = JFileChooser().apply {
                    dialogTitle = "Update SignalSlinger"
                    fileSelectionMode = JFileChooser.FILES_ONLY
                    isFileHidingEnabled = false
                    currentDirectory = desktopSignalSlingerReleaseCacheDirectory()
                    fileFilter = FileNameExtensionFilter("SignalSlinger release info (*.json)", "json")
                }
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return
                }
                updateSignalSlingerFromReleaseInfo(
                    portPath = portPath,
                    manifestFile = chooser.selectedFile,
                    recoverAlreadyWaiting = false,
                    allowAppHardwareMismatch = false,
                )
            }
        }
    }

    private fun chooseSignalSlingerRecoveryUpdatePackage() {
        val portPath = chooseSignalSlingerRecoveryPort() ?: return
        val board = chooseSignalSlingerRecoveryBoard() ?: return
        val sourceChoice = JOptionPane.showOptionDialog(
            this,
            "SignalSlinger does not need to respond as an application for this recovery path.\n\n" +
                "SerialSlinger will connect directly to the resident bootloader on $portPath using a $board package.",
            "Recovery Update SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            arrayOf("Download Latest", "Choose Local File", "Download Version", "Cancel"),
            "Download Latest",
        )
        when (sourceChoice) {
            0 -> {
                updateSignalSlingerFromLatestGitHubRelease(
                    portPath = portPath,
                    recoverAlreadyWaiting = true,
                    overrideBoard = board,
                )
            }
            1 -> {
                val boardDirectory = File(desktopSignalSlingerReleaseCacheDirectory(), board)
                val chooser = JFileChooser().apply {
                    dialogTitle = "Recovery Update SignalSlinger"
                    fileSelectionMode = JFileChooser.FILES_ONLY
                    isFileHidingEnabled = false
                    currentDirectory = boardDirectory.takeIf(File::isDirectory) ?: desktopSignalSlingerReleaseCacheDirectory()
                    fileFilter = FileNameExtensionFilter("SignalSlinger release info (*.json)", "json")
                }
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return
                }
                val manifestFile = chooser.selectedFile
                val release =
                    runCatching {
                        require(manifestFile.isFile) {
                            "Selected recovery update file `${manifestFile.path}` was not found."
                        }
                        SignalSlingerFirmwareUpdate.parseReleaseInfo(manifestFile.readText())
                    }.getOrElse { failure ->
                        JOptionPane.showMessageDialog(
                            this,
                            "The selected file is not a readable SignalSlinger release manifest.\n\n" +
                                (failure.message ?: failure::class.simpleName.orEmpty()),
                            "Recovery Update SignalSlinger",
                            JOptionPane.WARNING_MESSAGE,
                        )
                        return
                    }
                if (!DesktopSignalSlingerRecoverySupport.packageMatchesBoard(board, release.board)) {
                    JOptionPane.showMessageDialog(
                        this,
                        "Selected package ${release.board} does not match the chosen physical hardware $board.",
                        "Recovery Update SignalSlinger",
                        JOptionPane.WARNING_MESSAGE,
                    )
                    return
                }
                updateSignalSlingerFromReleaseInfo(
                    portPath = portPath,
                    manifestFile = manifestFile,
                    recoverAlreadyWaiting = true,
                    allowAppHardwareMismatch = false,
                )
            }
            2 -> {
                val version = chooseSignalSlingerGitHubReleaseVersion() ?: return
                updateSignalSlingerFromGitHubReleaseVersion(
                    portPath = portPath,
                    recoverAlreadyWaiting = true,
                    overrideBoard = board,
                    requestedVersion = version,
                )
            }
        }
    }

    private fun chooseSignalSlingerRecoveryPort(): String? {
        val defaultPort = currentConnectedPortPath ?: selectedProbe()?.portInfo?.systemPortPath.orEmpty()
        val input = JOptionPane.showInputDialog(
            this,
            "Enter the FTDI serial port connected to the SignalSlinger bootloader.",
            defaultPort,
        ) ?: return null
        return input.trim().takeIf(String::isNotBlank).also { selected ->
            if (selected == null) {
                JOptionPane.showMessageDialog(
                    this,
                    "Enter the FTDI serial port before starting a recovery update.",
                    "Recovery Update SignalSlinger",
                    JOptionPane.WARNING_MESSAGE,
                )
            }
        }
    }

    private fun chooseSignalSlingerRecoveryBoard(): String? {
        val options = (DesktopSignalSlingerRecoverySupport.supportedBoards + "Cancel").toTypedArray()
        val initial =
            DesktopSignalSlingerRecoverySupport.preferredBoard(loadedSnapshot?.info?.hardwareBuild)
                ?: "Cancel"
        val choice = JOptionPane.showOptionDialog(
            this,
            "Select the physical SignalSlinger hardware variant.\n\n" +
                "Recovery mode cannot read the hardware build from the damaged application.",
            "Recovery Update SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            options,
            initial,
        )
        return options.getOrNull(choice)
            ?.takeIf { choice in DesktopSignalSlingerRecoverySupport.supportedBoards.indices }
    }

    private fun chooseArduconUpdatePackage() {
        val portPath = currentConnectedPortPath ?: selectedProbe()?.portInfo?.systemPortPath
        if (portPath.isNullOrBlank()) {
            JOptionPane.showMessageDialog(this, "Connect Arducon to the USB port before starting an update.")
            return
        }
        val productName = loadedSnapshot?.info?.productName.orEmpty()
        if (!productName.equals("Arducon", ignoreCase = true)) {
            JOptionPane.showMessageDialog(
                this,
                "Load the attached Arducon before starting an Arducon update.",
                "Update Arducon",
                JOptionPane.INFORMATION_MESSAGE,
            )
            return
        }

        val sourceChoice = JOptionPane.showOptionDialog(
            this,
            "Choose the update package.",
            "Update Arducon",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            arrayOf("Choose Local File", "Download Latest", "Download Version", "Cancel"),
            "Download Latest",
        )
        if (sourceChoice == 3 || sourceChoice == JOptionPane.CLOSED_OPTION) {
            return
        }
        when (sourceChoice) {
            1 -> updateArduconFromLatestGitHubRelease(portPath)
            2 -> {
                val version = chooseArduconGitHubReleaseVersion() ?: return
                updateArduconFromGitHubReleaseVersion(portPath, version)
            }
            else -> {
                val chooser = JFileChooser().apply {
                    dialogTitle = "Update Arducon"
                    fileSelectionMode = JFileChooser.FILES_AND_DIRECTORIES
                    isFileHidingEnabled = false
                    currentDirectory = desktopArduconReleaseCacheDirectory()
                    fileFilter = ArduconReleaseInfoFileFilter
                }
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return
                }
                val manifestFile = runCatching {
                    DesktopLocalReleaseSelectionSupport.resolveArduconUpdateManifestSelection(chooser.selectedFile)
                }.getOrElse { failure ->
                    JOptionPane.showMessageDialog(
                        this,
                        failure.message ?: "The selected Arducon update package could not be opened.",
                        "Update Arducon",
                        JOptionPane.ERROR_MESSAGE,
                    )
                    return
                }
                updateArduconFromReleaseInfo(portPath, manifestFile)
            }
        }
    }

    private fun chooseSignalSlingerGitHubReleaseVersion(): String? {
        val input = JOptionPane.showInputDialog(
            this,
            "Enter the SignalSlinger firmware version to download.",
            "2.0.2",
        ) ?: return null
        return input.trim().removePrefix("v").takeIf(String::isNotBlank)
    }

    private fun chooseArduconGitHubReleaseVersion(): String? {
        val input = JOptionPane.showInputDialog(
            this,
            "Enter the Arducon firmware version to download.",
            "2.0.0",
        ) ?: return null
        return input.trim().removePrefix("v").takeIf(String::isNotBlank)
    }

    private fun chooseBootloaderInstallPackageForSelectedProduct() {
        when (selectedDeviceMode()) {
            DeviceMode.SIGNALSLINGER -> readDeviceThenChooseSignalSlingerWorkshopSetupPackage()
            DeviceMode.ARDUCON -> chooseArduconWorkshopSetupPackage()
        }
    }

    private fun chooseArduconWorkshopSetupPackage() {
        val port = currentConnectedPortPath ?: selectedProbe()?.portInfo?.systemPortPath
        val sourceChoice = JOptionPane.showOptionDialog(
            this,
            "Choose the bootloader package for Arducon ATmega328P.",
            "Install Bootloader on Arducon",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            arrayOf("Download Latest", "Choose Local Package", "Download Version", "Cancel"),
            "Download Latest",
        )
        if (sourceChoice == 3 || sourceChoice == JOptionPane.CLOSED_OPTION) {
            return
        }

        when (sourceChoice) {
            0 -> prepareArduconUpdatesFromLatestGitHubRelease(port)
            2 -> {
                val version = chooseArduconGitHubReleaseVersion() ?: return
                prepareArduconUpdatesFromGitHubReleaseVersion(port, version)
            }
            else -> {
                val chooser = JFileChooser().apply {
                    dialogTitle = "Install Bootloader on Arducon"
                    fileSelectionMode = JFileChooser.FILES_ONLY
                    isFileHidingEnabled = false
                    currentDirectory = desktopArduconReleaseCacheDirectory()
                    fileFilter = FileNameExtensionFilter("Arducon release package (*.zip, *.json)", "zip", "json")
                }
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return
                }
                val selectedFile = chooser.selectedFile
                if (selectedFile.extension.equals("zip", ignoreCase = true)) {
                    prepareArduconUpdatesFromPackageFile(port, selectedFile)
                } else {
                    prepareArduconUpdatesFromReleaseInfo(port, selectedFile)
                }
            }
        }
    }

    private fun readDeviceThenChooseSignalSlingerWorkshopSetupPackage() {
        val selectedPath = preferredReloadPortPath()
        if (selectedPath == null) {
            JOptionPane.showMessageDialog(this, "Select or connect a serial port first.")
            return
        }

        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Reading SignalSlinger data before bootloader installation...",
        )
        runInBackground(
            status = "Reading SignalSlinger data before bootloader installation...",
            busyDialogTitle = "Install Bootloader on SignalSlinger",
            verifyConnectedIdentity = false,
        ) {
            val refreshedConnection = loadPortWithAliasFallback(selectedPath).copy(
                loadLogTitle = "Install Bootloader",
                loadLogLeadEntries = listOf(
                    DesktopLogEntry(
                        "Reading current SignalSlinger data before choosing a bootloader package.",
                        DesktopLogCategory.APP,
                    ),
                ),
            )
            SwingUtilities.invokeLater {
                autoDetectNoDeviceFound = false
                selectPort(refreshedConnection.portPath)
                applyLoadedConnection(refreshedConnection)
                setStatus("Read SignalSlinger data before bootloader installation.")
                Timer(1) {
                    chooseSignalSlingerWorkshopSetupPackage(
                        serialVerification = true,
                        verifiedPort = refreshedConnection.portPath,
                    )
                }.apply {
                    isRepeats = false
                    start()
                }
            }
        }
    }

    private fun chooseSignalSlingerWorkshopSetupPackage(
        serialVerification: Boolean = true,
        verifiedPort: String? = null,
    ) {
        val board = chooseSignalSlingerWorkshopSetupBoard() ?: return
        val port = if (serialVerification) verifiedPort ?: chooseSignalSlingerWorkshopSetupPort() ?: return else null
        val sourceChoice = JOptionPane.showOptionDialog(
            this,
            if (serialVerification) {
                "Choose the bootloader package for physical hardware $board."
            } else {
                "Choose the bootloader package for physical hardware $board.\n\nSerialSlinger will verify programming through the programmer only because this board does not have a serial connector."
            },
            "Install Bootloader on SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            arrayOf("Download Latest", "Choose Local Package", "Download Version", "Cancel"),
            "Download Latest",
        )
        if (sourceChoice == 3 || sourceChoice == JOptionPane.CLOSED_OPTION) {
            return
        }

        when (sourceChoice) {
            0 -> prepareSignalSlingerUpdatesFromLatestGitHubRelease(board, port, serialVerification = serialVerification)
            2 -> {
                val version = chooseSignalSlingerGitHubReleaseVersion() ?: return
                prepareSignalSlingerUpdatesFromGitHubReleaseVersion(board, port, version, serialVerification)
            }
            else -> {
                val chooser = JFileChooser().apply {
                    dialogTitle = "Install Bootloader on SignalSlinger"
                    fileSelectionMode = JFileChooser.FILES_ONLY
                    isFileHidingEnabled = false
                    currentDirectory = desktopSignalSlingerReleaseCacheDirectory()
                    fileFilter = FileNameExtensionFilter("SignalSlinger release package (*.zip, *.json)", "zip", "json")
                }
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
                    return
                }
                val selectedFile = chooser.selectedFile
                if (selectedFile.extension.equals("zip", ignoreCase = true)) {
                    prepareSignalSlingerUpdatesFromPackageFile(board, port, selectedFile, serialVerification)
                } else {
                    prepareSignalSlingerUpdatesFromReleaseInfo(board, port, selectedFile, serialVerification)
                }
            }
        }
    }

    private class OutdatedWorkshopSetupPackageException(message: String) : IllegalStateException(message)

    private fun handleOutdatedWorkshopSetupPackage(
        board: String,
        port: String?,
        serialVerification: Boolean,
        exception: Exception,
    ): Boolean {
        if (exception !is OutdatedWorkshopSetupPackageException) {
            return false
        }
        SwingUtilities.invokeLater {
            Timer(250) {
                offerDownloadLatestWorkshopSetupPackage(board, port, serialVerification, exception.message.orEmpty())
            }.apply {
                isRepeats = false
                start()
            }
        }
        return true
    }

    private fun offerDownloadLatestWorkshopSetupPackage(
        board: String,
        port: String?,
        serialVerification: Boolean,
        reason: String,
    ) {
        val targetText = port?.let { "$board on $it" } ?: "$board"
        val choice = JOptionPane.showOptionDialog(
            this,
            "$reason\n\nSerialSlinger can download the refreshed package now and continue installing the bootloader for $targetText.",
            "Install Bootloader on SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            arrayOf("Download Latest", "Cancel"),
            "Download Latest",
        )
        if (choice == 0) {
            prepareSignalSlingerUpdatesFromLatestGitHubRelease(
                board = board,
                port = port,
                recoveringFromOutdatedResident = true,
                serialVerification = serialVerification,
            )
        }
    }

    private fun chooseSignalSlingerWorkshopSetupBoard(): String? {
        val options = arrayOf("HW-3.5", "HW-3.4", "Cancel")
        val likelyBoard =
            options
                .take(2)
                .firstOrNull { board ->
                    SignalSlingerFirmwareUpdate.hardwareMatchesBoard(
                        loadedSnapshot?.info?.hardwareBuild,
                        board,
                    )
                }
                ?: options.first()
        val choice = JOptionPane.showOptionDialog(
            this,
            "Select the physical SignalSlinger hardware variant.\n\nUse the marking on the board. Installed firmware may report the wrong variant.",
            "Install Bootloader on SignalSlinger",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            options,
            likelyBoard,
        )
        return when (choice) {
            0, 1 -> options[choice]
            else -> null
        }
    }

    private fun chooseSignalSlingerWorkshopSetupPort(): String? {
        val defaultPort = currentConnectedPortPath ?: selectedProbe()?.portInfo?.systemPortPath ?: ""
        val input = JOptionPane.showInputDialog(
            this,
            "Enter the programmer or serial port to pass to the setup tool.\n\nExamples: COM7 or /dev/cu.usbserial-XXXX",
            defaultPort,
        ) ?: return null
        return input.trim().takeIf(String::isNotBlank)
    }

    private fun prepareSignalSlingerUpdatesFromLatestGitHubRelease(
        board: String,
        port: String?,
        recoveringFromOutdatedResident: Boolean = false,
        serialVerification: Boolean = true,
    ) {
        runInBackground(
            status = "Installing SignalSlinger bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing bootloader installation...",
            exitProtectionOperation = "Installing SignalSlinger bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection =
                    try {
                        SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).selectLatestForUpdate(
                            hardwareBuild = board.substringAfter("HW-"),
                            currentFirmwareVersion = null,
                            overrideBoard = board,
                            preferResidentWhenLatestMatches = false,
                        )
                    } catch (exception: Exception) {
                        if (recoveringFromOutdatedResident) {
                            SwingUtilities.invokeLater {
                                val message = friendlyWorkshopSetupDownloadFailureMessage(exception)
                                logEntries += DesktopLogEntry(message, DesktopLogCategory.APP)
                                appendLog("Install Bootloader", logEntries)
                                setStatus("Bootloader installation stopped; refreshed package could not be downloaded.")
                                JOptionPane.showMessageDialog(
                                    this,
                                    message,
                                    "Install Bootloader on SignalSlinger",
                                    JOptionPane.WARNING_MESSAGE,
                                )
                            }
                            return@runInBackground
                        }
                        throw exception
                    }
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                selection.downloadFailure?.let { failure ->
                    logEntries += DesktopLogEntry("GitHub update check failed: $failure", DesktopLogCategory.APP)
                }
                performSignalSlingerWorkshopSetup(board, port, selection.manifestFile, logEntries, serialVerification)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                if (handleOutdatedWorkshopSetupPackage(board, port, serialVerification, exception)) {
                    return@runInBackground
                }
                throw exception
            }
        }
    }

    private fun friendlyWorkshopSetupDownloadFailureMessage(exception: Exception): String {
        var cause: Throwable? = exception
        var details: String? = null
        while (cause != null && details.isNullOrBlank()) {
            details = cause.message
            cause = cause.cause
        }
        val failureDetails = details?.takeIf { it.isNotBlank() } ?: exception.toString()
        return "SerialSlinger cannot continue with the saved setup package because its setup scripts are out of date.\n\n" +
            "SerialSlinger also could not download the refreshed package right now. Check the internet connection, then try Install Bootloader again and choose Download Latest.\n\n" +
            failureDetails
    }

    private fun prepareSignalSlingerUpdatesFromGitHubReleaseVersion(
        board: String,
        port: String?,
        requestedVersion: String,
        serialVerification: Boolean = true,
    ) {
        runInBackground(
            status = "Installing SignalSlinger bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing bootloader installation...",
            exitProtectionOperation = "Installing SignalSlinger bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection = SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).selectGitHubReleaseForUpdate(
                    hardwareBuild = board.substringAfter("HW-"),
                    releaseVersion = requestedVersion,
                    overrideBoard = board,
                    replaceBoardCache = true,
                )
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                performSignalSlingerWorkshopSetup(board, port, selection.manifestFile, logEntries, serialVerification)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                if (handleOutdatedWorkshopSetupPackage(board, port, serialVerification, exception)) {
                    return@runInBackground
                }
                throw exception
            }
        }
    }

    private fun prepareSignalSlingerUpdatesFromPackageFile(
        board: String,
        port: String?,
        packageFile: File,
        serialVerification: Boolean = true,
    ) {
        runInBackground(
            status = "Installing SignalSlinger bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing bootloader installation...",
            exitProtectionOperation = "Installing SignalSlinger bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection = SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).importReleasePackage(packageFile)
                logEntries += DesktopLogEntry("Imported SignalSlinger ${selection.release.version} setup package for ${selection.release.board}.", DesktopLogCategory.APP)
                performSignalSlingerWorkshopSetup(board, port, selection.manifestFile, logEntries, serialVerification)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                if (handleOutdatedWorkshopSetupPackage(board, port, serialVerification, exception)) {
                    return@runInBackground
                }
                throw exception
            }
        }
    }

    private fun prepareSignalSlingerUpdatesFromReleaseInfo(
        board: String,
        port: String?,
        manifestFile: File,
        serialVerification: Boolean = true,
    ) {
        runInBackground(
            status = "Installing SignalSlinger bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing bootloader installation...",
            exitProtectionOperation = "Installing SignalSlinger bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                performSignalSlingerWorkshopSetup(board, port, manifestFile, logEntries, serialVerification)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                if (handleOutdatedWorkshopSetupPackage(board, port, serialVerification, exception)) {
                    return@runInBackground
                }
                throw exception
            }
        }
    }

    private fun prepareArduconUpdatesFromLatestGitHubRelease(port: String?) {
        runInBackground(
            status = "Installing Arducon bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing Arducon bootloader installation...",
            exitProtectionOperation = "Installing Arducon bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection = ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).selectLatestForUpdate(
                    currentFirmwareVersion = null,
                    preferResidentWhenLatestMatches = false,
                )
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                selection.downloadFailure?.let { failure ->
                    logEntries += DesktopLogEntry("GitHub update check failed: $failure", DesktopLogCategory.APP)
                }
                performArduconWorkshopSetup(port, selection.manifestFile, logEntries)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                throw IllegalStateException(friendlyArduconBootloaderInstallFailureMessage(exception), exception)
            }
        }
    }

    private fun prepareArduconUpdatesFromGitHubReleaseVersion(
        port: String?,
        requestedVersion: String,
    ) {
        runInBackground(
            status = "Installing Arducon bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing Arducon bootloader installation...",
            exitProtectionOperation = "Installing Arducon bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection = ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).selectGitHubReleaseForUpdate(requestedVersion)
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                performArduconWorkshopSetup(port, selection.manifestFile, logEntries)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                throw IllegalStateException(friendlyArduconBootloaderInstallFailureMessage(exception), exception)
            }
        }
    }

    private fun prepareArduconUpdatesFromPackageFile(
        port: String?,
        packageFile: File,
    ) {
        runInBackground(
            status = "Installing Arducon bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing Arducon bootloader installation...",
            exitProtectionOperation = "Installing Arducon bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                val selection = ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).importReleasePackage(packageFile)
                logEntries += DesktopLogEntry("Imported Arducon ${selection.release.version} setup package for ${selection.release.board}.", DesktopLogCategory.APP)
                performArduconWorkshopSetup(port, selection.manifestFile, logEntries)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                throw IllegalStateException(friendlyArduconBootloaderInstallFailureMessage(exception), exception)
            }
        }
    }

    private fun prepareArduconUpdatesFromReleaseInfo(
        port: String?,
        manifestFile: File,
    ) {
        runInBackground(
            status = "Installing Arducon bootloader...",
            showBusyDialog = true,
            busyDialogTitle = "Installing Bootloader",
            busyDialogPrimaryMessage = "Preparing Arducon bootloader installation...",
            exitProtectionOperation = "Installing Arducon bootloader",
        ) {
            val logEntries = mutableListOf<DesktopLogEntry>()
            try {
                performArduconWorkshopSetup(port, manifestFile, logEntries)
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    appendLog("Install Bootloader", logEntries)
                }
                throw IllegalStateException(friendlyArduconBootloaderInstallFailureMessage(exception), exception)
            }
        }
    }

    private fun performSignalSlingerWorkshopSetup(
        board: String,
        port: String?,
        manifestFile: File,
        logEntries: MutableList<DesktopLogEntry>,
        serialVerification: Boolean,
    ) {
        fun log(message: String, category: DesktopLogCategory = DesktopLogCategory.APP) {
            logEntries += DesktopLogEntry(message, category)
        }

        setBusyProgress(5, 100, "Checking file")
        log("Installing SignalSlinger bootloader from ${manifestFile.name}.")
        val manifest = SignalSlingerFirmwareUpdate.parseReleaseInfo(Files.readString(manifestFile.toPath()))
        require(manifest.product == "SignalSlinger") {
            "Setup package product `${manifest.product}` is not supported."
        }
        require(SignalSlingerFirmwareUpdate.hardwareMatchesBoard(board.substringAfter("HW-"), manifest.board)) {
            "Setup package ${manifest.board} does not match selected hardware $board."
        }
        val workshopSetup = manifest.workshopSetup
            ?: error("This SignalSlinger package does not include the setup tools needed to install a bootloader.\n\nUse Download Latest to get the current complete package, then try again.")
        val launcherFile = runCatching { manifest.setupLauncherFile() }.getOrElse {
            error("This SignalSlinger package does not include the setup launcher needed to install a bootloader.\n\nUse Download Latest to get the current complete package, then try again.")
        }
        val packageDir = manifestFile.parentFile
        verifyWorkshopSetupFiles(manifest, packageDir, logEntries)
        val launcher = packageDir.resolve(launcherFile.fileName)
        require(launcher.isFile) {
            "Workshop setup launcher `${launcherFile.fileName}` was not found next to `${manifestFile.name}`."
        }
        requireWorkshopSetupScriptsSupportHardenedFlow(launcher, manifest, packageDir)
        val powershell = findPowerShellExecutable()
        val setupScriptOptions = workshopSetupScriptOptions(powershell)
        log("Using PowerShell executable: $powershell")
        log("Setup package: ${manifest.product} ${manifest.version} ${manifest.board}")
        log("Setup backend: ${setupScriptOptions.backend}")
        log("Workshop setup: boot section ${workshopSetup.bootSectionPages} pages, BOOTSIZE=${workshopSetup.fuseBootSize}, CODESIZE=${workshopSetup.fuseCodeSize}")
        if (workshopSetup.supportedProgrammers.isNotEmpty()) {
            log("Supported programmers: ${workshopSetup.supportedProgrammers.joinToString(", ")}")
        }
        log("Serial verification: ${if (serialVerification) "enabled" else "skipped for bare-PCB setup"}.")
        port?.let {
            releaseCurrentSerialConnectionForWorkshopSetup(it, logEntries)
            pauseSignalSlingerBeforeWorkshopSetup(it, manifest, logEntries)
        }

        setBusyProgress(20, 100, "Checking tools")
        runWorkshopSetupProcess(
            command = buildList {
                addAll(
                    listOf(
                        powershell,
                        "-ExecutionPolicy",
                        "Bypass",
                        "-File",
                        launcher.absolutePath,
                    ),
                )
                addAll(setupScriptOptions.backendArgs)
                addAll(
                    listOf(
                        "-CheckPrereqs",
                        "-SkipSerialValidation",
                    ),
                )
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Checking tools",
            productLabel = "SignalSlinger",
        )

        setBusyProgress(32, 100, "Searching for attached programmer...")
        runRecoverableWorkshopSetupProcess(
            command = buildList {
                addAll(
                    listOf(
                        powershell,
                        "-ExecutionPolicy",
                        "Bypass",
                        "-File",
                        launcher.absolutePath,
                    ),
                )
                addAll(setupScriptOptions.backendArgs)
                addAll(
                    listOf(
                        "-CheckProgrammer",
                        "-SkipSerialValidation",
                    ),
                )
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Checking programmer",
            retryProgressCompleted = 32,
            retryProgressLabel = "Searching for attached programmer...",
            productLabel = "SignalSlinger",
        )

        require(confirmSignalSlingerFuseWrite(manifest, port)) {
            "Workshop setup cancelled before fuse write."
        }

        setBusyProgressActivity(
            startPercent = 45,
            endPercent = 90,
            label = "Installing bootloader. Programming and verification may take several minutes.",
        )
        runRecoverableWorkshopSetupProcess(
            command = buildList {
                addAll(
                    listOf(
                        powershell,
                        "-ExecutionPolicy",
                        "Bypass",
                        "-File",
                        launcher.absolutePath,
                    ),
                )
                addAll(setupScriptOptions.backendArgs)
                port?.let {
                    addAll(listOf("-Port", it))
                }
                addAll(
                    listOf(
                        "-ProgramFuses",
                        "-ConfirmFuseWrite",
                        "-SkipSerialValidation",
                    ),
                )
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Programming",
            retryProgressCompleted = 45,
            retryProgressLabel = "Programming. This may take several minutes.",
            productLabel = "SignalSlinger",
        )

        val verification = if (serialVerification) {
            val verifiedPort = requireNotNull(port) { "Serial verification requires a serial port." }
            setBusyProgress(94, 100, "Checking installed bootloader")
            runRecoverableWorkshopSerialVerification(verifiedPort, manifest, logEntries)
        } else {
            setBusyProgress(100, 100, "Done")
            log("Skipped serial verification because bare-PCB setup was selected.")
            null
        }

        log("SignalSlinger bootloader installation completed.")
        val refreshedConnection = if (serialVerification && port != null) {
            setBusyProgress(96, 100, "Reloading SignalSlinger")
            runCatching {
                withWorkshopBootloaderVersion(
                    connection = loadPort(port),
                    bootloaderVersion = verification?.bootloaderVersion ?: manifest.serialSlinger.bootloaderVersion,
                    bootloaderProtocolVersion = verification?.bootloaderProtocolVersion ?: manifest.serialSlinger.protocolVersion,
                )
            }.onFailure { failure ->
                log("SignalSlinger bootloader installation completed, but the visible device information could not be refreshed: ${failure.message ?: failure::class.simpleName}")
            }.getOrNull()
        } else {
            null
        }
        SwingUtilities.invokeLater {
            appendLog("Install Bootloader", logEntries)
            if (refreshedConnection != null) {
                applyLoadedConnection(
                    refreshedConnection.copy(
                        loadLogTitle = "Install Bootloader",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "Reloaded SignalSlinger after bootloader installation so the visible device information reflects the installed firmware.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    ),
                )
            } else {
                if (verification != null) {
                    setInformationalFieldText(
                        versionInfoField,
                        DesktopInputSupport.formatReportedVersion(
                            softwareVersion = verification.appInfo.softwareVersion,
                            hardwareBuild = verification.appInfo.hardwareBuild,
                            bootloaderVersion = verification.bootloaderVersion,
                            bootloaderProtocolVersion = verification.bootloaderProtocolVersion,
                        ),
                        unreadPlaceholder = false,
                    )
                } else {
                    clearFormForUnread()
                }
            }
            setStatus("SignalSlinger bootloader installed.")
            val message = if (serialVerification) {
                if (refreshedConnection != null) {
                    "SignalSlinger bootloader installed.\n\nThe displayed device information has been refreshed."
                } else {
                    "SignalSlinger bootloader installed.\n\nSerial verification passed, but SerialSlinger could not refresh the displayed device information. Use Reload SignalSlinger Data to refresh it."
                }
            } else {
                "SignalSlinger bootloader installed.\n\nProgramming was verified through the programmer. Serial communication was not checked because bare-PCB setup was selected."
            }
            playCompletionBeep()
            showAppMessageDialog(message)
        }
    }

    private fun performArduconWorkshopSetup(
        port: String?,
        manifestFile: File,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        fun log(message: String, category: DesktopLogCategory = DesktopLogCategory.APP) {
            logEntries += DesktopLogEntry(message, category)
        }

        setBusyProgress(5, 100, "Checking file")
        log("Installing Arducon bootloader from ${manifestFile.name}.")
        val manifest = ArduconFirmwareUpdate.parseReleaseInfo(Files.readString(manifestFile.toPath()))
        ArduconFirmwareUpdate.validateReleaseManifest(manifest)
        require(manifest.product == "Arducon") {
            "Setup package product `${manifest.product}` is not supported."
        }
        require(manifest.board == "ATmega328P") {
            "Setup package ${manifest.board} does not match Arducon ATmega328P."
        }
        val workshopSetup = manifest.workshopSetup
            ?: error("This Arducon package does not include the setup tools needed to install a bootloader.\n\nAsk the Arducon project for a parity release package with first-install metadata and workshop setup scripts, then try again.")
        val launcherFile = runCatching { manifest.setupLauncherFile() }.getOrElse {
            error("This Arducon package does not include the setup launcher needed to install a bootloader.\n\nAsk the Arducon project for a parity release package with the workshop setup launcher, then try again.")
        }
        val packageDir = manifestFile.parentFile
        verifyArduconWorkshopSetupFiles(manifest, packageDir, logEntries)
        val launcher = packageDir.resolve(launcherFile.fileName)
        require(launcher.isFile) {
            "Workshop setup launcher `${launcherFile.fileName}` was not found next to `${manifestFile.name}`."
        }
        requireWorkshopSetupScriptsSupportHardenedFlow(launcher, manifest, packageDir)
        val powershell = findPowerShellExecutable()
        val setupScriptOptions = arduconWorkshopSetupScriptOptions()
        log("Using PowerShell executable: $powershell")
        log("Setup package: ${manifest.product} ${manifest.version} ${manifest.board}")
        log("Setup backend: ${setupScriptOptions.backend}")
        log(arduconWorkshopSetupSummary(workshopSetup))
        if (workshopSetup.supportedProgrammers.isNotEmpty()) {
            log("Supported programmers: ${workshopSetup.supportedProgrammers.joinToString(", ")}")
        }
        log("Serial verification: ${if (port != null) "enabled on $port" else "skipped; no loaded Arducon serial port was selected"}.")
        port?.let {
            releaseCurrentSerialConnectionForWorkshopSetup(it, logEntries)
        }

        setBusyProgress(20, 100, "Checking tools")
        runWorkshopSetupProcess(
            command = buildList {
                addAll(listOf(powershell, "-ExecutionPolicy", "Bypass", "-File", launcher.absolutePath))
                addAll(setupScriptOptions.backendArgs)
                addAll(listOf("-CheckPrereqs", "-SkipSerialValidation"))
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Checking tools",
        )

        setBusyProgress(32, 100, "Searching for attached programmer...")
        runRecoverableWorkshopSetupProcess(
            command = buildList {
                addAll(listOf(powershell, "-ExecutionPolicy", "Bypass", "-File", launcher.absolutePath))
                addAll(setupScriptOptions.backendArgs)
                addAll(listOf("-CheckProgrammer", "-SkipSerialValidation"))
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Checking programmer",
            retryProgressCompleted = 32,
            retryProgressLabel = "Searching for attached programmer...",
        )

        require(confirmArduconFuseWrite(manifest, port)) {
            "Arducon bootloader installation cancelled before fuse write."
        }

        setBusyProgressActivity(
            startPercent = 45,
            endPercent = 90,
            label = "Installing Arducon bootloader. Programming and verification may take several minutes.",
        )
        runRecoverableWorkshopSetupProcess(
            command = buildList {
                addAll(listOf(powershell, "-ExecutionPolicy", "Bypass", "-File", launcher.absolutePath))
                addAll(setupScriptOptions.backendArgs)
                port?.let { addAll(listOf("-Port", it)) }
                addAll(listOf("-ProgramFuses", "-ConfirmFuseWrite", "-SkipSerialValidation"))
            },
            workingDirectory = packageDir,
            logEntries = logEntries,
            stepName = "Programming",
            retryProgressCompleted = 45,
            retryProgressLabel = "Programming. This may take several minutes.",
        )

        log("Arducon bootloader installation completed.")
        val refreshedConnection = if (port != null) {
            setBusyProgress(96, 100, "Reloading Arducon")
            runCatching {
                loadPortWithAliasFallback(port)
            }.onFailure { failure ->
                log("Arducon bootloader installation completed, but the visible device information could not be refreshed: ${failure.message ?: failure::class.simpleName}")
            }.getOrNull()
        } else {
            null
        }
        SwingUtilities.invokeLater {
            appendLog("Install Bootloader", logEntries)
            if (refreshedConnection != null) {
                applyLoadedConnection(
                    refreshedConnection.copy(
                        loadLogTitle = "Install Bootloader",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "Reloaded Arducon after bootloader installation so the visible device information reflects the installed firmware.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    ),
                )
            } else {
                clearFormForUnread()
            }
            setStatus("Arducon bootloader installed.")
            playCompletionBeep()
            showAppMessageDialog(
                if (refreshedConnection != null) {
                    "Arducon bootloader installed.\n\nThe displayed device information has been refreshed."
                } else {
                    "Arducon bootloader installed.\n\nProgramming was verified through the programmer. Serial communication was not checked because no loaded Arducon serial port was selected."
                },
            )
        }
    }

    private fun pauseSignalSlingerBeforeWorkshopSetup(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        val transport = DesktopFirmwareUpdateTransport(port)
        try {
            transport.connect(manifest.serialSlinger.appBaud)
            Thread.sleep(250L)
            transport.readLines(250L)
            transport.writeAscii("GO 0\r")
            val responseLines = transport.readLines(500L)
            val responseSummary =
                if (responseLines.isEmpty()) {
                    "no response was received"
                } else {
                    responseLines.joinToString(" | ")
                }
            logEntries += DesktopLogEntry(
                "Sent GO 0 before bootloader installation; $responseSummary.",
                DesktopLogCategory.APP,
            )
        } finally {
            transport.disconnect()
        }
    }

    private data class WorkshopSetupScriptOptions(
        val backend: String,
        val backendArgs: List<String>,
    )

    private fun workshopSetupScriptOptions(powershell: String): WorkshopSetupScriptOptions {
        val isWindows = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
        val usePymcuprog = !isWindows || powershell == "pwsh"
        return if (usePymcuprog) {
            WorkshopSetupScriptOptions(
                backend = "Pymcuprog",
                backendArgs = listOf("-Backend", "Pymcuprog"),
            )
        } else {
            WorkshopSetupScriptOptions(
                backend = "Auto",
                backendArgs = emptyList(),
            )
        }
    }

    private fun arduconWorkshopSetupScriptOptions(): WorkshopSetupScriptOptions {
        val isWindows = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
        return if (isWindows) {
            WorkshopSetupScriptOptions(
                backend = "Auto",
                backendArgs = emptyList(),
            )
        } else {
            WorkshopSetupScriptOptions(
                backend = "Avrdude",
                backendArgs = listOf("-Backend", "Avrdude"),
            )
        }
    }

    private fun releaseCurrentSerialConnectionForWorkshopSetup(
        port: String,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        val transport = currentTransport ?: return
        try {
            transport.disconnect()
            logEntries += DesktopLogEntry("Released existing SerialSlinger serial connection before bootloader installation.", DesktopLogCategory.APP)
        } catch (exception: Exception) {
            logEntries += DesktopLogEntry("Could not cleanly close existing serial connection before bootloader installation: ${exception.message ?: exception::class.simpleName}", DesktopLogCategory.APP)
        }
        currentTransport = null
        currentConnectedPortPath = null
        if (currentState?.connectionState == ConnectionState.CONNECTED) {
            currentState = currentState?.copy(connectionState = ConnectionState.DISCONNECTED)
        }
        if (portComboBox.selectedItem?.toString() == port) {
            SwingUtilities.invokeLater {
                showConnectionIndicator(ConnectionIndicatorState.SEARCHING, "Installing bootloader on $port...")
                setBusy(true)
            }
        }
    }

    private fun verifySignalSlingerWorkshopSetup(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ): WorkshopSetupVerification {
        logEntries += DesktopLogEntry("Post-setup verification on $port.", DesktopLogCategory.APP)
        val firstAppInfo = readAndValidateWorkshopAppInfo(port, manifest, logEntries)
        logEntries += DesktopLogEntry("Initial app verification passed: sw=${firstAppInfo.softwareVersion}, hw=${firstAppInfo.hardwareBuild}, app=${firstAppInfo.appStartAddress?.let(::formatHex32)}.", DesktopLogCategory.APP)

        requestWorkshopBootloaderMode(port, manifest, logEntries)
        val bootloaderIdentity = runCatching {
            readAndValidateWorkshopBootloaderIdentity(port, manifest, logEntries)
        }.onFailure { failure ->
            logEntries += DesktopLogEntry(
                "Bootloader serial verification did not complete: ${failure.message ?: failure::class.simpleName}. Checking app identity instead.",
                DesktopLogCategory.APP,
            )
        }.getOrNull()

        if (bootloaderIdentity != null) {
            Thread.sleep(900L)
        }
        val finalAppInfo = readAndValidateWorkshopAppInfo(port, manifest, logEntries)
        logEntries += DesktopLogEntry("Post-setup verification passed.", DesktopLogCategory.APP)
        return WorkshopSetupVerification(
            appInfo = finalAppInfo,
            bootloaderVersion = bootloaderIdentity?.bootloaderVersion ?: manifest.serialSlinger.bootloaderVersion,
            bootloaderProtocolVersion = bootloaderIdentity?.protocolVersion ?: finalAppInfo.bootloaderProtocolVersion ?: manifest.serialSlinger.protocolVersion,
        )
    }

    private fun runRecoverableWorkshopSerialVerification(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ): WorkshopSetupVerification {
        var attempt = 1
        while (true) {
            try {
                return verifySignalSlingerWorkshopSetup(port, manifest, logEntries)
            } catch (exception: Exception) {
                if (!isRecoverableWorkshopSerialVerificationFailure(exception)) {
                    throw exception
                }
                logEntries += DesktopLogEntry(
                    "Serial verification stopped with a recoverable problem; waiting for user to continue or cancel.",
                    DesktopLogCategory.APP,
                )
                val retryException = WorkshopSetupProcessException(
                    stepName = "serial verification",
                    userMessage = friendlyWorkshopSerialVerificationFailureMessage(port, exception),
                    recoverable = true,
                )
                if (!confirmRecoverableWorkshopSetupRetry(retryException, attempt)) {
                    throw IllegalStateException(
                        "Serial verification cancelled.\n\n${retryException.userMessage}",
                        exception,
                    )
                }
                attempt += 1
                logEntries += DesktopLogEntry("Retrying serial verification after user confirmation.", DesktopLogCategory.APP)
                setBusyProgress(94, 100, "Checking installed bootloader")
            }
        }
    }

    private fun friendlyWorkshopSerialVerificationFailureMessage(
        port: String,
        exception: Exception,
    ): String {
        val details = firstExceptionMessage(exception)
            ?.takeIf(String::isNotBlank)
            ?: exception.toString()
        return "SerialSlinger could not talk to the SignalSlinger on `$port` after programming.\n\n" +
            "The bootloader programming step may have completed, but SerialSlinger could not verify the board afterward.\n\n" +
            "Check that:\n" +
            "- The USB serial cable is connected.\n" +
            "- Windows still shows the board on `$port`.\n" +
            "- The board is powered.\n" +
            "- Windows has finished detecting the device.\n\n" +
            "Last error: $details"
    }

    private fun isRecoverableWorkshopSerialVerificationFailure(exception: Exception): Boolean {
        val messages = exceptionMessages(exception).joinToString("\n").lowercase()
        val looksLikeMissingSerialConnection =
            messages.contains("failed to open serial port") ||
                messages.contains("serial port `") && messages.contains("is not connected") ||
                messages.contains("did not respond to") ||
                messages.contains("did not respond on")
        val looksLikeIdentityMismatch =
            messages.contains("reported version") ||
                messages.contains("reported hw") ||
                messages.contains("reported app start") ||
                messages.contains("reported update baud") ||
                messages.contains("response was not recognized")
        return looksLikeMissingSerialConnection && !looksLikeIdentityMismatch
    }

    private fun firstExceptionMessage(exception: Throwable): String? =
        exceptionMessages(exception).firstOrNull()

    private fun exceptionMessages(exception: Throwable): List<String> {
        val messages = mutableListOf<String>()
        var current: Throwable? = exception
        while (current != null) {
            current.message?.takeIf(String::isNotBlank)?.let(messages::add)
            current = current.cause
        }
        return messages
    }

    private fun readAndValidateWorkshopBootloaderIdentity(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ): SignalSlingerBootloaderIdentity {
        var lastFailure: Throwable? = null
        DesktopSmartPollingPolicy.aliasCandidates(port).forEach { candidatePort ->
            val transport = DesktopFirmwareUpdateTransport(candidatePort)
            try {
                transport.connect(manifest.serialSlinger.updateBaud)
                Thread.sleep(700L)
                transport.readLines(500L)
                val bootloaderInfo = readBootloaderIdentityForWorkshopSetup(transport, candidatePort, manifest)
                logEntries += DesktopLogEntry("Bootloader response on $candidatePort: $bootloaderInfo", DesktopLogCategory.APP)
                val identity = SignalSlingerFirmwareUpdate.parseIdentityLine(bootloaderInfo)
                    ?: error("Installed bootloader response was not recognized: $bootloaderInfo")
                identity.validateForRelease(manifest)
                require(identity.bootloaderVersion == manifest.serialSlinger.bootloaderVersion) {
                    "Installed bootloader reported ${identity.bootloaderVersion}; expected ${manifest.serialSlinger.bootloaderVersion}."
                }
                require(identity.bootSectionPages == manifest.workshopSetup?.bootSectionPages) {
                    "Installed bootloader boot section is ${identity.bootSectionPages} pages; expected ${manifest.workshopSetup?.bootSectionPages}."
                }
                require(identity.writableStartAddress == manifest.serialSlinger.appStartAddress) {
                    "Installed bootloader write range starts at ${identity.writableStartAddress?.let { formatHex32(it) }}; expected ${formatHex32(manifest.serialSlinger.appStartAddress)}."
                }
                val expectedWritableEnd = manifest.serialSlinger.flashBytes - 1
                require(identity.writableEndAddress == expectedWritableEnd) {
                    "Installed bootloader write range ends at ${identity.writableEndAddress?.let { formatHex32(it) }}; expected ${formatHex32(expectedWritableEnd)}."
                }
                transport.writeAscii("R")
                return identity
            } catch (failure: Throwable) {
                lastFailure = failure
            } finally {
                transport.disconnect()
            }
        }
        throw lastFailure ?: IllegalStateException("Installed bootloader did not respond on $port at ${manifest.serialSlinger.updateBaud} baud.")
    }

    private fun requestWorkshopBootloaderMode(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        val transport = DesktopFirmwareUpdateTransport(port)
        try {
            transport.connect(manifest.serialSlinger.appBaud)
            Thread.sleep(400L)
            transport.readLines(250L)
            transport.writeAscii("${manifest.serialSlinger.appUpdateCommand}\r")
            val response = transport.readLines(700L)
            logEntries += DesktopLogEntry("App update-mode response: ${response.joinToString(" | ")}", DesktopLogCategory.APP)
            response.firstNotNullOfOrNull(SignalSlingerFirmwareUpdate::parseIdentityLine)?.let {
                logEntries += DesktopLogEntry("Bootloader was already available after update command: ${it.bootloaderVersion}.", DesktopLogCategory.APP)
            }
        } finally {
            transport.disconnect()
        }
        Thread.sleep(900L)
    }

    private fun readAndValidateWorkshopAppInfo(
        port: String,
        manifest: SignalSlingerReleaseInfo,
        logEntries: MutableList<DesktopLogEntry>,
    ): SignalSlingerAppInfo {
        var lastFailure: Throwable? = null
        val candidatePorts = DesktopSmartPollingPolicy.aliasCandidates(port)
        repeat(14) { attempt ->
            candidatePorts.forEach { candidatePort ->
                val appTransport = DesktopFirmwareUpdateTransport(candidatePort)
                try {
                    appTransport.connect(manifest.serialSlinger.appBaud)
                    Thread.sleep(600L)
                    appTransport.readLines(250L)
                    val infoResponse = sendAppInfoCommandForWorkshopSetup(appTransport, manifest)
                    logEntries += DesktopLogEntry("App response on $candidatePort: ${infoResponse.joinToString(" | ")}", DesktopLogCategory.APP)
                    val appInfo = SignalSlingerFirmwareUpdate.parseAppInfo(infoResponse)
                        ?: error("Installed SignalSlinger app response was not recognized.")
                    require(appInfo.softwareVersion == manifest.version) {
                        "Installed app reported version ${appInfo.softwareVersion}; expected ${manifest.version}."
                    }
                    require(SignalSlingerFirmwareUpdate.hardwareMatchesBoard(appInfo.hardwareBuild.orEmpty(), manifest.board)) {
                        "Installed app reported HW ${appInfo.hardwareBuild}; expected ${manifest.board}."
                    }
                    require(appInfo.appStartAddress == manifest.serialSlinger.appStartAddress) {
                        "Installed app reported app start ${appInfo.appStartAddress?.let(::formatHex32)}; expected ${formatHex32(manifest.serialSlinger.appStartAddress)}."
                    }
                    require(appInfo.updateBaud == manifest.serialSlinger.updateBaud) {
                        "Installed app reported update baud ${appInfo.updateBaud}; expected ${manifest.serialSlinger.updateBaud}."
                    }
                    return appInfo
                } catch (failure: Throwable) {
                    lastFailure = failure
                    if (attempt == 0 && candidatePort == candidatePorts.first()) {
                        logEntries += DesktopLogEntry("Waiting for SignalSlinger serial port to settle after programming.", DesktopLogCategory.APP)
                        setBusyProgress(94, 100, "Waiting for SignalSlinger to restart")
                    }
                } finally {
                    appTransport.disconnect()
                }
            }
            Thread.sleep(750L)
        }
        error("SerialSlinger could not verify the installed app after programming. Last error: ${lastFailure?.message ?: "unknown error"}")
    }

    private fun readBootloaderIdentityForWorkshopSetup(
        transport: DesktopFirmwareUpdateTransport,
        port: String,
        manifest: SignalSlingerReleaseInfo,
    ): String {
        val entryCommand = manifest.serialSlinger.bootloaderEntryCommand.singleOrNull() ?: 'U'
        repeat(8) {
            transport.writeBytes(byteArrayOf(entryCommand.code.toByte()))
            Thread.sleep(100L)
            val response = transport.readLines(250L)
            response.firstOrNull { it.contains("SignalSlinger BL") }?.let { return it }
        }
        transport.writeAscii("?")
        Thread.sleep(250L)
        return transport.readLines(500L).firstOrNull { it.contains("SignalSlinger BL") }
            ?: error("Installed bootloader did not respond on $port at ${manifest.serialSlinger.updateBaud} baud.")
    }

    private fun sendAppInfoCommandForWorkshopSetup(
        transport: DesktopFirmwareUpdateTransport,
        manifest: SignalSlingerReleaseInfo,
    ): List<String> {
        val command = manifest.serialSlinger.appInfoCommand
        transport.writeAscii("$command\r")
        Thread.sleep(350L)
        val lines = transport.readLines(700L)
        if (lines.any { it.contains("INF") && it.contains("product=SignalSlinger") }) {
            return lines
        }
        error("Installed SignalSlinger app did not respond to $command on ${manifest.serialSlinger.appBaud} baud.")
    }

    private fun formatHex32(value: Int): String = "0x" + value.toString(16).uppercase().padStart(8, '0')

    private fun verifyWorkshopSetupFiles(
        manifest: SignalSlingerReleaseInfo,
        packageDir: File,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        val filesToVerify = buildList {
            add(manifest.updateFile())
            add(manifest.firstInstallFile())
            add(manifest.setupHelperFile())
            add(manifest.setupLauncherFile())
            addAll(manifest.workshopSetupToolFiles())
        }.distinctBy { it.fileName }
        filesToVerify.forEach { releaseFile ->
            val file = packageDir.resolve(releaseFile.fileName)
            require(file.isFile) {
                "Release package is missing `${releaseFile.fileName}`."
            }
            SignalSlingerFirmwareUpdate.verifyReleaseFileHash(releaseFile, Files.readAllBytes(file.toPath()))
            logEntries += DesktopLogEntry("Checked ${releaseFile.fileName}.", DesktopLogCategory.APP)
        }
    }

    private fun verifyArduconWorkshopSetupFiles(
        manifest: ArduconReleaseInfo,
        packageDir: File,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        val filesToVerify = buildList {
            add(manifest.updateFile())
            add(manifest.bootloaderFile())
            add(manifest.firstInstallFile())
            add(manifest.setupLauncherFile())
            runCatching { manifest.setupHelperFile() }.getOrNull()?.let(::add)
            addAll(manifest.workshopSetupToolFiles())
        }.distinctBy { it.fileName }
        filesToVerify.forEach { releaseFile ->
            val file = packageDir.resolve(releaseFile.fileName)
            require(file.isFile) {
                "Release package is missing `${releaseFile.fileName}`."
            }
            ArduconFirmwareUpdate.verifyReleaseFileHash(releaseFile, Files.readAllBytes(file.toPath()))
            logEntries += DesktopLogEntry("Checked ${releaseFile.fileName}.", DesktopLogCategory.APP)
        }
    }

    private fun requireWorkshopSetupScriptsSupportHardenedFlow(
        launcher: File,
        manifest: SignalSlingerReleaseInfo,
        packageDir: File,
    ) {
        val launcherText = Files.readString(launcher.toPath())
        val toolText = manifest.workshopSetupToolFiles()
            .map { releaseFile -> packageDir.resolve(releaseFile.fileName) }
            .filter { file -> file.isFile && file.extension.equals("ps1", ignoreCase = true) }
            .joinToString("\n") { file -> Files.readString(file.toPath()) }
        val combinedScriptText = launcherText + "\n" + toolText
        if (
            !launcherText.contains("CheckProgrammer") ||
            !combinedScriptText.contains("SS_SETUP_ERROR") ||
            !combinedScriptText.contains("SS_SETUP_OK")
        ) {
            throw OutdatedWorkshopSetupPackageException(
                "This saved SignalSlinger setup package has out-of-date setup scripts.",
            )
        }
    }

    private fun requireWorkshopSetupScriptsSupportHardenedFlow(
        launcher: File,
        manifest: ArduconReleaseInfo,
        packageDir: File,
    ) {
        val launcherText = Files.readString(launcher.toPath())
        val toolText = manifest.workshopSetupToolFiles()
            .map { releaseFile -> packageDir.resolve(releaseFile.fileName) }
            .filter { file -> file.isFile && file.extension.equals("ps1", ignoreCase = true) }
            .joinToString("\n") { file -> Files.readString(file.toPath()) }
        val combinedScriptText = launcherText + "\n" + toolText
        if (
            !launcherText.contains("CheckProgrammer") ||
            !combinedScriptText.contains("SS_SETUP_ERROR") ||
            !combinedScriptText.contains("SS_SETUP_OK")
        ) {
            throw OutdatedWorkshopSetupPackageException(
                "This saved Arducon setup package has out-of-date or missing setup scripts.",
            )
        }
    }

    private fun findPowerShellExecutable(): String {
        return powershellExecutableCandidates().firstOrNull { command ->
            runCatching {
                val process = ProcessBuilder(command, "-NoProfile", "-Command", "\$PSVersionTable.PSVersion.ToString()")
                    .redirectErrorStream(true)
                    .start()
                process.inputStream.bufferedReader().use { it.readText() }
                process.waitFor() == 0
            }.getOrDefault(false)
        } ?: error(
            "PowerShell was not found.\n\n" +
                "Install PowerShell 7 (`pwsh`), then try Install Bootloader again.\n\n" +
                "macOS: brew install powershell\n" +
                "Windows: install PowerShell 7, or use Windows PowerShell with Microchip Studio.\n" +
                "Linux: install PowerShell 7 from Microsoft packages for your distribution.",
        )
    }

    private fun powershellExecutableCandidates(): List<String> {
        val candidates = mutableListOf("pwsh", "powershell")
        val isMac = System.getProperty("os.name").orEmpty().contains("Mac", ignoreCase = true)
        if (isMac) {
            candidates += listOf(
                "/opt/homebrew/bin/pwsh",
                "/usr/local/bin/pwsh",
                "/opt/homebrew/bin/powershell",
                "/usr/local/bin/powershell",
            )
        }
        return candidates.distinct()
    }

    private fun runWorkshopSetupProcess(
        command: List<String>,
        workingDirectory: File,
        logEntries: MutableList<DesktopLogEntry>,
        stepName: String,
        productLabel: String = "SignalSlinger",
    ) {
        logEntries += DesktopLogEntry("$stepName: ${command.joinToString(" ")}", DesktopLogCategory.APP)
        val process = ProcessBuilder(command)
            .directory(workingDirectory)
            .redirectErrorStream(true)
            .apply { augmentWorkshopToolEnvironment(environment()) }
            .start()
        var failureReason: String? = null
        process.inputStream.bufferedReader().useLines { lines ->
            lines.forEach { rawLine ->
                val line = stripTerminalFormatting(rawLine).trim()
                if (line.isNotBlank()) {
                    logEntries += DesktopLogEntry(line, DesktopLogCategory.APP)
                    failureReason = choosePreferredWorkshopSetupFailureReason(
                        failureReason,
                        workshopSetupFailureReason(line, productLabel),
                    )
                    userFacingWorkshopSetupProgress(line, stepName)?.let { progress ->
                        if (progress.activity) {
                            setBusyProgressActivity(
                                startPercent = progress.completed,
                                endPercent = progress.activityEnd,
                                label = progress.label,
                            )
                        } else {
                            setBusyProgress(progress.completed, 100, progress.label)
                        }
                    }
                }
            }
        }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            val friendlyReason = failureReason ?: defaultWorkshopSetupFailureReason(stepName)
            val message = buildString {
                append("$stepName failed.")
                friendlyReason?.let { reason ->
                    append("\n\n")
                    append(reason)
                }
                append("\n\nSee the session log for the full tool output.")
            }
            throw WorkshopSetupProcessException(
                stepName = stepName,
                userMessage = message,
                recoverable = friendlyReason?.let(::isRecoverableWorkshopSetupFailureReason) == true,
            )
        }
    }

    private class WorkshopSetupProcessException(
        val stepName: String,
        val userMessage: String,
        val recoverable: Boolean,
    ) : IllegalStateException(userMessage)

    private fun runRecoverableWorkshopSetupProcess(
        command: List<String>,
        workingDirectory: File,
        logEntries: MutableList<DesktopLogEntry>,
        stepName: String,
        retryProgressCompleted: Int,
        retryProgressLabel: String,
        productLabel: String = "SignalSlinger",
    ) {
        var attempt = 1
        while (true) {
            try {
                runWorkshopSetupProcess(command, workingDirectory, logEntries, stepName, productLabel)
                return
            } catch (exception: WorkshopSetupProcessException) {
                if (!exception.recoverable) {
                    throw exception
                }
                logEntries += DesktopLogEntry(
                    "$stepName stopped with a recoverable problem; waiting for user to continue or cancel.",
                    DesktopLogCategory.APP,
                )
                if (!confirmRecoverableWorkshopSetupRetry(exception, attempt)) {
                    throw IllegalStateException(
                        "$stepName cancelled.\n\n${exception.userMessage}",
                        exception,
                    )
                }
                attempt += 1
                logEntries += DesktopLogEntry("Retrying $stepName after user confirmation.", DesktopLogCategory.APP)
                setBusyProgress(retryProgressCompleted, 100, retryProgressLabel)
            }
        }
    }

    private fun confirmRecoverableWorkshopSetupRetry(
        exception: WorkshopSetupProcessException,
        attempt: Int,
    ): Boolean {
        val shouldContinue = AtomicBoolean(false)
        SwingUtilities.invokeAndWait {
            hideBusyDialog()
            val retryLabel = if (attempt == 1) {
                "retry ${exception.stepName}"
            } else {
                "retry ${exception.stepName} again"
            }
            val choice = JOptionPane.showOptionDialog(
                this,
                "${exception.userMessage}\n\nFix the issue, then choose Continue to $retryLabel from this point. Choose Cancel to stop bootloader installation.",
                "Install Bootloader on SignalSlinger",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf("Continue", "Cancel"),
                "Continue",
            )
            shouldContinue.set(choice == JOptionPane.YES_OPTION)
            if (shouldContinue.get()) {
                setStatus("Retrying ${exception.stepName.lowercase()}...")
                scheduleBusyDialog("Retrying ${exception.stepName.lowercase()}...")
            } else {
                setStatus("Bootloader installation cancelled during ${exception.stepName.lowercase()}.")
            }
        }
        return shouldContinue.get()
    }

    private fun isRecoverableWorkshopSetupFailureReason(reason: String): Boolean {
        return reason.contains("No compatible Atmel-ICE/CMSIS-DAP programmer was found", ignoreCase = true) ||
            reason.contains("No compatible programmer and target were detected.", ignoreCase = true) ||
            reason.contains("could not be opened over USB", ignoreCase = true) ||
            reason.contains("target did not respond", ignoreCase = true) ||
            reason.contains("connection was lost while writing required fuse settings", ignoreCase = true) ||
            reason.contains("could not read the device fuse settings through the programmer", ignoreCase = true) ||
            reason.contains("Fuse verification failed", ignoreCase = true)
    }

    private fun choosePreferredWorkshopSetupFailureReason(
        current: String?,
        candidate: String?,
    ): String? {
        return when {
            candidate == null -> current
            current == null -> candidate
            workshopSetupFailureReasonPriority(candidate) > workshopSetupFailureReasonPriority(current) -> candidate
            else -> current
        }
    }

    private fun workshopSetupFailureReasonPriority(reason: String): Int {
        return when {
            reason.contains("could not be opened over USB", ignoreCase = true) -> 120
            reason.contains("connection was lost while writing required fuse settings", ignoreCase = true) -> 115
            reason.contains("target did not respond", ignoreCase = true) -> 110
            reason.contains("programmer tool was not found", ignoreCase = true) -> 105
            reason.contains("missing USB support", ignoreCase = true) -> 105
            reason.contains("PowerShell is required", ignoreCase = true) -> 105
            reason.contains("could not read the device fuse settings", ignoreCase = true) -> 100
            reason.contains("fuse verification failed", ignoreCase = true) -> 100
            reason.contains("No compatible programmer and target were detected.", ignoreCase = true) -> 80
            reason.contains("setup stopped during", ignoreCase = true) -> 30
            reason.contains("failed with exit code", ignoreCase = true) -> 20
            else -> 60
        }
    }

    private fun augmentWorkshopToolEnvironment(environment: MutableMap<String, String>) {
        val pathKey = environment.keys.firstOrNull { it.equals("Path", ignoreCase = true) } ?: "Path"
        val existingEntries = environment[pathKey]
            .orEmpty()
            .split(File.pathSeparatorChar)
            .map(String::trim)
            .filter(String::isNotBlank)
        val augmentedEntries = buildList {
            addAll(existingEntries)
            addAll(workshopToolDirectories())
        }.distinctBy { it.lowercase() }
        environment[pathKey] = augmentedEntries.joinToString(File.pathSeparator)
    }

    private fun workshopToolDirectories(): List<String> {
        val osName = System.getProperty("os.name").orEmpty()
        if (osName.contains("Windows", ignoreCase = true)) {
            return windowsPythonScriptsDirectories()
        }

        val home = System.getProperty("user.home").orEmpty()
        val candidates = buildList {
            if (home.isNotBlank()) {
                add(File(home, ".local/bin").absolutePath)
                add(File(home, "bin").absolutePath)
            }
            if (osName.contains("Mac", ignoreCase = true)) {
                add("/opt/homebrew/bin")
                add("/usr/local/bin")
            }
        }
        return candidates
            .filter { path -> File(path).isDirectory }
            .distinct()
    }

    private fun windowsPythonScriptsDirectories(): List<String> {
        val roots = listOfNotNull(
            System.getenv("APPDATA")?.let { File(it, "Python") },
            System.getenv("LOCALAPPDATA")?.let { File(it, "Python") },
            System.getenv("LOCALAPPDATA")?.let { File(it, "Programs\\Python") },
        )
        val pythonScriptDirectories = roots
            .asSequence()
            .filter(File::isDirectory)
            .flatMap { root ->
                root.listFiles()
                    .orEmpty()
                    .asSequence()
                    .map { File(it, "Scripts") }
                    .filter { it.isDirectory }
                    .map { it.absolutePath }
            }
            .distinctBy { it.lowercase() }
            .toList()
        val userBinDirectories = listOfNotNull(
            System.getenv("USERPROFILE")?.let { File(it, ".local\\bin").absolutePath },
        ).filter { path -> File(path).isDirectory }

        return (pythonScriptDirectories + userBinDirectories)
            .distinctBy { it.lowercase() }
    }

    private data class WorkshopSetupProgress(
        val completed: Int,
        val label: String,
        val activity: Boolean = false,
        val activityEnd: Int = completed,
    )

    private fun stripTerminalFormatting(text: String): String {
        return text.replace(Regex("""\u001B\[[0-?]*[ -/]*[@-~]"""), "")
    }

    private fun workshopSetupFailureReason(line: String): String? {
        return workshopSetupFailureReason(line, productLabel = "SignalSlinger")
    }

    private fun workshopSetupFailureReason(line: String, productLabel: String): String? {
        val trimmed = line.trim().removePrefix("|").trim()
        parseStableWorkshopSetupLine(trimmed)?.let { stableLine ->
            if (stableLine.kind == "SS_SETUP_ERROR") {
                return stableWorkshopSetupFailureReason(stableLine.tokens, productLabel)
            }
        }
        if (trimmed.contains("No CMSIS-DAP devices found", ignoreCase = true)) {
            return "No compatible Atmel-ICE/CMSIS-DAP programmer was found. Connect the programmer to this computer, connect it to the $productLabel programmer header, then try again."
        }
        if (trimmed.contains("Unable to connect to USB device", ignoreCase = true)) {
            return "The programmer was found but could not be opened over USB. Unplug/replug the programmer and try again."
        }
        val reportsMissingPyusb =
            (
                trimmed.contains("No module named 'usb'", ignoreCase = true) ||
                    trimmed.contains("No module named usb", ignoreCase = true)
            ) &&
                !trimmed.contains("If this fails", ignoreCase = true)
        if (reportsMissingPyusb) {
            return "The pymcuprog Python environment is missing USB support.\n\nRun:\npython -m pip install pyusb\n\nIf SerialSlinger still cannot use pymcuprog after that, close and reopen the app and make sure your Python Scripts folder is on PATH."
        }
        if (trimmed.contains("pymcuprog command not found", ignoreCase = true)) {
            return "The pymcuprog programmer tool was not found.\n\nRun:\npython -m pip install pymcuprog pyusb\n\nIf SerialSlinger still cannot find pymcuprog after that, close and reopen the app.\n\nIf it still is not found, add your Python Scripts folder to PATH, then reopen SerialSlinger.\n\nCommon Windows locations:\n%APPDATA%\\Python\\Python3xx\\Scripts\n%LOCALAPPDATA%\\Python\\pythoncore-3.xx*\\Scripts\n%LOCALAPPDATA%\\Programs\\Python\\Python3xx\\Scripts"
        }
        if (trimmed.contains("No programming backend found", ignoreCase = true)) {
            return "No supported programming tool was found.\n\nOn macOS or Linux, install Python, pymcuprog, and pyusb.\nOn Windows, install Microchip Studio or run:\npython -m pip install pymcuprog pyusb\n\nIf you install new command-line tools while SerialSlinger is already open, close and reopen the app before trying again."
        }
        if (trimmed.startsWith("- pymcuprog:", ignoreCase = true)) {
            return "The pymcuprog programmer tool is required for this setup path.\n\nRun:\npython -m pip install pymcuprog pyusb\n\nIf SerialSlinger still cannot find pymcuprog after that, close and reopen the app.\n\nIf it still is not found, add your Python Scripts folder to PATH, then reopen SerialSlinger.\n\nCommon Windows locations:\n%APPDATA%\\Python\\Python3xx\\Scripts\n%LOCALAPPDATA%\\Python\\pythoncore-3.xx*\\Scripts\n%LOCALAPPDATA%\\Programs\\Python\\Python3xx\\Scripts"
        }
        if (trimmed.startsWith("- Python:", ignoreCase = true)) {
            return "Python is required before SerialSlinger can install the bootloader with pymcuprog.\n\nInstall Python 3 from python.org. During install, enable the option to add Python to PATH.\n\nAfter Python is installed, open PowerShell and run:\npython -m pip install pymcuprog pyusb\n\nThen close and reopen SerialSlinger before trying Install Bootloader again."
        }
        if (trimmed.startsWith("- atprogram:", ignoreCase = true)) {
            return "Microchip Studio atprogram.exe was not found.\n\nInstall Microchip Studio 7 on Windows, or use PowerShell 7 with pymcuprog instead.\n\nFor the pymcuprog path, open PowerShell and run:\npython -m pip install pymcuprog pyusb\n\nIf SerialSlinger is already open after installing tools, close and reopen it before trying again."
        }
        if (trimmed.startsWith("- PowerShell:", ignoreCase = true)) {
            return "PowerShell is required for the $productLabel setup scripts.\n\nInstall PowerShell 7 from Microsoft, then close and reopen SerialSlinger before trying again."
        }
        if (trimmed.contains("parameter name 'CheckProgrammer'", ignoreCase = true)) {
            return "The selected $productLabel setup package has out-of-date setup scripts. Choose Download Latest to refresh the saved package, then try again."
        }
        if (trimmed.contains("Atmel Studio atprogram.exe not found", ignoreCase = true)) {
            return "The validation script tried to use Windows atprogram.exe, which is not available on this Mac.\n\nInstall PowerShell 7, Python 3, pymcuprog, and pyusb, then try Install Bootloader again:\npython -m pip install pymcuprog pyusb"
        }
        if (trimmed.contains("Bootloader serial validation failed", ignoreCase = true)) {
            return "Bootloader serial validation failed after programming.\n\nDisconnect and reconnect the $productLabel serial cable, make sure the correct serial port is selected, then use Reload Device Data. If the device does not respond, try Install Bootloader again with the programmer still connected."
        }
        if (trimmed.contains("Read fuses failed", ignoreCase = true)) {
            return "SerialSlinger could not read the device fuse settings through the programmer.\n\nUnplug and reconnect the programmer, make sure the $productLabel is powered, check the programmer connection, then try Install Bootloader again."
        }
        if (trimmed.contains("Fuse verification failed", ignoreCase = true)) {
            return "$trimmed\n\nUnplug and reconnect the programmer, make sure the $productLabel is powered, check the programmer connection, then try Install Bootloader again."
        }
        if (trimmed.contains("failed with exit code", ignoreCase = true)) {
            return "$trimmed\n\nTry the operation again after checking the programmer connection, $productLabel power, and the selected serial port."
        }
        return null
    }

    private data class StableWorkshopSetupLine(
        val kind: String,
        val tokens: Map<String, String>,
    )

    private fun parseStableWorkshopSetupLine(line: String): StableWorkshopSetupLine? {
        val parts = line.split(Regex("\\s+")).filter(String::isNotBlank)
        val kind = parts.firstOrNull()?.takeIf { it.startsWith("SS_SETUP_") } ?: return null
        val tokens = parts.drop(1)
            .mapNotNull { token ->
                val separator = token.indexOf('=')
                if (separator <= 0) {
                    null
                } else {
                    token.substring(0, separator) to token.substring(separator + 1)
                }
            }
            .toMap()
        return StableWorkshopSetupLine(kind, tokens)
    }

    private fun stableWorkshopSetupFailureReason(tokens: Map<String, String>): String {
        return stableWorkshopSetupFailureReason(tokens, productLabel = "SignalSlinger")
    }

    private fun stableWorkshopSetupFailureReason(tokens: Map<String, String>, productLabel: String): String {
        return when (tokens["code"]) {
            "no_programmer" -> {
                val step = tokens["step"].orEmpty()
                if (step.startsWith("write_fuse_offset_", ignoreCase = true)) {
                    return "The programmer connection was lost while writing required fuse settings.\n\nUnplug and reconnect the programmer, make sure the $productLabel stays powered, then try Install Bootloader again."
                }
                val supportedTools = formatSupportedProgrammerList(tokens["detail"])
                buildString {
                    append("No compatible programmer and target were detected.")
                    if (supportedTools != null) {
                        append("\n\nSupported programmers: ")
                        append(supportedTools)
                    }
                    append("\n\nConnect the programmer to this computer, connect it to the $productLabel programmer header, make sure the board is powered, then try again.")
                }
            }
            "missing_pymcuprog" ->
                "The pymcuprog programmer tool was not found.\n\nRun:\npython -m pip install pymcuprog pyusb\n\nIf SerialSlinger still cannot find pymcuprog after that, close and reopen the app.\n\nIf it still is not found, add your Python Scripts folder to PATH, then reopen SerialSlinger.\n\nCommon Windows locations:\n%APPDATA%\\Python\\Python3xx\\Scripts\n%LOCALAPPDATA%\\Python\\pythoncore-3.xx*\\Scripts\n%LOCALAPPDATA%\\Programs\\Python\\Python3xx\\Scripts"
            "missing_pyusb" ->
                "The pymcuprog Python environment is missing USB support.\n\nRun:\npython -m pip install pyusb\n\nIf SerialSlinger still cannot use pymcuprog after that, close and reopen the app and make sure your Python Scripts folder is on PATH."
            "usb_access_denied" ->
                "The programmer was found but could not be opened over USB. Unplug/replug the programmer and check USB permissions, then try again."
            "target_not_detected" ->
                "The programmer was found, but the $productLabel target did not respond. Check target power and the programmer connection, then try again."
            "missing_prereq" ->
                "$productLabel setup cannot continue because a required tool or file is missing: ${tokens["detail"] ?: "unknown"}.\n\nInstall the missing prerequisite, close and reopen SerialSlinger if you changed PATH, then try Install Bootloader again."
            "unsupported_backend" ->
                "$productLabel setup cannot continue with the selected programming backend.\n\nInstall avrdude, close and reopen SerialSlinger if you changed PATH, then try Install Bootloader again."
            else ->
                "$productLabel setup stopped during ${tokens["step"] ?: "setup"}.\n\nCheck the programmer connection, $productLabel power, and selected hardware/serial port, then try Install Bootloader again.\n\nSee the session log for details."
        }
    }

    private fun formatSupportedProgrammerList(detail: String?): String? {
        val tools = detail
            ?.removePrefix("tools_")
            ?.substringBefore("_exit_")
            ?.split(Regex("[,_]+"))
            ?.mapNotNull { tool ->
                when (tool.lowercase()) {
                    "atmelice" -> "Atmel-ICE"
                    "pickit4" -> "MPLAB PICkit 4"
                    "snap" -> "MPLAB Snap"
                    "powerdebugger" -> "Power Debugger"
                    "edbg" -> "EDBG"
                    "medbg" -> "mEDBG"
                    "nedbg" -> "nEDBG"
                    else -> tool.takeIf(String::isNotBlank)
                }
            }
            ?.filter(String::isNotBlank)
            .orEmpty()

        return when (tools.size) {
            0 -> null
            1 -> tools.single()
            2 -> tools.joinToString(" and ")
            else -> tools.dropLast(1).joinToString(", ") + ", and " + tools.last()
        }
    }

    private fun defaultWorkshopSetupFailureReason(stepName: String): String? {
        return when (stepName) {
            "Checking tools" ->
                "This computer is not ready to install the SignalSlinger bootloader yet. The setup tool reported a missing prerequisite."
            "Checking programmer" ->
                "SerialSlinger could not confirm access to a compatible Atmel-ICE/CMSIS-DAP programmer. Check the programmer USB connection and the UPDI connection to SignalSlinger, then try again."
            "Programming" ->
                "Programming did not complete. Check the programmer connection, SignalSlinger power, and selected serial port, then try again."
            else -> null
        }
    }

    private fun userFacingWorkshopSetupProgress(line: String, stepName: String): WorkshopSetupProgress? {
        val trimmed = line.trim()
        val isProgramming = stepName == "Programming"
        if (isProgramming) {
            avrdudeProgressPercent(trimmed)?.let { percent ->
                return when {
                    trimmed.startsWith("Writing", ignoreCase = true) ->
                        WorkshopSetupProgress(60 + (percent * 18 / 100), "Writing flash")
                    trimmed.startsWith("Reading", ignoreCase = true) ->
                        WorkshopSetupProgress(78 + (percent * 8 / 100), "Verifying flash")
                    else -> null
                }
            }
            if (trimmed.startsWith("Reading", ignoreCase = true)) {
                return WorkshopSetupProgress(
                    completed = 82,
                    label = "Verifying flash. This may take several minutes.",
                    activity = true,
                    activityEnd = 92,
                )
            }
        }
        return when {
            trimmed.startsWith("Connecting to", ignoreCase = true) ->
                WorkshopSetupProgress(if (isProgramming) 48 else 22, "Connecting to programmer")
            trimmed.startsWith("Pinging device", ignoreCase = true) ->
                WorkshopSetupProgress(if (isProgramming) 52 else 24, "Checking device")
            trimmed.startsWith("Reading", ignoreCase = true) ->
                WorkshopSetupProgress(if (isProgramming) 55 else 25, "Reading device settings")
            trimmed.startsWith("Erasing device", ignoreCase = true) ->
                WorkshopSetupProgress(60, "Erasing device")
            trimmed.startsWith("Writing from hex file", ignoreCase = true) || trimmed.startsWith("Writing flash", ignoreCase = true) ->
                WorkshopSetupProgress(70, "Writing bootloader")
            trimmed.startsWith("Verifying flash", ignoreCase = true) ->
                WorkshopSetupProgress(82, "Verifying bootloader")
            trimmed.startsWith("Programming required fuses", ignoreCase = true) ->
                WorkshopSetupProgress(88, "Writing device configuration")
            trimmed.startsWith("Running bootloader serial validation", ignoreCase = true) ->
                WorkshopSetupProgress(94, "Checking installed bootloader")
            trimmed.startsWith("Bootloader provisioning completed successfully", ignoreCase = true) ->
                WorkshopSetupProgress(100, "Done")
            else -> null
        }
    }

    private fun avrdudeProgressPercent(line: String): Int? {
        if (!line.contains("|")) {
            return null
        }
        return Regex("""\b(\d{1,3})%\b""")
            .find(line)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.coerceIn(0, 100)
    }

    private fun confirmSignalSlingerFuseWrite(
        manifest: SignalSlingerReleaseInfo,
        port: String?,
    ): Boolean {
        val setup = manifest.workshopSetup ?: return false
        val setupTarget = if (port != null) {
            "It will run the package setup tool on port `$port` and explicitly allow fuse writes."
        } else {
            "It will run the package setup tool through the connected programmer and explicitly allow fuse writes.\n\nSerial communication will not be checked because bare-PCB setup was selected."
        }
        val confirmed = AtomicBoolean(false)
        SwingUtilities.invokeAndWait {
            hideBusyDialog()
            val choice = JOptionPane.showOptionDialog(
                this,
                "This will install the SignalSlinger bootloader for ${manifest.board}.\n\n" +
                    "$setupTarget\n\n" +
                    "Expected fuse settings:\n" +
                    "BOOTSIZE=${setup.fuseBootSize}\n" +
                    "CODESIZE=${setup.fuseCodeSize}\n\n" +
                    "Only continue if an appropriate programmer is connected, the board is powered, and the selected board is correct.",
                "Confirm Fuse Write",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf("Continue", "Cancel"),
                "Continue",
            )
            confirmed.set(choice == 0)
            if (confirmed.get() && backgroundWorkInProgress) {
                scheduleBusyDialog("Installing SignalSlinger bootloader...")
            }
        }
        return confirmed.get()
    }

    private fun confirmArduconFuseWrite(
        manifest: ArduconReleaseInfo,
        port: String?,
    ): Boolean {
        val setup = manifest.workshopSetup ?: return false
        val setupTarget = if (port != null) {
            "It will run the package setup tool on port `$port` and explicitly allow fuse writes."
        } else {
            "It will run the package setup tool through the connected programmer and explicitly allow fuse writes.\n\nSerial communication will not be checked because no loaded Arducon serial port was selected."
        }
        val confirmed = AtomicBoolean(false)
        SwingUtilities.invokeAndWait {
            hideBusyDialog()
            val choice = JOptionPane.showOptionDialog(
                this,
                "This will install the Arducon bootloader for ${manifest.board}.\n\n" +
                    "$setupTarget\n\n" +
                    arduconFuseConfirmationText(setup) +
                    "Only continue if an appropriate programmer is connected, the board is powered, and the selected board is correct.",
                "Confirm Fuse Write",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf("Continue", "Cancel"),
                "Continue",
            )
            confirmed.set(choice == 0)
            if (confirmed.get() && backgroundWorkInProgress) {
                scheduleBusyDialog("Installing Arducon bootloader...")
            }
        }
        return confirmed.get()
    }

    private fun friendlyArduconBootloaderInstallFailureMessage(exception: Exception): String {
        val details = rootMessage(exception)
        return if (
            details.contains("setup tools needed", ignoreCase = true) ||
            details.contains("setup launcher", ignoreCase = true) ||
            details.contains("first-install metadata", ignoreCase = true) ||
            details.contains("workshop setup", ignoreCase = true)
        ) {
            details
        } else {
            "Arducon bootloader installation failed.\n\n$details"
        }
    }

    private fun playCompletionBeep() {
        if (playMacSystemSound()) {
            return
        }
        runCatching {
            Toolkit.getDefaultToolkit().beep()
        }
    }

    private fun playMacSystemSound(): Boolean {
        val osName = System.getProperty("os.name").orEmpty()
        if (!osName.contains("Mac", ignoreCase = true)) {
            return false
        }
        val soundFile = File("/System/Library/Sounds/Glass.aiff")
        if (!soundFile.isFile) {
            return false
        }
        return runCatching {
            ProcessBuilder("afplay", soundFile.absolutePath).start()
            true
        }.getOrDefault(false)
    }

    private fun setAutomaticFirmwareUpdatesEnabled(enabled: Boolean) {
        if (displayPreferences.automaticFirmwareUpdatesEnabled == enabled) {
            return
        }
        displayPreferences = displayPreferences.copy(automaticFirmwareUpdatesEnabled = enabled)
        persistDisplayPreferences()
        if (::automaticFirmwareUpdatesMenuItem.isInitialized) {
            automaticFirmwareUpdatesMenuItem.isSelected = enabled
        }
        setStatus(
            if (enabled) {
                "Automatic firmware updates enabled."
            } else {
                "Automatic firmware updates disabled."
            },
        )
    }

    private fun updateSignalSlingerFromReleaseInfo(
        portPath: String,
        manifestFile: File,
        recoverAlreadyWaiting: Boolean,
        allowAppHardwareMismatch: Boolean = false,
    ) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating SignalSlinger",
            busyDialogPrimaryMessage = "Updating SignalSlinger...",
            exitProtectionOperation = "Updating SignalSlinger firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update SignalSlinger")
            try {
                performSignalSlingerUpdateWithRecoveryFallback(
                    portPath = portPath,
                    manifestFile = manifestFile,
                    recoverAlreadyWaiting = recoverAlreadyWaiting,
                    allowAppHardwareMismatch = allowAppHardwareMismatch,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                if (exception.isAlreadyCurrentUpdate()) {
                    val message = friendlyUpdateFailureMessage(exception)
                    logEntries += DesktopLogEntry(message, DesktopLogCategory.APP)
                    SwingUtilities.invokeLater {
                        finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
                        setStatus("SignalSlinger is already up to date.")
                        showAppMessageDialog(message)
                    }
                    return@runInBackground
                }
                if (handleSignalSlingerUpdateCancellation(exception, logEntries)) {
                    return@runInBackground
                }
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
                }
                throw IllegalStateException(friendlyUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun updateArduconFromReleaseInfo(
        portPath: String,
        manifestFile: File,
    ) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating Arducon",
            busyDialogPrimaryMessage = "Updating Arducon...",
            exitProtectionOperation = "Updating Arducon firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update Arducon")
            try {
                performArduconUpdate(
                    portPath = portPath,
                    manifestFile = manifestFile,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                if (exception.isArduconAlreadyCurrentUpdate()) {
                    val message = friendlyArduconUpdateFailureMessage(exception)
                    logEntries += DesktopLogEntry(message, DesktopLogCategory.APP)
                    SwingUtilities.invokeLater {
                        finishFirmwareUpdateLog("Update Arducon", logEntries)
                        setStatus("Arducon is already up to date.")
                        showAppMessageDialog(message)
                    }
                    return@runInBackground
                }
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update Arducon", logEntries)
                }
                throw IllegalStateException(friendlyArduconUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun updateArduconFromLatestGitHubRelease(portPath: String) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating Arducon",
            busyDialogPrimaryMessage = "Updating Arducon...",
            exitProtectionOperation = "Updating Arducon firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update Arducon")
            try {
                val firmwareVersion = loadedSnapshot?.info?.softwareVersion?.trim()
                val selection = ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).selectLatestForUpdate(
                    currentFirmwareVersion = firmwareVersion,
                )
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                selection.downloadFailure?.let { failure ->
                    logEntries += DesktopLogEntry("GitHub update check failed: $failure", DesktopLogCategory.APP)
                }
                if (selection.source == ArduconReleaseSelectionSource.RESIDENT && selection.downloadFailure != null) {
                    require(confirmResidentArduconUpdate(selection.release.version, selection.release.board, selection.downloadFailure)) {
                        "Update cancelled."
                    }
                }
                performArduconUpdate(
                    portPath = portPath,
                    manifestFile = selection.manifestFile,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                if (exception.isArduconAlreadyCurrentUpdate()) {
                    val message = friendlyArduconUpdateFailureMessage(exception)
                    logEntries += DesktopLogEntry(message, DesktopLogCategory.APP)
                    SwingUtilities.invokeLater {
                        finishFirmwareUpdateLog("Update Arducon", logEntries)
                        setStatus("Arducon is already up to date.")
                        showAppMessageDialog(message)
                    }
                    return@runInBackground
                }
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update Arducon", logEntries)
                }
                throw IllegalStateException(friendlyArduconUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun updateArduconFromGitHubReleaseVersion(
        portPath: String,
        requestedVersion: String,
    ) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating Arducon",
            busyDialogPrimaryMessage = "Updating Arducon...",
            exitProtectionOperation = "Updating Arducon firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update Arducon")
            try {
                val selection = ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).selectGitHubReleaseForUpdate(requestedVersion)
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                performArduconUpdate(
                    portPath = portPath,
                    manifestFile = selection.manifestFile,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update Arducon", logEntries)
                }
                throw IllegalStateException(friendlyArduconUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun updateSignalSlingerFromLatestGitHubRelease(
        portPath: String,
        recoverAlreadyWaiting: Boolean,
        overrideBoard: String?,
    ) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating SignalSlinger",
            busyDialogPrimaryMessage = "Updating SignalSlinger...",
            exitProtectionOperation = "Updating SignalSlinger firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update SignalSlinger")
            try {
                val hardwareBuild = loadedSnapshot?.info?.hardwareBuild?.trim().orEmpty()
                require(hardwareBuild.isNotBlank() || overrideBoard != null) {
                    "Load the attached SignalSlinger before downloading an update so SerialSlinger can choose the correct hardware package."
                }
                val requestedHardware = hardwareBuild.ifBlank {
                    DesktopSignalSlingerRecoverySupport.hardwareBuildForBoard(overrideBoard.orEmpty())
                }
                val firmwareVersion = loadedSnapshot?.info?.softwareVersion?.trim()
                val selection = SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).selectLatestForUpdate(
                    hardwareBuild = requestedHardware,
                    currentFirmwareVersion = firmwareVersion,
                    overrideBoard = overrideBoard,
                )
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                selection.downloadFailure?.let { failure ->
                    logEntries += DesktopLogEntry("GitHub update check failed: $failure", DesktopLogCategory.APP)
                }
                if (selection.source == SignalSlingerReleaseSelectionSource.RESIDENT && selection.downloadFailure != null) {
                    require(confirmResidentSignalSlingerUpdate(selection.release.version, selection.release.board, selection.downloadFailure)) {
                        "Update cancelled."
                    }
                }
                performSignalSlingerUpdateWithRecoveryFallback(
                    portPath = portPath,
                    manifestFile = selection.manifestFile,
                    recoverAlreadyWaiting = recoverAlreadyWaiting,
                    allowAppHardwareMismatch = overrideBoard != null,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                if (handleSignalSlingerUpdateCancellation(exception, logEntries)) {
                    return@runInBackground
                }
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
                }
                throw IllegalStateException(friendlyUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun updateSignalSlingerFromGitHubReleaseVersion(
        portPath: String,
        recoverAlreadyWaiting: Boolean,
        overrideBoard: String?,
        requestedVersion: String,
    ) {
        runInBackground(
            status = "Preparing update...",
            showBusyDialog = true,
            busyDialogTitle = "Updating SignalSlinger",
            busyDialogPrimaryMessage = "Updating SignalSlinger...",
            exitProtectionOperation = "Updating SignalSlinger firmware",
        ) {
            val logEntries = streamingFirmwareUpdateLog("Update SignalSlinger")
            try {
                val hardwareBuild = loadedSnapshot?.info?.hardwareBuild?.trim().orEmpty()
                require(hardwareBuild.isNotBlank() || overrideBoard != null) {
                    "Load the attached SignalSlinger before downloading an update so SerialSlinger can choose the correct hardware package."
                }
                val requestedHardware = hardwareBuild.ifBlank {
                    DesktopSignalSlingerRecoverySupport.hardwareBuildForBoard(overrideBoard.orEmpty())
                }
                val selection = SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).selectGitHubReleaseForUpdate(
                    hardwareBuild = requestedHardware,
                    releaseVersion = requestedVersion,
                    overrideBoard = overrideBoard,
                )
                logEntries += DesktopLogEntry(selection.message, DesktopLogCategory.APP)
                performSignalSlingerUpdateWithRecoveryFallback(
                    portPath = portPath,
                    manifestFile = selection.manifestFile,
                    recoverAlreadyWaiting = recoverAlreadyWaiting,
                    allowAppHardwareMismatch = overrideBoard != null,
                    logEntries = logEntries,
                )
            } catch (exception: Exception) {
                if (handleSignalSlingerUpdateCancellation(exception, logEntries)) {
                    return@runInBackground
                }
                SwingUtilities.invokeLater {
                    finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
                }
                throw IllegalStateException(friendlyUpdateFailureMessage(exception), exception)
            }
        }
    }

    private fun performSignalSlingerUpdateWithRecoveryFallback(
        portPath: String,
        manifestFile: File,
        recoverAlreadyWaiting: Boolean,
        allowAppHardwareMismatch: Boolean = false,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        try {
            performSignalSlingerUpdate(
                portPath = portPath,
                manifestFile = manifestFile,
                recoverAlreadyWaiting = recoverAlreadyWaiting,
                allowAppHardwareMismatch = allowAppHardwareMismatch,
                logEntries = logEntries,
            )
        } catch (exception: Exception) {
            if (
                !recoverAlreadyWaiting &&
                !allowAppHardwareMismatch &&
                isHardwarePackageMismatchFailure(exception)
            ) {
                if (!confirmSignalSlingerHardwarePackageMismatch(exception)) {
                    throw SignalSlingerUpdateCancelledException(friendlyUpdateFailureMessage(exception), exception)
                }
                logEntries += DesktopLogEntry(
                    "Connected firmware hardware did not match the selected update package; continuing at user request.",
                    DesktopLogCategory.APP,
                )
                performSignalSlingerUpdate(
                    portPath = portPath,
                    manifestFile = manifestFile,
                    recoverAlreadyWaiting = recoverAlreadyWaiting,
                    allowAppHardwareMismatch = true,
                    logEntries = logEntries,
                )
                return
            }
            if (
                recoverAlreadyWaiting ||
                allowAppHardwareMismatch ||
                exception.isAlreadyCurrentUpdate() ||
                !isRecoverableNormalUpdateEntryFailure(exception) ||
                !confirmSignalSlingerRecoveryUpdateRetry(exception)
            ) {
                throw exception
            }
            logEntries += DesktopLogEntry(
                "Normal update startup failed; retrying as Recovery Update at user request.",
                DesktopLogCategory.APP,
            )
            performSignalSlingerUpdate(
                portPath = portPath,
                manifestFile = manifestFile,
                recoverAlreadyWaiting = true,
                allowAppHardwareMismatch = false,
                logEntries = logEntries,
            )
        }
    }

    private fun handleSignalSlingerUpdateCancellation(
        exception: Exception,
        logEntries: MutableList<DesktopLogEntry>,
    ): Boolean {
        if (exception !is SignalSlingerUpdateCancelledException) {
            return false
        }
        val message = exception.message ?: "Update cancelled."
        logEntries += DesktopLogEntry(message, DesktopLogCategory.APP)
        SwingUtilities.invokeLater {
            finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
            setStatus("Error: ${message.lineSequence().firstOrNull().orEmpty().ifBlank { "Update cancelled." }}")
        }
        return true
    }

    private fun performArduconUpdate(
        portPath: String,
        manifestFile: File,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        fun log(message: String, category: DesktopLogCategory = DesktopLogCategory.APP) {
            logEntries += DesktopLogEntry(message, category)
        }

        log("Preparing Arducon update from ${manifestFile.name}.")
        val manifest = ArduconFirmwareUpdate.parseReleaseInfo(Files.readString(manifestFile.toPath()))
        ArduconFirmwareUpdate.validateReleaseManifest(manifest)
        val updateFile = manifest.updateFile()
        val hexFile = manifestFile.parentFile.resolve(updateFile.fileName)
        require(hexFile.isFile) {
            "The update file `${updateFile.fileName}` was not found next to `${manifestFile.name}`."
        }
        val hexBytes = Files.readAllBytes(hexFile.toPath())
        setBusyProgress(5, 100, "Checking file")
        ArduconFirmwareUpdate.verifyReleaseFileHash(updateFile, hexBytes)
        val hexText = hexBytes.decodeToString()
        log("Checked update file ${updateFile.fileName} (${hexBytes.size} bytes).")

        try {
            currentTransport?.disconnect()
        } catch (_: Exception) {
        }
        currentTransport = null
        currentConnectedPortPath = null
        markCurrentStateDisconnected("Arducon update is using the serial port.")

        val delegate = DesktopFirmwareUpdateTransport(
            portDescriptor = portPath,
            stopBitsForBaudRate = arduconStopBitsForBaudRate(manifest.firmwareUpdate.appBaud),
            pulseTargetResetWithControlLines = false,
        )
        val updateTransport = loggingFirmwareUpdateTransport(delegate, logEntries)
        try {
            ArduconFirmwareUpdate.performUpdate(
                transport = updateTransport,
                release = manifest,
                hexText = hexText,
                progress = { progress ->
                    val total = progress.totalPages.coerceAtLeast(1)
                    val completed = progress.completedPages.coerceIn(0, total)
                    val percent = when (progress.stage) {
                        "Preparing update" -> 10
                        "Verifying update" -> 20 + (completed * 70 / total)
                        "Sending update" -> 20 + (completed * 70 / total)
                        "Restarting Arducon" -> 95
                        else -> 10
                    }
                    progress.detail?.let { detail -> log(detail) }
                    val progressLabel =
                        if (progress.stage == "Restarting Arducon" && !progress.detail.isNullOrBlank()) {
                            progress.detail
                        } else {
                            userFacingFirmwareUpdateStage(progress.stage)
                        }
                    setBusyProgress(percent, 100, progressLabel)
                },
            )
        } finally {
            updateTransport.disconnect()
        }

        log("Arducon update completed: ${manifest.product} ${manifest.version} ${manifest.board}.")
        setBusyProgress(96, 100, "Reloading Arducon")
        val refreshedConnection = runCatching {
            loadPortWithAliasFallback(portPath)
        }.onFailure { failure ->
            log("Arducon update completed, but the visible device information could not be refreshed: ${failure.message ?: failure::class.simpleName}")
        }.getOrNull()
        SwingUtilities.invokeLater {
            finishFirmwareUpdateLog("Update Arducon", logEntries)
            if (refreshedConnection != null) {
                selectPort(refreshedConnection.portPath)
                applyLoadedConnection(
                    refreshedConnection.copy(
                        loadLogTitle = "Update Arducon",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "Reloaded Arducon after firmware update so the visible device information reflects the installed firmware.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    ),
                )
            } else {
                clearFormForUnread()
                showConnectionIndicator(
                    ConnectionIndicatorState.DISCONNECTED,
                    "Arducon update completed, but the device did not reload. Reconnect Arducon and click Find Device.",
                )
            }
            setStatus(
                if (refreshedConnection != null) {
                    "Arducon update completed."
                } else {
                    "Arducon update completed, but the device did not reload."
                },
            )
        }
    }

    private fun performSignalSlingerUpdate(
        portPath: String,
        manifestFile: File,
        recoverAlreadyWaiting: Boolean,
        allowAppHardwareMismatch: Boolean = false,
        logEntries: MutableList<DesktopLogEntry>,
    ) {
        fun log(message: String, category: DesktopLogCategory = DesktopLogCategory.APP) {
            logEntries += DesktopLogEntry(message, category)
        }

        log("Preparing SignalSlinger update from ${manifestFile.name}.")
        val manifest = SignalSlingerFirmwareUpdate.parseReleaseInfo(Files.readString(manifestFile.toPath()))
        val backupStore = FirmwareSettingsBackupStore(desktopFirmwareSettingsBackupDirectory())
        val updateFile = manifest.updateFile()
        val hexFile = manifestFile.parentFile.resolve(updateFile.fileName)
        require(hexFile.isFile) {
            "The update file `${updateFile.fileName}` was not found next to `${manifestFile.name}`."
        }
        val hexBytes = Files.readAllBytes(hexFile.toPath())
        setBusyProgress(5, 100, "Checking file")
        SignalSlingerFirmwareUpdate.verifyReleaseFileHash(updateFile, hexBytes)
        val hexText = hexBytes.decodeToString()
        log("Checked update file ${updateFile.fileName} (${hexBytes.size} bytes).")
        val backupFile = if (!recoverAlreadyWaiting) {
            backupStore.save(
                requireNotNull(loadedSnapshot) { "Load SignalSlinger settings before updating firmware." },
                manifest.version,
            ).also { log("Saved a temporary settings backup before firmware update.") }
        } else {
            null
        }

        try {
            currentTransport?.disconnect()
        } catch (_: Exception) {
        }
        currentTransport = null
        currentConnectedPortPath = null
        markCurrentStateDisconnected("SignalSlinger update is using the serial port.")

        val delegate = DesktopFirmwareUpdateTransport(portPath)
        val updateTransport = loggingFirmwareUpdateTransport(delegate, logEntries)
        try {
            SignalSlingerFirmwareUpdate.performUpdate(
                transport = updateTransport,
                release = manifest,
                hexText = hexText,
                recoverAlreadyWaiting = recoverAlreadyWaiting,
                allowAppHardwareMismatch = allowAppHardwareMismatch,
                progress = { progress ->
                    val total = progress.totalPages.coerceAtLeast(1)
                    val completed = progress.completedPages.coerceIn(0, total)
                    val percent = when (progress.stage) {
                        "Preparing update" -> 10
                        "Verifying update" -> 20 + (completed * 70 / total)
                        "Sending update" -> 20 + (completed * 70 / total)
                        "Restarting SignalSlinger" -> 95
                        else -> 10
                    }
                    progress.detail?.let { detail -> log(detail) }
                    setBusyProgress(percent, 100, userFacingFirmwareUpdateStage(progress.stage))
                },
            )
        } finally {
            updateTransport.disconnect()
        }

        log("SignalSlinger update completed: ${manifest.product} ${manifest.version} ${manifest.board}.")
        setBusyProgress(96, 100, "Reloading SignalSlinger")
        var refreshedConnection = runCatching {
            loadPortWithAliasFallback(portPath)
        }.onFailure { failure ->
            log("SignalSlinger update completed, but the visible device information could not be refreshed: ${failure.message ?: failure::class.simpleName}")
        }.getOrNull()
        if (backupFile != null && refreshedConnection != null) {
            val initialConnection = refreshedConnection
            val backup = backupStore.load(backupFile)
            val initialSnapshot = initialConnection.result.state.snapshot
                ?: error("Updated SignalSlinger did not report settings.")
            backup.requireMatches(initialSnapshot)
            val initialDifferences = backup.restorationDifferences(initialSnapshot)
            if (initialDifferences.isEmpty()) {
                if (backup.canDeleteAfterSuccessfulVerification(initialSnapshot)) {
                    backupStore.delete(backupFile)
                    log("Verified saved settings remained intact after the firmware update; no restore was needed. Removed the temporary backup.")
                } else {
                    log("Verified saved settings remained intact after the firmware update. Kept the temporary backup because this firmware does not report the unit identity; a later verified update will remove it.")
                }
            } else {
                log("Settings requiring restoration after the firmware update: ${initialDifferences.joinToString("; ")}.")
                DeviceSessionController.submitEdits(
                    state = initialConnection.result.state,
                    editedSettings = EditableDeviceSettings.fromDeviceSettings(
                        backup.settingsForRestore(initialSnapshot.settings),
                    ),
                    transport = initialConnection.transport,
                )
                val supplementalCommands = backup.supplementalRestoreCommands(initialSnapshot)
                if (supplementalCommands.isNotEmpty()) {
                    initialConnection.transport.sendCommands(supplementalCommands)
                    initialConnection.transport.readAvailableLines()
                }
                log("Restored and read back the saved settings after EEPROM migration.")
                initialConnection.transport.sendCommands(listOf("RST"))
                runCatching { initialConnection.transport.readAvailableLines() }
                initialConnection.transport.disconnect()
                val verified = backup.verifyRestoredAfterReboot(
                    attempts = FIRMWARE_SETTINGS_REBOOT_VERIFICATION_ATTEMPTS,
                    beforeAttempt = { Thread.sleep(FIRMWARE_SETTINGS_REBOOT_RETRY_DELAY_MS) },
                    load = { loadPortWithAliasFallback(portPath) },
                    snapshotOf = { candidate ->
                        candidate.result.state.snapshot
                            ?: error("SignalSlinger did not reload after settings restore.")
                    },
                    discardRejected = { candidate -> candidate.transport.disconnect() },
                    onRetry = { attempt, failure ->
                        log(
                            "Settings verification attempt $attempt did not match after reboot; " +
                                "waiting and retrying: ${failure.message.orEmpty()}",
                        )
                    },
                )
                val verifiedSnapshot = verified.result.state.snapshot
                    ?: error("SignalSlinger did not reload after settings restore.")
                if (backup.canDeleteAfterSuccessfulVerification(verifiedSnapshot)) {
                    backupStore.delete(backupFile)
                    log("Verified restored settings after reboot and removed the temporary backup.")
                } else {
                    log("Verified restored settings after reboot. Kept the temporary backup because this firmware does not report the unit identity; a later verified update will remove it.")
                }
                refreshedConnection = verified
            }
        }
        var postUpdateTimeSyncFailure: String? = null
        refreshedConnection?.let { connection ->
            synchronizeTimeAfterFirmwareUpdate(
                connection = connection,
                manualTimeUpdatingEnabled = displayPreferences.timeSetMode == TimeSetMode.MANUAL,
                logEntries = logEntries,
            ).fold(
                onSuccess = { refreshedConnection = it },
                onFailure = { failure ->
                    postUpdateTimeSyncFailure = rootMessage(failure)
                    log(
                        "SignalSlinger firmware was updated, but its clock could not be synchronized: " +
                            postUpdateTimeSyncFailure,
                    )
                },
            )
        }
        SwingUtilities.invokeLater {
            finishFirmwareUpdateLog("Update SignalSlinger", logEntries)
            if (refreshedConnection != null) {
                selectPort(refreshedConnection.portPath)
                applyLoadedConnection(
                    refreshedConnection.copy(
                        loadLogTitle = "Update SignalSlinger",
                        loadLogLeadEntries = listOf(
                            DesktopLogEntry(
                                "Reloaded SignalSlinger after firmware update so the visible device information reflects the installed firmware.",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    ),
                )
            } else {
                clearFormForUnread()
            }
            setStatus(
                if (postUpdateTimeSyncFailure == null) {
                    "SignalSlinger update completed."
                } else {
                    "SignalSlinger update completed; device time sync failed."
                },
            )
            val message = when {
                postUpdateTimeSyncFailure != null ->
                    "SignalSlinger update completed, but SerialSlinger could not synchronize the device time.\n\n" +
                        postUpdateTimeSyncFailure
                refreshedConnection?.clockSyncDeclined == true ->
                    "SignalSlinger update completed. Clock synchronization was cancelled."
                refreshedConnection != null ->
                    "SignalSlinger update completed.\n\nThe displayed device information has been refreshed."
                else ->
                    "SignalSlinger update completed.\n\nSerialSlinger could not refresh the displayed device information. Use Reload SignalSlinger Data to refresh it."
            }
            playCompletionBeep()
            showAppMessageDialog(message)
            // The completion dialog restores its previous focus owner when it closes. Queue this
            // afterward so Pattern Text or another settings field cannot regain focus.
            SwingUtilities.invokeLater {
                requestFindDeviceFocus()
            }
        }
    }

    private fun synchronizeTimeAfterFirmwareUpdate(
        connection: LoadedConnection,
        manualTimeUpdatingEnabled: Boolean,
        logEntries: MutableList<DesktopLogEntry>,
    ): Result<LoadedConnection> = runCatching {
        val snapshot = requireNotNull(connection.result.state.snapshot) {
            "Updated SignalSlinger did not report settings for device time synchronization."
        }
        when (FirmwareUpdateTimeSyncPolicy.decide(manualTimeUpdatingEnabled, snapshot)) {
            FirmwareUpdateTimeSyncDecision.SKIP_MANUAL_MODE -> {
                logEntries += DesktopLogEntry(
                    "Skipped post-update device time synchronization because Manual time updating is enabled.",
                )
                return@runCatching connection
            }
            FirmwareUpdateTimeSyncDecision.SKIP_UNSUPPORTED -> {
                logEntries += DesktopLogEntry(
                    "Skipped post-update device time synchronization because this firmware does not report time-setting support.",
                )
                return@runCatching connection
            }
            FirmwareUpdateTimeSyncDecision.SYNC -> Unit
        }

        val confirmed = TargetPowerConfirmation.confirmClockWrite(snapshot) {
            confirmTargetPower(it, "Set Clock", "Synchronizing device time...")
        }
        if (!confirmed) {
            logEntries += DesktopLogEntry("Skipped post-update clock sync at the power check.")
            return@runCatching connection.copy(clockSyncDeclined = true)
        }
        // The updated unit is not yet the frame's active connection.
        val syncResult = DeviceSessionController.withVerifiedDevice(
            connection.transport, snapshot.info.deviceIdentityObservation(), connection.portPath, eventChange = false,
        ) {
            performAlignedTimeSync(connection.transport, connection.result.state, snapshot)
        }
        val finalAttempt = syncResult.finalAttempt
        require(syncResult.succeeded) {
            finalAttempt.phaseErrorMillis?.let { phase ->
                "Device time sync remained outside tolerance (${DesktopInputSupport.formatSignedDurationMillis(phase)})."
            } ?: "Device time sync could not be verified."
        }
        logEntries += DesktopLogEntry("Synchronized device time after firmware update.")
        logEntries += buildSyncLogEntries(syncResult.attempts, syncResult.latencySamples)
        connection.copy(
            result = connection.result.copy(
                state = finalAttempt.state,
            ),
            clockAnchor = ClockDisplayAnchor(
                currentTimeCompact = finalAttempt.state.snapshot?.settings?.currentTimeCompact,
                referenceTime = finalAttempt.verificationSamples.lastOrNull()?.midpointAt,
                phaseErrorMillis = finalAttempt.phaseErrorMillis,
            ),
        )
    }

    private fun userFacingFirmwareUpdateStage(stage: String): String =
        when (stage) {
            "Preparing update" -> "Preparing update"
            "Checking file" -> "Checking file"
            "Sending update" -> "Sending update"
            "Verifying update" -> "Verifying update"
            "Restarting SignalSlinger" -> "Restarting SignalSlinger"
            "Restarting Arducon" -> "Restarting Arducon"
            else -> "Updating device"
        }

    private fun confirmResidentSignalSlingerUpdate(
        version: String,
        board: String,
        downloadFailure: String,
    ): Boolean {
        val confirmed = AtomicBoolean(false)
        SwingUtilities.invokeAndWait {
            val choice = JOptionPane.showConfirmDialog(
                this,
                "SerialSlinger could not download the latest update.\n\nUse the resident SignalSlinger $version update for $board?",
                "Update SignalSlinger",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
            )
            confirmed.set(choice == JOptionPane.YES_OPTION)
        }
        if (!confirmed.get()) {
            appendLog(
                "Update SignalSlinger",
                listOf(DesktopLogEntry("GitHub update check failed: $downloadFailure", DesktopLogCategory.APP)),
            )
        }
        return confirmed.get()
    }

    private fun confirmResidentArduconUpdate(
        version: String,
        board: String,
        downloadFailure: String,
    ): Boolean {
        val confirmed = AtomicBoolean(false)
        SwingUtilities.invokeAndWait {
            val choice = JOptionPane.showConfirmDialog(
                this,
                "The latest Arducon update could not be downloaded.\n\nUse the resident Arducon $version update for $board?",
                "Update Arducon",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
            )
            confirmed.set(choice == JOptionPane.YES_OPTION)
        }
        if (!confirmed.get()) {
            appendLog(
                "Update Arducon",
                listOf(DesktopLogEntry("GitHub update check failed: $downloadFailure", DesktopLogCategory.APP)),
            )
        }
        return confirmed.get()
    }

    private fun confirmSignalSlingerRecoveryUpdateRetry(exception: Exception): Boolean {
        val confirmed = AtomicBoolean(false)
        val details = rootMessage(exception)
        SwingUtilities.invokeAndWait {
            val choice = JOptionPane.showOptionDialog(
                this,
                "SerialSlinger could not confirm that SignalSlinger is running normally.\n\n" +
                    "It may already be waiting for a recovery update after an interrupted update.\n\n" +
                    "$details\n\n" +
                    "Try Recovery Update now?",
                "Update SignalSlinger",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf("Try Recovery Update", "Cancel"),
                "Try Recovery Update",
            )
            confirmed.set(choice == 0)
        }
        return confirmed.get()
    }

    private fun confirmSignalSlingerHardwarePackageMismatch(exception: Exception): Boolean {
        val confirmed = AtomicBoolean(false)
        val details = rootMessage(exception)
        SwingUtilities.invokeAndWait {
            val choice = JOptionPane.showOptionDialog(
                this,
                "The selected update package is for different SignalSlinger hardware than the firmware currently reports.\n\n" +
                    "$details\n\n" +
                    "Only continue if you intentionally want to change the installed firmware hardware version.",
                "Update SignalSlinger",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                arrayOf("Continue", "Cancel"),
                "Cancel",
            )
            confirmed.set(choice == 0)
        }
        return confirmed.get()
    }

    private fun desktopSignalSlingerReleaseCacheDirectory(): File {
        val home = System.getProperty("user.home").orEmpty().ifBlank { "." }
        return File(home, ".serialslinger/signalslinger-updates")
    }

    private fun desktopFirmwareSettingsBackupDirectory(): File {
        val home = System.getProperty("user.home").orEmpty().ifBlank { "." }
        return File(home, ".serialslinger/firmware-settings-backups")
    }

    private fun desktopArduconReleaseCacheDirectory(): File {
        val home = System.getProperty("user.home").orEmpty().ifBlank { "." }
        return File(home, ".serialslinger/arducon-updates")
    }

    private fun arduconWorkshopSetupSummary(workshopSetup: ArduconWorkshopSetup): String {
        return buildString {
            append("Workshop setup:")
            if (workshopSetup.bootSectionPages != null) {
                append(" boot section ${workshopSetup.bootSectionPages} pages")
            }
            val fuseParts = listOfNotNull(
                workshopSetup.fuseBootSize?.let { "BOOTSIZE=$it" },
                workshopSetup.fuseCodeSize?.let { "CODESIZE=$it" },
                workshopSetup.highFuseTarget?.let { "high fuse=$it" },
                workshopSetup.highFuseTargetPreserveEeprom?.let { "high fuse with EEPROM preserve=$it" },
                workshopSetup.extendedFuseBodLevelTarget?.let { "extended fuse BODLEVEL=$it" },
            )
            if (fuseParts.isNotEmpty()) {
                if (workshopSetup.bootSectionPages != null) {
                    append(", ")
                } else {
                    append(" ")
                }
                append(fuseParts.joinToString(", "))
            }
        }
    }

    private fun arduconFuseConfirmationText(setup: ArduconWorkshopSetup): String {
        val lines = listOfNotNull(
            setup.bootSectionPages?.let { "Boot section: $it pages" },
            setup.fuseBootSize?.let { "BOOTSIZE=$it" },
            setup.fuseCodeSize?.let { "CODESIZE=$it" },
            setup.highFuseTarget?.let { "High fuse target: $it" },
            setup.highFuseTargetPreserveEeprom?.let { "High fuse target preserving EEPROM: $it" },
            setup.extendedFuseBodLevelTarget?.let { "Extended fuse BODLEVEL target: $it" },
            setup.extendedFuseBodLevelDescription?.let { "Extended fuse BODLEVEL: $it" },
        )
        return if (lines.isEmpty()) {
            ""
        } else {
            "Expected fuse settings:\n${lines.joinToString("\n")}\n\n"
        }
    }

    private fun isHardwarePackageMismatchFailure(exception: Exception): Boolean {
        val failureDetails = rootMessage(exception)
        return failureDetails.contains("does not match package board", ignoreCase = true)
    }

    private fun isRecoverableNormalUpdateEntryFailure(exception: Exception): Boolean {
        val failureDetails = rootMessage(exception)
        return failureDetails.contains("could not confirm SignalSlinger firmware update support", ignoreCase = true) ||
            failureDetails.contains("did not enter update mode", ignoreCase = true) ||
            failureDetails.contains("did not respond in update mode", ignoreCase = true) ||
            failureDetails.contains("No response", ignoreCase = true)
    }

    private fun rootMessage(exception: Throwable): String {
        var cause: Throwable? = exception
        while (cause != null) {
            cause.message?.takeIf { it.isNotBlank() }?.let { return it }
            cause = cause.cause
        }
        return exception.toString()
    }

    private fun friendlyUpdateFailureMessage(exception: Exception): String {
        val failureDetails = rootMessage(exception)
        return when {
            exception.isAlreadyCurrentUpdate() -> failureDetails
            failureDetails.contains("does not support firmware updates", ignoreCase = true) ->
                "This SignalSlinger is too old to update automatically.\n\n$failureDetails"
            failureDetails.contains("does not match package board", ignoreCase = true) ||
                failureDetails.contains("correct hardware package", ignoreCase = true) ->
                "This update file is for different SignalSlinger hardware.\n\n$failureDetails"
            failureDetails.contains("hash mismatch", ignoreCase = true) ||
                failureDetails.contains("size mismatch", ignoreCase = true) ->
                "SerialSlinger could not verify the update file.\n\n$failureDetails"
            failureDetails.contains("could not confirm the updated firmware", ignoreCase = true) ||
                failureDetails.contains("did not enter update mode", ignoreCase = true) ||
                failureDetails.contains("did not respond in update mode", ignoreCase = true) ->
                "The update was interrupted or SignalSlinger did not restart as expected.\n\nReconnect SignalSlinger and try Update Connected Device again.\n\n$failureDetails"
            failureDetails.contains("did not survive reboot verification", ignoreCase = true) ->
                "SignalSlinger firmware was installed, but settings verification failed.\n\n" +
                    "The temporary settings backup was kept so the settings can be recovered.\n\n$failureDetails"
            else -> "SignalSlinger update failed.\n\n$failureDetails"
        }
    }

    private fun friendlyArduconUpdateFailureMessage(exception: Exception): String {
        val failureDetails = rootMessage(exception)
        return when {
            exception.isArduconAlreadyCurrentUpdate() -> failureDetails
            exception.isArduconRestartHandoffFailure() ->
                "Arducon update was verified, but Arducon did not restart.\n\n" +
                    "Manually restart the Arducon by cycling power."
            failureDetails.contains("cannot be downgraded", ignoreCase = true) ||
                failureDetails.contains("bootloader that is not compatible", ignoreCase = true) ->
                "This Arducon cannot be downgraded to the selected firmware.\n\n$failureDetails"
            failureDetails.contains("hash mismatch", ignoreCase = true) ||
                failureDetails.contains("size mismatch", ignoreCase = true) ->
                "The Arducon update file could not be verified.\n\n$failureDetails"
            failureDetails.contains("does not match package", ignoreCase = true) ||
                failureDetails.contains("product", ignoreCase = true) ||
                failureDetails.contains("protocol", ignoreCase = true) ->
                "This update package is not compatible with the attached Arducon.\n\n$failureDetails"
            failureDetails.contains("did not enter update mode", ignoreCase = true) ||
                failureDetails.contains("did not respond", ignoreCase = true) ||
                failureDetails.contains("could not confirm the updated firmware", ignoreCase = true) ||
                failureDetails.contains("updated Arducon firmware could not be confirmed", ignoreCase = true) ->
                "The update was interrupted or Arducon did not restart as expected.\n\nReconnect Arducon and try Update Arducon Firmware again.\n\n$failureDetails"
            else -> "Arducon update failed.\n\n$failureDetails"
        }
    }

    private fun Throwable.isAlreadyCurrentUpdate(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current is SignalSlingerAlreadyCurrentException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun Throwable.isArduconAlreadyCurrentUpdate(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current is ArduconAlreadyCurrentException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun Throwable.isArduconRestartHandoffFailure(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current is ArduconRestartHandoffException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun loggingFirmwareUpdateTransport(
        delegate: SignalSlingerFirmwareUpdateTransport,
        logEntries: MutableList<DesktopLogEntry>,
    ): SignalSlingerFirmwareUpdateTransport {
        fun log(message: String) {
            logEntries += DesktopLogEntry(message, DesktopLogCategory.SERIAL)
        }

        return object : SignalSlingerFirmwareUpdateTransport {
            override fun connect(baudRate: Int) {
                log("Opening update connection at $baudRate baud.")
                delegate.connect(baudRate)
            }

            override fun reconfigureBaudRate(baudRate: Int): Boolean {
                log("Switching update connection to $baudRate baud.")
                return delegate.reconfigureBaudRate(baudRate)
            }

            override fun disconnect() {
                delegate.disconnect()
            }

            override fun pulseTargetReset(): Boolean {
                val pulsed = delegate.pulseTargetReset()
                if (pulsed) {
                    log("Pulsed target reset.")
                }
                return pulsed
            }

            override fun writeAscii(text: String) {
                log("TX ${text.toLogFragment()}")
                delegate.writeAscii(text)
            }

            override fun writeBytes(bytes: ByteArray) {
                log("TX ${firmwareFrameLogLabel(bytes)}")
                delegate.writeBytes(bytes)
            }

            override fun readBytes(timeoutMs: Long): ByteArray {
                val bytes = delegate.readBytes(timeoutMs)
                if (bytes.isNotEmpty()) {
                    log("RX binary bytes=${bytes.size}")
                }
                return bytes
            }

            override fun readLines(timeoutMs: Long): List<String> {
                val lines = delegate.readLines(timeoutMs)
                lines.forEach { line -> log("RX ${line.toLogFragment()}") }
                return lines
            }
        }
    }

    private fun firmwareFrameLogLabel(bytes: ByteArray): String {
        if (bytes.isEmpty()) {
            return "<empty binary frame>"
        }
        val command = bytes[0].toInt().toChar()
        if ((bytes[0].toInt() and 0xFF) == 0x55 && bytes.size >= 3) {
            val wordAddress = (bytes[1].toInt() and 0xFF) or ((bytes[2].toInt() and 0xFF) shl 8)
            return "U frame addr=0x" + (wordAddress * 2).toString(16).uppercase().padStart(8, '0') + " bytes=${bytes.size}"
        }
        if ((bytes[0].toInt() and 0xFF) == 0x64 && bytes.size >= 4) {
            val length = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
            return "d frame pageBytes=$length memory=${bytes[3].toInt().toChar()} bytes=${bytes.size}"
        }
        if ((bytes[0].toInt() and 0xFF) == 0x74 && bytes.size >= 4) {
            val length = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
            return "t frame pageBytes=$length memory=${bytes[3].toInt().toChar()} bytes=${bytes.size}"
        }
        val address =
            if (bytes.size >= 5) {
                (bytes[1].toInt() and 0xFF) or
                    ((bytes[2].toInt() and 0xFF) shl 8) or
                    ((bytes[3].toInt() and 0xFF) shl 16) or
                    ((bytes[4].toInt() and 0xFF) shl 24)
            } else {
                null
            }
        return buildString {
            append(command)
            append(" frame")
            if (address != null) {
                append(" addr=0x")
                append(address.toString(16).uppercase().padStart(8, '0'))
            }
            append(" bytes=")
            append(bytes.size)
        }
    }

    private fun String.toLogFragment(): String {
        return buildString {
            append('"')
            this@toLogFragment.forEach { ch ->
                when (ch) {
                    '\r' -> append("\\r")
                    '\n' -> append("\\n")
                    '\t' -> append("\\t")
                    in ' '..'~' -> append(ch)
                    else -> append("\\u").append(ch.code.toString(16).uppercase().padStart(4, '0'))
                }
            }
            append('"')
        }
    }

    private fun appendWriteLog(
        title: String,
        writePlan: WritePlan,
        result: DeviceSubmitResult,
        leadEntries: List<DesktopLogEntry> = emptyList(),
        preRefreshResult: DeviceLoadResult? = null,
        refreshResult: DeviceLoadResult? = null,
        comparedFieldKeys: List<SettingKey>? = null,
    ) {
        val entries = mutableListOf<DesktopLogEntry>()
        val changedFieldKeys = writePlan.changes.map { it.fieldKey }
        if (preRefreshResult != null) {
            entries += DesktopLogEntry(
                message = "Refreshing attached device snapshot before comparing clone settings.",
                category = DesktopLogCategory.APP,
                timestampMs = preRefreshResult.traceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
            )
            entries += traceEntriesToLogEntries(preRefreshResult.traceEntries, suffix = "(target)")
        }
        entries += leadEntries
        entries += traceEntriesToLogEntries(result.submitTraceEntries)
        entries += traceEntriesToLogEntries(result.readbackTraceEntries, suffix = "(readback)")
        if (result.verifications.isNotEmpty()) {
            val verificationTimestampMs = latestTimestamp(
                result.readbackTraceEntries,
                result.submitTraceEntries,
            )
            entries += result.verifications.map { verification ->
                val scheduleDetails = if (verification.fieldKey in setOf(SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN)) {
                    " expected=${verification.expectedValue} actual=${verification.actualValue}"
                } else ""
                DesktopLogEntry(
                    message = "${verification.fieldKey}: ${if (verification.verified) "OK" else "MISMATCH"}$scheduleDetails",
                    category = DesktopLogCategory.DEVICE,
                    timestampMs = verificationTimestampMs,
                )
            }
        }
        if (refreshResult != null) {
            entries += DesktopLogEntry(
                message = "Refreshing device snapshot after write.",
                category = DesktopLogCategory.APP,
                timestampMs = refreshResult.traceEntries.firstOrNull()?.timestampMs ?: System.currentTimeMillis(),
            )
            entries += traceEntriesToLogEntries(refreshResult.traceEntries, suffix = "(refresh)")
        }
        entries += buildWriteSummaryEntries(
            writePlan = writePlan,
            comparedFieldKeys = comparedFieldKeys,
            changedFieldKeys = changedFieldKeys,
            timestampMs = latestTimestamp(
                refreshResult?.traceEntries,
                preRefreshResult?.traceEntries,
                result.readbackTraceEntries,
                result.submitTraceEntries,
            ),
        )
        if (changedFieldKeys.any { it in setOf(SettingKey.START_TIME, SettingKey.FINISH_TIME, SettingKey.DAYS_TO_RUN) }) {
            result.state.snapshot?.settings?.let { settings ->
                entries += SchedulePresentation.scheduleLines(settings).map { DesktopLogEntry(it, DesktopLogCategory.DEVICE) }
            }
        }
        appendLog(title, entries)
    }

    private fun describeSettingKey(fieldKey: SettingKey): String {
        return when (fieldKey) {
            SettingKey.STATION_ID -> "Station ID"
            SettingKey.EVENT_TYPE -> "Event Type"
            SettingKey.FOX_ROLE -> "Fox Role"
            SettingKey.ARDUCON_FOX_ROLE -> "Fox Role"
            SettingKey.PATTERN_TEXT -> "Pattern Text"
            SettingKey.ID_CODE_SPEED_WPM -> "ID Speed"
            SettingKey.PATTERN_CODE_SPEED_WPM -> "Pattern Speed"
            SettingKey.CURRENT_TIME -> "Device Time"
            SettingKey.START_TIME -> "Start Time"
            SettingKey.FINISH_TIME -> "Finish Time"
            SettingKey.DAYS_TO_RUN -> "Days To Run"
            SettingKey.DEFAULT_FREQUENCY_HZ -> "Frequency"
            SettingKey.LOW_FREQUENCY_HZ -> "Frequency 1"
            SettingKey.MEDIUM_FREQUENCY_HZ -> "Frequency 2"
            SettingKey.HIGH_FREQUENCY_HZ -> "Frequency 3"
            SettingKey.BEACON_FREQUENCY_HZ -> "Frequency B"
            SettingKey.LOW_BATTERY_THRESHOLD_VOLTS -> "Low Battery Threshold"
            SettingKey.EXTERNAL_BATTERY_CONTROL_MODE -> "Battery Mode"
            SettingKey.TRANSMISSIONS_ENABLED -> "Transmissions"
            SettingKey.DTMF_PASSWORD -> "DTMF Password"
            SettingKey.AM_TONE_FREQUENCY -> "AM Tone"
            SettingKey.PTT_RESET_SETTING -> "PTT Reset"
            SettingKey.TEMPERATURE_CALIBRATION -> "Temperature Calibration"
        }
    }

    private fun formatSettingValue(fieldKey: SettingKey, value: Any?): String {
        return when (fieldKey) {
            SettingKey.EVENT_TYPE -> (value as? EventType)?.toString().orEmpty()
            SettingKey.FOX_ROLE -> (value as? FoxRole)?.toString() ?: "Not Set"
            SettingKey.ARDUCON_FOX_ROLE -> EventProfileSupport.arduconFoxRoleForDesignator(value as? Int)?.roleName ?: "Not Set"
            SettingKey.ID_CODE_SPEED_WPM,
            SettingKey.PATTERN_CODE_SPEED_WPM,
            -> value?.let { "$it WPM" } ?: "Not Set"
            SettingKey.CURRENT_TIME,
            SettingKey.START_TIME,
            SettingKey.FINISH_TIME,
            -> DesktopInputSupport.formatCompactTimestampOrNotSet(value as? String)
            SettingKey.DEFAULT_FREQUENCY_HZ,
            SettingKey.LOW_FREQUENCY_HZ,
            SettingKey.MEDIUM_FREQUENCY_HZ,
            SettingKey.HIGH_FREQUENCY_HZ,
            SettingKey.BEACON_FREQUENCY_HZ,
            -> formatFrequencyForDisplay(value as? Long)
            SettingKey.LOW_BATTERY_THRESHOLD_VOLTS -> value?.toString() ?: "Not Set"
            SettingKey.EXTERNAL_BATTERY_CONTROL_MODE -> (value as? ExternalBatteryControlMode)?.toString() ?: "Not Set"
            SettingKey.TRANSMISSIONS_ENABLED -> if (value == true) "Enabled" else "Disabled"
            SettingKey.AM_TONE_FREQUENCY -> (value as? Int)?.let { "AM ${formatAmToneSetting(it)}" } ?: "Not Set"
            SettingKey.PTT_RESET_SETTING -> formatPttResetSetting(value as? Int)
            SettingKey.TEMPERATURE_CALIBRATION -> TemperatureCalibrationSupport.format(value as? Int)
            else -> value?.toString() ?: "Not Set"
        }
    }

    private fun traceEntriesToLogEntries(
        traceEntries: List<SerialTraceEntry>,
        suffix: String = "",
    ): List<DesktopLogEntry> {
        return traceEntries.map { trace ->
            DesktopLogEntry(
                message = "${trace.direction.label}$suffix ${trace.payload}",
                category = DesktopLogCategory.SERIAL,
                timestampMs = trace.timestampMs,
            )
        }
    }

    private fun buildWriteSummaryEntries(
        writePlan: WritePlan,
        comparedFieldKeys: List<SettingKey>?,
        changedFieldKeys: List<SettingKey>,
        timestampMs: Long,
    ): List<DesktopLogEntry> {
        if (comparedFieldKeys != null) {
            val alreadyMatchedKeys = comparedFieldKeys.filterNot { it in changedFieldKeys }
            return buildList {
                add(
                    DesktopLogEntry(
                        "Fields compared: ${comparedFieldKeys.joinToString(", ") { describeSettingKey(it) }}",
                        DesktopLogCategory.APP,
                        timestampMs,
                    ),
                )
                if (changedFieldKeys.isEmpty()) {
                    add(
                        DesktopLogEntry(
                            "Fields written: none",
                            DesktopLogCategory.APP,
                            timestampMs,
                        ),
                    )
                } else {
                    add(
                        DesktopLogEntry(
                            "Fields written:",
                            DesktopLogCategory.APP,
                            timestampMs,
                        ),
                    )
                    addAll(
                        writePlan.changes.map { change ->
                            DesktopLogEntry(
                                "${describeSettingKey(change.fieldKey)} = ${formatSettingValue(change.fieldKey, change.newValue)}",
                                DesktopLogCategory.APP,
                                timestampMs,
                            )
                        },
                    )
                }
                if (alreadyMatchedKeys.isNotEmpty()) {
                    add(
                        DesktopLogEntry(
                            "Fields already matched: ${alreadyMatchedKeys.joinToString(", ") { describeSettingKey(it) }}",
                            DesktopLogCategory.APP,
                            timestampMs,
                        ),
                    )
                }
            }
        }

        if (writePlan.changes.isEmpty()) {
            return listOf(
                DesktopLogEntry(
                    "No differing settings needed to be written.",
                    DesktopLogCategory.APP,
                    timestampMs,
                ),
            )
        }

        return buildList {
            add(DesktopLogEntry("Planned writes:", DesktopLogCategory.APP, timestampMs))
            addAll(
                writePlan.changes.map { change ->
                    DesktopLogEntry(
                        "${describeSettingKey(change.fieldKey)} = ${formatSettingValue(change.fieldKey, change.newValue)}",
                        DesktopLogCategory.APP,
                        timestampMs,
                    )
                },
            )
        }
    }

    private fun latestTimestamp(vararg traceGroups: List<SerialTraceEntry>?): Long {
        return traceGroups.asSequence()
            .filterNotNull()
            .flatMap { it.asSequence() }
            .maxOfOrNull { it.timestampMs }
            ?: System.currentTimeMillis()
    }

    private fun latestTraceTimestamp(traceEntries: List<SerialTraceEntry>): Long {
        return traceEntries.maxOfOrNull { it.timestampMs } ?: System.currentTimeMillis()
    }

    private fun appendSyncLog(
        title: String = "Sync",
        attempts: List<SyncAttempt>,
        latencySamples: List<ClockReadSample>,
    ) {
        appendLog(title, buildSyncLogEntries(attempts, latencySamples))
    }

    private fun buildSyncTraceEntries(result: TimeSyncOperationResult): List<SerialTraceEntry> {
        return buildList {
            result.attempts.forEach { attempt ->
                addAll(attempt.submitResult.submitTraceEntries)
                addAll(attempt.submitResult.readbackTraceEntries)
                attempt.verificationSamples.forEach { sample ->
                    add(SerialTraceEntry(sample.sentAtMs, SerialTraceDirection.TX, sample.command))
                    addAll(
                        sample.responseLines.map { line ->
                            SerialTraceEntry(sample.receivedAtMs, SerialTraceDirection.RX, line)
                        },
                    )
                }
            }
        }
    }

    private fun buildSyncLogEntries(
        attempts: List<SyncAttempt>,
        latencySamples: List<ClockReadSample>,
    ): List<DesktopLogEntry> {
        val entries = mutableListOf<DesktopLogEntry>()
        if (latencySamples.isNotEmpty()) {
            val medianRtt = DesktopInputSupport.medianMillis(latencySamples.map { it.roundTripMillis })
            entries += DesktopLogEntry(
                "Clock probe RTT median: ${DesktopInputSupport.formatSignedDurationMillis(medianRtt)}",
                DesktopLogCategory.APP,
                latencySamples.first().receivedAtMs,
            )
        }
        attempts.forEachIndexed { index, attempt ->
            val attemptTimestampMs = latestTimestamp(
                attempt.submitResult.readbackTraceEntries,
                attempt.submitResult.submitTraceEntries,
            )
            entries += DesktopLogEntry(
                "Attempt ${index + 1}: target ${DesktopInputSupport.formatSystemTimestamp(attempt.targetTime)}, estimated one-way delay ${attempt.estimatedOneWayDelayMillis} ms",
                DesktopLogCategory.APP,
                attemptTimestampMs,
            )
            entries += traceEntriesToLogEntries(attempt.submitResult.submitTraceEntries)
            entries += traceEntriesToLogEntries(attempt.submitResult.readbackTraceEntries, suffix = "(readback)")
            attempt.verificationSamples.forEach { sample ->
                entries += DesktopLogEntry("TX(verify) ${sample.command}", DesktopLogCategory.SERIAL, sample.sentAtMs)
                sample.responseLines.forEach { line ->
                    entries += DesktopLogEntry("RX(verify) $line", DesktopLogCategory.SERIAL, sample.receivedAtMs)
                }
            }
            entries += DesktopLogEntry(
                attempt.phaseErrorMillis?.let {
                    "Measured phase error: ${DesktopInputSupport.formatSignedDurationMillis(it)}"
                } ?: "Measured phase error: unavailable",
                DesktopLogCategory.APP,
                attempt.verificationSamples.lastOrNull()?.receivedAtMs ?: attemptTimestampMs,
            )
        }
        return entries
    }

    private fun appendDisableEventLog(
        traceEntries: List<SerialTraceEntry>,
    ) {
        val entries = mutableListOf<DesktopLogEntry>()
        entries += traceEntriesToLogEntries(traceEntries)
        entries += DesktopLogEntry(
            "Finish Time was mirrored to Start Time using CLK F =.",
            DesktopLogCategory.APP,
        )
        appendLog("Disable Event", entries)
    }

    private fun appendLog(title: String, entries: List<DesktopLogEntry>) {
        val rendered = sessionLog.appendSection(title, entries)
        appendRenderedLog(rendered)
    }

    private fun streamingFirmwareUpdateLog(title: String): MutableList<DesktopLogEntry> {
        return DesktopStreamingLogEntries(
            section = sessionLog.beginStreamingSection(title),
            renderedTextSink = { rendered ->
                if (rendered.isNotEmpty()) {
                    if (SwingUtilities.isEventDispatchThread()) {
                        appendRenderedLog(rendered)
                    } else {
                        SwingUtilities.invokeLater {
                            appendRenderedLog(rendered)
                        }
                    }
                }
            },
        )
    }

    private fun finishFirmwareUpdateLog(
        title: String,
        entries: MutableList<DesktopLogEntry>,
    ) {
        if (entries is DesktopStreamingLogEntries) {
            entries.finish()
        } else {
            appendLog(title, entries)
        }
    }

    private fun appendUserActionLog(message: String) {
        appendLog(
            title = "User Action",
            entries = listOf(DesktopLogEntry(message, DesktopLogCategory.USER)),
        )
    }

    private fun installDesktopUserActionLogging() {
        if (desktopUserActionLoggingInstalled) {
            return
        }
        annotateDesktopUserActionComponents()
        Toolkit.getDefaultToolkit().addAWTEventListener(
            desktopUserActionEventListener,
            AWTEvent.MOUSE_EVENT_MASK,
        )
        desktopUserActionLoggingInstalled = true
    }

    private fun annotateDesktopUserActionComponents() {
        setDesktopUserActionLabel(deviceModeCombo, "Device Mode")
        setDesktopUserActionLabel(portComboBox, "Port Selector")
        setDesktopUserActionLabel(rawCommandField, "Manual Command Line")
        setDesktopUserActionLabel(stationIdField, "Station ID")
        setDesktopUserActionLabel(eventTypeCombo, "Event Type")
        setDesktopUserActionLabel(foxRoleCombo, "Fox Role")
        setDesktopUserActionLabel(patternTextField, "Pattern Text")
        setDesktopUserActionLabel(idSpeedField, "ID Speed")
        setDesktopUserActionLabel(devicePatternSpeedField, "Pattern Speed")
        setDesktopUserActionLabel(timedPatternSpeedField, "Pattern Speed")
        setDesktopUserActionLabel(manualTimeSpinner, "Set Device Time")
        setDesktopUserActionLabel(startTimeSpinner, "Start Time")
        setDesktopUserActionLabel(startTimeRelativeField, "Start Time")
        setDesktopUserActionLabel(finishTimeSpinner, "Finish Time")
        setDesktopUserActionLabel(finishTimeRelativeField, "Finish Time")
        setDesktopUserActionLabel(daysField, "Days To Run")
        setDesktopUserActionLabel(lastsField, "Duration")
        setDesktopUserActionLabel(lastsRowLabel, "Duration")
        setDesktopUserActionLabel(frequency1Field, "Frequency 1")
        setDesktopUserActionLabel(frequency2Field, "Frequency 2")
        setDesktopUserActionLabel(frequency3Field, "Frequency 3")
        setDesktopUserActionLabel(frequencyBField, "Frequency B")
        setDesktopUserActionLabel(batteryThresholdField, "Battery Threshold")
        setDesktopUserActionLabel(batteryModeCombo, "External Battery Control Mode")
    }

    private fun setDesktopUserActionLabel(component: JComponent, label: String) {
        component.putClientProperty(USER_ACTION_LABEL_KEY, label)
    }

    private fun handleDesktopUserActionMouseEvent(event: MouseEvent) {
        if (event.id != MouseEvent.MOUSE_CLICKED || event.button != MouseEvent.BUTTON1) {
            return
        }
        val component = event.component ?: return
        if (!belongsToDesktopWindow(component)) {
            return
        }
        val description = resolveDesktopUserActionDescription(component) ?: return
        SwingUtilities.invokeLater {
            appendUserActionLog(description)
        }
    }

    private fun belongsToDesktopWindow(component: Component): Boolean {
        var currentWindow = SwingUtilities.getWindowAncestor(component) ?: return false
        while (true) {
            if (currentWindow === this) {
                return true
            }
            currentWindow = currentWindow.owner ?: return false
        }
    }

    private fun resolveDesktopUserActionDescription(component: Component): String? {
        var current: Component? = component
        while (current != null && current !is Window) {
            if (current is JComponent) {
                val explicitLabel = current.getClientProperty(USER_ACTION_LABEL_KEY) as? String
                if (!explicitLabel.isNullOrBlank()) {
                    return "Clicked $explicitLabel."
                }
            }
            when (current) {
                is JMenuItem -> current.text?.trim()?.takeIf(String::isNotBlank)?.let { return "Clicked $it." }
                is AbstractButton -> current.text?.trim()?.takeIf(String::isNotBlank)?.let { return "Clicked $it." }
                is JLabel -> {
                    if (isDesktopPopupRendererLabel(current)) {
                        current.text?.trim()?.takeIf(String::isNotBlank)?.let { return "Clicked $it." }
                    }
                }
            }
            current = current.parent
        }
        return null
    }

    private fun isDesktopPopupRendererLabel(label: JLabel): Boolean {
        var current: Container? = label.parent
        while (current != null) {
            if (current is javax.swing.CellRendererPane || current is javax.swing.JPopupMenu || current is JList<*>) {
                return true
            }
            current = current.parent
        }
        return false
    }

    private fun formatEventTypeLabel(eventType: EventType): String =
        eventType.name.lowercase().replaceFirstChar { it.uppercase() }

    private fun runInBackground(
        status: String,
        showErrorDialog: Boolean = true,
        showBusyDialog: Boolean = true,
        busyDialogTitle: String = "Please Wait",
        busyDialogPrimaryMessage: String? = null,
        verifyConnectedIdentity: Boolean = true,
        operationSnapshot: DeviceSnapshot? = loadedSnapshot,
        operationTransport: DesktopSerialTransport? = currentTransport,
        eventChange: Boolean = false,
        exitProtectionOperation: String? = null,
        onFailure: ((Exception) -> Unit)? = null,
        task: () -> Unit,
    ) {
        if (backgroundWorkInProgress || appMessageDialogVisible) {
            return
        }
        backgroundWorkInProgress = true
        this.exitProtectedOperation = exitProtectionOperation
        busyDialogTitleText = busyDialogTitle
        busyDialogPrimaryText = busyDialogPrimaryMessage
        stopAdvancedDeviceDataRefreshTimer()
        clearBusyProgress()
        setBusy(true)
        setStatus(status)
        if (showBusyDialog) {
            scheduleBusyDialog(status)
        }
        // Bind the check to the edit's snapshot before queued monitoring or reload work can run.
        val portPath = currentConnectedPortPath
        val expected = operationSnapshot?.info?.takeIf {
            verifyConnectedIdentity && it.productName.equals("SignalSlinger", ignoreCase = true)
        }?.deviceIdentityObservation()
        Thread {
            var failure: Exception? = null
            try {
                waitForDeviceDataSampleToFinish()
                if (expected != null) {
                    check(operationTransport != null && operationTransport === currentTransport && portPath != null &&
                        currentState?.connectionState == ConnectionState.CONNECTED) {
                        "The connection changed. Select Find Device and review the settings before trying again."
                    }
                    DeviceSessionController.withVerifiedDevice(operationTransport, expected, portPath, eventChange, task)
                } else {
                    task()
                }
            } catch (exception: Exception) {
                failure = exception
            } finally {
                SwingUtilities.invokeLater {
                    val errorDialogTitle = busyDialogTitleText
                    hideBusyDialog()
                    clearBusyProgress()
                    busyDialogTitleText = "Please Wait"
                    busyDialogPrimaryText = null
                    exitProtectedOperation = null
                    setBusy(false)
                    val exception = failure
                    if (exception == null) {
                        backgroundWorkInProgress = false
                        updateAdvancedDeviceDataRefreshTimer()
                        return@invokeLater
                    }
                    onFailure?.invoke(exception)
                    if (exception is DeviceIdentityCheckException && exception.decision == DeviceIdentityDecision.RELOAD_AND_CANCEL) {
                        appendLog("Device Identity Check", identityProbeFailureLogEntries(exception))
                        backgroundWorkInProgress = false
                        updateAdvancedDeviceDataRefreshTimer()
                        handleConnectedDeviceIdentityChanged(
                            portPath = exception.port,
                            expectedIdentity = exception.expected,
                            observedIdentity = exception.result.observation,
                        )
                        return@invokeLater
                    }
                    try {
                        if (isTransportCommunicationFailure(exception)) {
                            handleTransportCommunicationFailure(
                                message = exception.message ?: exception.toString(),
                                showDialog = showErrorDialog,
                            )
                        } else {
                            val message = exception.message ?: exception.toString()
                            val identityFailure = exception as? DeviceIdentityCheckException
                            appendLog(
                                if (identityFailure != null) "Device Identity Check" else "Error",
                                identityFailure?.let(::identityProbeFailureLogEntries)
                                    ?: listOf(
                                        DesktopLogEntry(
                                            message,
                                            DesktopLogCategory.APP,
                                        ),
                                    ),
                            )
                            setStatus("Error: ${exception.message ?: exception::class.simpleName}")
                            if (showErrorDialog) {
                                showAppMessageDialog(
                                    message,
                                    title = errorDialogTitle,
                                    messageType = JOptionPane.WARNING_MESSAGE,
                                )
                            }
                        }
                    } finally {
                        backgroundWorkInProgress = false
                        updateAdvancedDeviceDataRefreshTimer()
                    }
                }
            }
        }.start()
    }

    private fun waitForDeviceDataSampleToFinish() {
        while (temperatureLogSampleInProgress.get() || connectedDeviceIdentityProbeInProgress.get()) {
            Thread.sleep(25L)
        }
    }

    private fun identityProbeFailureLogEntries(failure: DeviceIdentityCheckException): List<DesktopLogEntry> =
        listOf(DesktopLogEntry(failure.message.orEmpty(), DesktopLogCategory.APP)) +
            traceEntriesToLogEntries(failure.result.traceEntries, suffix = "(identity check)")

    private fun setBusy(isBusy: Boolean) {
        autoDetectButton.isEnabled = !isBusy
        portComboBox.isEnabled = !isBusy
        deviceModeCombo.isEnabled = !isBusy
        if (::updateFirmwareMenuItem.isInitialized) {
            updateFirmwareMenuItem.isEnabled = !isBusy && activeProductUiProfile().supportsFirmwareUpdate
        }
        if (::recoveryUpdateFirmwareMenuItem.isInitialized) {
            recoveryUpdateFirmwareMenuItem.isEnabled =
                !isBusy && selectedDeviceMode() == DeviceMode.SIGNALSLINGER
        }
        rawCommandField.isEnabled =
            !isBusy &&
            rawSerialRowPanel.isVisible &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED
        updateWritableControlAvailability(isBusy)
        if (isBusy) {
            syncTimeButton.isEnabled = false
            setTimeButton.isEnabled = false
            disableEventButton.isEnabled = false
        } else {
            updateDisplayedClockFields()
        }
        updateCloneWorkflowControls(isBusy)
        updateHardwareFaultWarning(loadedSnapshot, isBusy)
        updateApplyButtonState()
    }

    private fun updateWritableControlAvailability(isBusy: Boolean) {
        val connected = currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED
        val stationIdEditingSupported = loadedSnapshot?.capabilities?.supportsStationIdEditing == true
        val eventTypeEditingSupported = loadedSnapshot?.capabilities?.supportsEventTypeEditing == true
        val foxRoleEditingSupported = loadedSnapshot?.capabilities?.supportsFoxRoleEditing == true
        val idCodeSpeedEditingSupported = loadedSnapshot?.capabilities?.supportsIdCodeSpeedEditing == true
        val dtmfPasswordEditingSupported = loadedSnapshot?.capabilities?.supportsDtmfPasswordEditing == true
        val amToneEditingSupported = loadedSnapshot?.capabilities?.supportsAmToneEditing == true
        val pttResetEditingSupported = loadedSnapshot?.capabilities?.supportsPttResetEditing == true
        val temperatureCalibrationEditingSupported = loadedSnapshot?.capabilities?.supportsTemperatureCalibrationEditing == true
        val schedulingSupported = loadedSnapshot?.capabilities?.supportsScheduling == true
        val daysToRunSupported = loadedSnapshot?.capabilities?.supportsDaysToRun != false
        val patternEditingSupported = loadedSnapshot?.capabilities?.supportsPatternEditing == true
        val arduconConnected = loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)
        val frequencyProfilesSupported = loadedSnapshot?.capabilities?.supportsFrequencyProfiles == true
        val externalBatteryControlSupported = loadedSnapshot?.capabilities?.supportsExternalBatteryControl == true
        val writableEnabled = connected && !isBusy
        val patternFieldsEditable = writableEnabled && patternEditingSupported
        val schedulingFieldsEditable =
            writableEnabled &&
            schedulingSupported &&
            loadedSnapshot?.settings?.let { settings ->
                DesktopInputSupport.areSchedulingFieldsEditable(settings.currentTimeCompact)
            } == true
        val finishTimeEditable =
            schedulingFieldsEditable &&
            loadedSnapshot?.settings?.let { settings ->
                canEditRunningSchedule() || DesktopInputSupport.isFinishTimeEditable(
                    startTimeCompact = settings.startTimeCompact,
                    currentTimeCompact = settings.currentTimeCompact,
                )
            } == true

        stationIdField.isEnabled = writableEnabled && stationIdEditingSupported
        eventTypeCombo.isEnabled = writableEnabled && eventTypeEditingSupported && !arduconConnected
        foxRoleCombo.isEnabled = writableEnabled && foxRoleEditingSupported
        dtmfPasswordField.isEnabled = writableEnabled && dtmfPasswordEditingSupported
        amToneField.isEnabled = writableEnabled && amToneEditingSupported
        pttResetField.isEnabled = writableEnabled && pttResetEditingSupported
        updatePatternTextEditability(
            loadedSnapshot?.settings?.eventType ?: (eventTypeCombo.selectedItem as? EventType ?: EventType.NONE),
            loadedSnapshot?.settings?.foxRole ?: foxRoleCombo.selectedItem as? FoxRole,
            patternFieldsEditable,
        )
        idSpeedField.isEnabled = writableEnabled && idCodeSpeedEditingSupported
        devicePatternSpeedField.isEnabled = patternFieldsEditable && !arduconConnected
        timedPatternSpeedField.isEnabled = patternFieldsEditable
        batteryThresholdField.isEnabled = writableEnabled && externalBatteryControlSupported
        batteryModeCombo.isEnabled = writableEnabled && externalBatteryControlSupported
        transmissionsField.isEnabled = true
        val thermalThresholdEditable =
            writableEnabled &&
                displayPreferences.advancedModeEnabled &&
                loadedSnapshot?.capabilities?.supportsExtendedTemperatureReadback == true
        updateThermalShutdownThresholdEditability(thermalThresholdEditable)
        val temperatureCalibrationEditable =
            writableEnabled &&
                displayPreferences.advancedModeEnabled &&
                temperatureCalibrationEditingSupported
        updateTemperatureCalibrationEditability(temperatureCalibrationEditable)

        daysField.isEnabled = schedulingFieldsEditable && daysToRunSupported
        val frequencyFieldsEditable =
            writableEnabled &&
                frequencyProfilesSupported
        frequency1Field.isEnabled = frequencyFieldsEditable
        frequency2Field.isEnabled = frequencyFieldsEditable
        frequency3Field.isEnabled = frequencyFieldsEditable
        frequencyBField.isEnabled = frequencyFieldsEditable

        applyDateTimeEditorCapability(manualTimeSpinner, writableEnabled && schedulingSupported)
        applyDateTimeEditorCapability(startTimeSpinner, schedulingFieldsEditable)
        applyDateTimeEditorCapability(finishTimeSpinner, finishTimeEditable)
        startTimeRelativeField.isEnabled = schedulingFieldsEditable
        finishTimeRelativeField.isEnabled = finishTimeEditable
        startTimeAbsoluteMirrorField.isEnabled = schedulingFieldsEditable
        finishTimeAbsoluteMirrorField.isEnabled = finishTimeEditable
        startTimeRowLabel.isEnabled = schedulingFieldsEditable
        finishTimeRowLabel.isEnabled = finishTimeEditable
        updateLastsRowEditability(schedulingFieldsEditable)
        setTimeButton.isEnabled =
            writableEnabled &&
            schedulingSupported &&
            displayPreferences.timeSetMode == TimeSetMode.MANUAL
        syncTimeButton.isEnabled =
            writableEnabled &&
            schedulingSupported &&
            displayPreferences.timeSetMode == TimeSetMode.SEMI_AUTOMATIC &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED
        if (::championshipSettingsMenuItem.isInitialized) {
            championshipSettingsMenuItem.isEnabled =
                writableEnabled &&
                    ChampionshipSettingsSupport.canOfferChampionshipSettings(loadedSnapshot?.settings)
        }
    }

    private fun updateThermalShutdownThresholdEditability(editable: Boolean) {
        thermalShutdownThresholdField.isEnabled = editable
        thermalShutdownThresholdRowLabel.isEnabled = editable
        thermalShutdownThresholdField.border = if (editable) editableTextFieldBorder else informationalTextFieldBorder
        thermalShutdownThresholdField.background = if (editable) editableTextFieldBackground else readOnlyTextFieldBackground
        thermalShutdownThresholdField.isOpaque = editable
        val thermalCursor =
            if (editable) {
                java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
            } else {
                java.awt.Cursor.getDefaultCursor()
            }
        thermalShutdownThresholdField.cursor = thermalCursor
        thermalShutdownThresholdRowLabel.cursor = thermalCursor
        val tooltip = if (editable) "Click to set thermal shutdown mode and threshold." else null
        thermalShutdownThresholdField.toolTipText = tooltip
        thermalShutdownThresholdRowLabel.toolTipText = tooltip
    }

    private fun updateTemperatureCalibrationEditability(editable: Boolean) {
        temperatureCalibrationField.isEnabled = editable
        temperatureCalibrationRowLabel.isEnabled = editable
        temperatureCalibrationField.border = if (editable) editableTextFieldBorder else informationalTextFieldBorder
        temperatureCalibrationField.background = if (editable) editableTextFieldBackground else readOnlyTextFieldBackground
        temperatureCalibrationField.isOpaque = editable
        val cursor =
            if (editable) {
                java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
            } else {
                java.awt.Cursor.getDefaultCursor()
            }
        temperatureCalibrationField.cursor = cursor
        temperatureCalibrationRowLabel.cursor = cursor
        val tooltip = if (editable) "Click to set temperature calibration." else null
        temperatureCalibrationField.toolTipText = tooltip
        temperatureCalibrationRowLabel.toolTipText = tooltip
    }

    private fun updateLastsRowEditability(enabled: Boolean) {
        lastsField.isEnabled = enabled
        lastsRowLabel.isEnabled = enabled
        val cursor =
            if (enabled) {
                java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR)
            } else {
                java.awt.Cursor.getDefaultCursor()
            }
        lastsField.cursor = cursor
        lastsRowLabel.cursor = cursor
        val tooltip = if (enabled) "Click to choose event duration." else null
        lastsField.toolTipText = tooltip
        lastsRowLabel.toolTipText = tooltip
    }

    private fun currentPatternSpeedField(): JComboBox<String> {
        val eventType = loadedSnapshot?.settings?.eventType ?: EventType.NONE
        return if (DesktopInputSupport.patternSpeedBelongsToTimedEventSettings(eventType)) {
            timedPatternSpeedField
        } else {
            devicePatternSpeedField
        }
    }

    private fun updatePatternTextEditability(eventType: EventType, foxRole: FoxRole?, writableEnabled: Boolean) {
        val editable = writableEnabled && DesktopInputSupport.patternTextIsEditable(eventType, foxRole)
        patternTextField.isEnabled = true
        patternTextField.isEditable = editable
        if (editable) {
            patternTextField.border = editableTextFieldBorder
            patternTextField.background = editableTextFieldBackground
            patternTextField.foreground = editableTextFieldForeground
            patternTextField.isOpaque = true
        } else {
            patternTextField.border = editableTextFieldBorder
            patternTextField.background = readOnlyTextFieldBackground
            patternTextField.foreground = readOnlyTextFieldForeground
            patternTextField.isOpaque = true
        }
        patternTextField.toolTipText = if (editable) {
            "Editable in Foxoring."
        } else if (foxRole?.fixedPatternText != null || foxRole == FoxRole.FREQUENCY_TEST_BEACON) {
            "Pattern text is determined by Fox Role."
        } else {
            "For Classic and Sprint, pattern text is determined by Fox Role."
        }
    }

    private fun configureInformationalField(field: JTextField) {
        field.border = informationalTextFieldBorder
        field.background = editableTextFieldBackground
        field.isOpaque = false
        field.disabledTextColor = field.foreground
    }

    private fun setInformationalFieldText(
        field: JTextField,
        value: String?,
        unreadPlaceholder: Boolean = true,
        alert: Boolean = false,
        success: Boolean = false,
    ) {
        val displayText = value.orEmpty().ifBlank { if (unreadPlaceholder) "Not read" else "" }
        field.text = displayText
        field.foreground = when {
            alert -> alertForeground
            success -> synchronizedForeground
            unreadPlaceholder && displayText == "Not read" -> unreadFieldForeground
            else -> defaultInformationalFieldForeground
        }
        field.disabledTextColor = field.foreground
    }

    private fun setFrequencyDisplayUnit(unit: FrequencyDisplayUnit) {
        if (displayPreferences.frequencyDisplayUnit == unit) {
            return
        }
        displayPreferences = displayPreferences.copy(frequencyDisplayUnit = unit)
        persistDisplayPreferences()
        frequencyKhzMenuItem.isSelected = unit == FrequencyDisplayUnit.KHZ
        frequencyMhzMenuItem.isSelected = unit == FrequencyDisplayUnit.MHZ
        applySnapshotToForm(loadedSnapshot, recalculateClockOffset = false)
        setStatus("Frequency units set to ${if (unit == FrequencyDisplayUnit.MHZ) "MHz" else "kHz"}.")
    }

    private fun setTemperatureDisplayUnit(unit: TemperatureDisplayUnit) {
        if (displayPreferences.temperatureDisplayUnit == unit) {
            return
        }
        displayPreferences = displayPreferences.copy(temperatureDisplayUnit = unit)
        persistDisplayPreferences()
        temperatureCMenuItem.isSelected = unit == TemperatureDisplayUnit.CELSIUS
        temperatureFMenuItem.isSelected = unit == TemperatureDisplayUnit.FAHRENHEIT
        applySnapshotToForm(loadedSnapshot, recalculateClockOffset = false)
        setStatus("Temperature units set to ${if (unit == TemperatureDisplayUnit.CELSIUS) "Celsius" else "Fahrenheit"}.")
    }

    private fun showEnableAdvancedModeDialog() {
        val passcode = JOptionPane.showInputDialog(
            this,
            "Advanced settings can affect device protection behavior.\n\nPass code:",
            "Enable Advanced Mode",
            JOptionPane.WARNING_MESSAGE,
        ) ?: return
        if (passcode.trim() == ThermalShutdownSupport.passcode) {
            setAdvancedModeEnabled(true)
        } else {
            JOptionPane.showMessageDialog(this, "Incorrect pass code.", "Enable Advanced Mode", JOptionPane.WARNING_MESSAGE)
        }
    }

    private fun setAdvancedModeEnabled(enabled: Boolean) {
        displayPreferences = displayPreferences.copy(advancedModeEnabled = enabled)
        if (!enabled) {
            setTemperatureLoggingEnabled(false)
        }
        persistDisplayPreferences()
        updateAdvancedMenuItems()
        updateAdvancedDeviceDataRefreshTimer()
        updateWritableControlAvailability(backgroundWorkInProgress)
        setStatus(if (enabled) "Advanced mode enabled." else "Advanced mode disabled.")
    }

    private fun setSerialSlingerUpdateChecksEnabled(enabled: Boolean) {
        if (displayPreferences.serialSlingerUpdateChecksEnabled == enabled) {
            return
        }
        displayPreferences = displayPreferences.copy(serialSlingerUpdateChecksEnabled = enabled)
        persistDisplayPreferences()
        if (::serialSlingerUpdateChecksMenuItem.isInitialized) {
            serialSlingerUpdateChecksMenuItem.isSelected = enabled
        }
        setStatus(
            if (enabled) {
                "SerialSlinger update checks enabled."
            } else {
                "SerialSlinger update checks disabled."
            },
        )
    }

    private fun updateAdvancedMenuItems() {
        val advancedColor = cloneAccentColor
        val defaultMenuForeground = UIManager.getColor("MenuItem.foreground") ?: Color.BLACK
        val defaultCheckBoxMenuForeground = UIManager.getColor("CheckBoxMenuItem.foreground") ?: defaultMenuForeground
        val advancedEnabled = displayPreferences.advancedModeEnabled
        sessionHistoryView.setAdvancedMode(advancedEnabled)
        val connected = currentTransport != null && currentState?.connectionState == ConnectionState.CONNECTED
        val productProfile = activeProductUiProfile()
        val volatileTemperatureResetSupported = supportsVolatileTemperatureExtremaReset()
        val maximumEverTemperatureResetSupported = supportsMaximumEverTemperatureReset()
        if (::updateFirmwareMenuItem.isInitialized) {
            updateFirmwareMenuItem.text = "Update ${productProfile.productLabel} Firmware..."
            updateFirmwareMenuItem.isVisible = productProfile.supportsFirmwareUpdate
            updateFirmwareMenuItem.isEnabled = productProfile.supportsFirmwareUpdate
        }
        if (::recoveryUpdateFirmwareMenuItem.isInitialized) {
            recoveryUpdateFirmwareMenuItem.isVisible = selectedDeviceMode() == DeviceMode.SIGNALSLINGER
            recoveryUpdateFirmwareMenuItem.isEnabled =
                selectedDeviceMode() == DeviceMode.SIGNALSLINGER &&
                    !backgroundWorkInProgress
        }
        if (::automaticFirmwareUpdatesMenuItem.isInitialized) {
            automaticFirmwareUpdatesMenuItem.text = "Automatic ${productProfile.productLabel} Firmware Updates"
            automaticFirmwareUpdatesMenuItem.isVisible = productProfile.supportsAutomaticFirmwareUpdates
            automaticFirmwareUpdatesMenuItem.isEnabled = productProfile.supportsAutomaticFirmwareUpdates
            automaticFirmwareUpdatesMenuItem.isSelected =
                productProfile.supportsAutomaticFirmwareUpdates &&
                    displayPreferences.automaticFirmwareUpdatesEnabled
        }
        if (::advancedModeMenuItem.isInitialized) {
            advancedModeMenuItem.text =
                if (advancedEnabled) "Disable Advanced Mode" else "Enable Advanced Mode..."
            advancedModeMenuItem.foreground = if (advancedEnabled) advancedColor else defaultMenuForeground
            advancedModeMenuItem.font =
                if (advancedEnabled) {
                    advancedModeMenuItem.font.deriveFont(advancedModeMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    advancedModeMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
        if (::resetVolatileTemperatureExtremaMenuItem.isInitialized) {
            resetVolatileTemperatureExtremaMenuItem.isVisible = volatileTemperatureResetSupported
            resetVolatileTemperatureExtremaMenuItem.isEnabled = volatileTemperatureResetSupported && connected
        }
        if (::installBootloaderMenuItem.isInitialized) {
            installBootloaderMenuItem.text = "Install Bootloader on ${productProfile.productLabel}..."
            installBootloaderMenuItem.isVisible = advancedEnabled && productProfile.supportsBootloaderInstall
            installBootloaderMenuItem.isEnabled = advancedEnabled && productProfile.supportsBootloaderInstall
            installBootloaderMenuItem.foreground = if (advancedEnabled) advancedColor else defaultMenuForeground
            installBootloaderMenuItem.font =
                if (advancedEnabled) {
                    installBootloaderMenuItem.font.deriveFont(installBootloaderMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    installBootloaderMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
        if (::installBootloaderBarePcbMenuItem.isInitialized) {
            installBootloaderBarePcbMenuItem.isVisible = advancedEnabled && productProfile.supportsBarePcbBootloaderInstall
            installBootloaderBarePcbMenuItem.isEnabled = advancedEnabled && productProfile.supportsBarePcbBootloaderInstall
            installBootloaderBarePcbMenuItem.foreground = if (advancedEnabled) advancedColor else defaultMenuForeground
            installBootloaderBarePcbMenuItem.font =
                if (advancedEnabled) {
                    installBootloaderBarePcbMenuItem.font.deriveFont(installBootloaderBarePcbMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    installBootloaderBarePcbMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
        if (::resetMaximumEverTemperatureMenuItem.isInitialized) {
            resetMaximumEverTemperatureMenuItem.isVisible = advancedEnabled && maximumEverTemperatureResetSupported
            resetMaximumEverTemperatureMenuItem.isEnabled = advancedEnabled && maximumEverTemperatureResetSupported && connected
            resetMaximumEverTemperatureMenuItem.foreground = if (advancedEnabled) advancedColor else defaultMenuForeground
            resetMaximumEverTemperatureMenuItem.font =
                if (advancedEnabled) {
                    resetMaximumEverTemperatureMenuItem.font.deriveFont(resetMaximumEverTemperatureMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    resetMaximumEverTemperatureMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
        if (::temperatureLogsMenuItem.isInitialized) {
            temperatureLogsMenuItem.isVisible = advancedEnabled
            temperatureLogsMenuItem.isEnabled = advancedEnabled
            temperatureLogsMenuItem.foreground = if (advancedEnabled) advancedColor else defaultMenuForeground
            temperatureLogsMenuItem.font =
                if (advancedEnabled) {
                    temperatureLogsMenuItem.font.deriveFont(temperatureLogsMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    temperatureLogsMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
        if (::temperatureLogMenuItem.isInitialized) {
            temperatureLogMenuItem.text =
                if (temperatureLogTimer != null) {
                    "Stop Logging Temperature"
                } else {
                    "Start New Temperature Log"
                }
            temperatureLogMenuItem.isEnabled = advancedEnabled
            temperatureLogMenuItem.isSelected = temperatureLogTimer != null
            temperatureLogMenuItem.foreground = if (advancedEnabled) advancedColor else defaultCheckBoxMenuForeground
            temperatureLogMenuItem.font =
                if (advancedEnabled) {
                    temperatureLogMenuItem.font.deriveFont(temperatureLogMenuItem.font.style or java.awt.Font.BOLD)
                } else {
                    temperatureLogMenuItem.font.deriveFont(java.awt.Font.PLAIN)
                }
        }
    }

    private fun supportsVolatileTemperatureExtremaReset(): Boolean {
        if (loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            return false
        }
        return temperatureResetCommandsSupported == true
    }

    private fun supportsMaximumEverTemperatureReset(): Boolean {
        if (loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            return loadedSnapshot?.capabilities?.supportsExtendedTemperatureReadback == true
        }
        return temperatureResetCommandsSupported == true
    }

    private fun confirmAndResetVolatileTemperatureExtrema() {
        loadedSnapshot ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!supportsVolatileTemperatureExtremaReset()) {
            JOptionPane.showMessageDialog(
                this,
                "Resetting volatile maximum and minimum temperatures is not supported by the loaded firmware.",
            )
            return
        }
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Reset the volatile maximum and minimum temperatures on this ${productLabel(loadedSnapshot)}?\n\nThis does not erase the EEPROM maximum ever temperature.",
            "Reset Volatile Max/Min Temperature",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }
        submitTemperatureReset(
            command = "TMP R X",
            logTitle = "Reset Volatile Max/Min Temperature",
            busyTitle = "Resetting volatile max/min temperature...",
            statusMessage = "Volatile maximum and minimum temperatures reset.",
        )
    }

    private fun confirmAndResetMaximumEverTemperature() {
        loadedSnapshot ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!displayPreferences.advancedModeEnabled) {
            JOptionPane.showMessageDialog(this, "Enable Advanced Mode to reset the EEPROM maximum ever temperature.")
            return
        }
        if (!supportsMaximumEverTemperatureReset()) {
            JOptionPane.showMessageDialog(
                this,
                "Resetting the EEPROM maximum ever temperature is not supported by the loaded firmware.",
            )
            return
        }
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Reset the EEPROM maximum ever temperature on this ${productLabel(loadedSnapshot)}?\n\nThis cannot be undone.",
            "Reset EEPROM Max Ever Temperature",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }
        val isArducon = loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)
        submitTemperatureReset(
            command = if (isArducon) "UTI X" else "TMP R E",
            refreshCommand = if (isArducon) "UTI" else "TMP",
            logTitle = "Reset EEPROM Max Ever Temperature",
            busyTitle = "Resetting maximum ever temperature...",
            statusMessage = "EEPROM maximum ever temperature reset.",
        )
    }

    private fun submitTemperatureReset(
        command: String,
        refreshCommand: String = "TMP",
        logTitle: String,
        busyTitle: String,
        statusMessage: String,
    ) {
        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        runInBackground(busyTitle) {
            setBusyProgress(0, 2, commandProgressLabel(0, 2))
            val commandSentAtMs = System.currentTimeMillis()
            transport.sendCommands(listOf(command))
            val commandResponseLines = transport.readAvailableLines()
            val commandReceivedAtMs = System.currentTimeMillis()
            extractDeviceError(commandResponseLines)?.let { error ->
                throw IllegalStateException(error)
            }
            var nextState = if (commandResponseLines.isNotEmpty()) {
                DeviceSessionWorkflow.ingestReportLines(state, commandResponseLines)
            } else {
                state
            }
            setBusyProgress(1, 2, commandProgressLabel(1, 2))
            val refreshSentAtMs = System.currentTimeMillis()
            transport.sendCommands(listOf(refreshCommand))
            val refreshResponseLines = transport.readAvailableLines()
            val refreshReceivedAtMs = System.currentTimeMillis()
            extractDeviceError(refreshResponseLines)?.let { error ->
                throw IllegalStateException(error)
            }
            nextState = DeviceSessionWorkflow.ingestReportLines(nextState, refreshResponseLines)
            currentState = nextState
            loadedSnapshot = nextState.snapshot
            setBusyProgress(2, 2, commandProgressLabel(2, 2))
            SwingUtilities.invokeLater {
                applySnapshotToForm(nextState.snapshot, recalculateClockOffset = false)
                appendLog(
                    logTitle,
                    buildList {
                        add(DesktopLogEntry("TX $command", DesktopLogCategory.SERIAL, commandSentAtMs))
                        commandResponseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, commandReceivedAtMs))
                        }
                        add(DesktopLogEntry("TX $refreshCommand", DesktopLogCategory.SERIAL, refreshSentAtMs))
                        refreshResponseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, refreshReceivedAtMs))
                        }
                    },
                )
                setStatus(statusMessage)
            }
        }
    }

    private fun showThermalShutdownThresholdDialog() {
        val snapshot = loadedSnapshot ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!snapshot.capabilities.supportsExtendedTemperatureReadback) {
            JOptionPane.showMessageDialog(this, "Thermal Shutdown Threshold is not supported by the loaded snapshot.")
            return
        }
        val initial =
            snapshot.status.thermalShutdownThresholdC
                ?.toInt()
                ?.coerceIn(
                    ThermalShutdownSupport.minimumCelsius,
                    ThermalShutdownSupport.maximumCelsius(snapshot.info.productName),
                )
                ?: if (snapshot.info.productName.equals("Arducon", ignoreCase = true)) 50 else 65
        val maximumCelsius = ThermalShutdownSupport.maximumCelsius(snapshot.info.productName)
        if (snapshot.capabilities.supportsThermalShutdownMode) {
            val choices = listOf("Disabled (fan and temperature logging remain active)") +
                (ThermalShutdownSupport.minimumCelsius..maximumCelsius).map { "Enabled at $it C" }
            val initialChoice =
                if (snapshot.status.thermalShutdownEnabled != false) {
                    choices[1 + initial - ThermalShutdownSupport.minimumCelsius]
                } else {
                    choices.first()
                }
            val selected = JOptionPane.showInputDialog(
                this,
                "SignalSlinger defaults to protection enabled at 65 C. A scheduled session pauses while hot and can resume after cooling within its original time window. Disabling protection removes this safeguard.",
                "Thermal Shutdown Threshold",
                JOptionPane.WARNING_MESSAGE,
                null,
                choices.toTypedArray(),
                initialChoice,
            ) as? String ?: return
            if (selected == choices.first()) {
                submitThermalShutdownMode(enabled = false)
            } else {
                val thresholdCelsius = selected.removePrefix("Enabled at ").removeSuffix(" C").toInt()
                submitThermalShutdownThreshold(thresholdCelsius, enableAfterWrite = true)
            }
            return
        }
        val model = SpinnerNumberModel(
            initial,
            ThermalShutdownSupport.minimumCelsius,
            maximumCelsius,
            1,
        )
        val spinner = JSpinner(model)
        val result = JOptionPane.showConfirmDialog(
            this,
            arrayOf(
                "Thermal Shutdown Threshold (${ThermalShutdownSupport.minimumCelsius}-$maximumCelsius C):",
                spinner,
            ),
            "Thermal Shutdown Threshold",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (result != JOptionPane.OK_OPTION) {
            return
        }
        submitThermalShutdownThreshold(model.number.toInt())
    }

    private fun showTemperatureCalibrationDialog() {
        val snapshot = loadedSnapshot ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!snapshot.capabilities.supportsTemperatureCalibrationEditing) {
            JOptionPane.showMessageDialog(this, "Temperature Calibration is not supported by the loaded snapshot.")
            return
        }
        val initial = (snapshot.settings.temperatureCalibration ?: TemperatureCalibrationSupport.defaultCalibration)
            .coerceIn(TemperatureCalibrationSupport.minimum, TemperatureCalibrationSupport.maximum)
        val model = SpinnerNumberModel(
            initial,
            TemperatureCalibrationSupport.minimum,
            TemperatureCalibrationSupport.maximum,
            1,
        )
        val spinner = JSpinner(model)
        val result = JOptionPane.showConfirmDialog(
            this,
            arrayOf(
                "Temperature Calibration (${TemperatureCalibrationSupport.minimum}-${TemperatureCalibrationSupport.maximum}):",
                spinner,
            ),
            "Temperature Calibration",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (result != JOptionPane.OK_OPTION) {
            return
        }
        applyTemperatureCalibrationChange(model.number.toInt())
    }

    private fun setTimeSetMode(mode: TimeSetMode) {
        if (displayPreferences.timeSetMode == mode) {
            return
        }
        automaticDeviceTimeSyncFailureSuppressed = false
        displayPreferences = displayPreferences.copy(timeSetMode = mode)
        applyTimeSetMode(mode)
        persistDisplayPreferences()
        setStatus("Device Time Setting is now ${timeSetModeDisplayName(mode)}.")
    }

    private fun applyTimeSetMode(mode: TimeSetMode) {
        val manualMode = mode == TimeSetMode.MANUAL
        currentTimeRowLabel.isVisible = true
        currentTimeRowPanel.isVisible = true
        systemTimeRowLabel.isVisible = !manualMode
        systemTimeField.isVisible = !manualMode
        manualTimeRowLabel.isVisible = manualMode
        manualTimeRowPanel.isVisible = manualMode
        syncTimeButton.isVisible = !manualMode
        syncTimeButton.text = if (mode == TimeSetMode.AUTOMATIC) "Auto" else "Sync"
        if (::timeSetAutomaticMenuItem.isInitialized) {
            timeSetAutomaticMenuItem.isSelected = mode == TimeSetMode.AUTOMATIC
        }
        if (::timeSetSemiAutomaticMenuItem.isInitialized) {
            timeSetSemiAutomaticMenuItem.isSelected = mode == TimeSetMode.SEMI_AUTOMATIC
        }
        if (::timeSetManualMenuItem.isInitialized) {
            timeSetManualMenuItem.isSelected = manualMode
        }
        updateWritableControlAvailability(backgroundWorkInProgress)
        updateClockPhaseWarning(lastClockPhaseErrorMillis)
        formScroll.revalidate()
        formScroll.repaint()
    }

    private fun setScheduleTimeInputMode(mode: ScheduleTimeInputMode) {
        if (startTimeFinishAdjustmentDialogOpen || startTimeDaysToRunDialogOpen || multiDayDurationGuardDialogOpen || lastsDurationDialogOpen) {
            return
        }
        if (displayPreferences.scheduleTimeInputMode == mode) {
            return
        }
        suppressScheduleInteractionUntilMs = System.currentTimeMillis() + SCHEDULE_MODE_TOGGLE_SUPPRESSION_MS
        clearPendingImmediateEdit()
        if (mode == ScheduleTimeInputMode.ABSOLUTE) {
            clearRelativeScheduleDisplayOverrides()
        }
        displayPreferences = displayPreferences.copy(scheduleTimeInputMode = mode)
        persistDisplayPreferences()
        if (::scheduleTimeAbsoluteMenuItem.isInitialized) {
            scheduleTimeAbsoluteMenuItem.isSelected = mode == ScheduleTimeInputMode.ABSOLUTE
        }
        if (::scheduleTimeRelativeMenuItem.isInitialized) {
            scheduleTimeRelativeMenuItem.isSelected = mode == ScheduleTimeInputMode.RELATIVE
        }
        refreshScheduleTimeEditorPresentation(loadedSnapshot)
        updateWritableControlAvailability(backgroundWorkInProgress)
        formScroll.revalidate()
        formScroll.repaint()
        setStatus("Event Schedule Setting Method is now ${if (mode == ScheduleTimeInputMode.RELATIVE) "Relative" else "Absolute"}.")
    }

    private fun setDefaultEventLengthMinutes(minutes: Int) {
        val validatedMinutes = DesktopInputSupport.validateDefaultEventLengthMinutes(minutes)
        if (displayPreferences.defaultEventLengthMinutes == validatedMinutes) {
            return
        }
        displayPreferences = displayPreferences.copy(defaultEventLengthMinutes = validatedMinutes)
        relativeFinishDisplaySelectionOverride = defaultEventLengthRelativeSelection()
        persistDisplayPreferences()
        updateDefaultEventLengthMenuItem()
        refreshScheduleTimeEditorPresentation(loadedSnapshot)
        setStatus("Default Event Length is now ${DesktopInputSupport.formatDefaultEventLength(validatedMinutes)}.")
    }

    private fun updateDefaultEventLengthMenuItem() {
        if (!::defaultEventLengthMenuItem.isInitialized) {
            return
        }
        defaultEventLengthMenuItem.text =
            "Default Event Length (${DesktopInputSupport.formatDefaultEventLength(displayPreferences.defaultEventLengthMinutes)})..."
    }

    private fun defaultEventLengthRelativeSelection(): DesktopInputSupport.RelativeTimeSelection {
        return DesktopInputSupport.relativeTimeSelectionForDuration(displayPreferences.defaultEventLengthMinutes)
    }

    private fun clearRelativeScheduleDisplayOverrides() {
        relativeStartDisplaySelectionOverride = null
        relativeFinishDisplaySelectionOverride = null
    }

    private fun toggleFrequencyDisplayUnit() {
        setFrequencyDisplayUnit(
            if (displayPreferences.frequencyDisplayUnit == FrequencyDisplayUnit.MHZ) {
                FrequencyDisplayUnit.KHZ
            } else {
                FrequencyDisplayUnit.MHZ
            },
        )
    }

    private fun toggleTemperatureDisplayUnit() {
        setTemperatureDisplayUnit(
            if (displayPreferences.temperatureDisplayUnit == TemperatureDisplayUnit.CELSIUS) {
                TemperatureDisplayUnit.FAHRENHEIT
            } else {
                TemperatureDisplayUnit.CELSIUS
            },
        )
    }

    private fun toggleTimeSetMode() {
        setTimeSetMode(
            when (displayPreferences.timeSetMode) {
                TimeSetMode.AUTOMATIC -> TimeSetMode.SEMI_AUTOMATIC
                TimeSetMode.SEMI_AUTOMATIC -> TimeSetMode.MANUAL
                TimeSetMode.MANUAL -> TimeSetMode.SEMI_AUTOMATIC
            },
        )
    }

    private fun timeSetModeDisplayName(mode: TimeSetMode): String {
        return when (mode) {
            TimeSetMode.AUTOMATIC -> "Automatic"
            TimeSetMode.SEMI_AUTOMATIC -> "Semi-Automatic"
            TimeSetMode.MANUAL -> "Manual"
        }
    }

    private fun isScheduleInteractionSuppressed(): Boolean {
        return System.currentTimeMillis() < suppressScheduleInteractionUntilMs
    }

    private fun setRawSerialVisible(isVisible: Boolean) {
        rawSerialRowPanel.isVisible = isVisible
        displayPreferences = displayPreferences.copy(rawSerialVisible = isVisible)
        persistDisplayPreferences()
        if (::showRawSerialMenuItem.isInitialized) {
            showRawSerialMenuItem.isSelected = isVisible
        }
        rawCommandField.isEnabled =
            isVisible &&
            !backgroundWorkInProgress &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED
        revalidate()
        repaint()
    }

    private fun formatFrequencyForDisplay(frequencyHz: Long?): String {
        return DesktopInputSupport.formatFrequencyForDisplay(
            frequencyHz,
            displayPreferences.frequencyDisplayUnit,
        )
    }

    private fun selectedFrequencyHz(spinner: JSpinner): Long {
        spinner.commitEdit()
        val selectedValue = spinner.value as? Number
            ?: error("Frequency selection is unavailable.")
        return DesktopInputSupport.frequencyHzFromSpinnerValue(
            selectedValue,
            displayPreferences.frequencyDisplayUnit,
        )
    }

    private fun persistDisplayPreferences() {
        displayPreferencesStore.save(
            displayPreferences.copy(
                logVisible = logVisible,
                rawSerialVisible = rawSerialRowPanel.isVisible,
            ),
        )
    }

    private fun cloneTemplatePatternSpeedFor(settings: DeviceSettings): Int? {
        return if (DesktopInputSupport.patternSpeedBelongsToTimedEventSettings(settings.eventType)) {
            settings.patternCodeSpeedWpm
        } else {
            null
        }
    }

    private fun setStatus(status: String) {
        statusLabel.text = status
        updateBusyDialogStatusText(formatBusyDialogStatus(status))
    }

    private fun updateTemperatureRow(
        rowLabel: JLabel,
        field: JTextField,
        temperatureC: Double?,
        supported: Boolean,
    ) {
        setInformationalFieldText(
            field,
            if (supported) {
                DesktopInputSupport.formatTemperatureOrWaiting(temperatureC, displayPreferences.temperatureDisplayUnit)
            } else {
                "Not supported"
            },
            unreadPlaceholder = false,
        )
        val alertColor = when {
            !supported -> null
            else -> when (TemperatureAlertSupport.alertLevel(temperatureC)) {
                TemperatureAlertLevel.NORMAL -> null
                TemperatureAlertLevel.WARNING -> warningForeground
                TemperatureAlertLevel.DANGER -> alertForeground
            }
        }
        rowLabel.foreground = alertColor ?: defaultRowLabelForeground
        field.foreground = alertColor ?: defaultInformationalFieldForeground
        field.disabledTextColor = field.foreground
    }

    private fun clearTemperatureRow(rowLabel: JLabel, field: JTextField) {
        rowLabel.foreground = defaultRowLabelForeground
        setInformationalFieldText(field, "Not read")
    }

    private fun updateThermalHeadlineWarning(currentTemperatureC: Double?) {
        thermalHeadlineWarningMessage =
            when (TemperatureAlertSupport.alertLevel(currentTemperatureC)) {
                TemperatureAlertLevel.DANGER -> {
                    "High Temperature Warning! Current temperature ${
                        DesktopInputSupport.formatTemperatureOrWaiting(
                            currentTemperatureC,
                            displayPreferences.temperatureDisplayUnit,
                        )
                    }. Device data remains available."
                }
                TemperatureAlertLevel.NORMAL,
                TemperatureAlertLevel.WARNING,
                -> if (currentTemperatureC != null) {
                    null
                } else {
                    thermalHeadlineWarningMessage
                }
            }
        renderConnectionIndicator()
    }

    private fun scheduleBusyDialog(status: String) {
        busyDialogShowTimer?.stop()
        busyDialogShowTimer = Timer(BUSY_DIALOG_DELAY_MS) {
            busyDialogShowTimer?.stop()
            busyDialogShowTimer = null
            if (!backgroundWorkInProgress || busyDialog != null) {
                return@Timer
            }
            showBusyDialog(status)
        }.apply {
            isRepeats = false
            start()
        }
    }

    private fun showBusyDialog(status: String) {
        if (!backgroundWorkInProgress || busyDialog != null) {
            return
        }

        val detailLabel = wrappedBusyDialogTextArea(formatBusyDialogStatus(status)).apply {
            border = BorderFactory.createEmptyBorder(4, 0, 0, 0)
        }
        val progressBar = JProgressBar().apply {
            minimum = 0
            alignmentX = Component.LEFT_ALIGNMENT
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        }
        val progressPanel = JPanel(BorderLayout()).apply {
            isOpaque = false
            alignmentX = Component.LEFT_ALIGNMENT
            add(progressBar, BorderLayout.CENTER)
        }
        val content = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            border = BorderFactory.createEmptyBorder(16, 18, 14, 18)
            val primaryMessage = busyDialogPrimaryMessage()
            if (primaryMessage == "This may take several minutes.") {
                add(detailLabel)
                add(
                    wrappedBusyDialogTextArea(primaryMessage).apply {
                        border = BorderFactory.createEmptyBorder(4, 0, 0, 0)
                    },
                )
            } else {
                if (primaryMessage.isNotBlank()) {
                    add(wrappedBusyDialogTextArea(primaryMessage))
                }
                add(detailLabel)
            }
            add(Box.createVerticalStrut(12))
            add(progressPanel)
        }
        val dialog = JDialog(this, busyDialogTitleText, Dialog.ModalityType.APPLICATION_MODAL).apply {
            defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
            isResizable = false
            contentPane.add(content)
            pack()
            setLocationRelativeTo(this@SerialSlingerDesktopFrame)
        }

        busyDialog = dialog
        busyDialogStatusLabel = detailLabel
        busyDialogProgressBar = progressBar
        busyDialogProgressPanel = progressPanel
        updateBusyDialogProgressUi()
        dialog.isVisible = true
    }

    private fun wrappedBusyDialogTextArea(message: String): JTextArea =
        JTextArea(message).apply {
            isEditable = false
            isOpaque = false
            lineWrap = true
            wrapStyleWord = true
            rows = 1
            columns = 42
            alignmentX = Component.LEFT_ALIGNMENT
            maximumSize = Dimension(440, preferredSize.height * 4)
            border = BorderFactory.createEmptyBorder()
        }

    private fun updateBusyDialogStatusText(message: String) {
        busyDialogStatusLabel?.text = message
        busyDialog?.let { dialog ->
            if (dialog.isDisplayable) {
                dialog.pack()
                dialog.setLocationRelativeTo(this@SerialSlingerDesktopFrame)
            }
        }
    }

    private fun hideBusyDialog() {
        busyDialogShowTimer?.stop()
        busyDialogShowTimer = null
        stopBusyProgressActivityTimer()
        busyDialogStatusLabel = null
        busyDialogProgressBar = null
        busyDialogProgressPanel = null
        busyDialog?.let { dialog ->
            busyDialog = null
            if (dialog.isDisplayable) {
                dialog.isVisible = false
                dialog.dispose()
            }
        }
    }

    private fun busyDialogPrimaryMessage(): String {
        busyDialogPrimaryText?.let { return it }
        return if (currentTransport != null || currentConnectedPortPath != null) {
            "Talking with device..."
        } else {
            "Working..."
        }
    }

    private fun setBusyProgress(completed: Int, total: Int, label: String? = null) {
        val safeTotal = total.coerceAtLeast(1)
        val state = BusyProgressState(
            completed = completed.coerceIn(0, safeTotal),
            total = safeTotal,
            label = label,
        )
        SwingUtilities.invokeLater {
            stopBusyProgressActivityTimer()
            busyProgressState = state
            label?.let { updateBusyDialogStatusText(formatBusyDialogStatus(it)) }
            updateBusyDialogProgressUi()
        }
    }

    private fun setBusyProgressActivity(startPercent: Int, endPercent: Int, label: String) {
        val boundedStart = startPercent.coerceIn(0, 100)
        val boundedEnd = endPercent.coerceIn(boundedStart, 100)
        val startedAt = System.currentTimeMillis()
        SwingUtilities.invokeLater {
            stopBusyProgressActivityTimer()
            var current = boundedStart
            fun applyActivityProgress() {
                val elapsed = Duration.ofMillis((System.currentTimeMillis() - startedAt).coerceAtLeast(0L))
                val activityLabel = "$label Elapsed: ${DesktopInputSupport.formatDurationCompact(elapsed)}."
                busyProgressState = BusyProgressState(
                    completed = current,
                    total = 100,
                    label = activityLabel,
                )
                updateBusyDialogStatusText(formatBusyDialogStatus(activityLabel))
                updateBusyDialogProgressUi()
            }
            applyActivityProgress()
            busyProgressActivityTimer = Timer(5_000) {
                if (current < boundedEnd) {
                    current += 1
                }
                applyActivityProgress()
            }.apply {
                initialDelay = 1_000
                isRepeats = true
                start()
            }
        }
    }

    private fun setBusyProgressRange(
        startPercent: Int,
        endPercent: Int,
        completed: Int,
        total: Int,
        label: String? = null,
    ) {
        val boundedStart = startPercent.coerceIn(0, 100)
        val boundedEnd = endPercent.coerceIn(boundedStart, 100)
        val safeTotal = total.coerceAtLeast(1)
        val safeCompleted = completed.coerceIn(0, safeTotal)
        val scaledCompleted = boundedStart + (((boundedEnd - boundedStart) * safeCompleted) / safeTotal)
        setBusyProgress(scaledCompleted, 100, label)
    }

    private fun clearBusyProgress() {
        SwingUtilities.invokeLater {
            stopBusyProgressActivityTimer()
            busyProgressState = null
            updateBusyDialogProgressUi()
        }
    }

    private fun stopBusyProgressActivityTimer() {
        busyProgressActivityTimer?.stop()
        busyProgressActivityTimer = null
    }

    private fun updateBusyDialogProgressUi() {
        val progressBar = busyDialogProgressBar ?: return
        val progressPanel = busyDialogProgressPanel ?: return
        val state = busyProgressState
        progressBar.isIndeterminate = false
        progressBar.string = null
        progressBar.isStringPainted = false
        if (state == null) {
            progressPanel.isVisible = false
        } else {
            progressPanel.isVisible = true
            progressBar.minimum = 0
            progressBar.maximum = state.total
            progressBar.value = state.completed
        }
        progressPanel.revalidate()
        progressPanel.repaint()
    }

    private fun commandProgressLabel(completed: Int, total: Int): String {
        val noun = if (total == 1) "command" else "commands"
        return "$completed of $total $noun"
    }

    private fun formatBusyDialogStatus(status: String): String {
        return status
    }

    private fun sendRawSerialCommand() {
        val command = rawCommandField.text.trim()
        if (command.isEmpty() || backgroundWorkInProgress) {
            return
        }

        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }

        showConnectionIndicator(
            ConnectionIndicatorState.SEARCHING,
            "Sending raw serial command on ${currentConnectedPortPath.orEmpty()}...",
        )
        runInBackground("Sending raw serial command...") {
            setBusyProgress(0, 1, commandProgressLabel(0, 1))
            transport.sendCommands(listOf(command))
            val responseLines = transport.readAvailableLines()
            setBusyProgress(1, 1, commandProgressLabel(1, 1))
            val nextState = DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            currentState = nextState
            loadedSnapshot = nextState.snapshot

            SwingUtilities.invokeLater {
                rawCommandField.text = ""
                applySnapshotToForm(
                    nextState.snapshot,
                    recalculateClockOffset = responseLines.any(::isClockTimeResponseLine),
                )
                appendLog(
                    "Raw Command",
                    buildList {
                        add(connectedDeviceLogEntry(nextState.snapshot))
                        add(DesktopLogEntry("TX $command", DesktopLogCategory.SERIAL))
                        responseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL))
                        }
                    },
                )
                showConnectionIndicator(
                    ConnectionIndicatorState.CONNECTED,
                    connectionIndicatorText(nextState.snapshot, currentConnectedPortPath.orEmpty()),
                )
                setStatus("Sent raw command.")
                showRawCommandReplyDialog(command, responseLines)
            }
        }
    }

    private fun submitThermalShutdownThreshold(
        thresholdCelsius: Int,
        enableAfterWrite: Boolean = false,
    ) {
        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val thresholdCommand = ThermalShutdownSupport.commandForCelsius(
            thresholdCelsius,
            productName = state.snapshot?.info?.productName,
        )
        val commands = buildList {
            add(thresholdCommand)
            if (enableAfterWrite) {
                add(ThermalShutdownSupport.commandForEnabled(true, state.snapshot?.info?.productName))
            }
        }
        runInBackground("Setting thermal shutdown threshold...") {
            setBusyProgress(0, commands.size, commandProgressLabel(0, commands.size))
            val sentAtMs = System.currentTimeMillis()
            transport.sendCommands(commands)
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = System.currentTimeMillis()
            setBusyProgress(commands.size, commands.size, commandProgressLabel(commands.size, commands.size))
            val nextState = DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            val reportedThreshold = nextState.snapshot?.status?.thermalShutdownThresholdC?.toInt()
            require(reportedThreshold == thresholdCelsius) {
                "Thermal Shutdown Threshold verification failed."
            }
            if (enableAfterWrite) {
                require(nextState.snapshot.status.thermalShutdownEnabled == true) {
                    "Thermal Shutdown enable verification failed."
                }
            }
            currentState = nextState
            loadedSnapshot = nextState.snapshot
            SwingUtilities.invokeLater {
                applySnapshotToForm(nextState.snapshot, recalculateClockOffset = false)
                appendLog(
                    "Thermal Shutdown Threshold",
                    buildList {
                        commands.forEach { command ->
                            add(DesktopLogEntry("TX $command", DesktopLogCategory.SERIAL, sentAtMs))
                        }
                        responseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, receivedAtMs))
                        }
                    },
                )
                setStatus("Thermal Shutdown Threshold updated.")
            }
        }
    }

    private fun submitThermalShutdownMode(enabled: Boolean) {
        val transport = currentTransport ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        val state = currentState ?: run {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        require(state.snapshot?.capabilities?.supportsThermalShutdownMode == true) {
            "Thermal Shutdown mode requires SignalSlinger firmware 2.0.4 or newer."
        }
        val command = ThermalShutdownSupport.commandForEnabled(enabled, state.snapshot.info.productName)
        runInBackground("Setting thermal shutdown mode...") {
            setBusyProgress(0, 1, commandProgressLabel(0, 1))
            val sentAtMs = System.currentTimeMillis()
            transport.sendCommands(listOf(command))
            val responseLines = transport.readAvailableLines()
            val receivedAtMs = System.currentTimeMillis()
            setBusyProgress(1, 1, commandProgressLabel(1, 1))
            val nextState = DeviceSessionWorkflow.ingestReportLines(state, responseLines)
            require(nextState.snapshot?.status?.thermalShutdownEnabled == enabled) {
                "Thermal Shutdown mode verification failed."
            }
            currentState = nextState
            loadedSnapshot = nextState.snapshot
            SwingUtilities.invokeLater {
                applySnapshotToForm(nextState.snapshot, recalculateClockOffset = false)
                appendLog(
                    "Thermal Shutdown Mode",
                    buildList {
                        add(DesktopLogEntry("TX $command", DesktopLogCategory.SERIAL, sentAtMs))
                        responseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, receivedAtMs))
                        }
                    },
                )
                setStatus("Thermal Shutdown ${if (enabled) "enabled" else "disabled"}.")
            }
        }
    }

    private fun setTemperatureLoggingEnabled(enabled: Boolean) {
        if (enabled && temperatureLogTimer == null) {
            if (currentTransport == null || currentState == null) {
                JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
                updateAdvancedMenuItems()
                return
            }
            val snapshot = loadedSnapshot
            if (snapshot?.capabilities?.supportsTemperatureLogging != true) {
                val version = snapshot?.info?.softwareVersion?.takeIf { it.isNotBlank() } ?: "unknown"
                val deviceType = productLabel(snapshot)
                JOptionPane.showMessageDialog(
                    this,
                    "The attached $deviceType is running firmware $version.\n\n" +
                        "This firmware can report Device Data temperature values, but it does not refresh the temperature " +
                        "for reliable periodic logging.\n\n" +
                        "Temperature logging is not supported by this firmware profile.",
                    "Temperature Logging Unavailable",
                    JOptionPane.WARNING_MESSAGE,
                )
                setStatus("Temperature logging is not supported by the attached firmware.")
                updateAdvancedMenuItems()
                return
            }
            val deviceType = productLabel(snapshot)
            stopAdvancedDeviceDataRefreshTimer()
            val logFile = sessionLog.beginTemperatureLog(deviceType)
            appendLog(
                "Temperature Logging",
                listOf(
                    connectedDeviceLogEntry(snapshot),
                    DesktopLogEntry("Started temperature log for $deviceType: $logFile", DesktopLogCategory.APP),
                ),
            )
            temperatureLogTimer = Timer(10_000) {
                captureTemperatureLogSample()
            }.apply {
                initialDelay = millisUntilNextSecond()
                start()
            }
            setStatus("Temperature logging in progress.")
            renderConnectionIndicator()
        } else if (!enabled && temperatureLogTimer != null) {
            temperatureLogTimer?.stop()
            temperatureLogTimer = null
            temperatureLogSampleInProgress.set(false)
            val logFile = sessionLog.endTemperatureLog()
            appendLog(
                "Temperature Logging",
                listOf(
                    connectedDeviceLogEntry(loadedSnapshot),
                    DesktopLogEntry("Stopped temperature log: $logFile", DesktopLogCategory.APP),
                ),
            )
            refreshDisplayedLogFromDisk()
            setStatus("Temperature logging deactivated.")
            updateAdvancedDeviceDataRefreshTimer()
            renderConnectionIndicator()
        }
        updateAdvancedMenuItems()
    }

    private fun stopTemperatureLoggingForShutdown() {
        if (temperatureLogTimer == null) {
            return
        }
        temperatureLogTimer?.stop()
        temperatureLogTimer = null
        temperatureLogSampleInProgress.set(false)
        sessionLog.endTemperatureLog()
    }

    private fun captureTemperatureLogSample() {
        captureDeviceDataSample(writeTemperatureLog = true)
    }

    private fun updateAdvancedDeviceDataRefreshTimer() {
        val shouldRun =
            displayPreferences.advancedModeEnabled &&
                temperatureLogTimer == null &&
                currentTransport != null &&
                currentState?.connectionState == ConnectionState.CONNECTED
        if (shouldRun) {
            if (advancedDeviceDataTimer == null) {
                advancedDeviceDataTimer = Timer(10_000) {
                    captureDeviceDataSample(writeTemperatureLog = false)
                }.apply {
                    initialDelay = 0
                    start()
                }
            }
        } else {
            stopAdvancedDeviceDataRefreshTimer()
        }
    }

    private fun stopAdvancedDeviceDataRefreshTimer() {
        advancedDeviceDataTimer?.stop()
        advancedDeviceDataTimer = null
    }

    private fun captureDeviceDataSample(writeTemperatureLog: Boolean) {
        if (
            DesktopAutomaticWorkPolicy.shouldDeferDeviceDataSample(
                backgroundWorkInProgress = backgroundWorkInProgress,
                appMessageDialogVisible = appMessageDialogVisible,
                identityProbeInProgress = connectedDeviceIdentityProbeInProgress.get(),
            )
        ) {
            return
        }
        if (!temperatureLogSampleInProgress.compareAndSet(false, true)) {
            return
        }
        if (
            DesktopAutomaticWorkPolicy.shouldDeferDeviceDataSample(
                backgroundWorkInProgress = backgroundWorkInProgress,
                appMessageDialogVisible = appMessageDialogVisible,
                identityProbeInProgress = connectedDeviceIdentityProbeInProgress.get(),
            )
        ) {
            temperatureLogSampleInProgress.set(false)
            return
        }
        fun abortMissingConnection() {
            if (writeTemperatureLog) {
                setTemperatureLoggingEnabled(false)
            } else {
                updateAdvancedDeviceDataRefreshTimer()
            }
            temperatureLogSampleInProgress.set(false)
        }
        val sampleTransport: DeviceTransport = currentTransport ?: run {
            abortMissingConnection()
            return
        }
        val sampleState: DeviceSessionState = currentState ?: run {
            abortMissingConnection()
            return
        }
        Thread {
            try {
                val sampleTime = LocalDateTime.now().withNano(0)
                val sampleCommands =
                    if (sampleState.snapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
                        listOf("UTI")
                    } else {
                        listOf("TMP", "BAT")
                    }
                var nextState = sampleState
                for (command in sampleCommands) {
                    sampleTransport.sendCommands(listOf(command))
                    val responseLines = sampleTransport.readAvailableLines()
                    nextState = DeviceSessionWorkflow.ingestReportLines(nextState, responseLines)
                }
                if (currentTransport !== sampleTransport || currentState !== sampleState) {
                    return@Thread
                }
                val temperatureC = nextState.snapshot?.status?.temperatureC
                val externalBatteryVolts = nextState.snapshot?.status?.externalBatteryVolts
                val internalBatteryVolts = nextState.snapshot?.status?.internalBatteryVolts
                currentState = nextState
                loadedSnapshot = nextState.snapshot
                if (writeTemperatureLog) {
                    sessionLog.appendTemperatureSample(
                        productLabel(nextState.snapshot),
                        sampleTime,
                        temperatureC,
                        externalBatteryVolts,
                        internalBatteryVolts,
                    )
                }
                SwingUtilities.invokeLater {
                    refreshLiveDeviceDataFields(nextState.snapshot)
                }
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    if (currentTransport !== sampleTransport) {
                        return@invokeLater
                    }
                    if (writeTemperatureLog) {
                        setStatus("Temperature logging failed: ${exception.message ?: exception::class.simpleName}")
                    } else {
                        setStatus("Advanced Mode device data refresh failed: ${exception.message ?: exception::class.simpleName}")
                    }
                }
            } finally {
                temperatureLogSampleInProgress.set(false)
            }
        }.start()
    }

    private fun millisUntilNextSecond(): Int {
        val now = LocalDateTime.now()
        val nextSecond = now.withNano(0).plusSeconds(1)
        return Duration.between(now, nextSecond).toMillis().coerceAtLeast(0L).toInt()
    }

    private fun showRawCommandReplyDialog(
        command: String,
        responseLines: List<String>,
    ) {
        val replyText = if (responseLines.isEmpty()) {
            "No reply received."
        } else {
            responseLines.joinToString(separator = "\n")
        }
        val textArea =
            JTextArea(
                buildString {
                    appendLine("Command: $command")
                    appendLine()
                    append(replyText)
                },
            ).apply {
                isEditable = false
                lineWrap = false
                wrapStyleWord = false
                rows = 12
                columns = 72
                caretPosition = 0
                font = java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, font.size)
                border = BorderFactory.createEmptyBorder(8, 8, 8, 8)
            }
        val scrollPane =
            JScrollPane(textArea).apply {
                preferredSize = Dimension(760, 320)
            }
        val optionPane = JOptionPane(
            scrollPane,
            JOptionPane.PLAIN_MESSAGE,
            JOptionPane.DEFAULT_OPTION,
        )
        val dialog = optionPane.createDialog(this, "Reply From ${activeProductUiProfile().productLabel}")
        rawCommandReplyDialog?.dispose()
        rawCommandReplyDialog = dialog
        try {
            dialog.isVisible = true
        } finally {
            if (rawCommandReplyDialog === dialog) {
                rawCommandReplyDialog = null
            }
            dialog.dispose()
        }
    }

    private fun dismissRawCommandReplyDialog() {
        check(SwingUtilities.isEventDispatchThread())
        val dialog = rawCommandReplyDialog ?: return
        rawCommandReplyDialog = null
        dialog.dispose()
    }

    private fun showConnectionIndicator(state: ConnectionIndicatorState, message: String) {
        connectionIndicatorState = state
        connectionIndicatorMessage = message
        renderConnectionIndicator()
    }

    private fun renderConnectionIndicator() {
        val temperatureLoggingActive = temperatureLogTimer != null
        val state = when {
            thermalHeadlineWarningMessage != null -> ConnectionIndicatorState.WARNING
            temperatureLoggingActive -> ConnectionIndicatorState.CONNECTED
            else -> connectionIndicatorState
        }
        val message = thermalHeadlineWarningMessage
            ?: if (temperatureLoggingActive) {
                "Temperature logging in progress."
            } else {
                connectionIndicatorMessage
            }
        headlineLabel.text = "${state.label}: $message"
        headlineLabel.foreground = state.foreground
        headlineLabel.background = state.background
        headlineLabel.isVisible = true
        autoDetectButton.background = state.background
        autoDetectButton.foreground = state.foreground
        autoDetectButton.isOpaque = true
    }

    private fun selectedProbe(): SignalSlingerPortProbe? {
        return (portComboBox.selectedItem as? SignalSlingerPortProbe)?.takeUnless { it.isPlaceholder }
    }

    private fun connectedDeviceProbe(portInfo: com.openardf.serialslinger.transport.DesktopSerialPortInfo): SignalSlingerPortProbe {
        val snapshot = currentState?.snapshot ?: loadedSnapshot
        val productName = snapshot?.info?.productName?.takeIf { it.isNotBlank() }
            ?: selectedDeviceMode().productName
        return SignalSlingerPortProbe(
            portInfo = portInfo,
            state = PortProbeState.DETECTED,
            summary = "$productName connected",
            productName = productName,
            appBaud = snapshot?.info?.appBaud,
            lastProbedAtMs = System.currentTimeMillis(),
        )
    }

    private fun noConnectedDeviceProbe(): SignalSlingerPortProbe {
        return SignalSlingerPortProbe(
            portInfo = com.openardf.serialslinger.transport.DesktopSerialPortInfo(
                systemPortName = "",
                systemPortPath = "",
                descriptivePortName = "",
                portDescription = "",
            ),
            state = PortProbeState.NOT_DETECTED,
            summary = "No Connected Device Found",
            isPlaceholder = true,
        )
    }

    private fun connectedAliasGroupKey(): String? {
        if (currentState?.connectionState != ConnectionState.CONNECTED) {
            return null
        }
        val portPath = currentConnectedPortPath ?: return null
        return DesktopSmartPollingPolicy.aliasGroupKey(portPath)
    }

    private fun selectPort(systemPortPath: String) {
        for (index in 0 until portModel.size) {
            val probe = portModel.getElementAt(index)
            if (probe.portInfo.systemPortPath == systemPortPath) {
                portComboBox.selectedIndex = index
                break
            }
        }
    }

    private fun loadPort(
        portPath: String,
        resetConnectedState: Boolean = false,
        replacementIdentity: DeviceIdentityObservation? = null,
    ): LoadedConnection {
        if (
            currentConnectedPortPath == portPath &&
            currentTransport != null &&
            currentState != null &&
            currentState?.connectionState == ConnectionState.CONNECTED
        ) {
            val refreshState =
                if (resetConnectedState) {
                    DeviceSessionWorkflow.connected()
                } else {
                    requireNotNull(currentState)
                }
            val transport = requireNotNull(currentTransport)
            val reportProgress = { completed: Int, total: Int ->
                setBusyProgressRange(0, 85, completed, total, commandProgressLabel(completed, total))
            }
            val initialRefresh = if (replacementIdentity == null) {
                DeviceSessionController.refreshFromDevice(
                    state = refreshState,
                    transport = transport,
                    startEditing = true,
                    progress = reportProgress,
                    afterCommand = ::drainResidualStartupReportAfterVer,
                    suspendArduconTransmissions = loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true),
                )
            } else {
                DeviceSessionController.reloadReplacementSettings(
                    transport = transport,
                    observed = replacementIdentity,
                    afterCommand = ::drainResidualStartupReportAfterVer,
                    progress = reportProgress,
                ) { attempt, failure ->
                    SwingUtilities.invokeLater {
                        appendLog(
                            "Device Change Reload Attempt",
                            listOf(DesktopLogEntry("Read attempt $attempt of 2: ${failure.message}", DesktopLogCategory.APP)) +
                                traceEntriesToLogEntries(failure.traceEntries),
                        )
                    }
                }
            }
            requireLoadResponses(portPath, initialRefresh)
            setBusyProgress(88, 100, "Checking temperature reset support")
            val temperatureResetProbe = probeTemperatureResetSupport(initialRefresh, requireNotNull(currentTransport))
            setBusyProgress(92, 100, "Checking device time")
            val finalClockSample = postLoadClockSample(requireNotNull(currentTransport), temperatureResetProbe.result.state.snapshot)
            setBusyProgress(100, 100, "Done")
            val finalResult = mergeLoadResults(temperatureResetProbe.result, finalClockSample?.first)
            return LoadedConnection(
                portPath = portPath,
                transport = requireNotNull(currentTransport),
                result = finalResult,
                previousTransport = null,
                previousState = null,
                loadLogTitle = "Load",
                loadLogLeadEntries = emptyList(),
                clockAnchor = finalClockSample?.second,
                temperatureResetCommandsSupported = temperatureResetProbe.supported,
            )
        }

        check(replacementIdentity == null) {
            "The connection changed during reload. Connect the transmitter and select Find Device."
        }
        val previousTransport = currentTransport
        val previousState = currentState
        var transport = desktopLoadTransportFor(portPath)
        val initialLoad =
            try {
                loadWithTransport(
                    portPath = portPath,
                    transport = transport,
                    suspendArduconTransmissions = isArduconLoadMode(portPath),
                )
            } catch (failure: Exception) {
                transport.disconnect()
                if (!shouldTryArduconLoadFallback(portPath, failure)) {
                    throw failure
                }
                val fallbackTransport = arduconDesktopLoadTransportFor(portPath)
                try {
                    val fallbackLoad = loadWithTransport(
                        portPath = portPath,
                        transport = fallbackTransport,
                        suspendArduconTransmissions = true,
                    )
                    transport = fallbackTransport
                    knownProbeResults[portPath] = SignalSlingerPortProbe(
                        portInfo = resolvePortInfoFor(portPath),
                        state = PortProbeState.DETECTED,
                        summary = "Arducon detected",
                        evidenceLines = fallbackLoad.linesReceived.take(3),
                        productName = "Arducon",
                        appBaud = 57_600,
                        lastProbedAtMs = System.currentTimeMillis(),
                    )
                    fallbackLoad
                } catch (fallbackFailure: Exception) {
                    fallbackTransport.disconnect()
                    throw fallbackFailure
                }
            }
        setBusyProgress(88, 100, "Checking temperature reset support")
        val temperatureResetProbe = probeTemperatureResetSupport(initialLoad, transport)
        setBusyProgress(92, 100, "Checking device time")
        val finalClockSample = postLoadClockSample(transport, temperatureResetProbe.result.state.snapshot)
        setBusyProgress(100, 100, "Done")
        val finalResult = mergeLoadResults(temperatureResetProbe.result, finalClockSample?.first)

        return LoadedConnection(
            portPath = portPath,
            transport = transport,
            result = finalResult,
            previousTransport = previousTransport,
            previousState = previousState,
            loadLogTitle = "Load",
            loadLogLeadEntries = emptyList(),
            clockAnchor = finalClockSample?.second,
            temperatureResetCommandsSupported = temperatureResetProbe.supported,
        )
    }

    private fun loadWithTransport(
        portPath: String,
        transport: DesktopSerialTransport,
        suspendArduconTransmissions: Boolean,
    ): DeviceLoadResult {
        val load = DeviceSessionController.connectAndLoad(
            transport,
            progress = { completed, total ->
                setBusyProgressRange(0, 85, completed, total, commandProgressLabel(completed, total))
            },
            afterCommand = ::drainResidualStartupReportAfterVer,
            suspendArduconTransmissions = suspendArduconTransmissions,
        )
        requireLoadResponses(portPath, load)
        return load
    }

    private fun isArduconLoadMode(portPath: String): Boolean {
        val probe = knownProbeResults[portPath]
        return selectedDeviceMode() == DeviceMode.ARDUCON ||
            probe?.productName.equals("Arducon", ignoreCase = true) ||
            probe?.appBaud == 57_600
    }

    private fun shouldTryArduconLoadFallback(
        portPath: String,
        failure: Exception,
    ): Boolean {
        if (selectedDeviceMode() != DeviceMode.ARDUCON) {
            return false
        }
        val probe = knownProbeResults[portPath]
        if (probe?.productName.equals("Arducon", ignoreCase = true) || probe?.appBaud == 57_600) {
            return false
        }
        val message = failure.message.orEmpty().lowercase()
        return message.contains("no response from device") || message.contains("no recognizable device response")
    }

    private fun desktopLoadTransportFor(portPath: String): DesktopSerialTransport {
        val probe = knownProbeResults[portPath]
        return if (
            selectedDeviceMode() == DeviceMode.ARDUCON ||
            probe?.productName.equals("Arducon", ignoreCase = true) ||
            probe?.appBaud == 57_600
        ) {
            arduconDesktopLoadTransportFor(portPath)
        } else {
            DesktopSerialTransport(portPath)
        }
    }

    private fun arduconDesktopLoadTransportFor(portPath: String): DesktopSerialTransport {
        return DesktopSerialTransport(
            portDescriptor = portPath,
            baudRate = 57_600,
            lineTerminator = "\r",
            wakePreamble = "",
            stopBits = DesktopSerialStopBits.TWO,
        )
    }

    private fun loadPortWithAliasFallback(portPath: String): LoadedConnection {
        var lastFailure: Exception? = null
        DesktopSmartPollingPolicy.aliasCandidates(portPath).forEach { candidatePort ->
            try {
                return loadPort(candidatePort)
            } catch (exception: Exception) {
                lastFailure = exception
                if (!isTransientPortLoadFailure(exception)) {
                    throw exception
                }
            }
        }
        throw lastFailure ?: IllegalStateException("No serial port candidate was available for `$portPath`.")
    }

    private fun isTransientPortLoadFailure(exception: Exception): Boolean {
        val message = exception.message.orEmpty().lowercase()
        return message.contains("error code 2") ||
            message.contains("failed to write complete payload") ||
            message.contains("invalid port descriptor")
    }

    private fun requireLoadResponses(
        portPath: String,
        result: DeviceLoadResult,
    ) {
        DesktopLoadValidationSupport.validate(portPath, result)?.let { error(it) }
    }

    private fun drainResidualStartupReportAfterVer(
        command: String,
        state: DeviceSessionState,
        transport: DeviceTransport,
    ): DeviceLoadInterventionResult? {
        if (!command.equals("VER", ignoreCase = true)) {
            return null
        }
        val desktopTransport = transport as? DesktopSerialTransport ?: return null
        val lines = mutableListOf<String>()
        val traceEntries = mutableListOf<SerialTraceEntry>()
        val deadline = System.currentTimeMillis() + STARTUP_REPORT_DRAIN_MAX_WAIT_MS
        var quietReads = 0

        while (System.currentTimeMillis() < deadline && quietReads < STARTUP_REPORT_DRAIN_QUIET_READ_COUNT) {
            val responseLines = desktopTransport.readAvailableLinesBriefly(STARTUP_REPORT_DRAIN_READ_WINDOW_MS)
            if (responseLines.isEmpty()) {
                quietReads++
                if (quietReads < STARTUP_REPORT_DRAIN_QUIET_READ_COUNT) {
                    Thread.sleep(STARTUP_REPORT_DRAIN_QUIET_PAUSE_MS)
                }
            } else {
                val receivedAtMs = System.currentTimeMillis()
                lines += responseLines
                traceEntries += responseLines.map { line ->
                    SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                }
                quietReads = 0
            }
        }

        if (lines.isEmpty()) {
            return null
        }

        return DeviceLoadInterventionResult(
            state = DeviceSessionWorkflow.ingestReportLines(state, lines),
            commandsSent = emptyList(),
            linesReceived = lines,
            traceEntries = traceEntries,
        )
    }

    private fun mergeLoadResults(
        base: DeviceLoadResult,
        additional: DeviceLoadResult?,
    ): DeviceLoadResult {
        additional ?: return base
        return DeviceLoadResult(
            state = additional.state,
            commandsSent = base.commandsSent + additional.commandsSent,
            linesReceived = base.linesReceived + additional.linesReceived,
            traceEntries = base.traceEntries + additional.traceEntries,
        )
    }

    private fun probeTemperatureResetSupport(
        base: DeviceLoadResult,
        transport: DeviceTransport,
    ): TemperatureResetCapabilityLoadResult {
        val snapshot = base.state.snapshot
        if (snapshot?.capabilities?.supportsExtendedTemperatureReadback != true) {
            return TemperatureResetCapabilityLoadResult(result = base, supported = false)
        }
        if (snapshot.info.productName.equals("Arducon", ignoreCase = true)) {
            return TemperatureResetCapabilityLoadResult(result = base, supported = false)
        }
        val command = TemperatureResetSupport.probeCommand
        val sentAtMs = System.currentTimeMillis()
        transport.sendCommands(listOf(command))
        val responseLines = transport.readAvailableLines()
        val receivedAtMs = System.currentTimeMillis()
        return TemperatureResetCapabilityLoadResult(
            result = base.copy(
                commandsSent = base.commandsSent + command,
                linesReceived = base.linesReceived + responseLines,
                traceEntries = base.traceEntries +
                    SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command) +
                    responseLines.map { line ->
                        SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                    },
            ),
            supported = TemperatureResetSupport.isSupportedProbeResponse(responseLines),
        )
    }

    private fun withWorkshopBootloaderVersion(
        connection: LoadedConnection,
        bootloaderVersion: String,
        bootloaderProtocolVersion: Int? = null,
    ): LoadedConnection {
        val state = connection.result.state
        val snapshot = state.snapshot ?: return connection
        val updatedSnapshot = snapshot.copy(
            info = snapshot.info.copy(
                bootloaderVersion = bootloaderVersion,
                bootloaderProtocolVersion = bootloaderProtocolVersion ?: snapshot.info.bootloaderProtocolVersion,
            ),
        )
        val updatedState = state.copy(snapshot = updatedSnapshot)
        return connection.copy(
            result = connection.result.copy(state = updatedState),
        )
    }

    private fun postLoadClockSample(
        transport: DesktopSerialTransport,
        snapshot: DeviceSnapshot?,
    ): Pair<DeviceLoadResult, ClockDisplayAnchor>? {
        val loadedSnapshot = snapshot ?: return null
        if (!loadedSnapshot.capabilities.supportsScheduling) {
            return null
        }
        if (!loadedSnapshot.hasWallClockTimeSet()) {
            return null
        }

        Thread.sleep(80L)
        val samples = observeClockPhaseSamples(transport, maxSamples = 4)
        cachedManualWriteDelayMillis = estimateManualWriteDelayMillis(samples)
        var updatedState = DeviceSessionState(
            connectionState = ConnectionState.CONNECTED,
            snapshot = loadedSnapshot,
            editableSettings = EditableDeviceSettings.fromDeviceSettings(loadedSnapshot.settings),
        )
        samples.forEach { sample ->
            updatedState = DeviceSessionWorkflow.ingestReportLines(updatedState, sample.responseLines)
        }
        val phaseErrorMillis = DesktopInputSupport.estimateClockPhaseErrorMillisWithCoarseFallback(
            samples.map { sample ->
                DesktopInputSupport.ClockPhaseSample(
                    midpointAt = sample.midpointAt,
                    reportedTimeCompact = sample.reportedTimeCompact,
                )
            },
        )
        val latestSample = samples.lastOrNull()
        return DeviceLoadResult(
            state = updatedState,
            commandsSent = samples.map { it.command },
            linesReceived = samples.flatMap { it.responseLines },
            traceEntries = buildList {
                samples.forEach { sample ->
                    add(SerialTraceEntry(sample.sentAtMs, SerialTraceDirection.TX, sample.command))
                    addAll(sample.responseLines.map { line ->
                        SerialTraceEntry(sample.receivedAtMs, SerialTraceDirection.RX, line)
                    })
                }
            },
        ) to ClockDisplayAnchor(
            currentTimeCompact = latestSample?.reportedTimeCompact,
            referenceTime = latestSample?.midpointAt,
            phaseErrorMillis = phaseErrorMillis,
        )
    }

    private fun applyLoadedConnection(connection: LoadedConnection) {
        if (connection.previousTransport != null && connection.previousTransport !== connection.transport) {
            connection.previousState?.let { previousState ->
                DeviceSessionController.disconnect(previousState, connection.previousTransport)
            }
        }

        currentTransport = connection.transport
        currentState = connection.result.state
        currentConnectedPortPath = connection.portPath
        loadedSnapshot = connection.result.state.snapshot
        automaticDeviceTimeSyncFailureSuppressed = connection.clockSyncDeclined
        lastConnectedDeviceIdentityProbeAtMs = 0L
        updateProductSectionTitles(loadedSnapshot)
        temperatureResetCommandsSupported = connection.temperatureResetCommandsSupported
        consecutiveDeviceTimeCheckNoResponseCount = 0
        if (cloneSessionTemplateLocked) {
            updateCloneTemplateLabel(
                cloneTemplateAttachedDeviceStateMessage(),
                Color(0x9A, 0x67, 0x11),
            )
        } else {
            updateCloneTemplateLabel("Clone settings not loaded. Select Load Clone Settings.")
        }
        updateCloneWorkflowControls()
        autoDetectNoDeviceFound = false
        showConnectionIndicator(ConnectionIndicatorState.CONNECTED, connectionIndicatorText(connection.result.state.snapshot, connection.portPath))
        portMemory.saveLastWorkingPortPath(connection.portPath)
        try {
            knownProbeResults[connection.portPath] = connectedDeviceProbe(resolvePortInfoFor(connection.portPath))
            connection.clockAnchor?.let { anchor ->
                applyClockDisplayAnchor(anchor)
                updateClockPhaseWarning(anchor.phaseErrorMillis)
            }
            maybeTriggerAutomaticDeviceTimeSync()
            applySnapshotToForm(
                connection.result.state.snapshot,
                recalculateClockOffset = connection.clockAnchor == null,
            )
            updateAdvancedDeviceDataRefreshTimer()
            SwingUtilities.invokeLater {
                requestFindDeviceFocus()
            }
            appendLoadLog(
                title = connection.loadLogTitle,
                result = connection.result,
                leadEntries = listOf(connectedDeviceLogEntry(connection.result.state.snapshot, connection.portPath)) +
                    connection.loadLogLeadEntries,
            )
            refreshAvailablePorts(silent = true)
            maybeOfferAutomaticFirmwareUpdate(connection.portPath)
        } catch (exception: Exception) {
            appendLog(
                "Load Apply Error",
                listOf(
                    DesktopLogEntry(
                        "Failed while applying loaded settings for ${connection.portPath}: ${exception.message ?: exception::class.simpleName}",
                        DesktopLogCategory.APP,
                    ),
                ),
            )
            setStatus("Load apply error on ${connection.portPath}.")
            throw exception
        }
    }

    private fun maybeOfferAutomaticFirmwareUpdate(portPath: String) {
        if (!displayPreferences.automaticFirmwareUpdatesEnabled) {
            return
        }
        if (
            DesktopAutomaticWorkPolicy.shouldDeferFirmwareOffer(
                firmwareCheckInProgress = automaticFirmwareUpdateCheckInProgress,
                firmwarePromptVisible = automaticFirmwareUpdatePromptVisible,
                backgroundWorkInProgress = backgroundWorkInProgress,
                appMessageDialogVisible = appMessageDialogVisible,
            )
        ) {
            Timer(350) {
                maybeOfferAutomaticFirmwareUpdate(portPath)
            }.apply {
                isRepeats = false
                start()
            }
            return
        }
        val snapshot = loadedSnapshot ?: return
        val productName = snapshot.info.productName.orEmpty().trim()
        val firmwareVersion = snapshot.info.softwareVersion.orEmpty().trim()
        val hardwareBuild = snapshot.info.hardwareBuild.orEmpty().trim()
        val residentFirmwareVersion =
            if (productName.equals(DeviceMode.SIGNALSLINGER.productName, ignoreCase = true) && hardwareBuild.isNotBlank()) {
                runCatching {
                    SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory())
                        .latestResidentForHardware(hardwareBuild)
                        ?.release
                        ?.version
                }.getOrNull()
            } else {
                null
            }
        val snapshotKey = FirmwareUpdateOfferSupport.snapshotKey(snapshot, residentFirmwareVersion)
        if (snapshotKey == lastAutomaticFirmwareOfferSnapshotKey) {
            return
        }
        lastAutomaticFirmwareOfferSnapshotKey = snapshotKey

        automaticFirmwareUpdateCheckInProgress = true
        Thread {
            val result =
                when {
                    productName.equals(DeviceMode.SIGNALSLINGER.productName, ignoreCase = true) &&
                        hardwareBuild.isNotBlank() &&
                        SignalSlingerFirmwareUpdate.supportsBootloaderUpdate(firmwareVersion) ->
                        runCatching {
                            AutomaticFirmwareUpdateSelection.SignalSlinger(
                                SignalSlingerReleaseCache(desktopSignalSlingerReleaseCacheDirectory()).selectLatestForUpdate(
                                    hardwareBuild = hardwareBuild,
                                    currentFirmwareVersion = firmwareVersion,
                                ),
                            )
                        }
                    productName.equals(DeviceMode.ARDUCON.productName, ignoreCase = true) ->
                        runCatching {
                            AutomaticFirmwareUpdateSelection.Arducon(
                                ArduconReleaseCache(desktopArduconReleaseCacheDirectory()).selectLatestForUpdate(
                                    currentFirmwareVersion = firmwareVersion,
                                ),
                            )
                        }
                    else -> return@Thread
                }
            SwingUtilities.invokeLater {
                automaticFirmwareUpdateCheckInProgress = false
                val selection = result.getOrNull() ?: return@invokeLater
                if (
                    currentConnectedPortPath != portPath ||
                    !loadedSnapshot?.info?.productName.orEmpty().trim().equals(productName, ignoreCase = true) ||
                    loadedSnapshot?.info?.hardwareBuild.orEmpty().trim() != hardwareBuild ||
                    loadedSnapshot?.info?.softwareVersion.orEmpty().trim() != firmwareVersion
                ) {
                    return@invokeLater
                }
                if (
                    DesktopAutomaticWorkPolicy.shouldDeferFirmwareOffer(
                        firmwareCheckInProgress = false,
                        firmwarePromptVisible = automaticFirmwareUpdatePromptVisible,
                        backgroundWorkInProgress = backgroundWorkInProgress,
                        appMessageDialogVisible = appMessageDialogVisible,
                    )
                ) {
                    if (lastAutomaticFirmwareOfferSnapshotKey == snapshotKey) {
                        lastAutomaticFirmwareOfferSnapshotKey = null
                    }
                    Timer(350) {
                        maybeOfferAutomaticFirmwareUpdate(portPath)
                    }.apply {
                        isRepeats = false
                        start()
                    }
                    return@invokeLater
                }
                automaticFirmwareUpdatePromptVisible = true
                try {
                    val sourceText = automaticFirmwareUpdateSourceText(selection)
                    val choice = JOptionPane.showConfirmDialog(
                        this,
                        "$sourceText\n\nCurrent firmware: $firmwareVersion\nAvailable firmware: ${selection.version}\nHardware: ${selection.board}\n\nUpdate ${selection.productLabel} now?",
                        "Update ${selection.productLabel}",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                    )
                    if (choice == JOptionPane.YES_OPTION) {
                        when (selection) {
                            is AutomaticFirmwareUpdateSelection.SignalSlinger ->
                                updateSignalSlingerFromReleaseInfo(
                                    portPath = portPath,
                                    manifestFile = selection.selection.manifestFile,
                                    recoverAlreadyWaiting = false,
                                )
                            is AutomaticFirmwareUpdateSelection.Arducon ->
                                updateArduconFromReleaseInfo(
                                    portPath = portPath,
                                    manifestFile = selection.selection.manifestFile,
                                )
                        }
                    }
                } finally {
                    automaticFirmwareUpdatePromptVisible = false
                }
            }
        }.apply {
            name = "serialslinger-automatic-firmware-update-check"
            isDaemon = true
            start()
        }
    }

    private sealed class AutomaticFirmwareUpdateSelection {
        abstract val productLabel: String
        abstract val version: String
        abstract val board: String

        data class SignalSlinger(
            val selection: SignalSlingerReleaseSelection,
        ) : AutomaticFirmwareUpdateSelection() {
            override val productLabel: String = "SignalSlinger"
            override val version: String = selection.release.version
            override val board: String = selection.release.board
        }

        data class Arducon(
            val selection: ArduconReleaseSelection,
        ) : AutomaticFirmwareUpdateSelection() {
            override val productLabel: String = "Arducon"
            override val version: String = selection.release.version
            override val board: String = selection.release.board
        }
    }

    private fun automaticFirmwareUpdateSourceText(selection: AutomaticFirmwareUpdateSelection): String {
        return when (selection) {
            is AutomaticFirmwareUpdateSelection.SignalSlinger ->
                if (selection.selection.source == SignalSlingerReleaseSelectionSource.RESIDENT) {
                    if (selection.selection.downloadFailure != null) {
                        "SerialSlinger could not download the latest release, but a resident update is available."
                    } else {
                        "SerialSlinger already has this update saved locally."
                    }
                } else {
                    "SerialSlinger downloaded the latest update."
                }
            is AutomaticFirmwareUpdateSelection.Arducon ->
                if (selection.selection.source == ArduconReleaseSelectionSource.RESIDENT) {
                    if (selection.selection.downloadFailure != null) {
                        "The latest Arducon release could not be downloaded, but a resident update is available."
                    } else {
                        "This Arducon update is already saved locally."
                    }
                } else {
                    "Downloaded the latest Arducon update."
                }
        }
    }

    private fun resolvePortInfoFor(portPath: String): DesktopSerialPortInfo {
        return knownProbeResults[portPath]?.portInfo
            ?: SignalSlingerPortDiscovery.listAvailablePorts()
                .map { it.portInfo }
                .firstOrNull { it.systemPortPath == portPath }
            ?: DesktopSerialPortInfo(
                systemPortName = portPath.substringAfterLast('/'),
                systemPortPath = portPath,
                descriptivePortName = portPath,
                portDescription = "Connected serial port",
            )
    }

    private fun setLogVisible(isVisible: Boolean) {
        logVisible = isVisible
        if (::showLogMenuItem.isInitialized) {
            showLogMenuItem.isSelected = isVisible
        }
        displayPreferences = displayPreferences.copy(logVisible = isVisible)
        persistDisplayPreferences()
        contentSplitPane.rightComponent = if (isVisible) logScroll else JPanel()
        contentSplitPane.dividerSize = if (isVisible) 8 else 0
        if (isVisible) {
            logAutoScroll = true
            contentSplitPane.resizeWeight = 0.60
            contentSplitPane.setDividerLocation(0.60)
            SwingUtilities.invokeLater { scrollLogToBottom() }
        } else {
            contentSplitPane.resizeWeight = 1.0
        }
        setBusy(backgroundWorkInProgress)
        revalidate()
        repaint()
    }

    private fun openLogFolder() {
        val logDirectory = sessionLog.logDirectory().toFile()
        require(Desktop.isDesktopSupported()) {
            "Desktop integration is not supported on this system."
        }
        Desktop.getDesktop().open(logDirectory)
        setStatus("Opened log folder ${logDirectory.absolutePath}.")
    }

    private fun copyCurrentLogToClipboard() {
        val currentLogText = sessionLog.loadCurrentLogText()
        if (currentLogText.isBlank()) {
            JOptionPane.showMessageDialog(this, "There is no current log content to copy yet.")
            return
        }

        Toolkit.getDefaultToolkit().systemClipboard.setContents(
            StringSelection(currentLogText),
            null,
        )
        setStatus("Copied current log to the clipboard.")
    }

    private fun showTemperatureLogsDialog() {
        val logs = sessionLog.listTemperatureLogFiles()
        if (logs.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No saved temperature logs were found.", "Temperature Logs", JOptionPane.INFORMATION_MESSAGE)
            return
        }

        val list = JList(logs.toTypedArray()).apply {
            selectionMode = ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
            selectedIndex = 0
            visibleRowCount = logs.size.coerceIn(4, 10)
            cellRenderer =
                object : DefaultListCellRenderer() {
                    override fun getListCellRendererComponent(
                        list: JList<*>?,
                        value: Any?,
                        index: Int,
                        isSelected: Boolean,
                        cellHasFocus: Boolean,
                    ): Component {
                        val component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus)
                        val logFile = value as? DesktopTemperatureLogFile
                        text =
                            logFile?.let {
                                "${it.name}  ${formatLogTimestamp(it.lastModifiedMs)}  ${formatByteCount(it.sizeBytes)}"
                            } ?: value.toString()
                        return component
                    }
                }
        }

        val options = arrayOf("Open Selected", "Copy Path", "Delete Selected", "Delete All", "Open Log Folder", "Close")
        when (
            JOptionPane.showOptionDialog(
                this,
                JScrollPane(list).apply {
                    preferredSize = Dimension(760, 260)
                },
                "Temperature Logs",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options.first(),
            )
        ) {
            0 -> openSelectedTemperatureLog(list.selectedValue)
            1 -> copySelectedTemperatureLogPaths(list.selectedValuesList)
            2 -> confirmAndDeleteTemperatureLogs(list.selectedValuesList)
            3 -> confirmAndDeleteAllTemperatureLogs()
            4 -> openLogFolder()
        }
    }

    private fun openSelectedTemperatureLog(selectedLog: DesktopTemperatureLogFile?) {
        if (selectedLog == null) {
            JOptionPane.showMessageDialog(this, "Select a temperature log first.")
            return
        }
        require(Desktop.isDesktopSupported()) {
            "Desktop integration is not supported on this system."
        }
        Desktop.getDesktop().open(selectedLog.path.toFile())
        setStatus("Opened ${selectedLog.name}.")
    }

    private fun copySelectedTemperatureLogPaths(selectedLogs: List<DesktopTemperatureLogFile>) {
        if (selectedLogs.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one temperature log first.")
            return
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(
            StringSelection(selectedLogs.joinToString(separator = System.lineSeparator()) { it.path.toAbsolutePath().toString() }),
            null,
        )
        setStatus(
            if (selectedLogs.size == 1) {
                "Copied temperature log path to the clipboard."
            } else {
                "Copied ${selectedLogs.size} temperature log paths to the clipboard."
            },
        )
    }

    private fun confirmAndDeleteTemperatureLogs(selectedLogs: List<DesktopTemperatureLogFile>) {
        if (selectedLogs.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one temperature log first.")
            return
        }
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Delete ${selectedLogs.size} selected temperature log file(s)?",
            "Delete Temperature Logs",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }
        val deletedCount = selectedLogs.count { sessionLog.deleteTemperatureLog(it.path) }
        setStatus(
            if (deletedCount == 1) {
                "Deleted 1 temperature log."
            } else {
                "Deleted $deletedCount temperature logs."
            },
        )
    }

    private fun confirmAndDeleteAllTemperatureLogs() {
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Delete all saved SerialSlinger temperature CSV files in ${sessionLog.logDirectory()}?",
            "Delete All Temperature Logs",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }
        val deletedCount = sessionLog.deleteAllTemperatureLogs()
        setStatus(
            if (deletedCount == 1) {
                "Deleted 1 temperature log."
            } else {
                "Deleted $deletedCount temperature logs."
            },
        )
    }

    private fun formatLogTimestamp(timestampMs: Long): String {
        return Instant.ofEpochMilli(timestampMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .toString()
            .replace('T', ' ')
    }

    private fun formatByteCount(sizeBytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            sizeBytes >= mb -> String.format("%.1f MB", sizeBytes / mb)
            sizeBytes >= kb -> String.format("%.1f KB", sizeBytes / kb)
            else -> "$sizeBytes B"
        }
    }

    private fun confirmAndClearCurrentLog() {
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Archive the current log and start a fresh empty log file?",
            "Clear Current Log",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }

        val archivedFile = sessionLog.archiveCurrentLog()
        refreshDisplayedLogFromDisk()
        if (archivedFile != null) {
            setStatus("Archived current log to ${archivedFile.fileName}.")
        } else {
            setStatus("Current log was already empty.")
        }
    }

    private fun confirmAndDeleteAllLogs() {
        val confirmation = JOptionPane.showConfirmDialog(
            this,
            "Delete all SerialSlinger log files in ${sessionLog.logDirectory()}?",
            "Delete All Log Files",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.WARNING_MESSAGE,
        )
        if (confirmation != JOptionPane.OK_OPTION) {
            return
        }

        val deletedCount = sessionLog.deleteAllLogs()
        refreshDisplayedLogFromDisk()
        setStatus(
            if (deletedCount == 1) {
                "Deleted 1 log file."
            } else {
                "Deleted $deletedCount log files."
            },
        )
    }

    private fun refreshDisplayedLogFromDisk() {
        logPane.text = ""
        appendRenderedLog(sessionLog.loadCurrentLogText())
    }

    private fun appendRenderedLog(rendered: String) {
        if (rendered.isEmpty()) {
            return
        }

        val document = logPane.styledDocument
        rendered.split('\n').forEach { line ->
            val style = styleForRenderedLogLine(line)
            document.insertString(document.length, "$line\n", style)
        }
        if (logAutoScroll) {
            SwingUtilities.invokeLater { scrollLogToBottom() }
        }
    }

    private fun syncDeviceTimeToSystem(
        automaticRequest: Boolean = false,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val transport = currentTransport
        val state = currentState
        val snapshot = loadedSnapshot
        if (transport == null || state == null || snapshot == null) {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            onComplete(false)
            return
        }
        if (!snapshot.capabilities.supportsScheduling) {
            JOptionPane.showMessageDialog(this, "This firmware version does not report scheduling/time support.")
            onComplete(false)
            return
        }

        if (!confirmClockPower(snapshot, transport)) {
            onComplete(false)
            return
        }
        runInBackground(
            status = "Syncing device time to system time...",
            operationSnapshot = snapshot,
            operationTransport = transport,
            onFailure = {
                if (automaticRequest) {
                    automaticDeviceTimeSyncFailureSuppressed = true
                }
            },
        ) {
            try {
                val syncProgressTotal = estimatedSyncProgressUnits()
                setBusyProgress(0, syncProgressTotal, "Preparing sync")
                val syncResult = performAlignedTimeSync(
                    transport = transport,
                    state = state,
                    snapshot = snapshot,
                    onProgress = { completed, label ->
                        setBusyProgress(completed, syncProgressTotal, label)
                    },
                )
                setBusyProgress(syncProgressTotal, syncProgressTotal, "Done")
                val finalAttempt = syncResult.finalAttempt
                currentState = finalAttempt.state
                loadedSnapshot = finalAttempt.state.snapshot
                deviceTimeOffset = Duration.ofMillis(-(finalAttempt.phaseErrorMillis ?: 0L))
                lastDeviceTimeCheckAtMs = System.currentTimeMillis()
                automaticDeviceTimeSyncFailureSuppressed = false

                SwingUtilities.invokeLater {
                    applySnapshotToForm(finalAttempt.state.snapshot, recalculateClockOffset = false)
                    appendSyncLog(
                        attempts = syncResult.attempts,
                        latencySamples = syncResult.latencySamples,
                    )
                    updateClockPhaseWarning(finalAttempt.phaseErrorMillis)
                    setStatus(
                        finalAttempt.phaseErrorMillis?.let { phase ->
                            "Device time synchronized. Measured phase error ${DesktopInputSupport.formatSignedDurationMillis(phase)}."
                        } ?: "Device time synchronized.",
                    )
                    Timer(1) { onComplete(true) }.apply {
                        isRepeats = false
                        start()
                    }
                }
            } catch (exception: Exception) {
                SwingUtilities.invokeLater {
                    Timer(1) { onComplete(false) }.apply {
                        isRepeats = false
                        start()
                    }
                }
                throw exception
            }
        }
    }

    private fun setDeviceTimeToSelection() {
        val transport = currentTransport
        val state = currentState
        val snapshot = loadedSnapshot
        val intendedTimeSetMode = displayPreferences.timeSetMode
        if (transport == null || state == null || snapshot == null) {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }
        if (!snapshot.capabilities.supportsScheduling) {
            JOptionPane.showMessageDialog(this, "This firmware version does not report scheduling/time support.")
            return
        }

        val selectedBaseTime = try {
            val selected = selectedSpinnerDateTime(manualTimeSpinner)
            val validatedCompact = DesktopInputSupport.validateCurrentTimeForWrite(
                DesktopInputSupport.formatCompactTimestamp(selected),
            )
            requireNotNull(validatedCompact) { "Choose a valid date and time to apply." }
            DesktopInputSupport.parseCompactTimestamp(validatedCompact)
        } catch (exception: IllegalArgumentException) {
            showTimeSetModePreservingDialog(
                title = "Set Device Time",
                message = exception.message ?: "Choose a valid date and time to apply.",
                messageType = JOptionPane.INFORMATION_MESSAGE,
                intendedMode = intendedTimeSetMode,
            )
            return
        }
        if (!confirmClockPower(snapshot, transport)) return
        val selectedAt = java.time.LocalDateTime.now()
        val selectedCompact = DesktopInputSupport.formatCompactTimestamp(selectedBaseTime)
        val optimisticSnapshot = snapshot.copy(
            settings = snapshot.settings.copy(currentTimeCompact = selectedCompact),
        )
        currentState = state.copy(snapshot = optimisticSnapshot)
        loadedSnapshot = optimisticSnapshot
        deviceTimeOffset = Duration.between(selectedAt, selectedBaseTime)
        applySnapshotToForm(optimisticSnapshot, recalculateClockOffset = false)
        setStatus("Setting device time to ${DesktopInputSupport.formatSystemTimestamp(selectedBaseTime)}...")

        runInBackground(
            "Setting device time to ${DesktopInputSupport.formatSystemTimestamp(selectedBaseTime)}...",
            showErrorDialog = false,
            operationSnapshot = snapshot,
            operationTransport = transport,
        ) {
            try {
                val setResult = performAlignedManualTimeSet(
                    transport = transport,
                    state = state,
                    snapshot = snapshot,
                    selectedBaseTime = selectedBaseTime,
                    selectedAt = selectedAt,
                )
                currentState = setResult.attempt.state
                loadedSnapshot = setResult.attempt.state.snapshot
                lastDeviceTimeCheckAtMs = System.currentTimeMillis()

                SwingUtilities.invokeLater {
                    applySnapshotToForm(setResult.attempt.state.snapshot, recalculateClockOffset = false)
                    appendSyncLog(
                        title = "Set Device Time",
                        attempts = listOf(setResult.attempt),
                        latencySamples = setResult.latencySamples,
                    )
                    updateClockPhaseWarning(setResult.attempt.phaseErrorMillis)
                    if (setResult.succeeded) {
                        setStatus("Device time set to ${DesktopInputSupport.formatSystemTimestamp(selectedBaseTime)}.")
                    } else {
                        setStatus("Device time was written, but verification differed from the requested manual set.")
                        showTimeSetModePreservingDialog(
                            title = "Set Device Time",
                            message =
                                "The device time was written, but verification differed from the requested manual set by " +
                                    "${setResult.deviationMillis?.let(DesktopInputSupport::formatSignedDurationMillis) ?: "an unknown amount"}.\n\n" +
                                    "Review the log and retry if needed.",
                            messageType = JOptionPane.WARNING_MESSAGE,
                            intendedMode = intendedTimeSetMode,
                        )
                    }
                }
            } catch (exception: IllegalArgumentException) {
                SwingUtilities.invokeLater {
                    showTimeSetModePreservingDialog(
                        title = "Set Device Time",
                        message = exception.message ?: "Choose a valid date and time to apply.",
                        messageType = JOptionPane.INFORMATION_MESSAGE,
                        intendedMode = intendedTimeSetMode,
                    )
                    setStatus(exception.message ?: "Manual time set cancelled.")
                }
            }
        }
    }

    private fun showTimeSetModePreservingDialog(
        title: String,
        message: String,
        messageType: Int,
        intendedMode: TimeSetMode,
    ) {
        JOptionPane.showMessageDialog(
            this,
            message,
            title,
            messageType,
        )
        if (displayPreferences.timeSetMode != intendedMode) {
            displayPreferences = displayPreferences.copy(timeSetMode = intendedMode)
            applyTimeSetMode(intendedMode)
            persistDisplayPreferences()
        }
    }

    private fun performAlignedTimeSync(
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
        onProgress: ((completed: Int, label: String) -> Unit)? = null,
    ): TimeSyncOperationResult {
        onProgress?.invoke(0, "Measuring clock latency")
        val latencySamples = sampleClockReadLatency(transport, sampleCount = SYNC_LATENCY_SAMPLE_COUNT) { completed, _ ->
            onProgress?.invoke(completed, "Measuring clock latency")
        }
        var oneWayDelayMillis = DesktopInputSupport.medianMillis(latencySamples.map { it.roundTripMillis }) / 2
        var workingState = state
        var workingSnapshot = snapshot
        var bestAttempt: SyncAttempt? = null
        val attempts = mutableListOf<SyncAttempt>()
        var syncComplete = false

        repeat(SYNC_MAX_ATTEMPTS) { attemptIndex ->
            if (syncComplete) {
                return@repeat
            }
            val attemptBase = SYNC_LATENCY_SAMPLE_COUNT + (attemptIndex * SYNC_ATTEMPT_PROGRESS_UNITS)
            val syncTargetTime = DesktopInputSupport.nextSyncTargetTime(
                minimumLeadMillis = maxOf(1_500L, oneWayDelayMillis + 400L),
            )
            onProgress?.invoke(attemptBase, "Waiting to send sync target")
            val attempt = performSyncAttempt(
                transport = transport,
                state = workingState,
                snapshot = workingSnapshot,
                targetTime = syncTargetTime,
                dispatchTime = syncTargetTime,
                estimatedOneWayDelayMillis = oneWayDelayMillis.coerceIn(20L, 750L),
                onSubmitProgress = { completed, _ ->
                    onProgress?.invoke(
                        attemptBase + completed,
                        "Sync attempt ${attemptIndex + 1} of $SYNC_MAX_ATTEMPTS",
                    )
                },
                onVerificationProgress = { completed, _ ->
                    onProgress?.invoke(
                        attemptBase + SYNC_SUBMIT_PROGRESS_UNITS + completed,
                        "Verifying sync attempt ${attemptIndex + 1}",
                    )
                },
            )
            attempts += attempt
            workingState = attempt.state
            workingSnapshot = requireNotNull(attempt.state.snapshot)
            bestAttempt = chooseBetterSyncAttempt(bestAttempt, attempt)

            val phaseErrorMillis = attempt.phaseErrorMillis ?: run {
                syncComplete = true
                return@repeat
            }
            if (kotlin.math.abs(phaseErrorMillis) <= 500L) {
                syncComplete = true
                return@repeat
            }
            oneWayDelayMillis = (oneWayDelayMillis + phaseErrorMillis).coerceIn(20L, 900L)
        }

        val finalAttempt = requireNotNull(bestAttempt) { "No sync attempt was completed." }
        return TimeSyncOperationResult(
            latencySamples = latencySamples,
            attempts = attempts,
            finalAttempt = finalAttempt,
            succeeded = finalAttempt.phaseErrorMillis?.let { kotlin.math.abs(it) <= 500L } ?: true,
        )
    }

    private fun performAlignedManualTimeSet(
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
        selectedBaseTime: java.time.LocalDateTime,
        selectedAt: java.time.LocalDateTime,
    ): ManualTimeSetResult {
        val estimatedWriteDelayMillis = cachedManualWriteDelayMillis ?: 0L
        val appliedDeviceTime = DesktopInputSupport.adjustManualTimeTargetForWrite(selectedBaseTime, estimatedWriteDelayMillis)
        val attempt = performSyncAttempt(
            transport = transport,
            state = state,
            snapshot = snapshot,
            targetTime = appliedDeviceTime,
            dispatchTime = java.time.LocalDateTime.now(),
            estimatedOneWayDelayMillis = estimatedWriteDelayMillis,
        )
        val expectedOffset = Duration.between(selectedAt, selectedBaseTime)
        val deviationMillis = DesktopInputSupport.estimateClockPhaseErrorMillis(
            attempt.verificationSamples.map { sample ->
                DesktopInputSupport.ClockPhaseSample(
                    midpointAt = sample.midpointAt.plus(expectedOffset),
                    reportedTimeCompact = sample.reportedTimeCompact,
                )
            },
        )
        return ManualTimeSetResult(
            latencySamples = emptyList(),
            attempt = attempt,
            appliedDeviceTime = appliedDeviceTime,
            deviationMillis = deviationMillis,
            succeeded = deviationMillis?.let { kotlin.math.abs(it) <= 500L } ?: false,
        )
    }

    private fun disableProgrammedEvent() {
        val transport = currentTransport
        val state = currentState
        val snapshot = loadedSnapshot
        if (transport == null || state == null || snapshot == null) {
            JOptionPane.showMessageDialog(this, connectedDeviceRequiredMessage())
            return
        }

        setCloneSessionTemplateLocked(false)
        runInBackground("Disabling event...", eventChange = true) {
            val goCommands = listOf("GO 0")
            val currentTotalCommands = 1 + 3 + if (snapshot.capabilities.supportsScheduling) 1 else 0
            var commandsCompleted = 0
            val traceEntries = mutableListOf<SerialTraceEntry>()
            val goLines = mutableListOf<String>()
            setBusyProgress(commandsCompleted, currentTotalCommands, commandProgressLabel(commandsCompleted, currentTotalCommands))
            val goSentAtMs = System.currentTimeMillis()
            transport.sendCommands(goCommands)
            traceEntries += goCommands.map { command ->
                SerialTraceEntry(goSentAtMs, SerialTraceDirection.TX, command)
            }
            goLines += transport.readAvailableLines()
            val goReceivedAtMs = System.currentTimeMillis()
            traceEntries += goLines.map { line ->
                SerialTraceEntry(goReceivedAtMs, SerialTraceDirection.RX, line)
            }
            commandsCompleted += goCommands.size
            setBusyProgress(commandsCompleted, currentTotalCommands, commandProgressLabel(commandsCompleted, currentTotalCommands))

            var nextState = if (goLines.isNotEmpty()) {
                DeviceSessionWorkflow.ingestReportLines(state, goLines)
            } else {
                state
            }

            val currentSnapshot = nextState.snapshot ?: snapshot
            val finishMirrorCommands = listOf("CLK F =", "CLK F", "EVT")
            val finishMirrorLines = mutableListOf<String>()
            finishMirrorCommands.forEach { command ->
                val sentAtMs = System.currentTimeMillis()
                transport.sendCommands(listOf(command))
                traceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
                val responseLines = transport.readAvailableLines()
                val receivedAtMs = System.currentTimeMillis()
                finishMirrorLines += responseLines
                traceEntries += responseLines.map { line ->
                    SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                }
                commandsCompleted += 1
                setBusyProgress(commandsCompleted, currentTotalCommands, commandProgressLabel(commandsCompleted, currentTotalCommands))
            }
            if (finishMirrorLines.isNotEmpty()) {
                nextState = DeviceSessionWorkflow.ingestReportLines(nextState, finishMirrorLines)
            }

            val clockRefreshCommands = if (currentSnapshot.capabilities.supportsScheduling) listOf(currentDeviceClockReadCommand()) else emptyList()
            val clockRefreshLines = mutableListOf<String>()
            val clockRefreshAnchor = if (clockRefreshCommands.isNotEmpty()) {
                val clockSample = readClockSample(transport, command = clockRefreshCommands.first())
                clockRefreshLines += clockSample.responseLines
                traceEntries += SerialTraceEntry(clockSample.sentAtMs, SerialTraceDirection.TX, clockSample.command)
                traceEntries += clockSample.responseLines.map { line ->
                    SerialTraceEntry(clockSample.receivedAtMs, SerialTraceDirection.RX, line)
                }
                commandsCompleted += 1
                setBusyProgress(commandsCompleted, currentTotalCommands, commandProgressLabel(commandsCompleted, currentTotalCommands))
                if (clockRefreshLines.isNotEmpty()) {
                    nextState = DeviceSessionWorkflow.ingestReportLines(nextState, clockRefreshLines)
                }
                ClockDisplayAnchor(
                    currentTimeCompact = clockSample.reportedTimeCompact,
                    referenceTime = clockSample.midpointAt,
                    phaseErrorMillis = DesktopInputSupport.estimateCoarseClockErrorMillis(
                        DesktopInputSupport.ClockPhaseSample(
                            midpointAt = clockSample.midpointAt,
                            reportedTimeCompact = clockSample.reportedTimeCompact,
                        ),
                    ),
                )
            } else {
                null
            }

            currentState = nextState
            loadedSnapshot = nextState.snapshot
            nextState.snapshot?.let(::rememberCloneTemplateFrom)

            SwingUtilities.invokeLater {
                if (clockRefreshLines.isNotEmpty()) {
                    lastDeviceTimeCheckAtMs = System.currentTimeMillis()
                    clockRefreshAnchor?.let(::applyClockDisplayAnchor)
                    updateClockPhaseWarning(clockRefreshAnchor?.phaseErrorMillis)
                }
                applySnapshotToForm(
                    nextState.snapshot,
                    recalculateClockOffset = clockRefreshLines.isEmpty(),
                )
                appendDisableEventLog(
                    traceEntries = traceEntries,
                )
                setStatus("Event disabled.")
            }
        }
    }

    private fun updateDisplayedClockFields() {
        val snapshot = loadedSnapshot
        val sampledSystemNow = java.time.LocalDateTime.now()
        val displayNow = sampledSystemNow.withNano(0)
        if (snapshot == null) {
            systemTimeField.text = DesktopInputSupport.formatSystemTimestamp(displayNow)
            setInformationalFieldText(currentTimeField, "Not read")
            currentTimeRowLabel.foreground = defaultRowLabelForeground
            currentTimeField.toolTipText = null
            systemTimeField.toolTipText = null
            setInformationalFieldText(startsInField, "Not read")
            setInformationalFieldText(lastsField, "Not read")
            disableEventButton.isEnabled = false
            syncTimeButton.isEnabled = false
            return
        }
        val timedSettings = snapshot.settings
        val displayedDeviceTimeCompact = displayedDeviceTimeCompact(sampledSystemNow)

        systemTimeField.text = DesktopInputSupport.formatSystemTimestamp(displayNow)
        val clockWarningActive = hasClockPhaseWarning()
        val deviceTimeSet = displayedDeviceTimeCompact != null
        val automaticOrSemiAutomaticMode = displayPreferences.timeSetMode != TimeSetMode.MANUAL
        val clockWithinTarget =
            lastClockPhaseErrorMillis?.let { kotlin.math.abs(it) <= 500L } == true
        val currentTimeAlert = if (automaticOrSemiAutomaticMode) {
            !deviceTimeSet || !clockWithinTarget
        } else {
            !deviceTimeSet
        }
        val currentTimeSuccess = automaticOrSemiAutomaticMode && deviceTimeSet && clockWithinTarget
        val phaseErrorSummary = lastClockPhaseErrorMillis?.let {
            "Measured phase error: ${DesktopInputSupport.formatSignedDurationMillis(it)}"
        }
        setInformationalFieldText(
            currentTimeField,
            DesktopInputSupport.formatCompactTimestampOrNotSet(displayedDeviceTimeCompact),
            unreadPlaceholder = false,
            alert = currentTimeAlert,
            success = currentTimeSuccess,
        )
        currentTimeRowLabel.foreground = when {
            currentTimeAlert -> alertForeground
            currentTimeSuccess -> synchronizedForeground
            else -> defaultRowLabelForeground
        }
        currentTimeField.toolTipText = if (clockWarningActive) {
            phaseErrorSummary
        } else {
            null
        }
        systemTimeField.toolTipText = phaseErrorSummary
        setInformationalFieldText(startsInField, DesktopInputSupport.describeEventStatus(
            deviceReportedEventEnabled = snapshot.status.eventEnabled,
            eventStateSummary = snapshot.status.eventStateSummary,
            currentTimeCompact = displayedDeviceTimeCompact,
            startTimeCompact = timedSettings.startTimeCompact,
            finishTimeCompact = timedSettings.finishTimeCompact,
            startsInFallback = snapshot.status.eventStartsInSummary,
            daysToRun = timedSettings.daysToRun,
            sessionReport = snapshot.status.sessionReport,
            sessionHistory = snapshot.status.sessionHistory,
        ), unreadPlaceholder = false)
        daysRemainingLabel.text = JvmTimeSupport.formatDaysToRunRemainingSummary(
            totalDaysToRun = timedSettings.daysToRun,
            daysToRunRemaining = snapshot.status.daysRemaining,
            currentTimeCompact = displayedDeviceTimeCompact,
            startTimeCompact = timedSettings.startTimeCompact,
            finishTimeCompact = timedSettings.finishTimeCompact,
        )
        startsInField.toolTipText = null
        val lastsAlertActive = DesktopInputSupport.eventDurationDiffersFromDefault(
            startTimeCompact = timedSettings.startTimeCompact,
            finishTimeCompact = timedSettings.finishTimeCompact,
            defaultEventLengthMinutes = displayPreferences.defaultEventLengthMinutes,
        )
        lastsRowLabel.foreground = if (lastsAlertActive) alertForeground else defaultRowLabelForeground
        setInformationalFieldText(
            lastsField,
            DesktopInputSupport.describeEventDurationHoursMinutes(
                startTimeCompact = timedSettings.startTimeCompact,
                finishTimeCompact = timedSettings.finishTimeCompact,
                fallback = snapshot.status.eventDurationSummary,
            ),
            unreadPlaceholder = false,
            alert = lastsAlertActive,
        )
        syncTimeButton.isEnabled =
            displayPreferences.timeSetMode == TimeSetMode.SEMI_AUTOMATIC &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED &&
            loadedSnapshot?.capabilities?.supportsScheduling == true
        disableEventButton.isEnabled =
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED &&
            (
                loadedSnapshot?.status?.eventEnabled != false ||
                    DesktopInputSupport.isManualEventStateSummary(loadedSnapshot?.status?.eventStateSummary)
                )
    }

    private fun clearFormForUnread() {
        loadedSnapshot = null
        temperatureResetCommandsSupported = null
        updateProductSectionTitles(null)
        clearRelativeScheduleDisplayOverrides()
        deviceTimeOffset = null
        cachedManualWriteDelayMillis = null
        stationIdField.text = ""
        eventTypeCombo.selectedItem = null
        setInformationalFieldText(arduconEventTypeField, "Not read")
        syncFoxRoleOptions(EventType.NONE, null)
        foxRoleCombo.selectedItem = null
        patternTextField.text = ""
        idSpeedField.selectedItem = null
        devicePatternSpeedField.selectedItem = null
        timedPatternSpeedField.selectedItem = null
        setDateTimeEditorValue(startTimeSpinner, startTimeStatusLabel, null)
        setDateTimeEditorValue(finishTimeSpinner, finishTimeStatusLabel, null)
        refreshScheduleTimeEditorPresentation(null)
        daysField.value = 1
        scheduleSummaryArea.text = ""
        sessionStopArea.text = ""
        daysRemainingLabel.text = " "
        daysRemainingLabel.toolTipText = null
        setInformationalFieldText(currentFrequencyField, "Not read")
        setInformationalFieldText(currentBankField, "Not read")
        clearFrequencySpinner(frequency1Field)
        clearFrequencySpinner(frequency2Field)
        clearFrequencySpinner(frequency3Field)
        clearFrequencySpinner(frequencyBField)
        dtmfPasswordField.text = ""
        amToneField.selectedItem = formatAmToneSetting(0)
        pttResetField.selectedItem = formatPttResetSetting(0)
        batteryThresholdField.selectedItem = null
        batteryModeCombo.selectedItem = null
        updateUnsupportedCapabilityHints(
            stationIdEditingSupported = true,
            eventTypeEditingSupported = true,
            foxRoleEditingSupported = true,
            idCodeSpeedEditingSupported = true,
            dtmfPasswordEditingSupported = true,
            amToneEditingSupported = true,
            pttResetEditingSupported = true,
            temperatureCalibrationEditingSupported = true,
            patternEditingSupported = true,
            frequencyProfilesSupported = true,
            externalBatteryControlSupported = true,
        )
        updateTransmissionsField(isEnabled = true)
        setInformationalFieldText(rfFrequencyCalibrationField, "Not read")
        setInformationalFieldText(versionInfoField, "Not read")
        setInformationalFieldText(internalBatteryField, "Not read")
        setInformationalFieldText(externalBatteryField, "Not read")
        clearTemperatureRow(maximumEverTemperatureRowLabel, maximumEverTemperatureField)
        clearTemperatureRow(maximumTemperatureRowLabel, maximumTemperatureField)
        clearTemperatureRow(currentTemperatureRowLabel, currentTemperatureField)
        clearTemperatureRow(minimumTemperatureRowLabel, minimumTemperatureField)
        thermalShutdownThresholdRowLabel.foreground = defaultRowLabelForeground
        setInformationalFieldText(thermalShutdownThresholdField, "Not read")
        temperatureCalibrationRowLabel.foreground = defaultRowLabelForeground
        setInformationalFieldText(temperatureCalibrationField, "Not read")
        lastsRowLabel.foreground = defaultRowLabelForeground
        updateDisplayedClockFields()
        updateWritableControlAvailability(backgroundWorkInProgress)
        updateAdvancedMenuItems()
    }

    private fun canEditRunningSchedule(): Boolean {
        val snapshot = loadedSnapshot ?: return false
        return PastStartSchedule.supported(snapshot) &&
            PastStartSchedule.hasRemainingSchedule(snapshot.settings.copy(currentTimeCompact = displayedDeviceTimeCompact()))
    }

    private fun canEditDuration(): Boolean {
        return !backgroundWorkInProgress &&
            currentTransport != null &&
            currentState?.connectionState == ConnectionState.CONNECTED &&
            loadedSnapshot?.capabilities?.supportsScheduling == true &&
            loadedSnapshot?.settings?.let { settings ->
                DesktopInputSupport.areSchedulingFieldsEditable(settings.currentTimeCompact)
            } == true
    }

    private fun displayedDeviceTimeCompact(systemNow: java.time.LocalDateTime = java.time.LocalDateTime.now()): String? {
        val settings = loadedSnapshot?.settings
        return when {
            deviceTimeOffset != null -> DesktopInputSupport.formatTruncatedCompactTimestamp(
                systemNow.plus(requireNotNull(deviceTimeOffset)),
            )
            else -> DesktopInputSupport.normalizeCurrentTimeCompactForDisplay(settings?.currentTimeCompact)
        }
    }

    private fun scheduleClockDisplayTick() {
        clockDisplayTimer?.stop()
        val nowMs = System.currentTimeMillis()
        val millisPastSecond = nowMs % 1_000L
        val displayTickOffsetMs = 500L
        val delayMs = if (millisPastSecond < displayTickOffsetMs) {
            displayTickOffsetMs - millisPastSecond
        } else {
            (1_000L - millisPastSecond) + displayTickOffsetMs
        }
        clockDisplayTimer = Timer(delayMs.toInt()) {
            updateDisplayedClockFields()
            maybeRefreshDeviceTimeFromDevice()
            scheduleClockDisplayTick()
        }.apply {
            isRepeats = false
            start()
        }
    }

    private fun maybeRefreshDeviceTimeFromDevice() {
        if (backgroundWorkInProgress) {
            return
        }
        if (currentTransport == null || currentState?.connectionState != ConnectionState.CONNECTED) {
            return
        }
        if (loadedSnapshot?.capabilities?.supportsScheduling != true) {
            return
        }
        if ((System.currentTimeMillis() - lastDeviceTimeCheckAtMs) < PERIODIC_DEVICE_TIME_CHECK_INTERVAL_MS) {
            return
        }

        runInBackground(
            "Refreshing device time from connected device...",
            showErrorDialog = false,
            showBusyDialog = false,
        ) {
            val transport = requireNotNull(currentTransport)
            val state = requireNotNull(currentState)
            val clockSample = readClockSample(transport, command = currentDeviceClockReadCommand())
            val responseLines = clockSample.responseLines.toMutableList()
            lastDeviceTimeCheckAtMs = System.currentTimeMillis()
            val phaseErrorMillis = DesktopInputSupport.estimateCoarseClockErrorMillis(
                DesktopInputSupport.ClockPhaseSample(
                    midpointAt = clockSample.midpointAt,
                    reportedTimeCompact = clockSample.reportedTimeCompact,
                ),
            )
            val latestClockSample = clockSample

            SwingUtilities.invokeLater {
                if (responseLines.isNotEmpty()) {
                    consecutiveDeviceTimeCheckNoResponseCount = 0
                    currentState = DeviceSessionWorkflow.ingestReportLines(state, responseLines)
                    loadedSnapshot = currentState?.snapshot
                    if (phaseErrorMillis != null && kotlin.math.abs(phaseErrorMillis) <= 500L) {
                        applyClockDisplayAnchor(
                            ClockDisplayAnchor(
                                currentTimeCompact = latestClockSample.reportedTimeCompact,
                                referenceTime = latestClockSample.midpointAt,
                                phaseErrorMillis = phaseErrorMillis,
                            ),
                        )
                    }
                    updateClockPhaseWarning(phaseErrorMillis)
                    appendLog("Device Time Check", buildList {
                        add(DesktopLogEntry("TX ${clockSample.command}", DesktopLogCategory.SERIAL, clockSample.sentAtMs))
                        clockSample.responseLines.forEach { line ->
                            add(DesktopLogEntry("RX $line", DesktopLogCategory.SERIAL, clockSample.receivedAtMs))
                        }
                        add(
                            DesktopLogEntry(
                                phaseErrorMillis?.let {
                                    "Estimated phase error: ${DesktopInputSupport.formatSignedDurationMillis(it)}"
                                } ?: "Estimated phase error: unavailable",
                                if (phaseErrorMillis != null && kotlin.math.abs(phaseErrorMillis) > 500L) {
                                    DesktopLogCategory.DEVICE
                                } else {
                                    DesktopLogCategory.APP
                                },
                                System.currentTimeMillis(),
                            ),
                        )
                    })
                    updateDisplayedClockFields()
                    setStatus(
                        if (phaseErrorMillis != null && kotlin.math.abs(phaseErrorMillis) > 500L) {
                            "Device clock appears out of sync with system time."
                        } else {
                            "Device time checked."
                        },
                    )
                } else {
                    consecutiveDeviceTimeCheckNoResponseCount += 1
                    val noResponseCount = consecutiveDeviceTimeCheckNoResponseCount
                    appendLog(
                        "Device Time Check",
                        listOf(
                            DesktopLogEntry(
                                "No response from connected device during periodic time check (${noResponseCount} of 2).",
                                DesktopLogCategory.APP,
                            ),
                        ),
                    )
                    if (noResponseCount >= 2) {
                        markConnectedPortAsUnresponsive("No response to two consecutive periodic device time checks.")
                    } else {
                        setStatus("No response from device during periodic time check (1 of 2).")
                    }
                }
            }
        }
    }

    private fun currentDeviceClockReadCommand(): String {
        return if (loadedSnapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            "CLK T"
        } else {
            "CLK"
        }
    }

    private fun markConnectedPortAsUnresponsive(
        reason: String,
        probeSummary: String? = null,
    ) {
        val portPath = currentConnectedPortPath ?: return
        try {
            currentTransport?.disconnect()
        } catch (_: Exception) {
        }
        currentTransport = null
        currentConnectedPortPath = null
        val updatedState = markCurrentStateDisconnected(reason)
        loadedSnapshot = updatedState?.snapshot
        updateAdvancedDeviceDataRefreshTimer()
        val disconnectedProductLabel = productLabel(updatedState?.snapshot)
        val probeStatusSummary = probeSummary?.takeIf { it.isNotBlank() }
            ?: "$disconnectedProductLabel no longer detected"
        knownProbeResults[portPath] = knownProbeResults[portPath]?.copy(
            state = PortProbeState.NOT_DETECTED,
            summary = probeStatusSummary,
            lastProbedAtMs = System.currentTimeMillis(),
        ) ?: SignalSlingerPortProbe(
            portInfo = resolvePortInfoFor(portPath),
            state = PortProbeState.NOT_DETECTED,
            summary = probeStatusSummary,
            lastProbedAtMs = System.currentTimeMillis(),
        )
        showConnectionIndicator(
            ConnectionIndicatorState.DISCONNECTED,
            "$disconnectedProductLabel is not responding on ${portPath}",
        )
        setStatus("$disconnectedProductLabel stopped responding on ${portPath}.")
        consecutiveDeviceTimeCheckNoResponseCount = 0
        clockPhaseWarningActive = false
        lastClockPhaseErrorMillis = null
        refreshAvailablePorts(silent = true)
        updateDisplayedClockFields()
    }

    private fun markCurrentStateDisconnected(reason: String): DeviceSessionState? {
        val updatedState = currentState?.let { state ->
            state.copy(
                connectionState = ConnectionState.DISCONNECTED,
                snapshot = state.snapshot?.copy(
                    status = state.snapshot.status.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        lastCommunicationError = reason,
                    ),
                ),
                lastError = reason,
            )
        }
        currentState = updatedState
        loadedSnapshot = updatedState?.snapshot
        return updatedState
    }

    private fun isTransportCommunicationFailure(exception: Exception): Boolean {
        val message = exception.message.orEmpty().lowercase()
        return message.contains("failed to write complete payload") ||
            message.contains("failed to open serial port") ||
            message.contains("no response from signalslinger") ||
            (message.contains("serial port `") && message.contains("is not connected"))
    }

    private fun handleTransportCommunicationFailure(
        message: String,
        showDialog: Boolean,
    ) {
        appendLog(
            "Communication Error",
            listOf(
                DesktopLogEntry(
                    message,
                    DesktopLogCategory.APP,
                ),
            ),
        )
        if (currentConnectedPortPath != null && currentState?.connectionState == ConnectionState.CONNECTED) {
            markConnectedPortAsUnresponsive(message)
        } else {
            try {
                currentTransport?.disconnect()
            } catch (_: Exception) {
            }
            currentTransport = null
            updateAdvancedDeviceDataRefreshTimer()
            setStatus("Communication error: $message")
        }
        if (showDialog) {
            showAppMessageDialog(
                "$message\n\nThe connection has been marked disconnected. You can reconnect or click Find Device again.",
            )
        }
    }

    private fun updateClockPhaseWarning(phaseErrorMillis: Long?) {
        val portPath = currentConnectedPortPath.orEmpty()
        lastClockPhaseErrorMillis = phaseErrorMillis
        val shouldWarn = hasClockPhaseWarning(phaseErrorMillis)
        clockPhaseWarningActive = shouldWarn
        when {
            shouldWarn -> showConnectionIndicator(
                ConnectionIndicatorState.SEARCHING,
                connectionClockWarningText(loadedSnapshot, portPath),
            )
            currentState?.connectionState == ConnectionState.CONNECTED -> showConnectionIndicator(
                ConnectionIndicatorState.CONNECTED,
                connectionIndicatorText(loadedSnapshot, portPath),
            )
        }
        maybeTriggerAutomaticDeviceTimeSync()
    }

    private fun maybeTriggerAutomaticDeviceTimeSync() {
        if (!shouldScheduleAutomaticDeviceTimeSync()) {
            return
        }
        if (automaticDeviceTimeSyncTimer?.isRunning == true) {
            return
        }
        automaticDeviceTimeSyncTimer = Timer(100) {
            if (!shouldScheduleAutomaticDeviceTimeSync()) {
                automaticDeviceTimeSyncTimer?.stop()
                automaticDeviceTimeSyncTimer = null
                return@Timer
            }
            if (!backgroundWorkInProgress && !appMessageDialogVisible) {
                automaticDeviceTimeSyncTimer?.stop()
                automaticDeviceTimeSyncTimer = null
                syncDeviceTimeToSystem(automaticRequest = true)
            }
        }.apply {
            isRepeats = true
            start()
        }
    }

    private fun automaticDeviceTimeSyncNeeded(): Boolean {
        return loadedSnapshot?.settings?.currentTimeCompact == null || hasClockPhaseWarning()
    }

    private fun shouldScheduleAutomaticDeviceTimeSync(): Boolean =
        DesktopAutomaticWorkPolicy.shouldScheduleAutomaticTimeSync(
            automaticMode = displayPreferences.timeSetMode == TimeSetMode.AUTOMATIC,
            transportAvailable = currentTransport != null,
            connected = currentState?.connectionState == ConnectionState.CONNECTED,
            schedulingSupported = loadedSnapshot?.capabilities?.supportsScheduling == true,
            syncNeeded = automaticDeviceTimeSyncNeeded(),
            failureSuppressed = automaticDeviceTimeSyncFailureSuppressed,
        )

    private fun maybeShowCloneClockReminder(
        message: String,
        title: String,
        continueActionLabel: String,
        syncActionLabel: String,
    ): ClockWarningChoice {
        if (loadedSnapshot?.capabilities?.supportsScheduling != true || !clockPhaseWarningActive) {
            return ClockWarningChoice.CONTINUE
        }
        val phaseSummary = lastClockPhaseErrorMillis?.let {
            "Measured phase error: ${DesktopInputSupport.formatSignedDurationMillis(it)}"
        } ?: "Measured phase error: unavailable"
        val options = arrayOf("Cancel", syncActionLabel, continueActionLabel)
        // Keep automatic sync from starting while the clone clock choice is open.
        appMessageDialogDepth++
        val selection = try {
            JOptionPane.showOptionDialog(
                this,
                "$message\n\n$phaseSummary",
                title,
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[1],
            )
        } finally {
            appMessageDialogDepth--
        }
        return when (selection) {
            1 -> ClockWarningChoice.SYNC_THEN_CONTINUE
            2 -> ClockWarningChoice.CONTINUE
            else -> ClockWarningChoice.CANCEL
        }
    }

    private fun hasClockPhaseWarning(phaseErrorMillis: Long? = lastClockPhaseErrorMillis): Boolean {
        return phaseErrorMillis != null && kotlin.math.abs(phaseErrorMillis) > 500L
    }

    private fun createDateTimeSpinner(
        pattern: String = "yyyy-MM-dd HH:mm",
        calendarField: Int = Calendar.MINUTE,
    ): JSpinner {
        return JSpinner(SpinnerDateModel(Date(), null, null, calendarField)).apply {
            editor = JSpinner.DateEditor(this, pattern)
        }
    }

    private fun createFrequencySpinner(): JSpinner {
        return JSpinner()
    }

    private fun createFieldAwareDateTimeSpinner(
        pattern: String = "yyyy-MM-dd HH:mm",
        steppingProvider: (LocalDateTime, Int, Boolean) -> LocalDateTime?,
    ): JSpinner {
        lateinit var spinner: JSpinner
        spinner = JSpinner(
            FieldAwareSpinnerDateModel(
                initialValue = Date(),
                defaultCalendarField = Calendar.MINUTE,
                selectedCalendarFieldProvider = { selectedDateTimeEditorCalendarField(spinner) },
                steppingProvider = steppingProvider,
            ),
        ).apply {
            editor = JSpinner.DateEditor(this, pattern)
        }
        return spinner
    }

    private fun configureFrequencySpinner(spinner: JSpinner, frequencyHz: Long? = null) {
        when (displayPreferences.frequencyDisplayUnit) {
            FrequencyDisplayUnit.KHZ -> {
                val displayValue = (frequencyHz?.let {
                    DesktopInputSupport.frequencySpinnerValue(it, FrequencyDisplayUnit.KHZ)
                } ?: DesktopInputSupport.defaultFrequencySpinnerValue(FrequencyDisplayUnit.KHZ)).toInt()
                spinner.model = SpinnerNumberModel(displayValue, 3500, 3700, 1)
                spinner.editor = JSpinner.NumberEditor(spinner, "0' kHz'")
            }
            FrequencyDisplayUnit.MHZ -> {
                val displayValue = (frequencyHz?.let {
                    DesktopInputSupport.frequencySpinnerValue(it, FrequencyDisplayUnit.MHZ)
                } ?: DesktopInputSupport.defaultFrequencySpinnerValue(FrequencyDisplayUnit.MHZ)).toDouble()
                spinner.model = SpinnerNumberModel(displayValue, 3.500, 3.700, 0.001)
                spinner.editor = JSpinner.NumberEditor(spinner, "0.000' MHz'")
            }
        }
        spinnerEditorTextField(spinner).horizontalAlignment = JFormattedTextField.LEFT
        if (frequencyHz == null) {
            spinnerEditorTextField(spinner).text = ""
        }
    }

    private fun setFrequencySpinnerValue(spinner: JSpinner, frequencyHz: Long?) {
        configureFrequencySpinner(spinner, frequencyHz)
    }

    private fun clearFrequencySpinner(spinner: JSpinner) {
        configureFrequencySpinner(spinner, null)
    }

    private fun selectedDateTimeEditorCalendarField(
        spinner: JSpinner,
        defaultCalendarField: Int = Calendar.MINUTE,
    ): Int {
        val forcedField = spinner.getClientProperty(DATE_TIME_FORCED_STEP_FIELD_KEY) as? Int
        if (forcedField != null) {
            return forcedField
        }
        val textField = spinnerEditorTextField(spinner)
        val rememberedField = (spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int) ?: defaultCalendarField
        if (KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner === textField) {
            return selectedDateTimeEditorFieldFromText(textField, rememberedField)
        }
        return rememberedField
    }

    private fun stepDateTimeBySelectedField(
        current: LocalDateTime,
        selectedField: Int,
        forward: Boolean,
        minuteStep: Int,
    ): LocalDateTime {
        val truncated = DesktopInputSupport.truncateToMinute(current)
        if (selectedField == Calendar.MINUTE) {
            return DesktopInputSupport.stepDateTimeByMinuteInterval(truncated, minuteStep, forward)
        }

        val calendar = Calendar.getInstance().apply {
            time = Date.from(truncated.atZone(ZoneId.systemDefault()).toInstant())
            add(selectedField, if (forward) 1 else -1)
        }
        return calendar.time.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
            .let(DesktopInputSupport::truncateToMinute)
    }

    private fun validatedDeviceTimeForScheduling(fieldLabel: String): LocalDateTime? {
        val validatedCompact = try {
            DesktopInputSupport.validateCurrentTimeForWrite(displayedDeviceTimeCompact())
        } catch (exception: Exception) {
            JOptionPane.showMessageDialog(this, exception.message ?: "Set Device Time first before changing $fieldLabel.")
            return null
        }
        if (validatedCompact == null) {
            JOptionPane.showMessageDialog(this, "Set Device Time first before changing $fieldLabel.")
            return null
        }
        return DesktopInputSupport.parseCompactTimestamp(validatedCompact)
    }

    private fun stepStartTimeSelection(
        current: LocalDateTime,
        selectedField: Int,
        forward: Boolean,
    ): LocalDateTime? {
        clearPendingDateTimeCompact(startTimeSpinner)
        val deviceTime = validatedDeviceTimeForScheduling("Start Time") ?: return null
        if (PastStartSchedule.supported(loadedSnapshot)) {
            return stepDateTimeBySelectedField(current, selectedField, forward, minuteStep = 5)
        }
        val minimumStart = DesktopInputSupport.minimumStartTimeBoundary(
            DesktopInputSupport.formatCompactTimestamp(deviceTime),
            stepMinutes = 5,
        )
        if (!forward && !current.isAfter(minimumStart)) {
            snapDateTimeSpinnerToMinimum(
                spinner = startTimeSpinner,
                minimum = minimumStart,
                message = "Start Time can't be set earlier than Device Time.",
            )
            return minimumStart
        }

        val stepped = stepDateTimeBySelectedField(current, selectedField, forward, minuteStep = 5)
        if (stepped.isBefore(minimumStart)) {
            return minimumStart
        }
        return stepped
    }

    private fun stepFinishTimeSelection(
        current: LocalDateTime,
        selectedField: Int,
        forward: Boolean,
    ): LocalDateTime? {
        clearPendingDateTimeCompact(finishTimeSpinner)
        val deviceTime = validatedDeviceTimeForScheduling("Finish Time") ?: return null
        val selectedStartTime = selectedStartTimeForFinishConstraint()
        val minimumFinish = if (canEditRunningSchedule() && selectedStartTime != null) {
            selectedStartTime.plusMinutes(1)
        } else {
            listOfNotNull(deviceTime, selectedStartTime).maxOrNull() ?: deviceTime
        }

        if (!forward && !current.isAfter(minimumFinish)) {
            snapDateTimeSpinnerToMinimum(
                spinner = finishTimeSpinner,
                minimum = minimumFinish,
                message = if (canEditRunningSchedule()) {
                    "Choose a finish later than the start."
                } else {
                    finishTimeLowerBoundMessage(deviceTime, selectedStartTime)
                },
            )
            return minimumFinish
        }

        val stepped = stepDateTimeBySelectedField(current, selectedField, forward, minuteStep = 1)
        if (stepped.isBefore(minimumFinish)) {
            return minimumFinish
        }
        return stepped
    }

    private fun snapDateTimeSpinnerToMinimum(
        spinner: JSpinner,
        minimum: LocalDateTime,
        message: String,
    ) {
        spinner.putClientProperty(
            DATE_TIME_PENDING_COMPACT_KEY,
            DesktopInputSupport.formatCompactTimestamp(minimum),
        )
        spinner.putClientProperty(DATE_TIME_COMMIT_SUPPRESSED_KEY, true)
        SwingUtilities.invokeLater {
            setDateTimeSpinnerValue(spinner, minimum)
            SwingUtilities.invokeLater {
                try {
                    showAppMessageDialog(message)
                } finally {
                    spinner.putClientProperty(DATE_TIME_COMMIT_SUPPRESSED_KEY, false)
                }
            }
        }
    }

    private fun isDateTimeCommitSuppressed(spinner: JSpinner): Boolean {
        return spinner.getClientProperty(DATE_TIME_COMMIT_SUPPRESSED_KEY) as? Boolean ?: false
    }

    private fun takePendingDateTimeCompact(spinner: JSpinner): String? {
        val pending = pendingDateTimeCompact(spinner)
        clearPendingDateTimeCompact(spinner)
        return pending
    }

    private fun pendingDateTimeCompact(spinner: JSpinner): String? {
        return spinner.getClientProperty(DATE_TIME_PENDING_COMPACT_KEY) as? String
    }

    private fun clearPendingDateTimeCompact(spinner: JSpinner) {
        spinner.putClientProperty(DATE_TIME_PENDING_COMPACT_KEY, null)
    }

    private fun selectedDateTimeCompactForComparison(spinner: JSpinner, originalValue: String?): String? {
        return pendingDateTimeCompact(spinner) ?: selectedDateTimeCompact(spinner, originalValue)
    }

    private fun selectedStartTimeForFinishConstraint(): LocalDateTime? {
        val selectedCompact = runCatching {
            selectedDateTimeCompact(startTimeSpinner, currentConnectedTimedSettings().startTimeCompact)
        }.getOrNull() ?: return null

        val validatedCompact = runCatching {
            DesktopInputSupport.validateStartTimeForWrite(selectedCompact)
        }.getOrNull() ?: return null

        return DesktopInputSupport.parseCompactTimestamp(validatedCompact)
    }

    private fun finishTimeLowerBoundMessage(
        deviceTime: LocalDateTime,
        startTime: LocalDateTime?,
    ): String {
        return if (startTime != null && !startTime.isBefore(deviceTime)) {
            "Finish Time can't be set earlier than Start Time."
        } else {
            "Finish Time can't be set earlier than Device Time."
        }
    }

    private fun configureNullableDateTimeSpinner(spinner: JSpinner, statusLabel: JLabel) {
        spinner.putClientProperty(NULLABLE_TIMESTAMP_ACTIVE_KEY, false)
        spinner.putClientProperty(NULLABLE_TIMESTAMP_STATUS_LABEL_KEY, statusLabel)
        configureDateTimeSpinnerArrowFieldPreservation(spinner)
        configureDateTimeSpinnerKeyboardFieldPreservation(spinner)
        val textField = spinnerEditorTextField(spinner)
        spinner.addChangeListener {
            if (!updatingForm && isNullableDateTimeSpinnerActive(spinner)) {
                setNullableDateTimeSpinnerActive(spinner, false)
            }
        }
        textField.addFocusListener(
            object : FocusAdapter() {
                override fun focusGained(event: FocusEvent?) {
                    if (updatingForm) {
                        return
                    }
                    SwingUtilities.invokeLater {
                        if (updatingForm || !textField.hasFocus()) {
                            return@invokeLater
                        }
                        val explicitField = explicitlySelectedDateTimeEditorFieldFromText(textField)
                        if (explicitField != null) {
                            spinner.putClientProperty(DATE_TIME_ACTIVE_FIELD_KEY, explicitField)
                        } else {
                            positionDateTimeEditorCaret(spinner)
                        }
                    }
                }
            },
        )
        textField.addMouseListener(
            object : MouseAdapter() {
                override fun mousePressed(event: MouseEvent?) {
                    if (setSelectedDateTimeEditorFieldFromPoint(spinner, event?.point)) {
                        event?.consume()
                    }
                }

                override fun mouseReleased(event: MouseEvent?) {
                    val selectedField = dateTimeEditorFieldFromPoint(spinner, event?.point)
                    if (selectedField != null) {
                        event?.consume()
                        SwingUtilities.invokeLater {
                            if (!updatingForm && textField.hasFocus()) {
                                setSelectedDateTimeEditorField(spinner, selectedField)
                            }
                        }
                    } else {
                        scheduleRememberSelectedDateTimeEditorField(spinner)
                    }
                }
            },
        )
        textField.addKeyListener(
            object : java.awt.event.KeyAdapter() {
                override fun keyReleased(event: java.awt.event.KeyEvent?) {
                    scheduleRememberSelectedDateTimeEditorField(spinner)
                }
            },
        )
        textField.addCaretListener {
            if (!updatingForm) {
                scheduleRememberSelectedDateTimeEditorField(spinner)
            }
        }
        textField.document.addDocumentListener(
            object : javax.swing.event.DocumentListener {
                override fun insertUpdate(event: javax.swing.event.DocumentEvent?) = onEdited()
                override fun removeUpdate(event: javax.swing.event.DocumentEvent?) = onEdited()
                override fun changedUpdate(event: javax.swing.event.DocumentEvent?) = onEdited()

                private fun onEdited() {
                    if (updatingForm) {
                        return
                    }
                    if (isNullableDateTimeSpinnerActive(spinner) && textField.text != "Not Set") {
                        SwingUtilities.invokeLater {
                            if (!updatingForm && isNullableDateTimeSpinnerActive(spinner) && textField.text != "Not Set") {
                                setNullableDateTimeSpinnerActive(spinner, false)
                            }
                        }
                    }
                }
            },
        )
        positionDateTimeEditorCaret(spinner)
    }

    private fun configureDateTimeSpinnerArrowFieldPreservation(spinner: JSpinner) {
        installDateTimeSpinnerArrowFieldPreservation(spinner)
        spinner.addPropertyChangeListener("UI") {
            installDateTimeSpinnerArrowFieldPreservation(spinner)
        }
        spinner.addPropertyChangeListener("editor") {
            installDateTimeSpinnerArrowFieldPreservation(spinner)
        }
    }

    private fun installDateTimeSpinnerArrowFieldPreservation(spinner: JSpinner) {
        fun visit(component: Component) {
            if (component is AbstractButton) {
                if (component.getClientProperty(DATE_TIME_ARROW_FIELD_PRESERVER_KEY) != true) {
                    component.addMouseListener(
                        object : MouseAdapter() {
                            override fun mousePressed(event: MouseEvent?) {
                                if (updatingForm) {
                                    return
                                }
                                val selectedField =
                                    spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE
                                setSelectedDateTimeEditorField(spinner, selectedField)
                            }
                        },
                    )
                    component.putClientProperty(DATE_TIME_ARROW_FIELD_PRESERVER_KEY, true)
                }
                installDateTimeSpinnerArrowStepHandler(spinner, component)
            }
            if (component is Container) {
                component.components.forEach(::visit)
            }
        }

        spinner.components.forEach(::visit)
    }

    private fun installDateTimeSpinnerArrowStepHandler(spinner: JSpinner, button: AbstractButton) {
        if (button.getClientProperty(DATE_TIME_ARROW_STEP_HANDLER_INSTALLED_KEY) == true) {
            return
        }

        val incrementAction = spinner.actionMap.get("increment") as? java.awt.event.ActionListener
        val decrementAction = spinner.actionMap.get("decrement") as? java.awt.event.ActionListener
        val originalActionListener = button.actionListeners.firstOrNull { listener ->
            listener === incrementAction || listener === decrementAction
        } ?: return
        val forward = originalActionListener === incrementAction

        button.removeActionListener(originalActionListener)
        button.addActionListener {
            val selectedField = spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE
            stepDateTimeSpinner(spinner, forward, selectedField)
        }
        button.putClientProperty(DATE_TIME_ARROW_STEP_HANDLER_INSTALLED_KEY, true)
    }

    private fun configureDateTimeSpinnerKeyboardFieldPreservation(spinner: JSpinner) {
        installDateTimeSpinnerKeyboardFieldPreservation(spinner)
        spinner.addPropertyChangeListener("editor") {
            installDateTimeSpinnerKeyboardFieldPreservation(spinner)
        }
    }

    private fun installDateTimeSpinnerKeyboardFieldPreservation(spinner: JSpinner) {
        val textField = spinnerEditorTextField(spinner)
        if (textField.getClientProperty(DATE_TIME_KEYBOARD_STEP_HANDLER_INSTALLED_KEY) == true) {
            return
        }

        fun registerStep(keyStroke: String, actionKey: String, forward: Boolean) {
            textField.inputMap.put(KeyStroke.getKeyStroke(keyStroke), actionKey)
            spinner.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(keyStroke), actionKey)
            textField.actionMap.put(
                actionKey,
                object : AbstractAction() {
                    override fun actionPerformed(event: java.awt.event.ActionEvent?) {
                        stepDateTimeSpinnerFromKeyboard(spinner, forward)
                    }
                },
            )
        }

        fun registerMove(keyStroke: String, actionKey: String, forward: Boolean) {
            textField.inputMap.put(KeyStroke.getKeyStroke(keyStroke), actionKey)
            spinner.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(keyStroke), actionKey)
            textField.actionMap.put(
                actionKey,
                object : AbstractAction() {
                    override fun actionPerformed(event: java.awt.event.ActionEvent?) {
                        moveDateTimeSpinnerSelectionFromKeyboard(spinner, forward)
                    }
                },
            )
        }

        registerStep("UP", DATE_TIME_INCREMENT_ACTION_KEY, true)
        registerStep("KP_UP", DATE_TIME_INCREMENT_ACTION_KEY, true)
        registerStep("DOWN", DATE_TIME_DECREMENT_ACTION_KEY, false)
        registerStep("KP_DOWN", DATE_TIME_DECREMENT_ACTION_KEY, false)
        registerMove("LEFT", DATE_TIME_PREVIOUS_FIELD_ACTION_KEY, false)
        registerMove("KP_LEFT", DATE_TIME_PREVIOUS_FIELD_ACTION_KEY, false)
        registerMove("RIGHT", DATE_TIME_NEXT_FIELD_ACTION_KEY, true)
        registerMove("KP_RIGHT", DATE_TIME_NEXT_FIELD_ACTION_KEY, true)
        textField.putClientProperty(DATE_TIME_KEYBOARD_STEP_HANDLER_INSTALLED_KEY, true)
    }

    private fun stepDateTimeSpinnerFromKeyboard(spinner: JSpinner, forward: Boolean) {
        stepDateTimeSpinner(spinner, forward)
    }

    private fun stepDateTimeSpinner(
        spinner: JSpinner,
        forward: Boolean,
        selectedFieldOverride: Int? = null,
    ) {
        if (updatingForm || isDateTimeCommitSuppressed(spinner) || shouldSuppressScheduleCommit(spinner)) {
            return
        }

        val textField = spinnerEditorTextField(spinner)
        val currentField = selectedFieldOverride ?: (spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE)
        val selectedField = selectedFieldOverride ?: selectedDateTimeEditorFieldFromText(textField, currentField)
        setSelectedDateTimeEditorField(spinner, selectedField)
        val steppedValue = withForcedDateTimeStepField(spinner, selectedField) {
            try {
                spinner.commitEdit()
            } catch (_: Exception) {
                // Let the formatter keep its existing validation behavior.
            }

            (spinner.model as? SpinnerDateModel)?.calendarField = selectedField
            if (forward) {
                spinner.nextValue
            } else {
                spinner.previousValue
            }
        } ?: return
        spinner.value = steppedValue
        SwingUtilities.invokeLater {
            if (!updatingForm && textField.hasFocus()) {
                setSelectedDateTimeEditorField(spinner, selectedField)
            }
        }
    }

    private fun <T> withForcedDateTimeStepField(spinner: JSpinner, calendarField: Int, block: () -> T): T {
        spinner.putClientProperty(DATE_TIME_FORCED_STEP_FIELD_KEY, calendarField)
        return try {
            block()
        } finally {
            spinner.putClientProperty(DATE_TIME_FORCED_STEP_FIELD_KEY, null)
        }
    }

    private fun moveDateTimeSpinnerSelectionFromKeyboard(spinner: JSpinner, forward: Boolean) {
        if (updatingForm) {
            return
        }
        val textField = spinnerEditorTextField(spinner)
        val currentField = spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE
        val selectedField = selectedDateTimeEditorFieldFromText(textField, currentField)
        val targetField = adjacentDateTimeEditorField(spinner, selectedField, forward) ?: return
        setSelectedDateTimeEditorField(spinner, targetField)
    }

    private fun setDateTimeEditorValue(spinner: JSpinner, statusLabel: JLabel, compactTimestamp: String?) {
        if (compactTimestamp == null) {
            spinner.value = suggestedDateTimeEditorValue()
            setNullableDateTimeSpinnerActive(spinner, true)
            statusLabel.text = "Not Set"
            positionDateTimeEditorCaret(spinner)
            return
        }

        val localDateTime = DesktopInputSupport.parseCompactTimestamp(compactTimestamp)
        spinner.putClientProperty(NULLABLE_TIMESTAMP_ACTIVE_KEY, false)
        statusLabel.text = " "
        spinner.value = Date.from(
            DesktopInputSupport.truncateToMinute(localDateTime).atZone(ZoneId.systemDefault()).toInstant(),
        )
        updateDateTimeEditorPresentation(spinner, showNotSet = false)
        positionDateTimeEditorCaret(spinner)
    }

    private fun selectedDateTimeCompact(spinner: JSpinner, originalValue: String?): String? {
        if (isNullableDateTimeSpinnerActive(spinner)) {
            return originalValue
        }

        spinner.commitEdit()
        val selectedDate = spinner.value as? Date
            ?: error("Date/time selection is not available.")
        val localDateTime = DesktopInputSupport.truncateToMinute(
            selectedDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime(),
        )
        return DesktopInputSupport.formatCompactTimestamp(localDateTime)
    }

    private fun selectedSpinnerDateTime(spinner: JSpinner): java.time.LocalDateTime {
        spinner.commitEdit()
        val selectedDate = spinner.value as? Date
            ?: error("Date/time selection is not available.")
        return DesktopInputSupport.truncateToSecond(
            selectedDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime(),
        )
    }

    private fun setDateTimeSpinnerValue(spinner: JSpinner, localDateTime: java.time.LocalDateTime) {
        spinner.value = Date.from(
            DesktopInputSupport.truncateToSecond(localDateTime).atZone(ZoneId.systemDefault()).toInstant(),
        )
        updateDateTimeEditorPresentation(spinner, showNotSet = false)
    }

    private fun updateDateTimeEditorPresentation(spinner: JSpinner, showNotSet: Boolean) {
        val textField = spinnerEditorTextField(spinner)
        textField.isEditable = true
        if (showNotSet) {
            textField.text = "Not Set"
        } else {
            textField.value = spinner.value
        }
        positionDateTimeEditorCaret(spinner)
    }

    private fun positionDateTimeEditorCaret(spinner: JSpinner) {
        SwingUtilities.invokeLater {
            val textField = spinnerEditorTextField(spinner)
            val selectedField = spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE
            val fieldRange = dateTimeEditorSelectionRangeForField(textField.text, selectedField)
            val clampedStart = fieldRange.first.coerceIn(0, textField.text.length)
            val clampedEnd = fieldRange.second.coerceIn(clampedStart, textField.text.length)
            spinner.putClientProperty(DATE_TIME_ACTIVE_FIELD_KEY, selectedField)
            textField.select(clampedStart, clampedEnd)
        }
    }

    private fun rememberSelectedDateTimeEditorField(spinner: JSpinner) {
        val currentField = spinner.getClientProperty(DATE_TIME_ACTIVE_FIELD_KEY) as? Int ?: Calendar.MINUTE
        spinner.putClientProperty(
            DATE_TIME_ACTIVE_FIELD_KEY,
            selectedDateTimeEditorFieldFromText(spinnerEditorTextField(spinner), currentField),
        )
    }

    private fun scheduleRememberSelectedDateTimeEditorField(spinner: JSpinner) {
        SwingUtilities.invokeLater {
            if (!updatingForm) {
                rememberSelectedDateTimeEditorField(spinner)
            }
        }
    }

    private fun dateTimeEditorFieldFromPoint(spinner: JSpinner, point: Point?): Int? {
        if (point == null) {
            return null
        }
        val textField = spinnerEditorTextField(spinner)
        val offset = textField.viewToModel2D(point)
        return DesktopDateTimeEditorSupport.fieldFromOffset(offset, null)
    }

    private fun setSelectedDateTimeEditorFieldFromPoint(spinner: JSpinner, point: Point?): Boolean {
        if (updatingForm) {
            return false
        }
        val selectedField = dateTimeEditorFieldFromPoint(spinner, point) ?: return false
        setSelectedDateTimeEditorField(spinner, selectedField)
        return true
    }

    private fun setSelectedDateTimeEditorField(spinner: JSpinner, calendarField: Int) {
        val textField = spinnerEditorTextField(spinner)
        spinner.putClientProperty(DATE_TIME_ACTIVE_FIELD_KEY, calendarField)
        val fieldRange = DesktopDateTimeEditorSupport.selectionRangeForField(textField.text, calendarField)
        val clampedStart = fieldRange.first.coerceIn(0, textField.text.length)
        val clampedEnd = fieldRange.second.coerceIn(clampedStart, textField.text.length)
        textField.select(clampedStart, clampedEnd)
    }

    private fun adjacentDateTimeEditorField(spinner: JSpinner, currentField: Int, forward: Boolean): Int? {
        return DesktopDateTimeEditorSupport.adjacentField(
            text = spinnerEditorTextField(spinner).text,
            currentField = currentField,
            forward = forward,
        )
    }

    private fun dateTimeEditorSelectionRangeForField(text: String, calendarField: Int): Pair<Int, Int> {
        return DesktopDateTimeEditorSupport.selectionRangeForField(text, calendarField)
    }

    private fun selectedDateTimeEditorFieldFromText(
        textField: JFormattedTextField,
        fallbackField: Int = Calendar.MINUTE,
    ): Int {
        return DesktopDateTimeEditorSupport.fieldFromSelection(
            text = textField.text,
            selectionStart = textField.selectionStart,
            selectionEnd = textField.selectionEnd,
            caretPosition = textField.caretPosition,
            fallbackField = fallbackField,
        )
    }

    private fun dateTimeEditorFieldFromOffset(offset: Int, fallbackField: Int? = Calendar.MINUTE): Int {
        return DesktopDateTimeEditorSupport.fieldFromOffset(offset, fallbackField)
    }

    private fun explicitlySelectedDateTimeEditorFieldFromText(textField: JFormattedTextField): Int? {
        return DesktopDateTimeEditorSupport.explicitFieldFromSelection(
            text = textField.text,
            selectionStart = textField.selectionStart,
            selectionEnd = textField.selectionEnd,
        )
    }

    private fun spinnerEditorTextField(spinner: JSpinner): JFormattedTextField {
        val editor = spinner.editor as? JSpinner.DefaultEditor
            ?: error("Spinner editor is unavailable.")
        return editor.textField
    }

    private fun applyDateTimeEditorCapability(spinner: JSpinner, supported: Boolean) {
        val textField = spinnerEditorTextField(spinner)
        spinner.isEnabled = supported
        textField.isEditable = supported
    }

    private fun updateDeviceClockOffset(
        currentTimeCompact: String?,
        referenceTime: java.time.LocalDateTime = java.time.LocalDateTime.now(),
    ) {
        val deviceTime = currentTimeCompact?.let(DesktopInputSupport::parseCompactTimestamp)
        deviceTimeOffset = deviceTime?.let { java.time.Duration.between(referenceTime, it) }
    }

    private fun applyClockDisplayAnchor(anchor: ClockDisplayAnchor) {
        deviceTimeOffset = anchor.phaseErrorMillis?.let { Duration.ofMillis(-it) }
        if (deviceTimeOffset == null) {
            updateDeviceClockOffset(
                currentTimeCompact = anchor.currentTimeCompact,
                referenceTime = anchor.referenceTime ?: java.time.LocalDateTime.now(),
            )
        }
        lastDeviceTimeCheckAtMs = System.currentTimeMillis()
    }

    private fun sampleClockReadLatency(
        transport: DesktopSerialTransport,
        sampleCount: Int,
        onProgress: ((completed: Int, total: Int) -> Unit)? = null,
    ): List<ClockReadSample> {
        onProgress?.invoke(0, sampleCount)
        return buildList {
            repeat(sampleCount) { index ->
                add(readClockSample(transport))
                onProgress?.invoke(index + 1, sampleCount)
                if (index < sampleCount - 1) {
                    Thread.sleep(80L)
                }
            }
        }
    }

    private fun estimateManualWriteDelayMillis(samples: List<ClockReadSample>): Long? {
        if (samples.isEmpty()) {
            return null
        }
        return (DesktopInputSupport.medianMillis(samples.map { it.roundTripMillis }) / 2).coerceAtLeast(0L)
    }

    private fun performSyncAttempt(
        transport: DesktopSerialTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
        targetTime: java.time.LocalDateTime,
        dispatchTime: java.time.LocalDateTime,
        estimatedOneWayDelayMillis: Long,
        onSubmitProgress: ((completed: Int, total: Int) -> Unit)? = null,
        onVerificationProgress: ((completed: Int, total: Int) -> Unit)? = null,
    ): SyncAttempt {
        waitForSyncTargetDispatch(dispatchTime, estimatedOneWayDelayMillis)
        val editable = EditableDeviceSettings.fromDeviceSettings(snapshot.settings).copy(
            currentTimeCompact = SettingsField(
                "currentTimeCompact",
                "Current Time",
                snapshot.settings.currentTimeCompact,
                DesktopInputSupport.formatCompactTimestamp(targetTime),
            ),
        )
        val submitResult = DeviceSessionController.submitEdits(
            state,
            editable,
            transport,
            progress = onSubmitProgress,
        )
        var nextState = submitResult.state
        val verificationSamples = observeClockPhaseSamples(
            transport,
            maxSamples = SYNC_VERIFICATION_SAMPLE_MAX,
            onProgress = onVerificationProgress,
        )
        verificationSamples.forEach { sample ->
            nextState = DeviceSessionWorkflow.ingestReportLines(nextState, sample.responseLines)
        }
        val phaseErrorMillis = DesktopInputSupport.estimateClockPhaseErrorMillis(
            verificationSamples.map { sample ->
                DesktopInputSupport.ClockPhaseSample(
                    midpointAt = sample.midpointAt,
                    reportedTimeCompact = sample.reportedTimeCompact,
                )
            },
        )

        return SyncAttempt(
            targetTime = targetTime,
            dispatchTime = dispatchTime,
            estimatedOneWayDelayMillis = estimatedOneWayDelayMillis,
            submitResult = submitResult,
            verificationSamples = verificationSamples,
            phaseErrorMillis = phaseErrorMillis,
            state = nextState,
        )
    }

    private fun observeClockPhaseSamples(
        transport: DesktopSerialTransport,
        maxSamples: Int = 8,
        onProgress: ((completed: Int, total: Int) -> Unit)? = null,
    ): List<ClockReadSample> {
        val samples = mutableListOf<ClockReadSample>()
        onProgress?.invoke(0, maxSamples)
        repeat(maxSamples) { index ->
            val sample = readClockSample(transport)
            samples += sample
            onProgress?.invoke(samples.size, maxSamples)
            val previousReported = samples.getOrNull(samples.lastIndex - 1)?.reportedTimeCompact
            if (sample.reportedTimeObserved && sample.reportedTimeCompact == null) {
                return samples
            }
            if (previousReported != null && sample.reportedTimeCompact != null && previousReported != sample.reportedTimeCompact) {
                return samples
            }
            if (index < maxSamples - 1) {
                Thread.sleep(90L)
            }
        }
        return samples
    }

    private fun readClockSample(
        transport: DesktopSerialTransport,
        command: String = "CLK T",
    ): ClockReadSample {
        val sentAt = java.time.LocalDateTime.now()
        transport.sendCommands(listOf(command))
        val responseLines = transport.readAvailableLines()
        val receivedAt = java.time.LocalDateTime.now()
        val reportedTimeCompact = responseLines
            .mapNotNull { line -> SignalSlingerProtocolCodec.parseReportLine(line)?.settingsPatch?.currentTimeCompact }
            .firstOrNull()
        return ClockReadSample(
            sentAt = sentAt,
            receivedAt = receivedAt,
            responseLines = responseLines,
            reportedTimeCompact = reportedTimeCompact,
            reportedTimeObserved = responseLines.any(::isClockTimeResponseLine),
            command = command,
        )
    }

    private fun isClockTimeResponseLine(line: String): Boolean {
        val trimmed = line.trim()
        return trimmed.startsWith("* Time:", ignoreCase = true) ||
            trimmed.startsWith("Epoch:", ignoreCase = true)
    }

    private fun estimatedSyncProgressUnits(): Int {
        return SYNC_LATENCY_SAMPLE_COUNT + (SYNC_MAX_ATTEMPTS * SYNC_ATTEMPT_PROGRESS_UNITS)
    }

    private fun chooseBetterSyncAttempt(
        currentBest: SyncAttempt?,
        candidate: SyncAttempt,
    ): SyncAttempt {
        if (currentBest == null) {
            return candidate
        }

        val currentScore = kotlin.math.abs(currentBest.phaseErrorMillis ?: Long.MAX_VALUE / 4)
        val candidateScore = kotlin.math.abs(candidate.phaseErrorMillis ?: Long.MAX_VALUE / 4)
        return if (candidateScore <= currentScore) candidate else currentBest
    }

    private fun waitForSyncTargetDispatch(
        targetTime: java.time.LocalDateTime,
        estimatedOneWayDelayMillis: Long,
    ) {
        val dispatchMoment = targetTime.minus(java.time.Duration.ofMillis(estimatedOneWayDelayMillis))
        while (true) {
            val remaining = Duration.between(java.time.LocalDateTime.now(), dispatchMoment).toMillis()
            if (remaining <= 0) {
                return
            }
            Thread.sleep(minOf(remaining, 5L))
        }
    }

    private fun suggestedDateTimeEditorValue(): Date {
        val referenceCompact = loadedSnapshot?.settings?.currentTimeCompact ?: DesktopInputSupport.currentSystemTimeCompact()
        val referenceDateTime = DesktopInputSupport.parseCompactTimestamp(referenceCompact)
        return Date.from(referenceDateTime.atZone(ZoneId.systemDefault()).toInstant())
    }

    private fun setNullableDateTimeSpinnerActive(spinner: JSpinner, active: Boolean) {
        spinner.putClientProperty(NULLABLE_TIMESTAMP_ACTIVE_KEY, active)
        val statusLabel = spinner.getClientProperty(NULLABLE_TIMESTAMP_STATUS_LABEL_KEY) as? JLabel
        if (statusLabel != null) {
            statusLabel.text = if (active) "Not Set" else " "
        }
        updateDateTimeEditorPresentation(spinner, showNotSet = active)
    }

    private fun isNullableDateTimeSpinnerActive(spinner: JSpinner): Boolean {
        return spinner.getClientProperty(NULLABLE_TIMESTAMP_ACTIVE_KEY) as? Boolean ?: false
    }

    private fun configureLogAutoScroll() {
        logScroll.verticalScrollBar.model.addChangeListener {
            if (suppressLogAutoScrollTracking) {
                return@addChangeListener
            }
            if (!logVisible) {
                return@addChangeListener
            }
            logAutoScroll = isAtBottom(logScroll.verticalScrollBar.model)
        }
    }

    private fun isAtBottom(model: BoundedRangeModel): Boolean {
        return model.value + model.extent >= model.maximum - 12
    }

    private fun scrollLogToBottom() {
        suppressLogAutoScrollTracking = true
        try {
            val verticalScrollBar = logScroll.verticalScrollBar
            verticalScrollBar.value = verticalScrollBar.maximum
            logPane.caretPosition = logPane.document.length
            logAutoScroll = true
        } finally {
            suppressLogAutoScrollTracking = false
        }
    }

    private fun styleForRenderedLogLine(line: String): SimpleAttributeSet {
        return when {
            line.isBlank() -> neutralLogStyle
            line.contains("==") -> headerLogStyle
            line.contains("[${DesktopLogCategory.SERIAL.label}]") -> serialLogStyle
            line.contains("[${DesktopLogCategory.DEVICE.label}]") -> deviceLogStyle
            line.contains("[${DesktopLogCategory.USER.label}]") -> userLogStyle
            line.contains("[${DesktopLogCategory.APP.label}]") -> appLogStyle
            else -> neutralLogStyle
        }
    }

    private data class PendingImmediateEdit(
        val description: String,
        val source: Any,
        val onCommit: () -> Unit,
    )

    private data class BusyProgressState(
        val completed: Int,
        val total: Int,
        val label: String?,
    )

    private data class WorkshopSetupVerification(
        val appInfo: SignalSlingerAppInfo,
        val bootloaderVersion: String,
        val bootloaderProtocolVersion: Int?,
    )

    private data class LoadedConnection(
        val portPath: String,
        val transport: DesktopSerialTransport,
        val result: DeviceLoadResult,
        val previousTransport: DesktopSerialTransport?,
        val previousState: DeviceSessionState?,
        val loadLogTitle: String,
        val loadLogLeadEntries: List<DesktopLogEntry>,
        val clockAnchor: ClockDisplayAnchor?,
        val temperatureResetCommandsSupported: Boolean?,
        val clockSyncDeclined: Boolean = false,
    )

    private data class TemperatureResetCapabilityLoadResult(
        val result: DeviceLoadResult,
        val supported: Boolean,
    )

    private data class PreferredProbeAttempt(
        val probeResult: SignalSlingerPortProbe?,
        val loadResult: LoadedConnection?,
        val attemptCount: Int,
        val probedPath: String?,
    )

    private data class ClockDisplayAnchor(
        val currentTimeCompact: String?,
        val referenceTime: java.time.LocalDateTime?,
        val phaseErrorMillis: Long?,
    )

    private data class ClockReadSample(
        val sentAt: java.time.LocalDateTime,
        val receivedAt: java.time.LocalDateTime,
        val responseLines: List<String>,
        val reportedTimeCompact: String?,
        val reportedTimeObserved: Boolean,
        val command: String,
    ) {
        val sentAtMs: Long
            get() = sentAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val receivedAtMs: Long
            get() = receivedAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val roundTripMillis: Long
            get() = Duration.between(sentAt, receivedAt).toMillis()

        val midpointAt: java.time.LocalDateTime
            get() = sentAt.plus(Duration.ofMillis(roundTripMillis / 2))
    }

    private data class SyncAttempt(
        val targetTime: java.time.LocalDateTime,
        val dispatchTime: java.time.LocalDateTime,
        val estimatedOneWayDelayMillis: Long,
        val submitResult: DeviceSubmitResult,
        val verificationSamples: List<ClockReadSample>,
        val phaseErrorMillis: Long?,
        val state: DeviceSessionState,
    )

    private data class TimeSyncOperationResult(
        val latencySamples: List<ClockReadSample>,
        val attempts: List<SyncAttempt>,
        val finalAttempt: SyncAttempt,
        val succeeded: Boolean,
    )

    private data class ManualTimeSetResult(
        val latencySamples: List<ClockReadSample>,
        val attempt: SyncAttempt,
        val appliedDeviceTime: java.time.LocalDateTime,
        val deviationMillis: Long?,
        val succeeded: Boolean,
    )

    private enum class ConnectionIndicatorState(
        val label: String,
        val foreground: Color,
        val background: Color,
    ) {
        CONNECTED("GREEN", Color(0x0F, 0x51, 0x2A), Color(0xD1, 0xFA, 0xE5)),
        WARNING("RED", Color(0x7F, 0x1D, 0x1D), Color(0xFE, 0xF2, 0xF2)),
        SEARCHING("YELLOW", Color(0x85, 0x4D, 0x0E), Color(0xFE, 0xF3, 0xC7)),
        DISCONNECTED("RED", Color(0x7F, 0x1D, 0x1D), Color(0xFE, 0xF2, 0xF2)),
    }

    private companion object {
        const val BUSY_DIALOG_DELAY_MS = 200
        const val SYNC_LATENCY_SAMPLE_COUNT = 3
        const val SYNC_MAX_ATTEMPTS = 2
        const val SYNC_SUBMIT_PROGRESS_UNITS = 3
        const val SYNC_VERIFICATION_SAMPLE_MAX = 8
        const val SYNC_ATTEMPT_PROGRESS_UNITS = SYNC_SUBMIT_PROGRESS_UNITS + SYNC_VERIFICATION_SAMPLE_MAX
        const val SPINNER_COMMIT_HANDLER_INSTALLED_KEY = "serialslinger.spinnerCommitHandlerInstalled"
        const val SPINNER_EDITOR_COMMIT_ACTION_KEY = "serialslinger.spinnerEditorCommitAction"
        const val DATE_TIME_ARROW_FIELD_PRESERVER_KEY = "serialslinger.dateTimeArrowFieldPreserverInstalled"
        const val DATE_TIME_ARROW_STEP_HANDLER_INSTALLED_KEY = "serialslinger.dateTimeArrowStepHandlerInstalled"
        const val DATE_TIME_KEYBOARD_STEP_HANDLER_INSTALLED_KEY = "serialslinger.dateTimeKeyboardStepInstalled"
        const val DATE_TIME_INCREMENT_ACTION_KEY = "serialslinger.dateTimeIncrementAction"
        const val DATE_TIME_DECREMENT_ACTION_KEY = "serialslinger.dateTimeDecrementAction"
        const val DATE_TIME_NEXT_FIELD_ACTION_KEY = "serialslinger.dateTimeNextFieldAction"
        const val DATE_TIME_PREVIOUS_FIELD_ACTION_KEY = "serialslinger.dateTimePreviousFieldAction"
        const val DATE_TIME_FORCED_STEP_FIELD_KEY = "serialslinger.dateTimeForcedStepField"
        const val DATE_TIME_ACTIVE_FIELD_KEY = "serialslinger.dateTimeActiveField"
        const val DATE_TIME_PENDING_COMPACT_KEY = "serialslinger.dateTimePendingCompact"
        const val DATE_TIME_COMMIT_SUPPRESSED_KEY = "serialslinger.dateTimeCommitSuppressed"
        const val NULLABLE_TIMESTAMP_ACTIVE_KEY = "serialslinger.nullableTimestampActive"
        const val NULLABLE_TIMESTAMP_STATUS_LABEL_KEY = "serialslinger.nullableTimestampStatusLabel"
        const val SETTING_LONG_PRESS_HANDLER_INSTALLED_KEY = "serialslinger.settingLongPressHandlerInstalled"
        const val SETTING_LONG_PRESS_TRIGGERED_KEY = "serialslinger.settingLongPressTriggered"
        const val USER_ACTION_LABEL_KEY = "serialslinger.userActionLabel"
        const val AUTO_DETECT_BUTTON_LONG_PRESS_MS = 900
        const val SETTING_TOGGLE_LONG_PRESS_MS = 900
        const val SETTING_TOGGLE_FEEDBACK_MS = 220
        const val SETTING_TOGGLE_ANIMATION_MS = 260
        const val SCHEDULE_MODE_TOGGLE_SUPPRESSION_MS = 750L
        const val CONNECTED_DEVICE_IDENTITY_PROBE_INTERVAL_MS = 6_000L
        const val PERIODIC_DEVICE_TIME_CHECK_INTERVAL_MS = 1_800_000L
        const val STARTUP_REPORT_DRAIN_MAX_WAIT_MS = 2_000L
        const val STARTUP_REPORT_DRAIN_READ_WINDOW_MS = 220L
        const val STARTUP_REPORT_DRAIN_QUIET_PAUSE_MS = 80L
        const val STARTUP_REPORT_DRAIN_QUIET_READ_COUNT = 3
    }
}
