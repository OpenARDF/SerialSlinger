@file:Suppress("PackageName")
package com.SerialSlinger.openardf

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.SoundEffectConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.Gravity
import android.view.Window
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckedTextView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.PopupWindow
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Toast
import android.widget.TextView
import android.util.TypedValue
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.openardf.serialslinger.model.ArduconFoxRole
import com.openardf.serialslinger.model.DeviceCapabilities
import com.openardf.serialslinger.model.ChampionshipSettingsSupport
import com.openardf.serialslinger.model.CloneWorkflowPresentation
import com.openardf.serialslinger.model.CloneWorkflowPresentationSupport
import com.openardf.serialslinger.model.CloneSourceRestore
import com.openardf.serialslinger.model.SavedCloneSettings
import com.openardf.serialslinger.model.SavedCloneEditor
import com.openardf.serialslinger.model.CloneField
import com.openardf.serialslinger.model.TargetPowerConfirmation
import com.openardf.serialslinger.model.ConnectionState
import com.openardf.serialslinger.model.DeviceInfo
import com.openardf.serialslinger.model.DeviceSnapshot
import com.openardf.serialslinger.model.DeviceStatus
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.DaysToRunSupport
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.EventProfileSupport
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.ExternalBatteryControlMode
import com.openardf.serialslinger.model.FrequencyBankId
import com.openardf.serialslinger.model.FrequencySupport
import com.openardf.serialslinger.model.FirmwareUpdateUiText
import com.openardf.serialslinger.model.FirmwareUpdateOfferSupport
import com.openardf.serialslinger.model.HardwareFaultPresentation
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.model.JvmTimeSupport
import com.openardf.serialslinger.model.MultiDayDurationGuardChoice
import com.openardf.serialslinger.model.MultiDayDurationGuardOption
import com.openardf.serialslinger.model.PastStartSchedule
import com.openardf.serialslinger.model.ScheduleSubmitSupport
import com.openardf.serialslinger.model.SchedulePresentation
import com.openardf.serialslinger.model.ScheduleDurationGuardSupport
import com.openardf.serialslinger.model.RelativeScheduleSelection
import com.openardf.serialslinger.model.RelativeScheduleSupport
import com.openardf.serialslinger.model.RfFrequencyCalibrationSupport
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
import com.openardf.serialslinger.model.isValidDtmfPassword
import com.openardf.serialslinger.protocol.ArduconReleaseCache
import com.openardf.serialslinger.protocol.ArduconReleaseSelectionSource
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdate
import com.openardf.serialslinger.protocol.SignalSlingerReleaseCache
import com.openardf.serialslinger.protocol.SignalSlingerReleaseSelectionSource
import com.openardf.serialslinger.session.DeviceSessionState
import com.openardf.serialslinger.transport.AndroidUsbDeviceDescriptor
import com.openardf.serialslinger.transport.AndroidUsbTransport
import com.openardf.serialslinger.transport.SignalSlingerReadPlan
import java.io.File
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDateTime
import java.util.Date
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.math.abs

@SuppressLint("NewApi")
class MainActivity : Activity() {

    private enum class AndroidFrequencyDisplayUnit {
        KHZ,
        MHZ,
    }

    private enum class AndroidTemperatureDisplayUnit {
        CELSIUS,
        FAHRENHEIT,
    }

    private enum class AndroidDeviceTimeSetMode {
        AUTOMATIC,
        SEMI_AUTOMATIC,
        MANUAL,
    }

    private enum class AndroidScheduleTimeInputMode {
        ABSOLUTE,
        RELATIVE,
    }

    private data class RelativeTimeSelection(
        val hours: Int,
        val minutes: Int,
        val useTopOfHour: Boolean = false,
    )

private data class StartTimeFinishAdjustmentChoice(
    val label: String,
    val duration: Duration? = null,
    val disablesEvent: Boolean = false,
)

private fun RelativeScheduleSelection.toAndroidSelection(): RelativeTimeSelection {
    return RelativeTimeSelection(
        hours = hours,
        minutes = minutes,
        useTopOfHour = useTopOfHour,
    )
}

private fun RelativeTimeSelection.toSharedSelection(): RelativeScheduleSelection {
    return RelativeScheduleSelection(
        hours = hours,
        minutes = minutes,
        useTopOfHour = useTopOfHour,
    )
}

    private lateinit var usbManager: UsbManager
    private lateinit var uiPreferences: SharedPreferences
    private lateinit var content: LinearLayout
    private var developerDiagnosticsExpanded: Boolean = false
    private var frequencyDisplayUnit: AndroidFrequencyDisplayUnit = AndroidFrequencyDisplayUnit.MHZ
    private var temperatureDisplayUnit: AndroidTemperatureDisplayUnit = AndroidTemperatureDisplayUnit.CELSIUS
    private var deviceTimeSetMode: AndroidDeviceTimeSetMode = AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
    private var scheduleTimeInputMode: AndroidScheduleTimeInputMode = AndroidScheduleTimeInputMode.ABSOLUTE
    private var defaultEventLengthMinutes: Int = 6 * 60
    private var timedEventDefaultFrequencies: TimedEventDefaultFrequencies = FrequencySupport.defaultTimedEventFrequencies
    private var rawSerialVisible: Boolean = true
    private var systemTimeVisible: Boolean = false
    private var deviceDataVisible: Boolean = true
    private var automaticFirmwareUpdatesEnabled: Boolean = true
    private var automaticFirmwareUpdateCheckInProgress: Boolean = false
    private var automaticFirmwareUpdatePromptVisible: Boolean = false
    private var advancedModeEnabled: Boolean = false
    private val autoDetectHandler = Handler(Looper.getMainLooper())
    private val clockDisplayHandler = Handler(Looper.getMainLooper())
    private var autoDetectGeneration: Int = 0
    private var autoDetectSearchingForHeader: Boolean = false
    private var pendingAutoPermissionDeviceName: String? = null
    private var autoProbeInFlightDeviceName: String? = null
    private var newlyDiscoveredAutoDetectDeviceName: String? = null
    private val autoPermissionDeniedDeviceNames = mutableSetOf<String>()
    private var currentTimeDisplayField: EditText? = null
    private var currentTimeLabelView: TextView? = null
    private var systemTimeDisplayField: TextView? = null
    private var eventStatusDisplayField: TextView? = null
    private var daysRemainingSummaryView: TextView? = null
    private var displayedScheduleSnapshot: com.openardf.serialslinger.model.DeviceSnapshot? = null
    private var displayedTimedEventSettings: DeviceSettings? = null
    private var displayedTimedEventDaysRemaining: Int? = null
    private var scheduleDerivedDataPending: Boolean = false
    private var headerStatusMessageView: TextView? = null
    private var statusPopupWindow: PopupWindow? = null
    private var statusPopupDismissRunnable: Runnable? = null
    private var lastStatusPopupKey: String? = null
    private var thermalHeaderWarningText: String? = null
    private var thermalHeaderWarningDetail: String? = null
    private var relativeStartDisplaySelectionOverride: RelativeTimeSelection? = null
    private var relativeFinishDisplaySelectionOverride: RelativeTimeSelection? = null
    private var startTimeFinishAdjustmentDialogOpen: Boolean = false
    private var lastsDurationDialogOpen: Boolean = false
    private var multiDayDurationGuardDialogOpen: Boolean = false
    private var timelyReplyWarningDialogOpen: Boolean = false
    private var eventPauseDialogOpen: Boolean = false
    private var startupDeviceStatusDialogOpen: Boolean = false
    private var startupDeviceStatusDialog: Dialog? = null
    private var startupSearchDialogShown: Boolean = false
    private var startupReadDialogShown: Boolean = false
    private var firmwareUpdateDialog: Dialog? = null
    private var firmwareUpdateProgressBar: ProgressBar? = null
    private var firmwareUpdateStatusView: TextView? = null
    private var previewModeEnabled: Boolean = false
    private var previewSessionViewState: AndroidSessionViewState? = null
    private var previewUnlockStep: Int = 0
    private var previewUnlockStartedAtMillis: Long = 0L
    private var lastAutomaticDeviceTimeSyncAtMillis: Long = 0L
    private var powerDialog: AlertDialog? = null
    private var cloneClockDialog: AlertDialog? = null
    private var savedCloneDialog: AlertDialog? = null
    private var activityResumed = false
    private var declinedClockTarget: Pair<AndroidConnectionTarget?, String?>? = null
    private var lastConnectedDeviceIdentityCheckAtMillis: Long = 0L
    private var lastAutomaticFirmwareOfferSnapshotKey: String? = null
    private var lastConnectedProductName: String? = null
    private val loggedWindows = WeakHashMap<Window, Boolean>()

    private val refreshListener: () -> Unit = {
        runOnUiThread {
            rememberLoadedProductPreference(AndroidSessionController.snapshotUiState())
            renderContent()
            dismissStaleStartupDeviceStatusDialog()
            showPendingEventPauseNotice()
            showStartupDeviceStatusModalIfNeeded()
            showOrUpdateFirmwareUpdateModal()
            showPendingTimelyReplyWarning()
            maybeTriggerAutomaticDeviceTimeSync()
            maybeOfferAutomaticFirmwareUpdateForLoadedSnapshot()
        }
    }
    private val clockTickRunnable =
        object : Runnable {
            override fun run() {
                updateDisplayedClockFields()
                maybeCheckConnectedSignalSlingerIdentity()
                scheduleClockDisplayTick()
            }
        }

    private val usbReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_USB_PERMISSION -> {
                        val device = intent.getParcelableExtraCompat<UsbDevice>(UsbManager.EXTRA_DEVICE)
                        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        val deviceLabel = device?.productName ?: device?.deviceName ?: "USB device"
                        AndroidSessionController.logAppEvent(
                            title = "usb",
                            lines = listOf(
                                "Permission ${if (granted) "granted" else "denied"} for $deviceLabel.",
                                device?.deviceName?.let { "deviceName=$it" } ?: "deviceName=<unknown>",
                            ),
                        )
                        device?.deviceName?.let { deviceName ->
                            pendingAutoPermissionDeviceName = null
                            if (granted) {
                                newlyDiscoveredAutoDetectDeviceName = deviceName
                                autoPermissionDeniedDeviceNames -= deviceName
                            } else {
                                if (newlyDiscoveredAutoDetectDeviceName == deviceName) {
                                    newlyDiscoveredAutoDetectDeviceName = null
                                }
                                autoPermissionDeniedDeviceNames += deviceName
                                if (autoProbeInFlightDeviceName == deviceName) {
                                    autoProbeInFlightDeviceName = null
                                }
                                AndroidSessionController.clearLoadedSessionIfMatches(
                                    deviceName = deviceName,
                                    reasonText = "USB permission denied.",
                                )
                            }
                        }
                        AndroidSessionController.recordStatus(
                            text = if (granted) {
                                "Loading device..."
                            } else {
                                "Device disconnected."
                            },
                            isError = !granted,
                        )
                        if (granted) {
                            scheduleAutoDetect(delayMs = 0L)
                        }
                    }
                    UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                        val device = intent.getParcelableExtraCompat<UsbDevice>(UsbManager.EXTRA_DEVICE)
                        device?.deviceName?.let { deviceName ->
                            newlyDiscoveredAutoDetectDeviceName = deviceName
                        }
                        AndroidSessionController.logAppEvent(
                            title = "usb",
                            lines = listOf(
                                "Device attached: ${device?.productName ?: device?.deviceName ?: "<unknown>"}",
                                device?.deviceName?.let { "deviceName=$it" } ?: "deviceName=<unknown>",
                            ),
                        )
                        if (firmwareUpdateActive()) {
                            AndroidSessionController.recordStatus("USB reconnected. Continuing SignalSlinger update...", isError = false)
                            return
                        }
                        AndroidSessionController.recordStatus("Loading device...", isError = false)
                        scheduleAutoDetect(delayMs = AUTO_DETECT_ATTACH_DELAY_MS)
                    }
                    UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                        val device = intent.getParcelableExtraCompat<UsbDevice>(UsbManager.EXTRA_DEVICE)
                        AndroidSessionController.logAppEvent(
                            title = "usb",
                            lines = listOf(
                                "Device detached: ${device?.productName ?: device?.deviceName ?: "<unknown>"}",
                                device?.deviceName?.let { "deviceName=$it" } ?: "deviceName=<unknown>",
                            ),
                        )
                        if (firmwareUpdateActive()) {
                            AndroidSessionController.recordStatus(
                                "USB connection interrupted. Reconnect SignalSlinger to continue or recover the update.",
                                isError = true,
                            )
                            return
                        }
                        device?.deviceName?.let { deviceName ->
                            if (pendingAutoPermissionDeviceName == deviceName) {
                                pendingAutoPermissionDeviceName = null
                            }
                            if (newlyDiscoveredAutoDetectDeviceName == deviceName) {
                                newlyDiscoveredAutoDetectDeviceName = null
                            }
                            if (autoProbeInFlightDeviceName == deviceName) {
                                autoProbeInFlightDeviceName = null
                            }
                            autoPermissionDeniedDeviceNames -= deviceName
                            AndroidSessionController.clearLoadedSessionIfMatches(
                                deviceName = deviceName,
                                reasonText = "Device disconnected.",
                            )
                        }
                        if (device == null) {
                            AndroidSessionController.recordStatus("Device disconnected.", isError = false)
                        }
                        scheduleAutoDetect(delayMs = AUTO_DETECT_ATTACH_DELAY_MS)
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterImmersiveFullScreen()

        AndroidSessionController.initialize(applicationContext)
        uiPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        developerDiagnosticsExpanded = uiPreferences.getBoolean(PREF_DIAGNOSTICS_EXPANDED, false)
        rawSerialVisible = uiPreferences.getBoolean(PREF_RAW_SERIAL_VISIBLE, true)
        systemTimeVisible = uiPreferences.getBoolean(PREF_SYSTEM_TIME_VISIBLE, false)
        deviceDataVisible = uiPreferences.getBoolean(PREF_DEVICE_DATA_VISIBLE, true)
        automaticFirmwareUpdatesEnabled = uiPreferences.getBoolean(PREF_AUTOMATIC_FIRMWARE_UPDATES_ENABLED, true)
        advancedModeEnabled = uiPreferences.getBoolean(PREF_ADVANCED_MODE_ENABLED, false)
        lastConnectedProductName = normalizeProductPreference(uiPreferences.getString(PREF_LAST_CONNECTED_PRODUCT, null))
        frequencyDisplayUnit =
            AndroidFrequencyDisplayUnit.valueOf(
                uiPreferences.getString(PREF_FREQUENCY_DISPLAY_UNIT, AndroidFrequencyDisplayUnit.MHZ.name)
                    ?: AndroidFrequencyDisplayUnit.MHZ.name,
            )
        temperatureDisplayUnit =
            AndroidTemperatureDisplayUnit.valueOf(
                uiPreferences.getString(PREF_TEMPERATURE_DISPLAY_UNIT, AndroidTemperatureDisplayUnit.CELSIUS.name)
                    ?: AndroidTemperatureDisplayUnit.CELSIUS.name,
            )
        deviceTimeSetMode =
            loadDeviceTimeSetModePreference(
                uiPreferences.getString(PREF_DEVICE_TIME_SET_MODE, AndroidDeviceTimeSetMode.SEMI_AUTOMATIC.name),
            )
        scheduleTimeInputMode =
            AndroidScheduleTimeInputMode.valueOf(
                uiPreferences.getString(PREF_SCHEDULE_TIME_INPUT_MODE, AndroidScheduleTimeInputMode.ABSOLUTE.name)
                    ?: AndroidScheduleTimeInputMode.ABSOLUTE.name,
            )
        defaultEventLengthMinutes =
            uiPreferences.getInt(PREF_DEFAULT_EVENT_LENGTH_MINUTES, 6 * 60).coerceIn(10, 24 * 60)
        timedEventDefaultFrequencies = loadTimedEventDefaultFrequenciesPreference()
        usbManager = getSystemService(UsbManager::class.java)
        val spacingPx = (16 * resources.displayMetrics.density).toInt()

        content =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.START
                setPadding(spacingPx, spacingPx, spacingPx, spacingPx)
            }

        setContentView(
            ScrollView(this).apply {
                isFillViewport = true
                addView(content)
            },
        )
        installWindowUserActionLogging(window, "Main")

        registerUsbReceiver()
        if (!handleUsbLaunchIntent(intent, fromNewIntent = false)) {
            AndroidSessionController.recordStatus("Searching for SignalSlinger...", isError = true)
            scheduleAutoDetect(delayMs = 0L)
        }
        renderContent()
        showStartupDeviceStatusModalIfNeeded()
        showOrUpdateFirmwareUpdateModal()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUsbLaunchIntent(intent, fromNewIntent = true)
        renderContent()
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
        if (BuildConfig.DEBUG) AndroidDebugCommandReceiver.clockPowerPrompt = ::confirmClockPower
        enterImmersiveFullScreen()
        AndroidSessionController.addListener(refreshListener)
        scheduleAutoDetect(delayMs = 0L)
        renderContent()
        showStartupDeviceStatusModalIfNeeded()
        scheduleClockDisplayTick()
    }

    override fun onPause() {
        activityResumed = false
        if (BuildConfig.DEBUG) AndroidDebugCommandReceiver.clockPowerPrompt = null
        powerDialog?.dismiss()
        cloneClockDialog?.dismiss()
        autoDetectGeneration += 1
        autoDetectHandler.removeCallbacksAndMessages(null)
        clockDisplayHandler.removeCallbacksAndMessages(null)
        dismissStatusPopup()
        dismissFirmwareUpdateDialog()
        AndroidSessionController.removeListener(refreshListener)
        super.onPause()
    }

    override fun onDestroy() {
        savedCloneDialog?.dismiss()
        dismissStatusPopup()
        dismissFirmwareUpdateDialog()
        AndroidSessionController.setTemperatureLoggingEnabled(applicationContext, enabled = false)
        unregisterReceiver(usbReceiver)
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveFullScreen()
        }
    }

    private fun enterImmersiveFullScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerUsbReceiver() {
        val filter =
            IntentFilter().apply {
                addAction(ACTION_USB_PERMISSION)
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(usbReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(usbReceiver, filter)
        }
    }

    private fun scheduleAutoDetect(
        delayMs: Long,
        attempt: Int = 0,
        forceReload: Boolean = false,
    ) {
        if (firmwareUpdateActive()) {
            return
        }
        val shouldShowSearch = forceReload || AndroidSessionController.snapshotUiState().sessionViewState == null
        if (shouldShowSearch && !autoDetectSearchingForHeader) {
            autoDetectSearchingForHeader = true
            renderContent()
        }
        val generation = ++autoDetectGeneration
        autoDetectHandler.postDelayed(
            {
                if (generation == autoDetectGeneration) {
                    runAutoDetect(
                        attempt = attempt,
                        forceReload = forceReload,
                    )
                }
            },
            delayMs,
        )
    }

    private fun runAutoDetect(
        attempt: Int,
        forceReload: Boolean = false,
    ) {
        if (firmwareUpdateActive()) {
            autoDetectSearchingForHeader = false
            return
        }
        val usbDevices = AndroidUsbTransport.connectedDevices(usbManager)
        val supportedDevices = usbDevices.filter { it.supportedSerialDriver }
        val permittedSupportedDevices = supportedDevices.filter { it.hasPermission }
        val uiState = AndroidSessionController.snapshotUiState()
        val loadedDeviceName = uiState.latestLoadedDeviceName
        if (uiState.replacementReloadInProgress || (!forceReload && uiState.replacementReloadNeedsReview)) {
            autoDetectSearchingForHeader = false
            return
        }

        if (loadedDeviceName != null && usbDevices.none { it.deviceName == loadedDeviceName }) {
            AndroidSessionController.clearLoadedSession("Device disconnected.")
        }

        if (permittedSupportedDevices.isNotEmpty()) {
            val targetDevice =
                preferredAutoDetectDevice(
                    candidates = permittedSupportedDevices,
                    latestLoadedDeviceName = loadedDeviceName,
                    newlyDiscoveredDeviceName = newlyDiscoveredAutoDetectDeviceName,
                )
            if (targetDevice != null) {
                if (!forceReload && uiState.sessionViewState != null && uiState.latestLoadedDeviceName == targetDevice.deviceName) {
                    if (newlyDiscoveredAutoDetectDeviceName == targetDevice.deviceName) {
                        newlyDiscoveredAutoDetectDeviceName = null
                    }
                    autoDetectSearchingForHeader = false
                    return
                }
                if (autoProbeInFlightDeviceName == targetDevice.deviceName) {
                    return
                }

                autoProbeInFlightDeviceName = targetDevice.deviceName
                AndroidSessionController.logAppEvent(
                    title = "usb",
                    lines = listOf(
                        "Auto-probing ${targetDevice.productName ?: targetDevice.deviceName}.",
                        "deviceName=${targetDevice.deviceName}",
                    ),
                )
                AndroidSessionController.runProbe(
                    context = applicationContext,
                    requestedTarget = preferredProbeTarget(targetDevice),
                    source = "auto",
                    failureStatusText =
                        if (attempt < AUTO_DETECT_MAX_RETRIES) {
                            "Still connecting to device..."
                        } else {
                            "Could not connect to device. Check that it is powered and firmly connected."
                        },
                    failureStatusIsError = attempt >= AUTO_DETECT_MAX_RETRIES,
                ) { result ->
                    autoProbeInFlightDeviceName = null
                    if (result.isSuccess || attempt >= AUTO_DETECT_MAX_RETRIES) {
                        if (newlyDiscoveredAutoDetectDeviceName == targetDevice.deviceName) {
                            newlyDiscoveredAutoDetectDeviceName = null
                        }
                    }
                    if (result.isSuccess) {
                        autoDetectSearchingForHeader = false
                    } else if (attempt >= AUTO_DETECT_MAX_RETRIES) {
                        autoDetectSearchingForHeader = false
                        if (AndroidSessionController.snapshotUiState().sessionViewState == null) {
                            AndroidSessionController.recordStatus(
                                "Could not connect to device. Check that it is powered and firmly connected.",
                                isError = true,
                            )
                        }
                    }
                    renderContent()
                    AndroidSessionController.logAppEvent(
                        title = "usb",
                        lines = listOf(
                            "Auto-probe ${if (result.isSuccess) "succeeded" else "failed"} for ${targetDevice.productName ?: targetDevice.deviceName}.",
                            "deviceName=${targetDevice.deviceName}",
                            result.exceptionOrNull()?.message?.let { "message=$it" } ?: "message=<none>",
                        ),
                    )
                    if (result.isSuccess) {
                        rememberLoadedProductPreference(AndroidSessionController.snapshotUiState())
                        maybeOfferAutomaticFirmwareUpdate()
                    }
                    if (result.isFailure && attempt < AUTO_DETECT_MAX_RETRIES) {
                        scheduleAutoDetect(
                            delayMs = AUTO_DETECT_RETRY_DELAY_MS,
                            attempt = attempt + 1,
                            forceReload = forceReload,
                        )
                    }
                }
                return
            }
        }

        val permissionCandidate =
            preferredPermissionCandidate(
                candidates = supportedDevices,
                newlyDiscoveredDeviceName = newlyDiscoveredAutoDetectDeviceName,
            ) { descriptor ->
                !descriptor.hasPermission &&
                    descriptor.deviceName != pendingAutoPermissionDeviceName &&
                    descriptor.deviceName !in autoPermissionDeniedDeviceNames
            }
        if (permissionCandidate != null) {
            val usbDevice = usbManager.deviceList.values.firstOrNull { it.deviceName == permissionCandidate.deviceName }
            if (usbDevice != null) {
                pendingAutoPermissionDeviceName = permissionCandidate.deviceName
                AndroidSessionController.logAppEvent(
                    title = "usb",
                    lines = listOf(
                        "Requesting USB permission for ${permissionCandidate.productName ?: permissionCandidate.deviceName}.",
                        "deviceName=${permissionCandidate.deviceName}",
                    ),
                )
                AndroidUsbTransport.requestPermission(
                    context = this,
                    usbManager = usbManager,
                    usbDevice = usbDevice,
                    action = ACTION_USB_PERMISSION,
                )
                AndroidSessionController.recordStatus(
                    "Loading device...",
                    isError = false,
                )
                return
            }
        }

        if (usbDevices.isEmpty() && attempt < AUTO_DETECT_MAX_RETRIES) {
            if (uiState.sessionViewState != null && uiState.latestLoadedDeviceName != null) {
                AndroidSessionController.clearLoadedSession("No supported device is attached.")
            }
            scheduleAutoDetect(
                delayMs = AUTO_DETECT_RETRY_DELAY_MS,
                attempt = attempt + 1,
                forceReload = forceReload,
            )
        } else if (autoDetectSearchingForHeader) {
            autoDetectSearchingForHeader = false
            if (AndroidSessionController.snapshotUiState().sessionViewState == null) {
                AndroidSessionController.recordStatus("No supported device found.", isError = true)
            } else {
                renderContent()
            }
        }
    }

    private fun requestSignalSlingerReload() {
        if (firmwareUpdateActive()) {
            AndroidSessionController.recordStatus("SignalSlinger update is already in progress.", isError = false)
            return
        }
        autoDetectSearchingForHeader = true
        AndroidSessionController.recordStatus("Searching for device...", isError = true)
        scheduleAutoDetect(
            delayMs = 0L,
            forceReload = true,
        )
    }

    private fun preferredAutoDetectDevice(
        candidates: List<AndroidUsbDeviceDescriptor>,
        latestLoadedDeviceName: String?,
        newlyDiscoveredDeviceName: String?,
    ): AndroidUsbDeviceDescriptor? {
        return candidates.firstOrNull { it.deviceName == newlyDiscoveredDeviceName }
            ?: candidates.firstOrNull { it.deviceName == latestLoadedDeviceName }
            ?: candidates.firstOrNull()
    }

    private fun preferredProbeTarget(device: AndroidUsbDeviceDescriptor): AndroidConnectionTarget.Usb {
        val initialBaudRate = initialProbeBaudRateForLastProduct()
        return AndroidConnectionTarget.Usb(device.deviceName, baudRate = initialBaudRate)
    }

    private fun initialProbeBaudRateForLastProduct(): Int {
        return when (lastConnectedProductName) {
            PRODUCT_ARDUCON -> 57_600
            PRODUCT_SIGNALSLINGER -> 9_600
            else -> 9_600
        }
    }

    private fun rememberLoadedProductPreference(uiState: AndroidUiState) {
        val productName =
            normalizeProductPreference(uiState.sessionViewState?.state?.snapshot?.info?.productName)
                ?: return
        if (productName == lastConnectedProductName) {
            return
        }
        lastConnectedProductName = productName
        uiPreferences.edit { putString(PREF_LAST_CONNECTED_PRODUCT, productName) }
        AndroidSessionController.logAppEvent(
            title = "device-preference",
            lines = listOf("Saved last connected product: $productName."),
        )
    }

    private fun normalizeProductPreference(productName: String?): String? {
        return when {
            productName.equals("Arducon", ignoreCase = true) -> PRODUCT_ARDUCON
            productName.equals("SignalSlinger", ignoreCase = true) -> PRODUCT_SIGNALSLINGER
            else -> null
        }
    }

    private fun preferredPermissionCandidate(
        candidates: List<AndroidUsbDeviceDescriptor>,
        newlyDiscoveredDeviceName: String?,
        predicate: (AndroidUsbDeviceDescriptor) -> Boolean,
    ): AndroidUsbDeviceDescriptor? {
        return candidates.firstOrNull { it.deviceName == newlyDiscoveredDeviceName && predicate(it) }
            ?: candidates.firstOrNull(predicate)
    }

    private fun firmwareUpdateActive(): Boolean {
        return AndroidSessionController.snapshotUiState().firmwareUpdateProgress != null
    }

    private fun renderContent() {
        val uiState = AndroidSessionController.snapshotUiState()
        val actualSessionViewState = uiState.sessionViewState.takeUnless { uiState.replacementReloadInProgress }
        if (uiState.sessionViewState != null && previewModeEnabled) {
            previewModeEnabled = false
            previewSessionViewState = null
            resetPreviewUnlockSequence()
        }
        val previewModeActive = actualSessionViewState == null && previewModeEnabled && !uiState.replacementReloadInProgress
        val disconnectedLocked = actualSessionViewState == null && !previewModeActive
        val sessionViewState =
            actualSessionViewState ?: if (previewModeActive) {
                ensurePreviewSessionViewState()
            } else {
                disconnectedSessionViewState()
            }
        val editableSettings = EditableDeviceSettings.fromDeviceSettings(sessionViewState.state.snapshot?.settings ?: DeviceSettings.empty())
        updateThermalHeaderWarning(sessionViewState.state.snapshot?.status?.temperatureC)
        currentTimeDisplayField = null
        currentTimeLabelView = null
        systemTimeDisplayField = null
        eventStatusDisplayField = null
        daysRemainingSummaryView = null
        displayedScheduleSnapshot = null
        displayedTimedEventSettings = null
        displayedTimedEventDaysRemaining = null
        scheduleDerivedDataPending = uiState.scheduleDerivedDataPending

        content.removeAllViews()
        content.addView(headerCard(uiState))

        val loadedSessionViewState = sessionViewState
        val snapshot = loadedSessionViewState.state.snapshot
        displayedScheduleSnapshot = if (disconnectedLocked) null else snapshot
        val loadedSettings = snapshot?.settings ?: DeviceSettings.empty()
        val loadedStatus = snapshot?.status
        val loadedInfo = snapshot?.info
        if (!disconnectedLocked && loadedStatus?.hardwareFaults?.isNotEmpty() == true) {
            content.addView(hardwareFaultWarningCard(loadedStatus.hardwareFaults))
        }
        // The saved clone template is shown in the header. Every field and event status
        // here belongs to the attached device (or to the local preview when disconnected).
        val timedEventSettings = loadedSettings
        val timedEventDaysRemaining = loadedStatus?.daysRemaining
        val timedEventUnavailable = disconnectedLocked
        val eventTypeEditingSupported = snapshot?.capabilities?.supportsEventTypeEditing != false
        val foxRoleEditingSupported = snapshot?.capabilities?.supportsFoxRoleEditing != false
        val idCodeSpeedEditingSupported = snapshot?.capabilities?.supportsIdCodeSpeedEditing != false
        val daysToRunSupported = snapshot?.capabilities?.supportsDaysToRun != false
        val isArducon = loadedInfo?.productName.equals("Arducon", ignoreCase = true)
        val connectedProductLabel = loadedInfo?.productName?.takeIf { it.isNotBlank() } ?: "Device"
        displayedTimedEventSettings = if (timedEventUnavailable) null else timedEventSettings
        displayedTimedEventDaysRemaining = timedEventDaysRemaining
        val mainRow = tabletRow()
        val deviceSettingsCard = outlinedCardLayout()
        val timedEventCard = timedEventCardLayout()
        val deviceDataCard = outlinedCardLayout()
        val deviceDataInOwnColumn = deviceDataVisible && isExpandedScreen

        val eventTypeOptions = EventProfileSupport.selectableEventTypes()
        val selectedFoxRole =
            EventProfileSupport.parseFoxRoleOrNull(uiState.draftFoxRole.orEmpty(), loadedSettings.eventType)
                ?: loadedSettings.foxRole
                ?: EventProfileSupport.foxRoleOptions(loadedSettings.eventType).firstOrNull()
        val selectedArduconFoxRole =
            EventProfileSupport.parseArduconFoxRoleOrNull(uiState.draftFoxRole.orEmpty())
                ?: EventProfileSupport.arduconFoxRoleForDesignator(loadedSettings.arduconFoxRoleCode)
                ?: EventProfileSupport.arduconFoxRoles.firstOrNull()
        val loadedEventType = loadedSettings.eventType
        val loadedFoxRole = loadedSettings.foxRole
        val loadedArduconFoxRole = EventProfileSupport.arduconFoxRoleForDesignator(loadedSettings.arduconFoxRoleCode)
        var currentTimedEventType = timedEventSettings.eventType
        var currentFoxRole = loadedFoxRole ?: selectedFoxRole
        var currentArduconFoxRole = loadedArduconFoxRole ?: selectedArduconFoxRole
        lateinit var eventTypeChooserButton: Button
        lateinit var foxRoleChooserButton: Button

        fun refreshTimedEventTypeSelection(eventType: EventType) {
            currentTimedEventType = eventType
            eventTypeChooserButton.text = formatEventTypeLabel(eventType)
        }

        fun refreshDeviceFoxRoleSelection(requestedFoxRole: FoxRole?) {
            val foxRoleOptions = EventProfileSupport.foxRoleOptions(loadedEventType)
            currentFoxRole = requestedFoxRole ?: loadedFoxRole ?: foxRoleOptions.firstOrNull()
            foxRoleChooserButton.text = currentFoxRole?.uiLabel ?: "<none>"
            foxRoleChooserButton.isEnabled = foxRoleOptions.isNotEmpty() && foxRoleEditingSupported && !timedEventUnavailable
        }

        fun refreshArduconFoxRoleSelection(requestedFoxRole: ArduconFoxRole?) {
            val foxRoleOptions = EventProfileSupport.arduconFoxRoles
            currentArduconFoxRole = requestedFoxRole ?: loadedArduconFoxRole ?: foxRoleOptions.firstOrNull()
            foxRoleChooserButton.text = currentArduconFoxRole?.let(::formatArduconFoxRoleLabel) ?: "<none>"
            foxRoleChooserButton.isEnabled = foxRoleOptions.isNotEmpty() && foxRoleEditingSupported && !timedEventUnavailable
        }

        eventTypeChooserButton =
            rowButton("Choose Event Type") {
                if (handlePreviewUnlockTap("event")) {
                    return@rowButton
                }
                runTimedEventSettingsChangeWithCloneTemplateGuard {
                    val labels = eventTypeOptions.map(::formatEventTypeLabel).toTypedArray()
                    AlertDialog.Builder(this)
                        .setTitle("Choose Event Type")
                        .setSingleChoiceItems(labels, eventTypeOptions.indexOf(currentTimedEventType).coerceAtLeast(0)) { dialog, which ->
                            val chosenEventType = eventTypeOptions[which]
                            AndroidSessionController.logUserAction("Selected Event Type: ${formatEventTypeLabel(chosenEventType)}.")
                            refreshTimedEventTypeSelection(chosenEventType)
                            if (chosenEventType != timedEventSettings.eventType) {
                                runEventTypeSubmitOrPreview(chosenEventType, currentFoxRole)
                            }
                            dialog.dismiss()
                        }
                        .setNegativeButton("Cancel", null)
                        .showLogged("Choose Event Type")
                }
            }
        foxRoleChooserButton =
            rowButton("Choose Fox Role") {
                if (handlePreviewUnlockTap("fox")) {
                    return@rowButton
                }
                if (isArducon) {
                    val foxRoleOptions = EventProfileSupport.arduconFoxRoles
                    val labels = foxRoleOptions.map(::formatArduconFoxRoleLabel).toTypedArray()
                    AlertDialog.Builder(this)
                        .setTitle("Choose Fox Role")
                        .setSingleChoiceItems(labels, foxRoleOptions.indexOf(currentArduconFoxRole).coerceAtLeast(0)) { dialog, which ->
                            val chosenFoxRole = foxRoleOptions[which]
                            AndroidSessionController.logUserAction("Selected Fox Role: ${chosenFoxRole.roleName}.")
                            (dialog as? AlertDialog)?.listView?.setItemChecked(which, true)
                            refreshArduconFoxRoleSelection(chosenFoxRole)
                            val dismissAndSubmit = {
                                dialog.dismiss()
                                if (chosenFoxRole != loadedArduconFoxRole) {
                                    runArduconFoxRoleSubmitOrPreview(chosenFoxRole)
                                }
                            }
                            (dialog as? AlertDialog)?.listView?.postDelayed(dismissAndSubmit, FOX_ROLE_PICKER_FEEDBACK_DELAY_MS)
                                ?: foxRoleChooserButton.post(dismissAndSubmit)
                        }
                        .setNegativeButton("Cancel", null)
                        .showLogged("Choose Fox Role")
                    return@rowButton
                }
                val foxRoleOptions = EventProfileSupport.foxRoleOptions(loadedEventType)
                val labels = foxRoleOptions.map { it.uiLabel }.toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Choose Fox Role")
                    .setSingleChoiceItems(labels, foxRoleOptions.indexOf(currentFoxRole).coerceAtLeast(0)) { dialog, which ->
                        val chosenFoxRole = foxRoleOptions[which]
                        AndroidSessionController.logUserAction("Selected Fox Role: ${chosenFoxRole.uiLabel}.")
                        (dialog as? AlertDialog)?.listView?.setItemChecked(which, true)
                        refreshDeviceFoxRoleSelection(chosenFoxRole)
                        val dismissAndSubmit = {
                            dialog.dismiss()
                            if (chosenFoxRole != loadedFoxRole) {
                                runFoxRoleSubmitOrPreview(chosenFoxRole)
                            }
                        }
                        (dialog as? AlertDialog)?.listView?.postDelayed(dismissAndSubmit, FOX_ROLE_PICKER_FEEDBACK_DELAY_MS)
                            ?: foxRoleChooserButton.post(dismissAndSubmit)
                    }
                    .setNegativeButton("Cancel", null)
                    .showLogged("Choose Fox Role")
            }
        refreshTimedEventTypeSelection(currentTimedEventType)
        if (isArducon) {
            refreshArduconFoxRoleSelection(selectedArduconFoxRole)
        } else {
            refreshDeviceFoxRoleSelection(selectedFoxRole)
        }
        if (timedEventUnavailable) {
            eventTypeChooserButton.text = ""
        }
        eventTypeChooserButton.isEnabled = !timedEventUnavailable && eventTypeEditingSupported
        if (disconnectedLocked) {
            foxRoleChooserButton.text = ""
        }

        val frequencyPresentation = FrequencySupport.describeFrequencies(loadedSettings)
        val frequencyVisibility = EventProfileSupport.timedEventFrequencyVisibility(timedEventSettings.eventType)
        val devicePatternSpeedInTimedEvent = EventProfileSupport.patternSpeedBelongsToTimedEventSettings(loadedSettings.eventType)
        val timedPatternSpeedInTimedEvent = EventProfileSupport.patternSpeedBelongsToTimedEventSettings(timedEventSettings.eventType)
        val derivedEventStatus =
            JvmTimeSupport.describeEventStatus(
                deviceReportedEventEnabled = loadedStatus?.eventEnabled,
                eventStateSummary = loadedStatus?.eventStateSummary,
                currentTimeCompact = timedEventStatusCurrentTimeCompact(timedEventSettings),
                startTimeCompact = timedEventSettings.startTimeCompact,
                finishTimeCompact = timedEventSettings.finishTimeCompact,
                startsInFallback = loadedStatus?.eventStartsInSummary,
                daysToRun = timedEventSettings.daysToRun,
                sessionReport = loadedStatus?.sessionReport,
                sessionHistory = loadedStatus?.sessionHistory.orEmpty(),
            )
        val durationSummary =
            JvmTimeSupport.describeEventDurationHoursMinutes(
                timedEventSettings.startTimeCompact,
                timedEventSettings.finishTimeCompact,
                loadedStatus?.eventDurationSummary,
            )
        val durationDiffersFromDefault =
            JvmTimeSupport.eventDurationDiffersFromDefault(
                startTimeCompact = timedEventSettings.startTimeCompact,
                finishTimeCompact = timedEventSettings.finishTimeCompact,
                defaultEventLengthMinutes = defaultEventLengthMinutes,
            )
        val warningColor = "#9E1C1C".toColorInt()
        val normalLabelColor = "#1F1F1F".toColorInt()
        val daysRemainingSummary = displayedDaysToRunRemainingSummaryForUi()

        deviceSettingsCard.addView(sectionTitle("$connectedProductLabel Settings"))
        deviceSettingsCard.addView(compactLabeledRow("Fox Role", foxRoleChooserButton))
        if (isArducon) {
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "Event Type",
                    readOnlyField(formatEventTypeLabel(loadedSettings.eventType)),
                ),
            )
        }

        val patternTextEditable = EventProfileSupport.patternTextIsEditable(
            loadedSettings.eventType,
            loadedSettings.foxRole,
        )
        if (isArducon) {
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "Pattern Text",
                    readOnlyField(loadedArduconFoxRole?.morsePatternSent ?: loadedSettings.patternText.orUnknown()),
                ),
            )
        } else if (patternTextEditable) {
            val patternTextEditor =
                EditText(this).apply {
                    hint = "Pattern Text"
                    inputType = InputType.TYPE_CLASS_TEXT
                    setSingleLine()
                    setText(uiState.draftPatternText ?: loadedSettings.patternText.orEmpty())
                    layoutParams =
                        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                            val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                            this.bottomMargin = bottomMargin
                        }
                }
            configureCommitTextEditor(patternTextEditor) {
                runPatternTextSubmitOrPreview(patternTextEditor.text.toString())
            }
            deviceSettingsCard.addView(compactLabeledRow("Pattern Text", patternTextEditor))
        } else {
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "Pattern Text",
                    readOnlyField(
                        EventProfileSupport.displayPatternText(
                            loadedSettings.eventType,
                            loadedSettings.foxRole,
                            loadedSettings.patternText,
                        ).ifBlank { "<blank>" },
                    ),
                ),
            )
        }

        if (!isArducon && !devicePatternSpeedInTimedEvent) {
            if (disconnectedLocked) {
                deviceSettingsCard.addView(compactLabeledRow("Pattern Speed", readOnlyField("")))
            } else {
                val devicePatternSpeedSpinner =
                    integerSpinner(
                        values = 5..20,
                        selectedValue = uiState.draftPatternSpeedWpm?.toIntOrNull() ?: loadedSettings.patternCodeSpeedWpm,
                    )
                deviceSettingsCard.addView(compactLabeledRow("Pattern Speed", devicePatternSpeedSpinner))
                wireImmediateIntSpinner(
                    devicePatternSpeedSpinner,
                    selectedValue = uiState.draftPatternSpeedWpm?.toIntOrNull() ?: loadedSettings.patternCodeSpeedWpm,
                ) { selectedValue ->
                    runPatternSpeedSubmitOrPreview(selectedValue, guardCloneTemplate = false)
                }
            }
        }
        if (isArducon) {
            if (disconnectedLocked || snapshot?.capabilities?.supportsDtmfPasswordEditing != true) {
                deviceSettingsCard.addView(compactLabeledRow("DTMF Password", readOnlyField("")))
            } else {
                val dtmfPasswordEditor =
                    EditText(this).apply {
                        hint = "DTMF Password"
                        inputType = InputType.TYPE_CLASS_NUMBER
                        setSingleLine()
                        setText(loadedSettings.dtmfPassword.orEmpty())
                        layoutParams =
                            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                                val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                                this.bottomMargin = bottomMargin
                            }
                    }
                configureCommitTextEditor(dtmfPasswordEditor) {
                    runDtmfPasswordSubmitOrPreview(dtmfPasswordEditor.text.toString())
                }
                deviceSettingsCard.addView(compactLabeledRow("DTMF Password", dtmfPasswordEditor))
            }
            val pttResetField =
                if (disconnectedLocked || snapshot?.capabilities?.supportsPttResetEditing != true) {
                    readOnlyField("")
                } else {
                    val selectedPttReset = formatPttResetSetting(loadedSettings.pttResetSetting)
                    enumSpinner(
                        options = pttResetOptions(),
                        selectedValue = selectedPttReset,
                    ).also { pttResetSpinner ->
                        wireImmediateSelectionSpinner(pttResetSpinner, selectedPttReset) { selectedValue ->
                            runPttResetSubmitOrPreview(parsePttResetSetting(selectedValue))
                        }
                    }
                }
            deviceSettingsCard.addView(compactLabeledRow("PTT Reset", pttResetField))
        }

        lateinit var currentTimeField: EditText
        currentTimeField =
            pickerField(
                text = uiState.draftCurrentTime ?: JvmTimeSupport.formatCompactTimestamp(loadedSettings.currentTimeCompact),
                hint = "Device Time",
                textSizeSp = timestampFieldTextSizeSp(),
                emphasizedInputStyle = deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL,
                actionLabel = "Device Time",
            ) {
                if (deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL) {
                    pickDateTime(
                        initialValue = uiState.draftCurrentTime ?: JvmTimeSupport.formatCompactTimestamp(loadedSettings.currentTimeCompact),
                        defaultValue = LocalDateTime.now(),
                    ) { selected ->
                        val formattedTimestamp = formatDisplayTimestamp(selected)
                        currentTimeField.setText(formattedTimestamp)
                        runCurrentTimeSubmitOrPreview(formattedTimestamp)
                    }
                } else if (deviceTimeSetMode == AndroidDeviceTimeSetMode.SEMI_AUTOMATIC) {
                    runCurrentTimeSystemSyncOrPreview()
                }
            }
        var currentTimeLabelField: TextView? = null
        val currentTimeRow =
            if (deviceDataVisible) {
                stackedLabeledRow(
                    deviceTimeRowLabel(
                        systemNow = LocalDateTime.now(),
                        syncInProgress = uiState.currentTimeSyncInFlight,
                    ),
                    currentTimeField,
                    captureLabelView = { labelView ->
                        currentTimeLabelView = labelView
                        currentTimeLabelField = labelView
                    },
                )
            } else {
                compactLabeledRow(
                    deviceTimeRowLabel(
                        systemNow = LocalDateTime.now(),
                        syncInProgress = uiState.currentTimeSyncInFlight,
                    ),
                    currentTimeField,
                    labelWidthDp = 132,
                    captureLabelView = { labelView ->
                        currentTimeLabelView = labelView
                        currentTimeLabelField = labelView
                    },
                )
            }
        deviceSettingsCard.addView(currentTimeRow)
        if (deviceTimeSetMode == AndroidDeviceTimeSetMode.SEMI_AUTOMATIC) {
            currentTimeLabelField?.apply {
                isClickable = true
                isFocusable = true
                setOnClickListener { runCurrentTimeSystemSyncOrPreview() }
            }
        }
        installDeviceTimeSettingToggle(currentTimeField, currentTimeLabelField, currentTimeRow)
        currentTimeDisplayField = currentTimeField
        if (systemTimeVisible) {
            val systemTimeField = readOnlyField(
                formatDisplayTimestamp(LocalDateTime.now().withNano(0)),
                textSizeSp = 13f,
                singleLine = true,
            )
            systemTimeDisplayField = systemTimeField
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "System Time",
                    systemTimeField,
                ),
            )
        }
        if (!isArducon) {
            val currentFrequencyField = readOnlyField(if (disconnectedLocked) "" else formatFrequencyForUnit(frequencyPresentation.currentFrequencyHz))
            var currentFrequencyLabelView: TextView? = null
            val currentFrequencyRow =
                compactLabeledRow(
                    "Frequency",
                    currentFrequencyField,
                    captureLabelView = { currentFrequencyLabelView = it },
                )
            deviceSettingsCard.addView(currentFrequencyRow)
            installFrequencyDisplayUnitToggle(currentFrequencyField, currentFrequencyLabelView, currentFrequencyRow)
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "Memory Bank",
                    readOnlyField(if (disconnectedLocked) "" else frequencyPresentation.currentBankId?.label ?: "<not inferred>"),
                ),
            )
            val externalBatteryControlField =
                if (disconnectedLocked) {
                    readOnlyField("")
                } else if (snapshot?.capabilities?.supportsExternalBatteryControl == true) {
                    enumSpinner(
                        options = ExternalBatteryControlMode.entries.toList(),
                        selectedValue = loadedSettings.externalBatteryControlMode ?: ExternalBatteryControlMode.OFF,
                    ).also { batteryModeSpinner ->
                        wireImmediateSelectionSpinner(
                            spinner = batteryModeSpinner,
                            selectedValue = loadedSettings.externalBatteryControlMode ?: ExternalBatteryControlMode.OFF,
                        ) { selectedMode ->
                            runExternalBatteryControlSubmitOrPreview(selectedMode)
                        }
                    }
                } else {
                    readOnlyField(loadedSettings.externalBatteryControlMode?.uiLabel.orUnknown())
                }
            deviceSettingsCard.addView(
                if (deviceDataVisible) {
                    stackedLabeledRow(
                        "Ext. Bat. Ctrl",
                        externalBatteryControlField,
                    )
                } else {
                    compactLabeledRow(
                        "Ext. Bat. Ctrl",
                        externalBatteryControlField,
                    )
                },
            )
            if (loadedSettings.externalBatteryControlMode == ExternalBatteryControlMode.CHARGE_ONLY) {
                deviceSettingsCard.addView(compactAlertRow("Transmitter Disabled"))
            }
            deviceSettingsCard.addView(
                compactLabeledRow(
                    "Low Bat. Thresh.",
                    if (disconnectedLocked) {
                        readOnlyField("")
                    } else if (snapshot?.capabilities?.supportsExternalBatteryControl == true) {
                        enumSpinner(
                            options = batteryThresholdOptions(),
                            selectedValue = loadedSettings.lowBatteryThresholdVolts?.let { "%.1f V".format(it) } ?: batteryThresholdOptions().first(),
                        ).also { batteryThresholdSpinner ->
                            wireImmediateSelectionSpinner(
                                spinner = batteryThresholdSpinner,
                                selectedValue = loadedSettings.lowBatteryThresholdVolts?.let { "%.1f V".format(it) } ?: batteryThresholdOptions().first(),
                            ) { selectedThreshold ->
                                runLowBatteryThresholdSubmitOrPreview(selectedThreshold)
                            }
                        }
                    } else {
                        readOnlyField(loadedSettings.lowBatteryThresholdVolts?.let { "%.1f V".format(it) }.orUnknown())
                    },
                    labelWidthDp = 132,
                ),
            )
        }

        timedEventCard.addView(sectionTitle("Timed Event Settings", textColor = CLONE_THEME_BLUE))
        uiState.timeWorkflowNotice?.let { notice ->
            timedEventCard.addView(calloutView(notice))
        }
        if (!isArducon) {
            timedEventCard.addView(compactLabeledRow("Event Type", eventTypeChooserButton))
        }
        val stationIdEditor =
            EditText(this).apply {
                hint = "Station ID"
                inputType = InputType.TYPE_CLASS_TEXT
                setSingleLine()
                setText(timedEventSettings.stationId)
                layoutParams =
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                        val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                        this.bottomMargin = bottomMargin
                    }
            }
        configureCommitTextEditor(stationIdEditor) {
            runStationIdSubmitOrPreview(stationIdEditor.text.toString())
        }
        installTimedEventSettingsTextEditGuard(stationIdEditor)
        timedEventCard.addView(compactLabeledRow("Station ID", stationIdEditor))
        if (timedEventUnavailable || !idCodeSpeedEditingSupported) {
            timedEventCard.addView(compactLabeledRow("ID Speed", readOnlyField("")))
        } else {
            val idSpeedSpinner =
                integerSpinner(
                    values = 5..20,
                    selectedValue = timedEventSettings.idCodeSpeedWpm,
                )
            installTimedEventSettingsPickerOpenGuard(idSpeedSpinner)
            timedEventCard.addView(compactLabeledRow("ID Speed", idSpeedSpinner))
            wireImmediateIntSpinner(idSpeedSpinner, selectedValue = timedEventSettings.idCodeSpeedWpm) { selectedValue ->
                runIdSpeedSubmitOrPreview(selectedValue)
            }
        }
        if (isArducon) {
            val amToneField =
                if (timedEventUnavailable || snapshot?.capabilities?.supportsAmToneEditing != true) {
                    readOnlyField("")
                } else {
                    val selectedAmTone = formatAmToneSetting(timedEventSettings.amToneFrequency)
                    enumSpinner(
                        options = amToneOptions(),
                        selectedValue = selectedAmTone,
                    ).also { amToneSpinner ->
                        installTimedEventSettingsPickerOpenGuard(amToneSpinner)
                        wireImmediateSelectionSpinner(amToneSpinner, selectedAmTone) { selectedValue ->
                            runAmToneSubmitOrPreview(parseAmToneSetting(selectedValue))
                        }
                    }
                }
            timedEventCard.addView(compactLabeledRow("AM Tone", amToneField))
        }
        if (!isArducon && timedPatternSpeedInTimedEvent) {
            if (timedEventUnavailable) {
                timedEventCard.addView(compactLabeledRow("Pattern Speed", readOnlyField("")))
            } else {
                val timedPatternSpeedSpinner =
                    integerSpinner(
                        values = 5..20,
                        selectedValue = timedEventSettings.patternCodeSpeedWpm,
                    )
                installTimedEventSettingsPickerOpenGuard(timedPatternSpeedSpinner)
                timedEventCard.addView(compactLabeledRow("Pattern Speed", timedPatternSpeedSpinner))
                wireImmediateIntSpinner(
                    timedPatternSpeedSpinner,
                    selectedValue = timedEventSettings.patternCodeSpeedWpm,
                ) { selectedValue ->
                    runPatternSpeedSubmitOrPreview(selectedValue, guardCloneTemplate = true)
                }
            }
        }

        val schedulingCurrentTimeCompact = displayedDeviceTimeCompactForUi() ?: timedEventSettings.currentTimeCompact
        val schedulingFieldsEditable = JvmTimeSupport.areSchedulingFieldsEditable(schedulingCurrentTimeCompact)
        val allowPastStart = PastStartSchedule.supported(snapshot)
        val canEditRunningSchedule = allowPastStart && PastStartSchedule.hasRemainingSchedule(
            timedEventSettings.copy(currentTimeCompact = schedulingCurrentTimeCompact),
        )

        lateinit var startTimeField: EditText
        lateinit var finishTimeField: EditText
        startTimeField =
            if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.RELATIVE) {
                val initialSelection =
                    relativeEditorSelectionForStart(
                        baseCompact = displayedDeviceTimeCompactForUi(),
                        targetCompact = timedEventSettings.startTimeCompact,
                    )
                pickerField(
                    text = formatRelativeTimeSelection(initialSelection),
                    hint = "Start Time",
                    textSizeSp = timestampFieldTextSizeSp(),
                    actionLabel = "Start Time",
                    isEnabledForInteraction = schedulingFieldsEditable,
                    guardCloneTemplate = true,
                ) {
                    showRelativeTimePickerDialog(
                        title = "Relative Start Time",
                        initialSelection = initialSelection,
                    ) { selection ->
                        val proposedStartTimeCompact = JvmTimeSupport.relativeTargetTimeCompact(
                            baseCompact = displayedDeviceTimeCompactForUi(),
                            hours = selection.hours,
                            minutes = selection.minutes,
                            useTopOfHour = selection.useTopOfHour,
                        )
                        chooseStartTimeFinishAdjustmentDuration(
                            currentStartTimeCompact = timedEventSettings.startTimeCompact,
                            currentFinishTimeCompact = timedEventSettings.finishTimeCompact,
                            proposedStartTimeCompact = proposedStartTimeCompact,
                            onCancel = {
                                relativeStartDisplaySelectionOverride = null
                                startTimeField.setText(formatRelativeTimeSelection(initialSelection))
                            },
                        ) { choice ->
                            if (choice.disablesEvent) {
                                clearRelativeScheduleDisplayOverrides()
                                runDisableEventViaStartTimeCommandOrPreview()
                                return@chooseStartTimeFinishAdjustmentDuration
                            }
                            val chosenDuration = choice.duration ?: return@chooseStartTimeFinishAdjustmentDuration
                            chooseScheduleChangeDurationResolution(
                                currentDaysToRun = timedEventSettings.daysToRun,
                                proposedDuration = chosenDuration,
                                onCancel = {
                                    relativeStartDisplaySelectionOverride = null
                                    startTimeField.setText(formatRelativeTimeSelection(initialSelection))
                                },
                            ) { requestedDaysToRun, effectiveDuration ->
                                val resolvedDuration = effectiveDuration ?: chosenDuration
                                val finishSelection = relativeTimeSelectionForDuration(resolvedDuration)
                                relativeStartDisplaySelectionOverride = selection
                                relativeFinishDisplaySelectionOverride = finishSelection
                                val formattedSelection = formatRelativeTimeSelection(selection)
                                startTimeField.setText(formattedSelection)
                                runTimedEventSettingsChangeWithCloneTemplateGuard {
                                    if (isPreviewModeActive()) {
                                        val baseCompact = displayedDeviceTimeCompactForUi()
                                        val previewStartCompact =
                                            JvmTimeSupport.relativeTargetTimeCompact(
                                                baseCompact = baseCompact,
                                                hours = selection.hours,
                                                minutes = selection.minutes,
                                                useTopOfHour = selection.useTopOfHour,
                                            )
                                        updatePreviewSettings { settings ->
                                            settings.copy(
                                                startTimeCompact = previewStartCompact,
                                                finishTimeCompact =
                                                    previewStartCompact?.let {
                                                        JvmTimeSupport.finishTimeCompactFromStart(it, resolvedDuration)
                                                    },
                                                daysToRun = requestedDaysToRun,
                                            )
                                        }
                                    } else {
                                        AndroidSessionController.runRelativeStartTimeSubmit(
                                            context = applicationContext,
                                            offsetCommand = formatRelativeTimeCommand(selection),
                                            finishOffsetCommand = JvmTimeSupport.formatRelativeDurationCommand(resolvedDuration),
                                            preservedDaysToRun = requestedDaysToRun,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                pickerField(
                    text = JvmTimeSupport.formatCompactTimestamp(timedEventSettings.startTimeCompact),
                    hint = "Start Time",
                    textSizeSp = timestampFieldTextSizeSp(),
                    actionLabel = "Start Time",
                    isEnabledForInteraction = schedulingFieldsEditable,
                    guardCloneTemplate = true,
                ) {
                    val originalStartTimeText =
                        JvmTimeSupport.formatCompactTimestamp(timedEventSettings.startTimeCompact)
                    pickValidatedStartTime(
                        initialValue = startTimeField.text.toString(),
                        currentTimeCompact = schedulingCurrentTimeCompact,
                        allowPastStart = allowPastStart,
                        onCanceled = {
                            startTimeField.setText(originalStartTimeText)
                        },
                        onAdjustedToMinimum = { adjustedDisplay ->
                            startTimeField.setText(adjustedDisplay)
                        },
                    ) { normalizedStartTime ->
                        val formattedTimestamp = JvmTimeSupport.formatCompactTimestamp(normalizedStartTime)
                        val currentDurationFinishTime =
                            currentFinishTimeCompactForStartAdjustment(
                                editorText = finishTimeField.text.toString(),
                                originalFinishTimeCompact = timedEventSettings.finishTimeCompact,
                            )
                        chooseStartTimeFinishAdjustmentDuration(
                            currentStartTimeCompact = timedEventSettings.startTimeCompact,
                            currentFinishTimeCompact = currentDurationFinishTime,
                            proposedStartTimeCompact = normalizedStartTime,
                            onCancel = {
                                startTimeField.setText(originalStartTimeText)
                            },
                        ) { choice ->
                            if (choice.disablesEvent) {
                                clearRelativeScheduleDisplayOverrides()
                                runDisableEventViaStartTimeCommandOrPreview()
                                return@chooseStartTimeFinishAdjustmentDuration
                            }
                            val chosenDuration = choice.duration ?: return@chooseStartTimeFinishAdjustmentDuration
                            chooseScheduleChangeDurationResolution(
                                currentDaysToRun = timedEventSettings.daysToRun,
                                proposedDuration = chosenDuration,
                                onCancel = {
                                    startTimeField.setText(originalStartTimeText)
                                },
                            ) { requestedDaysToRun, effectiveDuration ->
                                clearRelativeScheduleDisplayOverrides()
                                startTimeField.setText(formattedTimestamp)
                                runStartTimeSubmitOrPreview(
                                    startTimeInput = formattedTimestamp,
                                    requestedFinishTimeInput = JvmTimeSupport.finishTimeCompactFromStart(
                                        normalizedStartTime,
                                        effectiveDuration ?: chosenDuration,
                                    ),
                                    requestedDaysToRun = requestedDaysToRun,
                                )
                            }
                        }
                    }
                }
            }
        var startTimeLabelView: TextView? = null
        var absoluteStartField: TextView? = null
        val startTimeRow =
            if (deviceDataVisible) {
                stackedLabeledRow(
                    "Start Time",
                    startTimeField,
                    captureLabelView = { startTimeLabelView = it },
                )
            } else {
                compactLabeledRow(
                    "Start Time",
                    startTimeField,
                    captureLabelView = { startTimeLabelView = it },
                )
            }
        timedEventCard.addView(startTimeRow)
        startTimeLabelView?.alpha = if (schedulingFieldsEditable) 1f else 0.55f
        startTimeLabelView?.forwardTapsToPicker(startTimeField, enabled = schedulingFieldsEditable)
        startTimeRow.forwardTapsToPicker(startTimeField, enabled = schedulingFieldsEditable)
        if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.RELATIVE) {
            absoluteStartField =
                readOnlyField(
                    JvmTimeSupport.formatCompactTimestamp(timedEventSettings.startTimeCompact),
                    textSizeSp = 13f,
                    singleLine = true,
                )
            val absoluteStartRow =
                compactLabeledRow(
                    "Start",
                    absoluteStartField,
                )
            timedEventCard.addView(absoluteStartRow)
        }
        val finishTimeEditable =
            schedulingFieldsEditable &&
                (canEditRunningSchedule || JvmTimeSupport.isFinishTimeEditable(
                    startTimeCompact = timedEventSettings.startTimeCompact,
                    currentTimeCompact = schedulingCurrentTimeCompact,
                ))

        finishTimeField =
            if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.RELATIVE) {
                val initialSelection =
                    relativeEditorSelectionForFinish(
                        startTimeCompact = timedEventSettings.startTimeCompact,
                        finishTimeCompact = timedEventSettings.finishTimeCompact,
                    )
                pickerField(
                    text = formatRelativeTimeSelection(initialSelection),
                    hint = "Finish Time",
                    textSizeSp = timestampFieldTextSizeSp(),
                    actionLabel = "Finish Time",
                    isEnabledForInteraction = finishTimeEditable,
                    guardCloneTemplate = true,
                ) {
                    showRelativeTimePickerDialog(
                        title = "Relative Finish Time",
                        initialSelection = initialSelection,
                    ) { selection ->
                        val proposedFinishTimeCompact = JvmTimeSupport.relativeTargetTimeCompact(
                            baseCompact = timedEventSettings.startTimeCompact,
                            hours = selection.hours,
                            minutes = selection.minutes,
                            useTopOfHour = selection.useTopOfHour,
                        )
                        val proposedDuration = JvmTimeSupport.validEventDuration(
                            timedEventSettings.startTimeCompact,
                            proposedFinishTimeCompact,
                        )
                        chooseScheduleChangeDurationResolution(
                            currentDaysToRun = timedEventSettings.daysToRun,
                            proposedDuration = proposedDuration,
                            onCancel = {
                                relativeFinishDisplaySelectionOverride = null
                                finishTimeField.setText(formatRelativeTimeSelection(initialSelection))
                            },
                        ) { requestedDaysToRun, effectiveDuration ->
                            val effectiveSelection = if (effectiveDuration != null && effectiveDuration != proposedDuration) {
                                relativeTimeSelectionForDuration(effectiveDuration)
                            } else {
                                selection
                            }
                            relativeFinishDisplaySelectionOverride = effectiveSelection
                            val formattedSelection = formatRelativeTimeSelection(effectiveSelection)
                            finishTimeField.setText(formattedSelection)
                            val effectiveFinishCompact =
                                JvmTimeSupport.relativeTargetTimeCompact(
                                    baseCompact = timedEventSettings.startTimeCompact,
                                    hours = effectiveSelection.hours,
                                    minutes = effectiveSelection.minutes,
                                    useTopOfHour = effectiveSelection.useTopOfHour,
                                )
                            runTimedEventSettingsChangeWithCloneTemplateGuard {
                                if (isPreviewModeActive()) {
                                    updatePreviewSettings { settings ->
                                        settings.copy(
                                            finishTimeCompact = effectiveFinishCompact,
                                            daysToRun = requestedDaysToRun,
                                        )
                                    }
                                } else if (canEditRunningSchedule && effectiveFinishCompact != null) {
                                    // Resolve the relative choice against the original first-day anchor.
                                    runFinishTimeSubmitOrPreviewAllowed(effectiveFinishCompact, requestedDaysToRun)
                                } else {
                                    AndroidSessionController.runRelativeFinishTimeSubmit(
                                        context = applicationContext,
                                        offsetCommand = formatRelativeTimeCommand(effectiveSelection),
                                        preservedDaysToRun = requestedDaysToRun,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                pickerField(
                    text = JvmTimeSupport.formatCompactTimestamp(timedEventSettings.finishTimeCompact),
                    hint = "Finish Time",
                    textSizeSp = timestampFieldTextSizeSp(),
                    actionLabel = "Finish Time",
                    isEnabledForInteraction = finishTimeEditable,
                    guardCloneTemplate = true,
                ) {
                    pickDateTime(initialValue = finishTimeField.text.toString()) { selected ->
                        val selectedFinishCompact = JvmTimeSupport.formatCompactTimestamp(selected)
                        val proposedDuration = JvmTimeSupport.validEventDuration(
                            timedEventSettings.startTimeCompact,
                            selectedFinishCompact,
                        )
                        chooseScheduleChangeDurationResolution(
                            currentDaysToRun = timedEventSettings.daysToRun,
                            proposedDuration = proposedDuration,
                            onCancel = {
                                finishTimeField.setText(
                                    JvmTimeSupport.formatCompactTimestamp(timedEventSettings.finishTimeCompact),
                                )
                            },
                        ) { requestedDaysToRun, effectiveDuration ->
                            clearRelativeScheduleDisplayOverrides()
                            val finalFinishTimeInput = if (effectiveDuration?.takeIf { it != proposedDuration } != null) {
                                val startTimeCompact = timedEventSettings.startTimeCompact ?: return@chooseScheduleChangeDurationResolution
                                JvmTimeSupport.finishTimeCompactFromStart(startTimeCompact, effectiveDuration)
                            } else {
                                selectedFinishCompact
                            }
                            finishTimeField.setText(JvmTimeSupport.formatCompactTimestamp(finalFinishTimeInput))
                            runFinishTimeSubmitOrPreview(
                                finishTimeInput = finalFinishTimeInput,
                                requestedDaysToRun = requestedDaysToRun,
                            )
                        }
                    }
                }
        }
        var finishTimeLabelView: TextView? = null
        var absoluteFinishField: TextView? = null
        val finishTimeRow =
            if (deviceDataVisible) {
                stackedLabeledRow(
                    "Finish Time",
                    finishTimeField,
                    captureLabelView = { finishTimeLabelView = it },
                )
            } else {
                compactLabeledRow(
                    "Finish Time",
                    finishTimeField,
                    captureLabelView = { finishTimeLabelView = it },
                )
            }
        timedEventCard.addView(finishTimeRow)
        finishTimeLabelView?.apply {
            alpha = if (finishTimeEditable) 1f else 0.55f
        }
        finishTimeLabelView?.forwardTapsToPicker(finishTimeField, enabled = finishTimeEditable)
        finishTimeRow.forwardTapsToPicker(finishTimeField, enabled = finishTimeEditable)
        if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.RELATIVE) {
            absoluteFinishField =
                readOnlyField(
                    JvmTimeSupport.formatCompactTimestamp(timedEventSettings.finishTimeCompact),
                    textSizeSp = 13f,
                    singleLine = true,
                )
            val absoluteFinishRow =
                compactLabeledRow(
                    "Finish",
                    absoluteFinishField,
                )
            timedEventCard.addView(absoluteFinishRow)
        }
        val eventStatusField =
            readOnlyField(
                if (uiState.scheduleDerivedDataPending) "Updating..." else derivedEventStatus,
                textSizeSp = 13f,
                maxLines = 2,
            )
        eventStatusDisplayField = eventStatusField
        timedEventCard.addView(
            if (deviceDataVisible) {
                stackedLabeledRow(
                    "Event Status",
                    eventStatusField,
                )
            } else {
                compactLabeledRow(
                    "Event Status",
                    eventStatusField,
                    labelWidthDp = 108,
                )
            },
        )
        if (!derivedEventStatus.equals("Disabled", ignoreCase = true)) {
            timedEventCard.addView(
                rowButton("Disable Event") {
                    runDisableEventViaStartTimeCommandOrPreview()
                }.apply {
                    isEnabled = schedulingFieldsEditable
                    isClickable = schedulingFieldsEditable
                    alpha = if (schedulingFieldsEditable) 1f else 0.55f
                },
            )
        }
        val lastsField =
            pickerField(
                text = durationSummary,
                hint = "Duration",
                textSizeSp = timestampFieldTextSizeSp(),
                actionLabel = "Duration",
                isEnabledForInteraction = schedulingFieldsEditable,
                guardCloneTemplate = true,
            ) {
                showLastsDurationDialog(
                    initialDuration =
                        JvmTimeSupport.validEventDuration(
                            timedEventSettings.startTimeCompact,
                            timedEventSettings.finishTimeCompact,
                        ) ?: Duration.ofMinutes(defaultEventLengthMinutes.toLong()),
                ) { selectedDuration ->
                    clearRelativeScheduleDisplayOverrides()
                    chooseScheduleChangeDurationResolution(
                        currentDaysToRun = timedEventSettings.daysToRun,
                        proposedDuration = selectedDuration,
                        onCancel = {},
                    ) { requestedDaysToRun, duration ->
                        runEventDurationSubmitOrPreview(
                            requestedDuration = duration ?: selectedDuration,
                            requestedDaysToRun = requestedDaysToRun,
                        )
                    }
                }
            }.apply {
                if (durationDiffersFromDefault) {
                    setTextColor(warningColor)
                }
            }
        var lastsLabelView: TextView? = null
        timedEventCard.addView(
            compactLabeledRow(
                "Duration",
                lastsField,
                captureLabelView = { labelView ->
                    lastsLabelView = labelView
                },
            ),
        )
        lastsLabelView?.setTextColor(if (durationDiffersFromDefault) warningColor else normalLabelColor)
        lastsLabelView?.alpha = if (schedulingFieldsEditable) 1f else 0.55f
        lastsLabelView?.setOnClickListener(if (schedulingFieldsEditable) {
            View.OnClickListener { lastsField.performClick() }
        } else {
            null
        })
        if (schedulingFieldsEditable) {
            lastsLabelView?.installTapOnlyClick()
        }

        val daysToRunSpinner =
            integerSpinner(
                values = DaysToRunSupport.minimum..DaysToRunSupport.maximum,
                selectedValue = timedEventSettings.daysToRun,
            ).apply {
                isEnabled = schedulingFieldsEditable
                isClickable = schedulingFieldsEditable
                alpha = if (schedulingFieldsEditable) 1f else 0.55f
            }
        installTimedEventSettingsPickerOpenGuard(daysToRunSpinner)
        var daysToRunLabelView: TextView? = null
        val daysRowField =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                daysToRunSpinner.layoutParams =
                    LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                        val endMargin = (8 * resources.displayMetrics.density).toInt()
                        marginEnd = endMargin
                    }
                addView(daysToRunSpinner)
                val daysRemainingView =
                    TextView(this@MainActivity).apply {
                        text =
                            if (uiState.scheduleDerivedDataPending) {
                                "(updating...)"
                            } else {
                                daysRemainingSummary
                                    .replace("Remaining", "remain")
                                    .replace("remaining", "remain")
                            }
                        textSize = 13f
                        setTextColor("#1F2937".toColorInt())
                        visibility =
                            if (uiState.scheduleDerivedDataPending || daysRemainingSummary.isNotBlank()) {
                                View.VISIBLE
                            } else {
                                View.GONE
                            }
                    }
                daysRemainingSummaryView = daysRemainingView
                addView(daysRemainingView)
            }
        if (daysToRunSupported) {
            timedEventCard.addView(
                compactLabeledRow(
                    "Days To Run",
                    daysRowField,
                    captureLabelView = { daysToRunLabelView = it },
                ),
            )
        }
        if (!timedEventUnavailable) {
            timedEventCard.addView(sectionBody(
                if (uiState.scheduleDerivedDataPending) "Schedule: updating..."
                else SchedulePresentation.scheduleLines(timedEventSettings).joinToString("\n"),
            ))
        }
        if (advancedModeEnabled) loadedStatus?.let { status ->
            deviceSettingsCard.addView(sectionBody("Session history\n" + JvmTimeSupport.describeSessionHistory(status.sessionHistory)))
            deviceSettingsCard.addView(Button(this).apply {
                text = getString(R.string.view_history_details)
                setOnClickListener {
                    showLargeTextDialog("Transmitter run history", JvmTimeSupport.describeSessionHistoryDetails(status.sessionHistory))
                }
            })
        }
        daysToRunLabelView?.alpha = if (schedulingFieldsEditable) 1f else 0.55f
        wireImmediateIntSpinner(daysToRunSpinner, selectedValue = timedEventSettings.daysToRun) { selectedValue ->
            val currentDuration = JvmTimeSupport.validEventDuration(
                timedEventSettings.startTimeCompact,
                timedEventSettings.finishTimeCompact,
            )
            chooseMultiDayDurationGuardHandling(
                options = ScheduleDurationGuardSupport.planForDirectDaysToRunChange(
                    selectedDaysToRun = selectedValue,
                    currentDuration = currentDuration,
                ),
                onCancel = {
                    daysToRunSpinner.setSelection(
                        (timedEventSettings.daysToRun - DaysToRunSupport.minimum)
                            .coerceIn(0, DaysToRunSupport.maximum - DaysToRunSupport.minimum),
                    )
                },
            ) { option ->
                val resolution = ScheduleDurationGuardSupport.resolveDirectDaysToRunChange(
                    selectedDaysToRun = selectedValue,
                    currentDuration = currentDuration,
                    selectedOption = option,
                )
                when (option?.choice) {
                    MultiDayDurationGuardChoice.SHORTEN_DURATION -> {
                        clearRelativeScheduleDisplayOverrides()
                        val startTimeCompact = timedEventSettings.startTimeCompact ?: return@chooseMultiDayDurationGuardHandling
                        runDaysToRunSubmitOrPreview(
                            daysToRun = resolution.resultingDaysToRun,
                            requestedFinishTimeInput = JvmTimeSupport.finishTimeCompactFromStart(
                                startTimeCompact,
                                resolution.resultingDuration ?: return@chooseMultiDayDurationGuardHandling,
                            ),
                        )
                    }
                    MultiDayDurationGuardChoice.SET_DAYS_TO_ONE -> {
                        runDaysToRunSubmitOrPreview(daysToRun = resolution.resultingDaysToRun)
                    }
                    null -> {
                        runDaysToRunSubmitOrPreview(daysToRun = resolution.resultingDaysToRun)
                    }
                }
            }
        }

        if (!isArducon) {
            if (timedEventUnavailable) {
                timedEventCard.addView(compactLabeledRow("Frequency 1", readOnlyField("")))
            } else {
                addFrequencyControl(
                    card = timedEventCard,
                    label = "Frequency 1",
                    selectedFrequencyHz = timedEventSettings.lowFrequencyHz,
                    guardCloneTemplate = true,
                ) { selectedFrequencyHz ->
                    runFrequencyBankSubmitOrPreview(bankId = FrequencyBankId.ONE, frequencyHz = selectedFrequencyHz)
                }
            }
            if (frequencyVisibility.showFrequency2) {
                if (timedEventUnavailable) {
                    timedEventCard.addView(compactLabeledRow("Frequency 2", readOnlyField("")))
                } else {
                    addFrequencyControl(
                        card = timedEventCard,
                        label = "Frequency 2",
                        selectedFrequencyHz = timedEventSettings.mediumFrequencyHz,
                        guardCloneTemplate = true,
                    ) { selectedFrequencyHz ->
                        runFrequencyBankSubmitOrPreview(bankId = FrequencyBankId.TWO, frequencyHz = selectedFrequencyHz)
                    }
                }
            }
            if (frequencyVisibility.showFrequency3) {
                if (timedEventUnavailable) {
                    timedEventCard.addView(compactLabeledRow("Frequency 3", readOnlyField("")))
                } else {
                    addFrequencyControl(
                        card = timedEventCard,
                        label = "Frequency 3",
                        selectedFrequencyHz = timedEventSettings.highFrequencyHz,
                        guardCloneTemplate = true,
                    ) { selectedFrequencyHz ->
                        runFrequencyBankSubmitOrPreview(bankId = FrequencyBankId.THREE, frequencyHz = selectedFrequencyHz)
                    }
                }
            }
            if (frequencyVisibility.showFrequencyB) {
                if (timedEventUnavailable) {
                    timedEventCard.addView(compactLabeledRow("Frequency B", readOnlyField("")))
                } else {
                    addFrequencyControl(
                        card = timedEventCard,
                        label = "Frequency B",
                        selectedFrequencyHz = timedEventSettings.beaconFrequencyHz,
                        guardCloneTemplate = true,
                    ) { selectedFrequencyHz ->
                        runFrequencyBankSubmitOrPreview(bankId = FrequencyBankId.BEACON, frequencyHz = selectedFrequencyHz)
                    }
                }
            }
        }

        val temperatureReadbackSupported = snapshot?.capabilities?.supportsTemperatureReadback == true
        val extendedTemperatureReadbackSupported = snapshot?.capabilities?.supportsExtendedTemperatureReadback == true
        deviceDataCard.addView(sectionTitle("$connectedProductLabel Data"))
        if (!isArducon) {
            deviceDataCard.addView(
                compactLabeledRow(
                    "Internal Battery",
                    readOnlyField(loadedStatus?.internalBatteryVolts?.let { "$it V" }.orUnknown()),
                    labelWidthDp = 128,
                ),
            )
        }
        deviceDataCard.addView(
            compactLabeledRow(
                "External Battery",
                readOnlyField(loadedStatus?.externalBatteryVolts?.let { "$it V" }.orUnknown()),
                labelWidthDp = 128,
            ),
        )
        val maximumEverTemperatureField = readOnlyField(formatTemperatureForDeviceData(loadedStatus?.maximumEverTemperatureC, extendedTemperatureReadbackSupported))
        var maximumEverTemperatureLabelView: TextView? = null
        deviceDataCard.addView(
            compactLabeledRow(
                "Maximum Ever Temperature",
                maximumEverTemperatureField,
                labelWidthDp = 132,
                captureLabelView = { maximumEverTemperatureLabelView = it },
            ),
        )
        if (extendedTemperatureReadbackSupported) {
            applyTemperatureRowAppearance(maximumEverTemperatureLabelView, maximumEverTemperatureField, loadedStatus?.maximumEverTemperatureC)
        }
        val maximumTemperatureField = readOnlyField(formatTemperatureForDeviceData(loadedStatus?.maximumTemperatureC, temperatureReadbackSupported))
        var maximumTemperatureLabelView: TextView? = null
        deviceDataCard.addView(
            compactLabeledRow(
                "Maximum Temperature",
                maximumTemperatureField,
                labelWidthDp = 132,
                captureLabelView = { maximumTemperatureLabelView = it },
            ),
        )
        if (temperatureReadbackSupported) {
            applyTemperatureRowAppearance(maximumTemperatureLabelView, maximumTemperatureField, loadedStatus?.maximumTemperatureC)
        }
        val currentTemperatureField = readOnlyField(formatTemperatureForDeviceData(loadedStatus?.temperatureC, temperatureReadbackSupported))
        var currentTemperatureLabelView: TextView? = null
        val currentTemperatureRow =
            compactLabeledRow(
                "Current Temperature",
                currentTemperatureField,
                labelWidthDp = 132,
                captureLabelView = { currentTemperatureLabelView = it },
            )
        deviceDataCard.addView(currentTemperatureRow)
        if (temperatureReadbackSupported) {
            applyTemperatureRowAppearance(currentTemperatureLabelView, currentTemperatureField, loadedStatus?.temperatureC)
        }
        if (!isArducon) {
            val minimumTemperatureField = readOnlyField(formatTemperatureForDeviceData(loadedStatus?.minimumTemperatureC, temperatureReadbackSupported))
            var minimumTemperatureLabelView: TextView? = null
            deviceDataCard.addView(
                compactLabeledRow(
                    "Minimum Temperature",
                    minimumTemperatureField,
                    labelWidthDp = 132,
                    captureLabelView = { minimumTemperatureLabelView = it },
                ),
            )
            if (temperatureReadbackSupported) {
                applyTemperatureRowAppearance(minimumTemperatureLabelView, minimumTemperatureField, loadedStatus?.minimumTemperatureC)
            }
        }
        val thermalThresholdText =
            if (snapshot?.capabilities?.supportsThermalShutdownMode == true) {
                when (loadedStatus?.thermalShutdownEnabled) {
                    true -> "Enabled at " + formatTemperatureForDeviceData(
                        loadedStatus.thermalShutdownThresholdC,
                        extendedTemperatureReadbackSupported,
                    )
                    false -> "Disabled"
                    null -> "Not read"
                }
            } else {
                formatTemperatureForDeviceData(loadedStatus?.thermalShutdownThresholdC, extendedTemperatureReadbackSupported)
            }
        val thermalThresholdField =
            if (advancedModeEnabled && extendedTemperatureReadbackSupported) {
                pickerField(
                    text = thermalThresholdText,
                    hint = "Thermal Shutdown Threshold",
                    actionLabel = "Thermal Shutdown Threshold",
                ) {
                    showThermalShutdownThresholdDialog(
                        loadedStatus?.thermalShutdownThresholdC,
                        loadedStatus?.thermalShutdownEnabled,
                        snapshot.info.productName,
                        snapshot.capabilities.supportsThermalShutdownMode,
                    )
                }
            } else {
                readOnlyField(thermalThresholdText)
            }
        var thermalThresholdLabelView: TextView? = null
        val thermalThresholdRow =
            compactLabeledRow(
                "Thermal Shutdown Threshold",
                thermalThresholdField,
                labelWidthDp = 132,
                captureLabelView = { thermalThresholdLabelView = it },
            )
        if (advancedModeEnabled && extendedTemperatureReadbackSupported) {
            val clickListener =
                View.OnClickListener {
                    showThermalShutdownThresholdDialog(
                        loadedStatus?.thermalShutdownThresholdC,
                        loadedStatus?.thermalShutdownEnabled,
                        snapshot.info.productName,
                        snapshot.capabilities.supportsThermalShutdownMode,
                    )
                }
            thermalThresholdLabelView?.setOnClickListener(clickListener)
            thermalThresholdRow.setOnClickListener(clickListener)
        }
        deviceDataCard.addView(
            thermalThresholdRow,
        )
        if (isArducon) {
            val temperatureCalibrationText = TemperatureCalibrationSupport.format(loadedSettings.temperatureCalibration)
            val temperatureCalibrationEditable =
                advancedModeEnabled &&
                    snapshot?.capabilities?.supportsTemperatureCalibrationEditing == true
            val temperatureCalibrationField =
                if (temperatureCalibrationEditable) {
                    pickerField(
                        text = temperatureCalibrationText,
                        hint = "Temperature Calibration",
                        actionLabel = "Temperature Calibration",
                    ) {
                        showTemperatureCalibrationDialog(loadedSettings.temperatureCalibration)
                    }
                } else {
                    readOnlyField(temperatureCalibrationText)
                }
            var temperatureCalibrationLabelView: TextView? = null
            val temperatureCalibrationRow =
                compactLabeledRow(
                    "Temperature Calibration",
                    temperatureCalibrationField,
                    labelWidthDp = 132,
                    captureLabelView = { temperatureCalibrationLabelView = it },
                )
            if (temperatureCalibrationEditable) {
                val clickListener = View.OnClickListener {
                    showTemperatureCalibrationDialog(loadedSettings.temperatureCalibration)
                }
                temperatureCalibrationLabelView?.setOnClickListener(clickListener)
                temperatureCalibrationRow.setOnClickListener(clickListener)
            }
            deviceDataCard.addView(temperatureCalibrationRow)
        }
        installTemperatureDisplayUnitToggle(currentTemperatureField, currentTemperatureLabelView, currentTemperatureRow)
        if (!isArducon) {
            deviceDataCard.addView(
                compactLabeledRow(
                    "RF Frequency Calibration",
                    readOnlyField(
                        RfFrequencyCalibrationSupport.format(
                            correctionPpb = loadedInfo?.rfFrequencyCalibrationPpb,
                            operatingFrequencyHz = loadedSettings.defaultFrequencyHz,
                            supported = snapshot?.capabilities?.supportsRfFrequencyCalibrationReadback == true,
                        ),
                    ),
                    labelWidthDp = 132,
                ),
            )
        }
        deviceDataCard.addView(
            compactLabeledRow(
                "Version",
                readOnlyField(formatReportedVersion(loadedInfo)),
            ),
        )

        if (deviceDataInOwnColumn) {
            mainRow.addView(weightedCard(deviceSettingsCard))
            mainRow.addView(weightedCard(timedEventCard))
            mainRow.addView(weightedCard(deviceDataCard))
        } else {
            val leftColumn =
                tabletColumn().apply {
                    addView(stackedCard(deviceSettingsCard, includeTopMargin = false))
                    if (deviceDataVisible) {
                        addView(stackedCard(deviceDataCard))
                    }
                }
            mainRow.addView(weightedCard(leftColumn))
            mainRow.addView(weightedCard(timedEventCard))
        }
        content.addView(mainRow)
        if (disconnectedLocked) {
            applyDisconnectedLockedState(
                roots = listOf(deviceSettingsCard, timedEventCard, deviceDataCard),
                enabledViews = setOf(foxRoleChooserButton, eventTypeChooserButton),
            )
        }

        if (developerDiagnosticsExpanded) {
            val diagnosticsCard = cardLayout()
            diagnosticsCard.addView(sectionTitle("Developer Diagnostics"))
            diagnosticsCard.addView(fieldLabel("Shared-Core Signals"))
            diagnosticsCard.addView(sectionBody("Editable fields: ${editableSettings.fields.size}"))
            diagnosticsCard.addView(sectionBody("Load commands: ${SignalSlingerReadPlan.defaultLoadCommands.size}"))
            diagnosticsCard.addView(fieldLabel("Latest Probe"))
            diagnosticsCard.addView(sectionBody(uiState.latestProbeSummary))
            diagnosticsCard.addView(fieldLabel("Loaded Device Snapshot"))
            diagnosticsCard.addView(sectionBody(renderLoadedSnapshot(loadedSessionViewState.state)))
            diagnosticsCard.addView(fieldLabel("Latest Submit"))
            diagnosticsCard.addView(sectionBody(uiState.latestSubmitSummary))
            diagnosticsCard.addView(fieldLabel("Recent Serial Trace"))
            diagnosticsCard.addView(
                sectionBody(
                    if (rawSerialVisible) {
                        renderTrace(loadedSessionViewState.traceEntries)
                    } else {
                        "Hidden by current View setting."
                    },
                ),
            )
            content.addView(diagnosticsCard)
        }
        updateDisplayedClockFields()
    }

    private fun disconnectedSessionViewState(): AndroidSessionViewState =
        AndroidSessionViewState(
            state =
                DeviceSessionState(
                    connectionState = ConnectionState.DISCONNECTED,
                    snapshot =
                        DeviceSnapshot(
                            status = DeviceStatus(connectionState = ConnectionState.DISCONNECTED),
                            settings = DeviceSettings.empty(),
                            capabilities = previewCapabilities(),
                        ),
                ),
            traceEntries = emptyList(),
        )

    private fun previewCapabilities(): DeviceCapabilities =
        DeviceCapabilities(
            supportsTemperatureReadback = true,
            supportsExtendedTemperatureReadback = true,
            supportsTemperatureCalibrationEditing = true,
            supportsExternalBatteryControl = true,
            supportsPatternEditing = true,
            supportsScheduling = true,
            supportsFrequencyProfiles = true,
        )

    private fun ensurePreviewSessionViewState(): AndroidSessionViewState {
        val current = previewSessionViewState
        if (current != null) {
            return current
        }
        return AndroidSessionViewState(
            state =
                DeviceSessionState(
                    connectionState = ConnectionState.DISCONNECTED,
                    snapshot =
                        DeviceSnapshot(
                            status = DeviceStatus(connectionState = ConnectionState.DISCONNECTED),
                            settings = DeviceSettings.empty(),
                            capabilities = previewCapabilities(),
                        ),
                    editableSettings = EditableDeviceSettings.fromDeviceSettings(DeviceSettings.empty()),
                ),
            traceEntries = emptyList(),
        ).also { previewSessionViewState = it }
    }

    private fun isPreviewModeActive(): Boolean =
        previewModeEnabled && AndroidSessionController.snapshotUiState().sessionViewState == null

    private fun updatePreviewSession(transform: (AndroidSessionViewState) -> AndroidSessionViewState) {
        previewSessionViewState = transform(ensurePreviewSessionViewState())
        renderContent()
    }

    private fun updatePreviewSettings(transform: (DeviceSettings) -> DeviceSettings) {
        updatePreviewSession { current ->
            val snapshot = current.state.snapshot ?: DeviceSnapshot(capabilities = previewCapabilities())
            val nextSettings = transform(snapshot.settings)
            current.copy(
                state =
                    current.state.copy(
                        snapshot =
                            snapshot.copy(
                                settings = nextSettings,
                                status = snapshot.status.copy(connectionState = ConnectionState.DISCONNECTED),
                                capabilities = previewCapabilities(),
                            ),
                        editableSettings = EditableDeviceSettings.fromDeviceSettings(nextSettings),
                    ),
            )
        }
    }

    private fun updatePreviewStatus(transform: (DeviceStatus) -> DeviceStatus) {
        updatePreviewSession { current ->
            val snapshot = current.state.snapshot ?: DeviceSnapshot(capabilities = previewCapabilities())
            current.copy(
                state =
                    current.state.copy(
                        snapshot =
                            snapshot.copy(
                                status = transform(snapshot.status).copy(connectionState = ConnectionState.DISCONNECTED),
                                capabilities = previewCapabilities(),
                            ),
                    ),
            )
        }
    }

    private fun resetPreviewUnlockSequence() {
        previewUnlockStep = 0
        previewUnlockStartedAtMillis = 0L
    }

    private fun handlePreviewUnlockTap(fieldKey: String): Boolean {
        if (previewModeEnabled || AndroidSessionController.snapshotUiState().sessionViewState != null) {
            return false
        }
        val now = System.currentTimeMillis()
        if (previewUnlockStep == 0 || now - previewUnlockStartedAtMillis > 3_000L) {
            previewUnlockStartedAtMillis = if (fieldKey == "fox") now else 0L
            previewUnlockStep = if (fieldKey == "fox") 1 else 0
            return true
        }
        when (previewUnlockStep) {
            1 -> {
                if (fieldKey == "event") {
                    previewUnlockStep = 2
                    return true
                }
            }
            2 -> {
                if (fieldKey == "fox" && now - previewUnlockStartedAtMillis <= 3_000L) {
                    previewModeEnabled = true
                    ensurePreviewSessionViewState()
                    resetPreviewUnlockSequence()
                    renderContent()
                    return true
                }
            }
        }
        previewUnlockStartedAtMillis = if (fieldKey == "fox") now else 0L
        previewUnlockStep = if (fieldKey == "fox") 1 else 0
        return true
    }

    private fun applyDisconnectedLockedState(
        roots: List<View>,
        enabledViews: Set<View>,
    ) {
        roots.forEach { root ->
            applyInteractionStateRecursively(root, enabledViews)
        }
    }

    private fun applyInteractionStateRecursively(
        view: View,
        enabledViews: Set<View>,
    ) {
        val keepEnabled = view in enabledViews
        when (view) {
            is Button -> {
                view.isEnabled = keepEnabled
                view.alpha = if (keepEnabled) 1f else 0.55f
            }
            is EditText -> {
                view.isEnabled = keepEnabled
                view.isClickable = keepEnabled
                view.alpha = if (keepEnabled) 1f else 0.55f
            }
            is Spinner -> {
                view.isEnabled = keepEnabled
                view.isClickable = keepEnabled
                view.alpha = if (keepEnabled) 1f else 0.55f
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                applyInteractionStateRecursively(view.getChildAt(index), enabledViews)
            }
        }
    }

    private fun displayedDeviceTimeCompactForUi(systemNow: LocalDateTime = LocalDateTime.now()): String? {
        return if (isPreviewModeActive()) {
            ensurePreviewSessionViewState().state.snapshot?.settings?.currentTimeCompact
        } else {
            AndroidSessionController.displayedDeviceTimeCompact(systemNow)
        }
    }

    private fun displayedDeviceTimeTextForUi(systemNow: LocalDateTime = LocalDateTime.now()): String {
        return displayedDeviceTimeCompactForUi(systemNow)?.let(JvmTimeSupport::formatCompactTimestamp).orEmpty()
    }

    private fun deviceTimeClockSkewMillisForUi(systemNow: LocalDateTime = LocalDateTime.now()): Long? {
        if (!isPreviewModeActive()) {
            return AndroidSessionController.currentClockSkewMillis(systemNow)
        }
        val displayedDeviceTime =
            displayedDeviceTimeCompactForUi(systemNow)
                ?.let(JvmTimeSupport::normalizeCurrentTimeCompactForDisplay)
                ?.let(JvmTimeSupport::parseCompactTimestamp)
                ?: return null
        return Duration.between(displayedDeviceTime, systemNow).toMillis()
    }

    private fun displayedDaysToRunRemainingSummaryForUi(systemNow: LocalDateTime = LocalDateTime.now()): String {
        if (isPreviewModeActive()) {
            val snapshot = ensurePreviewSessionViewState().state.snapshot ?: return ""
            return JvmTimeSupport.formatDaysToRunRemainingSummary(
                totalDaysToRun = snapshot.settings.daysToRun,
                daysToRunRemaining = snapshot.status.daysRemaining,
                currentTimeCompact = displayedDeviceTimeCompactForUi(systemNow),
                startTimeCompact = snapshot.settings.startTimeCompact,
                finishTimeCompact = snapshot.settings.finishTimeCompact,
            )
        }
        val settings = displayedTimedEventSettings ?: return ""
        return JvmTimeSupport.formatDaysToRunRemainingSummary(
            totalDaysToRun = settings.daysToRun,
            daysToRunRemaining = displayedTimedEventDaysRemaining,
            currentTimeCompact = timedEventStatusCurrentTimeCompact(settings, systemNow),
            startTimeCompact = settings.startTimeCompact,
            finishTimeCompact = settings.finishTimeCompact,
        )
    }

    private fun timedEventStatusCurrentTimeCompact(
        settings: DeviceSettings,
        systemNow: LocalDateTime = LocalDateTime.now(),
    ): String? {
        return displayedDeviceTimeCompactForUi(systemNow) ?: settings.currentTimeCompact
    }

    private fun runTimedEventSettingsChangeWithCloneTemplateGuard(action: () -> Unit) {
        if (!AndroidSessionController.snapshotUiState().cloneTemplateTimedEventEditsLocked) {
            action()
            return
        }

        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Clone Template Set")
                .setMessage(
                    "Clone settings have been loaded from a source fox.\n\n" +
                        "Changing Timed Event Settings will clear that loaded state. " +
                        "Press Load Clone Settings again after making changes.",
                )
                .setPositiveButton("Change Settings") { _, _ ->
                    AndroidSessionController.allowCloneTemplateTimedEventEdits()
                    action()
                }
                .setNegativeButton("Cancel") { _, _ ->
                    renderContent()
                }
                .create()
        dialog.setOnCancelListener {
            renderContent()
        }
        dialog.showLogged("Clone Template Set")
    }

    private fun showPendingEventPauseNotice() {
        if (eventPauseDialogOpen || isFinishing || isDestroyed) {
            return
        }
        val notice = AndroidSessionController.pendingEventPauseNotice() ?: return
        dismissStartupDeviceStatusDialog()
        startupSearchDialogShown = true
        startupReadDialogShown = true
        eventPauseDialogOpen = true
        AlertDialog.Builder(this)
            .setTitle("SignalSlinger Event In Progress")
            .setMessage(notice.message)
            .setPositiveButton("Keep running") { _, _ ->
                AndroidSessionController.confirmEventPauseNotice(notice.id)
            }
            .setNegativeButton("Stop event and read") { _, _ ->
                AndroidSessionController.confirmEventPauseNotice(notice.id, stopRequested = true)
            }
            .create()
            .apply {
                setOnDismissListener {
                    eventPauseDialogOpen = false
                    AndroidSessionController.confirmEventPauseNotice(notice.id)
                }
                showLogged("SignalSlinger Event In Progress")
            }
    }

    private fun dismissStartupDeviceStatusDialog() {
        startupDeviceStatusDialog?.dismiss()
        startupDeviceStatusDialog = null
        startupDeviceStatusDialogOpen = false
    }

    private fun dismissStaleStartupDeviceStatusDialog() {
        val uiState = AndroidSessionController.snapshotUiState()
        if (uiState.sessionViewState != null) {
            startupSearchDialogShown = true
            startupReadDialogShown = true
            dismissStartupDeviceStatusDialog()
            return
        }
        if (uiState.signalSlingerReadInFlight && startupSearchDialogShown) {
            dismissStartupDeviceStatusDialog()
        }
    }

    private fun showStartupDeviceStatusModalIfNeeded() {
        if (
            startupDeviceStatusDialogOpen ||
            eventPauseDialogOpen ||
            timelyReplyWarningDialogOpen ||
            isFinishing ||
            isDestroyed
        ) {
            return
        }
        val uiState = AndroidSessionController.snapshotUiState()
        val dialogContent =
            when {
                uiState.signalSlingerReadInFlight && !startupReadDialogShown -> {
                    startupReadDialogShown = true
                    "Reading Device Data" to
                        "SerialSlinger is reading data from the attached device. This may take a few seconds."
                }
                autoDetectSearchingForHeader && uiState.sessionViewState == null && !startupSearchDialogShown -> {
                    startupSearchDialogShown = true
                    "Looking for Device" to
                        "SerialSlinger is looking for an attached device. Connect a supported device to the USB port if it is not already connected."
                }
                else -> return
            }
        startupDeviceStatusDialogOpen = true
        AlertDialog.Builder(this)
            .setTitle(dialogContent.first)
            .setMessage(dialogContent.second)
            .setPositiveButton("OK", null)
            .create()
            .apply {
                startupDeviceStatusDialog = this
                setOnDismissListener {
                    if (startupDeviceStatusDialog === this) {
                        startupDeviceStatusDialog = null
                    }
                    startupDeviceStatusDialogOpen = false
                }
                showLogged(dialogContent.first)
            }
    }

    private fun showPendingTimelyReplyWarning() {
        if (timelyReplyWarningDialogOpen || isFinishing || isDestroyed) {
            return
        }
        val warning = AndroidSessionController.consumeTimelyReplyWarning() ?: return
        timelyReplyWarningDialogOpen = true
        AlertDialog.Builder(this)
            .setTitle("SignalSlinger Reply Warning")
            .setMessage(warning)
            .setPositiveButton("OK", null)
            .create()
            .apply {
                setOnDismissListener { timelyReplyWarningDialogOpen = false }
                showLogged("SignalSlinger Reply Warning")
            }
    }

    private fun View.forwardTapsToPicker(
        picker: View,
        enabled: Boolean,
    ) {
        if (!enabled) {
            setOnClickListener(null)
            isClickable = false
            return
        }
        isClickable = true
        setOnClickListener {
            picker.performClick()
        }
        installTapOnlyClick()
    }

    private fun installTimedEventSettingsPickerOpenGuard(view: View) {
        view.installTapOnlyClick { touchedView ->
            if (AndroidSessionController.snapshotUiState().cloneTemplateTimedEventEditsLocked) {
                runTimedEventSettingsChangeWithCloneTemplateGuard {
                    touchedView.post { touchedView.performClick() }
                }
            } else {
                touchedView.performClick()
            }
        }
    }

    // This listener gates focus while a clone template is protected; ordinary EditText click
    // handling remains intact because every event outside that guard is returned to the view.
    @SuppressLint("ClickableViewAccessibility")
    private fun installTimedEventSettingsTextEditGuard(editor: EditText) {
        editor.setOnTouchListener { _, event ->
            if (
                event.actionMasked == MotionEvent.ACTION_DOWN &&
                AndroidSessionController.snapshotUiState().cloneTemplateTimedEventEditsLocked
            ) {
                runTimedEventSettingsChangeWithCloneTemplateGuard {
                    editor.requestFocus()
                    editor.setSelection(editor.text?.length ?: 0)
                    val inputMethodManager = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    inputMethodManager?.showSoftInput(editor, 0)
                }
                true
            } else {
                false
            }
        }
    }

    private fun runEventTypeSubmitOrPreview(
        eventType: EventType,
        foxRole: FoxRole?,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runEventTypeSubmitOrPreviewAllowed(eventType, foxRole)
        }
    }

    private fun runEventTypeSubmitOrPreviewAllowed(
        eventType: EventType,
        foxRole: FoxRole?,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(eventType = eventType, foxRole = foxRole)
            }
            return
        }
        AndroidSessionController.runEventTypeSubmit(
            context = applicationContext,
            eventTypeInput = eventType.name,
        )
    }

    private fun runFoxRoleSubmitOrPreview(foxRole: FoxRole) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(foxRole = foxRole) }
            return
        }
        runFoxRoleSubmitWithStatusModal(foxRole)
    }

    private fun runFoxRoleSubmitWithStatusModal(foxRole: FoxRole) {
        val padding = (20 * resources.displayMetrics.density).toInt()
        val spacing = (12 * resources.displayMetrics.density).toInt()
        var userDismissed = false
        val container =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padding, padding / 2, padding, 0)
                addView(
                    ProgressBar(this@MainActivity).apply {
                        isIndeterminate = true
                    },
                    LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                        marginEnd = spacing
                    },
                )
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.submitting_fox_role, foxRole.uiLabel)
                        textSize = 15f
                        setTextColor("#1F2937".toColorInt())
                    },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f),
                )
            }
        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Submitting Fox Role")
                .setView(container)
                .setNegativeButton("Dismiss") { activeDialog, _ ->
                    userDismissed = true
                    activeDialog.dismiss()
                }
                .create()
        dialog.setOnCancelListener { userDismissed = true }
        dialog.setOnDismissListener { userDismissed = true }
        dialog.showLogged("Submitting Fox Role")

        AndroidSessionController.runFoxRoleSubmit(
            context = applicationContext,
            foxRoleInput = foxRole.uiLabel,
        ) {
            if (!userDismissed && dialog.isShowing) {
                dialog.dismiss()
            }
        }
    }

    private fun runArduconFoxRoleSubmitOrPreview(foxRole: ArduconFoxRole) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(
                    eventType = foxRole.eventType,
                    arduconFoxRoleCode = foxRole.numericalDesignator,
                    patternText = foxRole.morsePatternSent,
                )
            }
            return
        }
        runArduconFoxRoleSubmitWithStatusModal(foxRole)
    }

    private fun runArduconFoxRoleSubmitWithStatusModal(foxRole: ArduconFoxRole) {
        val padding = (20 * resources.displayMetrics.density).toInt()
        val spacing = (12 * resources.displayMetrics.density).toInt()
        var userDismissed = false
        val container =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padding, padding / 2, padding, 0)
                addView(
                    ProgressBar(this@MainActivity).apply {
                        isIndeterminate = true
                    },
                    LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                        marginEnd = spacing
                    },
                )
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.submitting_fox_role, foxRole.roleName)
                        textSize = 15f
                        setTextColor("#1F2937".toColorInt())
                    },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f),
                )
            }
        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Submitting Fox Role")
                .setView(container)
                .setNegativeButton("Dismiss") { activeDialog, _ ->
                    userDismissed = true
                    activeDialog.dismiss()
                }
                .create()
        dialog.setOnCancelListener { userDismissed = true }
        dialog.setOnDismissListener { userDismissed = true }
        dialog.showLogged("Submitting Fox Role")

        AndroidSessionController.runFoxRoleSubmit(
            context = applicationContext,
            foxRoleInput = foxRole.roleName,
        ) {
            if (!userDismissed && dialog.isShowing) {
                dialog.dismiss()
            }
        }
    }

    private fun runPatternTextSubmitOrPreview(patternText: String) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(patternText = patternText.ifBlank { null }) }
            return
        }
        AndroidSessionController.runPatternTextSubmit(
            context = applicationContext,
            patternTextInput = patternText,
        )
    }

    private fun runPatternSpeedSubmitOrPreview(
        patternSpeedWpm: Int,
        guardCloneTemplate: Boolean,
    ) {
        if (guardCloneTemplate) {
            runTimedEventSettingsChangeWithCloneTemplateGuard {
                runPatternSpeedSubmitOrPreviewAllowed(patternSpeedWpm, updateCloneTemplate = true)
            }
        } else {
            runPatternSpeedSubmitOrPreviewAllowed(patternSpeedWpm, updateCloneTemplate = false)
        }
    }

    private fun runPatternSpeedSubmitOrPreviewAllowed(
        patternSpeedWpm: Int,
        updateCloneTemplate: Boolean,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(patternCodeSpeedWpm = patternSpeedWpm) }
            return
        }
        AndroidSessionController.runPatternSpeedSubmit(
            context = applicationContext,
            patternSpeedWpmText = patternSpeedWpm.toString(),
            updateCloneTemplate = updateCloneTemplate,
        )
    }

    private fun runCurrentTimeSubmitOrPreview(currentTimeInput: String) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(currentTimeCompact = JvmTimeSupport.parseOptionalCompactTimestamp(currentTimeInput))
            }
            return
        }
        AndroidSessionController.runCurrentTimeSubmit(
            context = applicationContext,
            currentTimeInput = currentTimeInput,
            confirmPower = ::confirmClockPower,
        )
    }

    private fun runCurrentTimeSystemSyncOrPreview() {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(currentTimeCompact = JvmTimeSupport.currentSystemTimeCompact())
            }
            return
        }
        if (AndroidSessionController.snapshotUiState().currentTimeSyncInFlight) {
            return
        }
        AndroidSessionController.runCurrentTimeSystemSync(context = applicationContext, confirmPower = ::confirmClockPower)
    }

    private fun confirmPastStart(message: String): Boolean =
        confirmTargetPower(message, getString(R.string.apply_schedule), PastStartSchedule.title)

    private fun confirmClockPower(message: String): Boolean =
        confirmTargetPower(message, getString(R.string.set_clock))

    // Called only by serial workers. Dismissal (including activity pause) releases the
    // waiting worker without granting permission or opening a second serial session.
    private fun confirmTargetPower(message: String, action: String, title: String = TargetPowerConfirmation.title): Boolean {
        val latch = CountDownLatch(1)
        var confirmed = false
        runOnUiThread {
            if (!activityResumed || isFinishing || isDestroyed || powerDialog != null) {
                latch.countDown()
                return@runOnUiThread
            }
            val state = AndroidSessionController.snapshotUiState()
            val target = state.latestLoadedTarget to state.sessionViewState?.state?.snapshot?.info?.deviceUniqueId
            powerDialog = AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(action) { _, _ -> confirmed = true }
                .setOnDismissListener {
                    powerDialog = null
                    // A cancellation must not be followed by an automatic clock write or prompt.
                    declinedClockTarget = if (confirmed) null else target
                    latch.countDown()
                }
                .showLogged(title)
        }
        latch.await()
        return confirmed
    }

    private fun maybeTriggerAutomaticDeviceTimeSync() {
        if (deviceTimeSetMode != AndroidDeviceTimeSetMode.AUTOMATIC || isPreviewModeActive()) {
            return
        }
        val uiState = AndroidSessionController.snapshotUiState()
        val snapshot = uiState.sessionViewState?.state?.snapshot
        if (snapshot == null) {
            declinedClockTarget = null
            return
        }
        if (uiState.currentTimeSyncInFlight || uiState.replacementReloadInProgress || uiState.probeInFlight ||
            uiState.scheduleDerivedDataPending || uiState.firmwareUpdateProgress != null || !snapshot.capabilities.supportsScheduling ||
            powerDialog != null || cloneClockDialog != null || savedCloneDialog != null ||
            declinedClockTarget == (uiState.latestLoadedTarget to snapshot.info.deviceUniqueId)
        ) return
        val currentTimeNotSet = snapshot.settings.currentTimeCompact == null
        val phaseExcessive =
            uiState.clockPhaseErrorMillis?.let { abs(it) > AndroidSessionController.CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } == true
        if (!currentTimeNotSet && !phaseExcessive) {
            return
        }
        val nowMillis = System.currentTimeMillis()
        if ((nowMillis - lastAutomaticDeviceTimeSyncAtMillis) < AUTOMATIC_DEVICE_TIME_SYNC_RETRY_INTERVAL_MS) {
            return
        }
        lastAutomaticDeviceTimeSyncAtMillis = nowMillis
        AndroidSessionController.runCurrentTimeSystemSync(
            context = applicationContext,
            source = "automatic-device-time-setting",
            confirmPower = ::confirmClockPower,
        )
    }

    private fun runExternalBatteryControlSubmitOrPreview(selectedMode: ExternalBatteryControlMode) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(externalBatteryControlMode = selectedMode) }
            return
        }
        AndroidSessionController.runExternalBatteryControlSubmit(
            context = applicationContext,
            mode = selectedMode,
        )
    }

    private fun runDtmfPasswordSubmitOrPreview(password: String) {
        val normalizedPassword = password.trim()
        if (!isValidDtmfPassword(normalizedPassword)) {
            AndroidSessionController.recordStatus(
                "DTMF Password must be 4 to 8 numeric characters.",
                isError = true,
            )
            return
        }
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(dtmfPassword = normalizedPassword) }
            return
        }
        AndroidSessionController.runDtmfPasswordSubmit(
            context = applicationContext,
            password = normalizedPassword,
        )
    }

    private fun runPttResetSubmitOrPreview(pttResetSetting: Int) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(pttResetSetting = pttResetSetting) }
            return
        }
        AndroidSessionController.runPttResetSubmit(
            context = applicationContext,
            pttResetSetting = pttResetSetting,
        )
    }

    private fun runTemperatureCalibrationSubmitOrPreview(calibration: Int) {
        try {
            TemperatureCalibrationSupport.validate(calibration)
        } catch (error: IllegalArgumentException) {
            AndroidSessionController.recordStatus(error.message ?: "Temperature Calibration is invalid.", isError = true)
            return
        }
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(temperatureCalibration = calibration) }
            return
        }
        AndroidSessionController.runTemperatureCalibrationSubmit(
            context = applicationContext,
            calibration = calibration,
        )
    }

    private fun runAmToneSubmitOrPreview(amToneFrequency: Int) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runAmToneSubmitOrPreviewAllowed(amToneFrequency)
        }
    }

    private fun runAmToneSubmitOrPreviewAllowed(amToneFrequency: Int) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(amToneFrequency = amToneFrequency) }
            return
        }
        AndroidSessionController.runAmToneSubmit(
            context = applicationContext,
            amToneFrequency = amToneFrequency,
            updateCloneTemplate = true,
        )
    }

    private fun runLowBatteryThresholdSubmitOrPreview(thresholdText: String) {
        if (isPreviewModeActive()) {
            val thresholdVolts = thresholdText.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
            updatePreviewSettings { settings -> settings.copy(lowBatteryThresholdVolts = thresholdVolts) }
            return
        }
        AndroidSessionController.runLowBatteryThresholdSubmit(
            context = applicationContext,
            thresholdText = thresholdText,
        )
    }

    private fun runStationIdSubmitOrPreview(stationId: String) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runStationIdSubmitOrPreviewAllowed(stationId)
        }
    }

    private fun runStationIdSubmitOrPreviewAllowed(stationId: String) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(stationId = stationId) }
            return
        }
        AndroidSessionController.runStationIdSubmit(
            context = applicationContext,
            stationId = stationId,
        )
    }

    private fun runIdSpeedSubmitOrPreview(idSpeedWpm: Int) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runIdSpeedSubmitOrPreviewAllowed(idSpeedWpm)
        }
    }

    private fun runIdSpeedSubmitOrPreviewAllowed(idSpeedWpm: Int) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings -> settings.copy(idCodeSpeedWpm = idSpeedWpm) }
            return
        }
        AndroidSessionController.runIdSpeedSubmit(
            context = applicationContext,
            idSpeedWpmText = idSpeedWpm.toString(),
        )
    }

    private fun runDisableEventViaStartTimeCommandOrPreview() {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runDisableEventViaStartTimeCommandOrPreviewAllowed()
        }
    }

    private fun runDisableEventViaStartTimeCommandOrPreviewAllowed() {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(startTimeCompact = null, finishTimeCompact = null)
            }
            updatePreviewStatus { status ->
                status.copy(eventEnabled = false, eventStateSummary = "Disabled")
            }
            return
        }
        AndroidSessionController.runDisableEventViaStartTimeCommand(
            context = applicationContext,
        )
    }

    private fun runStartTimeSubmitOrPreview(
        startTimeInput: String,
        requestedFinishTimeInput: String?,
        requestedDaysToRun: Int,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runStartTimeSubmitOrPreviewAllowed(startTimeInput, requestedFinishTimeInput, requestedDaysToRun)
        }
    }

    private fun runStartTimeSubmitOrPreviewAllowed(
        startTimeInput: String,
        requestedFinishTimeInput: String?,
        requestedDaysToRun: Int,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(
                    startTimeCompact = JvmTimeSupport.parseOptionalCompactTimestamp(startTimeInput),
                    finishTimeCompact = requestedFinishTimeInput?.let(JvmTimeSupport::parseOptionalCompactTimestamp),
                    daysToRun = requestedDaysToRun,
                )
            }
            return
        }
        AndroidSessionController.runStartTimeSubmit(
            context = applicationContext,
            confirmPastStart = ::confirmPastStart,
            startTimeInput = startTimeInput,
            defaultEventLengthMinutes = defaultEventLengthMinutes,
            requestedFinishTimeInput = requestedFinishTimeInput,
            requestedDaysToRun = requestedDaysToRun,
        )
    }

    private fun runFinishTimeSubmitOrPreview(
        finishTimeInput: String,
        requestedDaysToRun: Int,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runFinishTimeSubmitOrPreviewAllowed(finishTimeInput, requestedDaysToRun)
        }
    }

    private fun runFinishTimeSubmitOrPreviewAllowed(
        finishTimeInput: String,
        requestedDaysToRun: Int,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(
                    finishTimeCompact = JvmTimeSupport.parseOptionalCompactTimestamp(finishTimeInput),
                    daysToRun = requestedDaysToRun,
                )
            }
            return
        }
        AndroidSessionController.runFinishTimeSubmit(
            context = applicationContext,
            confirmPastStart = ::confirmPastStart,
            finishTimeInput = finishTimeInput,
            requestedDaysToRun = requestedDaysToRun,
        )
    }

    private fun runEventDurationSubmitOrPreview(
        requestedDuration: Duration,
        requestedDaysToRun: Int,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runEventDurationSubmitOrPreviewAllowed(requestedDuration, requestedDaysToRun)
        }
    }

    private fun runEventDurationSubmitOrPreviewAllowed(
        requestedDuration: Duration,
        requestedDaysToRun: Int,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(
                    finishTimeCompact =
                        settings.startTimeCompact?.let {
                            JvmTimeSupport.finishTimeCompactFromStart(it, requestedDuration)
                        },
                    daysToRun = requestedDaysToRun,
                )
            }
            return
        }
        AndroidSessionController.runEventDurationSubmit(
            context = applicationContext,
            confirmPastStart = ::confirmPastStart,
            requestedDuration = requestedDuration,
            requestedDaysToRun = requestedDaysToRun,
        )
    }

    private fun runDaysToRunSubmitOrPreview(
        daysToRun: Int,
        requestedFinishTimeInput: String? = null,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runDaysToRunSubmitOrPreviewAllowed(daysToRun, requestedFinishTimeInput)
        }
    }

    private fun runDaysToRunSubmitOrPreviewAllowed(
        daysToRun: Int,
        requestedFinishTimeInput: String? = null,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                settings.copy(
                    daysToRun = daysToRun,
                    finishTimeCompact = requestedFinishTimeInput?.let(JvmTimeSupport::parseOptionalCompactTimestamp) ?: settings.finishTimeCompact,
                )
            }
            return
        }
        AndroidSessionController.runDaysToRunSubmit(
            context = applicationContext,
            confirmPastStart = ::confirmPastStart,
            daysToRunText = daysToRun.toString(),
            requestedFinishTimeInput = requestedFinishTimeInput,
        )
    }

    private fun runFrequencyBankSubmitOrPreview(
        bankId: FrequencyBankId,
        frequencyHz: Long,
    ) {
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            runFrequencyBankSubmitOrPreviewAllowed(bankId, frequencyHz)
        }
    }

    private fun runFrequencyBankSubmitOrPreviewAllowed(
        bankId: FrequencyBankId,
        frequencyHz: Long,
    ) {
        if (isPreviewModeActive()) {
            updatePreviewSettings { settings ->
                when (bankId) {
                    FrequencyBankId.ONE -> settings.copy(lowFrequencyHz = frequencyHz)
                    FrequencyBankId.TWO -> settings.copy(mediumFrequencyHz = frequencyHz)
                    FrequencyBankId.THREE -> settings.copy(highFrequencyHz = frequencyHz)
                    FrequencyBankId.BEACON -> settings.copy(beaconFrequencyHz = frequencyHz)
                }
            }
            return
        }
        AndroidSessionController.runFrequencyBankSubmit(
            context = applicationContext,
            bankId = bankId,
            frequencyInput = (frequencyHz / 1_000).toString(),
        )
    }

    private fun updateDisplayedClockFields() {
        val systemNow = LocalDateTime.now()
        val uiState = AndroidSessionController.snapshotUiState()
        currentTimeDisplayField?.setText(displayedDeviceTimeTextForUi(systemNow))
        val deviceTimeSkewMillis = deviceTimeClockSkewMillisForUi(systemNow)
        val deviceTimeSyncFailed =
            !uiState.currentTimeSyncInFlight &&
                uiState.statusIsError &&
                uiState.statusText.startsWith("Device Time sync failed")
        val deviceTimeNotSet =
            !uiState.currentTimeSyncInFlight &&
                uiState.sessionViewState?.state?.snapshot?.settings?.currentTimeCompact == null
        val automaticOrSemiAutomaticMode = deviceTimeSetMode != AndroidDeviceTimeSetMode.MANUAL
        val deviceTimeWithinTarget =
            deviceTimeSkewMillis?.let { abs(it) <= AndroidSessionController.CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } == true
        val deviceTimeColor =
            when {
                uiState.currentTimeSyncInFlight -> "#B45309".toColorInt()
                deviceTimeNotSet -> "#9E1C1C".toColorInt()
                deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL -> null
                deviceTimeSyncFailed -> "#9E1C1C".toColorInt()
                automaticOrSemiAutomaticMode && deviceTimeWithinTarget -> "#166534".toColorInt()
                automaticOrSemiAutomaticMode -> "#9E1C1C".toColorInt()
                else -> null
            }
        val normalLabelColor = "#1F1F1F".toColorInt()
        val normalFieldColor = "#1F2937".toColorInt()
        currentTimeLabelView?.text =
            deviceTimeRowLabel(
                systemNow = systemNow,
                syncInProgress = uiState.currentTimeSyncInFlight,
            )
        currentTimeLabelView?.setTextColor(deviceTimeColor ?: normalLabelColor)
        currentTimeDisplayField?.apply {
            if (uiState.currentTimeSyncInFlight) {
                setBackgroundColor("#B45309".toColorInt())
                setTextColor(Color.WHITE)
            } else {
                if (deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL) {
                    setBackgroundColor(Color.WHITE)
                } else {
                    background = null
                }
                setTextColor(deviceTimeColor ?: normalFieldColor)
            }
        }
        currentTimeDisplayField?.hint =
            if (deviceTimeSetMode == AndroidDeviceTimeSetMode.SEMI_AUTOMATIC) {
                "Tap to sync Device Time"
            } else if (deviceTimeSetMode == AndroidDeviceTimeSetMode.AUTOMATIC) {
                "Auto"
            } else {
                "Device Time"
            }
        systemTimeDisplayField?.text = formatDisplayTimestamp(systemNow.withNano(0))
        val currentSchedulePending = AndroidSessionController.isScheduleDerivedDataPending()
        scheduleDerivedDataPending = currentSchedulePending
        val timedEventSettings = displayedTimedEventSettings
        eventStatusDisplayField?.text =
            if (currentSchedulePending) {
                "Updating..."
            } else {
                timedEventSettings?.let { settings ->
                    val status = displayedScheduleSnapshot?.status
                    JvmTimeSupport.describeEventStatus(
                        deviceReportedEventEnabled = status?.eventEnabled,
                        eventStateSummary = status?.eventStateSummary,
                        currentTimeCompact = timedEventStatusCurrentTimeCompact(settings, systemNow),
                        startTimeCompact = settings.startTimeCompact,
                        finishTimeCompact = settings.finishTimeCompact,
                        startsInFallback = status?.eventStartsInSummary,
                        daysToRun = settings.daysToRun,
                        sessionReport = status?.sessionReport,
                        sessionHistory = status?.sessionHistory.orEmpty(),
                    )
                }.orEmpty()
            }
        daysRemainingSummaryView?.let { summaryView ->
            val summary =
                if (currentSchedulePending) {
                    "(updating...)"
                } else {
                    displayedDaysToRunRemainingSummaryForUi(systemNow)
                        .replace("Remaining", "remain")
                        .replace("remaining", "remain")
                }
            summaryView.text = summary
            summaryView.visibility = if (summary.isNotBlank()) View.VISIBLE else View.GONE
        }
    }

    private fun scheduleClockDisplayTick() {
        clockDisplayHandler.removeCallbacks(clockTickRunnable)
        val nowMs = System.currentTimeMillis()
        val millisPastSecond = nowMs % 1_000L
        val displayTickOffsetMs = 500L
        val delayMs =
            if (millisPastSecond < displayTickOffsetMs) {
                displayTickOffsetMs - millisPastSecond
            } else {
                (1_000L - millisPastSecond) + displayTickOffsetMs
            }
        clockDisplayHandler.postDelayed(clockTickRunnable, delayMs)
    }

    private fun handleUsbLaunchIntent(
        intent: Intent?,
        fromNewIntent: Boolean,
    ): Boolean {
        val action = intent?.action ?: return false
        if (action != UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            return false
        }
        val device = intent.getParcelableExtraCompat<UsbDevice>(UsbManager.EXTRA_DEVICE)
        val deviceLabel = device?.productName ?: device?.deviceName ?: "USB serial device"
        AndroidSessionController.logAppEvent(
            title = "usb",
            lines = listOf(
                if (fromNewIntent) {
                    "Activity reused for attached device: $deviceLabel"
                } else {
                    "Activity launched for attached device: $deviceLabel"
                },
                device?.deviceName?.let { "deviceName=$it" } ?: "deviceName=<unknown>",
            ),
        )
        AndroidSessionController.recordStatus("Loading device...", isError = false)
        scheduleAutoDetect(delayMs = AUTO_DETECT_ATTACH_DELAY_MS)
        return true
    }

    private fun usbSessionCard(
        uiState: AndroidUiState,
        usbDevices: List<AndroidUsbDeviceDescriptor>,
    ): LinearLayout {
        val supportedDevices = usbDevices.filter { it.supportedSerialDriver }
        val permittedSupportedDevices = supportedDevices.filter { it.hasPermission }
        val deniedSupportedDevices = supportedDevices.filter { it.deviceName in autoPermissionDeniedDeviceNames }
        val connectedDevice = usbDevices.firstOrNull { it.deviceName == uiState.latestLoadedDeviceName }
        val directTarget = uiState.latestLoadedTarget as? AndroidConnectionTarget.DirectSerial

        val headline =
            when {
                uiState.sessionViewState != null && connectedDevice != null ->
                    "${uiState.sessionViewState.state.snapshot?.info?.productName?.ifBlank { null } ?: "Device"} connected on ${connectedDevice.productName ?: connectedDevice.deviceName}."
                uiState.sessionViewState != null && directTarget != null ->
                    "${uiState.sessionViewState.state.snapshot?.info?.productName?.ifBlank { null } ?: "Device"} connected on ${directTarget.label}."
                autoProbeInFlightDeviceName != null ->
                    "USB serial device detected. Auto-loading snapshot now."
                pendingAutoPermissionDeviceName != null ->
                    "USB serial device detected. Waiting for Android USB permission."
                deniedSupportedDevices.isNotEmpty() ->
                    "USB permission is still needed before SerialSlinger can connect."
                permittedSupportedDevices.isNotEmpty() ->
                    "USB serial device is ready. SerialSlinger will probe it automatically."
                supportedDevices.isNotEmpty() ->
                    "Supported USB serial hardware is attached, but permission is not available yet."
                usbDevices.isNotEmpty() ->
                    "A USB device is attached, but it does not currently look like a supported SerialSlinger serial device."
                else ->
                    "No supported device is attached. SerialSlinger is waiting for a USB device."
            }

        val detailLines =
            buildList {
                add("Visible: ${usbDevices.size}   Supported: ${supportedDevices.size}")
                if (connectedDevice != null && uiState.sessionViewState != null) {
                    add("Active: ${connectedDevice.productName ?: connectedDevice.deviceName}")
                } else if (uiState.sessionViewState != null && uiState.latestLoadedTargetLabel != null) {
                    add("Active: ${uiState.latestLoadedTargetLabel}")
                } else if (autoProbeInFlightDeviceName != null) {
                    add("Probing: $autoProbeInFlightDeviceName")
                } else if (pendingAutoPermissionDeviceName != null) {
                    add("Permission: $pendingAutoPermissionDeviceName")
                } else if (deniedSupportedDevices.isNotEmpty()) {
                    add("Denied: ${deniedSupportedDevices.joinToString { it.productName ?: it.deviceName }}")
                } else if (permittedSupportedDevices.isNotEmpty()) {
                    add("Ready: ${permittedSupportedDevices.joinToString { it.productName ?: it.deviceName }}")
                }
            }

        return cardLayout().apply {
            addView(sectionTitle("USB Session"))
            addView(calloutView(headline))
            addView(sectionBody(detailLines.joinToString("\n")))
        }
    }

    private fun deviceCard(
        device: AndroidUsbDeviceDescriptor,
        latestLoadedDeviceName: String?,
    ): LinearLayout {
        val cardPadding = (12 * resources.displayMetrics.density).toInt()

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
            setBackgroundColor(if (device.likelySerial) 0xFFEAF6EA.toInt() else 0xFFF3F3F3.toInt())
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    bottomMargin = cardPadding
                }

            addView(
                sectionBody(
                    buildString {
                        appendLine(device.productName ?: "Unnamed USB device")
                        appendLine(device.deviceName)
                        device.manufacturerName?.let { appendLine(it) }
                        appendLine("Vendor 0x${device.vendorId.toHex()} Product 0x${device.productId.toHex()}")
                        appendLine("Interfaces: ${device.interfaceCount}")
                        appendLine("Likely serial device: ${if (device.likelySerial) "yes" else "no"}")
                        appendLine("Supported serial driver: ${if (device.supportedSerialDriver) "yes" else "no"}")
                        append("Permission granted: ${device.hasPermission}")
                    },
                ),
            )

            if (!device.hasPermission) {
                addView(sectionBody("Android permission will be requested automatically when this device is detected."))
            } else if (device.supportedSerialDriver) {
                addView(
                    sectionBody(
                        if (latestLoadedDeviceName == device.deviceName) {
                            "This device is connected. Snapshot refresh happens automatically."
                        } else {
                            "This device is ready. SerialSlinger will probe it automatically."
                        },
                    ),
                )
            } else {
                addView(sectionBody("USB permission is already available for this device."))
                addView(sectionBody("No supported Android serial driver is available for this USB device yet."))
            }
        }
    }

    private fun renderLoadedSnapshot(state: com.openardf.serialslinger.session.DeviceSessionState): String {
        val snapshot = state.snapshot ?: return "No snapshot is loaded."
        val info = snapshot.info
        val status = snapshot.status
        val settings = snapshot.settings
        val capabilities = snapshot.capabilities

        return buildString {
            appendLine("Connection: ${state.connectionState}")
            appendLine()
            appendLine("Device Info")
            appendLine("Software version: ${info.softwareVersion.orUnknown()}")
            appendLine("Hardware build: ${info.hardwareBuild.orUnknown()}")
            appendLine("Bootloader version: ${info.bootloaderVersion.orUnknown()}")
            appendLine("Bootloader protocol: ${(info.bootloaderProtocol ?: info.bootloaderProtocolVersion?.toString()).orUnknown()}")
            appendLine(
                "RF frequency calibration: " +
                    RfFrequencyCalibrationSupport.format(
                        correctionPpb = info.rfFrequencyCalibrationPpb,
                        operatingFrequencyHz = settings.defaultFrequencyHz,
                        supported = capabilities.supportsRfFrequencyCalibrationReadback,
                    ),
            )
            appendLine("Product name: ${info.productName.orUnknown()}")
            appendLine("Serial port name: ${info.serialPortName.orUnknown()}")
            appendLine()
            appendLine("Status")
            appendLine("Maximum ever temperature: ${formatTemperatureForUnit(status.maximumEverTemperatureC)}")
            appendLine("Maximum temperature: ${formatTemperatureForUnit(status.maximumTemperatureC)}")
            appendLine("Current temperature: ${formatTemperatureForUnit(status.temperatureC)}")
            appendLine("Minimum temperature: ${formatTemperatureForUnit(status.minimumTemperatureC)}")
            appendLine("Thermal shutdown threshold: ${formatTemperatureForUnit(status.thermalShutdownThresholdC)}")
            appendLine("Internal battery V: ${status.internalBatteryVolts?.toString().orUnknown()}")
            appendLine("External battery V: ${status.externalBatteryVolts?.toString().orUnknown()}")
            appendLine("Event enabled: ${status.eventEnabled?.toString().orUnknown()}")
            appendLine("Event state: ${status.eventStateSummary.orUnknown()}")
            if (advancedModeEnabled) appendLine(JvmTimeSupport.describeSessionHistory(status.sessionHistory))
            SchedulePresentation.scheduleLines(settings).forEach { appendLine(it) }
            appendLine(
                "Derived event status: ${
                    JvmTimeSupport.describeEventStatus(
                        deviceReportedEventEnabled = status.eventEnabled,
                        eventStateSummary = status.eventStateSummary,
                        currentTimeCompact = settings.currentTimeCompact,
                        startTimeCompact = settings.startTimeCompact,
                        finishTimeCompact = settings.finishTimeCompact,
                        startsInFallback = status.eventStartsInSummary,
                        daysToRun = settings.daysToRun,
                        sessionReport = status.sessionReport,
                        sessionHistory = status.sessionHistory,
                    )
                }",
            )
            appendLine("Starts in: ${status.eventStartsInSummary.orUnknown()}")
            appendLine("Duration: ${JvmTimeSupport.describeEventDuration(settings.startTimeCompact, settings.finishTimeCompact, status.eventDurationSummary)}")
            appendLine("Last communication error: ${status.lastCommunicationError.orUnknown()}")
            appendLine()
            appendLine("Settings")
            appendLine("Station ID: ${settings.stationId}")
            appendLine("Event type: ${settings.eventType}")
            appendLine("Fox role: ${settings.foxRole?.uiLabel.orUnknown()}")
            appendLine("Effective pattern text: ${EventProfileSupport.displayPatternText(settings.eventType, settings.foxRole, settings.patternText).ifBlank { null }.orUnknown()}")
            appendLine("Stored pattern text: ${settings.patternText.orUnknown()}")
            appendLine("ID speed WPM: ${settings.idCodeSpeedWpm}")
            appendLine("Pattern speed WPM: ${settings.patternCodeSpeedWpm}")
            appendLine("Current time: ${JvmTimeSupport.formatCompactTimestampOrNotSet(settings.currentTimeCompact)}")
            appendLine("Start time: ${JvmTimeSupport.formatCompactTimestampOrNotSet(settings.startTimeCompact)}")
            appendLine("Finish time: ${JvmTimeSupport.formatCompactTimestampOrNotSet(settings.finishTimeCompact)}")
            appendLine("Days to run: ${settings.daysToRun}")
            appendLine("Default frequency Hz: ${settings.defaultFrequencyHz}")
            appendLine("Low frequency Hz: ${settings.lowFrequencyHz?.toString().orUnknown()}")
            appendLine("Medium frequency Hz: ${settings.mediumFrequencyHz?.toString().orUnknown()}")
            appendLine("High frequency Hz: ${settings.highFrequencyHz?.toString().orUnknown()}")
            appendLine("Beacon frequency Hz: ${settings.beaconFrequencyHz?.toString().orUnknown()}")
            appendLine("Low battery threshold V: ${settings.lowBatteryThresholdVolts?.toString().orUnknown()}")
            appendLine("External battery control: ${settings.externalBatteryControlMode?.uiLabel.orUnknown()}")
            appendLine("Transmissions enabled: ${settings.transmissionsEnabled}")
            appendLine()
            appendLine("Capabilities")
            appendLine("Temperature readback: ${capabilities.supportsTemperatureReadback}")
            appendLine("External battery control: ${capabilities.supportsExternalBatteryControl}")
            appendLine("Pattern editing: ${capabilities.supportsPatternEditing}")
            appendLine("Scheduling: ${capabilities.supportsScheduling}")
            appendLine("Frequency profiles: ${capabilities.supportsFrequencyProfiles}")
        }.trim()
    }

    private fun formatReportedVersion(info: DeviceInfo?): String {
        val softwareVersion = info?.softwareVersion?.trim().orEmpty()
        val hardwareBuild = info?.hardwareBuild?.trim().orEmpty()
        if (softwareVersion.isBlank() || hardwareBuild.isBlank()) {
            return "Not Available"
        }
        return buildString {
            append("SW Ver: $softwareVersion HW Build: $hardwareBuild")
            val bootloaderVersion = info?.bootloaderVersion?.trim()?.takeIf { it.isNotBlank() }
            val bootloaderProtocol = info?.bootloaderProtocol?.trim()?.takeIf { it.isNotBlank() }
                ?: info?.bootloaderProtocolVersion?.toString()
            if (bootloaderVersion != null) {
                append(" Bootloader: ")
                append(bootloaderVersion)
                bootloaderProtocol?.let { protocol -> append(" protocol $protocol") }
            } else if (bootloaderProtocol != null) {
                append(" Bootloader protocol: $bootloaderProtocol")
            }
        }
    }

    private fun renderTrace(traceEntries: List<com.openardf.serialslinger.session.SerialTraceEntry>): String {
        if (traceEntries.isEmpty()) {
            return "No serial trace captured."
        }

        return traceEntries
            .takeLast(24)
            .joinToString("\n") { entry ->
                "${entry.direction.label} ${entry.payload}"
            }
    }

    private fun headerCard(uiState: AndroidUiState): LinearLayout {
        headerStatusMessageView = null
        val disconnectedLocked = uiState.replacementReloadInProgress || (uiState.sessionViewState == null && !previewModeEnabled)
        val thermalWarningActive = thermalHeaderWarningText != null
        val readingData = uiState.signalSlingerReadInFlight
        val connectingToDetectedDevice = autoProbeInFlightDeviceName != null || uiState.replacementReloadInProgress
        val connectionText =
            thermalHeaderWarningText ?: when {
                readingData -> "Reading data..."
                connectingToDetectedDevice -> "Connecting to device..."
                autoDetectSearchingForHeader -> "Searching for device..."
                else -> "Reload Device Data"
            }
        val connectionColor =
            when {
                thermalWarningActive -> "#9E1C1C".toColorInt()
                readingData -> "#B45309".toColorInt()
                connectingToDetectedDevice || autoDetectSearchingForHeader -> "#B45309".toColorInt()
                uiState.sessionViewState != null -> "#1F5F2C".toColorInt()
                else -> "#9E1C1C".toColorInt()
            }
        val connectionClick =
            if (!readingData && !connectingToDetectedDevice && !autoDetectSearchingForHeader) {
                { requestSignalSlingerReload() }
            } else {
                null
            }
        val headerMessage =
            thermalHeaderWarningDetail ?: when {
                uiState.sessionViewState == null && previewModeEnabled ->
                    "Preview Mode. Connect a supported device to the USB port for live operation."
                uiState.sessionViewState == null && !uiState.statusIsError && !autoDetectSearchingForHeader && !readingData ->
                    "Connect a supported device to the USB port"
                else ->
                    uiState.statusText
                        .takeIf { it.isNotBlank() && it != connectionText }
                        ?.takeUnless { it in setOf("SignalSlinger loaded.", "Loading SignalSlinger...", "Loading device...") }
            }
        val headerIsError = thermalWarningActive || uiState.statusIsError
        maybeShowStatusPopup(headerMessage, headerIsError)
        return cardLayout().apply {
            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = if (isNarrowScreen) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                    gravity = if (isNarrowScreen) Gravity.START else Gravity.CENTER_VERTICAL
                    addView(
                        LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL or Gravity.START
                            if (!isNarrowScreen) {
                                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                            }
                            addView(
                                TextView(this@MainActivity).apply {
                                    text = AndroidHeaderPresentation.appTitle(appVersionLabel())
                                    setTypeface(Typeface.DEFAULT_BOLD)
                                    textSize = 18f
                                    layoutParams =
                                        LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                                            val endMargin = (10 * resources.displayMetrics.density).toInt()
                                            marginEnd = endMargin
                                        }
                                },
                            )
                            addView(
                                statusView(
                                    text = connectionText,
                                    textColor = connectionColor,
                                    underlined = connectionClick != null,
                                    onClick = connectionClick,
                                ).apply {
                                    layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
                                    setPadding(0, 0, 0, (6 * resources.displayMetrics.density).toInt())
                                },
                            )
                        },
                    )
                    addView(
                        LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = if (isNarrowScreen) Gravity.START else Gravity.CENTER_VERTICAL or Gravity.END
                            if (!isNarrowScreen) {
                                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                            }
                            headerMessage?.let { message ->
                                addView(
                                    TextView(this@MainActivity).apply {
                                        text = message
                                        textSize = 15f
                                        gravity = if (isNarrowScreen) Gravity.START else Gravity.END
                                        textAlignment = if (isNarrowScreen) View.TEXT_ALIGNMENT_VIEW_START else View.TEXT_ALIGNMENT_VIEW_END
                                        setTextColor(if (headerIsError) "#9E1C1C".toColorInt() else "#475569".toColorInt())
                                        layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
                                        val startPadding = if (isNarrowScreen) 0 else (12 * resources.displayMetrics.density).toInt()
                                        val bottomPadding = (6 * resources.displayMetrics.density).toInt()
                                        setPadding(startPadding, 0, 0, bottomPadding)
                                        headerStatusMessageView = this
                                    },
                                )
                            }
                        },
                    )
                },
            )
            addView(headerCloneControls(uiState))
            cloneWorkflowPresentation(uiState).templateSummary?.let { addView(sectionBody(it)) }
            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(weightedButton("Settings", enabled = !disconnectedLocked) { showSettingsDialog() })
                    // The race record remains accessible without a USB device.
                    addView(weightedButton("Saved Clone") { showSavedCloneSettings() })
                    addView(weightedButton("Tools") { showToolsDialog(uiState) })
                },
            )
        }
    }

    private fun maybeShowStatusPopup(
        message: String?,
        isError: Boolean,
    ) {
        if (AndroidSessionController.snapshotUiState().firmwareUpdateProgress != null) {
            return
        }
        val statusText = message?.trim().takeIf { !it.isNullOrBlank() } ?: return
        val popupKey = "${if (isError) "error" else "info"}|$statusText"
        if (popupKey == lastStatusPopupKey) {
            return
        }
        lastStatusPopupKey = popupKey

        dismissStatusPopup()
        val density = resources.displayMetrics.density
        val backgroundColor =
            if (isError) {
                "#9E1C1C".toColorInt()
            } else {
                "#166534".toColorInt()
            }
        val popupContent =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background =
                    GradientDrawable().apply {
                        setColor(backgroundColor)
                        cornerRadius = 12 * density
                    }
                elevation = 10 * density
                setPadding((18 * density).toInt(), (14 * density).toInt(), (18 * density).toInt(), (14 * density).toInt())
                addView(
                    TextView(this@MainActivity).apply {
                        text = statusText
                        textSize = 17f
                        setTypeface(Typeface.DEFAULT_BOLD)
                        setTextColor(Color.WHITE)
                    },
                )
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.tap_to_dismiss)
                        textSize = 13f
                        setTextColor(Color.WHITE)
                        alpha = 0.82f
                        setPadding(0, (6 * density).toInt(), 0, 0)
                    },
                )
                setOnClickListener { dismissStatusPopup() }
            }
        val popupWidth = (resources.displayMetrics.widthPixels - (32 * density).toInt()).coerceAtMost((520 * density).toInt())
        statusPopupWindow =
            PopupWindow(popupContent, popupWidth, WRAP_CONTENT, false).apply {
                isOutsideTouchable = true
                setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                elevation = 12 * density
            }
        content.post {
            statusPopupWindow?.takeIf { !it.isShowing }?.showAtLocation(
                content,
                Gravity.CENTER,
                0,
                0,
            )
        }
        statusPopupDismissRunnable =
            Runnable {
                dismissStatusPopup()
            }.also { dismissRunnable ->
                clockDisplayHandler.postDelayed(dismissRunnable, STATUS_POPUP_DURATION_MS)
            }
    }

    private fun dismissStatusPopup() {
        statusPopupDismissRunnable?.let(clockDisplayHandler::removeCallbacks)
        statusPopupDismissRunnable = null
        statusPopupWindow?.dismiss()
        statusPopupWindow = null
    }

    private fun showOrUpdateFirmwareUpdateModal() {
        val progress = AndroidSessionController.snapshotUiState().firmwareUpdateProgress
        if (progress == null) {
            dismissFirmwareUpdateDialog()
            return
        }

        if (firmwareUpdateDialog?.isShowing != true) {
            val density = resources.displayMetrics.density
            val container =
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((20 * density).toInt(), (10 * density).toInt(), (20 * density).toInt(), 0)
                    firmwareUpdateStatusView =
                        TextView(this@MainActivity).apply {
                            textSize = 15f
                            setTextColor("#1F2937".toColorInt())
                        }
                    addView(firmwareUpdateStatusView, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                    firmwareUpdateProgressBar =
                        ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                            max = 1000
                        }
                    addView(
                        firmwareUpdateProgressBar,
                        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                            topMargin = (12 * density).toInt()
                        },
                    )
                }
            firmwareUpdateDialog =
                AlertDialog.Builder(this)
                    .setTitle(firmwareUpdateDialogTitle(progress.productLabel))
                    .setView(container)
                    .create()
                    .apply {
                        setCanceledOnTouchOutside(false)
                        setCancelable(false)
                        showLogged(firmwareUpdateDialogTitle(progress.productLabel))
                    }
        }

        firmwareUpdateStatusView?.text = userFacingFirmwareUpdateStage(progress.stage, progress.productLabel)
        firmwareUpdateProgressBar?.let { bar ->
            bar.isIndeterminate = false
            bar.progress =
                if (progress.totalPages > 0) {
                    progress.completedPages.coerceIn(0, progress.totalPages) * 1000 / progress.totalPages
                } else {
                    firmwareUpdateStageBaseline(progress.stage)
                }
        }
    }

    private fun userFacingFirmwareUpdateStage(stage: String, productLabel: String): String =
        FirmwareUpdateUiText.stageLabel(stage, productLabel)

    private fun firmwareUpdateDialogTitle(productLabel: String): String =
        FirmwareUpdateUiText.dialogTitle(productLabel)

    private fun firmwareUpdateStageBaseline(stage: String): Int =
        when (stage) {
            "Preparing update" -> 50
            "Checking file" -> 120
            "Sending update" -> 250
            "Verifying update" -> 700
            "Restarting SignalSlinger" -> 950
            "Restarting Arducon" -> 950
            else -> 50
        }

    private fun dismissFirmwareUpdateDialog() {
        firmwareUpdateDialog?.dismiss()
        firmwareUpdateDialog = null
        firmwareUpdateProgressBar = null
        firmwareUpdateStatusView = null
    }

    // Keep portrait phones stacked, but let landscape phones use the wider split layout.
    private val isNarrowScreen: Boolean
        get() = resources.configuration.screenWidthDp < 600

    private val isExpandedScreen: Boolean
        get() = resources.configuration.screenWidthDp >= 960

    private fun tabletRow(): LinearLayout =
        LinearLayout(this).apply {
            orientation = if (isNarrowScreen) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (16 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }

    private fun tabletColumn(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        }

    private fun <T : View> weightedCard(view: T): T {
        view.layoutParams =
            if (isNarrowScreen) {
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val verticalMargin = (8 * resources.displayMetrics.density).toInt()
                    topMargin = verticalMargin
                    bottomMargin = verticalMargin
                }
            } else {
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                    val horizontalMargin = (8 * resources.displayMetrics.density).toInt()
                    marginStart = horizontalMargin
                    marginEnd = horizontalMargin
                }
            }
        return view
    }

    private fun <T : View> stackedCard(
        view: T,
        includeTopMargin: Boolean = true,
    ): T {
        view.layoutParams =
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                val verticalMargin = (8 * resources.displayMetrics.density).toInt()
                topMargin = if (includeTopMargin) verticalMargin else 0
                bottomMargin = verticalMargin
            }
        return view
    }

    private fun compactButtonRow(
        primaryLabel: String,
        primaryAction: () -> Unit,
        secondaryLabel: String,
        secondaryAction: () -> Unit,
    ): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
            addView(weightedButton(primaryLabel, onClick = primaryAction))
            addView(weightedButton(secondaryLabel, onClick = secondaryAction))
        }

    private fun compactLabeledRow(
        label: String,
        field: View,
        labelWidthDp: Int = 108,
        captureLabelView: ((TextView) -> Unit)? = null,
    ): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (6 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }

            addView(
                TextView(this@MainActivity).apply {
                    text = label
                    setTypeface(Typeface.DEFAULT_BOLD)
                    textSize = 13f
                    layoutParams =
                        LinearLayout.LayoutParams(
                            (labelWidthDp * resources.displayMetrics.density).toInt(),
                            WRAP_CONTENT,
                        ).apply {
                            val endMargin = (8 * resources.displayMetrics.density).toInt()
                            marginEnd = endMargin
                        }
                    maxLines = 2
                    captureLabelView?.invoke(this)
                },
            )

            field.layoutParams =
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            addView(field)
        }

    private fun stackedLabeledRow(
        label: String,
        field: View,
        captureLabelView: ((TextView) -> Unit)? = null,
    ): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (10 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }

            addView(
                TextView(this@MainActivity).apply {
                    text = label
                    setTypeface(Typeface.DEFAULT_BOLD)
                    textSize = 13f
                    layoutParams =
                        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                            val bottomMargin = (4 * resources.displayMetrics.density).toInt()
                            this.bottomMargin = bottomMargin
                        }
                    captureLabelView?.invoke(this)
                },
            )

            field.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            addView(field)
        }

    private fun summaryCard(state: com.openardf.serialslinger.session.DeviceSessionState): LinearLayout {
        val snapshot = state.snapshot ?: return cardLayout().apply { addView(sectionBody("No loaded SignalSlinger snapshot is available yet.")) }
        return cardLayout().apply {
            addView(sectionTitle("Connected Device"))
            addView(
                sectionBody(
                    buildString {
                        appendLine("Station ID: ${snapshot.settings.stationId}")
                        appendLine("Event: ${formatEventTypeLabel(snapshot.settings.eventType)}")
                        appendLine("Role: ${snapshot.settings.foxRole?.uiLabel ?: "<unknown>"}")
                        appendLine("Active frequency: ${FrequencySupport.formatFrequencyMhz(snapshot.settings.defaultFrequencyHz)}")
                        append("Software version: ${snapshot.info.softwareVersion ?: "<unknown>"}")
                    },
                ),
            )
        }
    }

    private fun deviceStatusCard(state: com.openardf.serialslinger.session.DeviceSessionState): LinearLayout {
        val snapshot = state.snapshot ?: return cardLayout()
        val status = snapshot.status
        val settings = snapshot.settings
        val derivedEventStatus =
            JvmTimeSupport.describeEventStatus(
                deviceReportedEventEnabled = status.eventEnabled,
                eventStateSummary = status.eventStateSummary,
                currentTimeCompact = settings.currentTimeCompact,
                startTimeCompact = settings.startTimeCompact,
                finishTimeCompact = settings.finishTimeCompact,
                startsInFallback = status.eventStartsInSummary,
                daysToRun = settings.daysToRun,
                sessionReport = status.sessionReport,
                sessionHistory = status.sessionHistory,
            )

        return cardLayout().apply {
            addView(sectionTitle("Device Status"))
            addView(
                sectionBody(
                    buildString {
                        appendLine("Derived event status: $derivedEventStatus")
                        if (advancedModeEnabled) appendLine(JvmTimeSupport.describeSessionHistory(status.sessionHistory))
                        appendLine("Starts in: ${status.eventStartsInSummary.orUnknown()}")
                        appendLine("Duration: ${JvmTimeSupport.describeEventDuration(settings.startTimeCompact, settings.finishTimeCompact, status.eventDurationSummary)}")
                        appendLine("Maximum ever temperature: ${formatTemperatureForUnit(status.maximumEverTemperatureC)}")
                        appendLine("Maximum temperature: ${formatTemperatureForUnit(status.maximumTemperatureC)}")
                        appendLine("Current temperature: ${formatTemperatureForUnit(status.temperatureC)}")
                        appendLine("Minimum temperature: ${formatTemperatureForUnit(status.minimumTemperatureC)}")
                        appendLine("Thermal shutdown threshold: ${formatTemperatureForUnit(status.thermalShutdownThresholdC)}")
                        appendLine("Internal battery: ${status.internalBatteryVolts?.let { "$it V" }.orUnknown()}")
                        appendLine("External battery: ${status.externalBatteryVolts?.let { "$it V" }.orUnknown()}")
                        append("Transmissions enabled: ${settings.transmissionsEnabled}")
                    },
                ),
            )
        }
    }

    private fun appMenuCard(uiState: AndroidUiState): LinearLayout {
        return cardLayout().apply {
            addView(sectionTitle("Menu"))
            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(weightedButton("Settings") { showSettingsDialog() })
                    addView(weightedButton("Tools") { showToolsDialog(uiState) })
                },
            )
        }
    }

    private fun actionsCard(
        latestLoadedDeviceName: String?,
        diagnosticsExpanded: Boolean,
    ): LinearLayout {
        return cardLayout().apply {
            addView(sectionTitle("Actions"))
            addView(
                disclosureButton(
                    label = "Developer Diagnostics",
                    expanded = diagnosticsExpanded,
                ) {
                    developerDiagnosticsExpanded = !developerDiagnosticsExpanded
                    saveDiagnosticsExpandedPreference()
                    renderContent()
                },
            )
        }
    }

    private fun showViewDialog(uiState: AndroidUiState) {
        val sessionViewState = uiState.sessionViewState
        val options =
            listOf(
                (if (developerDiagnosticsExpanded) "Hide Developer Diagnostics" else "Show Developer Diagnostics") to {
                    developerDiagnosticsExpanded = !developerDiagnosticsExpanded
                    saveDiagnosticsExpandedPreference()
                    renderContent()
                },
                (if (rawSerialVisible) "Hide Raw Serial Trace" else "Show Raw Serial Trace") to {
                    rawSerialVisible = !rawSerialVisible
                    saveRawSerialVisiblePreference()
                    renderContent()
                },
                (if (systemTimeVisible) "Hide System Time" else "Show System Time") to {
                    systemTimeVisible = !systemTimeVisible
                    saveSystemTimeVisiblePreference()
                    renderContent()
                },
                (if (deviceDataVisible) "Hide Device Data" else "Show Device Data") to {
                    deviceDataVisible = !deviceDataVisible
                    saveDeviceDataVisiblePreference()
                    renderContent()
                },
                "View Loaded Snapshot Text" to {
                    showLargeTextDialog(
                        title = "Loaded Snapshot",
                        text = sessionViewState?.state?.let(::renderLoadedSnapshot) ?: "No SignalSlinger snapshot is currently loaded.",
                    )
                },
                "View Recent Serial Trace" to {
                    showLargeTextDialog(
                        title = "Recent Serial Trace",
                        text = renderTrace(sessionViewState?.traceEntries.orEmpty()),
                    )
                },
            )
        AlertDialog.Builder(this)
            .setTitle("View")
            .setItems(options.map { it.first }.toTypedArray()) { _, which ->
                options[which].second.invoke()
            }
            .setNegativeButton("Close", null)
            .showLogged("View")
    }

    private fun showSettingsDialog() {
        val appVersionLabel = appVersionLabel()
        val championshipSettingsEnabled =
            ChampionshipSettingsSupport.canOfferChampionshipSettings(displayedTimedEventSettings)
        val labels = listOf(
            "Frequency Units (${if (frequencyDisplayUnit == AndroidFrequencyDisplayUnit.MHZ) "MHz" else "kHz"})",
            "Temperature Units (${if (temperatureDisplayUnit == AndroidTemperatureDisplayUnit.CELSIUS) "Celsius" else "Fahrenheit"})",
            "Device Time Setting (${deviceTimeSetModeDisplayName()})",
            "Event Schedule Setting Method (${if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.RELATIVE) "Relative" else "Absolute"})",
            "Default Event Length (${formatDefaultEventLength(defaultEventLengthMinutes)})",
            "Timed Event Default Frequencies",
            "Set Frequencies to Defaults",
            "${if (systemTimeVisible) "Hide" else "Show"} System Time",
            "${if (deviceDataVisible) "Hide" else "Show"} Device Data",
            "Set Events to Championships Settings",
            "About (Ver $appVersionLabel)",
        )
        val enabledRows = labels.indices.map { index ->
            when (index) {
                6 -> displayedTimedEventSettings != null
                9 -> championshipSettingsEnabled
                else -> true
            }
        }
        val adapter =
            object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
                override fun areAllItemsEnabled(): Boolean = false

                override fun isEnabled(position: Int): Boolean {
                    return enabledRows.getOrElse(position) { true }
                }

                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val view = super.getView(position, convertView, parent)
                    (view as? TextView)?.setTextColor(
                        if (isEnabled(position)) Color.BLACK else Color.GRAY,
                    )
                    return view
                }
            }
        AlertDialog.Builder(this)
            .setTitle("Settings")
            .setAdapter(adapter) { dialog, which ->
                when (which) {
                    0 -> showFrequencySettingsDialog()
                    1 -> showTemperatureSettingsDialog()
                    2 -> showDeviceTimeSettingDialog()
                    3 -> showScheduleTimeInputSettingDialog()
                    4 -> showDefaultEventLengthDialog()
                    5 -> showTimedEventDefaultFrequenciesDialog()
                    6 -> applyTimedEventDefaultFrequenciesFromSettings()
                    7 -> setSystemTimeVisible(!systemTimeVisible)
                    8 -> setDeviceDataVisible(!deviceDataVisible)
                    9 -> showChampionshipSettingsConfirmation()
                    10 -> showAboutDialog()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Close", null)
            .showLogged("Settings")
    }

    private fun showChampionshipSettingsConfirmation() {
        val settings = displayedTimedEventSettings ?: return
        if (!ChampionshipSettingsSupport.canOfferChampionshipSettings(settings)) {
            return
        }
        AlertDialog.Builder(this)
            .setMessage("Set all event speed settings to those used in most championships competitions?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ ->
                showChampionshipFrequencyWarningIfNeeded(settings)
            }
            .showLogged("Championships Speed Settings")
    }

    private fun showChampionshipFrequencyWarningIfNeeded(settings: DeviceSettings) {
        if (ChampionshipSettingsSupport.shouldWarnAboutFrequencies(settings)) {
            AlertDialog.Builder(this)
                .setMessage("The current frequency settings do not adhere to championships rules for all events.")
                .setPositiveButton("OK") { _, _ ->
                    showChampionshipFrequencySortIfNeeded(settings)
                }
                .showLogged("Frequency Settings Warning")
        } else {
            showChampionshipFrequencySortIfNeeded(settings)
        }
    }

    private fun showChampionshipFrequencySortIfNeeded(settings: DeviceSettings) {
        if (!ChampionshipSettingsSupport.frequencySortRequired(settings)) {
            AndroidSessionController.runChampionshipSettingsSubmit(
                context = this,
                sortFrequencies = false,
                source = "settings-menu",
            )
            return
        }
        AlertDialog.Builder(this)
            .setMessage("Sort frequencies from lowest to highest?")
            .setPositiveButton("Sort") { _, _ ->
                AndroidSessionController.runChampionshipSettingsSubmit(
                    context = this,
                    sortFrequencies = true,
                    source = "settings-menu",
                )
            }
            .setNegativeButton("Leave Unchanged") { _, _ ->
                AndroidSessionController.runChampionshipSettingsSubmit(
                    context = this,
                    sortFrequencies = false,
                    source = "settings-menu",
                )
            }
            .showLogged("Sort Frequencies")
    }

    private fun showFrequencySettingsDialog() {
        val labels = arrayOf("MHz", "kHz")
        AlertDialog.Builder(this)
            .setTitle("Frequency Units")
            .setSingleChoiceItems(labels, if (frequencyDisplayUnit == AndroidFrequencyDisplayUnit.MHZ) 0 else 1) { dialog, which ->
                setFrequencyDisplayUnit(if (which == 0) AndroidFrequencyDisplayUnit.MHZ else AndroidFrequencyDisplayUnit.KHZ)
                dialog.dismiss()
            }
            .setNegativeButton("Close", null)
            .showLogged("Frequency Units")
    }

    private fun showTemperatureSettingsDialog() {
        val labels = arrayOf("Celsius", "Fahrenheit")
        AlertDialog.Builder(this)
            .setTitle("Temperature Units")
            .setSingleChoiceItems(labels, if (temperatureDisplayUnit == AndroidTemperatureDisplayUnit.CELSIUS) 0 else 1) { dialog, which ->
                setTemperatureDisplayUnit(
                    if (which == 0) {
                        AndroidTemperatureDisplayUnit.CELSIUS
                    } else {
                        AndroidTemperatureDisplayUnit.FAHRENHEIT
                    },
                )
                dialog.dismiss()
            }
            .setNegativeButton("Close", null)
            .showLogged("Temperature Units")
    }

    private fun showDeviceTimeSettingDialog() {
        val labels = arrayOf("Automatic", "Semi-Automatic", "Manual")
        AlertDialog.Builder(this)
            .setTitle("Device Time Setting")
            .setSingleChoiceItems(labels, deviceTimeSetMode.ordinal) { dialog, which ->
                setDeviceTimeSetMode(
                    AndroidDeviceTimeSetMode.entries[which],
                )
                dialog.dismiss()
            }
            .setNegativeButton("Close", null)
            .showLogged("Device Time Setting")
    }

    private fun showScheduleTimeInputSettingDialog() {
        val labels = arrayOf("Absolute", "Relative")
        AlertDialog.Builder(this)
            .setTitle("Schedule Time Setting")
            .setSingleChoiceItems(labels, if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.ABSOLUTE) 0 else 1) { dialog, which ->
                if (startTimeFinishAdjustmentDialogOpen || lastsDurationDialogOpen || multiDayDurationGuardDialogOpen) {
                    dialog.dismiss()
                    return@setSingleChoiceItems
                }
                scheduleTimeInputMode =
                    if (which == 0) {
                        AndroidScheduleTimeInputMode.ABSOLUTE
                    } else {
                        AndroidScheduleTimeInputMode.RELATIVE
                    }
                if (scheduleTimeInputMode == AndroidScheduleTimeInputMode.ABSOLUTE) {
                    clearRelativeScheduleDisplayOverrides()
                }
                saveScheduleTimeInputModePreference()
                renderContent()
                dialog.dismiss()
            }
            .setNegativeButton("Close", null)
            .showLogged("Schedule Time Setting")
    }

    private fun showDefaultEventLengthDialog() {
        val dialogHorizontalPadding = (16 * resources.displayMetrics.density).toInt()
        val previewView =
            sectionBody("").apply {
                setTextColor("#2F5EA6".toColorInt())
                setTypeface(Typeface.DEFAULT_BOLD)
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, (12 * resources.displayMetrics.density).toInt())
            }
        val pickerLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, 0)
                addView(previewView)
            }

        val initialHours = (defaultEventLengthMinutes / 60).coerceIn(0, 24)
        val initialMinutes = (defaultEventLengthMinutes % 60).coerceIn(0, 55)
        val hourDigits = initialHours.toString().padStart(2, '0')
        val tensSpinner = digitSpinner((0..2).toList(), hourDigits[0].digitToInt())
        val onesSpinner = digitSpinner((0..9).toList(), hourDigits[1].digitToInt())
        val minuteOptions = (0..55 step 5).map { it.toString().padStart(2, '0') }
        val minuteSpinner = dialogSelectionSpinner(minuteOptions, initialMinutes.toString().padStart(2, '0'), emphasized = true)

        val row =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(tensSpinner)
                addView(onesSpinner)
                addView(pickerContextLabel("h", emphasized = true))
                addView(minuteSpinner)
                addView(pickerContextLabel("m", emphasized = true))
            }
        pickerLayout.addView(row, 0)
        pickerLayout.addView(
            sectionBody("Range: 10 minutes to 24 hours."),
        )

        val currentMinutes: () -> Int = {
            val rawHours = ((tensSpinner.selectedItem as Int) * 10) + (onesSpinner.selectedItem as Int)
            val boundedHours = rawHours.coerceIn(0, 24)
            if (boundedHours != rawHours) {
                val boundedText = boundedHours.toString().padStart(2, '0')
                setSpinnerSelectionByValue(tensSpinner, (0..2).toList(), boundedText[0].digitToInt())
                setSpinnerSelectionByValue(onesSpinner, (0..9).toList(), boundedText[1].digitToInt())
            }
            (boundedHours * 60) + (minuteSpinner.selectedItem as String).toInt()
        }

        val refreshSelection = {
            val minutes = currentMinutes()
            previewView.text =
                if (minutes in 10..(24 * 60)) {
                    "Default finish offset: ${formatDefaultEventLength(minutes)}"
                } else {
                    "Choose between 10 minutes and 24 hours."
                }
        }
        wireDigitSpinner(tensSpinner, refreshSelection)
        wireDigitSpinner(onesSpinner, refreshSelection)
        wireImmediateSelectionSpinner(minuteSpinner, initialMinutes.toString().padStart(2, '0')) { _ -> refreshSelection() }
        refreshSelection.invoke()

        AlertDialog.Builder(this)
            .setTitle("Default Event Length")
            .setView(pickerLayout)
            .setPositiveButton("OK") { _, _ ->
                setDefaultEventLengthMinutes(currentMinutes())
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Default Event Length")
    }

    private fun showTimedEventDefaultFrequenciesDialog() {
        val dialogHorizontalPadding = (20 * resources.displayMetrics.density).toInt()
        val dialogVerticalPadding = (12 * resources.displayMetrics.density).toInt()
        val currentDefaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(timedEventDefaultFrequencies)

        fun frequencyField(initialFrequencyHz: Long): EditText {
            return EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                imeOptions = EditorInfo.IME_ACTION_DONE
                setText(timedEventDefaultFrequencyText(initialFrequencyHz))
                setSelection(text.length)
            }
        }

        fun frequencyRow(label: String, field: EditText): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(
                    TextView(this@MainActivity).apply {
                        text = label
                        textSize = 14f
                        setTextColor("#1F1F1F".toColorInt())
                    },
                )
                addView(field)
            }
        }

        fun parseTimedEventDefaultFrequency(fieldLabel: String, rawValue: String): Long {
            val parsedFrequencyHz = FrequencySupport.parseFrequencyHz(rawValue)
                ?: throw IllegalArgumentException("$fieldLabel must be a valid MHz value between 3.50 and 3.70.")
            require(parsedFrequencyHz in FrequencySupport.minimumTimedEventFrequencyHz..FrequencySupport.maximumTimedEventFrequencyHz) {
                "$fieldLabel must be between 3.50 and 3.70 MHz."
            }
            return parsedFrequencyHz
        }

        val frequency1Field = frequencyField(currentDefaults.frequency1Hz)
        val frequency2Field = frequencyField(currentDefaults.frequency2Hz)
        val frequency3Field = frequencyField(currentDefaults.frequency3Hz)
        val frequencyBField = frequencyField(currentDefaults.frequencyBHz)
        val helperText =
            TextView(this).apply {
                text = getString(R.string.timed_event_frequency_help)
                textSize = 13f
                setTextColor("#5F6368".toColorInt())
            }

        val contentView =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dialogHorizontalPadding, dialogVerticalPadding, dialogHorizontalPadding, 0)
                addView(frequencyRow("Frequency 1", frequency1Field))
                addView(frequencyRow("Frequency 2", frequency2Field))
                addView(frequencyRow("Frequency 3", frequency3Field))
                addView(frequencyRow("Frequency B", frequencyBField))
                addView(helperText)
            }

        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Timed Event Default Frequencies")
                .setView(contentView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .showLogged("Timed Event Default Frequencies")

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            try {
                timedEventDefaultFrequencies =
                    FrequencySupport.sanitizeTimedEventDefaultFrequencies(
                        TimedEventDefaultFrequencies(
                            frequency1Hz = parseTimedEventDefaultFrequency("Frequency 1", frequency1Field.text.toString()),
                            frequency2Hz = parseTimedEventDefaultFrequency("Frequency 2", frequency2Field.text.toString()),
                            frequency3Hz = parseTimedEventDefaultFrequency("Frequency 3", frequency3Field.text.toString()),
                            frequencyBHz = parseTimedEventDefaultFrequency("Frequency B", frequencyBField.text.toString()),
                        ),
                    )
                saveTimedEventDefaultFrequenciesPreference()
                dialog.dismiss()
                maybeShowStatusPopup("Saved timed event default frequencies.", isError = false)
            } catch (exception: IllegalArgumentException) {
                maybeShowStatusPopup(exception.message ?: "Invalid timed event default frequency.", isError = true)
            }
        }
    }

    private fun applyTimedEventDefaultFrequenciesFromSettings() {
        val defaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(timedEventDefaultFrequencies)
        if (displayedTimedEventSettings == null && !isPreviewModeActive()) {
            maybeShowStatusPopup("Load Timed Event Settings first.", isError = true)
            return
        }
        runTimedEventSettingsChangeWithCloneTemplateGuard {
            if (isPreviewModeActive()) {
                updatePreviewSettings { settings ->
                    FrequencySupport.applyTimedEventDefaultFrequencies(settings, defaults)
                }
                maybeShowStatusPopup("Applied default frequencies to preview timed event settings.", isError = false)
                return@runTimedEventSettingsChangeWithCloneTemplateGuard
            }
            AndroidSessionController.runTimedEventFrequencyDefaultsSubmit(
                context = this,
                defaults = defaults,
                source = "settings-menu",
            )
        }
    }

    private fun showLastsDurationDialog(
        initialDuration: Duration,
        onSelected: (Duration) -> Unit,
    ) {
        val dialogHorizontalPadding = (16 * resources.displayMetrics.density).toInt()
        val previewView =
            sectionBody("").apply {
                setTextColor("#2F5EA6".toColorInt())
                setTypeface(Typeface.DEFAULT_BOLD)
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, (12 * resources.displayMetrics.density).toInt())
            }
        val pickerLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, 0)
                addView(previewView)
            }

        val initialMinutes = JvmTimeSupport.roundDurationMinutesToNearestFive(initialDuration).toMinutes()
        val hourDigits = (initialMinutes / 60).toInt().coerceIn(0, 480).toString().padStart(3, '0')
        val hundredsSpinner = digitSpinner((0..4).toList(), hourDigits[0].digitToInt())
        val tensSpinner = digitSpinner((0..9).toList(), hourDigits[1].digitToInt())
        val onesSpinner = digitSpinner((0..9).toList(), hourDigits[2].digitToInt())
        val minuteOptions = (0..55 step 5).map { it.toString().padStart(2, '0') }
        val minuteSpinner = dialogSelectionSpinner(minuteOptions, (initialMinutes % 60).toString().padStart(2, '0'), emphasized = true)

        val row =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(hundredsSpinner)
                addView(tensSpinner)
                addView(onesSpinner)
                addView(pickerContextLabel("h", emphasized = true))
                addView(minuteSpinner)
                addView(pickerContextLabel("m", emphasized = true))
            }
        pickerLayout.addView(row, 0)

        val currentMinutes: () -> Int = {
            val rawHours =
                ((hundredsSpinner.selectedItem as Int) * 100) +
                    ((tensSpinner.selectedItem as Int) * 10) +
                    (onesSpinner.selectedItem as Int)
            val boundedHours = rawHours.coerceIn(0, 480)
            if (boundedHours != rawHours) {
                val boundedText = boundedHours.toString().padStart(3, '0')
                setSpinnerSelectionByValue(hundredsSpinner, (0..4).toList(), boundedText[0].digitToInt())
                setSpinnerSelectionByValue(tensSpinner, (0..9).toList(), boundedText[1].digitToInt())
                setSpinnerSelectionByValue(onesSpinner, (0..9).toList(), boundedText[2].digitToInt())
            }
            (boundedHours * 60) + (minuteSpinner.selectedItem as String).toInt()
        }

        val refreshSelection = {
            val minutes = currentMinutes()
            previewView.text =
                if (minutes > 0) {
                    "Event duration: ${JvmTimeSupport.formatDurationHoursMinutesCompact(Duration.ofMinutes(minutes.toLong()))}"
                } else {
                    "Choose at least 5 minutes."
                }
        }
        wireDigitSpinner(hundredsSpinner, refreshSelection)
        wireDigitSpinner(tensSpinner, refreshSelection)
        wireDigitSpinner(onesSpinner, refreshSelection)
        wireImmediateSelectionSpinner(minuteSpinner, (initialMinutes % 60).toString().padStart(2, '0')) { _ -> refreshSelection() }
        refreshSelection.invoke()

        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Duration")
                .setView(pickerLayout)
                .setPositiveButton("OK") { _, _ ->
                    val minutes = currentMinutes()
                    if (minutes <= 0) {
                        AndroidSessionController.recordStatus("Event duration must be at least 5 minutes.", isError = true)
                    } else {
                        onSelected(Duration.ofMinutes(minutes.toLong()))
                    }
                }
                .setNegativeButton("Cancel", null)
                .create()
        dialog.setOnDismissListener { lastsDurationDialogOpen = false }
        lastsDurationDialogOpen = true
        dialog.showLogged("Duration")
    }

    private fun showAboutDialog() {
        val aboutText =
            SpannableStringBuilder().apply {
                append("App Version: ${appVersionLabel()}\n")
                append("Build Date (UTC): ${BuildConfig.BUILD_DATE_UTC}\n")
                append("Package: $packageName\n")
                append("Project: ")
                val linkStart = length
                append(BuildConfig.PROJECT_URL)
                setSpan(URLSpan(BuildConfig.PROJECT_URL), linkStart, length, 0)
                append("\n")
                append("License: ")
                val licenseLinkStart = length
                append(BuildConfig.LICENSE_LABEL)
                setSpan(URLSpan(BuildConfig.LICENSE_URL), licenseLinkStart, length, 0)
            }
        val aboutView =
            TextView(this).apply {
                text = aboutText
                val horizontalPadding = (20 * resources.displayMetrics.density).toInt()
                val topPadding = (8 * resources.displayMetrics.density).toInt()
                setPadding(horizontalPadding, topPadding, horizontalPadding, 0)
                autoLinkMask = 0
                linksClickable = true
                movementMethod = LinkMovementMethod.getInstance()
                setTextColor("#111827".toColorInt())
                textSize = 15f
            }
        AlertDialog.Builder(this)
            .setTitle("About SerialSlinger")
            .setView(aboutView)
            .setPositiveButton("Close", null)
            .showLogged("About SerialSlinger")
    }

    private fun appVersionLabel(): String {
        return runCatching {
            val packageInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(packageName, 0)
                }
            packageInfo.versionName ?: "unknown"
        }.getOrDefault("unknown")
    }

    private fun installFrequencyDisplayUnitToggle(
        view: View,
        labelView: TextView?,
        extraTouchTarget: View? = null,
    ) {
        installDelayedLongPressToggle(view, labelView, extraTouchTarget) {
            performAnimatedToggle(view, labelView) {
                toggleFrequencyDisplayUnit()
            }
        }
    }

    private fun installTemperatureDisplayUnitToggle(
        view: View,
        labelView: TextView?,
        extraTouchTarget: View? = null,
    ) {
        installDelayedLongPressToggle(view, labelView, extraTouchTarget) {
            performAnimatedToggle(view, labelView) {
                toggleTemperatureDisplayUnit()
            }
        }
    }

    private fun installDeviceTimeSettingToggle(
        view: View,
        labelView: TextView?,
        extraTouchTarget: View? = null,
    ) {
        val onLongPress = {
            performAnimatedToggle(view, labelView) {
                toggleDeviceTimeSetMode()
            }
        }
        installLongPressGesture(view, allowShortTap = true, onLongPress = onLongPress)
        labelView?.let { label ->
            installLongPressGesture(label, allowShortTap = true, onLongPress = onLongPress)
        }
        extraTouchTarget?.takeIf { it !== view && it !== labelView }?.let { target ->
            installLongPressGesture(target, allowShortTap = false, onLongPress = onLongPress)
        }
    }

    private fun performAnimatedToggle(
        view: View,
        labelView: TextView?,
        onToggle: () -> Unit,
    ) {
        animateToggleFeedback(view, labelView)
        clockDisplayHandler.postDelayed(onToggle, 220L)
    }

    private fun performAnimatedToggleGroup(
        targets: List<Pair<View, TextView?>>,
        onToggle: () -> Unit,
    ) {
        targets.forEach { (view, labelView) ->
            animateToggleFeedback(view, labelView)
        }
        clockDisplayHandler.postDelayed(onToggle, 220L)
    }

    private fun installDelayedLongPressToggle(
        view: View,
        labelView: TextView?,
        extraTouchTarget: View? = null,
        onLongPress: () -> Unit,
    ) {
        installLongPressGesture(view, allowShortTap = true, onLongPress = onLongPress)
        labelView?.let { label ->
            installLongPressGesture(label, allowShortTap = false, onLongPress = onLongPress)
        }
        extraTouchTarget?.takeIf { it !== view && it !== labelView }?.let { target ->
            installLongPressGesture(target, allowShortTap = false, onLongPress = onLongPress)
        }
    }

    private fun installLongPressGesture(
        view: View,
        allowShortTap: Boolean,
        onLongPress: () -> Unit,
    ) {
        val touchSlop = ViewConfiguration.get(view.context).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var movedBeyondTap = false
        var longPressTriggered = false
        var longPressRunnable: Runnable? = null
        view.setOnTouchListener { touchedView, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    movedBeyondTap = false
                    longPressTriggered = false
                    longPressRunnable =
                        Runnable {
                            longPressTriggered = true
                            onLongPress()
                        }.also { runnable ->
                            clockDisplayHandler.postDelayed(runnable, CUSTOM_LONG_PRESS_TIMEOUT_MS)
                        }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop) {
                        movedBeyondTap = true
                        longPressRunnable?.let(clockDisplayHandler::removeCallbacks)
                        longPressRunnable = null
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    longPressRunnable?.let(clockDisplayHandler::removeCallbacks)
                    longPressRunnable = null
                    if (!movedBeyondTap && !longPressTriggered && allowShortTap) {
                        touchedView.performClick()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    longPressRunnable?.let(clockDisplayHandler::removeCallbacks)
                    longPressRunnable = null
                    true
                }
                else -> false
            }
        }
    }

    private fun setFrequencyDisplayUnit(unit: AndroidFrequencyDisplayUnit) {
        if (frequencyDisplayUnit == unit) {
            return
        }
        frequencyDisplayUnit = unit
        saveFrequencyDisplayUnitPreference()
        AndroidSessionController.recordStatus(
            "Frequency units set to ${if (unit == AndroidFrequencyDisplayUnit.MHZ) "MHz" else "kHz"}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun toggleFrequencyDisplayUnit() {
        setFrequencyDisplayUnit(
            if (frequencyDisplayUnit == AndroidFrequencyDisplayUnit.MHZ) {
                AndroidFrequencyDisplayUnit.KHZ
            } else {
                AndroidFrequencyDisplayUnit.MHZ
            },
        )
    }

    private fun setTemperatureDisplayUnit(unit: AndroidTemperatureDisplayUnit) {
        if (temperatureDisplayUnit == unit) {
            return
        }
        temperatureDisplayUnit = unit
        saveTemperatureDisplayUnitPreference()
        AndroidSessionController.recordStatus(
            "Temperature units set to ${if (unit == AndroidTemperatureDisplayUnit.CELSIUS) "Celsius" else "Fahrenheit"}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun toggleTemperatureDisplayUnit() {
        setTemperatureDisplayUnit(
            if (temperatureDisplayUnit == AndroidTemperatureDisplayUnit.CELSIUS) {
                AndroidTemperatureDisplayUnit.FAHRENHEIT
            } else {
                AndroidTemperatureDisplayUnit.CELSIUS
            },
        )
    }

    private fun setDeviceTimeSetMode(mode: AndroidDeviceTimeSetMode) {
        if (deviceTimeSetMode == mode) {
            return
        }
        deviceTimeSetMode = mode
        saveDeviceTimeSetModePreference()
        AndroidSessionController.recordStatus(
            "Device Time Setting is now ${deviceTimeSetModeDisplayName(mode)}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun toggleDeviceTimeSetMode() {
        setDeviceTimeSetMode(
            when (deviceTimeSetMode) {
                AndroidDeviceTimeSetMode.AUTOMATIC -> AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
                AndroidDeviceTimeSetMode.SEMI_AUTOMATIC -> AndroidDeviceTimeSetMode.MANUAL
                AndroidDeviceTimeSetMode.MANUAL -> AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
            },
        )
    }

    private fun setDefaultEventLengthMinutes(minutes: Int) {
        val validatedMinutes = validateDefaultEventLengthMinutes(minutes)
        if (defaultEventLengthMinutes == validatedMinutes) {
            return
        }
        defaultEventLengthMinutes = validatedMinutes
        relativeFinishDisplaySelectionOverride = defaultEventLengthRelativeSelection()
        saveDefaultEventLengthPreference()
        AndroidSessionController.recordStatus(
            "Default Event Length is now ${formatDefaultEventLength(validatedMinutes)}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun setSystemTimeVisible(isVisible: Boolean) {
        if (systemTimeVisible == isVisible) {
            return
        }
        systemTimeVisible = isVisible
        saveSystemTimeVisiblePreference()
        AndroidSessionController.recordStatus(
            "System Time is now ${if (isVisible) "shown" else "hidden"}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun setDeviceDataVisible(isVisible: Boolean) {
        if (deviceDataVisible == isVisible) {
            return
        }
        deviceDataVisible = isVisible
        saveDeviceDataVisiblePreference()
        AndroidSessionController.recordStatus(
            "Device Data is now ${if (isVisible) "shown" else "hidden"}.",
            isError = false,
        )
        renderContent()
        clockDisplayHandler.post { animateHeaderStatusFeedback() }
    }

    private fun animateToggleFeedback(
        primaryView: View,
        labelView: TextView?,
    ) {
        animateFeedback(primaryView, labelView, playSound = true)
    }

    private fun animateFeedback(
        primaryView: View,
        labelView: TextView?,
        playSound: Boolean,
    ) {
        if (playSound) {
            primaryView.playSoundEffect(SoundEffectConstants.CLICK)
        }
        val highlightColor = "#2F5EA6".toColorInt()
        listOfNotNull(primaryView, labelView).forEach { view ->
            view.animate().cancel()
            view.animate()
                .scaleX(1.04f)
                .scaleY(1.04f)
                .setDuration(90L)
                .withEndAction {
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140L)
                        .start()
                }
                .start()
            if (view is TextView) {
                val originalColor = view.currentTextColor
                val originalTypeface = view.typeface
                view.setTextColor(highlightColor)
                view.setTypeface(originalTypeface, Typeface.BOLD)
                clockDisplayHandler.postDelayed(
                    {
                        view.setTextColor(originalColor)
                        view.typeface = originalTypeface
                    },
                    260L,
                )
            }
        }
    }

    private fun animateHeaderStatusFeedback() {
        headerStatusMessageView?.let { messageView ->
            animateFeedback(messageView, null, playSound = false)
        }
    }

    private fun showToolsDialog(uiState: AndroidUiState) {
        data class ToolOption(
            val label: String,
            val advancedModeItem: Boolean = false,
            val action: () -> Unit,
        )
        val loadedProductName = uiState.sessionViewState?.state?.snapshot?.info?.productName.orEmpty()
        val isLoadedArducon = loadedProductName.equals("Arducon", ignoreCase = true)
        val isLoadedSignalSlinger = loadedProductName.equals("SignalSlinger", ignoreCase = true) || loadedProductName.isBlank()

        val options =
            buildList<ToolOption> {
                if (isRunningInAndroidEmulator()) {
                    add(
                        ToolOption(
                            label =
                                if (isEmulatorDirectSerialTarget(uiState.latestLoadedTarget)) {
                                    "Refresh Emulator SignalSlinger"
                                } else {
                                    "Load Emulator SignalSlinger"
                                },
                        ) {
                            AndroidSessionController.runProbe(
                                context = applicationContext,
                                requestedTargets = emulatorDirectSerialTargets(),
                                source = "tools",
                            )
                        },
                    )
                }
                add(
                    ToolOption("Send Command To ${loadedProductName.takeIf { it.isNotBlank() } ?: "Device"}") {
                        showSendCommandDialog(uiState)
                    },
                )
                if (isLoadedSignalSlinger) {
                    add(
                        ToolOption("Update SignalSlinger Firmware") {
                            showSignalSlingerUpdateConfirmation(uiState)
                        },
                    )
                }
                if (isLoadedArducon) {
                    add(
                        ToolOption("Update Arducon Firmware") {
                            showArduconUpdateConfirmation(uiState)
                        },
                    )
                }
                add(
                    ToolOption(
                        if (automaticFirmwareUpdatesEnabled) {
                            "Disable Automatic Firmware Updates"
                        } else {
                            "Enable Automatic Firmware Updates"
                        },
                    ) {
                        setAutomaticFirmwareUpdatesEnabled(!automaticFirmwareUpdatesEnabled)
                    },
                )
                add(
                    ToolOption("Session Logs") {
                        showAndroidSessionLogsDialog()
                    },
                )
                if (advancedModeEnabled) {
                    add(
                        ToolOption("Temperature Logs", advancedModeItem = true) {
                            showTemperatureLogsDialog()
                        },
                    )
                    add(
                        ToolOption(
                            label =
                                if (uiState.temperatureLoggingEnabled) {
                                    "Stop Logging Temperature"
                                } else {
                                    "Start New Temperature Log"
                                },
                            advancedModeItem = true,
                        ) {
                            if (!uiState.temperatureLoggingEnabled && !temperatureLoggingSupported(uiState)) {
                                showTemperatureLoggingUnsupportedDialog(uiState)
                                return@ToolOption
                            }
                            AndroidSessionController.setTemperatureLoggingEnabled(
                                context = applicationContext,
                                enabled = !uiState.temperatureLoggingEnabled,
                            )
                            renderContent()
                        },
                    )
                    add(
                        ToolOption("Disable Advanced Mode", advancedModeItem = true) {
                            setAdvancedModeEnabled(false)
                        },
                    )
                } else {
                    add(
                        ToolOption("Enable Advanced Mode...") {
                            showEnableAdvancedModeDialog()
                        },
                    )
                }
            }
        val adapter =
            object : ArrayAdapter<ToolOption>(this, android.R.layout.simple_list_item_1, options) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val view = super.getView(position, convertView, parent)
                    val textView = view.findViewById<TextView>(android.R.id.text1)
                    val option = getItem(position)
                    textView.text = option?.label.orEmpty()
                    if (advancedModeEnabled && option?.advancedModeItem == true) {
                        textView.setTextColor("#2F5EA6".toColorInt())
                        textView.setTypeface(Typeface.DEFAULT_BOLD)
                    } else {
                        textView.setTextColor("#1F1F1F".toColorInt())
                        textView.setTypeface(Typeface.DEFAULT)
                    }
                    return view
                }
            }
        AlertDialog.Builder(this)
            .setTitle("Tools")
            .setAdapter(adapter) { _, which ->
                options[which].action.invoke()
            }
            .setNegativeButton("Close", null)
            .showLogged("Tools")
    }

    private fun showSignalSlingerUpdateConfirmation(uiState: AndroidUiState) {
        val version = uiState.sessionViewState?.state?.snapshot?.info?.softwareVersion?.takeIf { it.isNotBlank() } ?: "unknown"
        val hardware = uiState.sessionViewState?.state?.snapshot?.info?.hardwareBuild?.takeIf { it.isNotBlank() } ?: "unknown"
        val forcedHardwareBoard = forcedHardwareUpdateBoard(hardware)
        val forcedHardwareLabel =
            forcedHardwareBoard?.let { board -> "Force ${forcedHardwareDisplayName(board)} Update" } ?: "Force Hardware Update"
        val modeLabels = arrayOf("Update Connected Device", forcedHardwareLabel)
        val density = resources.displayMetrics.density
        val modeGroup =
            RadioGroup(this).apply {
                orientation = RadioGroup.VERTICAL
                modeLabels.forEachIndexed { index, label ->
                    addView(
                        RadioButton(this@MainActivity).apply {
                            id = View.generateViewId()
                            text = label
                            textSize = 16f
                            tag = index
                            isChecked = index == 0
                        },
                        RadioGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
                    )
                }
            }
        val content =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((20 * density).toInt(), (8 * density).toInt(), (20 * density).toInt(), 0)
                addView(
                    TextView(this@MainActivity).apply {
                        text =
                            getString(
                                R.string.firmware_update_confirmation,
                                version,
                                hardware,
                                forcedHardwareUpdateHelpText(forcedHardwareBoard),
                            )
                        textSize = 15f
                        setTextColor("#1F2937".toColorInt())
                    },
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
                )
                addView(
                    modeGroup,
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                        topMargin = (10 * density).toInt()
                    },
                )
            }
        val scrollableContent =
            ScrollView(this).apply {
                isFillViewport = false
                addView(content)
            }
        AlertDialog.Builder(this)
            .setTitle("Update SignalSlinger")
            .setView(scrollableContent)
            .setPositiveButton("Update") { _, _ ->
                val selectedMode =
                    modeGroup.findViewById<RadioButton>(modeGroup.checkedRadioButtonId)?.tag as? Int ?: 0
                when (selectedMode) {
                    1 -> {
                        if (forcedHardwareBoard == null) {
                            chooseSignalSlingerHardwareOverrideBoard("Force Hardware Update") { overrideBoard ->
                                chooseSignalSlingerUpdateSource { requestedVersion ->
                                    startAndroidSignalSlingerUpdate(overrideBoard, recoverAlreadyWaiting = true, requestedVersion = requestedVersion)
                                }
                            }
                        } else {
                            confirmForcedHardwareUpdate(forcedHardwareBoard) {
                                chooseSignalSlingerUpdateSource { requestedVersion ->
                                    startAndroidSignalSlingerUpdate(forcedHardwareBoard, recoverAlreadyWaiting = true, requestedVersion = requestedVersion)
                                }
                            }
                        }
                    }
                    else -> {
                        chooseSignalSlingerUpdateSource { requestedVersion ->
                            startAndroidSignalSlingerUpdate(overrideBoard = null, recoverAlreadyWaiting = false, requestedVersion = requestedVersion)
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update SignalSlinger")
    }

    private fun showArduconUpdateConfirmation(uiState: AndroidUiState) {
        val snapshot = uiState.sessionViewState?.state?.snapshot
        if (!snapshot?.info?.productName.equals("Arducon", ignoreCase = true)) {
            showLargeTextDialog("Update Arducon", "Load the attached Arducon before starting an Arducon update.")
            return
        }
        val version = snapshot?.info?.softwareVersion?.takeIf { it.isNotBlank() } ?: "unknown"
        val hardware = snapshot?.info?.hardwareBuild?.takeIf { it.isNotBlank() } ?: "unknown"
        AlertDialog.Builder(this)
            .setTitle("Update Arducon")
            .setMessage(
                "SerialSlinger will check for the latest update for this Arducon.\n\n" +
                    "Current firmware: $version\n" +
                    "Hardware: $hardware\n\n" +
                    "If the latest update cannot be downloaded, SerialSlinger can use a resident update file when one is available.",
            )
            .setPositiveButton("Update") { _, _ ->
                chooseArduconUpdateSource { requestedVersion ->
                    startAndroidArduconUpdate(requestedVersion)
                }
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update Arducon")
    }

    private fun forcedHardwareUpdateBoard(hardwareBuild: String): String? =
        when {
            SignalSlingerFirmwareUpdate.hardwareMatchesBoard(hardwareBuild, "HW-3.4") -> "HW-3.5"
            SignalSlingerFirmwareUpdate.hardwareMatchesBoard(hardwareBuild, "HW-3.5") -> "HW-3.4"
            else -> null
        }

    private fun forcedHardwareUpdateHelpText(forcedHardwareBoard: String?): String =
        if (forcedHardwareBoard == null) {
            "Use Force Hardware Update only when SignalSlinger no longer loads normally after an interrupted update."
        } else {
            "Use Force ${forcedHardwareDisplayName(forcedHardwareBoard)} Update only when SignalSlinger no longer loads normally after an interrupted update. " +
                "SerialSlinger will use the opposite hardware update because the connected device reports the other hardware version."
        }

    private fun forcedHardwareDisplayName(board: String): String =
        "${board.removePrefix("HW-")} HW"

    private fun confirmForcedHardwareUpdate(
        board: String,
        onConfirmed: () -> Unit,
    ) {
        AlertDialog.Builder(this)
            .setTitle("Update SignalSlinger")
            .setMessage(
                "Force ${forcedHardwareDisplayName(board)} Update will install the update for physical hardware $board.\n\n" +
                    "SerialSlinger selected this because the connected device reports the other hardware version. " +
                    "Only continue if SignalSlinger no longer loads normally after an interrupted update.",
            )
            .setPositiveButton("Force ${forcedHardwareDisplayName(board)} Update") { _, _ ->
                onConfirmed()
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update SignalSlinger")
    }

    private fun chooseSignalSlingerHardwareOverrideBoard(
        modeLabel: String,
        onSelected: (String) -> Unit,
    ) {
        val options = arrayOf("HW-3.5", "HW-3.4")
        AlertDialog.Builder(this)
            .setTitle("Update SignalSlinger")
            .setItems(options) { _, which ->
                confirmSignalSlingerHardwareOverrideBoard(modeLabel, options[which], onSelected)
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update SignalSlinger")
    }

    private fun confirmSignalSlingerHardwareOverrideBoard(
        modeLabel: String,
        board: String,
        onConfirmed: (String) -> Unit,
    ) {
        AlertDialog.Builder(this)
            .setTitle("Update SignalSlinger")
            .setMessage(
                "$modeLabel will install the update for physical hardware $board.\n\n" +
                    "Only continue if the connected SignalSlinger board is actually $board.",
            )
            .setPositiveButton("Use $board") { _, _ ->
                onConfirmed(board)
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update SignalSlinger")
    }

    private fun chooseSignalSlingerUpdateSource(onSelected: (String?) -> Unit) {
        chooseFirmwareUpdateSource(
            productName = "SignalSlinger",
            onLatestSelected = { onSelected(null) },
            onSpecificSelected = { askSignalSlingerUpdateVersion(onSelected) },
        )
    }

    private fun chooseArduconUpdateSource(onSelected: (String?) -> Unit) {
        chooseFirmwareUpdateSource(
            productName = "Arducon",
            onLatestSelected = { onSelected(null) },
            onSpecificSelected = { askArduconUpdateVersion(onSelected) },
        )
    }

    private fun chooseFirmwareUpdateSource(
        productName: String,
        onLatestSelected: () -> Unit,
        onSpecificSelected: () -> Unit,
    ) {
        val options = arrayOf(
            "Latest Version",
            "Specific Version",
        )
        var selectedIndex = 0
        AlertDialog.Builder(this)
            .setTitle("Choose $productName Firmware")
            .setMessage(
                "Select which firmware release SerialSlinger should use for this update.",
            )
            .setSingleChoiceItems(options, selectedIndex) { _, which ->
                selectedIndex = which
            }
            .setPositiveButton("Continue") { _, _ ->
                if (selectedIndex == 0) {
                    onLatestSelected()
                } else {
                    onSpecificSelected()
                }
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Choose $productName Firmware")
    }

    private fun askSignalSlingerUpdateVersion(onSelected: (String?) -> Unit) {
        val input =
            EditText(this).apply {
                hint = "2.0.2"
                setSingleLine(true)
                setText("2.0.2")
                selectAll()
            }
        AlertDialog.Builder(this)
            .setTitle("Update SignalSlinger")
            .setMessage("Enter the SignalSlinger firmware version to download.")
            .setView(input)
            .setPositiveButton("Update") { _, _ ->
                val version = input.text?.toString()?.trim()?.removePrefix("v").orEmpty()
                if (version.isBlank()) {
                    showLargeTextDialog("Update SignalSlinger", "Enter a firmware version such as 2.0.2.")
                } else {
                    onSelected(version)
                }
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update SignalSlinger")
    }

    private fun askArduconUpdateVersion(onSelected: (String?) -> Unit) {
        val input =
            EditText(this).apply {
                hint = "2.0.0"
                setSingleLine(true)
                setText("2.0.0")
                selectAll()
            }
        AlertDialog.Builder(this)
            .setTitle("Update Arducon")
            .setMessage("Enter the Arducon firmware version to download.")
            .setView(input)
            .setPositiveButton("Update") { _, _ ->
                val version = input.text?.toString()?.trim()?.removePrefix("v").orEmpty()
                if (version.isBlank()) {
                    showLargeTextDialog("Update Arducon", "Enter a firmware version such as 2.0.0.")
                } else {
                    onSelected(version)
                }
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Update Arducon")
    }

    private fun startAndroidSignalSlingerUpdate(
        overrideBoard: String?,
        recoverAlreadyWaiting: Boolean,
        requestedVersion: String?,
    ) {
        AndroidSessionController.runSignalSlingerFirmwareUpdate(
            context = applicationContext,
            overrideBoard = overrideBoard,
            recoverAlreadyWaiting = recoverAlreadyWaiting,
            requestedVersion = requestedVersion,
            manualTimeUpdatingEnabled = deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL,
            confirmPower = ::confirmClockPower,
            confirmResidentFallback = ::confirmResidentSignalSlingerUpdate,
            confirmRecoveryFallback = ::confirmSignalSlingerRecoveryUpdate,
            confirmHardwareMismatch = ::confirmSignalSlingerHardwarePackageMismatch,
        ) { result ->
            result.exceptionOrNull()?.let { error ->
                showLargeTextDialog("Update SignalSlinger", error.message ?: error.toString())
            }
            if (result.isSuccess && AndroidSessionController.snapshotUiState().sessionViewState == null) {
                scheduleAutoDetect(delayMs = AUTO_DETECT_RETRY_DELAY_MS, forceReload = true)
            }
        }
    }

    private fun startAndroidArduconUpdate(requestedVersion: String?) {
        AndroidSessionController.runArduconFirmwareUpdate(
            context = applicationContext,
            requestedVersion = requestedVersion,
            confirmResidentFallback = ::confirmResidentArduconUpdate,
        ) { result ->
            result.exceptionOrNull()?.let { error ->
                showLargeTextDialog("Update Arducon", error.message ?: error.toString())
            }
            if (result.isSuccess && AndroidSessionController.snapshotUiState().sessionViewState == null) {
                scheduleAutoDetect(delayMs = AUTO_DETECT_RETRY_DELAY_MS, forceReload = true)
            }
        }
    }

    private fun confirmSignalSlingerRecoveryUpdate(failureDetails: String): Boolean {
        val latch = CountDownLatch(1)
        var confirmed = false
        Handler(Looper.getMainLooper()).post {
            AlertDialog.Builder(this)
                .setTitle("Update SignalSlinger")
                .setMessage(
                    "SerialSlinger could not confirm that SignalSlinger is running normally.\n\n" +
                        "It may already be waiting for a recovery update after an interrupted update.\n\n" +
                        "$failureDetails\n\n" +
                        "Try Recovery Update now?",
                )
                .setPositiveButton("Try Recovery Update") { _, _ ->
                    confirmed = true
                    latch.countDown()
                }
                .setNegativeButton("Cancel") { _, _ ->
                    latch.countDown()
                }
                .setOnCancelListener {
                    latch.countDown()
                }
                .showLogged("Update SignalSlinger")
        }
        latch.await()
        return confirmed
    }

    private fun confirmSignalSlingerHardwarePackageMismatch(failureDetails: String): Boolean {
        val latch = CountDownLatch(1)
        var confirmed = false
        Handler(Looper.getMainLooper()).post {
            AlertDialog.Builder(this)
                .setTitle("Update SignalSlinger")
                .setMessage(
                    "The selected update package is for different SignalSlinger hardware than the firmware currently reports.\n\n" +
                        "$failureDetails\n\n" +
                        "Only continue if you intentionally want to change the installed firmware hardware version.",
                )
                .setPositiveButton("Continue") { _, _ ->
                    confirmed = true
                    latch.countDown()
                }
                .setNegativeButton("Cancel") { _, _ ->
                    latch.countDown()
                }
                .setOnCancelListener {
                    latch.countDown()
                }
                .showLogged("Update SignalSlinger")
        }
        latch.await()
        return confirmed
    }

    private fun confirmResidentSignalSlingerUpdate(
        version: String,
        board: String,
        downloadFailure: String,
    ): Boolean {
        val latch = CountDownLatch(1)
        var confirmed = false
        Handler(Looper.getMainLooper()).post {
            AlertDialog.Builder(this)
                .setTitle("Update SignalSlinger")
                .setMessage(
                    "SerialSlinger could not download the latest update.\n\n" +
                        "Use the resident SignalSlinger $version update for $board?",
                )
                .setPositiveButton("Use Resident Update") { _, _ ->
                    confirmed = true
                    latch.countDown()
                }
                .setNegativeButton("Cancel") { _, _ ->
                    latch.countDown()
                }
                .setOnCancelListener {
                    latch.countDown()
                }
                .showLogged("Update SignalSlinger")
        }
        latch.await()
        if (!confirmed) {
            AndroidSessionController.logAppEvent(
                title = "update",
                lines = listOf("GitHub update check failed: $downloadFailure"),
            )
        }
        return confirmed
    }

    private fun confirmResidentArduconUpdate(
        version: String,
        board: String,
        downloadFailure: String,
    ): Boolean {
        val latch = CountDownLatch(1)
        var confirmed = false
        Handler(Looper.getMainLooper()).post {
            AlertDialog.Builder(this)
                .setTitle("Update Arducon")
                .setMessage(
                    "SerialSlinger could not download the latest Arducon update.\n\n" +
                        "Use the resident Arducon $version update for $board?",
                )
                .setPositiveButton("Use Resident Update") { _, _ ->
                    confirmed = true
                    latch.countDown()
                }
                .setNegativeButton("Cancel") { _, _ ->
                    latch.countDown()
                }
                .setOnCancelListener {
                    latch.countDown()
                }
                .showLogged("Update Arducon")
        }
        latch.await()
        if (!confirmed) {
            AndroidSessionController.logAppEvent(
                title = "update",
                lines = listOf("GitHub Arducon update check failed: $downloadFailure"),
            )
        }
        return confirmed
    }

    private fun setAutomaticFirmwareUpdatesEnabled(enabled: Boolean) {
        automaticFirmwareUpdatesEnabled = enabled
        uiPreferences.edit { putBoolean(PREF_AUTOMATIC_FIRMWARE_UPDATES_ENABLED, enabled) }
        AndroidSessionController.recordStatus(
            if (enabled) {
                "Automatic firmware updates enabled."
            } else {
                "Automatic firmware updates disabled."
            },
            isError = false,
        )
        renderContent()
    }

    private fun maybeCheckConnectedSignalSlingerIdentity() {
        val snapshot = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot ?: return
        if (
            !snapshot.info.productName.equals(PRODUCT_SIGNALSLINGER, ignoreCase = true) ||
            firmwareUpdateActive()
        ) {
            return
        }
        val nowMillis = System.currentTimeMillis()
        if ((nowMillis - lastConnectedDeviceIdentityCheckAtMillis) < CONNECTED_DEVICE_IDENTITY_CHECK_INTERVAL_MS) {
            return
        }
        lastConnectedDeviceIdentityCheckAtMillis = nowMillis
        AndroidSessionController.checkConnectedSignalSlingerIdentity(applicationContext)
    }

    private fun maybeOfferAutomaticFirmwareUpdateForLoadedSnapshot() {
        if (!automaticFirmwareUpdatesEnabled || firmwareUpdateActive()) {
            return
        }
        if (automaticFirmwareUpdateCheckInProgress || automaticFirmwareUpdatePromptVisible) {
            autoDetectHandler.postDelayed(
                { maybeOfferAutomaticFirmwareUpdateForLoadedSnapshot() },
                350L,
            )
            return
        }
        val snapshot = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot ?: return
        val hardwareBuild = snapshot.info.hardwareBuild.orEmpty().trim()
        val residentFirmwareVersion =
            if (!snapshot.info.productName.equals("Arducon", ignoreCase = true) && hardwareBuild.isNotBlank()) {
                runCatching {
                    SignalSlingerReleaseCache(applicationContext.filesDir.resolve("signalslinger-updates"))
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
        maybeOfferAutomaticFirmwareUpdate()
    }

    private fun maybeOfferAutomaticFirmwareUpdate() {
        val snapshot = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot ?: return
        if (snapshot.info.productName.equals("Arducon", ignoreCase = true)) {
            maybeOfferAutomaticArduconFirmwareUpdate()
        } else {
            maybeOfferAutomaticSignalSlingerFirmwareUpdate()
        }
    }

    private fun maybeOfferAutomaticSignalSlingerFirmwareUpdate() {
        if (!automaticFirmwareUpdatesEnabled ||
            automaticFirmwareUpdateCheckInProgress ||
            automaticFirmwareUpdatePromptVisible ||
            firmwareUpdateActive()
        ) {
            return
        }
        val uiState = AndroidSessionController.snapshotUiState()
        val snapshot = uiState.sessionViewState?.state?.snapshot ?: return
        val hardwareBuild = snapshot.info.hardwareBuild.orEmpty().trim()
        val firmwareVersion = snapshot.info.softwareVersion.orEmpty().trim()
        if (hardwareBuild.isBlank() || !SignalSlingerFirmwareUpdate.supportsBootloaderUpdate(firmwareVersion)) {
            return
        }

        automaticFirmwareUpdateCheckInProgress = true
        thread(name = "serialslinger-android-automatic-firmware-update-check", isDaemon = true) {
            val result = runCatching {
                SignalSlingerReleaseCache(applicationContext.filesDir.resolve("signalslinger-updates")).selectLatestForUpdate(
                    hardwareBuild = hardwareBuild,
                    currentFirmwareVersion = firmwareVersion,
                )
            }
            runOnUiThread {
                automaticFirmwareUpdateCheckInProgress = false
                val selection = result.getOrNull() ?: return@runOnUiThread
                val latestState = AndroidSessionController.snapshotUiState()
                val latestSnapshot = latestState.sessionViewState?.state?.snapshot ?: return@runOnUiThread
                if (
                    latestSnapshot.info.hardwareBuild.orEmpty().trim() != hardwareBuild ||
                    latestSnapshot.info.softwareVersion.orEmpty().trim() != firmwareVersion ||
                    firmwareUpdateActive()
                ) {
                    return@runOnUiThread
                }
                automaticFirmwareUpdatePromptVisible = true
                val sourceText =
                    if (selection.source == SignalSlingerReleaseSelectionSource.RESIDENT) {
                        if (selection.downloadFailure != null) {
                            "SerialSlinger could not download the latest release, but a resident update is available."
                        } else {
                            "SerialSlinger already has this update saved locally."
                        }
                    } else {
                        "SerialSlinger downloaded the latest update."
                    }
                AlertDialog.Builder(this)
                    .setTitle("Update SignalSlinger")
                    .setMessage(
                        "$sourceText\n\n" +
                            "Current firmware: $firmwareVersion\n" +
                            "Available firmware: ${selection.release.version}\n" +
                            "Hardware: ${selection.release.board}\n\n" +
                            "Update SignalSlinger now?",
                    )
                    .setPositiveButton("Update") { _, _ ->
                        automaticFirmwareUpdatePromptVisible = false
                        startAndroidSignalSlingerAutomaticUpdate()
                    }
                    .setNegativeButton("Not Now") { _, _ ->
                        automaticFirmwareUpdatePromptVisible = false
                    }
                    .setOnCancelListener {
                        automaticFirmwareUpdatePromptVisible = false
                    }
                    .showLogged("Update SignalSlinger")
            }
        }
    }

    private fun startAndroidSignalSlingerAutomaticUpdate() {
        AndroidSessionController.runSignalSlingerFirmwareUpdate(
            context = applicationContext,
            overrideBoard = null,
            recoverAlreadyWaiting = false,
            requestedVersion = null,
            manualTimeUpdatingEnabled = deviceTimeSetMode == AndroidDeviceTimeSetMode.MANUAL,
            confirmPower = ::confirmClockPower,
            confirmResidentFallback = { _, _, _ -> true },
        ) { result ->
            result.exceptionOrNull()?.let { error ->
                showLargeTextDialog("Update SignalSlinger", error.message ?: error.toString())
            }
            if (result.isSuccess && AndroidSessionController.snapshotUiState().sessionViewState == null) {
                scheduleAutoDetect(delayMs = AUTO_DETECT_RETRY_DELAY_MS, forceReload = true)
            }
        }
    }

    private fun maybeOfferAutomaticArduconFirmwareUpdate() {
        if (!automaticFirmwareUpdatesEnabled ||
            automaticFirmwareUpdateCheckInProgress ||
            automaticFirmwareUpdatePromptVisible ||
            firmwareUpdateActive()
        ) {
            return
        }
        val uiState = AndroidSessionController.snapshotUiState()
        val snapshot = uiState.sessionViewState?.state?.snapshot ?: return
        val firmwareVersion = snapshot.info.softwareVersion.orEmpty().trim()
        if (firmwareVersion.isBlank()) {
            return
        }

        automaticFirmwareUpdateCheckInProgress = true
        thread(name = "serialslinger-android-automatic-arducon-update-check", isDaemon = true) {
            val result = runCatching {
                ArduconReleaseCache(applicationContext.filesDir.resolve("arducon-updates")).selectLatestForUpdate(
                    currentFirmwareVersion = firmwareVersion,
                )
            }
            runOnUiThread {
                automaticFirmwareUpdateCheckInProgress = false
                val selection = result.getOrNull() ?: return@runOnUiThread
                val latestState = AndroidSessionController.snapshotUiState()
                val latestSnapshot = latestState.sessionViewState?.state?.snapshot ?: return@runOnUiThread
                if (
                    !latestSnapshot.info.productName.equals("Arducon", ignoreCase = true) ||
                    latestSnapshot.info.softwareVersion.orEmpty().trim() != firmwareVersion ||
                    firmwareUpdateActive()
                ) {
                    return@runOnUiThread
                }
                automaticFirmwareUpdatePromptVisible = true
                val sourceText =
                    if (selection.source == ArduconReleaseSelectionSource.RESIDENT) {
                        if (selection.downloadFailure != null) {
                            "SerialSlinger could not download the latest release, but a resident update is available."
                        } else {
                            "SerialSlinger already has this update saved locally."
                        }
                    } else {
                        "SerialSlinger downloaded the latest update."
                    }
                AlertDialog.Builder(this)
                    .setTitle("Update Arducon")
                    .setMessage(
                        "$sourceText\n\n" +
                            "Current firmware: $firmwareVersion\n" +
                            "Available firmware: ${selection.release.version}\n" +
                            "Hardware: ${selection.release.board}\n\n" +
                            "Update Arducon now?",
                    )
                    .setPositiveButton("Update") { _, _ ->
                        automaticFirmwareUpdatePromptVisible = false
                        startAndroidArduconAutomaticUpdate()
                    }
                    .setNegativeButton("Not Now") { _, _ ->
                        automaticFirmwareUpdatePromptVisible = false
                    }
                    .setOnCancelListener {
                        automaticFirmwareUpdatePromptVisible = false
                    }
                    .showLogged("Update Arducon")
            }
        }
    }

    private fun startAndroidArduconAutomaticUpdate() {
        AndroidSessionController.runArduconFirmwareUpdate(
            context = applicationContext,
            requestedVersion = null,
            confirmResidentFallback = { _, _, _ -> true },
        ) { result ->
            result.exceptionOrNull()?.let { error ->
                showLargeTextDialog("Update Arducon", error.message ?: error.toString())
            }
            if (result.isSuccess && AndroidSessionController.snapshotUiState().sessionViewState == null) {
                scheduleAutoDetect(delayMs = AUTO_DETECT_RETRY_DELAY_MS, forceReload = true)
            }
        }
    }

    private fun temperatureLoggingSupported(uiState: AndroidUiState): Boolean {
        return uiState.sessionViewState?.state?.snapshot?.capabilities?.supportsTemperatureLogging == true
    }

    private fun showTemperatureLoggingUnsupportedDialog(uiState: AndroidUiState) {
        val version = uiState.sessionViewState?.state?.snapshot?.info?.softwareVersion?.takeIf { it.isNotBlank() } ?: "unknown"
        val message =
            "The attached SignalSlinger is running firmware $version.\n\n" +
                "This firmware can report Device Data temperature values, but it does not refresh the temperature for reliable periodic logging.\n\n" +
                "Temperature logging requires SignalSlinger firmware with live temperature logging support."
        AndroidSessionController.recordStatus(
            "Temperature logging is not supported by the attached firmware.",
            isError = true,
        )
        AlertDialog.Builder(this)
            .setTitle("Temperature Logging Unavailable")
            .setMessage(message)
            .setPositiveButton("Close", null)
            .showLogged("Temperature Logging Unavailable")
    }

    private fun isRunningInAndroidEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val device = Build.DEVICE.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val hardware = Build.HARDWARE.orEmpty().lowercase()

        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("sdk_gphone") ||
            model.contains("android sdk built for") ||
            model.contains("sdk_gphone") ||
            manufacturer.contains("genymotion") ||
            hardware == "goldfish" ||
            hardware == "ranchu" ||
            brand.startsWith("generic") && device.startsWith("generic") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            product.contains("simulator")
    }

    private fun showEnableAdvancedModeDialog() {
        val passcodeEditor =
            EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                hint = "Pass code"
                setSingleLine(true)
            }
        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Enable Advanced Mode")
                .setMessage("Advanced settings can affect device protection behavior.")
                .setView(passcodeEditor)
                .setPositiveButton("Enable", null)
                .setNegativeButton("Cancel", null)
                .showLogged("Enable Advanced Mode")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (passcodeEditor.text.toString().trim() == ThermalShutdownSupport.passcode) {
                dialog.dismiss()
                setAdvancedModeEnabled(true)
            } else {
                passcodeEditor.error = "Incorrect pass code"
            }
        }
    }

    private fun setAdvancedModeEnabled(enabled: Boolean) {
        advancedModeEnabled = enabled
        uiPreferences.edit { putBoolean(PREF_ADVANCED_MODE_ENABLED, enabled) }
        if (!enabled && AndroidSessionController.snapshotUiState().temperatureLoggingEnabled) {
            AndroidSessionController.setTemperatureLoggingEnabled(applicationContext, enabled = false)
        }
        AndroidSessionController.recordStatus(
            if (enabled) "Advanced mode enabled." else "Advanced mode disabled.",
            isError = false,
        )
        renderContent()
    }

    private fun showAndroidSessionLogsDialog() {
        val logs = AndroidSessionController.sessionLogFiles()
        showLogFileSelectorDialog(
            title = "Android Session Logs",
            emptyMessage = "No saved Android session logs were found.",
            labels = logs.map { log -> formatAndroidSessionLogListLabel(log) }.toTypedArray(),
            onView = { index -> showAndroidSessionLog(logs[index]) },
            onSend = { indices -> shareAndroidSessionLogs(indices.map { logs[it].file }) },
            onDelete = { indices -> confirmDeleteAndroidSessionLogs(indices.map { logs[it] }) },
        )
    }

    private fun showAndroidSessionLog(log: AndroidSessionLogFile) {
        val text =
            runCatching { log.file.readText() }
                .getOrElse { error -> "Could not read ${log.name}: ${error.message ?: "unknown error"}" }
        showLargeTextDialog(
            title = log.name,
            text = text,
            colorizeLogCategories = true,
            monospace = true,
            minimumVisibleLines = 12,
        )
    }

    private fun shareAndroidSessionLogs(files: List<File>) {
        val attachmentUris =
            files.mapNotNull { file ->
                runCatching {
                    FileProvider.getUriForFile(
                        this,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        file,
                    )
                }.getOrNull()
            }

        if (attachmentUris.size != files.size || attachmentUris.isEmpty()) {
            AndroidSessionController.recordStatus("Could not prepare Android session log for sharing.", isError = true)
            renderContent()
            return
        }

        val intent =
            if (attachmentUris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "SerialSlinger Android Session Log")
                    putExtra(Intent.EXTRA_TEXT, "Android session log attached.")
                    putExtra(Intent.EXTRA_STREAM, attachmentUris.first())
                    clipData = ClipData.newRawUri("SerialSlinger Android Session Log", attachmentUris.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "SerialSlinger Android Session Logs")
                    putExtra(Intent.EXTRA_TEXT, "Android session logs attached.")
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(attachmentUris))
                    clipData = ClipData.newUri(contentResolver, "SerialSlinger Android Session Logs", attachmentUris.first())
                    attachmentUris.drop(1).forEach { uri ->
                        clipData?.addItem(ClipData.Item(uri))
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        try {
            startActivity(Intent.createChooser(intent, "Share Android Session Logs"))
        } catch (_: Throwable) {
            AndroidSessionController.recordStatus("No app is available to share the Android session log.", isError = true)
            renderContent()
        }
    }

    private fun showTemperatureLogsDialog() {
        val logs = AndroidSessionController.temperatureLogFiles()
        showLogFileSelectorDialog(
            title = "Temperature Logs",
            emptyMessage = "No saved temperature logs were found.",
            labels = logs.map { log -> formatTemperatureLogListLabel(log) }.toTypedArray(),
            onView = { index -> showTemperatureLog(logs[index]) },
            onSend = { indices -> shareTemperatureLogs(indices.map { logs[it].file }) },
            onDelete = { indices -> confirmDeleteTemperatureLogs(indices.map { logs[it] }) },
        )
    }

    private fun showLogFileSelectorDialog(
        title: String,
        emptyMessage: String,
        labels: Array<String>,
        onView: (Int) -> Unit,
        onSend: (List<Int>) -> Unit,
        onDelete: (List<Int>) -> Unit,
    ) {
        if (labels.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(emptyMessage)
                .setPositiveButton("Close", null)
                .showLogged(title)
            return
        }
        val density = resources.displayMetrics.density
        val horizontalPadding = (16 * density).toInt()
        val verticalPadding = (8 * density).toInt()
        val rowHeight = (76 * density).toInt()
        val rowHorizontalPadding = (18 * density).toInt()
        val rowVerticalPadding = (6 * density).toInt()
        val maxListHeight = ((resources.configuration.screenHeightDp * density) * 0.42f)
            .toInt()
            .coerceAtLeast(rowHeight * 2)
        val listHeight = (labels.size * rowHeight)
            .coerceAtMost(maxListHeight)
        val checkMarkAttribute = TypedValue()
        theme.resolveAttribute(android.R.attr.listChoiceIndicatorMultiple, checkMarkAttribute, true)
        val listView =
            ListView(this).apply {
                choiceMode = ListView.CHOICE_MODE_MULTIPLE
                adapter =
                    object : ArrayAdapter<String>(this@MainActivity, 0, labels) {
                        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                            val row =
                                (convertView as? CheckedTextView) ?: CheckedTextView(this@MainActivity).apply {
                                    id = android.R.id.text1
                                    setCheckMarkDrawable(checkMarkAttribute.resourceId)
                                    textSize = 16f
                                    setTextColor("#1F1F1F".toColorInt())
                                    gravity = Gravity.CENTER_VERTICAL
                                    minLines = 2
                                    maxLines = 3
                                    setSingleLine(false)
                                    setLineSpacing(0f, 1.05f)
                                    setPadding(rowHorizontalPadding, rowVerticalPadding, rowHorizontalPadding, rowVerticalPadding)
                                }
                            row.apply {
                                text = getItem(position).orEmpty()
                                layoutParams = AbsListView.LayoutParams(MATCH_PARENT, rowHeight)
                            }
                            return row
                        }
                    }
                layoutParams =
                    LinearLayout.LayoutParams(
                        MATCH_PARENT,
                        listHeight,
                    )
            }
        val viewButton = Button(this).apply { text = getString(R.string.action_view) }
        val sendButton = Button(this).apply { text = getString(R.string.action_send) }
        val deleteButton = Button(this).apply { text = getString(R.string.action_delete) }
        val selectAllButton = Button(this).apply { text = getString(R.string.action_select_all) }
        fun buttonLayoutParams(): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                val margin = (4 * density).toInt()
                setMargins(margin, margin, margin, margin)
            }
        val content =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(horizontalPadding, verticalPadding, horizontalPadding, 0)
                addView(
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(viewButton, buttonLayoutParams())
                        addView(sendButton, buttonLayoutParams())
                    },
                )
                addView(
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(deleteButton, buttonLayoutParams())
                        addView(selectAllButton, buttonLayoutParams())
                    },
                )
                addView(listView)
            }
        lateinit var dialog: AlertDialog
        val selectedIndices = {
            labels.indices.filter { index -> listView.isItemChecked(index) }
        }
        val updateActionButtons = {
            val selectedCount = selectedIndices().size
            viewButton.isEnabled = selectedCount == 1
            sendButton.isEnabled = selectedCount >= 1
            deleteButton.isEnabled = selectedCount >= 1
            selectAllButton.isEnabled = labels.size > 1
            selectAllButton.text = if (selectedCount == labels.size) "Deselect All" else "Select All"
        }
        dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(content)
            .setNegativeButton("Close", null)
            .showLogged(title)
        listView.setOnItemClickListener { _, _, _, _ -> updateActionButtons() }
        viewButton.setOnClickListener {
            selectedIndices().singleOrNull()?.let { index ->
                dialog.dismiss()
                onView(index)
            }
        }
        sendButton.setOnClickListener {
            val selected = selectedIndices()
            if (selected.isNotEmpty()) {
                dialog.dismiss()
                onSend(selected)
            }
        }
        deleteButton.setOnClickListener {
            val selected = selectedIndices()
            if (selected.isNotEmpty()) {
                dialog.dismiss()
                onDelete(selected)
            }
        }
        selectAllButton.setOnClickListener {
            val shouldSelectAll = selectedIndices().size != labels.size
            labels.indices.forEach { index -> listView.setItemChecked(index, shouldSelectAll) }
            updateActionButtons()
        }
        dialog.setOnShowListener {
            updateActionButtons()
        }
        listView.post {
            updateActionButtons()
        }
    }

    private fun confirmDeleteAndroidSessionLogs(logs: List<AndroidSessionLogFile>) {
        if (logs.isEmpty()) {
            return
        }
        AlertDialog.Builder(this)
            .setTitle(if (logs.size == 1) "Delete Android Session Log" else "Delete Android Session Logs")
            .setMessage(
                if (logs.size == 1) {
                    "Delete ${logs.single().name}?"
                } else {
                    "Delete ${logs.size} selected Android session logs?"
                },
            )
            .setPositiveButton("Delete") { _, _ ->
                val deletedCount = logs.count { AndroidSessionController.deleteSessionLog(it.name) }
                val message =
                    when (deletedCount) {
                        0 -> "No Android session logs were deleted."
                        1 -> "Deleted 1 Android session log."
                        else -> "Deleted $deletedCount Android session logs."
                    }
                AndroidSessionController.recordStatus(message, isError = deletedCount == 0)
                showLargeTextDialog("Android Session Logs", message)
            }
            .setNegativeButton("Cancel") { _, _ -> showAndroidSessionLogsDialog() }
            .showLogged("Delete Android Session Logs")
    }

    private fun confirmDeleteTemperatureLogs(logs: List<AndroidTemperatureLogFile>) {
        if (logs.isEmpty()) {
            return
        }
        AlertDialog.Builder(this)
            .setTitle(if (logs.size == 1) "Delete Temperature Log" else "Delete Temperature Logs")
            .setMessage(
                if (logs.size == 1) {
                    "Delete ${logs.single().name}?"
                } else {
                    "Delete ${logs.size} selected temperature logs?"
                },
            )
            .setPositiveButton("Delete") { _, _ ->
                val deletedCount = logs.count { AndroidSessionController.deleteTemperatureLog(it.name) }
                val message =
                    when (deletedCount) {
                        0 -> "No temperature logs were deleted. Stop temperature logging first if the selected file is active."
                        1 -> "Deleted 1 temperature log."
                        else -> "Deleted $deletedCount temperature logs."
                    }
                AndroidSessionController.recordStatus(message, isError = deletedCount == 0)
                showLargeTextDialog("Temperature Logs", message)
            }
            .setNegativeButton("Cancel") { _, _ -> showTemperatureLogsDialog() }
            .showLogged("Delete Temperature Logs")
    }

    private fun showTemperatureLog(log: AndroidTemperatureLogFile) {
        val text =
            runCatching { log.file.readText() }
                .getOrElse { error -> "Could not read ${log.name}: ${error.message ?: "unknown error"}" }
        showLargeTextDialog(
            title = log.name,
            text = text,
            monospace = true,
            minimumVisibleLines = 12,
        )
    }

    private fun shareTemperatureLogs(files: List<File>) {
        val attachmentUris =
            files.mapNotNull { file ->
                runCatching {
                    FileProvider.getUriForFile(
                        this,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        file,
                    )
                }.getOrNull()
            }

        if (attachmentUris.size != files.size || attachmentUris.isEmpty()) {
            AndroidSessionController.recordStatus("Could not prepare temperature log for sharing.", isError = true)
            renderContent()
            return
        }

        val intent =
            if (attachmentUris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "SerialSlinger Temperature Log")
                    putExtra(Intent.EXTRA_TEXT, "Temperature log attached.")
                    putExtra(Intent.EXTRA_STREAM, attachmentUris.first())
                    clipData = ClipData.newRawUri("SerialSlinger Temperature Log", attachmentUris.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "SerialSlinger Temperature Logs")
                    putExtra(Intent.EXTRA_TEXT, "Temperature logs attached.")
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(attachmentUris))
                    clipData = ClipData.newUri(contentResolver, "SerialSlinger Temperature Logs", attachmentUris.first())
                    attachmentUris.drop(1).forEach { uri ->
                        clipData?.addItem(ClipData.Item(uri))
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        try {
            startActivity(Intent.createChooser(intent, "Share Temperature Logs"))
        } catch (_: Throwable) {
            AndroidSessionController.recordStatus("No app is available to share the temperature log.", isError = true)
            renderContent()
        }
    }

    private fun showThermalShutdownThresholdDialog(
        currentThresholdC: Double?,
        currentEnabled: Boolean? = null,
        productName: String? = null,
        supportsMode: Boolean = false,
    ) {
        val maximumCelsius = ThermalShutdownSupport.maximumCelsius(productName)
        val celsiusOptions = ThermalShutdownSupport.minimumCelsius..maximumCelsius
        val thresholdLabels = celsiusOptions.map { "$it C" }
        val labels =
            if (supportsMode) {
                (listOf("Disabled (fan and temperature logging remain active)") +
                    thresholdLabels.map { "Enabled at $it" }).toTypedArray()
            } else {
                thresholdLabels.toTypedArray()
            }
        val currentValue = currentThresholdC?.toInt()?.coerceIn(celsiusOptions)
            ?: if (productName.equals("Arducon", ignoreCase = true)) 50 else 65
        val checkedIndex =
            if (supportsMode) {
                if (currentEnabled != false) {
                    1 + currentValue - ThermalShutdownSupport.minimumCelsius
                } else {
                    0
                }
            } else {
                currentValue - ThermalShutdownSupport.minimumCelsius
            }
        AlertDialog.Builder(this)
            .setTitle("Thermal Shutdown Threshold")
            .setMessage(
                if (supportsMode) {
                    "SignalSlinger defaults to protection enabled at 65 C. A scheduled session pauses while hot and can resume after cooling within its original time window. Disabling protection removes this safeguard."
                } else {
                    null
                }
            )
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                if (supportsMode && which == 0) {
                    AndroidSessionController.runThermalShutdownModeSubmit(
                        context = applicationContext,
                        enabled = false,
                        source = "advanced",
                    ) { runOnUiThread { renderContent() } }
                } else {
                    val offset = if (supportsMode) 1 else 0
                    val celsius = ThermalShutdownSupport.minimumCelsius + which - offset
                    AndroidSessionController.runThermalShutdownThresholdSubmit(
                        context = applicationContext,
                        thresholdCelsius = celsius,
                        enableAfterWrite = supportsMode,
                        source = "advanced",
                    ) { runOnUiThread { renderContent() } }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Thermal Shutdown Threshold")
    }

    private fun showTemperatureCalibrationDialog(currentCalibration: Int?) {
        val minimum = TemperatureCalibrationSupport.minimum
        val maximum = TemperatureCalibrationSupport.maximum
        val initialValue =
            (currentCalibration ?: TemperatureCalibrationSupport.defaultCalibration)
                .coerceIn(minimum, maximum)
        val density = resources.displayMetrics.density
        val horizontalPadding = (20 * density).toInt()
        val topPadding = (10 * density).toInt()
        val rowGap = (8 * density).toInt()
        val calibrationField =
            EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                setSingleLine(true)
                setSelectAllOnFocus(true)
                textSize = 20f
                gravity = Gravity.CENTER
                setText(getString(R.string.integer_value, initialValue))
                layoutParams =
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                        leftMargin = rowGap
                        rightMargin = rowGap
                    }
            }
        fun parsedCalibrationOrNull(): Int? =
            calibrationField.text.toString().trim().toIntOrNull()

        fun setCalibration(value: Int) {
            calibrationField.setText(getString(R.string.integer_value, value.coerceIn(minimum, maximum)))
            calibrationField.selectAll()
        }

        fun stepButton(label: String, delta: Int): Button =
            Button(this).apply {
                text = label
                setOnClickListener {
                    val base = parsedCalibrationOrNull() ?: initialValue
                    setCalibration(base + delta)
                }
            }

        val stepRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(stepButton("-10", -10))
                addView(stepButton("-1", -1))
                addView(calibrationField)
                addView(stepButton("+1", 1))
                addView(stepButton("+10", 10))
            }
        val resetButton =
            Button(this).apply {
                text = getString(R.string.temperature_calibration_default)
                setOnClickListener { setCalibration(TemperatureCalibrationSupport.defaultCalibration) }
            }
        val content =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(horizontalPadding, topPadding, horizontalPadding, 0)
                addView(stepRow)
                addView(
                    resetButton,
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                        topMargin = rowGap
                    },
                )
            }
        val dialog =
            AlertDialog.Builder(this)
            .setTitle("Temperature Calibration")
            .setView(content)
            .setPositiveButton("Set", null)
            .setNegativeButton("Cancel", null)
            .showLogged("Temperature Calibration")

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val calibration = parsedCalibrationOrNull()
            if (calibration == null) {
                calibrationField.error = "Enter a number"
                return@setOnClickListener
            }
            try {
                TemperatureCalibrationSupport.validate(calibration)
            } catch (error: IllegalArgumentException) {
                calibrationField.error = error.message ?: "Invalid value"
                return@setOnClickListener
            }
            runTemperatureCalibrationSubmitOrPreview(calibration)
            dialog.dismiss()
        }
    }

    private fun formatTemperatureLogListLabel(log: AndroidTemperatureLogFile): String {
        return "${log.name}\n${formatLogTimestamp(log.lastModifiedMs)} - ${formatByteCount(log.sizeBytes)}"
    }

    private fun formatAndroidSessionLogListLabel(log: AndroidSessionLogFile): String {
        return "${log.name}\n${formatLogTimestamp(log.lastModifiedMs)} - ${formatByteCount(log.sizeBytes)}"
    }

    private fun formatLogTimestamp(timestampMs: Long): String {
        return SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(Date(timestampMs))
    }

    private fun formatByteCount(sizeBytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            sizeBytes >= mb -> String.format(Locale.US, "%.1f MB", sizeBytes / mb)
            sizeBytes >= kb -> String.format(Locale.US, "%.1f KB", sizeBytes / kb)
            else -> "$sizeBytes B"
        }
    }

    private fun showSendCommandDialog(uiState: AndroidUiState) {
        val hasLoadedTarget = uiState.latestLoadedTarget != null
        val commandEditor =
            EditText(this).apply {
                hint = "Example: CLK"
                inputType = InputType.TYPE_CLASS_TEXT
                setSingleLine()
                imeOptions = EditorInfo.IME_ACTION_DONE
                val horizontalPadding = (16 * resources.displayMetrics.density).toInt()
                val verticalPadding = (12 * resources.displayMetrics.density).toInt()
                setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
            }
        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Send Command To SignalSlinger")
                .setMessage(
                    uiState.latestLoadedTargetLabel?.let { targetLabel ->
                        "Send one command to the currently loaded SignalSlinger on $targetLabel."
                    } ?: "Disconnected preview only. Load a real SignalSlinger before sending a command.",
                )
                .setView(commandEditor)
                .setPositiveButton("Send", null)
                .setNegativeButton("Cancel", null)
                .showLogged("Send Command To SignalSlinger")

        fun sendCommand() {
            val command = commandEditor.text.toString().trim()
            if (command.isBlank()) {
                commandEditor.error = "Enter a command."
                return
            }
            dismissKeyboard(commandEditor)
            AndroidSessionController.runRawCommand(
                context = applicationContext,
                commandInput = command,
                source = "tools",
                onComplete = { result ->
                    result.onSuccess { responseLines ->
                        showCommandReplyDialog(command = command, responseLines = responseLines)
                    }.onFailure { error ->
                        showLargeTextDialog(
                            title = "Command Failed",
                            text = error.message ?: "Unknown error",
                            monospace = true,
                        )
                    }
                },
            )
            dialog.dismiss()
        }

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            sendCommand()
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = hasLoadedTarget
        commandEditor.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && hasLoadedTarget) {
                sendCommand()
                true
            } else {
                false
            }
        }
        commandEditor.isEnabled = hasLoadedTarget
        if (hasLoadedTarget) {
            commandEditor.requestFocus()
        }
    }

    private fun hardwareFaultWarningCard(
        faults: List<com.openardf.serialslinger.model.HardwareFaultRecord>,
    ): View = outlinedCardLayout().apply {
        setBackgroundColor("#FFEEEE".toColorInt())
        addView(TextView(this@MainActivity).apply {
            text = HardwareFaultPresentation.title
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor("#B91C1C".toColorInt())
        })
        addView(sectionBody(HardwareFaultPresentation.summary(faults)).apply {
            setTextColor("#9E1C1C".toColorInt())
        })
        addView(Button(this@MainActivity).apply {
            text = HardwareFaultPresentation.clearLabel
            setTextColor("#B91C1C".toColorInt())
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(HardwareFaultPresentation.clearDialogTitle)
                    .setMessage(HardwareFaultPresentation.clearConfirmation)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear") { _, _ ->
                        AndroidSessionController.runRawCommand(
                            context = applicationContext,
                            commandInput = HardwareFaultPresentation.clearCommand,
                            source = "hardware-fault-warning",
                            onComplete = { result ->
                                result.onFailure { error ->
                                    showLargeTextDialog("Clear Failed", error.message ?: "Unknown error")
                                }
                            },
                        )
                    }
                    .showLogged(HardwareFaultPresentation.clearDialogTitle)
            }
        })
    }

    private fun showCommandReplyDialog(
        command: String,
        responseLines: List<String>,
    ) {
        val replyText =
            if (responseLines.isEmpty()) {
                "No reply received."
            } else {
                responseLines.joinToString(separator = "\n")
            }
        showLargeTextDialog(
            title = "Reply From SignalSlinger",
            text = buildString {
                appendLine("Command: $command")
                appendLine()
                append(replyText)
            },
            monospace = true,
            minimumVisibleLines = 12,
        )
    }

    private fun showLargeTextDialog(
        title: String,
        text: String,
        colorizeLogCategories: Boolean = false,
        monospace: Boolean = false,
        minimumVisibleLines: Int? = null,
    ) {
        val padding = (16 * resources.displayMetrics.density).toInt()
        val textView =
            TextView(this).apply {
                this.text = if (colorizeLogCategories) buildColorizedLogText(text) else text.ifBlank { "<empty>" }
                textSize = 14f
                setTextColor("#2B2B2B".toColorInt())
                if (monospace) {
                    typeface = Typeface.MONOSPACE
                }
                minimumVisibleLines?.let { minLines = it }
                setTextIsSelectable(true)
                setPadding(padding, padding, padding, padding)
            }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(
                ScrollView(this).apply {
                    addView(textView)
                },
            )
            .setPositiveButton("Close", null)
            .showLogged(title)
    }

    private fun buildColorizedLogText(text: String): CharSequence {
        val rendered = text.ifBlank { "<empty>" }
        val lines = rendered.split('\n')
        val builder = SpannableStringBuilder()
        lines.forEachIndexed { index, line ->
            val start = builder.length
            builder.append(line)
            val color =
                when {
                    line.contains("[${AndroidLogCategory.USER.label}]") -> "#7A285B".toColorInt()
                    line.contains("[${AndroidLogCategory.SERIAL.label}]") -> "#166534".toColorInt()
                    line.contains("[${AndroidLogCategory.APP.label}]") -> "#0B3D91".toColorInt()
                    line.contains("==") -> "#111827".toColorInt()
                    else -> null
                }
            if (color != null && line.isNotBlank()) {
                builder.setSpan(
                    ForegroundColorSpan(color),
                    start,
                    builder.length,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            if (index < lines.lastIndex) {
                builder.append('\n')
            }
        }
        return builder
    }

    private fun AlertDialog.Builder.showLogged(title: String): AlertDialog = showLoggedDialog(title, create())

    private fun <T : Dialog> T.showLogged(title: String): T = showLoggedDialog(title, this)

    private fun <T : Dialog> showLoggedDialog(
        title: String,
        dialog: T,
    ): T {
        dialog.setOnShowListener {
            installWindowUserActionLogging(dialog.window, title)
        }
        dialog.show()
        return dialog
    }

    private fun installWindowUserActionLogging(
        targetWindow: Window?,
        title: String,
    ) {
        val safeWindow = targetWindow ?: return
        if (loggedWindows.containsKey(safeWindow)) {
            return
        }
        val originalCallback = safeWindow.callback ?: return
        safeWindow.callback =
            UserActionLoggingWindowCallback(
                trackedWindow = safeWindow,
                title = title,
                delegate = originalCallback,
            )
        loggedWindows[safeWindow] = true
    }

    private fun logWindowUserAction(
        targetWindow: Window,
        title: String,
        event: MotionEvent,
    ) {
        val targetView =
            findTouchedClickableView(
                view = targetWindow.decorView,
                rawX = event.rawX.toInt(),
                rawY = event.rawY.toInt(),
            ) ?: return
        val description = resolveAndroidUserActionDescription(targetView) ?: return
        if (title.hasExplicitSelectionLogging() && targetView.hasAdapterViewAncestor()) {
            return
        }
        AndroidSessionController.logUserAction(description)
    }

    private fun String.hasExplicitSelectionLogging(): Boolean =
        this == "Choose Event Type" || this == "Choose Fox Role"

    private fun View.hasAdapterViewAncestor(): Boolean {
        var current: View? = this
        while (current != null) {
            if (current is AdapterView<*>) {
                return true
            }
            current = current.parent as? View
        }
        return false
    }

    private fun findTouchedClickableView(
        view: View,
        rawX: Int,
        rawY: Int,
    ): View? {
        if (!view.isShown || !view.containsScreenPoint(rawX, rawY)) {
            return null
        }
        if (view is ViewGroup) {
            for (index in view.childCount - 1 downTo 0) {
                val child = view.getChildAt(index)
                val nestedMatch = findTouchedClickableView(child, rawX, rawY)
                if (nestedMatch != null) {
                    return nestedMatch
                }
            }
        }
        return if (view.hasOnClickListeners() || view.isClickable || view.isLongClickable) view else null
    }

    private fun View.containsScreenPoint(
        rawX: Int,
        rawY: Int,
    ): Boolean {
        val location = IntArray(2)
        getLocationOnScreen(location)
        val left = location[0]
        val top = location[1]
        return rawX >= left && rawX < left + width && rawY >= top && rawY < top + height
    }

    private fun resolveAndroidUserActionDescription(view: View): String? {
        val explicitLabel = view.contentDescription?.toString()?.trim().takeIf { !it.isNullOrBlank() }
        if (explicitLabel != null) {
            return androidTapDescription(explicitLabel)
        }
        val directText =
            (view as? TextView)?.text
                ?.toString()
                ?.trim()
                ?.takeIf(String::isNotBlank)
        if (directText != null) {
            return androidTapDescription(directText)
        }
        val nestedText = firstTextLabel(view)
        if (nestedText != null) {
            return androidTapDescription(nestedText)
        }
        return null
    }

    private fun firstTextLabel(view: View): String? {
        if (view is TextView) {
            val text = view.text?.toString()?.trim()
            if (!text.isNullOrBlank()) {
                return text
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                val nested = firstTextLabel(view.getChildAt(index))
                if (!nested.isNullOrBlank()) {
                    return nested
                }
            }
        }
        return null
    }

    private inner class UserActionLoggingWindowCallback(
        private val trackedWindow: Window,
        private val title: String,
        private val delegate: Window.Callback,
    ) : Window.Callback by delegate {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_UP) {
                logWindowUserAction(trackedWindow, title, event)
            }
            return delegate.dispatchTouchEvent(event)
        }
    }

    private fun integerSpinner(
        values: IntRange,
        selectedValue: Int,
    ): Spinner {
        val options = values.toList()
        return Spinner(this).apply {
            adapter =
                ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_item,
                    options,
                ).apply {
                    setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
            setBackgroundColor(Color.WHITE)
            val resolvedValue = selectedValue.coerceIn(values.first, values.last)
            setSelection(options.indexOf(resolvedValue).coerceAtLeast(0))
            installTapOnlyClick()
        }
    }

    private fun batteryThresholdOptions(): List<String> = (35..41).map { "%.1f V".format(it / 10.0) }

    private fun <T> enumSpinner(
        options: List<T>,
        selectedValue: T,
    ): Spinner {
        return Spinner(this).apply {
            adapter =
                ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_spinner_item,
                    options,
                ).apply {
                    setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
            }
            setBackgroundColor(Color.WHITE)
            setSelection(options.indexOf(selectedValue).coerceAtLeast(0))
            installTapOnlyClick()
        }
    }

    private fun <T> dialogSelectionSpinner(
        options: List<T>,
        selectedValue: T,
        emphasized: Boolean = false,
    ): Spinner {
        return Spinner(this).apply {
            adapter =
                dialogSelectionSpinnerAdapter(options, emphasized = emphasized)
            layoutParams =
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                    val horizontalMargin = (4 * resources.displayMetrics.density).toInt()
                    marginStart = horizontalMargin
                    marginEnd = horizontalMargin
                }
            setSelection(options.indexOf(selectedValue).coerceAtLeast(0))
        }
    }

    private fun <T> dialogSelectionSpinnerAdapter(
        options: List<T>,
        emphasized: Boolean,
    ): ArrayAdapter<T> =
        object : ArrayAdapter<T>(this, android.R.layout.simple_spinner_item, options) {
            init {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }

            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return dialogSelectionSpinnerText(super.getView(position, convertView, parent), position, selected = true)
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return dialogSelectionSpinnerText(super.getDropDownView(position, convertView, parent), position, selected = false)
            }

            private fun dialogSelectionSpinnerText(view: View, position: Int, selected: Boolean): View {
                val textView = view as? TextView ?: return view
                textView.text = getItem(position)?.toString().orEmpty()
                textView.setTypeface(Typeface.DEFAULT_BOLD)
                textView.setTextColor("#1F1F1F".toColorInt())
                textView.gravity = Gravity.CENTER
                textView.textSize = if (emphasized) {
                    if (selected) 32f else 28f
                } else {
                    if (selected) 20f else 18f
                }
                val verticalPadding = (8 * resources.displayMetrics.density).toInt()
                val horizontalPadding = if (emphasized) (10 * resources.displayMetrics.density).toInt() else (8 * resources.displayMetrics.density).toInt()
                textView.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
                if (emphasized) {
                    textView.setMinWidth(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 78f, resources.displayMetrics).toInt())
                }
                return textView
            }
        }

    private fun wireImmediateIntSpinner(
        spinner: Spinner,
        selectedValue: Int,
        onSelected: (Int) -> Unit,
    ) {
        var ignoreInitialSelection = true
        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val value = parent?.getItemAtPosition(position) as? Int ?: return
                    if (ignoreInitialSelection) {
                        ignoreInitialSelection = false
                        return
                    }
                    if (value == selectedValue) {
                        return
                    }
                    onSelected(value)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
    }

    private fun <T> wireImmediateSelectionSpinner(
        spinner: Spinner,
        selectedValue: T,
        onSelected: (T) -> Unit,
    ) {
        var ignoreInitialSelection = true
        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    @Suppress("UNCHECKED_CAST")
                    val value = parent?.getItemAtPosition(position) as? T ?: return
                    if (ignoreInitialSelection) {
                        ignoreInitialSelection = false
                        return
                    }
                    if (value == selectedValue) {
                        return
                    }
                    onSelected(value)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
    }

    private fun addFrequencyControl(
        card: LinearLayout,
        label: String,
        selectedFrequencyHz: Long?,
        guardCloneTemplate: Boolean = false,
        onSubmit: (Long) -> Unit,
    ) {
        var currentFrequencyHz =
            selectedFrequencyHz?.coerceIn(
                FrequencySupport.minimumTimedEventFrequencyHz,
                FrequencySupport.maximumTimedEventFrequencyHz,
            ) ?: 3_520_000L
        lateinit var valueView: EditText
        valueView =
            pickerField(
                text = formatFrequencyForUnit(currentFrequencyHz),
                hint = label,
                actionLabel = label,
                guardCloneTemplate = guardCloneTemplate,
            ) {
                showFrequencyPickerDialog(
                    title = label,
                    initialFrequencyHz = currentFrequencyHz,
                    displayUnit = frequencyDisplayUnit,
                ) { chosenFrequencyHz ->
                    currentFrequencyHz = chosenFrequencyHz
                    valueView.setText(formatFrequencyForUnit(chosenFrequencyHz))
                    onSubmit(chosenFrequencyHz)
                }
            }
        val frequencyRow = compactLabeledRow(label, valueView)
        installFrequencyDisplayUnitToggle(valueView, null, frequencyRow)
        card.addView(frequencyRow)
    }

    private fun showFrequencyPickerDialog(
        title: String,
        initialFrequencyHz: Long,
        displayUnit: AndroidFrequencyDisplayUnit,
        onSelected: (Long) -> Unit,
    ) {
        val dialogHorizontalPadding = (16 * resources.displayMetrics.density).toInt()
        val initialKhz =
            (
                initialFrequencyHz.coerceIn(
                    FrequencySupport.minimumTimedEventFrequencyHz,
                    FrequencySupport.maximumTimedEventFrequencyHz,
                ) / 1_000L
            ).toInt()
        val previewView =
            sectionBody("").apply {
                setTextColor("#2F5EA6".toColorInt())
                setTypeface(Typeface.DEFAULT_BOLD)
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, (12 * resources.displayMetrics.density).toInt())
            }
        val pickerLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, 0)
                addView(previewView)
            }

        val currentKhz: () -> Int

        when (displayUnit) {
            AndroidFrequencyDisplayUnit.KHZ -> {
                val hundredsOptions = listOf(5, 6, 7)
                val digitOptions = (0..9).toList()
                val hundredsSpinner = digitSpinner(hundredsOptions, (initialKhz % 1000) / 100)
                val tensSpinner = digitSpinner(digitOptions, (initialKhz / 10) % 10)
                val onesSpinner = digitSpinner(digitOptions, initialKhz % 10)
                val row =
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        addView(pickerContextLabel("3", emphasized = true))
                        addView(hundredsSpinner)
                        addView(tensSpinner)
                        addView(onesSpinner)
                        addView(pickerContextLabel("kHz"))
                    }
                pickerLayout.addView(row, 0)
                currentKhz = {
                    3000 +
                        ((hundredsSpinner.selectedItem as Int) * 100) +
                        ((tensSpinner.selectedItem as Int) * 10) +
                        (onesSpinner.selectedItem as Int)
                }
                val refreshSelection = {
                    val boundedKhz = currentKhz().coerceIn(3500, 3700)
                    if (boundedKhz != currentKhz()) {
                        setSpinnerSelectionByValue(hundredsSpinner, hundredsOptions, (boundedKhz % 1000) / 100)
                        setSpinnerSelectionByValue(tensSpinner, digitOptions, (boundedKhz % 100) / 10)
                        setSpinnerSelectionByValue(onesSpinner, digitOptions, boundedKhz % 10)
                    }
                    val frequencyHz = boundedKhz * 1_000L
                    previewView.text =
                        buildString {
                            appendLine(formatFrequencyForUnit(frequencyHz))
                            append(alternateFrequencyForUnit(frequencyHz))
                        }
                }
                wireDigitSpinner(hundredsSpinner, refreshSelection)
                wireDigitSpinner(tensSpinner, refreshSelection)
                wireDigitSpinner(onesSpinner, refreshSelection)
                refreshSelection.invoke()
            }
            AndroidFrequencyDisplayUnit.MHZ -> {
                val hundredsOptions = listOf(5, 6, 7)
                val digitOptions = (0..9).toList()
                val hundredsSpinner = digitSpinner(hundredsOptions, (initialKhz % 1000) / 100)
                val tensSpinner = digitSpinner(digitOptions, (initialKhz / 10) % 10)
                val onesSpinner = digitSpinner(digitOptions, initialKhz % 10)
                val row =
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        addView(
                            pickerContextLabel(
                                text = "3.",
                                emphasized = true,
                            ),
                        )
                        addView(hundredsSpinner)
                        addView(tensSpinner)
                        addView(onesSpinner)
                        addView(pickerContextLabel("MHz"))
                    }
                pickerLayout.addView(row, 0)
                currentKhz = {
                    3000 +
                        ((hundredsSpinner.selectedItem as Int) * 100) +
                        ((tensSpinner.selectedItem as Int) * 10) +
                        (onesSpinner.selectedItem as Int)
                }
                val refreshSelection = {
                    val boundedKhz = currentKhz().coerceIn(3500, 3700)
                    if (boundedKhz != currentKhz()) {
                        setSpinnerSelectionByValue(hundredsSpinner, hundredsOptions, (boundedKhz % 1000) / 100)
                        setSpinnerSelectionByValue(tensSpinner, digitOptions, (boundedKhz % 100) / 10)
                        setSpinnerSelectionByValue(onesSpinner, digitOptions, boundedKhz % 10)
                    }
                    val frequencyHz = boundedKhz * 1_000L
                    previewView.text =
                        buildString {
                            appendLine(formatFrequencyForUnit(frequencyHz))
                            append(alternateFrequencyForUnit(frequencyHz))
                        }
                }
                wireDigitSpinner(hundredsSpinner, refreshSelection)
                wireDigitSpinner(tensSpinner, refreshSelection)
                wireDigitSpinner(onesSpinner, refreshSelection)
                refreshSelection.invoke()
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Pick $title")
            .setView(pickerLayout)
            .setPositiveButton("OK") { _, _ ->
                onSelected(currentKhz() * 1_000L)
            }
            .setNegativeButton("Cancel", null)
            .showLogged("Pick $title")
    }

    private fun digitSpinner(
        options: List<Int>,
        selectedValue: Int,
    ): Spinner =
        Spinner(this).apply {
            adapter = digitSpinnerAdapter(options)
            layoutParams =
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                    val horizontalMargin = (4 * resources.displayMetrics.density).toInt()
                    marginStart = horizontalMargin
                    marginEnd = horizontalMargin
                }
            setSelection(options.indexOf(selectedValue).coerceAtLeast(0))
        }

    private fun digitSpinnerAdapter(options: List<Int>): ArrayAdapter<Int> =
        object : ArrayAdapter<Int>(this, android.R.layout.simple_spinner_item, options) {
            init {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }

            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return digitSpinnerText(super.getView(position, convertView, parent), position, selected = true)
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return digitSpinnerText(super.getDropDownView(position, convertView, parent), position, selected = false)
            }

            private fun digitSpinnerText(view: View, position: Int, selected: Boolean): View {
                val textView = view as? TextView ?: return view
                textView.text = getItem(position)?.let { getString(R.string.integer_value, it) }.orEmpty()
                textView.setTypeface(Typeface.DEFAULT_BOLD)
                textView.textSize = if (selected) 32f else 28f
                textView.setTextColor("#1F1F1F".toColorInt())
                textView.gravity = Gravity.CENTER
                val verticalPadding = (8 * resources.displayMetrics.density).toInt()
                val horizontalPadding = (10 * resources.displayMetrics.density).toInt()
                textView.setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
                return textView
            }
        }

    private fun wireDigitSpinner(
        spinner: Spinner,
        onSelected: () -> Unit,
    ) {
        var ignoreInitialSelection = true
        spinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (ignoreInitialSelection) {
                        ignoreInitialSelection = false
                        return
                    }
                    onSelected()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
    }

    private fun setSpinnerSelectionByValue(
        spinner: Spinner,
        options: List<Int>,
        value: Int,
    ) {
        val targetIndex = options.indexOf(value).coerceAtLeast(0)
        if (spinner.selectedItemPosition != targetIndex) {
            spinner.setSelection(targetIndex)
        }
    }

    private fun pickerContextLabel(
        text: String,
        emphasized: Boolean = false,
    ): TextView =
        TextView(this).apply {
            this.text = text
            textSize = if (emphasized) 32f else 20f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(if (emphasized) "#1F1F1F".toColorInt() else "#2F5EA6".toColorInt())
            gravity = Gravity.CENTER_VERTICAL
            layoutParams =
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                    val horizontalMargin = (10 * resources.displayMetrics.density).toInt()
                    marginStart = horizontalMargin
                    marginEnd = horizontalMargin
                }
        }

    private fun formatFrequencyForUnit(frequencyHz: Long): String {
        return when (frequencyDisplayUnit) {
            AndroidFrequencyDisplayUnit.KHZ -> "${frequencyHz / 1_000L} kHz"
            AndroidFrequencyDisplayUnit.MHZ -> FrequencySupport.formatFrequencyMhz(frequencyHz)
        }
    }

    private fun alternateFrequencyForUnit(frequencyHz: Long): String {
        return when (frequencyDisplayUnit) {
            AndroidFrequencyDisplayUnit.KHZ -> FrequencySupport.formatFrequencyMhz(frequencyHz)
            AndroidFrequencyDisplayUnit.MHZ -> "${frequencyHz / 1_000L} kHz"
        }
    }

    private fun formatTemperatureForUnit(temperatureC: Double?): String {
        val value = temperatureC ?: return "<unknown>"
        return when (temperatureDisplayUnit) {
            AndroidTemperatureDisplayUnit.CELSIUS -> String.format(java.util.Locale.US, "%.1f C", value)
            AndroidTemperatureDisplayUnit.FAHRENHEIT -> String.format(java.util.Locale.US, "%.1f F", (value * 9.0 / 5.0) + 32.0)
        }
    }

    private fun formatTemperatureForDeviceData(
        temperatureC: Double?,
        supported: Boolean,
    ): String {
        return if (supported) {
            formatTemperatureForUnit(temperatureC)
        } else {
            "Not supported"
        }
    }

    private fun applyTemperatureRowAppearance(
        labelView: TextView?,
        fieldView: TextView,
        temperatureC: Double?,
    ) {
        val alertColor =
            when (TemperatureAlertSupport.alertLevel(temperatureC)) {
                TemperatureAlertLevel.NORMAL -> null
                TemperatureAlertLevel.WARNING -> "#9A3412".toColorInt()
                TemperatureAlertLevel.DANGER -> "#9E1C1C".toColorInt()
            }
        labelView?.setTextColor(alertColor ?: "#1F1F1F".toColorInt())
        fieldView.setTextColor(alertColor ?: "#1F2937".toColorInt())
    }

    private fun configureIndependentTextEditor(editor: EditText) {
        editor.imeOptions = EditorInfo.IME_ACTION_DONE
        editor.setOnEditorActionListener { view, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                dismissKeyboard(view)
                view.clearFocus()
                true
            } else {
                false
            }
        }
    }

    private fun configureCommitTextEditor(
        editor: EditText,
        onCommit: () -> Unit,
    ) {
        editor.setBackgroundColor(Color.WHITE)
        configureIndependentTextEditor(editor)
        editor.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                onCommit()
            }
        }
    }

    private fun readOnlyField(
        text: String,
        textSizeSp: Float = 15f,
        singleLine: Boolean = false,
        maxLines: Int? = null,
    ): TextView =
        TextView(this).apply {
            this.text = text
            textSize = textSizeSp
            setTextColor("#1F2937".toColorInt())
            if (singleLine) {
                setSingleLine(true)
            } else {
                setHorizontallyScrolling(false)
                maxLines?.let { this.maxLines = it }
            }
            val horizontalPadding = (10 * resources.displayMetrics.density).toInt()
            val verticalPadding = (8 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }

    private fun pickerField(
        text: String,
        hint: String,
        textSizeSp: Float = 15f,
        emphasizedInputStyle: Boolean = true,
        actionLabel: String = hint.ifBlank { text },
        isEnabledForInteraction: Boolean = true,
        guardCloneTemplate: Boolean = false,
        onPick: () -> Unit,
    ): EditText =
        EditText(this).apply {
            setText(text)
            this.hint = hint
            contentDescription = actionLabel
            textSize = textSizeSp
            inputType = InputType.TYPE_NULL
            isFocusable = false
            isFocusableInTouchMode = false
            isCursorVisible = false
            setSingleLine()
            applyPickerFieldPresentation(
                emphasizedInputStyle = emphasizedInputStyle,
                enabledForInteraction = isEnabledForInteraction,
            )
            setOnClickListener {
                if (guardCloneTemplate) {
                    runTimedEventSettingsChangeWithCloneTemplateGuard(onPick)
                } else {
                    onPick()
                }
            }
            installTapOnlyClick()
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }

    private fun EditText.applyPickerFieldPresentation(
        emphasizedInputStyle: Boolean,
        enabledForInteraction: Boolean = true,
    ) {
        val horizontalPadding = (10 * resources.displayMetrics.density).toInt()
        val verticalPadding = (8 * resources.displayMetrics.density).toInt()
        setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
        isEnabled = enabledForInteraction
        isClickable = enabledForInteraction
        if (enabledForInteraction && emphasizedInputStyle) {
            setBackgroundColor(Color.WHITE)
            setTextColor("#1F2937".toColorInt())
            alpha = 1f
        } else if (enabledForInteraction) {
            background = null
            setTextColor("#4B5563".toColorInt())
            alpha = 1f
        } else {
            if (emphasizedInputStyle) {
                setBackgroundColor("#E5E7EB".toColorInt())
            } else {
                background = null
            }
            setTextColor("#9CA3AF".toColorInt())
            alpha = 1f
        }
    }

    private fun deviceTimeRowLabel(
        systemNow: LocalDateTime,
        syncInProgress: Boolean,
    ): String {
        val skewText = deviceTimeClockSkewMillisForUi(systemNow)?.let(JvmTimeSupport::formatSignedDurationMillis)
        val actionText =
            when {
                syncInProgress -> "Sync in Progress..."
                deviceTimeSetMode == AndroidDeviceTimeSetMode.AUTOMATIC -> "Auto"
                deviceTimeSetMode == AndroidDeviceTimeSetMode.SEMI_AUTOMATIC -> "Tap to Sync"
                else -> "Manual"
            }
        return if (skewText == null) {
            "Device Time - $actionText"
        } else {
            "Device Time ($skewText) - $actionText"
        }
    }

    private fun timestampFieldTextSizeSp(): Float {
        return if (deviceDataVisible) 14f else 15f
    }

    private fun dismissKeyboard(view: View) {
        val inputMethodManager = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        inputMethodManager?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun pickDateTime(
        initialValue: String,
        defaultValue: LocalDateTime = LocalDateTime.now().withSecond(0).withNano(0),
        onCanceled: () -> Unit = {},
        onSelected: (LocalDateTime) -> Unit,
    ) {
        val initialDateTime = parseDateTimeInput(initialValue) ?: defaultValue
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedDate = initialDateTime.withYear(year).withMonth(month + 1).withDayOfMonth(dayOfMonth)
                TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        onSelected(selectedDate.withHour(hourOfDay).withMinute(minute).withSecond(0).withNano(0))
                    },
                    initialDateTime.hour,
                    initialDateTime.minute,
                    true,
                ).apply {
                    setOnCancelListener { onCanceled() }
                }.showLogged("Pick Time")
            },
            initialDateTime.year,
            initialDateTime.monthValue - 1,
            initialDateTime.dayOfMonth,
        ).apply {
            setOnCancelListener { onCanceled() }
        }.showLogged("Pick Date")
    }

    private fun pickValidatedStartTime(
        initialValue: String,
        currentTimeCompact: String?,
        allowPastStart: Boolean,
        onCanceled: () -> Unit,
        onAdjustedToMinimum: (String) -> Unit,
        onSelected: (String) -> Unit,
    ) {
        pickDateTime(
            initialValue = initialValue,
            onCanceled = onCanceled,
        ) { selected ->
            val selectedDisplayTimestamp = formatDisplayTimestamp(selected)
            val selectedCompact = JvmTimeSupport.parseOptionalCompactTimestamp(selectedDisplayTimestamp) ?: return@pickDateTime

            val normalizedSelection = try {
                JvmTimeSupport.normalizeStartTimeForChange(
                    startTimeCompact = selectedCompact,
                    currentTimeCompact = currentTimeCompact,
                    allowPastStart = allowPastStart,
                    stepMinutes = 5,
                )
            } catch (exception: Exception) {
                showStartTimeValidationDialog(
                    message = exception.message ?: "Invalid Start Time.",
                    onDismiss = onCanceled,
                )
                return@pickDateTime
            }

            val normalizedStart = normalizedSelection.startTimeCompact ?: return@pickDateTime
            if (normalizedSelection.wasAdjustedToMinimum) {
                val normalizedDisplay = JvmTimeSupport.formatCompactTimestamp(normalizedStart)
                showStartTimeValidationDialog(
                    message = JvmTimeSupport.startTimeBeforeDeviceTimeMessage(),
                    onDismiss = {
                        onAdjustedToMinimum(normalizedDisplay)
                        pickValidatedStartTime(
                            initialValue = normalizedDisplay,
                            currentTimeCompact = currentTimeCompact,
                            allowPastStart = allowPastStart,
                            onCanceled = onCanceled,
                            onAdjustedToMinimum = onAdjustedToMinimum,
                            onSelected = onSelected,
                        )
                    },
                )
                return@pickDateTime
            }

            onSelected(normalizedStart)
        }
    }

    private fun showStartTimeValidationDialog(
        message: String,
        onDismiss: () -> Unit,
    ) {
        AlertDialog.Builder(this)
            .setTitle("Start Time")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                onDismiss()
            }
            .setOnCancelListener { onDismiss() }
            .showLogged("Start Time")
    }

    private fun showRelativeTimePickerDialog(
        title: String,
        initialSelection: RelativeTimeSelection,
        onSelected: (RelativeTimeSelection) -> Unit,
    ) {
        val dialogHorizontalPadding = (16 * resources.displayMetrics.density).toInt()
        val previewView =
            sectionBody("").apply {
                setTextColor("#2F5EA6".toColorInt())
                setTypeface(Typeface.DEFAULT_BOLD)
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, (12 * resources.displayMetrics.density).toInt())
            }
        val pickerLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dialogHorizontalPadding, 0, dialogHorizontalPadding, 0)
                addView(previewView)
            }

        val hourDigits = initialSelection.hours.coerceIn(0, 480).toString().padStart(3, '0')
        val hundredsSpinner = digitSpinner((0..4).toList(), hourDigits[0].digitToInt())
        val tensSpinner = digitSpinner((0..9).toList(), hourDigits[1].digitToInt())
        val onesSpinner = digitSpinner((0..9).toList(), hourDigits[2].digitToInt())
        val minuteOptions = listOf("TOTH") + (0..55 step 5).map { it.toString().padStart(2, '0') }
        val initialMinuteOption = if (initialSelection.useTopOfHour) "TOTH" else initialSelection.minutes.toString().padStart(2, '0')
        val minuteSpinner = dialogSelectionSpinner(minuteOptions, initialMinuteOption, emphasized = true)

        val row =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(pickerContextLabel("+", emphasized = true))
                addView(hundredsSpinner)
                addView(tensSpinner)
                addView(onesSpinner)
                addView(pickerContextLabel("h", emphasized = true))
                addView(minuteSpinner)
                addView(pickerContextLabel("m", emphasized = true))
            }
        pickerLayout.addView(row, 0)

        val currentSelection: () -> RelativeTimeSelection = {
            val rawHours =
                ((hundredsSpinner.selectedItem as Int) * 100) +
                    ((tensSpinner.selectedItem as Int) * 10) +
                    (onesSpinner.selectedItem as Int)
            val boundedHours = rawHours.coerceIn(0, 480)
            if (boundedHours != rawHours) {
                val boundedText = boundedHours.toString().padStart(3, '0')
                setSpinnerSelectionByValue(hundredsSpinner, (0..4).toList(), boundedText[0].digitToInt())
                setSpinnerSelectionByValue(tensSpinner, (0..9).toList(), boundedText[1].digitToInt())
                setSpinnerSelectionByValue(onesSpinner, (0..9).toList(), boundedText[2].digitToInt())
            }
            val minuteChoice = minuteSpinner.selectedItem as String
            RelativeTimeSelection(
                hours = boundedHours,
                minutes = if (minuteChoice == "TOTH") 0 else minuteChoice.toInt(),
                useTopOfHour = minuteChoice == "TOTH",
            )
        }

        val refreshSelection = {
            previewView.text = formatRelativeTimeSelection(currentSelection())
        }
        wireDigitSpinner(hundredsSpinner, refreshSelection)
        wireDigitSpinner(tensSpinner, refreshSelection)
        wireDigitSpinner(onesSpinner, refreshSelection)
        wireImmediateSelectionSpinner(minuteSpinner, initialMinuteOption) { _ -> refreshSelection() }
        refreshSelection.invoke()
        pickerLayout.addView(sectionBody("TOTH = Top of the Hour"))

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(pickerLayout)
            .setPositiveButton("OK") { _, _ ->
                onSelected(currentSelection())
            }
            .setNegativeButton("Cancel", null)
            .showLogged(title)
    }

    private fun parseDateTimeInput(value: String): LocalDateTime? {
        val compactTimestamp = runCatching { JvmTimeSupport.parseOptionalCompactTimestamp(value) }.getOrNull() ?: return null
        return runCatching { JvmTimeSupport.parseCompactTimestamp(compactTimestamp) }.getOrNull()
    }

    private fun formatDisplayTimestamp(value: LocalDateTime): String {
        return JvmTimeSupport.formatCompactTimestamp(JvmTimeSupport.formatCompactTimestamp(value))
    }

    private fun saveDiagnosticsExpandedPreference() {
        uiPreferences.edit { putBoolean(PREF_DIAGNOSTICS_EXPANDED, developerDiagnosticsExpanded) }
    }

    private fun saveRawSerialVisiblePreference() {
        uiPreferences.edit { putBoolean(PREF_RAW_SERIAL_VISIBLE, rawSerialVisible) }
    }

    private fun saveSystemTimeVisiblePreference() {
        uiPreferences.edit { putBoolean(PREF_SYSTEM_TIME_VISIBLE, systemTimeVisible) }
    }

    private fun saveDeviceDataVisiblePreference() {
        uiPreferences.edit { putBoolean(PREF_DEVICE_DATA_VISIBLE, deviceDataVisible) }
    }

    private fun saveScheduleTimeInputModePreference() {
        uiPreferences.edit { putString(PREF_SCHEDULE_TIME_INPUT_MODE, scheduleTimeInputMode.name) }
    }

    private fun saveDefaultEventLengthPreference() {
        uiPreferences.edit {
            putInt(PREF_DEFAULT_EVENT_LENGTH_MINUTES, defaultEventLengthMinutes.coerceIn(10, 24 * 60))
        }
    }

    private fun loadTimedEventDefaultFrequenciesPreference(): TimedEventDefaultFrequencies {
        val defaults = FrequencySupport.defaultTimedEventFrequencies
        return FrequencySupport.sanitizeTimedEventDefaultFrequencies(
            TimedEventDefaultFrequencies(
                frequency1Hz = uiPreferences.getLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_1_HZ, defaults.frequency1Hz),
                frequency2Hz = uiPreferences.getLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_2_HZ, defaults.frequency2Hz),
                frequency3Hz = uiPreferences.getLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_3_HZ, defaults.frequency3Hz),
                frequencyBHz = uiPreferences.getLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_B_HZ, defaults.frequencyBHz),
            ),
        )
    }

    private fun saveTimedEventDefaultFrequenciesPreference() {
        val sanitizedDefaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(timedEventDefaultFrequencies)
        timedEventDefaultFrequencies = sanitizedDefaults
        uiPreferences.edit {
            putLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_1_HZ, sanitizedDefaults.frequency1Hz)
            putLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_2_HZ, sanitizedDefaults.frequency2Hz)
            putLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_3_HZ, sanitizedDefaults.frequency3Hz)
            putLong(PREF_TIMED_EVENT_DEFAULT_FREQUENCY_B_HZ, sanitizedDefaults.frequencyBHz)
        }
    }

    private fun timedEventDefaultFrequencyText(frequencyHz: Long): String {
        return "%.3f".format(Locale.US, frequencyHz / 1_000_000.0)
    }

    private fun relativeEditorSelectionForStart(
        baseCompact: String?,
        targetCompact: String?,
    ): RelativeTimeSelection {
        return relativeStartDisplaySelectionOverride ?: deriveRelativeTimeSelection(baseCompact, targetCompact)
    }

    private fun relativeEditorSelectionForFinish(
        startTimeCompact: String?,
        finishTimeCompact: String?,
    ): RelativeTimeSelection {
        return relativeFinishDisplaySelectionOverride
            ?: JvmTimeSupport.validEventDuration(startTimeCompact, finishTimeCompact)?.let(::relativeTimeSelectionForDuration)
            ?: defaultEventLengthRelativeSelection()
    }

    private fun defaultEventLengthRelativeSelection(): RelativeTimeSelection {
        return RelativeScheduleSupport.selectionForDuration(defaultEventLengthMinutes).toAndroidSelection()
    }

    private fun relativeTimeSelectionForDuration(duration: Duration): RelativeTimeSelection {
        return RelativeScheduleSupport.selectionForDuration(duration).toAndroidSelection()
    }

    private fun clearRelativeScheduleDisplayOverrides() {
        relativeStartDisplaySelectionOverride = null
        relativeFinishDisplaySelectionOverride = null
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
            defaultEventLengthMinutes = defaultEventLengthMinutes,
        )
        if (plannedOptions.size == 1) {
            runAfterModalUiSettles {
                onSelected(plannedOptions.single().toAndroidStartTimeFinishAdjustmentChoice())
            }
            return
        }
        val options = plannedOptions.map { it.toAndroidStartTimeFinishAdjustmentChoice() }
        if (options.isEmpty()) {
            runAfterModalUiSettles {
                onSelected(
                    StartTimeAdjustmentOption(
                        kind = StartTimeAdjustmentOptionKind.ADJUST_FOR_DEFAULT_DURATION,
                        duration = Duration.ofMinutes(defaultEventLengthMinutes.toLong()),
                    ).toAndroidStartTimeFinishAdjustmentChoice(),
                )
            }
            return
        }
        runAfterModalUiSettles {
            if (startTimeFinishAdjustmentDialogOpen) {
                return@runAfterModalUiSettles
            }
            startTimeFinishAdjustmentDialogOpen = true
            var actionHandled = false
            var dialog: AlertDialog? = null

            fun completeSelection(choice: StartTimeFinishAdjustmentChoice) {
                if (actionHandled) {
                    return
                }
                actionHandled = true
                startTimeFinishAdjustmentDialogOpen = false
                dialog?.dismiss()
                runAfterModalUiSettles {
                    onSelected(choice)
                }
            }

            fun completeCancel() {
                if (actionHandled) {
                    return
                }
                actionHandled = true
                startTimeFinishAdjustmentDialogOpen = false
                dialog?.dismiss()
                runAfterModalUiSettles {
                    onCancel()
                }
            }

            val contentView =
                LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    val horizontalPadding = (20 * resources.displayMetrics.density).toInt()
                    val verticalPadding = (12 * resources.displayMetrics.density).toInt()
                    setPadding(horizontalPadding, verticalPadding, horizontalPadding, 0)
                    addView(
                        TextView(this@MainActivity).apply {
                            text = getString(R.string.choose_event_duration)
                            textSize = 15f
                            val bottomPadding = (12 * resources.displayMetrics.density).toInt()
                            setPadding(0, 0, 0, bottomPadding)
                        },
                    )
                    options.forEach { option ->
                        addView(
                            Button(this@MainActivity).apply {
                                text = option.label
                                isAllCaps = false
                                setOnClickListener {
                                    completeSelection(option)
                                }
                            },
                        )
                    }
                }

            dialog = AlertDialog.Builder(this)
                .setTitle("Adjust Finish Time")
                .setView(contentView)
                .setNegativeButton("Cancel") { _, _ ->
                    completeCancel()
                }
                .setOnCancelListener {
                    completeCancel()
                }
                .showLogged("Adjust Finish Time")
        }
    }

    private fun StartTimeAdjustmentOption.toAndroidStartTimeFinishAdjustmentChoice(): StartTimeFinishAdjustmentChoice {
        return when (kind) {
            StartTimeAdjustmentOptionKind.KEEP_EXISTING_DURATION -> StartTimeFinishAdjustmentChoice(
                label = "Keep ${JvmTimeSupport.formatDurationCompact(duration!!)}",
                duration = duration,
            )
            StartTimeAdjustmentOptionKind.ADJUST_FOR_DEFAULT_DURATION -> StartTimeFinishAdjustmentChoice(
                label = "Adjust for ${formatDefaultEventLength(defaultEventLengthMinutes)}",
                duration = duration,
            )
            StartTimeAdjustmentOptionKind.LEAVE_FINISH_UNCHANGED -> StartTimeFinishAdjustmentChoice(
                label = "Leave Finish unchanged (${JvmTimeSupport.formatDurationCompact(duration!!)})",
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
        val autoChoice = plan.autoChoice
        if (autoChoice != null) {
            runAfterModalUiSettles {
                onSelected(autoChoice)
            }
            return
        }
        val options = plan.options
        if (options.isEmpty()) {
            runAfterModalUiSettles {
                onSelected(StartTimeDaysToRunChoice.RESET)
            }
            return
        }
        var actionHandled = false
        var dialog: AlertDialog? = null

        fun completeSelection(choice: StartTimeDaysToRunChoice) {
            if (actionHandled) {
                return
            }
            actionHandled = true
            dialog?.dismiss()
            runAfterModalUiSettles {
                onSelected(choice)
            }
        }

        fun completeCancel() {
            if (actionHandled) {
                return
            }
            actionHandled = true
            dialog?.dismiss()
            runAfterModalUiSettles {
                onCancel()
            }
        }

        val contentView =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val horizontalPadding = (20 * resources.displayMetrics.density).toInt()
                val verticalPadding = (12 * resources.displayMetrics.density).toInt()
                setPadding(horizontalPadding, verticalPadding, horizontalPadding, 0)
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.choose_days_to_run_handling)
                        textSize = 15f
                        val bottomPadding = (12 * resources.displayMetrics.density).toInt()
                        setPadding(0, 0, 0, bottomPadding)
                    },
                )
                options.forEach { option ->
                    addView(
                        Button(this@MainActivity).apply {
                            text = option.label
                            isAllCaps = false
                            setOnClickListener {
                                completeSelection(option.choice)
                            }
                        },
                    )
                }
            }

        dialog = AlertDialog.Builder(this)
            .setTitle("Days To Run")
            .setView(contentView)
            .setNegativeButton("Cancel") { _, _ ->
                completeCancel()
            }
            .setOnCancelListener {
                completeCancel()
            }
            .showLogged("Days To Run")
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
        multiDayDurationGuardDialogOpen = true
        AlertDialog.Builder(this)
            .setTitle("Invalid Multi-Day Event")
            .setMessage("Multi-day events must last less than 24 hours. Choose how to proceed:")
            .setItems(options.map { it.label }.toTypedArray()) { dialog, which ->
                multiDayDurationGuardDialogOpen = false
                dialog.dismiss()
                runAfterModalUiSettles {
                    onSelected(options[which])
                }
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                multiDayDurationGuardDialogOpen = false
                dialog.dismiss()
                runAfterModalUiSettles {
                    onCancel()
                }
            }
            .setOnCancelListener {
                multiDayDurationGuardDialogOpen = false
                runAfterModalUiSettles {
                    onCancel()
                }
            }
            .showLogged("Invalid Multi-Day Event")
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
        val selectedDevice = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot?.info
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
                val currentDevice = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot?.info
                if (!isPreviewModeActive() && !ScheduleSubmitSupport.sameDeviceForSchedule(selectedDevice, currentDevice)) {
                    Toast.makeText(this, "Device changed. Review the schedule and select the days again.", Toast.LENGTH_LONG).show()
                    onCancel()
                    return@resolveMultiDayDurationGuardForScheduleChange
                }
                onResolved(requestedDaysToRun, resolvedDuration ?: proposedDuration)
            }
        }
    }

    private fun runAfterModalUiSettles(action: () -> Unit) {
        content.post {
            content.post {
                action()
            }
        }
    }

    private fun currentFinishTimeCompactForStartAdjustment(
        editorText: String,
        originalFinishTimeCompact: String?,
    ): String? {
        if (scheduleTimeInputMode != AndroidScheduleTimeInputMode.ABSOLUTE) {
            return originalFinishTimeCompact
        }
        return parseDateTimeInput(editorText)?.let(JvmTimeSupport::formatCompactTimestamp) ?: originalFinishTimeCompact
    }

    private fun validateDefaultEventLengthMinutes(minutes: Int): Int {
        return RelativeScheduleSupport.validateDefaultEventLengthMinutes(minutes)
    }

    private fun formatDefaultEventLength(minutes: Int): String {
        return RelativeScheduleSupport.formatDefaultEventLength(minutes)
    }

    private fun deriveRelativeTimeSelection(
        baseCompact: String?,
        targetCompact: String?,
    ): RelativeTimeSelection {
        return RelativeScheduleSupport.deriveSelection(baseCompact, targetCompact).toAndroidSelection()
    }

    private fun formatRelativeTimeSelection(selection: RelativeTimeSelection): String {
        return RelativeScheduleSupport.formatSelection(selection.toSharedSelection())
    }

    private fun formatRelativeTimeCommand(selection: RelativeTimeSelection): String {
        return RelativeScheduleSupport.formatCommand(selection.toSharedSelection())
    }

    private fun saveFrequencyDisplayUnitPreference() {
        uiPreferences.edit { putString(PREF_FREQUENCY_DISPLAY_UNIT, frequencyDisplayUnit.name) }
    }

    private fun saveTemperatureDisplayUnitPreference() {
        uiPreferences.edit { putString(PREF_TEMPERATURE_DISPLAY_UNIT, temperatureDisplayUnit.name) }
    }

    private fun saveDeviceTimeSetModePreference() {
        uiPreferences.edit {
            putString(PREF_DEVICE_TIME_SET_MODE, deviceTimeSetMode.name)
            putBoolean(PREF_DEVICE_TIME_SET_MODE_MIGRATED, true)
        }
    }

    private fun loadDeviceTimeSetModePreference(rawValue: String?): AndroidDeviceTimeSetMode {
        return when (rawValue) {
            AndroidDeviceTimeSetMode.AUTOMATIC.name -> {
                if (uiPreferences.getBoolean(PREF_DEVICE_TIME_SET_MODE_MIGRATED, false)) {
                    AndroidDeviceTimeSetMode.AUTOMATIC
                } else {
                    uiPreferences.edit {
                        putString(PREF_DEVICE_TIME_SET_MODE, AndroidDeviceTimeSetMode.SEMI_AUTOMATIC.name)
                        putBoolean(PREF_DEVICE_TIME_SET_MODE_MIGRATED, true)
                    }
                    AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
                }
            }
            AndroidDeviceTimeSetMode.SEMI_AUTOMATIC.name -> AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
            AndroidDeviceTimeSetMode.MANUAL.name -> AndroidDeviceTimeSetMode.MANUAL
            else -> AndroidDeviceTimeSetMode.SEMI_AUTOMATIC
        }
    }

    private fun deviceTimeSetModeDisplayName(mode: AndroidDeviceTimeSetMode = deviceTimeSetMode): String {
        return when (mode) {
            AndroidDeviceTimeSetMode.AUTOMATIC -> "Automatic"
            AndroidDeviceTimeSetMode.SEMI_AUTOMATIC -> "Semi-Automatic"
            AndroidDeviceTimeSetMode.MANUAL -> "Manual"
        }
    }

    private fun cardLayout(): LinearLayout {
        val cardPadding = (12 * resources.displayMetrics.density).toInt()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
            setBackgroundColor(0xFFF6F3EA.toInt())
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (12 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }
    }

    private fun timedEventCardLayout(): LinearLayout =
        outlinedCardLayout(
            backgroundColor = 0xFFEFF6FF.toInt(),
            strokeColor = CLONE_THEME_BLUE,
        )

    private fun outlinedCardLayout(
        backgroundColor: Int = 0xFFF6F3EA.toInt(),
        strokeColor: Int = Color.BLACK,
    ): LinearLayout =
        cardLayout().apply {
            val strokePx = (2 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
            background =
                GradientDrawable().apply {
                    setColor(backgroundColor)
                    setStroke(strokePx, strokeColor)
                    cornerRadius = 8 * resources.displayMetrics.density
                }
        }

    private fun fieldLabel(text: String): TextView =
        TextView(this).apply {
            this.text = text
            setTypeface(Typeface.DEFAULT_BOLD)
            textSize = 14f
            val bottomPadding = (4 * resources.displayMetrics.density).toInt()
            setPadding(0, 0, 0, bottomPadding)
        }

    private fun disclosureButton(
        label: String,
        expanded: Boolean,
        onClick: () -> Unit,
    ): Button = rowButton(if (expanded) "Hide $label" else "Show $label", onClick)

    private fun formatEventTypeLabel(eventType: EventType): String =
        eventType.name.lowercase().replaceFirstChar { it.uppercase() }

    private fun formatArduconFoxRoleLabel(role: ArduconFoxRole): String =
        "${role.roleName} - ${role.morsePatternSent}"

    private fun formatPttResetSetting(value: Int?): String =
        when (value) {
            0 -> "PTT Resets OFF"
            1 -> "PTT Resets ON"
            else -> "Unknown"
        }

    private fun pttResetOptions(): List<String> = listOf("PTT Resets OFF", "PTT Resets ON")

    private fun parsePttResetSetting(value: String): Int =
        if (value == "PTT Resets ON") 1 else 0

    private fun amToneOptions(): List<String> = listOf("OFF", "1", "2", "3", "4", "5", "6")

    private fun formatAmToneSetting(value: Int?): String =
        when (value) {
            0 -> "OFF"
            in 1..6 -> value.toString()
            else -> "OFF"
        }

    private fun parseAmToneSetting(value: String): Int =
        if (value == "OFF") 0 else value.toIntOrNull()?.coerceIn(0, 6) ?: 0

    private fun rowButton(text: String, onClick: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            contentDescription = text
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
            }
            setOnClickListener { onClick() }
            installTapOnlyClick()
        }

    private fun weightedButton(
        text: String,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ): Button =
        Button(this).apply {
            this.text = text
            contentDescription = text
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.55f
            layoutParams =
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                    val horizontalMargin = (4 * resources.displayMetrics.density).toInt()
                    this.marginEnd = horizontalMargin
                }
            setOnClickListener { onClick() }
            installTapOnlyClick()
        }

    private fun View.installTapOnlyClick(onTap: ((View) -> Unit)? = null) {
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var movedBeyondTap = false
        setOnTouchListener { touchedView, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    movedBeyondTap = false
                    touchedView.isPressed = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop) {
                        movedBeyondTap = true
                        touchedView.isPressed = false
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val shouldClick = !movedBeyondTap && touchedView.isEnabled && touchedView.isClickable
                    touchedView.isPressed = false
                    if (shouldClick) {
                        touchedView.playSoundEffect(SoundEffectConstants.CLICK)
                        if (onTap == null) {
                            touchedView.performClick()
                        } else {
                            onTap(touchedView)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    touchedView.isPressed = false
                    true
                }
                else -> false
            }
        }
    }

    private fun cloneWorkflowPresentation(uiState: AndroidUiState): CloneWorkflowPresentation {
        val snapshot = uiState.sessionViewState?.state?.snapshot
        return CloneWorkflowPresentationSupport.present(
            templateLoaded = uiState.cloneTemplateTimedEventEditsLocked,
            canLoadTemplate = snapshot?.capabilities?.supportsScheduling == true &&
                !uiState.probeInFlight && !uiState.replacementReloadInProgress,
            canClone = uiState.canClone,
            templateSettings = uiState.cloneTemplateSettings,
            templateSourceDeviceUniqueId = uiState.cloneTemplateSourceDeviceUniqueId,
            attachedSettings = snapshot?.settings,
            attachedDeviceUniqueId = snapshot?.info?.deviceUniqueId,
        )
    }

    private fun headerCloneControls(uiState: AndroidUiState): LinearLayout {
        val presentation = cloneWorkflowPresentation(uiState)
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                weightedButton(presentation.loadLabel, enabled = presentation.loadEnabled) {
                    val currentUiState = AndroidSessionController.snapshotUiState()
                    confirmCloneTemplateReplacement(cloneWorkflowPresentation(currentUiState)) {
                        loadCloneSettingsFromAttachedDevice(currentUiState.latestLoadedDeviceName)
                    }
                }.apply {
                    setBackgroundColor("#1E40AF".toColorInt())
                    setTextColor(Color.WHITE)
                    contentDescription = presentation.loadContentDescription
                },
            )
            addView(
                weightedButton(presentation.cloneLabel, enabled = presentation.cloneEnabled) {
                    val selected = uiState.sessionViewState?.state?.snapshot ?: return@weightedButton
                    val template = uiState.cloneTemplateSettings ?: return@weightedButton
                    val restore = CloneSourceRestore.forTarget(uiState.cloneTemplateSourceDeviceUniqueId, template, selected.info)
                    // This callback belongs to one click. Never remember consent on activity recreation.
                    fun proceed() = maybeRunCloneWithClockWarning(uiState, uiState.latestLoadedDeviceName, restore)
                    if (restore == null) {
                        proceed()
                    } else {
                        confirmSourceRestore(restore, uiState, ::proceed)
                    }
                }.apply {
                    setBackgroundColor(cloneButtonColor(uiState))
                    setTextColor(Color.WHITE)
                    contentDescription = presentation.cloneContentDescription
                },
            )
        }
    }

    private fun confirmSourceRestore(restore: CloneSourceRestore, uiState: AndroidUiState, proceed: () -> Unit) {
        if (!activityResumed || powerDialog != null) return
        // Reuse the modal guard to suspend automatic clock writes and cancel on pause.
        val target = uiState.latestLoadedTarget to uiState.sessionViewState?.state?.snapshot?.info?.deviceUniqueId
        var approved = false
        powerDialog = AlertDialog.Builder(this)
            .setTitle(CloneSourceRestore.title)
            .setMessage(restore.message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(CloneSourceRestore.action) { _, _ -> approved = true }
            .setOnDismissListener {
                powerDialog = null
                if (approved && activityResumed && !isFinishing && !isDestroyed) {
                    declinedClockTarget = null
                    proceed()
                } else {
                    declinedClockTarget = target
                }
            }
            .showLogged(CloneSourceRestore.title)
    }

    private fun confirmCloneTemplateReplacement(
        presentation: CloneWorkflowPresentation,
        onConfirmed: () -> Unit,
    ) {
        val message = presentation.replacementConfirmationMessage
        if (message == null) {
            onConfirmed()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Replace Clone Settings")
            .setMessage(message)
            .setPositiveButton("Replace") { _, _ -> onConfirmed() }
            .setNegativeButton("Cancel", null)
            .showLogged("Replace Clone Settings")
    }

    private fun cloneButtonColor(uiState: AndroidUiState = AndroidSessionController.snapshotUiState()): Int {
        return if (uiState.cloneTemplateTimedEventEditsLocked) {
            "#B91C1C".toColorInt()
        } else {
            "#1E40AF".toColorInt()
        }
    }

    private fun showSavedCloneSettings() {
        val product = AndroidSessionController.snapshotUiState().sessionViewState?.state?.snapshot?.info?.productName
        val encoded = uiPreferences.all[SavedCloneSettings.key]?.toString()
        val review = SavedCloneSettings.review(
            encoded,
            product,
            formatFrequency = ::formatFrequencyForUnit,
        )
        val dialog = AlertDialog.Builder(this)
            .setTitle(SavedCloneSettings.title)
            .setMessage(review.message)
            .setNegativeButton("Close", null)
        review.editable?.let { record ->
            dialog.setNeutralButton(SavedCloneEditor.title) { _, _ ->
                showSavedCloneEditor(record, requireNotNull(encoded))
            }
        }
        review.usable?.let { record ->
            dialog.setPositiveButton(SavedCloneSettings.useLabel) { _, _ ->
                AndroidSessionController.useSavedCloneSettings(record)
            }
        }
        dialog.showSavedCloneDialog(SavedCloneSettings.title)
    }

    private fun AlertDialog.Builder.showSavedCloneDialog(title: String): AlertDialog {
        // The next dialog can be visible before the previous one finishes dismissing.
        // Keep automatic clock sync suspended throughout review and editing.
        val dialog = showLogged(title)
        // Android's default landscape width stacks the three review actions in
        // a clipped, scrollable footer on small phones. Give them a full row.
        val metrics = resources.displayMetrics
        dialog.window?.setLayout(minOf(metrics.widthPixels, (680 * metrics.density).toInt()), WRAP_CONTENT)
        for (button in listOf(AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)) {
            dialog.getButton(button)?.isAllCaps = false
        }
        savedCloneDialog = dialog
        dialog.setOnDismissListener { if (savedCloneDialog === dialog) savedCloneDialog = null }
        return dialog
    }

    private fun showSavedCloneEditor(record: SavedCloneSettings, original: String) {
        val editor = SavedCloneEditor(record, frequencyDisplayUnit == AndroidFrequencyDisplayUnit.KHZ)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (20 * resources.displayMetrics.density).toInt()
            setPadding(inset, inset / 2, inset, 0)
            addView(TextView(this@MainActivity).apply { text = editor.help })
        }
        // Avoid the live form's immediate-submit listeners, including on focus changes.
        val inputs = editor.initial.mapValues { (field, initial) ->
            val input: View = if (field == CloneField.EVENT) {
                dialogSelectionSpinner(editor.events, EventType.valueOf(initial))
            } else {
                EditText(this).apply {
                    inputType = when (field) {
                        CloneField.STATION -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                        CloneField.START, CloneField.FINISH -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        CloneField.DAYS, CloneField.ID_SPEED, CloneField.PATTERN_SPEED -> InputType.TYPE_CLASS_NUMBER
                        else -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                    }
                    setSingleLine()
                    setText(initial)
                    setSelectAllOnFocus(true)
                }
            }
            input.id = View.generateViewId()
            val label = editor.label(field)
            val row = if (resources.configuration.screenWidthDp >= 500) {
                compactLabeledRow(label, input, labelWidthDp = 150) { it.labelFor = input.id }
            } else {
                stackedLabeledRow(label, input) { it.labelFor = input.id }
            }
            content.addView(row)
            input
        }
        (inputs[CloneField.EVENT] as? Spinner)?.let { event ->
            fun refreshSpeed() {
                inputs[CloneField.PATTERN_SPEED]?.isEnabled =
                    EventProfileSupport.patternSpeedBelongsToTimedEventSettings(event.selectedItem as EventType)
            }
            refreshSpeed()
            event.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = refreshSpeed()
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(SavedCloneEditor.title)
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(SavedCloneEditor.save, null)
            .showSavedCloneDialog(SavedCloneEditor.title)

        fun showError(message: String?) {
            AlertDialog.Builder(this).setTitle(SavedCloneEditor.title).setMessage(message)
                .setPositiveButton(android.R.string.ok, null).showLogged(SavedCloneEditor.title)
        }
        // A custom listener keeps the draft open on validation errors or a declined warning.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val draft = runCatching {
                editor.prepare(inputs.mapValues { (_, view) ->
                    if (view is Spinner) view.selectedItem.toString() else (view as EditText).text.toString()
                })
            }.getOrElse {
                showError(it.message)
                return@setOnClickListener
            }
            fun save() {
                if (uiPreferences.getString(SavedCloneSettings.key, null) != original) {
                    showError(SavedCloneEditor.changed)
                    return
                }
                runCatching { uiPreferences.edit { putString(SavedCloneSettings.key, draft.encoded) } }.onFailure {
                    showError(SavedCloneEditor.failed)
                    return
                }
                // Retire the previously selected race before offering the revised copy.
                AndroidSessionController.allowCloneTemplateTimedEventEdits()
                dialog.dismiss()
                showSavedCloneSettings()
            }
            if (draft.warning == null) {
                save()
            } else {
                AlertDialog.Builder(this).setTitle(SavedCloneEditor.title).setMessage(draft.warning)
                    .setNegativeButton(R.string.action_cancel, null)
                    .setPositiveButton(SavedCloneEditor.save) { _, _ -> save() }
                    .showLogged(SavedCloneEditor.title)
            }
        }
    }

    private fun loadCloneSettingsFromAttachedDevice(requestedDeviceName: String?) {
        AndroidSessionController.reloadCloneTemplateFromAttachedDevice(
            context = applicationContext,
            requestedDeviceName = requestedDeviceName,
        ) { result ->
            // Probes and automated bench commands can use the session template.
            // Only an explicit source load may replace local edits with a device reading.
            result.getOrNull()?.state?.snapshot?.let { source ->
                runCatching {
                    val encoded = SavedCloneSettings.encode(source)
                    uiPreferences.edit { putString(SavedCloneSettings.key, encoded) }
                }.onFailure {
                    Toast.makeText(applicationContext, SavedCloneSettings.saveFailedMessage, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun maybeRunCloneWithClockWarning(
        uiState: AndroidUiState,
        requestedDeviceName: String?,
        approvedRestore: CloneSourceRestore?,
    ) {
        val selectedSnapshot = uiState.sessionViewState?.state?.snapshot ?: return
        if (!uiState.hasClockPhaseWarning) {
            runCloneWithStatusModal(requestedDeviceName, selectedSnapshot, approvedRestore)
            return
        }

        val isSignalSlinger = selectedSnapshot.info.productName.equals("SignalSlinger", ignoreCase = true)
        val phaseSummary = uiState.clockPhaseErrorMillis?.let(JvmTimeSupport::formatSignedDurationMillis) ?: "unavailable"
        val padding = (16 * resources.displayMetrics.density).toInt()
        val buttonSpacing = (8 * resources.displayMetrics.density).toInt()
        lateinit var dialog: AlertDialog
        val container =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(padding, padding / 2, padding, 0)
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.clone_clock_warning, phaseSummary)
                        textSize = 15f
                        setTextColor("#1F2937".toColorInt())
                    },
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
                )
                addView(
                    LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(0, padding, 0, 0)
                        addView(
                            Button(this@MainActivity).apply {
                                text = getString(R.string.clone_continue)
                                setOnClickListener {
                                    dialog.dismiss()
                                    runCloneWithStatusModal(requestedDeviceName, selectedSnapshot, approvedRestore)
                                }
                            },
                            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                                bottomMargin = buttonSpacing
                            },
                        )
                        addView(
                            Button(this@MainActivity).apply {
                                text = getString(R.string.clone_sync_then_continue)
                                setOnClickListener {
                                    dialog.dismiss()
                                    if (isSignalSlinger) {
                                        // The firmware clone writes the clock after the target power check and GO 0.
                                        runCloneWithStatusModal(requestedDeviceName, selectedSnapshot, approvedRestore, syncClockToSystem = true)
                                    } else {
                                        AndroidSessionController.runCurrentTimeSystemSync(
                                            context = applicationContext,
                                            requestedDeviceName = requestedDeviceName,
                                            selectedSnapshot = selectedSnapshot,
                                        ) { result ->
                                            if (result.isSuccess) {
                                                runCloneWithStatusModal(requestedDeviceName, selectedSnapshot, approvedRestore)
                                            }
                                        }
                                    }
                                }
                            },
                            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                                bottomMargin = buttonSpacing
                            },
                        )
                        addView(
                            Button(this@MainActivity).apply {
                                text = getString(R.string.action_cancel)
                                setOnClickListener {
                                    dialog.dismiss()
                                }
                            },
                            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
                        )
                    },
                    LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
                )
            }
        val scrollView =
            ScrollView(this).apply {
                isFillViewport = false
                addView(container, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }

        dialog =
            AlertDialog.Builder(this)
                .setTitle("Device Time Warning")
                .setView(scrollView)
                .create()
        // Defer automatic sync until the operator chooses which clock to clone.
        cloneClockDialog = dialog
        dialog.setOnDismissListener { cloneClockDialog = null }
        dialog.showLogged("Device Time Warning")
    }

    private fun runCloneWithStatusModal(
        requestedDeviceName: String?,
        selectedSnapshot: DeviceSnapshot,
        approvedRestore: CloneSourceRestore?,
        syncClockToSystem: Boolean = false,
    ) {
        val padding = (20 * resources.displayMetrics.density).toInt()
        val spacing = (12 * resources.displayMetrics.density).toInt()
        var userDismissed = false
        val container =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padding, padding / 2, padding, 0)
                addView(
                    ProgressBar(this@MainActivity).apply {
                        isIndeterminate = true
                    },
                    LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                        marginEnd = spacing
                    },
                )
                addView(
                    TextView(this@MainActivity).apply {
                        text = getString(R.string.clone_in_progress)
                        textSize = 15f
                        setTextColor("#1F2937".toColorInt())
                    },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f),
                )
            }
        val dialog =
            AlertDialog.Builder(this)
                .setTitle("Clone In Progress")
                .setView(container)
                .setNegativeButton("Dismiss") { activeDialog, _ ->
                    userDismissed = true
                    activeDialog.dismiss()
                }
                .create()
        dialog.setOnCancelListener { userDismissed = true }
        dialog.setOnDismissListener { userDismissed = true }
        dialog.showLogged("Clone In Progress")

        AndroidSessionController.runCloneTimedEventSettings(
            selectedSnapshot = selectedSnapshot,
            context = applicationContext,
            requestedDeviceName = requestedDeviceName,
            syncClockToSystem = syncClockToSystem,
            approvedRestore = approvedRestore,
            confirmPower = { message -> confirmTargetPower(message, getString(R.string.clone_continue)) },
        ) { result ->
            if (!userDismissed && dialog.isShowing) {
                dialog.dismiss()
            }
            val failure = result.exceptionOrNull()
            if (isFinishing || isDestroyed) return@runCloneTimedEventSettings
            if (failure is ClonePowerDeclined) return@runCloneTimedEventSettings
            failure?.message?.let { message ->
                val title = if (message.startsWith("Clone cancelled")) "Clone Cancelled" else "Clone Failed"
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("OK", null)
                    .showLogged(title)
            }
        }
    }

    private fun sectionTitle(
        text: String,
        textColor: Int = Color.BLACK,
    ): TextView =
        TextView(this).apply {
            this.text = text
            setTypeface(Typeface.DEFAULT_BOLD)
            textSize = 18f
            setTextColor(textColor)
            val bottomPadding = (6 * resources.displayMetrics.density).toInt()
            setPadding(0, bottomPadding, 0, bottomPadding)
        }

    private fun sectionBody(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 15f
            val bottomPadding = (8 * resources.displayMetrics.density).toInt()
            setPadding(0, 0, 0, bottomPadding)
        }

    private fun statusView(
        text: String,
        textColor: Int,
        underlined: Boolean,
        onClick: (() -> Unit)? = null,
    ): TextView =
        TextView(this).apply {
            this.text = text
            contentDescription = text
            textSize = 17f
            setTextColor(textColor)
            if (underlined) {
                paintFlags = paintFlags or Paint.UNDERLINE_TEXT_FLAG
            }
            if (onClick != null) {
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
            }
            val bottomPadding = (8 * resources.displayMetrics.density).toInt()
            setPadding(0, 0, 0, bottomPadding)
        }

    private fun updateThermalHeaderWarning(currentTemperatureC: Double?) {
        when (TemperatureAlertSupport.alertLevel(currentTemperatureC)) {
            TemperatureAlertLevel.DANGER -> {
                thermalHeaderWarningText = "High Temperature Warning"
                thermalHeaderWarningDetail =
                    "Current temperature ${formatTemperatureForUnit(currentTemperatureC)}. Device data remains available."
            }
            TemperatureAlertLevel.NORMAL,
            TemperatureAlertLevel.WARNING,
            -> {
                if (currentTemperatureC != null) {
                    thermalHeaderWarningText = null
                    thermalHeaderWarningDetail = null
                }
            }
        }
    }

    private fun calloutView(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor("#6F4E00".toColorInt())
            setBackgroundColor(0xFFFFF4D6.toInt())
            val horizontalPadding = (12 * resources.displayMetrics.density).toInt()
            val verticalPadding = (10 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }

    private fun compactAlertRow(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 14f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor("#9E1C1C".toColorInt())
            layoutParams =
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    val bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    this.bottomMargin = bottomMargin
                }
        }

    private fun Int.toHex(): String = toString(16).uppercase().padStart(4, '0')

    private fun String?.orUnknown(): String = this?.takeIf { it.isNotBlank() } ?: "<unknown>"

    private inline fun <reified T> Intent.getParcelableExtraCompat(name: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(name, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(name)
        }
    }

    companion object {
        private const val ACTION_USB_PERMISSION = "com.SerialSlinger.openardf.USB_PERMISSION"
        private const val CUSTOM_LONG_PRESS_TIMEOUT_MS = 1_200L
        private const val PREFS_NAME = "serialslinger_android_ui"
        private const val PREF_DIAGNOSTICS_EXPANDED = "diagnostics_expanded"
        private const val PREF_RAW_SERIAL_VISIBLE = "raw_serial_visible"
        private const val PREF_SYSTEM_TIME_VISIBLE = "system_time_visible"
        private const val PREF_DEVICE_DATA_VISIBLE = "device_data_visible"
        private const val PREF_AUTOMATIC_FIRMWARE_UPDATES_ENABLED = "automatic_firmware_updates_enabled"
        private const val PREF_ADVANCED_MODE_ENABLED = "advanced_mode_enabled"
        private const val PREF_LAST_CONNECTED_PRODUCT = "last_connected_product"
        private const val PREF_SCHEDULE_TIME_INPUT_MODE = "schedule_time_input_mode"
        private const val PREF_DEFAULT_EVENT_LENGTH_MINUTES = "default_event_length_minutes"
        private const val PREF_TIMED_EVENT_DEFAULT_FREQUENCY_1_HZ = "timed_event_default_frequency_1_hz"
        private const val PREF_TIMED_EVENT_DEFAULT_FREQUENCY_2_HZ = "timed_event_default_frequency_2_hz"
        private const val PREF_TIMED_EVENT_DEFAULT_FREQUENCY_3_HZ = "timed_event_default_frequency_3_hz"
        private const val PREF_TIMED_EVENT_DEFAULT_FREQUENCY_B_HZ = "timed_event_default_frequency_b_hz"
        private const val PREF_FREQUENCY_DISPLAY_UNIT = "frequency_display_unit"
        private const val PREF_TEMPERATURE_DISPLAY_UNIT = "temperature_display_unit"
        private const val PREF_DEVICE_TIME_SET_MODE = "device_time_set_mode"
        private const val PREF_DEVICE_TIME_SET_MODE_MIGRATED = "device_time_set_mode_migrated"
        private const val CLONE_THEME_BLUE = -14_794_577
        private const val STATUS_POPUP_DURATION_MS = 3_000L
        private const val FOX_ROLE_PICKER_FEEDBACK_DELAY_MS = 180L
        private const val AUTO_DETECT_ATTACH_DELAY_MS = 180L
        private const val AUTO_DETECT_RETRY_DELAY_MS = 350L
        private const val AUTO_DETECT_MAX_RETRIES = 4
        private const val CONNECTED_DEVICE_IDENTITY_CHECK_INTERVAL_MS = 6_000L
        private const val AUTOMATIC_DEVICE_TIME_SYNC_RETRY_INTERVAL_MS = 30_000L
        private const val PRODUCT_ARDUCON = "Arducon"
        private const val PRODUCT_SIGNALSLINGER = "SignalSlinger"
    }
}
