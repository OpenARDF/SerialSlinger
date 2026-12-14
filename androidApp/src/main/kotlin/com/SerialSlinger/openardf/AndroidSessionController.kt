@file:Suppress("PackageName")
package com.SerialSlinger.openardf

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.openardf.serialslinger.model.DeviceSnapshot
import com.openardf.serialslinger.model.DeviceCapabilities
import com.openardf.serialslinger.model.DeviceSettings
import com.openardf.serialslinger.model.EditableDeviceSettings
import com.openardf.serialslinger.model.ChampionshipSettingsSupport
import com.openardf.serialslinger.model.DaysToRunSupport
import com.openardf.serialslinger.model.ExternalBatteryControlMode
import com.openardf.serialslinger.model.EventType
import com.openardf.serialslinger.model.EventProfileSupport
import com.openardf.serialslinger.model.FrequencyBankId
import com.openardf.serialslinger.model.FrequencySupport
import com.openardf.serialslinger.model.FoxRole
import com.openardf.serialslinger.model.FirmwareSettingsBackupStore
import com.openardf.serialslinger.model.FirmwareUpdateTimeSyncDecision
import com.openardf.serialslinger.model.FirmwareUpdateTimeSyncPolicy
import com.openardf.serialslinger.model.FIRMWARE_SETTINGS_REBOOT_RETRY_DELAY_MS
import com.openardf.serialslinger.model.FIRMWARE_SETTINGS_REBOOT_VERIFICATION_ATTEMPTS
import com.openardf.serialslinger.model.JvmTimeSupport
import com.openardf.serialslinger.model.ClockPhaseSample
import com.openardf.serialslinger.model.CloneTemplateEligibility
import com.openardf.serialslinger.model.SavedCloneSettings
import com.openardf.serialslinger.model.CloneClock
import com.openardf.serialslinger.model.CloneSettingsSupport
import com.openardf.serialslinger.model.TargetPowerConfirmation
import com.openardf.serialslinger.model.CloneClockReadback
import com.openardf.serialslinger.model.CloneSourceRestore
import com.openardf.serialslinger.model.CloneWorkflowPresentationSupport
import com.openardf.serialslinger.model.SchedulePresentation
import com.openardf.serialslinger.model.PastStartSchedule
import com.openardf.serialslinger.model.ScheduleSubmitSupport
import com.openardf.serialslinger.model.SettingKey
import com.openardf.serialslinger.model.SettingsField
import com.openardf.serialslinger.model.TemperatureCalibrationSupport
import com.openardf.serialslinger.model.ThermalShutdownSupport
import com.openardf.serialslinger.model.TimedEventDefaultFrequencies
import com.openardf.serialslinger.model.hasWallClockTimeSet
import com.openardf.serialslinger.model.isValidDtmfPassword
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
import com.openardf.serialslinger.session.IncompleteDeviceReloadException
import com.openardf.serialslinger.session.RunningEventReadSupport
import com.openardf.serialslinger.session.SerialTraceDirection
import com.openardf.serialslinger.session.SerialTraceEntry
import com.openardf.serialslinger.session.decisionFor
import com.openardf.serialslinger.session.deviceIdentityObservation
import com.openardf.serialslinger.session.reloadReason
import com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec
import com.openardf.serialslinger.protocol.ArduconAlreadyCurrentException
import com.openardf.serialslinger.protocol.ArduconFirmwareUpdate
import com.openardf.serialslinger.protocol.ArduconReleaseCache
import com.openardf.serialslinger.protocol.ArduconReleaseSelectionSource
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdate
import com.openardf.serialslinger.protocol.SignalSlingerAppInfo
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdateProgress
import com.openardf.serialslinger.protocol.SignalSlingerFirmwareUpdateTransport
import com.openardf.serialslinger.protocol.SignalSlingerAlreadyCurrentException
import com.openardf.serialslinger.protocol.SignalSlingerReleaseCache
import com.openardf.serialslinger.protocol.SignalSlingerReleaseInfo
import com.openardf.serialslinger.protocol.SignalSlingerReleaseSelectionSource
import com.openardf.serialslinger.transport.AndroidFirmwareUpdateTransport
import com.openardf.serialslinger.transport.AndroidDirectSerialTransport
import com.openardf.serialslinger.transport.AndroidUsbTransport
import com.openardf.serialslinger.transport.DeviceTransport
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.math.abs

data class AndroidSessionViewState(
    val state: DeviceSessionState,
    val traceEntries: List<SerialTraceEntry>,
)

data class AndroidUiState(
    val statusText: String,
    val statusIsError: Boolean,
    val latestProbeSummary: String,
    val sessionViewState: AndroidSessionViewState?,
    val latestLoadedTarget: AndroidConnectionTarget?,
    val latestLoadedTargetLabel: String?,
    val latestLoadedDeviceName: String?,
    val cloneTemplateSettings: DeviceSettings?,
    val cloneTemplateSourceDeviceUniqueId: String?,
    val cloneTemplateDaysRemaining: Int?,
    val draftStationId: String?,
    val draftEventType: String?,
    val draftFoxRole: String?,
    val draftIdSpeedWpm: String?,
    val draftPatternText: String?,
    val draftPatternSpeedWpm: String?,
    val draftCurrentFrequency: String?,
    val draftCurrentTime: String?,
    val draftStartTime: String?,
    val draftFinishTime: String?,
    val draftDaysToRun: String?,
    val latestSubmitSummary: String,
    val timeWorkflowNotice: String?,
    val scheduleDerivedDataPending: Boolean,
    val probeInFlight: Boolean,
    val replacementReloadInProgress: Boolean,
    val replacementReloadNeedsReview: Boolean,
    val signalSlingerReadInFlight: Boolean,
    val firmwareUpdateProgress: AndroidFirmwareUpdateProgress?,
    val currentTimeSyncInFlight: Boolean,
    val clockPhaseErrorMillis: Long?,
    val hasClockPhaseWarning: Boolean,
    val canClone: Boolean,
    val cloneTemplateTimedEventEditsLocked: Boolean,
    val temperatureLoggingEnabled: Boolean,
)

data class AndroidFirmwareUpdateProgress(
    val productLabel: String,
    val stage: String,
    val completedPages: Int,
    val totalPages: Int,
    val detail: String?,
)

private class SignalSlingerUpdateCancelledException(message: String, cause: Throwable? = null) : Exception(message, cause)

private data class LoadedSignalSlingerIdentity(
    val target: AndroidConnectionTarget,
    val observation: DeviceIdentityObservation,
)

private data class ScheduleImpactSummary(
    val summaryLines: List<String>,
    val statusText: String?,
    val noticeText: String?,
)

private data class ClockReadSample(
    val sentAt: LocalDateTime,
    val receivedAt: LocalDateTime,
    val responseLines: List<String>,
    val reportedTimeCompact: String?,
    val reportedTimeObserved: Boolean,
    val command: String,
) {
    val roundTripMillis: Long
        get() = Duration.between(sentAt, receivedAt).toMillis()

    val midpointAt: LocalDateTime
        get() = sentAt.plus(Duration.ofMillis(roundTripMillis / 2))
}

private data class SyncAttempt(
    val targetTime: LocalDateTime,
    val dispatchTime: LocalDateTime,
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

private data class RelativeScheduleSubmitResult(
    val state: DeviceSessionState,
    val commandsSent: List<String>,
    val responseLines: List<String>,
    val reloadResult: DeviceLoadResult,
    val traceEntries: List<SerialTraceEntry>,
)

private data class ChampionshipSettingsSubmitResult(
    val state: DeviceSessionState,
    val commandsSent: List<String>,
    val responseLines: List<String>,
    val reloadResult: DeviceLoadResult,
    val traceEntries: List<SerialTraceEntry>,
)

private data class RawCommandResult(
    val state: DeviceSessionState,
    val responseLines: List<String>,
    val traceEntries: List<SerialTraceEntry>,
)

data class CloneSubmitResult(
    val state: DeviceSessionState,
    val cloneProtocol: String,
    val firmwareCloneChecksum: Long? = null,
    val writeCommandCount: Int,
    val writeResponseLineCount: Int,
    val refreshCommandCount: Int,
    val refreshResponseLineCount: Int,
    val clockReadback: CloneClockReadback,
    val traceEntries: List<SerialTraceEntry>,
    val clockReferenceTime: LocalDateTime? = null,
    val possibleNewDeviceReasons: List<String> = emptyList(),
)

internal class ClonePowerDeclined : IllegalStateException("Clone cancelled before writing. Confirm target power to continue.")

data class EventPauseNotice(
    val id: Long,
    val message: String,
)

private data class ClonePreflight(
    val sessionState: DeviceSessionState?,
    val clock: CloneClock,
    val daysRemaining: Int?,
    val templateSettings: DeviceSettings?,
    val templateSourceDeviceUniqueId: String?,
    val templateProduct: String?,
    val target: AndroidConnectionTarget?,
    val busy: Boolean,
)

private data class ProbeStart(
    val started: Boolean,
    val target: AndroidConnectionTarget?,
    val previousSnapshot: DeviceSnapshot?,
    val previousPhaseErrorMillis: Long?,
)

private data class ClockDisplayAnchor(
    val currentTimeCompact: String?,
    val referenceTime: LocalDateTime?,
    val phaseErrorMillis: Long?,
)

private data class EventPauseRequest(
    val id: Long,
    val message: String,
    val latch: CountDownLatch,
    var stopRequested: Boolean = false,
)

private data class ResolvedTransport(
    val target: AndroidConnectionTarget,
    val transport: DeviceTransport,
)

@SuppressLint("NewApi")
object AndroidSessionController {
    const val CLOCK_PHASE_WARNING_THRESHOLD_MILLIS = 500L
    private const val logTag = "SerialSlingerDebug"
    private const val POSSIBLE_NEW_DEVICE_PHASE_SHIFT_THRESHOLD_MILLIS = 1_000L
    private const val syncLatencySampleCount = 3
    private const val syncMaxAttempts = 2
    private const val syncVerificationSampleMax = 8
    private const val startupReportDrainMaxWaitMs = 2_000L
    private const val startupReportDrainReadWindowMs = 220L
    private const val startupReportDrainQuietPauseMs = 80L
    private const val startupReportDrainQuietReadCount = 3
    private const val usbStartupWarmupMaxWaitMs = 25_000L
    private const val signalSlingerUsbStartupAttemptWaitMs = 2_000L
    private const val arduconUsbStartupAttemptWaitMs = 1_800L
    private const val arduconUsbStartupRetryPauseMs = 500L
    private const val arduconUsbStartupAttempts = 8
    private const val signalSlingerAppBaudRate = 9_600
    private const val arduconAppBaudRate = 57_600
    private const val arduconUsbOpenSettleMs = 500L
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = linkedSetOf<() -> Unit>()
    private var applicationContext: Context? = null
    private var sessionLog: AndroidSessionLog? = null

    private var statusText: String = "Waiting for USB devices."
    private var statusIsError: Boolean = false
    private var latestProbeSummary: String = "No SignalSlinger probe has been run yet."
    private var latestSessionViewState: AndroidSessionViewState? = null
    private var latestLoadedTarget: AndroidConnectionTarget? = null
    private var latestLoadedDeviceName: String? = null
    private var pendingBootloaderVersion: PendingBootloaderVersion? = null
    private var draftStationId: String? = null
    private var draftEventType: String? = null
    private var draftFoxRole: String? = null
    private var draftIdSpeedWpm: String? = null
    private var draftPatternText: String? = null
    private var draftPatternSpeedWpm: String? = null
    private var draftCurrentFrequency: String? = null
    private var draftCurrentTime: String? = null
    private var draftStartTime: String? = null
    private var draftFinishTime: String? = null
    private var draftDaysToRun: String? = null
    private var latestSubmitSummary: String = "No Android-side setting changes have been submitted yet."
    private var timeWorkflowNotice: String? = null
    private var scheduleDerivedDataPending: Boolean = false
    private var probeInFlight: Boolean = false
    private var signalSlingerReadInFlight: Boolean = false
    private var firmwareUpdateProgress: AndroidFirmwareUpdateProgress? = null
    private var currentTimeSyncInFlight: Boolean = false
    private var deviceTimeOffset: Duration? = null
    private var lastClockPhaseErrorMillis: Long? = null
    private var cachedManualWriteDelayMillis: Long? = null
    private val cloneTemplateMemory = AndroidCloneTemplateMemory()
    private var cloneTemplateSettings: DeviceSettings?
        get() = cloneTemplateMemory.settings
        set(value) { cloneTemplateMemory.settings = value }
    private var cloneTemplateSourceDeviceUniqueId: String?
        get() = cloneTemplateMemory.sourceDeviceUniqueId
        set(value) { cloneTemplateMemory.sourceDeviceUniqueId = value }
    private var cloneTemplateDaysRemaining: Int?
        get() = cloneTemplateMemory.daysRemaining
        set(value) { cloneTemplateMemory.daysRemaining = value }
    private var cloneTemplateTimedEventEditsLocked: Boolean
        get() = cloneTemplateMemory.timedEventEditsLocked
        set(value) { cloneTemplateMemory.timedEventEditsLocked = value }
    private var pendingTimelyReplyWarning: String? = null
    private var pendingEventPauseRequest: EventPauseRequest? = null
    private var nextEventPauseRequestId: Long = 1L
    private var temperatureLoggingEnabled: Boolean = false
    private var temperatureLoggingThread: Thread? = null
    private var connectedDeviceIdentityProbeInFlight: Boolean = false
    private var connectedDeviceIdentityReloadInProgress: Boolean = false
    private var replacementReloadNeedsReview: Boolean = false
    private var cloneInFlight: Boolean = false
    private val transportLock = Any()

    fun initialize(context: Context) {
        synchronized(this) {
            if (applicationContext == null) {
                applicationContext = context.applicationContext
            }
            if (sessionLog == null) {
                sessionLog =
                    AndroidSessionLog(
                        rootDirectory = context.applicationContext.filesDir.resolve("logs"),
                        appVersion = BuildConfig.VERSION_NAME,
                        platformLabel = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
                    )
            }
        }
    }

    fun addListener(listener: () -> Unit) {
        synchronized(this) {
            listeners += listener
        }
    }

    fun removeListener(listener: () -> Unit) {
        synchronized(this) {
            listeners -= listener
        }
    }

    fun snapshotUiState(): AndroidUiState {
        synchronized(this) {
            return AndroidUiState(
                statusText = statusText,
                statusIsError = statusIsError,
                latestProbeSummary = latestProbeSummary,
                sessionViewState = latestSessionViewState,
                latestLoadedTarget = latestLoadedTarget,
                latestLoadedTargetLabel = latestLoadedTarget?.label,
                latestLoadedDeviceName = latestLoadedDeviceName,
                cloneTemplateSettings = cloneTemplateSettings,
                cloneTemplateSourceDeviceUniqueId = cloneTemplateSourceDeviceUniqueId,
                cloneTemplateDaysRemaining = cloneTemplateDaysRemaining,
                draftStationId = draftStationId,
                draftEventType = draftEventType,
                draftFoxRole = draftFoxRole,
                draftIdSpeedWpm = draftIdSpeedWpm,
                draftPatternText = draftPatternText,
                draftPatternSpeedWpm = draftPatternSpeedWpm,
                draftCurrentFrequency = draftCurrentFrequency,
                draftCurrentTime = draftCurrentTime,
                draftStartTime = draftStartTime,
                draftFinishTime = draftFinishTime,
                draftDaysToRun = draftDaysToRun,
                latestSubmitSummary = latestSubmitSummary,
                timeWorkflowNotice = timeWorkflowNotice,
                scheduleDerivedDataPending = scheduleDerivedDataPending,
                probeInFlight = probeInFlight,
                replacementReloadInProgress = connectedDeviceIdentityReloadInProgress,
                replacementReloadNeedsReview = replacementReloadNeedsReview,
                signalSlingerReadInFlight = signalSlingerReadInFlight,
                firmwareUpdateProgress = firmwareUpdateProgress,
                currentTimeSyncInFlight = currentTimeSyncInFlight,
                clockPhaseErrorMillis = currentClockSkewMillisLocked(),
                hasClockPhaseWarning = hasClockPhaseWarningLocked(),
                canClone = canCloneLocked(),
                cloneTemplateTimedEventEditsLocked = cloneTemplateTimedEventEditsLocked,
                temperatureLoggingEnabled = temperatureLoggingEnabled,
            )
        }
    }

    fun recordStatus(text: String, isError: Boolean) {
        synchronized(this) {
            statusText = text
            statusIsError = isError
        }
        notifyListeners()
    }

    fun allowCloneTemplateTimedEventEdits() {
        synchronized(this) {
            cloneTemplateTimedEventEditsLocked = false
        }
        notifyListeners()
    }

    fun consumeTimelyReplyWarning(): String? {
        synchronized(this) {
            val warning = pendingTimelyReplyWarning
            pendingTimelyReplyWarning = null
            return warning
        }
    }

    fun pendingEventPauseNotice(): EventPauseNotice? {
        synchronized(this) {
            val request = pendingEventPauseRequest ?: return null
            return EventPauseNotice(
                id = request.id,
                message = request.message,
            )
        }
    }

    fun confirmEventPauseNotice(id: Long, stopRequested: Boolean = false) {
        val request =
            synchronized(this) {
                pendingEventPauseRequest
                    ?.takeIf { it.id == id }
                    ?.also {
                        it.stopRequested = stopRequested
                        pendingEventPauseRequest = null
                    }
            }
        request?.latch?.countDown()
        if (request != null) {
            notifyListeners()
        }
    }

    fun displayedDeviceTimeText(systemNow: LocalDateTime = LocalDateTime.now()): String {
        synchronized(this) {
            return JvmTimeSupport.formatCompactTimestampOrNotSet(displayedDeviceTimeCompactLocked(systemNow))
        }
    }

    fun isDisplayedDeviceTimeSynchronized(systemNow: LocalDateTime = LocalDateTime.now()): Boolean {
        synchronized(this) {
            return JvmTimeSupport.isTimeSynchronizedToSystem(displayedDeviceTimeCompactLocked(systemNow), systemNow)
        }
    }

    fun currentClockSkewMillis(systemNow: LocalDateTime = LocalDateTime.now()): Long? {
        synchronized(this) {
            return currentClockSkewMillisLocked(systemNow)
        }
    }

    fun displayedDeviceTimeCompact(systemNow: LocalDateTime = LocalDateTime.now()): String? {
        synchronized(this) {
            return displayedDeviceTimeCompactLocked(systemNow)
        }
    }

    fun displayedDaysToRunRemainingSummary(systemNow: LocalDateTime = LocalDateTime.now()): String {
        synchronized(this) {
            val snapshot = latestSessionViewState?.state?.snapshot ?: return ""
            return JvmTimeSupport.formatDaysToRunRemainingSummary(
                totalDaysToRun = snapshot.settings.daysToRun,
                daysToRunRemaining = snapshot.status.daysRemaining,
                currentTimeCompact = displayedDeviceTimeCompactLocked(systemNow),
                startTimeCompact = snapshot.settings.startTimeCompact,
                finishTimeCompact = snapshot.settings.finishTimeCompact,
            )
        }
    }

    fun isScheduleDerivedDataPending(): Boolean {
        synchronized(this) {
            return scheduleDerivedDataPending
        }
    }

    fun clearLoadedSession(reasonText: String) {
        synchronized(this) {
            latestSessionViewState = null
            latestLoadedTarget = null
            latestLoadedDeviceName = null
            replacementReloadNeedsReview = false
            pendingBootloaderVersion = null
            applySnapshotDrafts(null)
            deviceTimeOffset = null
            lastClockPhaseErrorMillis = null
            cachedManualWriteDelayMillis = null
            timeWorkflowNotice = null
            scheduleDerivedDataPending = false
            latestProbeSummary = "No SignalSlinger is currently attached."
            latestSubmitSummary = "No Android-side setting changes have been submitted yet."
            statusText = reasonText
            statusIsError = false
        }
        notifyListeners()
    }

    fun checkConnectedSignalSlingerIdentity(context: Context) {
        val expectedIdentity =
            synchronized(this) {
                if (
                    connectedDeviceIdentityProbeInFlight ||
                    connectedDeviceIdentityReloadInProgress ||
                    cloneInFlight ||
                    probeInFlight ||
                    signalSlingerReadInFlight ||
                    firmwareUpdateProgress != null
                ) {
                    null
                } else {
                    loadedSignalSlingerIdentityLocked()?.also {
                        connectedDeviceIdentityProbeInFlight = true
                    }
                }
            } ?: return

        thread(name = "serialslinger-android-device-identity-probe", isDaemon = true) {
            var observedIdentity: DeviceIdentityObservation? = null
            try {
                val resolvedTransport =
                    resolveTransport(
                        context = context,
                        requestedDeviceName = (expectedIdentity.target as? AndroidConnectionTarget.Usb)?.deviceName,
                        requestedTarget = expectedIdentity.target,
                        allowUsbAutoDetect = false,
                    ) ?: return@thread
                if (
                    !androidTargetsShareSignalSlingerSerialLink(
                        expected = expectedIdentity.target,
                        observed = resolvedTransport.target,
                        signalSlingerBaudRate = signalSlingerAppBaudRate,
                    )
                ) {
                    return@thread
                }
                synchronized(transportLock) {
                    try {
                        resolvedTransport.transport.connect()
                        val result = DeviceSessionController.probeDeviceIdentity(resolvedTransport.transport)
                        when (
                            result
                                .comparisonWith(expectedIdentity.observation)
                                .decisionFor(DeviceIdentityCheckPurpose.PASSIVE)
                        ) {
                            DeviceIdentityDecision.RELOAD_AND_CANCEL ->
                                observedIdentity = result.observation
                            DeviceIdentityDecision.CONTINUE,
                            DeviceIdentityDecision.CANCEL,
                            -> Unit
                        }
                    } finally {
                        resolvedTransport.transport.disconnect()
                    }
                }
            } catch (_: Throwable) {
                // Passive checks are best-effort. A write still performs a fail-closed
                // identity verification immediately before sending any commands.
            } finally {
                synchronized(this) {
                    connectedDeviceIdentityProbeInFlight = false
                }
            }
            observedIdentity?.let { observed ->
                scheduleConnectedSignalSlingerReload(context, expectedIdentity.target, expectedIdentity.observation, observed)
            }
        }
    }

    fun runCloneTimedEventSettings(
        selectedSnapshot: DeviceSnapshot?,
        context: Context,
        requestedDeviceName: String? = null,
        requestedTarget: AndroidConnectionTarget? = null,
        source: String = "ui",
        syncClockToSystem: Boolean = false,
        approvedRestore: CloneSourceRestore? = null,
        confirmPower: ((String) -> Boolean)? = null,
        onComplete: ((Result<CloneSubmitResult>) -> Unit)? = null,
    ) {
        val clonePreflight =
            synchronized(this) {
                ClonePreflight(
                    sessionState = latestSessionViewState?.state,
                    clock = CloneClock(if (syncClockToSystem) Duration.ZERO else deviceTimeOffset ?: Duration.ZERO),
                    daysRemaining = cloneTemplateDaysRemaining,
                    templateSettings = cloneTemplateSettings,
                    templateSourceDeviceUniqueId = cloneTemplateSourceDeviceUniqueId,
                    templateProduct = cloneTemplateMemory.sourceProduct,
                    target = resolveRequestedTargetLocked(
                        requestedTarget = requestedTarget,
                        requestedDeviceName = requestedDeviceName,
                    ),
                    busy = probeInFlight || connectedDeviceIdentityReloadInProgress || cloneInFlight || currentTimeSyncInFlight,
                )
            }
        val preflightError = clonePreflightError(context, clonePreflight, selectedSnapshot)
        if (preflightError != null) {
            synchronized(this) {
                latestSubmitSummary = "Clone failed.\n${preflightError.message}"
                statusText = "Clone unavailable."
                statusIsError = true
            }
            emitCommandLog("clone", source, success = false, summary = preflightError.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(preflightError)) } }
            return
        }
        val sessionState = requireNotNull(clonePreflight.sessionState)
        val expectedSnapshot = requireNotNull(selectedSnapshot)
        val cloneTarget = requireNotNull(clonePreflight.target)
        val templateSettings = requireNotNull(clonePreflight.templateSettings)
        val templateSourceDeviceUniqueId = clonePreflight.templateSourceDeviceUniqueId
        val clock = clonePreflight.clock

        synchronized(this) {
            latestSubmitSummary = "Submitting Clone to attached device..."
            statusText = "Submitting Clone to attached device..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
            cloneInFlight = true
        }
        notifyListeners()

        thread(name = "serialslinger-android-clone-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            var cloneFailureTraceEntries: List<SerialTraceEntry> = emptyList()
            val sourceIsArducon = sessionState.snapshot?.info?.productName.equals("Arducon", ignoreCase = true)
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = null,
                requestedTarget = cloneTarget,
                allowUsbAutoDetect = false,
                missingMessage = "Device is no longer connected.",
                operationSnapshot = null,
            ) { target, transport ->
                resolvedTarget = target
                val targetIsArduconTransport =
                    (target as? AndroidConnectionTarget.Usb)?.baudRate == arduconAppBaudRate
                clock.requireAvailableSchedule(templateSettings)
                val targetRefresh = DeviceSessionController.refreshFromDevice(
                    if (sourceIsArducon) sessionState else DeviceSessionWorkflow.connected(),
                    transport,
                    startEditing = true,
                    suspendArduconTransmissions = sourceIsArducon || targetIsArduconTransport,
                    resumeArduconTransmissions = false,
                    setDefaultEventIfMissing = false,
                )
                cloneFailureTraceEntries = targetRefresh.traceEntries
                val targetSnapshot = requireNotNull(targetRefresh.state.snapshot)
                val targetIsArducon = targetSnapshot.info.productName.equals("Arducon", ignoreCase = true)
                require(targetIsArducon || hasSignalSlingerReportLine(targetRefresh.linesReceived)) {
                    "The attached device did not respond. Check the Configuration Cable and try again."
                }
                CloneSourceRestore.requireCompatibleTarget(
                    clonePreflight.templateProduct, templateSourceDeviceUniqueId, templateSettings, targetSnapshot.info, approvedRestore,
                )
                clearFirmwareCloneBufferedFragments(transport)
                val possibleNewDeviceReasons =
                    possibleNewDeviceReasons(
                        previousSnapshot = sessionState.snapshot,
                        loadedSnapshot = targetSnapshot,
                        previousPhaseErrorMillis = null,
                        loadedPhaseErrorMillis = null,
                    )
                val editable = CloneSettingsSupport.buildEditableSettings(targetSnapshot.settings, templateSettings, targetSnapshot.capabilities)
                val validated = editable.toValidatedDeviceSettings()
                if (targetIsArducon && sourceIsArducon) {
                    val submitResult = DeviceSessionController.submitEdits(
                        targetRefresh.state,
                        editable,
                        transport,
                        manageArduconTransmissions = false,
                    )
                    cloneFailureTraceEntries = targetRefresh.traceEntries + submitResult.submitTraceEntries + submitResult.readbackTraceEntries
                    val refreshed = DeviceSessionController.refreshFromDevice(submitResult.state, transport, startEditing = true)
                    cloneFailureTraceEntries = cloneFailureTraceEntries + refreshed.traceEntries
                    require(hasSignalSlingerReportLine(refreshed.linesReceived)) {
                        "The attached device did not respond during clone verification. Check the Configuration Cable and try again."
                    }
                    val clockSample = postLoadClockSample(transport, refreshed)
                    val finalRefresh = clockSample?.first ?: refreshed
                    val clockAnchor = clockSample?.second
                    val syncResult =
                        if (clockAnchor?.phaseErrorMillis?.let { abs(it) > CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } == true) {
                            performAlignedTimeSync(
                                transport = transport,
                                state = finalRefresh.state,
                                snapshot = requireNotNull(finalRefresh.state.snapshot),
                            )
                        } else {
                            null
                        }
                    val lastSyncAttempt = syncResult?.attempts?.lastOrNull()
                    val finalState = lastSyncAttempt?.state ?: finalRefresh.state
                    val finalPhaseErrorMillis = if (lastSyncAttempt == null) clockAnchor?.phaseErrorMillis else lastSyncAttempt.phaseErrorMillis
                    val syncTraceEntries = syncResult?.let(::buildSyncTraceEntries).orEmpty()
                    val resume = DeviceSessionController.resumeArduconClockControlledEvent(finalState, transport)
                    return@runWithResolvedTransport CloneSubmitResult(
                        state = resume.state,
                        cloneProtocol = "Arducon serial commands",
                        writeCommandCount = submitResult.commandsSent.size,
                        writeResponseLineCount = submitResult.linesReceived.size + submitResult.readbackLinesReceived.size,
                        refreshCommandCount = refreshed.commandsSent.size + (clockSample?.first?.commandsSent?.size ?: 0) + resume.commandsSent.size,
                        refreshResponseLineCount = refreshed.linesReceived.size + (clockSample?.first?.linesReceived?.size ?: 0) + resume.linesReceived.size,
                        clockReadback = CloneClockReadback.from(
                            timeWasWritten = false,
                            lines = lastSyncAttempt?.let { attempt ->
                                attempt.submitResult.readbackLinesReceived + attempt.verificationSamples.flatMap { it.responseLines }
                            } ?: (refreshed.linesReceived + clockSample?.first?.linesReceived.orEmpty()),
                            phaseErrorMillis = finalPhaseErrorMillis,
                            fineAdjustmentAttempts = syncResult?.attempts?.size ?: 0,
                        ),
                        traceEntries =
                            buildList {
                                addAll(targetRefresh.traceEntries)
                                addAll(submitResult.submitTraceEntries)
                                addAll(submitResult.readbackTraceEntries)
                                addAll(refreshed.traceEntries)
                                clockSample?.first?.let { addAll(it.traceEntries) }
                                addAll(syncTraceEntries)
                                addAll(resume.traceEntries)
                            },
                        clockReferenceTime = clockAnchor?.referenceTime,
                        possibleNewDeviceReasons = possibleNewDeviceReasons,
                    )
                }
                val confirmed = DeviceSessionController.confirmCloneTarget(
                    transport, expectedSnapshot, targetSnapshot, target.label, templateSettings,
                    eventInProgress = clock.eventInProgress(templateSettings),
                    confirmPower = confirmPower,
                )
                if (!confirmed) throw ClonePowerDeclined()
                // Recheck after the modal in case the last scheduled day just ended.
                clock.requireAvailableSchedule(templateSettings)
                val firmwareCloneResult =
                    FirmwareCloneSession.cloneFromTemplate(
                        transport = transport,
                        templateSettings = validated,
                        includeDaysToRun = targetSnapshot.capabilities.supportsDaysToRun,
                        includeFrequencyProfiles = targetSnapshot.capabilities.supportsFrequencyProfiles,
                        currentTimeCompact = clock::nextWriteTime,
                        afterPreCloneStop = { FirmwareCloneSession.waitForPreCloneStop(transport) },
                        afterStartAttempt = FirmwareCloneSession::settle,
                        afterCommandAcknowledged = { FirmwareCloneSession.settle() },
                    )
                cloneFailureTraceEntries = targetRefresh.traceEntries + firmwareCloneResult.traceEntries
                if (firmwareCloneResult.succeeded) {
                    val refreshed = DeviceSessionController.refreshFromDevice(
                        DeviceSessionWorkflow.connected(), transport, startEditing = true, setDefaultEventIfMissing = false,
                    )
                    cloneFailureTraceEntries = cloneFailureTraceEntries + refreshed.traceEntries
                    require(hasSignalSlingerReportLine(refreshed.linesReceived)) {
                        "The attached device did not respond during clone verification. Check the Configuration Cable and try again."
                    }
                    val clockSample = postLoadClockSample(transport, refreshed)
                    val finalRefresh = clockSample?.first ?: refreshed
                    val clockAnchor = clockSample?.second
                    val verifiedReadback = requireNotNull(finalRefresh.state.snapshot)
                    // A swap after MAS ACK cannot verify the original target or authorize a clock write.
                    val adjustClock = clockAnchor?.phaseErrorMillis?.let { abs(it) > CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } == true
                    DeviceSessionController.verifyCloneTarget(transport, expectedSnapshot, verifiedReadback, target.label, beforeWrite = adjustClock)
                    val syncResult =
                        if (adjustClock) {
                            performAlignedTimeSync(
                                transport = transport,
                                state = finalRefresh.state,
                                snapshot = verifiedReadback,
                            )
                        } else {
                            null
                        }
                    // The last write determines the actual clock even if an earlier attempt measured better.
                    val lastSyncAttempt = syncResult?.attempts?.lastOrNull()
                    val finalState = lastSyncAttempt?.state ?: finalRefresh.state
                    val finalPhaseErrorMillis = if (lastSyncAttempt == null) clockAnchor?.phaseErrorMillis else lastSyncAttempt.phaseErrorMillis
                    val syncTraceEntries = syncResult?.let(::buildSyncTraceEntries).orEmpty()
                    CloneSubmitResult(
                        state = finalState,
                        cloneProtocol = "firmware MAS P",
                        firmwareCloneChecksum = firmwareCloneResult.plan?.checksum,
                        writeCommandCount = firmwareCloneResult.commandsSent.size,
                        writeResponseLineCount = firmwareCloneResult.linesReceived.size,
                        refreshCommandCount = refreshed.commandsSent.size + (clockSample?.first?.commandsSent?.size ?: 0),
                        refreshResponseLineCount = refreshed.linesReceived.size + (clockSample?.first?.linesReceived?.size ?: 0),
                        clockReadback = CloneClockReadback.from(
                            timeWasWritten = true,
                            lines = lastSyncAttempt?.let { attempt ->
                                attempt.submitResult.readbackLinesReceived + attempt.verificationSamples.flatMap { it.responseLines }
                            } ?: (refreshed.linesReceived + clockSample?.first?.linesReceived.orEmpty()),
                            phaseErrorMillis = finalPhaseErrorMillis,
                            fineAdjustmentAttempts = syncResult?.attempts?.size ?: 0,
                        ),
                        traceEntries =
                            buildList {
                                addAll(targetRefresh.traceEntries)
                                addAll(firmwareCloneResult.traceEntries)
                                addAll(refreshed.traceEntries)
                                clockSample?.first?.let { addAll(it.traceEntries) }
                                addAll(syncTraceEntries)
                            },
                        clockReferenceTime = clockAnchor?.referenceTime,
                        possibleNewDeviceReasons = possibleNewDeviceReasons,
                    )
                } else {
                    error(firmwareCloneResult.failureMessage ?: "Firmware clone failed.")
                }
            }

            val cancelled = result.exceptionOrNull() is ClonePowerDeclined
            synchronized(this) {
                cloneInFlight = false
                if (result.isSuccess) {
                    val cloneResult = result.getOrThrow()
                    cloneTemplateTimedEventEditsLocked = true
                    latestSessionViewState = AndroidSessionViewState(
                        state = cloneResult.state,
                        traceEntries = cloneResult.traceEntries,
                    )
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    val phaseError = cloneResult.clockReadback.phaseErrorMillis
                    applySnapshotDrafts(
                        cloneResult.state.snapshot,
                        refreshClockDisplayAnchor = phaseError == null,
                    )
                    if (phaseError != null || cloneResult.clockReferenceTime != null) {
                        applyClockDisplayAnchor(
                            currentTimeCompact = cloneResult.state.snapshot?.settings?.currentTimeCompact,
                            phaseErrorMillis = phaseError,
                            referenceTime = cloneResult.clockReferenceTime ?: LocalDateTime.now(),
                        )
                    }
                    timeWorkflowNotice = null
                    clearScheduleDerivedDataPendingLocked()
                    latestSubmitSummary = renderCloneSubmitSummary(cloneResult)
                    latestProbeSummary = "Latest load remains available above. Clone completed."
                    statusText = cloneResult.clockReadback.cloneStatus
                    statusIsError = !cloneResult.clockReadback.alignmentVerified
                } else if (cancelled) {
                    latestSubmitSummary = result.exceptionOrNull()?.message.orEmpty()
                    statusText = "Clone cancelled before writing."
                    statusIsError = false
                    clearScheduleDerivedDataPendingLocked()
                } else {
                    latestSubmitSummary = buildString {
                        appendLine("Clone failed.")
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = "Clone failed."
                    statusIsError = true
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = "clone",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = result.getOrNull()?.traceEntries ?: cloneFailureTraceEntries,
                warnOnMissingTimelyReplies = result.isFailure && !cancelled,
            )
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(result) } }
        }
    }

    fun useSavedCloneSettings(record: SavedCloneSettings) {
        synchronized(this) {
            // The connected unit may have changed while the operator read the dialog.
            val busy = probeInFlight || connectedDeviceIdentityReloadInProgress || cloneInFlight ||
                currentTimeSyncInFlight || firmwareUpdateProgress != null
            val unavailable = if (busy) {
                "Wait for the current operation to finish, then select Saved Clone again."
            } else {
                record.unavailableReason(latestSessionViewState?.state?.snapshot?.info?.productName)
            }
            if (unavailable == null) cloneTemplateMemory.useSaved(record)
            statusText = unavailable ?: "Using saved clone settings from ${record.sourceLabel}."
            statusIsError = unavailable != null
        }
        notifyListeners()
    }

    fun reloadCloneTemplateFromAttachedDevice(
        context: Context,
        requestedDeviceName: String? = null,
        requireExactDevice: Boolean = false,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        runProbe(
            context = context,
            requestedDeviceName = requestedDeviceName.takeUnless { requireExactDevice },
            requestedTargets =
                if (requireExactDevice && requestedDeviceName != null) {
                    listOf(AndroidConnectionTarget.Usb(requestedDeviceName))
                } else {
                    null
                },
            source = source,
        ) { result ->
            val effectiveResult =
                result.fold(
                    onSuccess = { loadResult ->
                        val snapshot = loadResult.state.snapshot
                        if (
                            snapshot != null &&
                            CloneTemplateEligibility.hasCompleteTimedEventSettings(
                                settings = snapshot.settings,
                                daysRemaining = snapshot.status.daysRemaining,
                                productName = snapshot.info.productName,
                            )
                        ) {
                            Result.success(loadResult)
                        } else {
                            Result.failure(
                                IllegalStateException(
                                    "Clone settings were not loaded because the attached device has incomplete timed-event settings.",
                                ),
                            )
                        }
                    },
                    onFailure = { Result.failure(it) },
                )
            synchronized(this) {
                if (effectiveResult.isSuccess) {
                    // A new explicit source supersedes the whole previous race, including
                    // optional fields that the newly attached product may not support.
                    cloneTemplateMemory.load(requireNotNull(effectiveResult.getOrThrow().state.snapshot))
                    val sourceLabel =
                        CloneWorkflowPresentationSupport.deviceLabel(
                            settings = cloneTemplateSettings,
                            deviceUniqueId = cloneTemplateSourceDeviceUniqueId,
                            fallback = "attached device",
                        )
                    latestSubmitSummary = "Clone settings loaded from $sourceLabel."
                    statusText = "Clone settings loaded from $sourceLabel."
                    statusIsError = false
                } else {
                    // A failed replacement must leave the previously loaded template usable.
                    val message =
                        effectiveResult.exceptionOrNull()?.message
                            ?: "Clone settings could not be loaded from the attached device."
                    latestSubmitSummary = message
                    statusText = message
                    statusIsError = true
                }
            }
            notifyListeners()
            onComplete?.invoke(effectiveResult)
        }
    }

    private fun displayedDeviceTimeCompactLocked(systemNow: LocalDateTime): String? {
        return when {
            deviceTimeOffset != null -> JvmTimeSupport.formatTruncatedCompactTimestamp(systemNow.plus(requireNotNull(deviceTimeOffset)))
            else -> latestSessionViewState?.state?.snapshot?.settings?.currentTimeCompact
        }
    }

    private fun scheduleSettingsLocked(settings: DeviceSettings): DeviceSettings {
        // The loaded timestamp may be minutes old by the time a picker is confirmed.
        val displayedDeviceTimeCompact = displayedDeviceTimeCompactLocked(LocalDateTime.now())
            ?: return settings
        return settings.copy(currentTimeCompact = displayedDeviceTimeCompact)
    }

    private fun markScheduleDerivedDataPendingLocked() {
        scheduleDerivedDataPending = true
    }

    private fun clearScheduleDerivedDataPendingLocked() {
        scheduleDerivedDataPending = false
    }

    private fun canCloneLocked(): Boolean {
        if (probeInFlight || connectedDeviceIdentityReloadInProgress || replacementReloadNeedsReview || cloneInFlight || currentTimeSyncInFlight) {
            return false
        }
        val snapshot = latestSessionViewState?.state?.snapshot ?: return false
        val template = cloneTemplateSettings ?: return false
        if (latestLoadedTarget == null) {
            return false
        }
        if (!snapshot.capabilities.supportsScheduling ||
            !cloneTemplateMemory.sourceProduct.equals(snapshot.info.productName, ignoreCase = true)
        ) {
            return false
        }
        return CloneTemplateEligibility.hasCompleteTimedEventSettings(
            settings = template,
            daysRemaining = cloneTemplateDaysRemaining,
            productName = snapshot.info.productName,
        )
    }

    private fun clonePreflightError(
        context: Context,
        preflight: ClonePreflight,
        selectedSnapshot: DeviceSnapshot?,
    ): IllegalStateException? {
        if (preflight.busy) {
            return IllegalStateException("Wait for the current operation to finish, then select Clone again.")
        }
        val snapshot = preflight.sessionState?.snapshot
            ?: return IllegalStateException("Load the source SignalSlinger before using Clone.")
        if (selectedSnapshot == null || snapshot.info.deviceIdentityObservation() != selectedSnapshot.info.deviceIdentityObservation()) {
            return IllegalStateException("The attached device changed. Review its settings, then select Clone again.")
        }
        val template = preflight.templateSettings
            ?: return IllegalStateException("Load the source SignalSlinger before using Clone.")
        if (!snapshot.capabilities.supportsScheduling) {
            return IllegalStateException("Clone requires a SignalSlinger snapshot with timed-event support.")
        }
        if (!preflight.templateProduct.equals(snapshot.info.productName, ignoreCase = true)) {
            return IllegalStateException("The clone settings and target are for different products.")
        }
        if (
            !CloneTemplateEligibility.hasCompleteTimedEventSettings(
                settings = template,
                daysRemaining = preflight.daysRemaining,
                productName = snapshot.info.productName,
            )
        ) {
            return IllegalStateException("Clone template is missing complete timed-event settings.")
        }
        if (snapshot.info.productName.equals("Arducon", ignoreCase = true) &&
            preflight.clock.eventInProgress(template, preflight.daysRemaining)
        ) {
            return IllegalStateException(
                "Clone cancelled because the source event would already be in progress. " +
                    "Change the Start Time to a future time before cloning.",
            )
        }
        val target = preflight.target
            ?: return IllegalStateException("Connect the target SignalSlinger before using Clone.")
        if (!target.isAvailable(context)) {
            return IllegalStateException("Connect the target SignalSlinger before using Clone.")
        }
        return null
    }

    private fun AndroidConnectionTarget.isAvailable(context: Context): Boolean {
        return when (this) {
            is AndroidConnectionTarget.DirectSerial -> true
            is AndroidConnectionTarget.Usb -> {
                val usbManager = context.applicationContext.getSystemService(UsbManager::class.java)
                resolveUsbDevice(usbManager, deviceName) != null
            }
        }
    }

    private fun hasClockPhaseWarningLocked(): Boolean {
        return currentClockSkewMillisLocked()?.let { abs(it) > CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } == true
    }

    private fun currentClockSkewMillisLocked(systemNow: LocalDateTime = LocalDateTime.now()): Long? {
        val offset = deviceTimeOffset
        if (offset != null) {
            return Duration.between(systemNow.plus(offset), systemNow).toMillis()
        }

        val displayedDeviceTime = displayedDeviceTimeCompactLocked(systemNow)
            ?.let(JvmTimeSupport::normalizeCurrentTimeCompactForDisplay)
            ?.let(JvmTimeSupport::parseCompactTimestamp)
            ?: return null
        return Duration.between(displayedDeviceTime, systemNow).toMillis()
    }

    private fun markSignalSlingerReadInFlight() {
        val shouldNotify =
            synchronized(this) {
                if (signalSlingerReadInFlight) {
                    false
                } else {
                    signalSlingerReadInFlight = true
                    statusText = "Reading data..."
                    statusIsError = false
                    true
                }
            }
        if (shouldNotify) {
            notifyListeners()
        }
    }

    private fun hasSignalSlingerReportLine(lines: List<String>): Boolean {
        return lines.any { line -> SignalSlingerProtocolCodec.parseReportLine(line) != null }
    }

    private fun pauseRunningEventAfterEvtIfNeeded(
        command: String,
        state: DeviceSessionState,
        transport: DeviceTransport,
        requireConfirmation: Boolean = true,
    ): DeviceLoadInterventionResult? {
        if (!command.equals("EVT", ignoreCase = true)) {
            return null
        }
        val eventSummary = activeEventSummary(state) ?: return null
        val message =
            "The attached SignalSlinger reports that an event is in progress:\n\n" +
                "$eventSummary\n\n" +
                "Keep running reads data without stopping the event; sleeping between transmissions may leave some data unavailable. " +
                "Stop event and read sends GO 0. The event will remain stopped until you restart it."
        val stopRequested = !requireConfirmation || waitForEventPauseDecision(message)
        val intervention = RunningEventReadSupport.stopIfRequested(
            state, transport, stopRequested,
        )
        logAppEvent(
            title = "event-state",
            lines = listOf(
                "SignalSlinger reported an event in progress: $eventSummary",
                if (!stopRequested) {
                    "Reading without stopping the event."
                } else if (requireConfirmation) {
                    "User chose Stop event and read; sent GO 0."
                } else {
                    "Automation sent GO 0 before continuing."
                },
            ),
        )
        return intervention
    }

    private fun drainResidualStartupReportAfterVer(
        command: String,
        state: DeviceSessionState,
        transport: DeviceTransport,
    ): DeviceLoadInterventionResult? {
        if (!command.equals("VER", ignoreCase = true)) {
            return null
        }
        val usbTransport = transport as? AndroidUsbTransport ?: return null
        val lines = mutableListOf<String>()
        val traceEntries = mutableListOf<SerialTraceEntry>()
        val deadline = System.currentTimeMillis() + startupReportDrainMaxWaitMs
        var quietReads = 0

        while (System.currentTimeMillis() < deadline && quietReads < startupReportDrainQuietReadCount) {
            val responseLines = usbTransport.readAvailableLinesBriefly(startupReportDrainReadWindowMs)
            if (responseLines.isEmpty()) {
                quietReads++
                if (quietReads < startupReportDrainQuietReadCount) {
                    Thread.sleep(startupReportDrainQuietPauseMs)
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

        logAppEvent(
            title = "startup-drain",
            lines = listOf("Drained ${lines.size} late startup report line(s) after VER before continuing load."),
        )
        return DeviceLoadInterventionResult(
            state = DeviceSessionWorkflow.ingestReportLines(state, lines),
            commandsSent = emptyList(),
            linesReceived = lines,
            traceEntries = traceEntries,
        )
    }

    private fun connectAndLoadAfterUsbStartupWarmup(
        transport: DeviceTransport,
        onReportReceived: (() -> Unit)?,
        setDefaultEventIfMissing: Boolean = true,
        afterCommand: ((
            command: String,
            state: DeviceSessionState,
            transport: DeviceTransport,
        ) -> DeviceLoadInterventionResult?)?,
    ): DeviceLoadResult {
        val usbTransport = transport as? AndroidUsbTransport
            ?: return DeviceSessionController.connectAndLoad(
                transport = transport,
                onReportReceived = onReportReceived,
                setDefaultEventIfMissing = setDefaultEventIfMissing,
                afterCommand = afterCommand,
            )

        val warmupResult = readUsbStartupReport(usbTransport)
        onReportReceived?.invoke()
        val fullLoad = DeviceSessionController.refreshFromDevice(
            state = warmupResult.state,
            transport = usbTransport,
            startEditing = true,
            onReportReceived = onReportReceived,
            setDefaultEventIfMissing = setDefaultEventIfMissing,
            afterCommand = afterCommand,
        )
        val loadedResult = mergeLoadResults(warmupResult, fullLoad)
        if (usbTransport.baudRate != arduconAppBaudRate) {
            return loadedResult
        }
        val resume = DeviceSessionController.resumeArduconClockControlledEvent(loadedResult.state, usbTransport)
        return mergeLoadResults(
            loadedResult,
            DeviceLoadResult(
                state = resume.state,
                commandsSent = resume.commandsSent,
                linesReceived = resume.linesReceived,
                traceEntries = resume.traceEntries,
            ),
        )
    }

    private fun readUsbStartupReport(usbTransport: AndroidUsbTransport): DeviceLoadResult {
        usbTransport.connect()
        val warmupCommands = mutableListOf<String>()
        val warmupLines = mutableListOf<String>()
        val warmupTraceEntries = mutableListOf<SerialTraceEntry>()
        if (usbTransport.baudRate == arduconAppBaudRate) {
            Thread.sleep(arduconUsbOpenSettleMs)
            usbTransport.readAvailableLinesBriefly(300)
            usbTransport.clearBufferedInputFragments()
            runUsbStartupCommand(
                transport = usbTransport,
                command = "SYN 0",
                responseWaitMs = arduconUsbStartupAttemptWaitMs,
                commands = warmupCommands,
                lines = warmupLines,
                traceEntries = warmupTraceEntries,
            )
            usbTransport.clearBufferedInputFragments()
            for (attempt in 0 until arduconUsbStartupAttempts) {
                runUsbStartupCommand(
                    transport = usbTransport,
                    command = "INF",
                    responseWaitMs = arduconUsbStartupAttemptWaitMs,
                    commands = warmupCommands,
                    lines = warmupLines,
                    traceEntries = warmupTraceEntries,
                )
                if (hasSignalSlingerReportLine(warmupLines)) {
                    break
                }
                usbTransport.clearBufferedInputFragments()
                if (attempt < arduconUsbStartupAttempts - 1) {
                    Thread.sleep(arduconUsbStartupRetryPauseMs)
                }
            }
        } else {
            for (command in listOf("VER", "INF")) {
                val sentAtMs = System.currentTimeMillis()
                usbTransport.sendCommands(listOf(command))
                warmupCommands += command
                warmupTraceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
                val responseLines = waitForUsbStartupReport(usbTransport, signalSlingerUsbStartupAttemptWaitMs)
                val receivedAtMs = System.currentTimeMillis()
                warmupLines += responseLines
                warmupTraceEntries += responseLines.map { line ->
                    SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                }
                if (hasSignalSlingerReportLine(warmupLines)) {
                    break
                }
            }
        }
        if (!hasSignalSlingerReportLine(warmupLines)) {
            throw IncompleteDeviceReloadException("No supported device response was received.", warmupTraceEntries)
        }
        val warmupState =
            DeviceSessionWorkflow.ingestReportLines(
                DeviceSessionWorkflow.connected(DeviceSettings.empty()),
                warmupLines,
            )
        logAppEvent(
            title = "startup-warmup",
            lines = listOf("Received ${warmupLines.size} startup line(s) after warmup command(s) ${warmupCommands.joinToString(", ")} before full load."),
        )

        return DeviceLoadResult(
            state = warmupState,
            commandsSent = warmupCommands,
            linesReceived = warmupLines,
            traceEntries = warmupTraceEntries,
        )
    }

    private fun runUsbStartupCommand(
        transport: AndroidUsbTransport,
        command: String,
        responseWaitMs: Long,
        commands: MutableList<String>,
        lines: MutableList<String>,
        traceEntries: MutableList<SerialTraceEntry>,
    ) {
        val sentAtMs = System.currentTimeMillis()
        transport.sendCommands(listOf(command))
        commands += command
        traceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
        val responseLines = waitForUsbStartupReport(transport, responseWaitMs)
        val receivedAtMs = System.currentTimeMillis()
        lines += responseLines
        traceEntries += responseLines.map { line ->
            SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
        }
    }

    private fun waitForUsbStartupReport(
        transport: AndroidUsbTransport,
        maxWaitMs: Long = usbStartupWarmupMaxWaitMs,
    ): List<String> {
        val lines = mutableListOf<String>()
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            val responseLines = transport.readAvailableLines()
            if (responseLines.isNotEmpty()) {
                lines += responseLines
                if (hasSignalSlingerReportLine(lines)) {
                    return lines
                }
            }
        }
        return lines
    }

    private fun activeEventSummary(state: DeviceSessionState): String? {
        val status = state.snapshot?.status ?: return null
        if (status.eventEnabled != true) {
            return null
        }
        val statusText = listOfNotNull(
            status.eventStateSummary?.trim()?.takeIf { it.isNotEmpty() },
            status.eventStartsInSummary?.trim()?.takeIf { it.isNotEmpty() },
        )
        val joinedStatus = statusText.joinToString(" ")
        val lowerStatus = joinedStatus.lowercase()
        val activeEventMarkers =
            listOf(
                "in progress",
                "time remaining",
                "on the air",
                "running forever",
                "user launched",
            )
        if (activeEventMarkers.none { marker -> lowerStatus.contains(marker) }) {
            return null
        }
        return status.eventStateSummary?.trim()?.takeIf { it.isNotEmpty() }
            ?: status.eventStartsInSummary?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun waitForEventPauseDecision(message: String): Boolean {
        val request =
            synchronized(this) {
                val request = EventPauseRequest(
                    id = nextEventPauseRequestId++,
                    message = message,
                    latch = CountDownLatch(1),
                )
                pendingEventPauseRequest = request
                statusText = "SignalSlinger event in progress."
                statusIsError = false
                request
            }
        notifyListeners()
        request.latch.await()
        return request.stopRequested
    }

    fun clearLoadedSessionIfMatches(
        deviceName: String?,
        reasonText: String,
    ) {
        if (deviceName == null) {
            return
        }
        val shouldClear =
            synchronized(this) {
                latestLoadedDeviceName == deviceName
            }
        if (shouldClear) {
            clearLoadedSession(reasonText)
        }
    }

    fun runProbe(
        context: Context,
        requestedDeviceName: String? = null,
        requestedTarget: AndroidConnectionTarget? = null,
        requestedTargets: List<AndroidConnectionTarget>? = null,
        source: String = "ui",
        replacementIdentity: DeviceIdentityObservation? = null,
        failureStatusText: String = "No SignalSlinger found.",
        failureStatusIsError: Boolean = true,
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        val probeStart =
            synchronized(this) {
                val desiredTarget =
                    if (requestedTargets.isNullOrEmpty()) {
                        resolveRequestedTargetLocked(requestedTarget = requestedTarget, requestedDeviceName = requestedDeviceName)
                    } else {
                        requestedTargets.first()
                    }
                if (probeInFlight) {
                    ProbeStart(
                        started = false,
                        target = desiredTarget,
                        previousSnapshot = latestSessionViewState?.state?.snapshot,
                        previousPhaseErrorMillis = lastClockPhaseErrorMillis,
                    )
                } else {
                    probeInFlight = true
                    signalSlingerReadInFlight = false
                    ProbeStart(
                        started = true,
                        target = desiredTarget,
                        previousSnapshot = latestSessionViewState?.state?.snapshot,
                        previousPhaseErrorMillis = lastClockPhaseErrorMillis,
                    )
                }
            }
        val startedProbe = probeStart.started
        val target = probeStart.target
        if (!startedProbe) {
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(Result.failure(IllegalStateException("Probe already in progress.")))
                }
            }
            return
        }
        recordStatus("Loading device...", isError = false)
        synchronized(this) {
            latestProbeSummary = "Probe in progress..."
        }
        notifyListeners()

        thread(name = "serialslinger-android-probe") {
            val reloadForReview = replacementIdentity != null
            var runningEventChoiceMade = false
            var resolvedTarget: AndroidConnectionTarget? = null
            fun attemptProbe(
                requestedDeviceNameForAttempt: String?,
                requestedTargetForAttempt: AndroidConnectionTarget?,
                allowUsbAutoDetect: Boolean,
                missingMessage: String,
            ): Result<Pair<DeviceLoadResult, ClockDisplayAnchor?>> =
                runWithResolvedTransport(
                    context = context,
                    requestedDeviceName = requestedDeviceNameForAttempt,
                    requestedTarget = requestedTargetForAttempt,
                    allowUsbAutoDetect = allowUsbAutoDetect,
                    missingMessage = missingMessage,
                    operationSnapshot = null,
                ) { activeTarget, transport ->
                    resolvedTarget = activeTarget
                    val initialLoad = if (replacementIdentity != null) {
                        DeviceSessionController.reloadReplacementSettings(
                            transport = transport,
                            observed = replacementIdentity,
                            beforeRead = {
                                (transport as? AndroidUsbTransport)?.let { usb ->
                                    check(usb.baudRate == signalSlingerAppBaudRate) { "The SignalSlinger serial link changed." }
                                    readUsbStartupReport(usb)
                                }
                            },
                            onReportReceived = ::markSignalSlingerReadInFlight,
                            afterCommand = ::drainResidualStartupReportAfterVer,
                            onIncompleteRead = { attempt, failure ->
                                emitCommandLog(
                                    command = "device-change-reload-attempt",
                                    source = source,
                                    success = false,
                                    summary = "Read attempt $attempt of 2: ${failure.message}",
                                    traceEntries = failure.traceEntries,
                                    warnOnMissingTimelyReplies = false,
                                )
                            },
                        )
                    } else connectAndLoadAfterUsbStartupWarmup(
                        transport = transport,
                        onReportReceived = ::markSignalSlingerReadInFlight,
                        afterCommand = { command, state, activeTransport ->
                            drainResidualStartupReportAfterVer(
                                command = command,
                                state = state,
                                transport = activeTransport,
                            ) ?: if (!runningEventChoiceMade && command.equals("EVT", ignoreCase = true) && activeEventSummary(state) != null) {
                                runningEventChoiceMade = true
                                pauseRunningEventAfterEvtIfNeeded(
                                    command = command,
                                    state = state,
                                    transport = activeTransport,
                                    requireConfirmation = source != "adb",
                                )
                            } else null
                        },
                    )
                    if (!hasSignalSlingerReportLine(initialLoad.linesReceived)) {
                        throw IncompleteDeviceReloadException("No SignalSlinger response was received.", initialLoad.traceEntries)
                    }
                    val postLoadClockSample = postLoadClockSample(transport, initialLoad)
                    mergeLoadResults(initialLoad, postLoadClockSample?.first) to postLoadClockSample?.second
                }.onFailure { failure ->
                    if (!reloadForReview && failure is IncompleteDeviceReloadException) {
                        emitCommandLog(
                            command = "startup-read-attempt",
                            source = source,
                            success = false,
                            summary = failure.message.orEmpty(),
                            traceEntries = failure.traceEntries,
                            warnOnMissingTimelyReplies = false,
                        )
                    }
                }

            val result =
                if (requestedTargets.isNullOrEmpty()) {
                    val candidateTargets =
                        when (target) {
                            is AndroidConnectionTarget.Usb -> usbProbeCandidateTargets(target)
                            else -> listOf(target)
                        }
                    val attemptSummaries = mutableListOf<String>()
                    var successfulResult: Result<Pair<DeviceLoadResult, ClockDisplayAnchor?>>? = null
                    for (candidateTarget in candidateTargets) {
                        val candidateResult =
                            attemptProbe(
                                requestedDeviceNameForAttempt = (candidateTarget as? AndroidConnectionTarget.Usb)?.deviceName,
                                requestedTargetForAttempt = candidateTarget,
                                allowUsbAutoDetect = true,
                                missingMessage = "No permitted supported USB serial device is connected.",
                            )
                        if (candidateResult.isSuccess) {
                            successfulResult = candidateResult
                            break
                        }
                        attemptSummaries += buildString {
                            append(candidateTarget?.label ?: "USB auto-detect")
                            append(": ")
                            append(candidateResult.exceptionOrNull()?.message ?: "Unknown error")
                        }
                    }
                    successfulResult ?: Result.failure(IllegalStateException(attemptSummaries.joinToString("\n")))
                } else {
                    val attemptSummaries = mutableListOf<String>()
                    var successfulResult: Result<Pair<DeviceLoadResult, ClockDisplayAnchor?>>? = null
                    for (candidateTarget in requestedTargets) {
                        val candidateResult =
                            attemptProbe(
                                requestedDeviceNameForAttempt = (candidateTarget as? AndroidConnectionTarget.Usb)?.deviceName,
                                requestedTargetForAttempt = candidateTarget,
                                allowUsbAutoDetect = false,
                                missingMessage = "${candidateTarget.label} is not available.",
                            )
                        if (candidateResult.isSuccess) {
                            val (loadResult, _) = candidateResult.getOrThrow()
                            if (loadResult.linesReceived.isNotEmpty()) {
                                successfulResult = candidateResult
                                break
                            }
                            attemptSummaries += "${candidateTarget.label}: no response lines were received."
                        } else {
                            attemptSummaries += buildString {
                                append(candidateTarget.label)
                                append(": ")
                                append(candidateResult.exceptionOrNull()?.message ?: "Unknown error")
                            }
                        }
                    }
                    successfulResult
                        ?: Result.failure(
                            IllegalStateException(
                                buildString {
                                    val failureLead =
                                        if (requestedTargets.all { it is AndroidConnectionTarget.DirectSerial }) {
                                            "No emulator serial path responded successfully."
                                        } else {
                                            "No requested serial target responded successfully."
                                        }
                                    appendLine(failureLead)
                                    append(attemptSummaries.joinToString("\n"))
                                }.trim(),
                            ),
                        )
                }

            synchronized(this) {
                if (result.isSuccess) {
                    val (loadResult, clockAnchor) = result.getOrThrow()
                    val loadedSnapshot = loadResult.state.snapshot
                    val possibleNewDeviceReasons =
                        possibleNewDeviceReasons(
                            previousSnapshot = probeStart.previousSnapshot,
                            loadedSnapshot = loadedSnapshot,
                            previousPhaseErrorMillis = probeStart.previousPhaseErrorMillis,
                            loadedPhaseErrorMillis = clockAnchor?.phaseErrorMillis,
                        )
                    if (possibleNewDeviceReasons.isNotEmpty()) {
                        deviceTimeOffset = null
                        lastClockPhaseErrorMillis = null
                        cachedManualWriteDelayMillis = null
                    }
                    val displayedLoadResult = applyPendingBootloaderVersion(loadResult)
                    latestSessionViewState = AndroidSessionViewState(
                        state = displayedLoadResult.state,
                        traceEntries = displayedLoadResult.traceEntries,
                    )
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    replacementReloadNeedsReview = false
                    // Reading a clone target must not silently disarm the explicitly loaded source template.
                    cloneTemplateMemory.seedIfEmpty(displayedLoadResult.state.snapshot)
                    applySnapshotDrafts(displayedLoadResult.state.snapshot, refreshClockDisplayAnchor = false)
                    clockAnchor?.let { anchor ->
                        applyClockDisplayAnchor(
                            currentTimeCompact = anchor.currentTimeCompact,
                            phaseErrorMillis = anchor.phaseErrorMillis,
                            referenceTime = anchor.referenceTime ?: LocalDateTime.now(),
                        )
                    }
                    timeWorkflowNotice = null
                    latestProbeSummary =
                        buildString {
                            append(renderProbeSummary(loadResult))
                            possibleNewDeviceReasons.forEach { reason ->
                                appendLine()
                                append("Possible new device detected due to $reason.")
                            }
                        }
                    val productName = displayedLoadResult.state.snapshot?.info?.productName?.ifBlank { null } ?: "Device"
                    statusText = "$productName Data Read Successfully"
                    statusIsError = false
                } else {
                    if (reloadForReview) {
                        // The adapter still exists, but the settings belong to the removed unit.
                        latestSessionViewState = null
                        latestLoadedTarget = null
                        latestLoadedDeviceName = null
                        replacementReloadNeedsReview = true
                        applySnapshotDrafts(null)
                        cachedManualWriteDelayMillis = null
                    }
                    latestProbeSummary = buildString {
                        appendLine(failureStatusText)
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = failureStatusText
                    statusIsError = failureStatusIsError
                }
                probeInFlight = false
                signalSlingerReadInFlight = false
            }

            emitCommandLog(
                command = "load",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestProbeSummary },
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(
                        result.fold(
                            onSuccess = { (loadResult, _) -> Result.success(loadResult) },
                            onFailure = { error -> Result.failure(error) },
                        ),
                    )
                }
            }
        }
    }

    private fun usbProbeCandidateTargets(target: AndroidConnectionTarget.Usb): List<AndroidConnectionTarget.Usb> {
        val alternateBaudRate =
            when (target.baudRate) {
                signalSlingerAppBaudRate -> arduconAppBaudRate
                arduconAppBaudRate -> signalSlingerAppBaudRate
                else -> signalSlingerAppBaudRate
            }
        return listOf(
            target,
            target.copy(baudRate = alternateBaudRate),
        ).distinct()
    }

    fun runStationIdSubmit(
        context: Context,
        stationId: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val editableSettings = sessionState?.editableSettings

        if (sessionState == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Station ID update failed."
                statusIsError = true
            }
            emitCommandLog("set-station-id", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftStationId = stationId
            latestSubmitSummary = "Submitting Station ID update..."
            statusText = "Submitting Station ID update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    stationId = editableSettings.stationId.copy(editedValue = stationId.trim()),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = sessionState.snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Station ID",
                    updateCloneTemplate = true,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-station-id",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runIdSpeedSubmit(
        context: Context,
        idSpeedWpmText: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedSpeed = idSpeedWpmText.trim().toIntOrNull()
        if (parsedSpeed == null || parsedSpeed !in 5..20) {
            val error = IllegalArgumentException("ID Speed must be an integer from 5 to 20 WPM.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "ID Speed update failed."
                statusIsError = true
            }
            emitCommandLog("set-id-speed", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "ID Speed update failed."
                statusIsError = true
            }
            emitCommandLog("set-id-speed", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftIdSpeedWpm = parsedSpeed.toString()
            latestSubmitSummary = "Submitting ID Speed update..."
            statusText = "Submitting ID Speed update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-id-speed-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    idCodeSpeedWpm = editableSettings.idCodeSpeedWpm.copy(editedValue = parsedSpeed),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = sessionState.snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "ID Speed",
                    updateCloneTemplate = true,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-id-speed",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runLowBatteryThresholdSubmit(
        context: Context,
        thresholdText: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedThreshold =
            thresholdText
                .removeSuffix("V")
                .trim()
                .toDoubleOrNull()
        if (parsedThreshold == null || parsedThreshold < 3.5 || parsedThreshold > 4.1) {
            val error = IllegalArgumentException("Low Battery Threshold must be between 3.5 V and 4.1 V.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Low Bat. Thresh. update failed."
                statusIsError = true
            }
            emitCommandLog("set-low-battery-threshold", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Low Bat. Thresh. update failed."
                statusIsError = true
            }
            emitCommandLog("set-low-battery-threshold", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsExternalBatteryControl) {
            val error = IllegalStateException("Low battery threshold is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Low Bat. Thresh. update failed."
                statusIsError = true
            }
            emitCommandLog("set-low-battery-threshold", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting Low Bat. Thresh. update..."
            statusText = "Submitting Low Bat. Thresh. update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-low-battery-threshold-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result =
                if (snapshot.settings.lowBatteryThresholdVolts == parsedThreshold) {
                    Result.success(noOpSubmitResult(sessionState))
                } else {
                    runWithResolvedTransport(
                        context = context,
                        requestedDeviceName = requestedDeviceName,
                        requestedTarget = null,
                        allowUsbAutoDetect = false,
                        missingMessage = "SignalSlinger is no longer connected.",
                        operationSnapshot = sessionState.snapshot,
                    ) { target, transport ->
                        resolvedTarget = target
                        val editedSettings = editableSettings.copy(
                            lowBatteryThresholdVolts = editableSettings.lowBatteryThresholdVolts.copy(editedValue = parsedThreshold),
                        )
                        DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
                    }
                }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Low Bat. Thresh.",
                    updateCloneTemplate = false,
                    refreshAllDrafts = true,
                )
            }

            emitCommandLog(
                command = "set-low-battery-threshold",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runExternalBatteryControlSubmit(
        context: Context,
        mode: ExternalBatteryControlMode,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Ext. Bat. Ctrl update failed."
                statusIsError = true
            }
            emitCommandLog("set-external-battery-control", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsExternalBatteryControl) {
            val error = IllegalStateException("External battery control is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Ext. Bat. Ctrl update failed."
                statusIsError = true
            }
            emitCommandLog("set-external-battery-control", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting Ext. Bat. Ctrl update..."
            statusText = "Submitting Ext. Bat. Ctrl update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-external-battery-control-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result =
                if (snapshot.settings.externalBatteryControlMode == mode) {
                    Result.success(noOpSubmitResult(sessionState))
                } else {
                    runWithResolvedTransport(
                        context = context,
                        requestedDeviceName = requestedDeviceName,
                        requestedTarget = null,
                        allowUsbAutoDetect = false,
                        missingMessage = "SignalSlinger is no longer connected.",
                        operationSnapshot = sessionState.snapshot,
                    ) { target, transport ->
                        resolvedTarget = target
                        val editedSettings = editableSettings.copy(
                            externalBatteryControlMode = editableSettings.externalBatteryControlMode.copy(editedValue = mode),
                        )
                        DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
                    }
                }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Ext. Bat. Ctrl",
                    updateCloneTemplate = false,
                    refreshAllDrafts = true,
                )
            }

            emitCommandLog(
                command = "set-external-battery-control",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runDtmfPasswordSubmit(
        context: Context,
        password: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val normalizedPassword = password.trim()
        if (!isValidDtmfPassword(normalizedPassword)) {
            val error = IllegalArgumentException("DTMF Password must be 4 to 8 numeric characters.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "DTMF Password update failed."
                statusIsError = true
            }
            emitCommandLog("set-dtmf-password", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        runArduconEditableSettingSubmit(
            context = context,
            requestedDeviceName = requestedDeviceName,
            source = source,
            commandName = "set-dtmf-password",
            settingLabel = "DTMF Password",
            capabilitySupported = { supportsDtmfPasswordEditing },
            alreadyMatches = { settings -> settings.dtmfPassword == normalizedPassword },
            editSettings = { settings ->
                settings.copy(dtmfPassword = settings.dtmfPassword.copy(editedValue = normalizedPassword))
            },
            updateCloneTemplate = false,
            onComplete = onComplete,
        )
    }

    fun runAmToneSubmit(
        context: Context,
        amToneFrequency: Int,
        updateCloneTemplate: Boolean = false,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        if (amToneFrequency !in 0..6) {
            val error = IllegalArgumentException("AM Tone must be OFF or a value from 1 to 6.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "AM Tone update failed."
                statusIsError = true
            }
            emitCommandLog("set-am-tone", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        runArduconEditableSettingSubmit(
            context = context,
            requestedDeviceName = requestedDeviceName,
            source = source,
            commandName = "set-am-tone",
            settingLabel = "AM Tone",
            capabilitySupported = { supportsAmToneEditing },
            alreadyMatches = { settings -> settings.amToneFrequency == amToneFrequency },
            editSettings = { settings ->
                settings.copy(amToneFrequency = settings.amToneFrequency.copy(editedValue = amToneFrequency))
            },
            updateCloneTemplate = updateCloneTemplate,
            onComplete = onComplete,
        )
    }

    fun runPttResetSubmit(
        context: Context,
        pttResetSetting: Int,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        if (pttResetSetting !in 0..1) {
            val error = IllegalArgumentException("PTT Reset must be PTT Resets OFF or PTT Resets ON.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "PTT Reset update failed."
                statusIsError = true
            }
            emitCommandLog("set-ptt-reset", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        runArduconEditableSettingSubmit(
            context = context,
            requestedDeviceName = requestedDeviceName,
            source = source,
            commandName = "set-ptt-reset",
            settingLabel = "PTT Reset",
            capabilitySupported = { supportsPttResetEditing },
            alreadyMatches = { settings -> settings.pttResetSetting == pttResetSetting },
            editSettings = { settings ->
                settings.copy(pttResetSetting = settings.pttResetSetting.copy(editedValue = pttResetSetting))
            },
            updateCloneTemplate = false,
            onComplete = onComplete,
        )
    }

    fun runTemperatureCalibrationSubmit(
        context: Context,
        calibration: Int,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        try {
            TemperatureCalibrationSupport.validate(calibration)
        } catch (error: IllegalArgumentException) {
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Temperature Calibration update failed."
                statusIsError = true
            }
            emitCommandLog("set-temperature-calibration", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        runArduconEditableSettingSubmit(
            context = context,
            requestedDeviceName = requestedDeviceName,
            source = source,
            commandName = "set-temperature-calibration",
            settingLabel = "Temperature Calibration",
            capabilitySupported = { supportsTemperatureCalibrationEditing },
            alreadyMatches = { settings -> settings.temperatureCalibration == calibration },
            editSettings = { settings ->
                settings.copy(
                    temperatureCalibration = settings.temperatureCalibration.copy(
                        editedValue = calibration,
                    ),
                )
            },
            updateCloneTemplate = false,
            onComplete = onComplete,
        )
    }

    fun runThermalShutdownThresholdSubmit(
        context: Context,
        thresholdCelsius: Int,
        enableAfterWrite: Boolean = false,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<Unit>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        if (sessionState == null || snapshot == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before setting Thermal Shutdown Threshold.")
            emitCommandLog("set-thermal-threshold", source, success = false, summary = error.message.orEmpty())
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }
        if (!snapshot.capabilities.supportsExtendedTemperatureReadback) {
            val error = IllegalStateException("Thermal Shutdown Threshold is not supported by the loaded snapshot.")
            emitCommandLog("set-thermal-threshold", source, success = false, summary = error.message.orEmpty())
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }
        val validatedThreshold = try {
            ThermalShutdownSupport.validateCelsius(thresholdCelsius, productName = snapshot.info.productName)
        } catch (error: IllegalArgumentException) {
            emitCommandLog("set-thermal-threshold", source, success = false, summary = error.message.orEmpty())
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting Thermal Shutdown Threshold update..."
            statusText = "Submitting Thermal Shutdown Threshold update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-thermal-threshold-submit") {
            var traceEntries: List<SerialTraceEntry> = emptyList()
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                val command = ThermalShutdownSupport.commandForCelsius(
                    validatedThreshold,
                    productName = snapshot.info.productName,
                )
                val sentAtMs = System.currentTimeMillis()
                val commands =
                    if (enableAfterWrite) {
                        listOf(command, ThermalShutdownSupport.commandForEnabled(true, snapshot.info.productName))
                    } else {
                        listOf(command)
                    }
                transport.sendCommands(commands)
                val responseLines = transport.readAvailableLines()
                val receivedAtMs = System.currentTimeMillis()
                traceEntries = commands.map { sentCommand ->
                    SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, sentCommand)
                } +
                    responseLines.map { line -> SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line) }
                val nextState = DeviceSessionWorkflow.ingestReportLines(sessionState, responseLines)
                val reportedThreshold = nextState.snapshot?.status?.thermalShutdownThresholdC?.toInt()
                require(reportedThreshold == validatedThreshold) {
                    "Thermal Shutdown Threshold verification failed."
                }
                if (enableAfterWrite) {
                    require(nextState.snapshot?.status?.thermalShutdownEnabled == true) {
                        "Thermal Shutdown enable verification failed."
                    }
                }
                synchronized(this) {
                    latestSessionViewState = AndroidSessionViewState(nextState, traceEntries)
                    rememberLoadedTargetLocked(target)
                    applySnapshotDrafts(nextState.snapshot, refreshClockDisplayAnchor = false)
                    latestSubmitSummary = "Thermal Shutdown Threshold updated to $validatedThreshold C."
                    latestProbeSummary = "Latest load remains available above. Thermal Shutdown Threshold submission completed."
                    statusText = "Thermal Shutdown Threshold updated."
                    statusIsError = false
                }
            }

            if (result.isFailure) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${result.exceptionOrNull()?.message ?: "Unknown error"}"
                    statusText = "Thermal Shutdown Threshold update failed."
                    statusIsError = true
                }
            }
            emitCommandLog(
                command = "set-thermal-threshold",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(result.map { }) } }
        }
    }

    fun runThermalShutdownModeSubmit(
        context: Context,
        enabled: Boolean,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<Unit>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        if (sessionState == null || snapshot == null || !snapshot.capabilities.supportsThermalShutdownMode) {
            val error = IllegalStateException("Thermal Shutdown mode requires SignalSlinger firmware 2.0.4 or newer.")
            emitCommandLog("set-thermal-mode", source, success = false, summary = error.message.orEmpty())
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting Thermal Shutdown mode update..."
            statusText = "Submitting Thermal Shutdown mode update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-thermal-mode-submit") {
            var traceEntries: List<SerialTraceEntry> = emptyList()
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                val command = ThermalShutdownSupport.commandForEnabled(enabled, snapshot.info.productName)
                val sentAtMs = System.currentTimeMillis()
                transport.sendCommands(listOf(command))
                val responseLines = transport.readAvailableLines()
                val receivedAtMs = System.currentTimeMillis()
                traceEntries = listOf(SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)) +
                    responseLines.map { line -> SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line) }
                val nextState = DeviceSessionWorkflow.ingestReportLines(sessionState, responseLines)
                require(nextState.snapshot?.status?.thermalShutdownEnabled == enabled) {
                    "Thermal Shutdown mode verification failed."
                }
                synchronized(this) {
                    latestSessionViewState = AndroidSessionViewState(nextState, traceEntries)
                    rememberLoadedTargetLocked(target)
                    applySnapshotDrafts(nextState.snapshot, refreshClockDisplayAnchor = false)
                    latestSubmitSummary = "Thermal Shutdown ${if (enabled) "enabled" else "disabled"}."
                    statusText = latestSubmitSummary
                    statusIsError = false
                }
            }
            if (result.isFailure) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${result.exceptionOrNull()?.message ?: "Unknown error"}"
                    statusText = "Thermal Shutdown mode update failed."
                    statusIsError = true
                }
            }
            emitCommandLog(
                command = "set-thermal-mode",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(result) } }
        }
    }

    fun runPatternSpeedSubmit(
        context: Context,
        patternSpeedWpmText: String,
        updateCloneTemplate: Boolean = false,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedSpeed = patternSpeedWpmText.trim().toIntOrNull()
        if (parsedSpeed == null || parsedSpeed !in 5..20) {
            val error = IllegalArgumentException("Pattern Speed must be an integer from 5 to 20 WPM.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Pattern Speed update failed."
                statusIsError = true
            }
            emitCommandLog("set-pattern-speed", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Pattern Speed update failed."
                statusIsError = true
            }
            emitCommandLog("set-pattern-speed", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftPatternSpeedWpm = parsedSpeed.toString()
            latestSubmitSummary = "Submitting Pattern Speed update..."
            statusText = "Submitting Pattern Speed update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-pattern-speed-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    patternCodeSpeedWpm = editableSettings.patternCodeSpeedWpm.copy(editedValue = parsedSpeed),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Pattern Speed",
                    updateCloneTemplate = updateCloneTemplate,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-pattern-speed",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runChampionshipSettingsSubmit(
        context: Context,
        sortFrequencies: Boolean,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val settings = snapshot?.settings
        if (sessionState == null || snapshot == null || settings == null) {
            val error = IllegalStateException("Load Timed Event Settings before applying championships settings.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Championships settings failed."
                statusIsError = true
            }
            emitCommandLog("championship-settings", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }
        if (!ChampionshipSettingsSupport.canOfferChampionshipSettings(settings)) {
            val error = IllegalStateException("Championships settings are already applied.")
            synchronized(this) {
                latestSubmitSummary = error.message.orEmpty()
                statusText = error.message.orEmpty()
                statusIsError = false
            }
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val commandPlan = ChampionshipSettingsSupport.buildCommandPlan(settings, sortFrequencies)
        synchronized(this) {
            latestSubmitSummary = "Submitting championships settings..."
            statusText = "Submitting championships settings..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-championship-settings-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val responseLines = mutableListOf<String>()
                val commandTraceEntries = mutableListOf<SerialTraceEntry>()
                commandPlan.commands.forEach { command ->
                    val sentAtMs = System.currentTimeMillis()
                    transport.sendCommands(listOf(command))
                    commandTraceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
                    val commandResponseLines = transport.readAvailableLines()
                    val receivedAtMs = System.currentTimeMillis()
                    responseLines += commandResponseLines
                    commandTraceEntries += commandResponseLines.map { line ->
                        SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                    }
                    val deviceError = commandResponseLines.firstOrNull { it.contains("* Err:") }
                    if (deviceError != null) {
                        throw IllegalStateException(deviceError.removePrefix("* ").trim())
                    }
                }
                var nextState = sessionState
                if (responseLines.isNotEmpty()) {
                    nextState = DeviceSessionWorkflow.ingestReportLines(nextState, responseLines)
                }
                val reloadResult = DeviceSessionController.refreshFromDevice(nextState, transport, startEditing = true)
                val refreshedState =
                    reloadResult.state.copy(
                        editableSettings = reloadResult.state.snapshot?.let { refreshedSnapshot ->
                            EditableDeviceSettings.fromDeviceSettings(refreshedSnapshot.settings)
                        },
                    )
                ChampionshipSettingsSubmitResult(
                    state = refreshedState,
                    commandsSent = commandPlan.commands,
                    responseLines = responseLines,
                    reloadResult = reloadResult,
                    traceEntries = buildList {
                        addAll(commandTraceEntries)
                        addAll(reloadResult.traceEntries)
                    },
                )
            }

            synchronized(this) {
                if (result.isSuccess) {
                    val submitResult = result.getOrThrow()
                    latestSessionViewState = AndroidSessionViewState(
                        state = submitResult.state,
                        traceEntries = submitResult.traceEntries,
                    )
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    rememberCloneTemplateTimedEventFieldsFrom(submitResult.state.snapshot)
                    applySnapshotDrafts(submitResult.state.snapshot, refreshClockDisplayAnchor = false)
                    latestSubmitSummary = renderChampionshipSettingsSubmitSummary(submitResult)
                    latestProbeSummary = "Latest load remains available above. Championships settings completed."
                    statusText = "Championships settings updated and reloaded."
                    statusIsError = false
                } else {
                    latestSubmitSummary = buildString {
                        appendLine("Submit failed.")
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = "Championships settings failed."
                    statusIsError = true
                }
            }

            emitCommandLog(
                command = "championship-settings",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = result.getOrNull()?.traceEntries.orEmpty(),
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(result.fold(onSuccess = { Result.success(it.reloadResult) }, onFailure = { Result.failure(it) }))
                }
            }
        }
    }

    fun runPatternTextSubmit(
        context: Context,
        patternTextInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val normalizedPatternText = patternTextInput.trim().ifBlank { null }
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Pattern Text update failed."
                statusIsError = true
            }
            emitCommandLog("set-pattern-text", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (
            !snapshot.capabilities.supportsPatternEditing ||
            !EventProfileSupport.patternTextIsEditable(snapshot.settings.eventType, snapshot.settings.foxRole)
        ) {
            val error = IllegalStateException("Pattern Text editing is only supported for editable FOXORING roles.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Pattern Text update failed."
                statusIsError = true
            }
            emitCommandLog("set-pattern-text", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftPatternText = normalizedPatternText.orEmpty()
            latestSubmitSummary = "Submitting Pattern Text update..."
            statusText = "Submitting Pattern Text update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-pattern-text-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    patternText = editableSettings.patternText.copy(editedValue = normalizedPatternText),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = sessionState.snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Pattern Text",
                    updateCloneTemplate = false,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-pattern-text",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runCurrentFrequencySubmit(
        context: Context,
        frequencyInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedFrequencyHz = FrequencySupport.parseFrequencyHz(frequencyInput)
        if (parsedFrequencyHz == null) {
            val error = IllegalArgumentException("Current Frequency must be a valid Hz, kHz, or MHz value.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Current Frequency update failed."
                statusIsError = true
            }
            emitCommandLog("set-current-frequency", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Current Frequency update failed."
                statusIsError = true
            }
            emitCommandLog("set-current-frequency", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftCurrentFrequency = formatFrequencyInput(parsedFrequencyHz)
            latestSubmitSummary = "Submitting Current Frequency update..."
            statusText = "Submitting Current Frequency update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-current-frequency-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    defaultFrequencyHz = editableSettings.defaultFrequencyHz.copy(editedValue = parsedFrequencyHz),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = sessionState.snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Current Frequency",
                    updateCloneTemplate = false,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-current-frequency",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runFrequencyBankSubmit(
        context: Context,
        bankId: FrequencyBankId,
        frequencyInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedFrequencyHz = FrequencySupport.parseFrequencyHz(frequencyInput)
        if (parsedFrequencyHz == null) {
            val error = IllegalArgumentException("${bankId.label} must be a valid Hz, kHz, or MHz value.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "${bankId.label} update failed."
                statusIsError = true
            }
            emitCommandLog("set-frequency-bank", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "${bankId.label} update failed."
                statusIsError = true
            }
            emitCommandLog("set-frequency-bank", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsFrequencyProfiles) {
            val error = IllegalStateException("Frequency bank editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "${bankId.label} update failed."
                statusIsError = true
            }
            emitCommandLog("set-frequency-bank", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting ${bankId.label} update..."
            statusText = "Submitting ${bankId.label} update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-frequency-bank-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings =
                    when (bankId) {
                        FrequencyBankId.ONE ->
                            editableSettings.copy(
                                lowFrequencyHz = editableSettings.lowFrequencyHz.copy(editedValue = parsedFrequencyHz),
                            )
                        FrequencyBankId.TWO ->
                            editableSettings.copy(
                                mediumFrequencyHz = editableSettings.mediumFrequencyHz.copy(editedValue = parsedFrequencyHz),
                            )
                        FrequencyBankId.THREE ->
                            editableSettings.copy(
                                highFrequencyHz = editableSettings.highFrequencyHz.copy(editedValue = parsedFrequencyHz),
                            )
                        FrequencyBankId.BEACON ->
                            editableSettings.copy(
                                beaconFrequencyHz = editableSettings.beaconFrequencyHz.copy(editedValue = parsedFrequencyHz),
                            )
                    }
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = bankId.label,
                    updateCloneTemplate = true,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-frequency-bank",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runTimedEventFrequencyDefaultsSubmit(
        context: Context,
        defaults: TimedEventDefaultFrequencies,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sanitizedDefaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(defaults)
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        val templateToUpdate = synchronized(this) { cloneTemplateSettings ?: snapshot?.settings }

        if (templateToUpdate == null) {
            val error = IllegalStateException("Load Timed Event Settings before applying default frequencies.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Default frequency update failed."
                statusIsError = true
            }
            emitCommandLog("set-frequency-defaults", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            if (cloneTemplateSettings == null) {
                cloneTemplateSourceDeviceUniqueId = snapshot?.info?.deviceUniqueId
            }
            cloneTemplateSettings = FrequencySupport.applyTimedEventDefaultFrequencies(templateToUpdate, sanitizedDefaults)
            cloneTemplateTimedEventEditsLocked = false
            if (cloneTemplateDaysRemaining == null) {
                cloneTemplateDaysRemaining = snapshot?.status?.daysRemaining
            }
        }

        if (sessionState == null || snapshot == null || editableSettings == null) {
            synchronized(this) {
                latestSubmitSummary = "Timed Event default frequencies saved to clone settings."
                latestProbeSummary = "Latest load remains available above. Clone settings were updated."
                statusText = "Timed Event default frequencies updated."
                statusIsError = false
            }
            emitCommandLog(
                "set-frequency-defaults",
                source,
                success = true,
                summary = "Updated clone template timed event frequencies.",
            )
            notifyListeners()
            return
        }

        if (!snapshot.capabilities.supportsFrequencyProfiles) {
            val error =
                IllegalStateException(
                    "Timed Event default frequencies were saved to clone settings, " +
                        "but the connected device does not support frequency bank editing.",
                )
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Default frequencies saved to clone settings only."
                statusIsError = true
            }
            emitCommandLog("set-frequency-defaults", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting timed event default frequencies..."
            statusText = "Submitting timed event default frequencies..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-frequency-defaults-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                DeviceSessionController.submitEdits(
                    sessionState,
                    editableSettingsWithTimedEventDefaultFrequencies(editableSettings, sanitizedDefaults),
                    transport,
                )
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Timed Event default frequencies",
                    updateCloneTemplate = true,
                    refreshAllDrafts = false,
                    noChangeStatusText = "Timed Event default frequencies already matched.",
                    verifiedStatusText = "Timed Event default frequencies updated and verified.",
                    submitFailedStatusText = "Default frequencies saved to clone settings only.",
                    noChangeProbeSummary = "Latest load remains available above. Timed Event frequencies already matched the saved defaults.",
                    verifiedProbeSummary = "Latest load remains available above. Timed Event default frequencies were applied.",
                )
            }

            emitCommandLog(
                command = "set-frequency-defaults",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runFoxRoleSubmit(
        context: Context,
        foxRoleInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Fox Role update failed."
                statusIsError = true
            }
            emitCommandLog("set-fox-role", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val parsedArduconFoxRole =
            if (snapshot.info.productName.equals("Arducon", ignoreCase = true)) {
                EventProfileSupport.parseArduconFoxRoleOrNull(foxRoleInput)
            } else {
                null
            }
        val parsedFoxRole =
            if (parsedArduconFoxRole == null) {
                parseFoxRoleInput(
                    raw = foxRoleInput,
                    eventType = snapshot.settings.eventType,
                )
            } else {
                null
            }
        if (parsedArduconFoxRole == null && parsedFoxRole == null) {
            val allowed =
                if (snapshot.info.productName.equals("Arducon", ignoreCase = true)) {
                    EventProfileSupport.arduconFoxRoles.joinToString(", ") { it.roleName }
                } else {
                    foxRoleOptions(snapshot.settings.eventType).joinToString(", ") { it.uiLabel }
                }
            val error = IllegalArgumentException("Unsupported Fox Role for ${snapshot.settings.eventType}: `$foxRoleInput`. Try one of: $allowed")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Fox Role update failed."
                statusIsError = true
            }
            emitCommandLog("set-fox-role", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }
        val parsedFoxRoleLabel = parsedArduconFoxRole?.roleName ?: parsedFoxRole?.uiLabel.orEmpty()

        synchronized(this) {
            draftFoxRole = parsedFoxRoleLabel
            latestSubmitSummary = "Submitting Fox Role update: $parsedFoxRoleLabel"
            statusText = "Submitting Fox Role: $parsedFoxRoleLabel"
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-fox-role-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            var callbackResult: Result<DeviceSubmitResult>
            var commandSucceeded: Boolean
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    foxRole = editableSettings.foxRole.copy(editedValue = parsedFoxRole),
                    arduconFoxRoleCode = editableSettings.arduconFoxRoleCode.copy(
                        editedValue = parsedArduconFoxRole?.numericalDesignator ?: editableSettings.arduconFoxRoleCode.editedValue,
                    ),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Fox Role",
                    updateCloneTemplate = false,
                    refreshAllDrafts = false,
                )
            }
            callbackResult = handled.callbackResult
            commandSucceeded = handled.commandSucceeded

            emitCommandLog(
                command = "set-fox-role",
                source = source,
                success = commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(callbackResult) }
            }
        }
    }

    fun runEventTypeSubmit(
        context: Context,
        eventTypeInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Event Type update failed."
                statusIsError = true
            }
            emitCommandLog("set-event-type", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val parsedEventType = parseEventTypeInput(eventTypeInput)
        if (parsedEventType == null || parsedEventType == EventType.NONE) {
            val error = IllegalArgumentException("Unsupported Event Type `$eventTypeInput`. Try CLASSIC, FOXORING, or SPRINT.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Event Type update failed."
                statusIsError = true
            }
            emitCommandLog("set-event-type", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftEventType = parsedEventType.name
            latestSubmitSummary = "Submitting Event Type update..."
            statusText = "Submitting Event Type update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-event-type-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
                eventChange = true,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    eventType = editableSettings.eventType.copy(editedValue = parsedEventType),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Event Type",
                    updateCloneTemplate = true,
                    refreshAllDrafts = false,
                )
            }

            emitCommandLog(
                command = "set-event-type",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runEventProfileSubmit(
        context: Context,
        eventTypeInput: String,
        foxRoleInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Event Profile update failed."
                statusIsError = true
            }
            emitCommandLog("set-event-profile", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val parsedEventType = parseEventTypeInput(eventTypeInput)
        if (parsedEventType == null || parsedEventType == EventType.NONE) {
            val error = IllegalArgumentException("Unsupported Event Type `$eventTypeInput`. Try CLASSIC, FOXORING, or SPRINT.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Event Profile update failed."
                statusIsError = true
            }
            emitCommandLog("set-event-profile", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val parsedFoxRole = parseFoxRoleInput(foxRoleInput, parsedEventType)
        if (parsedFoxRole == null) {
            val allowed = foxRoleOptions(parsedEventType).joinToString(", ") { it.uiLabel }
            val error = IllegalArgumentException("Unsupported Fox Role for $parsedEventType: `$foxRoleInput`. Try one of: $allowed")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Event Profile update failed."
                statusIsError = true
            }
            emitCommandLog("set-event-profile", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            draftEventType = parsedEventType.name
            draftFoxRole = parsedFoxRole.uiLabel
            latestSubmitSummary = "Submitting Event Profile update..."
            statusText = "Submitting Event Profile update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-event-profile-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
                eventChange = true,
            ) { target, transport ->
                resolvedTarget = target
                val editedSettings = editableSettings.copy(
                    eventType = editableSettings.eventType.copy(editedValue = parsedEventType),
                    foxRole = editableSettings.foxRole.copy(editedValue = parsedFoxRole),
                )
                DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Event Profile",
                    updateCloneTemplate = true,
                    refreshAllDrafts = true,
                    noChangeStatusText = "Event Profile already matched the requested values.",
                    noChangeProbeSummary =
                        "Latest load remains available above. Event Profile already matched the requested values.",
                )
            }

            emitCommandLog(
                command = "set-event-profile",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runDaysToRunSubmit(
        context: Context,
        daysToRunText: String,
        requestedFinishTimeInput: String? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        confirmPastStart: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val parsedDaysToRun = daysToRunText.trim().toIntOrNull()
        if (parsedDaysToRun == null || parsedDaysToRun !in DaysToRunSupport.minimum..DaysToRunSupport.maximum) {
            val error = IllegalArgumentException(
                "Days To Run must be an integer from ${DaysToRunSupport.minimum} to ${DaysToRunSupport.maximum}.",
            )
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Days To Run update failed."
                statusIsError = true
            }
            emitCommandLog("set-days-to-run", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Days To Run update failed."
                statusIsError = true
            }
            emitCommandLog("set-days-to-run", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("Days To Run editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Days To Run update failed."
                statusIsError = true
            }
            emitCommandLog("set-days-to-run", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val normalizedRequestedFinishTime =
            try {
                requestedFinishTimeInput
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { requestedFinishInput ->
                        JvmTimeSupport.parseOptionalCompactTimestamp(requestedFinishInput)
                            ?: error("Finish Time must not be blank.")
                    }
            } catch (error: Throwable) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${error.message}"
                    statusText = "Days To Run update failed."
                    statusIsError = true
                }
                emitCommandLog("set-days-to-run", source, success = false, summary = error.message.orEmpty())
                notifyListeners()
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(error)) }
                }
                return
            }

        synchronized(this) {
            draftDaysToRun = parsedDaysToRun.toString()
            latestSubmitSummary = "Submitting Days To Run update..."
            statusText = "Submitting Days To Run update..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-days-to-run-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
                eventChange = true,
            ) { target, transport ->
                resolvedTarget = target
                val editRequest = ScheduleSubmitSupport.daysToRunEdit(
                    currentSettings = synchronized(this) { scheduleSettingsLocked(snapshot.settings) },
                    allowPastStart = PastStartSchedule.supported(snapshot),
                    requestedDaysToRun = parsedDaysToRun,
                    requestedFinishTimeCompact = normalizedRequestedFinishTime,
                )
                if (
                    editRequest.daysToRun == snapshot.settings.daysToRun &&
                    editRequest.startTimeCompact == snapshot.settings.startTimeCompact &&
                    editRequest.finishTimeCompact == snapshot.settings.finishTimeCompact &&
                    editRequest.forceWriteKeys.isEmpty()
                ) {
                    noOpSubmitResult(sessionState)
                } else {
                    val editedSettings = editableSettings.copy(
                        daysToRun = editableSettings.daysToRun.copy(editedValue = editRequest.daysToRun),
                        startTimeCompact = editableSettings.startTimeCompact.copy(
                            editedValue = editRequest.startTimeCompact,
                        ),
                        finishTimeCompact = editableSettings.finishTimeCompact.copy(
                            editedValue = editRequest.finishTimeCompact,
                        ),
                    )
                    submitSchedule(
                        sessionState, editedSettings, transport, target.label, editRequest.forceWriteKeys, confirmPastStart,
                    )
                }
            }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Days To Run",
                    updateCloneTemplate = true,
                    refreshAllDrafts = true,
                ).also { outcome ->
                    if (outcome.viewState != null) {
                        timeWorkflowNotice = null
                    }
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = "set-days-to-run",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runTimeSettingSequenceSubmit(
        context: Context,
        currentTimeInput: String,
        startTimeInput: String,
        finishTimeInput: String,
        daysToRunText: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        synchronized(this) {
            latestSubmitSummary = "Submitting time-setting sequence in device order..."
            statusText = "Submitting time-setting sequence..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        runCurrentTimeSubmit(
            context = context,
            currentTimeInput = currentTimeInput,
            requestedDeviceName = requestedDeviceName,
            source = source,
        ) { currentResult ->
            val currentError = currentResult.exceptionOrNull()
            if (currentError != null) {
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(currentError)) }
                }
                return@runCurrentTimeSubmit
            }

            runStartTimeSubmit(
                context = context,
                startTimeInput = startTimeInput,
                defaultEventLengthMinutes = 6 * 60,
                requestedDeviceName = requestedDeviceName,
                source = source,
            ) { startResult ->
                val startError = startResult.exceptionOrNull()
                if (startError != null) {
                    onComplete?.let { callback ->
                        mainHandler.post { callback(Result.failure(startError)) }
                    }
                    return@runStartTimeSubmit
                }

                runFinishTimeSubmit(
                    context = context,
                    finishTimeInput = finishTimeInput,
                    requestedDeviceName = requestedDeviceName,
                    source = source,
                ) { finishResult ->
                    val finishError = finishResult.exceptionOrNull()
                    if (finishError != null) {
                        onComplete?.let { callback ->
                            mainHandler.post { callback(Result.failure(finishError)) }
                        }
                        return@runFinishTimeSubmit
                    }

                    runDaysToRunSubmit(
                        context = context,
                        daysToRunText = daysToRunText,
                        requestedDeviceName = requestedDeviceName,
                        source = source,
                    ) { daysResult ->
                        val daysError = daysResult.exceptionOrNull()
                        if (daysError != null) {
                            onComplete?.let { callback ->
                                mainHandler.post { callback(Result.failure(daysError)) }
                            }
                            return@runDaysToRunSubmit
                        }

                        synchronized(this) {
                            latestProbeSummary = "Reloading SignalSlinger after time-setting sequence..."
                            statusText = "Reloading SignalSlinger after time-setting sequence..."
                            statusIsError = false
                        }
                        notifyListeners()

                        runProbe(
                            context = context,
                            requestedDeviceName = requestedDeviceName,
                            source = source,
                            onComplete = onComplete,
                        )
                    }
                }
            }
        }
    }

    // Ask on the worker before opening the serial link. runWithResolvedTransport then
    // verifies this same snapshot, even if the operator swapped units while deciding.
    private fun allowClockWrite(
        snapshot: DeviceSnapshot,
        confirmPower: ((String) -> Boolean)?,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)?,
    ): Boolean {
        if (TargetPowerConfirmation.confirmClockWrite(snapshot, confirmPower)) return true
        val message = "Clock update cancelled before writing. Confirm target power to continue."
        synchronized(this) {
            currentTimeSyncInFlight = false
            clearScheduleDerivedDataPendingLocked()
            latestSubmitSummary = message
            statusText = message
            statusIsError = false
        }
        notifyListeners()
        onComplete?.let { callback -> mainHandler.post { callback(Result.failure(IllegalStateException(message))) } }
        return false
    }

    fun runCurrentTimeSystemSync(
        context: Context,
        requestedDeviceName: String? = null,
        source: String = "ui",
        selectedSnapshot: DeviceSnapshot? = null,
        confirmPower: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        // The Clone warning is modal and the device can change while the operator decides.
        if (selectedSnapshot != null && (snapshot == null ||
                snapshot.info.deviceIdentityObservation() != selectedSnapshot.info.deviceIdentityObservation())
        ) {
            val error = IllegalStateException("The attached device changed. Review its settings, then select Clone again.")
            recordStatus(error.message.orEmpty(), isError = true)
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }
        if (sessionState == null || snapshot == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Device Time sync failed."
                statusIsError = true
            }
            emitCommandLog("sync-current-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("Device Time editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Device Time sync failed."
                statusIsError = true
            }
            emitCommandLog("sync-current-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            currentTimeSyncInFlight = true
            latestSubmitSummary = "Synchronizing Device Time to Android system time..."
            statusText = "Synchronizing Device Time..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-current-time-sync") {
            if (!allowClockWrite(snapshot, confirmPower, onComplete)) return@thread
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                performAlignedTimeSync(
                    transport = transport,
                    state = sessionState,
                    snapshot = snapshot,
                )
            }

            var commandSucceeded = false
            var callbackResult: Result<DeviceSubmitResult>
            synchronized(this) {
                currentTimeSyncInFlight = false
                if (result.isSuccess) {
                    val syncResult = result.getOrThrow()
                    val finalAttempt = syncResult.finalAttempt
                    commandSucceeded = syncResult.succeeded
                    latestSessionViewState = AndroidSessionViewState(
                        state = finalAttempt.state,
                        traceEntries = buildSyncTraceEntries(syncResult),
                    )
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    applySnapshotDrafts(finalAttempt.state.snapshot, refreshClockDisplayAnchor = false)
                    applyClockDisplayAnchor(
                        currentTimeCompact = finalAttempt.state.snapshot?.settings?.currentTimeCompact,
                        phaseErrorMillis = finalAttempt.phaseErrorMillis,
                    )
                    timeWorkflowNotice = null
                    clearScheduleDerivedDataPendingLocked()
                    latestSubmitSummary =
                        buildString {
                            appendLine(
                                if (syncResult.succeeded) {
                                    "Device Time synchronized to Android system time."
                                } else {
                                    "Device Time sync failed."
                                },
                            )
                            finalAttempt.phaseErrorMillis?.let { phase ->
                                appendLine("Measured phase error: ${JvmTimeSupport.formatSignedDurationMillis(phase)}")
                            }
                            append("Attempts: ${syncResult.attempts.size}")
                        }.trim()
                    latestProbeSummary =
                        if (syncResult.succeeded) {
                            "Latest load remains available above. Device Time sync completed."
                        } else {
                            "Latest load remains available above. Device Time sync failed."
                        }
                    statusText =
                        if (syncResult.succeeded) {
                            finalAttempt.phaseErrorMillis?.let { phase ->
                                "Device Time synchronized (${JvmTimeSupport.formatSignedDurationMillis(phase)})."
                            } ?: "Device Time synchronized."
                        } else {
                            finalAttempt.phaseErrorMillis?.let { phase ->
                                "Device Time sync failed (${JvmTimeSupport.formatSignedDurationMillis(phase)})."
                            } ?: "Device Time sync failed."
                        }
                    statusIsError = !syncResult.succeeded
                    callbackResult =
                        if (syncResult.succeeded) {
                            Result.success(finalAttempt.submitResult)
                        } else {
                            Result.failure(
                                IllegalStateException(
                                    finalAttempt.phaseErrorMillis?.let { phase ->
                                        "Device Time sync failed; measured phase error ${JvmTimeSupport.formatSignedDurationMillis(phase)}."
                                    } ?: "Device Time sync failed; measured phase error is unavailable.",
                                ),
                            )
                        }
                } else {
                    latestSubmitSummary = buildString {
                        appendLine("Submit failed.")
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = "Device Time sync failed."
                    statusIsError = true
                    clearScheduleDerivedDataPendingLocked()
                    callbackResult = Result.failure(result.exceptionOrNull() ?: IllegalStateException("Device Time sync failed."))
                }
            }

            emitCommandLog(
                command = "sync-current-time",
                source = source,
                success = commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = result.getOrNull()?.let(::buildSyncTraceEntries).orEmpty(),
                warnOnMissingTimelyReplies = !commandSucceeded,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(callbackResult)
                }
            }
        }
    }

    fun runCurrentTimeSubmit(
        context: Context,
        currentTimeInput: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        confirmPower: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Device Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-current-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("Device Time editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Device Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-current-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val normalizedCurrentTime =
            try {
                JvmTimeSupport.parseOptionalCompactTimestamp(currentTimeInput.trim())
                    ?.let(JvmTimeSupport::validateCurrentTimeForWrite)
                    ?: error("Device Time must not be blank. Use YYYY-MM-DD HH:MM[:SS] or YYMMDDhhmmss.")
            } catch (error: Throwable) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${error.message}"
                    statusText = "Device Time update failed."
                    statusIsError = true
                }
                emitCommandLog("set-current-time", source, success = false, summary = error.message.orEmpty())
                notifyListeners()
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(error)) }
                }
                return
            }

        synchronized(this) {
            latestSubmitSummary = "Submitting Device Time update..."
            statusText = "Submitting Device Time update..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-current-time-submit") {
            if (!allowClockWrite(snapshot, confirmPower, onComplete)) return@thread
            synchronized(this) { draftCurrentTime = formatDateTimeInput(normalizedCurrentTime) }
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val estimatedWriteDelayMillis = synchronized(this@AndroidSessionController) { cachedManualWriteDelayMillis } ?: 0L
                val adjustedCurrentTime =
                    JvmTimeSupport.formatCompactTimestamp(
                        JvmTimeSupport.adjustManualTimeTargetForWrite(
                            selectedTime = JvmTimeSupport.parseCompactTimestamp(normalizedCurrentTime),
                            estimatedWriteDelayMillis = estimatedWriteDelayMillis,
                        ),
                    )
                if (adjustedCurrentTime == snapshot.settings.currentTimeCompact) {
                    noOpSubmitResult(sessionState)
                } else {
                    val editedSettings = editableSettings.copy(
                        currentTimeCompact = editableSettings.currentTimeCompact.copy(editedValue = adjustedCurrentTime),
                    )
                    DeviceSessionController.submitEdits(sessionState, editedSettings, transport)
                }
            }

            val scheduleImpact = result.getOrNull()?.let { submitResult ->
                summarizeScheduleImpact(
                    snapshot.settings,
                    submitResult.state.snapshot?.settings,
                    SettingKey.CURRENT_TIME,
                )
            }
            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Device Time",
                    updateCloneTemplate = true,
                    refreshAllDrafts = true,
                    verifiedStatusText = scheduleImpact?.statusText ?: "Device Time updated and verified.",
                    additionalSuccessSummaryLines = scheduleImpact?.summaryLines.orEmpty(),
                ).also { outcome ->
                    if (outcome.viewState != null) {
                        // A manual clock edit invalidates the offset from the last load.
                        // Schedule validation must immediately use the new device time.
                        val readback = result.getOrNull()
                        if (readback != null && readback.verifications.any {
                                it.fieldKey == SettingKey.CURRENT_TIME && it.observedInReadback
                            }
                        ) {
                            applyClockDisplayAnchor(
                                currentTimeCompact = outcome.viewState.state.snapshot?.settings?.currentTimeCompact,
                                referenceTime = JvmTimeSupport.clockSampleTime(readback.readbackTraceEntries) ?: LocalDateTime.now(),
                            )
                        }
                        timeWorkflowNotice = scheduleImpact?.noticeText
                    }
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = "set-current-time",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runRelativeStartTimeSubmit(
        context: Context,
        offsetCommand: String,
        finishOffsetCommand: String,
        preservedDaysToRun: Int? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        runRelativeScheduleSubmit(
            requestedDaysToRun = preservedDaysToRun,
            context = context,
            commands = ScheduleSubmitSupport.relativeStartCommands(
                offsetCommand = offsetCommand,
                finishOffsetCommand = finishOffsetCommand,
                preservedDaysToRun = preservedDaysToRun,
            ),
            primaryField = SettingKey.START_TIME,
            statusPrefix = "Relative Start Time",
            requestedDeviceName = requestedDeviceName,
            source = source,
            onComplete = onComplete,
        )
    }

    fun runDisableEventViaStartTimeCommand(
        context: Context,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        runRelativeScheduleSubmit(
            context = context,
            commands = ScheduleSubmitSupport.disableEventCommands(),
            primaryField = SettingKey.START_TIME,
            statusPrefix = "Disable Event",
            requestedDeviceName = requestedDeviceName,
            source = source,
            onComplete = onComplete,
        )
    }

    fun runRelativeFinishTimeSubmit(
        context: Context,
        offsetCommand: String,
        preservedDaysToRun: Int? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        runRelativeScheduleSubmit(
            requestedDaysToRun = preservedDaysToRun,
            context = context,
            commands = ScheduleSubmitSupport.relativeFinishCommands(
                offsetCommand = offsetCommand,
                preservedDaysToRun = preservedDaysToRun,
            ),
            primaryField = SettingKey.FINISH_TIME,
            statusPrefix = "Relative Finish Time",
            requestedDeviceName = requestedDeviceName,
            source = source,
            onComplete = onComplete,
        )
    }

    private class ScheduleDeclined : IllegalStateException("Schedule change cancelled.")

    private fun submitSchedule(
        state: DeviceSessionState,
        edited: EditableDeviceSettings,
        transport: DeviceTransport,
        port: String,
        forceWriteKeys: Set<SettingKey>,
        confirmPastStart: ((String) -> Boolean)?,
    ): DeviceSubmitResult {
        val snapshot = requireNotNull(state.snapshot)
        val proposed = edited.toValidatedDeviceSettings()
        val now = synchronized(this) { scheduleSettingsLocked(snapshot.settings).currentTimeCompact }
        if (!PastStartSchedule.requiresFirmwareWrite(snapshot, proposed, now)) {
            return DeviceSessionController.submitEdits(state, edited, transport, forceWriteKeys = forceWriteKeys)
        }
        checkNotNull(confirmPastStart) { "Confirm the earlier start and target power in the schedule editor." }
        return PastStartSchedule.submit(transport, snapshot, port, proposed, confirmPastStart) {
            clearFirmwareCloneBufferedFragments(transport)
        } ?: throw ScheduleDeclined()
    }

    fun runStartTimeSubmit(
        context: Context,
        startTimeInput: String,
        defaultEventLengthMinutes: Int,
        requestedFinishTimeInput: String? = null,
        requestedDaysToRun: Int? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        confirmPastStart: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Start Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-start-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("Start Time editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Start Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-start-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val normalizedStartTime =
            try {
                JvmTimeSupport.parseOptionalCompactTimestamp(startTimeInput.trim())
                    ?: error("Start Time must not be blank. Use YYYY-MM-DD HH:MM[:SS] or YYMMDDhhmmss.")
            } catch (error: Throwable) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${error.message}"
                    statusText = "Start Time update failed."
                    statusIsError = true
                }
                emitCommandLog("set-start-time", source, success = false, summary = error.message.orEmpty())
                notifyListeners()
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(error)) }
                }
                return
            }

        synchronized(this) {
            draftStartTime = formatDateTimeInput(normalizedStartTime)
            latestSubmitSummary = "Submitting Start Time update..."
            statusText = "Submitting Start Time update..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-start-time-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            var submittedStartTimeCompact: String? = null
            val result =
                try {
                    val normalizedRequestedFinishTime =
                        requestedFinishTimeInput
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { requestedFinishInput ->
                                JvmTimeSupport.parseOptionalCompactTimestamp(requestedFinishInput)
                                    ?: error("Finish Time must not be blank.")
                            }
                    val scheduleBaseSettings = synchronized(this) {
                        scheduleSettingsLocked(snapshot.settings)
                    }
                    val editRequest = ScheduleSubmitSupport.absoluteStartEdit(
                        currentSettings = scheduleBaseSettings,
                        allowPastStart = PastStartSchedule.supported(snapshot),
                        normalizedStartTime = normalizedStartTime,
                        requestedFinishTimeCompact = normalizedRequestedFinishTime,
                        defaultEventLengthMinutes = if (normalizedRequestedFinishTime == null) {
                            validateDefaultEventLengthMinutes(defaultEventLengthMinutes)
                        } else {
                            null
                        },
                        requestedDaysToRun = requestedDaysToRun,
                    )
                    submittedStartTimeCompact = editRequest.startTimeCompact

                    if (
                        editRequest.startTimeCompact == snapshot.settings.startTimeCompact &&
                        editRequest.finishTimeCompact == snapshot.settings.finishTimeCompact &&
                        editRequest.forceWriteKeys.isEmpty()
                    ) {
                        Result.success(noOpSubmitResult(sessionState))
                    } else {
                        runWithResolvedTransport(
                            context = context,
                            requestedDeviceName = requestedDeviceName,
                            requestedTarget = null,
                            allowUsbAutoDetect = false,
                            missingMessage = "SignalSlinger is no longer connected.",
                            operationSnapshot = sessionState.snapshot,
                            eventChange = true,
                        ) { target, transport ->
                            resolvedTarget = target
                            val editedSettings = editRequest.applyTo(editableSettings)
                            submitSchedule(
                                sessionState, editedSettings, transport, target.label, editRequest.forceWriteKeys, confirmPastStart,
                            )
                        }
                    }
                } catch (error: Throwable) {
                    Result.failure(error)
                }

            val scheduleImpact = result.getOrNull()?.let { submitResult ->
                summarizeScheduleImpact(
                    snapshot.settings,
                    submitResult.state.snapshot?.settings,
                    SettingKey.START_TIME,
                )
            }
            val adjustmentLines =
                buildList {
                    val submittedStart = submittedStartTimeCompact
                    if (submittedStart != null && submittedStart != normalizedStartTime) {
                        add(
                            "Start Time adjusted from " +
                                "${JvmTimeSupport.formatCompactTimestamp(normalizedStartTime)} to " +
                                "${JvmTimeSupport.formatCompactTimestamp(submittedStart)} " +
                                "to match SignalSlinger 5-minute start boundaries.",
                        )
                    }
                    addAll(scheduleImpact?.summaryLines.orEmpty())
                }
            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Start Time",
                    updateCloneTemplate = true,
                    refreshAllDrafts = true,
                    verifiedStatusText = scheduleImpact?.statusText ?: "Start Time updated and verified.",
                    additionalSuccessSummaryLines = adjustmentLines,
                ).also { outcome ->
                    if (outcome.viewState != null) {
                        timeWorkflowNotice = scheduleImpact?.noticeText
                    }
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = "set-start-time",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runFinishTimeSubmit(
        context: Context,
        finishTimeInput: String,
        requestedDaysToRun: Int? = null,
        requestedDurationOverride: Duration? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        confirmPastStart: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Finish Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-finish-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("Finish Time editing is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Finish Time update failed."
                statusIsError = true
            }
            emitCommandLog("set-finish-time", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        val normalizedFinishTime =
            try {
                JvmTimeSupport.parseOptionalCompactTimestamp(finishTimeInput.trim())
                    ?: error("Finish Time must not be blank. Use YYYY-MM-DD HH:MM[:SS] or YYMMDDhhmmss.")
            } catch (error: Throwable) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${error.message}"
                    statusText = "Finish Time update failed."
                    statusIsError = true
                }
                emitCommandLog("set-finish-time", source, success = false, summary = error.message.orEmpty())
                notifyListeners()
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(error)) }
                }
                return
            }

        synchronized(this) {
            draftFinishTime = formatDateTimeInput(normalizedFinishTime)
            latestSubmitSummary = "Submitting Finish Time update..."
            statusText = "Submitting Finish Time update..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-finish-time-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result =
                runCatching {
                    val scheduleBaseSettings = synchronized(this) {
                        scheduleSettingsLocked(snapshot.settings)
                    }
                    // A duration must be resolved from the same current-time snapshot used
                    // for submission so crossing a five-minute boundary cannot shorten it.
                    val editRequest = ScheduleSubmitSupport.absoluteFinishEditWithDurationOverride(
                        currentSettings = scheduleBaseSettings,
                        allowPastStart = PastStartSchedule.supported(snapshot),
                        normalizedFinishTime = normalizedFinishTime,
                        requestedDurationOverride = requestedDurationOverride,
                        requestedDaysToRun = requestedDaysToRun,
                    )
                    if (
                        editRequest.finishTimeCompact == snapshot.settings.finishTimeCompact &&
                        editRequest.startTimeCompact == snapshot.settings.startTimeCompact &&
                        editRequest.forceWriteKeys.isEmpty()
                    ) {
                        Result.success(noOpSubmitResult(sessionState))
                    } else {
                        runWithResolvedTransport(
                            context = context,
                            requestedDeviceName = requestedDeviceName,
                            requestedTarget = null,
                            allowUsbAutoDetect = false,
                            missingMessage = "SignalSlinger is no longer connected.",
                            operationSnapshot = sessionState.snapshot,
                            eventChange = true,
                        ) { target, transport ->
                            resolvedTarget = target
                            val editedSettings = editRequest.applyTo(editableSettings)
                            submitSchedule(
                                sessionState, editedSettings, transport, target.label, editRequest.forceWriteKeys, confirmPastStart,
                            )
                        }
                    }
                }.getOrElse { error -> Result.failure(error) }

            val scheduleImpact = result.getOrNull()?.let { submitResult ->
                summarizeScheduleImpact(
                    snapshot.settings,
                    submitResult.state.snapshot?.settings,
                    SettingKey.FINISH_TIME,
                )
            }
            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = "Finish Time",
                    updateCloneTemplate = true,
                    refreshAllDrafts = true,
                    verifiedStatusText = scheduleImpact?.statusText ?: "Finish Time updated and verified.",
                    additionalSuccessSummaryLines = scheduleImpact?.summaryLines.orEmpty(),
                ).also { outcome ->
                    if (outcome.viewState != null) {
                        timeWorkflowNotice = scheduleImpact?.noticeText
                    }
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = "set-finish-time",
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(handled.callbackResult) }
            }
        }
    }

    fun runEventDurationSubmit(
        context: Context,
        requestedDuration: Duration,
        requestedDaysToRun: Int? = null,
        requestedDeviceName: String? = null,
        source: String = "ui",
        confirmPastStart: ((String) -> Boolean)? = null,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)? = null,
    ) {
        val snapshot = synchronized(this) { latestSessionViewState?.state?.snapshot }
        val normalizedFinishTime =
            try {
                ScheduleSubmitSupport.absoluteDurationEdit(
                    currentSettings = synchronized(this) { scheduleSettingsLocked(requireNotNull(snapshot).settings) },
                    allowPastStart = PastStartSchedule.supported(snapshot),
                    requestedDuration = requestedDuration,
                    requestedDaysToRun = requestedDaysToRun,
                ).finishTimeCompact ?: error("Finish Time must not be blank.")
            } catch (error: Throwable) {
                synchronized(this) {
                    latestSubmitSummary = "Submit failed.\n${error.message}"
                    statusText = "Duration update failed."
                    statusIsError = true
                }
                emitCommandLog("set-lasts", source, success = false, summary = error.message.orEmpty())
                notifyListeners()
                onComplete?.let { callback ->
                    mainHandler.post { callback(Result.failure(error)) }
                }
                return
            }

        runFinishTimeSubmit(
            context = context,
            finishTimeInput = normalizedFinishTime,
            requestedDaysToRun = requestedDaysToRun,
            requestedDurationOverride = requestedDuration,
            requestedDeviceName = requestedDeviceName,
            source = "set-lasts",
            confirmPastStart = confirmPastStart,
            onComplete = onComplete,
        )
    }

    fun debugStateSummary(): String {
        val uiState = snapshotUiState()
        val snapshot = uiState.sessionViewState?.state?.snapshot
        val currentLogFile = synchronized(this) { sessionLog?.currentLogFile()?.absolutePath }
        return buildString {
            appendLine("status=${uiState.statusText}")
            appendLine("statusIsError=${uiState.statusIsError}")
            appendLine("loadedDevice=${uiState.latestLoadedDeviceName ?: "<none>"}")
            appendLine("loadedTarget=${uiState.latestLoadedTargetLabel ?: "<none>"}")
            appendLine("softwareVersion=${snapshot?.info?.softwareVersion ?: "<none>"}")
            appendLine("stationId=${snapshot?.settings?.stationId ?: "<none>"}")
            appendLine("cloneTemplateLoaded=${uiState.cloneTemplateTimedEventEditsLocked}")
            appendLine("cloneTemplateSourceUid=${uiState.cloneTemplateSourceDeviceUniqueId ?: "<none>"}")
            appendLine(
                "cloneTemplateSourceLabel=" +
                    CloneWorkflowPresentationSupport.deviceLabel(
                        settings = uiState.cloneTemplateSettings,
                        deviceUniqueId = uiState.cloneTemplateSourceDeviceUniqueId,
                        fallback = "<none>",
                    ),
            )
            appendLine("cloneTemplateStart=${uiState.cloneTemplateSettings?.startTimeCompact ?: "<none>"}")
            appendLine("cloneTemplateFinish=${uiState.cloneTemplateSettings?.finishTimeCompact ?: "<none>"}")
            appendLine("cloneTemplateDays=${uiState.cloneTemplateSettings?.daysToRun ?: "<none>"}")
            appendLine("currentLogFile=${currentLogFile ?: "<none>"}")
            appendLine("timeWorkflowNotice=${uiState.timeWorkflowNotice ?: "<none>"}")
            appendLine("latestProbe=${uiState.latestProbeSummary.replace('\n', ' ')}")
            append("latestSubmit=${uiState.latestSubmitSummary.replace('\n', ' ')}")
        }
    }

    fun debugSnapshotSummary(): String {
        val sessionViewState = snapshotUiState().sessionViewState
        val snapshot = sessionViewState?.state?.snapshot ?: return "No SignalSlinger snapshot is currently loaded."

        return buildString {
            appendLine("connectionState=${sessionViewState.state.connectionState}")
            appendLine("softwareVersion=${snapshot.info.softwareVersion ?: "<unknown>"}")
            appendLine("hardwareBuild=${snapshot.info.hardwareBuild ?: "<unknown>"}")
            appendLine("bootloaderVersion=${snapshot.info.bootloaderVersion ?: "<unknown>"}")
            appendLine("bootloaderProtocol=${snapshot.info.bootloaderProtocolVersion ?: "<unknown>"}")
            appendLine("productName=${snapshot.info.productName ?: "<unknown>"}")
            appendLine("stationId=${snapshot.settings.stationId}")
            appendLine("eventType=${snapshot.settings.eventType}")
            appendLine("foxRole=${snapshot.settings.foxRole?.uiLabel ?: "<unknown>"}")
            appendLine("effectivePatternText=${EventProfileSupport.displayPatternText(snapshot.settings.eventType, snapshot.settings.foxRole, snapshot.settings.patternText).ifBlank { "<unknown>" }}")
            appendLine("storedPatternText=${snapshot.settings.patternText ?: "<unknown>"}")
            appendLine("idCodeSpeedWpm=${snapshot.settings.idCodeSpeedWpm}")
            appendLine("patternCodeSpeedWpm=${snapshot.settings.patternCodeSpeedWpm}")
            appendLine("dtmfPassword=${snapshot.settings.dtmfPassword ?: "<unknown>"}")
            appendLine("amToneFrequency=${snapshot.settings.amToneFrequency ?: "<unknown>"}")
            appendLine("pttResetSetting=${snapshot.settings.pttResetSetting ?: "<unknown>"}")
            appendLine("currentTime=${snapshot.settings.currentTimeCompact ?: "<unknown>"}")
            appendLine("startTime=${snapshot.settings.startTimeCompact ?: "<unknown>"}")
            appendLine("finishTime=${snapshot.settings.finishTimeCompact ?: "<unknown>"}")
            appendLine("daysToRun=${snapshot.settings.daysToRun}")
            appendLine("defaultFrequencyHz=${snapshot.settings.defaultFrequencyHz}")
            appendLine("lowFrequencyHz=${snapshot.settings.lowFrequencyHz ?: "<unknown>"}")
            appendLine("mediumFrequencyHz=${snapshot.settings.mediumFrequencyHz ?: "<unknown>"}")
            appendLine("highFrequencyHz=${snapshot.settings.highFrequencyHz ?: "<unknown>"}")
            appendLine("beaconFrequencyHz=${snapshot.settings.beaconFrequencyHz ?: "<unknown>"}")
            appendLine("maximumEverTemperatureC=${snapshot.status.maximumEverTemperatureC ?: "<unknown>"}")
            appendLine("maximumTemperatureC=${snapshot.status.maximumTemperatureC ?: "<unknown>"}")
            appendLine("temperatureC=${snapshot.status.temperatureC ?: "<unknown>"}")
            appendLine("minimumTemperatureC=${snapshot.status.minimumTemperatureC ?: "<unknown>"}")
            appendLine("thermalShutdownThresholdC=${snapshot.status.thermalShutdownThresholdC ?: "<unknown>"}")
            appendLine("internalBatteryVolts=${snapshot.status.internalBatteryVolts ?: "<unknown>"}")
            appendLine("externalBatteryVolts=${snapshot.status.externalBatteryVolts ?: "<unknown>"}")
            appendLine("eventEnabled=${snapshot.status.eventEnabled ?: "<unknown>"}")
            appendLine("supportsScheduling=${snapshot.capabilities.supportsScheduling}")
            appendLine("supportsFrequencyProfiles=${snapshot.capabilities.supportsFrequencyProfiles}")
            append("supportsPatternEditing=${snapshot.capabilities.supportsPatternEditing}")
        }
    }

    fun debugTraceSummary(limit: Int = 24): String {
        val traceEntries = snapshotUiState().sessionViewState?.traceEntries.orEmpty()
        if (traceEntries.isEmpty()) {
            return "No serial trace has been captured yet."
        }

        return traceEntries.takeLast(limit).joinToString("\n") { entry ->
            "${entry.direction.label} ${entry.payload}"
        }
    }

    fun debugSessionLogSummary(maxChars: Int = 16000): String {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return "Android session log is not initialized yet."
        val tail = log.loadCurrentLogTail(maxChars)
        if (tail.isBlank()) {
            return "No Android session log has been captured yet.\nfile=${log.currentLogFile().absolutePath}"
        }
        return buildString {
            appendLine("file=${log.currentLogFile().absolutePath}")
            append(tail.trimEnd())
        }
    }

    fun temperatureLogFiles(): List<AndroidTemperatureLogFile> {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return emptyList()
        return log.listTemperatureLogFiles()
    }

    fun sessionLogFiles(): List<AndroidSessionLogFile> {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return emptyList()
        return log.listSessionLogFiles()
    }

    fun deleteTemperatureLog(name: String): Boolean {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return false
        return log.deleteTemperatureLog(name)
    }

    fun deleteSessionLog(name: String): Boolean {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return false
        return log.deleteSessionLog(name)
    }

    fun deleteAllTemperatureLogs(): Int {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return 0
        return log.deleteAllTemperatureLogs()
    }

    fun clearSessionLogs(): String {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return "Android session log is not initialized yet."
        val deletedCount = log.deleteAllLogs()
        return when (deletedCount) {
            0 -> "No Android session logs were present."
            1 -> "Deleted 1 Android session log."
            else -> "Deleted $deletedCount Android session logs."
        }
    }

    fun currentSessionLogFile(): File? {
        val log =
            synchronized(this) {
                sessionLog
            } ?: return null
        return log.ensureCurrentLogFile()
    }

    fun setTemperatureLoggingEnabled(
        context: Context,
        enabled: Boolean,
        requestedDeviceName: String? = null,
    ) {
        val log = synchronized(this) { sessionLog } ?: return
        var shouldNotifyOnly = false
        if (enabled) {
            synchronized(this) {
                if (temperatureLoggingEnabled) {
                    return
                }
                if (latestSessionViewState?.state?.snapshot == null || latestLoadedTarget == null) {
                    statusText = "Load a SignalSlinger before logging temperature."
                    statusIsError = true
                    shouldNotifyOnly = true
                } else if (latestSessionViewState?.state?.snapshot?.capabilities?.supportsTemperatureLogging != true) {
                    statusText = "Temperature logging is not supported by the attached firmware."
                    statusIsError = true
                    shouldNotifyOnly = true
                } else {
                    temperatureLoggingEnabled = true
                    statusText = "Temperature logging in progress."
                    statusIsError = false
                    log.beginTemperatureLog()
                    temperatureLoggingThread = thread(name = "serialslinger-android-temperature-log") {
                        runTemperatureLogLoop(context.applicationContext, requestedDeviceName)
                    }
                }
            }
            if (shouldNotifyOnly) {
                notifyListeners()
                return
            }
        } else {
            synchronized(this) {
                if (!temperatureLoggingEnabled) {
                    return
                }
                temperatureLoggingEnabled = false
                temperatureLoggingThread = null
                log.endTemperatureLog()
                statusText = "Temperature logging deactivated."
                statusIsError = false
            }
        }
        notifyListeners()
    }

    private fun runTemperatureLogLoop(context: Context, requestedDeviceName: String?) {
        var nextSampleTime = LocalDateTime.now().withNano(0).plusSeconds(1)
        while (synchronized(this) { temperatureLoggingEnabled }) {
            sleepUntil(nextSampleTime)
            if (!synchronized(this) { temperatureLoggingEnabled }) {
                return
            }
            val sampleTime = nextSampleTime
            val sample = runTemperatureSample(context, requestedDeviceName)
            synchronized(this) {
                sessionLog?.appendTemperatureSample(
                    timestamp = sampleTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                    temperatureC = sample.getOrNull()?.temperatureC,
                    externalBatteryVolts = sample.getOrNull()?.externalBatteryVolts,
                    internalBatteryVolts = sample.getOrNull()?.internalBatteryVolts,
                )
                if (sample.isFailure) {
                    statusText = "Temperature logging failed: ${sample.exceptionOrNull()?.message ?: "Unknown error"}"
                    statusIsError = true
                }
            }
            notifyListeners()
            nextSampleTime = nextSampleTime.plusSeconds(10)
        }
    }

    private fun sleepUntil(target: LocalDateTime) {
        while (true) {
            val remainingMillis = Duration.between(LocalDateTime.now(), target).toMillis()
            if (remainingMillis <= 0L) {
                return
            }
            Thread.sleep(remainingMillis.coerceAtMost(1_000L))
        }
    }

    private data class TemperatureLogSample(
        val temperatureC: Double?,
        val externalBatteryVolts: Double?,
        val internalBatteryVolts: Double?,
    )

    private fun runTemperatureSample(context: Context, requestedDeviceName: String?): Result<TemperatureLogSample> {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
            ?: return Result.failure(IllegalStateException("Load a SignalSlinger before logging temperature."))
        return runWithResolvedTransport(
            context = context,
            requestedDeviceName = requestedDeviceName,
            requestedTarget = null,
            allowUsbAutoDetect = false,
            missingMessage = "SignalSlinger is no longer connected.",
            operationSnapshot = sessionState.snapshot,
        ) { target, transport ->
            val tmpCommand = "TMP"
            val batCommand = "BAT"
            val tmpSentAtMs = System.currentTimeMillis()
            transport.sendCommands(listOf(tmpCommand))
            val tmpLines = transport.readAvailableLines()
            val stateAfterTemperature = DeviceSessionWorkflow.ingestReportLines(sessionState, tmpLines)
            val batSentAtMs = System.currentTimeMillis()
            transport.sendCommands(listOf(batCommand))
            val batLines = transport.readAvailableLines()
            val nextState = DeviceSessionWorkflow.ingestReportLines(stateAfterTemperature, batLines)
            synchronized(this) {
                latestSessionViewState = AndroidSessionViewState(
                    state = nextState,
                    traceEntries = listOf(SerialTraceEntry(tmpSentAtMs, SerialTraceDirection.TX, tmpCommand)) +
                        tmpLines.map { line -> SerialTraceEntry(System.currentTimeMillis(), SerialTraceDirection.RX, line) } +
                        listOf(SerialTraceEntry(batSentAtMs, SerialTraceDirection.TX, batCommand)) +
                        batLines.map { line -> SerialTraceEntry(System.currentTimeMillis(), SerialTraceDirection.RX, line) },
                )
                rememberLoadedTargetLocked(target)
                applySnapshotDrafts(nextState.snapshot, refreshClockDisplayAnchor = false)
            }
            TemperatureLogSample(
                temperatureC = nextState.snapshot?.status?.temperatureC,
                externalBatteryVolts = nextState.snapshot?.status?.externalBatteryVolts,
                internalBatteryVolts = nextState.snapshot?.status?.internalBatteryVolts,
            )
        }
    }

    fun logAppEvent(
        title: String,
        lines: List<String>,
    ) {
        val trimmedLines = lines.map(String::trim).filter(String::isNotBlank)
        if (trimmedLines.isEmpty()) {
            return
        }
        trimmedLines.forEach { line ->
            Log.i(logTag, "event=$title $line")
        }
        appendSessionLogEntries(
            title = title,
            entries = trimmedLines.map { line ->
                AndroidLogEntry(
                    message = line,
                    category = AndroidLogCategory.APP,
                )
            },
        )
    }

    fun logUserAction(action: String) {
        val message = action.trim()
        if (message.isBlank()) {
            return
        }
        Log.i(logTag, "user_action=$message")
        appendSessionLogEntries(
            title = "User Action",
            entries = listOf(
                AndroidLogEntry(
                    message = message,
                    category = AndroidLogCategory.USER,
                ),
            ),
        )
    }

    private fun appendSessionLogEntries(
        title: String,
        entries: List<AndroidLogEntry>,
    ) {
        if (entries.isEmpty()) {
            return
        }
        synchronized(this) {
            sessionLog
        }?.appendSection(
            title = title,
            entries = entries,
        )
    }

    private fun resolveUsbDevice(
        usbManager: UsbManager,
        requestedDeviceName: String?,
        allowFallback: Boolean = true,
    ): UsbDevice? {
        val devices = usbManager.deviceList.values.sortedBy { it.deviceName }
        val preferredByName =
            requestedDeviceName?.let { name ->
                devices.firstOrNull { device ->
                    device.deviceName == name &&
                        usbManager.hasPermission(device) &&
                        AndroidUsbTransport.hasSupportedDriver(usbManager, device)
                }
            }
        if (preferredByName != null) {
            return preferredByName
        }
        if (requestedDeviceName != null && !allowFallback) {
            return null
        }

        return devices.firstOrNull { device ->
            usbManager.hasPermission(device) && AndroidUsbTransport.hasSupportedDriver(usbManager, device)
        }
    }

    private fun resolveRequestedTargetLocked(
        requestedTarget: AndroidConnectionTarget?,
        requestedDeviceName: String?,
    ): AndroidConnectionTarget? {
        val loadedUsbTarget = latestLoadedTarget as? AndroidConnectionTarget.Usb
        return requestedTarget
            ?: requestedDeviceName?.let { deviceName ->
                loadedUsbTarget
                    ?.takeIf { it.deviceName == deviceName }
                    ?: AndroidConnectionTarget.Usb(deviceName)
            }
            ?: latestLoadedTarget
    }

    private fun rememberLoadedTargetLocked(target: AndroidConnectionTarget) {
        latestLoadedTarget = target
        latestLoadedDeviceName = (target as? AndroidConnectionTarget.Usb)?.deviceName
    }

    private fun resolveTransport(
        context: Context,
        requestedDeviceName: String?,
        requestedTarget: AndroidConnectionTarget?,
        allowUsbAutoDetect: Boolean,
    ): ResolvedTransport? {
        val desiredTarget =
            synchronized(this) {
                resolveRequestedTargetLocked(
                    requestedTarget = requestedTarget,
                    requestedDeviceName = requestedDeviceName,
                )
            }

        return when (desiredTarget) {
            is AndroidConnectionTarget.DirectSerial ->
                ResolvedTransport(
                    target = desiredTarget,
                    transport = AndroidDirectSerialTransport(path = desiredTarget.path),
                )
            is AndroidConnectionTarget.Usb -> {
                val usbManager = context.applicationContext.getSystemService(UsbManager::class.java)
                val usbDevice =
                    resolveUsbDevice(
                        usbManager = usbManager,
                        requestedDeviceName = desiredTarget.deviceName,
                        allowFallback = allowUsbAutoDetect,
                    ) ?: return null
                ResolvedTransport(
                    target = AndroidConnectionTarget.Usb(usbDevice.deviceName, desiredTarget.baudRate),
                    transport = androidUsbTransport(usbManager, usbDevice, desiredTarget.baudRate),
                )
            }
            null -> {
                if (!allowUsbAutoDetect) {
                    return null
                }
                val usbManager = context.applicationContext.getSystemService(UsbManager::class.java)
                val usbDevice = resolveUsbDevice(usbManager, requestedDeviceName = null) ?: return null
                ResolvedTransport(
                    target = AndroidConnectionTarget.Usb(usbDevice.deviceName),
                    transport = androidUsbTransport(usbManager, usbDevice, signalSlingerAppBaudRate),
                )
            }
        }
    }

    private fun androidUsbTransport(
        usbManager: UsbManager,
        usbDevice: UsbDevice,
        baudRate: Int,
    ): AndroidUsbTransport {
        return if (baudRate == arduconAppBaudRate) {
            AndroidUsbTransport(
                usbManager = usbManager,
                usbDevice = usbDevice,
                baudRate = baudRate,
                lineTerminator = "\r",
                wakePreamble = "",
            )
        } else {
            AndroidUsbTransport(
                usbManager = usbManager,
                usbDevice = usbDevice,
                baudRate = baudRate,
            )
        }
    }

    private fun loadedSignalSlingerIdentityLocked(): LoadedSignalSlingerIdentity? {
        val snapshot = latestSessionViewState?.state?.snapshot ?: return null
        if (!snapshot.info.productName.equals("SignalSlinger", ignoreCase = true)) {
            return null
        }
        val target = latestLoadedTarget ?: return null
        return LoadedSignalSlingerIdentity(target, snapshot.info.deviceIdentityObservation())
    }

    private fun logIdentityProbeFailure(failure: DeviceIdentityCheckException) {
        appendSessionLogEntries(
            title = "Device Identity Check",
            entries =
                buildList {
                    add(
                        AndroidLogEntry(
                            failure.message ?: failure.toString(),
                            AndroidLogCategory.APP,
                        ),
                    )
                    addAll(
                        failure.result.traceEntries.map { trace ->
                            AndroidLogEntry(
                                "${trace.direction.label}(identity check) ${trace.payload}",
                                AndroidLogCategory.SERIAL,
                                trace.timestampMs,
                            )
                        },
                    )
                },
        )
    }

    private fun scheduleConnectedSignalSlingerReload(
        context: Context,
        target: AndroidConnectionTarget,
        expected: DeviceIdentityObservation,
        observed: DeviceIdentityObservation,
    ) {
        val shouldReload =
            synchronized(this) {
                val currentIdentity = loadedSignalSlingerIdentityLocked()
                if (
                    connectedDeviceIdentityReloadInProgress ||
                    currentIdentity?.observation != expected ||
                    currentIdentity.target != target
                ) {
                    false
                } else {
                    connectedDeviceIdentityReloadInProgress = true
                    statusText = "Reloading SignalSlinger settings..."
                    statusIsError = false
                    true
                }
            }
        if (!shouldReload) {
            return
        }

        logAppEvent(
            title = "device-change",
            lines = listOf(
                observed.reloadReason(expected, target.label),
                "Discarding cached settings, reloading the attached device, and checking its firmware.",
            ),
        )
        notifyListeners()
        mainHandler.post {
            runProbe(
                context = context.applicationContext,
                requestedTargets = listOf(target),
                replacementIdentity = observed,
                source = "identity-change",
                failureStatusText = "Settings could not be reloaded. Select Reload Device Data to try again.",
                failureStatusIsError = true,
            ) { reload ->
                synchronized(this) {
                    connectedDeviceIdentityReloadInProgress = false
                    if (reload.isSuccess) statusText = "Settings reloaded. Review them before applying your edit."
                }
                notifyListeners()
            }
        }
    }

    private fun <T> runWithResolvedTransport(
        context: Context,
        requestedDeviceName: String?,
        requestedTarget: AndroidConnectionTarget?,
        allowUsbAutoDetect: Boolean,
        missingMessage: String,
        operationSnapshot: DeviceSnapshot?,
        eventChange: Boolean = false,
        block: (AndroidConnectionTarget, DeviceTransport) -> T,
    ): Result<T> {
        val resolvedTransport =
            resolveTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = requestedTarget,
                allowUsbAutoDetect = allowUsbAutoDetect,
            ) ?: return Result.failure(IllegalStateException(missingMessage))

        val result = synchronized(transportLock) {
            try {
                resolvedTransport.transport.connect()
                val info = operationSnapshot?.info
                val target = resolvedTransport.target
                val transport = resolvedTransport.transport
                val value = if (info != null && info.productName.equals("SignalSlinger", ignoreCase = true)) {
                    // Use the snapshot captured by the caller, even if a reload finished while this edit waited.
                    val loadedTarget = synchronized(this) {
                        check(!connectedDeviceIdentityReloadInProgress && !replacementReloadNeedsReview) {
                            "Wait for the attached device to finish loading before making changes."
                        }
                        latestLoadedTarget
                    }
                    check(loadedTarget != null && androidTargetsShareSignalSlingerSerialLink(loadedTarget, target, signalSlingerAppBaudRate)) {
                        "The connection changed. Select Find Device and review the settings before trying again."
                    }
                    DeviceSessionController.withVerifiedDevice(transport, info.deviceIdentityObservation(), target.label, eventChange) {
                        block(target, transport)
                    }
                } else {
                    block(target, transport)
                }
                Result.success(value)
            } catch (error: Throwable) {
                Result.failure(error)
            } finally {
                resolvedTransport.transport.disconnect()
            }
        }
        val failure = result.exceptionOrNull()
        if (failure is DeviceIdentityCheckException) {
            logIdentityProbeFailure(failure)
            if (failure.decision == DeviceIdentityDecision.RELOAD_AND_CANCEL) {
                scheduleConnectedSignalSlingerReload(context, resolvedTransport.target, failure.expected, failure.result.observation)
            }
        }
        return result
    }

    private fun buildSyncTraceEntries(result: TimeSyncOperationResult): List<SerialTraceEntry> {
        val traceEntries = mutableListOf<SerialTraceEntry>()
        result.attempts.forEach { attempt ->
            traceEntries += attempt.submitResult.submitTraceEntries
            traceEntries += attempt.submitResult.readbackTraceEntries
            attempt.verificationSamples.forEach { sample ->
                val sentAtMs = sample.sentAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                val receivedAtMs = sample.receivedAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                traceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, sample.command)
                traceEntries += sample.responseLines.map { line ->
                    SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                }
            }
        }
        return traceEntries
    }

    private fun clearFirmwareCloneBufferedFragments(transport: DeviceTransport) {
        if (transport is AndroidUsbTransport) {
            transport.clearBufferedInputFragments()
        }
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

    private fun applyPendingBootloaderVersion(result: DeviceLoadResult): DeviceLoadResult {
        val pending = pendingBootloaderVersion ?: return result
        val state = result.state
        val snapshot = state.snapshot ?: return result
        val info = snapshot.info
        val loadedVersion = info.softwareVersion.orEmpty().trim()
        val loadedHardware = info.hardwareBuild.orEmpty().trim()
        if (
            loadedVersion != pending.firmwareVersion ||
            !SignalSlingerFirmwareUpdate.hardwareMatchesBoard(loadedHardware, pending.board)
        ) {
            return result
        }

        pendingBootloaderVersion = null
        val updatedSnapshot = snapshot.copy(
            info = info.copy(
                bootloaderVersion = info.bootloaderVersion ?: pending.bootloaderVersion,
                bootloaderProtocolVersion = info.bootloaderProtocolVersion ?: pending.bootloaderProtocolVersion,
            ),
        )
        return result.copy(
            state = state.copy(snapshot = updatedSnapshot),
        )
    }

    private fun postLoadClockSample(
        transport: DeviceTransport,
        result: DeviceLoadResult,
    ): Pair<DeviceLoadResult, ClockDisplayAnchor>? {
        val loadedSnapshot = result.state.snapshot ?: return null
        if (!loadedSnapshot.capabilities.supportsScheduling) {
            return null
        }
        if (!loadedSnapshot.hasWallClockTimeSet()) {
            return null
        }

        Thread.sleep(80L)
        val samples = observeClockPhaseSamples(transport = transport, maxSamples = 4)
        synchronized(this) {
            cachedManualWriteDelayMillis = estimateManualWriteDelayMillis(samples)
        }
        var updatedState = result.state
        samples.forEach { sample ->
            updatedState = DeviceSessionWorkflow.ingestReportLines(updatedState, sample.responseLines)
        }
        val phaseSamples =
            samples.map { sample ->
                ClockPhaseSample(
                    midpointAt = sample.midpointAt,
                    reportedTimeCompact = sample.reportedTimeCompact,
                )
            }
        val phaseErrorMillis =
            JvmTimeSupport.estimateClockPhaseErrorMillisWithCoarseFallback(phaseSamples)
        val latestSample = samples.lastOrNull()
        return DeviceLoadResult(
            state = updatedState,
            commandsSent = samples.map { it.command },
            linesReceived = samples.flatMap { it.responseLines },
            traceEntries =
                buildList {
                    samples.forEach { sample ->
                        val sentAtMs = sample.sentAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val receivedAtMs = sample.receivedAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        add(SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, sample.command))
                        addAll(sample.responseLines.map { line -> SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line) })
                    }
                },
        ) to ClockDisplayAnchor(
            currentTimeCompact = latestSample?.reportedTimeCompact,
            referenceTime = latestSample?.midpointAt,
            phaseErrorMillis = phaseErrorMillis,
        )
    }

    private fun sampleClockReadLatency(
        transport: DeviceTransport,
        sampleCount: Int,
    ): List<ClockReadSample> {
        return buildList {
            repeat(sampleCount) { index ->
                add(readClockSample(transport))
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
        return (JvmTimeSupport.medianMillis(samples.map { it.roundTripMillis }) / 2).coerceAtLeast(0L)
    }

    private fun performAlignedTimeSync(
        transport: DeviceTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
    ): TimeSyncOperationResult {
        val latencySamples = sampleClockReadLatency(transport, sampleCount = syncLatencySampleCount)
        var oneWayDelayMillis = JvmTimeSupport.medianMillis(latencySamples.map { it.roundTripMillis }) / 2
        var workingState = state
        var workingSnapshot = snapshot
        var bestAttempt: SyncAttempt? = null
        val attempts = mutableListOf<SyncAttempt>()
        var syncComplete = false

        repeat(syncMaxAttempts) {
            if (syncComplete) {
                return@repeat
            }
            val syncTargetTime = JvmTimeSupport.nextSyncTargetTime(
                minimumLeadMillis = maxOf(1_500L, oneWayDelayMillis + 400L),
            )
            val attempt =
                performSyncAttempt(
                    transport = transport,
                    state = workingState,
                    snapshot = workingSnapshot,
                    targetTime = syncTargetTime,
                    dispatchTime = syncTargetTime,
                    estimatedOneWayDelayMillis = oneWayDelayMillis.coerceIn(20L, 750L),
                )
            attempts += attempt
            workingState = attempt.state
            workingSnapshot = requireNotNull(attempt.state.snapshot)
            bestAttempt = chooseBetterSyncAttempt(bestAttempt, attempt)

            val phaseErrorMillis = attempt.phaseErrorMillis ?: run {
                syncComplete = true
                return@repeat
            }
            if (abs(phaseErrorMillis) <= CLOCK_PHASE_WARNING_THRESHOLD_MILLIS) {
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
            succeeded = finalAttempt.phaseErrorMillis?.let { abs(it) <= CLOCK_PHASE_WARNING_THRESHOLD_MILLIS } ?: true,
        )
    }

    private fun performSyncAttempt(
        transport: DeviceTransport,
        state: DeviceSessionState,
        snapshot: DeviceSnapshot,
        targetTime: LocalDateTime,
        dispatchTime: LocalDateTime,
        estimatedOneWayDelayMillis: Long,
    ): SyncAttempt {
        waitForSyncTargetDispatch(dispatchTime, estimatedOneWayDelayMillis)
        val editable = requireNotNull(state.editableSettings ?: snapshot.let { com.openardf.serialslinger.model.EditableDeviceSettings.fromDeviceSettings(it.settings) })
        val syncTimeCompact = JvmTimeSupport.formatCompactTimestamp(targetTime)
        val submitResult =
            DeviceSessionController.submitEdits(
                state = state,
                editedSettings =
                    editable.copy(
                        currentTimeCompact =
                            SettingsField(
                                "currentTimeCompact",
                                "Current Time",
                                snapshot.settings.currentTimeCompact,
                                syncTimeCompact,
                            ),
                    ),
                transport = transport,
                allowFullReloadVerification = false,
            )
        var nextState = submitResult.state
        val verificationSamples = observeClockPhaseSamples(transport, maxSamples = syncVerificationSampleMax)
        verificationSamples.forEach { sample ->
            nextState = DeviceSessionWorkflow.ingestReportLines(nextState, sample.responseLines)
        }
        val phaseErrorMillis =
            JvmTimeSupport.estimateClockPhaseErrorMillis(
                verificationSamples.map { sample ->
                    ClockPhaseSample(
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
        transport: DeviceTransport,
        maxSamples: Int = syncVerificationSampleMax,
    ): List<ClockReadSample> {
        val samples = mutableListOf<ClockReadSample>()
        repeat(maxSamples) { index ->
            val sample = readClockSample(transport)
            samples += sample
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
        transport: DeviceTransport,
        command: String = "CLK T",
    ): ClockReadSample {
        val sentAt = LocalDateTime.now()
        transport.sendCommands(listOf(command))
        val responseLines = transport.readAvailableLines()
        val receivedAt = LocalDateTime.now()
        val reportedTimeCompact =
            responseLines
                .mapNotNull { line -> com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec.parseReportLine(line)?.settingsPatch?.currentTimeCompact }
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
        return line.trim().startsWith("* Time:", ignoreCase = true)
    }

    private fun chooseBetterSyncAttempt(
        currentBest: SyncAttempt?,
        candidate: SyncAttempt,
    ): SyncAttempt {
        if (currentBest == null) {
            return candidate
        }
        val currentScore = abs(currentBest.phaseErrorMillis ?: Long.MAX_VALUE / 4)
        val candidateScore = abs(candidate.phaseErrorMillis ?: Long.MAX_VALUE / 4)
        return if (candidateScore <= currentScore) candidate else currentBest
    }

    private fun waitForSyncTargetDispatch(
        targetTime: LocalDateTime,
        estimatedOneWayDelayMillis: Long,
    ) {
        val dispatchMoment = targetTime.minus(Duration.ofMillis(estimatedOneWayDelayMillis))
        while (true) {
            val remaining = Duration.between(LocalDateTime.now(), dispatchMoment).toMillis()
            if (remaining <= 0) {
                return
            }
            Thread.sleep(minOf(remaining, 5L))
        }
    }

    private fun renderProbeSummary(result: DeviceLoadResult): String {
        val snapshot = result.state.snapshot
        val productName = snapshot?.info?.productName?.ifBlank { null }
        val stationId = snapshot?.settings?.stationId?.ifBlank { null }
        return buildString {
            appendLine("Probe succeeded.")
            appendLine("Commands sent: ${result.commandsSent.size}")
            appendLine("Response lines: ${result.linesReceived.size}")
            appendLine("Software version: ${snapshot?.info?.softwareVersion ?: "<unknown>"}")
            productName?.let { appendLine("Product name: $it") }
            stationId?.let { appendLine("Station ID: $it") }
            if (result.linesReceived.isNotEmpty()) {
                appendLine("First lines:")
                result.linesReceived.take(8).forEach { line ->
                    appendLine(line)
                }
            }
        }.trim()
    }

    private fun renderRelativeScheduleSubmitSummary(
        statusPrefix: String,
        result: RelativeScheduleSubmitResult,
        additionalLines: List<String> = emptyList(),
    ): String {
        return buildString {
            result.state.snapshot?.settings?.let { settings ->
                SchedulePresentation.scheduleLines(settings).forEach { appendLine(it) }
            }
            appendLine("$statusPrefix submitted.")
            appendLine("Commands sent: ${result.commandsSent.size}")
            result.commandsSent.forEach { command ->
                appendLine("TX $command")
            }
            appendLine("Immediate response lines: ${result.responseLines.size}")
            appendLine("Reload commands sent: ${result.reloadResult.commandsSent.size}")
            appendLine("Reload response lines: ${result.reloadResult.linesReceived.size}")
            if (additionalLines.isNotEmpty()) {
                appendLine()
                appendLine("Observed coupled changes")
                additionalLines.forEach { line ->
                    appendLine(line)
                }
            }
        }.trim()
    }

    private fun renderChampionshipSettingsSubmitSummary(result: ChampionshipSettingsSubmitResult): String {
        return buildString {
            appendLine("Championships settings submitted.")
            appendLine("Commands sent: ${result.commandsSent.size}")
            result.commandsSent.forEach { command ->
                appendLine("TX $command")
            }
            appendLine("Immediate response lines: ${result.responseLines.size}")
            appendLine("Reload commands sent: ${result.reloadResult.commandsSent.size}")
            appendLine("Reload response lines: ${result.reloadResult.linesReceived.size}")
        }.trim()
    }

    private fun renderCloneSubmitSummary(result: CloneSubmitResult): String {
        return buildString {
            appendLine("Clone submitted to attached device.")
            appendLine("Clone protocol: ${result.cloneProtocol}")
            result.firmwareCloneChecksum?.let { checksum ->
                appendLine("Firmware clone checksum: $checksum")
            }
            appendLine("Write commands sent: ${result.writeCommandCount}")
            appendLine("Write response lines: ${result.writeResponseLineCount}")
            appendLine("Reload commands sent: ${result.refreshCommandCount}")
            appendLine("Reload response lines: ${result.refreshResponseLineCount}")
            result.clockReadback.summaryLines.forEach { appendLine(it) }
            result.possibleNewDeviceReasons.forEach { reason ->
                appendLine("Possible new device detected due to $reason.")
            }
        }.trim()
    }

    private fun summarizeScheduleImpact(
        before: DeviceSettings,
        after: DeviceSettings?,
        primaryField: SettingKey,
    ): ScheduleImpactSummary {
        if (after == null) {
            return ScheduleImpactSummary(emptyList(), null, null)
        }

        val summaryLines = mutableListOf<String>()
        var statusText: String? = null
        var noticeText: String? = null

        if (before.daysToRun != after.daysToRun && primaryField != SettingKey.DAYS_TO_RUN) {
            summaryLines += "Days To Run changed from ${before.daysToRun} to ${after.daysToRun}."
            if ((primaryField == SettingKey.START_TIME || primaryField == SettingKey.FINISH_TIME) && after.daysToRun == 1) {
                summaryLines += "SignalSlinger reset Days To Run to 1 after this schedule change."
                noticeText = "SignalSlinger reset Days To Run to 1. Submit Days To Run again after changing Start Time or Finish Time."
                statusText =
                    when (primaryField) {
                        SettingKey.START_TIME -> "Start Time updated. Days To Run reset to 1."
                        SettingKey.FINISH_TIME -> "Finish Time updated. Days To Run reset to 1."
                    }
            }
        }

        if (primaryField != SettingKey.START_TIME && before.startTimeCompact != after.startTimeCompact) {
            summaryLines += "Start Time changed from ${before.startTimeCompact ?: "<not set>"} to ${after.startTimeCompact ?: "<not set>"}."
        }

        if (primaryField != SettingKey.FINISH_TIME && before.finishTimeCompact != after.finishTimeCompact) {
            summaryLines += "Finish Time changed from ${before.finishTimeCompact ?: "<not set>"} to ${after.finishTimeCompact ?: "<not set>"}."
        }

        return ScheduleImpactSummary(summaryLines = summaryLines, statusText = statusText, noticeText = noticeText)
    }

    private fun formatFrequencyInput(frequencyHz: Long?): String {
        return frequencyHz?.let(FrequencySupport::formatFrequencyMhz).orEmpty()
    }

    private fun formatDateTimeInput(compactTimestamp: String?): String {
        return JvmTimeSupport.formatCompactTimestamp(compactTimestamp)
    }

    private fun validateDefaultEventLengthMinutes(minutes: Int): Int {
        require(minutes in 10..(24 * 60)) {
            "Default Event Length must be between 10 minutes and 24 hours."
        }
        return minutes
    }

    private fun updateDeviceTimeOffset(
        currentTimeCompact: String?,
        referenceTime: LocalDateTime = LocalDateTime.now(),
    ) {
        val deviceTime = currentTimeCompact?.let(JvmTimeSupport::normalizeCurrentTimeCompactForDisplay)?.let(JvmTimeSupport::parseCompactTimestamp)
        deviceTimeOffset = deviceTime?.let { Duration.between(referenceTime, it) }
    }

    private fun applyClockDisplayAnchor(
        currentTimeCompact: String?,
        phaseErrorMillis: Long? = null,
        referenceTime: LocalDateTime = LocalDateTime.now(),
    ) {
        lastClockPhaseErrorMillis = phaseErrorMillis
        deviceTimeOffset = phaseErrorMillis?.let { Duration.ofMillis(-it) }
        if (deviceTimeOffset == null) {
            updateDeviceTimeOffset(currentTimeCompact = currentTimeCompact, referenceTime = referenceTime)
        }
    }

    private fun applySnapshotDrafts(
        snapshot: DeviceSnapshot?,
        refreshClockDisplayAnchor: Boolean = true,
    ) {
        applyPrimarySettingDrafts(snapshot)
        draftCurrentTime = formatDateTimeInput(snapshot?.settings?.currentTimeCompact)
        draftStartTime = formatDateTimeInput(snapshot?.settings?.startTimeCompact)
        draftFinishTime = formatDateTimeInput(snapshot?.settings?.finishTimeCompact)
        draftDaysToRun = snapshot?.settings?.daysToRun?.toString().orEmpty()
        if (refreshClockDisplayAnchor) {
            applyClockDisplayAnchor(snapshot?.settings?.currentTimeCompact)
        }
    }

    private fun applyPrimarySettingDrafts(snapshot: DeviceSnapshot?) {
        draftStationId = snapshot?.settings?.stationId.orEmpty()
        draftEventType = snapshot?.settings?.eventType?.name.orEmpty()
        draftFoxRole = formatSnapshotFoxRole(snapshot)
        draftIdSpeedWpm = snapshot?.settings?.idCodeSpeedWpm?.toString().orEmpty()
        draftPatternText = snapshot?.settings?.patternText.orEmpty()
        draftPatternSpeedWpm = snapshot?.settings?.patternCodeSpeedWpm?.toString().orEmpty()
        draftCurrentFrequency = formatFrequencyInput(snapshot?.settings?.defaultFrequencyHz)
    }

    /**
     * Apply every DeviceSubmitResult through the same verification policy.
     * Failed verification may refresh the UI from same-device readback, but can
     * never update clone-template state or be reported as a successful command.
     */
    private fun applySubmissionResultLocked(
        operationResult: Result<DeviceSubmitResult>,
        expectedSnapshot: DeviceSnapshot?,
        resolvedTarget: AndroidConnectionTarget?,
        settingLabel: String,
        updateCloneTemplate: Boolean,
        refreshAllDrafts: Boolean,
        noChangeStatusText: String = "$settingLabel already matched the requested value.",
        verifiedStatusText: String = "$settingLabel updated and verified.",
        submitFailedStatusText: String = "$settingLabel update failed.",
        noChangeProbeSummary: String = "Latest load remains available above. $settingLabel already matched the requested value.",
        verifiedProbeSummary: String = "Latest load remains available above. $settingLabel submission completed.",
        additionalSuccessSummaryLines: List<String> = emptyList(),
    ): AndroidSubmissionResult {
        if (operationResult.exceptionOrNull() is ScheduleDeclined) {
            applySnapshotDrafts(latestSessionViewState?.state?.snapshot, refreshClockDisplayAnchor = false)
            statusText = "Schedule change cancelled."
            latestSubmitSummary = statusText
            statusIsError = false
            return AndroidSubmissionResult(
                disposition = AndroidSubmissionDisposition.NO_CHANGE, viewState = null,
                submitSummary = statusText, probeSummary = null, statusText = statusText,
                statusIsError = false, commandSucceeded = false, callbackResult = operationResult,
                canUpdateCloneTemplate = false, traceEntries = emptyList(),
            )
        }
        val handled = AndroidSubmissionResultHandler.handle(
            expectedDevice = expectedSnapshot?.info,
            operationResult = operationResult,
            settingLabel = settingLabel,
            noChangeStatusText = noChangeStatusText,
            verifiedStatusText = verifiedStatusText,
            submitFailedStatusText = submitFailedStatusText,
            noChangeProbeSummary = noChangeProbeSummary,
            verifiedProbeSummary = verifiedProbeSummary,
            additionalSuccessSummaryLines = additionalSuccessSummaryLines,
        )
        handled.viewState?.let { viewState ->
            latestSessionViewState = viewState
            resolvedTarget?.let(::rememberLoadedTargetLocked)
            if (refreshAllDrafts) {
                applySnapshotDrafts(viewState.state.snapshot, refreshClockDisplayAnchor = false)
            } else {
                applyPrimarySettingDrafts(viewState.state.snapshot)
            }
        }
        if (handled.canUpdateCloneTemplate && updateCloneTemplate) {
            rememberCloneTemplateTimedEventFieldsFrom(handled.viewState?.state?.snapshot)
        }
        latestSubmitSummary = handled.submitSummary
        handled.probeSummary?.let { latestProbeSummary = it }
        statusText = handled.statusText
        statusIsError = handled.statusIsError
        return handled
    }

    private fun formatSnapshotFoxRole(snapshot: DeviceSnapshot?): String {
        val settings = snapshot?.settings ?: return ""
        return EventProfileSupport.arduconFoxRoleForDesignator(settings.arduconFoxRoleCode)?.roleName
            ?: settings.foxRole?.uiLabel
            ?: ""
    }

    private fun possibleNewDeviceReasons(
        previousSnapshot: DeviceSnapshot?,
        loadedSnapshot: DeviceSnapshot?,
        previousPhaseErrorMillis: Long?,
        loadedPhaseErrorMillis: Long?,
    ): List<String> {
        previousSnapshot ?: return emptyList()
        loadedSnapshot ?: return emptyList()
        return buildList {
            if (previousSnapshot.info != loadedSnapshot.info) {
                add("device info changed")
            }
            if (previousSnapshot.capabilities != loadedSnapshot.capabilities) {
                add("device capabilities changed")
            }
            if (previousSnapshot.settings.copy(currentTimeCompact = null) != loadedSnapshot.settings.copy(currentTimeCompact = null)) {
                add("device settings changed other than Device Time")
            }
            val previousClockValid = previousSnapshot.hasValidWallClockTime()
            val loadedClockValid = loadedSnapshot.hasValidWallClockTime()
            if (previousClockValid != loadedClockValid) {
                add(
                    "wall clock validity changed from " +
                        "${if (previousClockValid) "valid" else "invalid"} to ${if (loadedClockValid) "valid" else "invalid"}",
                )
            }

            if (previousPhaseErrorMillis != null && loadedPhaseErrorMillis != null) {
                val phaseShiftMillis = loadedPhaseErrorMillis - previousPhaseErrorMillis
                if (abs(phaseShiftMillis) > POSSIBLE_NEW_DEVICE_PHASE_SHIFT_THRESHOLD_MILLIS) {
                    add(
                        "clock phase changed by ${JvmTimeSupport.formatSignedDurationMillis(phaseShiftMillis)} " +
                            "(previous ${JvmTimeSupport.formatSignedDurationMillis(previousPhaseErrorMillis)}, " +
                            "now ${JvmTimeSupport.formatSignedDurationMillis(loadedPhaseErrorMillis)})",
                    )
                }
            }
        }
    }

    private fun DeviceSnapshot.hasValidWallClockTime(): Boolean {
        return JvmTimeSupport.normalizeCurrentTimeCompactForDisplay(settings.currentTimeCompact) != null
    }

    private fun rememberCloneTemplateTimedEventFieldsFrom(sourceSnapshot: DeviceSnapshot?) {
        if (sourceSnapshot == null || cloneTemplateTimedEventEditsLocked) {
            return
        }
        val existingTemplate = cloneTemplateSettings ?: return
        val sourceSettings = sourceSnapshot.settings
        cloneTemplateSettings =
            existingTemplate.copy(
                stationId = sourceSettings.stationId,
                eventType = sourceSettings.eventType,
                idCodeSpeedWpm = sourceSettings.idCodeSpeedWpm,
                patternCodeSpeedWpm = sourceSettings.patternCodeSpeedWpm,
                currentTimeCompact = sourceSettings.currentTimeCompact,
                startTimeCompact = sourceSettings.startTimeCompact,
                finishTimeCompact = sourceSettings.finishTimeCompact,
                daysToRun = sourceSettings.daysToRun,
                lowFrequencyHz = sourceSettings.lowFrequencyHz,
                mediumFrequencyHz = sourceSettings.mediumFrequencyHz,
                highFrequencyHz = sourceSettings.highFrequencyHz,
                beaconFrequencyHz = sourceSettings.beaconFrequencyHz,
                amToneFrequency = sourceSettings.amToneFrequency,
            )
        cloneTemplateSourceDeviceUniqueId = sourceSnapshot.info.deviceUniqueId
        cloneTemplateMemory.sourceProduct = sourceSnapshot.info.productName
        cloneTemplateDaysRemaining = sourceSnapshot.status.daysRemaining
    }

    private fun editableSettingsWithTimedEventDefaultFrequencies(
        editableSettings: EditableDeviceSettings,
        defaults: TimedEventDefaultFrequencies,
    ): EditableDeviceSettings {
        val sanitizedDefaults = FrequencySupport.sanitizeTimedEventDefaultFrequencies(defaults)
        return editableSettings.copy(
            lowFrequencyHz = editableSettings.lowFrequencyHz.copy(editedValue = sanitizedDefaults.frequency1Hz),
            mediumFrequencyHz = editableSettings.mediumFrequencyHz.copy(editedValue = sanitizedDefaults.frequency2Hz),
            highFrequencyHz = editableSettings.highFrequencyHz.copy(editedValue = sanitizedDefaults.frequency3Hz),
            beaconFrequencyHz = editableSettings.beaconFrequencyHz.copy(editedValue = sanitizedDefaults.frequencyBHz),
        )
    }

    private fun noOpSubmitResult(state: DeviceSessionState): DeviceSubmitResult {
        val snapshot = requireNotNull(state.snapshot) {
            "A loaded SignalSlinger snapshot is required for a no-op submit."
        }
        return DeviceSubmitResult(
            state = state.copy(
                editableSettings = com.openardf.serialslinger.model.EditableDeviceSettings.fromDeviceSettings(snapshot.settings),
                pendingSubmitCommands = emptyList(),
            ),
            commandsSent = emptyList(),
            linesReceived = emptyList(),
            readbackCommandsSent = emptyList(),
            readbackLinesReceived = emptyList(),
            verifications = emptyList(),
            submitTraceEntries = emptyList(),
            readbackTraceEntries = emptyList(),
        )
    }

    private fun runArduconEditableSettingSubmit(
        context: Context,
        requestedDeviceName: String?,
        source: String,
        commandName: String,
        settingLabel: String,
        capabilitySupported: DeviceCapabilities.() -> Boolean,
        alreadyMatches: (DeviceSettings) -> Boolean,
        editSettings: (EditableDeviceSettings) -> EditableDeviceSettings,
        updateCloneTemplate: Boolean,
        onComplete: ((Result<DeviceSubmitResult>) -> Unit)?,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val editableSettings = sessionState?.editableSettings
        if (sessionState == null || snapshot == null || editableSettings == null) {
            val error = IllegalStateException("Load an Arducon snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "$settingLabel update failed."
                statusIsError = true
            }
            emitCommandLog(commandName, source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        if (!snapshot.capabilities.capabilitySupported()) {
            val error = IllegalStateException("$settingLabel is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "$settingLabel update failed."
                statusIsError = true
            }
            emitCommandLog(commandName, source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting $settingLabel update..."
            statusText = "Submitting $settingLabel update..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-${commandName}-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result =
                if (alreadyMatches(snapshot.settings)) {
                    Result.success(noOpSubmitResult(sessionState))
                } else {
                    runWithResolvedTransport(
                        context = context,
                        requestedDeviceName = requestedDeviceName,
                        requestedTarget = null,
                        allowUsbAutoDetect = false,
                        missingMessage = "Device is no longer connected.",
                        operationSnapshot = sessionState.snapshot,
                    ) { target, transport ->
                        resolvedTarget = target
                        DeviceSessionController.submitEdits(
                            sessionState,
                            editSettings(editableSettings),
                            transport,
                        )
                    }
                }

            val handled = synchronized(this) {
                applySubmissionResultLocked(
                    operationResult = result,
                    expectedSnapshot = snapshot,
                    resolvedTarget = resolvedTarget,
                    settingLabel = settingLabel,
                    updateCloneTemplate = updateCloneTemplate,
                    refreshAllDrafts = true,
                )
            }

            emitCommandLog(
                command = commandName,
                source = source,
                success = handled.commandSucceeded,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = handled.traceEntries,
            )
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(handled.callbackResult) } }
        }
    }

    private fun runRelativeScheduleSubmit(
        context: Context,
        commands: List<String>,
        primaryField: SettingKey,
        requestedDaysToRun: Int? = null,
        statusPrefix: String,
        requestedDeviceName: String? = null,
        source: String = "ui",
        onComplete: ((Result<DeviceLoadResult>) -> Unit)? = null,
    ) {
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        val snapshot = sessionState?.snapshot
        val commandLogLabel =
            commands.joinToString(separator = "_") { command ->
                command.lowercase().replace(' ', '-')
            }
        if (sessionState == null || snapshot == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before submitting changes.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "$statusPrefix failed."
                statusIsError = true
            }
            emitCommandLog(commandLogLabel, source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        if (!snapshot.capabilities.supportsScheduling) {
            val error = IllegalStateException("$statusPrefix is not supported by the loaded snapshot.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "$statusPrefix failed."
                statusIsError = true
            }
            emitCommandLog(commandLogLabel, source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Submitting $statusPrefix..."
            statusText = "Submitting $statusPrefix..."
            statusIsError = false
            markScheduleDerivedDataPendingLocked()
        }
        notifyListeners()

        thread(name = "serialslinger-android-relative-schedule-submit") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = null,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
                eventChange = true,
            ) { target, transport ->
                resolvedTarget = target
                val responseLines = mutableListOf<String>()
                val commandTraceEntries = mutableListOf<SerialTraceEntry>()
                commands.forEach { command ->
                    val sentAtMs = System.currentTimeMillis()
                    transport.sendCommands(listOf(command))
                    commandTraceEntries += SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command)
                    val commandResponseLines = transport.readAvailableLines()
                    val receivedAtMs = System.currentTimeMillis()
                    responseLines += commandResponseLines
                    commandTraceEntries += commandResponseLines.map { line ->
                        SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line)
                    }
                    val deviceError = commandResponseLines.firstOrNull { it.contains("* Err:") }
                    if (deviceError != null) {
                        throw IllegalStateException(deviceError.removePrefix("* ").trim())
                    }
                }
                var nextState = sessionState
                if (responseLines.isNotEmpty()) {
                    nextState = DeviceSessionWorkflow.ingestReportLines(nextState, responseLines)
                }
                val reloadResult = DeviceSessionController.refreshFromDevice(nextState, transport, startEditing = false)
                ScheduleSubmitSupport.requireSelectedDaysReadback(requestedDaysToRun, reloadResult.linesReceived)
                val refreshedState =
                    reloadResult.state.copy(
                        editableSettings = reloadResult.state.snapshot?.let { snapshot ->
                            EditableDeviceSettings.fromDeviceSettings(snapshot.settings)
                        },
                    )
                RelativeScheduleSubmitResult(
                    state = refreshedState,
                    commandsSent = commands,
                    responseLines = responseLines,
                    reloadResult = reloadResult,
                    traceEntries =
                        buildList {
                            addAll(commandTraceEntries)
                            addAll(reloadResult.traceEntries)
                        },
                )
            }

            synchronized(this) {
                if (result.isSuccess) {
                    val submitResult = result.getOrThrow()
                    val scheduleImpact = summarizeScheduleImpact(snapshot.settings, submitResult.state.snapshot?.settings, primaryField)
                    latestSessionViewState = AndroidSessionViewState(
                        state = submitResult.state,
                        traceEntries = submitResult.traceEntries,
                    )
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    rememberCloneTemplateTimedEventFieldsFrom(submitResult.state.snapshot)
                    applySnapshotDrafts(submitResult.state.snapshot, refreshClockDisplayAnchor = false)
                    timeWorkflowNotice = scheduleImpact.noticeText
                    clearScheduleDerivedDataPendingLocked()
                    latestSubmitSummary = renderRelativeScheduleSubmitSummary(statusPrefix, submitResult, scheduleImpact.summaryLines)
                    latestProbeSummary = "Latest load remains available above. $statusPrefix completed."
                    statusText = scheduleImpact.statusText ?: "$statusPrefix updated and reloaded."
                    statusIsError = false
                } else {
                    latestSubmitSummary = buildString {
                        appendLine("Submit failed.")
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = "$statusPrefix failed."
                    statusIsError = true
                    clearScheduleDerivedDataPendingLocked()
                }
            }

            emitCommandLog(
                command = commandLogLabel,
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = result.getOrNull()?.traceEntries ?: emptyList(),
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(result.fold(onSuccess = { Result.success(it.reloadResult) }, onFailure = { Result.failure(it) }))
                }
            }
        }
    }

    fun runRawCommand(
        context: Context,
        commandInput: String,
        requestedDeviceName: String? = null,
        requestedTarget: AndroidConnectionTarget? = null,
        source: String = "ui",
        onComplete: ((Result<List<String>>) -> Unit)? = null,
    ) {
        val command = commandInput.trim()
        val sessionState = synchronized(this) { latestSessionViewState?.state }
        if (command.isBlank()) {
            val error = IllegalArgumentException("Enter a command to send.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Raw command failed."
                statusIsError = true
            }
            emitCommandLog("raw-command", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }
        if (sessionState == null) {
            val error = IllegalStateException("Load a SignalSlinger snapshot before sending a command.")
            synchronized(this) {
                latestSubmitSummary = "Submit failed.\n${error.message}"
                statusText = "Raw command failed."
                statusIsError = true
            }
            emitCommandLog("raw-command", source, success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post { callback(Result.failure(error)) }
            }
            return
        }

        synchronized(this) {
            latestSubmitSummary = "Sending raw command..."
            statusText = "Sending raw command..."
            statusIsError = false
        }
        notifyListeners()

        thread(name = "serialslinger-android-raw-command") {
            var resolvedTarget: AndroidConnectionTarget? = null
            val result = runWithResolvedTransport(
                context = context,
                requestedDeviceName = requestedDeviceName,
                requestedTarget = requestedTarget,
                allowUsbAutoDetect = false,
                missingMessage = "SignalSlinger is no longer connected.",
                operationSnapshot = sessionState.snapshot,
            ) { target, transport ->
                resolvedTarget = target
                val sentAtMs = System.currentTimeMillis()
                transport.sendCommands(listOf(command))
                val responseLines = transport.readAvailableLines()
                val receivedAtMs = System.currentTimeMillis()
                val deviceError = responseLines.firstOrNull { it.contains("* Err:") }
                if (deviceError != null) {
                    throw IllegalStateException(deviceError.removePrefix("* ").trim())
                }
                val nextState =
                    if (responseLines.isNotEmpty()) {
                        DeviceSessionWorkflow.ingestReportLines(sessionState, responseLines)
                    } else {
                        sessionState
                    }
                RawCommandResult(
                    state = nextState,
                    responseLines = responseLines,
                    traceEntries =
                        buildList {
                            add(SerialTraceEntry(sentAtMs, SerialTraceDirection.TX, command))
                            addAll(responseLines.map { line -> SerialTraceEntry(receivedAtMs, SerialTraceDirection.RX, line) })
                        },
                )
            }

            synchronized(this) {
                if (result.isSuccess) {
                    val commandResult = result.getOrThrow()
                    val normalizedState =
                        commandResult.state.copy(
                            editableSettings =
                                commandResult.state.snapshot?.let { snapshot ->
                                    EditableDeviceSettings.fromDeviceSettings(snapshot.settings)
                                } ?: commandResult.state.editableSettings,
                        )
                    latestSessionViewState = AndroidSessionViewState(state = normalizedState, traceEntries = commandResult.traceEntries)
                    resolvedTarget?.let(::rememberLoadedTargetLocked)
                    rememberCloneTemplateTimedEventFieldsFrom(normalizedState.snapshot)
                    applySnapshotDrafts(normalizedState.snapshot, refreshClockDisplayAnchor = false)
                    latestSubmitSummary =
                        buildString {
                            appendLine("Sent raw command.")
                            appendLine("TX $command")
                            commandResult.responseLines.forEach { line ->
                                appendLine("RX $line")
                            }
                        }.trim()
                    latestProbeSummary = "Latest load remains available above. Raw command completed."
                    statusText = "Sent raw command."
                    statusIsError = false
                } else {
                    latestSubmitSummary = buildString {
                        appendLine("Submit failed.")
                        append(result.exceptionOrNull()?.message ?: "Unknown error")
                    }.trim()
                    statusText = "Raw command failed."
                    statusIsError = true
                }
            }

            emitCommandLog(
                command = "raw-command",
                source = source,
                success = result.isSuccess,
                summary = synchronized(this) { latestSubmitSummary },
                traceEntries = result.getOrNull()?.traceEntries.orEmpty(),
            )
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(result.fold(onSuccess = { Result.success(it.responseLines) }, onFailure = { Result.failure(it) }))
                }
            }
        }
    }

    fun runSignalSlingerFirmwareUpdate(
        context: Context,
        overrideBoard: String? = null,
        recoverAlreadyWaiting: Boolean = false,
        requestedVersion: String? = null,
        manualTimeUpdatingEnabled: Boolean = false,
        confirmResidentFallback: ((version: String, board: String, downloadFailure: String) -> Boolean)? = null,
        confirmRecoveryFallback: ((failureDetails: String) -> Boolean)? = null,
        confirmHardwareMismatch: ((failureDetails: String) -> Boolean)? = null,
        confirmPower: ((String) -> Boolean)? = null,
        onComplete: ((Result<Unit>) -> Unit)? = null,
    ) {
        val usbManager = context.applicationContext.getSystemService(UsbManager::class.java)
        val startState =
            synchronized(this) {
                val snapshot = latestSessionViewState?.state?.snapshot
                val target = latestLoadedTarget
                val recoveryUsbDeviceName =
                    if (recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb) {
                        resolveUsbDevice(usbManager, requestedDeviceName = null)?.deviceName
                    } else {
                        null
                    }
                val hardwareBuild = snapshot?.info?.hardwareBuild?.trim().orEmpty()
                val firmwareVersion = snapshot?.info?.softwareVersion?.trim().orEmpty()
                val updateBlockedByActiveRead = !recoverAlreadyWaiting && (signalSlingerReadInFlight || probeInFlight)
                if (recoverAlreadyWaiting) {
                    probeInFlight = false
                    signalSlingerReadInFlight = false
                }
                when {
                    updateBlockedByActiveRead -> Result.failure(IllegalStateException("SignalSlinger is busy. Try the update again after the current operation finishes."))
                    recoverAlreadyWaiting && overrideBoard == null -> Result.failure(IllegalStateException("Select the physical SignalSlinger hardware before starting Recovery Update."))
                    recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb && recoveryUsbDeviceName == null -> Result.failure(IllegalStateException("Connect SignalSlinger to the USB port before starting Recovery Update."))
                    !recoverAlreadyWaiting && snapshot == null -> Result.failure(IllegalStateException("Load the attached SignalSlinger before starting an update."))
                    !recoverAlreadyWaiting && !SignalSlingerFirmwareUpdate.supportsBootloaderUpdate(firmwareVersion) ->
                        Result.failure(IllegalStateException("The attached SignalSlinger is running firmware ${firmwareVersion.ifBlank { "unknown" }}. Firmware updates require SignalSlinger firmware 2.0.0 or newer."))
                    !recoverAlreadyWaiting && hardwareBuild.isBlank() && overrideBoard == null -> Result.failure(IllegalStateException("SerialSlinger could not identify the attached hardware. Reload SignalSlinger and try again."))
                    !recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb -> Result.failure(IllegalStateException("Android firmware update requires a USB-connected SignalSlinger."))
                    else -> {
                        val deviceName = (target as? AndroidConnectionTarget.Usb)?.deviceName ?: recoveryUsbDeviceName
                        require(!deviceName.isNullOrBlank()) { "Android firmware update requires a USB-connected SignalSlinger." }
                        signalSlingerReadInFlight = true
                        firmwareUpdateProgress = AndroidFirmwareUpdateProgress("SignalSlinger", "Preparing update", 0, 0, null)
                        statusText = "Preparing update..."
                        statusIsError = false
                        latestSubmitSummary = "Preparing SignalSlinger update..."
                        Result.success(
                            UpdateStart(
                                deviceName = deviceName,
                                hardwareBuild = hardwareBuild.ifBlank { overrideBoard.orEmpty() },
                                firmwareVersion = if (recoverAlreadyWaiting) null else firmwareVersion,
                                overrideBoard = overrideBoard,
                                recoverAlreadyWaiting = recoverAlreadyWaiting,
                                requestedVersion = requestedVersion?.trim()?.removePrefix("v")?.takeIf(String::isNotBlank),
                                backupSnapshot = if (recoverAlreadyWaiting) null else snapshot,
                            ),
                        )
                    }
                }
            }
        if (startState.isFailure) {
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(startState.exceptionOrNull()!!)) } }
            return
        }
        notifyListeners()

        thread(name = "serialslinger-android-firmware-update") {
            val updateLog = mutableListOf<AndroidLogEntry>()
            val result =
                runCatching {
                    val start = startState.getOrThrow()
                    val cache = SignalSlingerReleaseCache(context.applicationContext.filesDir.resolve("signalslinger-updates"))
                    val selection =
                        start.requestedVersion?.let { version ->
                            cache.selectGitHubReleaseForUpdate(
                                hardwareBuild = start.hardwareBuild,
                                releaseVersion = version,
                                overrideBoard = start.overrideBoard,
                            )
                        } ?: cache.selectLatestForUpdate(
                            hardwareBuild = start.hardwareBuild,
                            currentFirmwareVersion = start.firmwareVersion,
                            overrideBoard = start.overrideBoard,
                        )
                    val downloadFailure = selection.downloadFailure
                    val backupStore = FirmwareSettingsBackupStore(
                        context.applicationContext.filesDir.resolve("firmware-settings-backups"),
                    )
                    if (selection.source == SignalSlingerReleaseSelectionSource.RESIDENT && downloadFailure != null) {
                        val confirmed = confirmResidentFallback?.invoke(
                            selection.release.version,
                            selection.release.board,
                            downloadFailure,
                        ) ?: false
                        require(confirmed) { "Update cancelled." }
                    }
                    val updateFile = selection.release.updateFile()
                    val manifestDirectory = requireNotNull(selection.manifestFile.parentFile) {
                        "SignalSlinger release manifest has no parent directory."
                    }
                    val hexFile = manifestDirectory.resolve(updateFile.fileName)
                    val hexBytes = hexFile.readBytes()
                    SignalSlingerFirmwareUpdate.verifyReleaseFileHash(updateFile, hexBytes)
                    if (!start.recoverAlreadyWaiting) {
                        runWithResolvedTransport(
                            context = context,
                            requestedDeviceName = start.deviceName,
                            requestedTarget = AndroidConnectionTarget.Usb(start.deviceName, signalSlingerAppBaudRate),
                            allowUsbAutoDetect = false,
                            missingMessage = "SignalSlinger is no longer connected.",
                            operationSnapshot = start.backupSnapshot,
                        ) { _, _ -> Unit }.getOrThrow()
                    }
                    val usbDevice = resolveUsbDevice(usbManager, start.deviceName)
                        ?: error("SignalSlinger is no longer connected.")
                    val backupFile = start.backupSnapshot?.let { snapshot ->
                        backupStore.save(snapshot, selection.release.version).also {
                            updateLog += AndroidLogEntry(
                                "Saved a temporary settings backup before firmware update.",
                                AndroidLogCategory.APP,
                            )
                        }
                    }
                    updateLog += AndroidLogEntry(selection.message, AndroidLogCategory.APP)
                    selection.downloadFailure?.let { failure ->
                        updateLog += AndroidLogEntry("GitHub update check failed: $failure", AndroidLogCategory.APP)
                    }
                    val hexText = hexBytes.decodeToString()
                    fun performSelectedUpdate(
                        recoverAlreadyWaitingForAttempt: Boolean,
                        allowHardwareMismatch: Boolean = start.overrideBoard != null,
                    ) {
                        val transport = loggingFirmwareUpdateTransport(
                            AndroidFirmwareUpdateTransport(usbManager, usbDevice),
                            updateLog,
                        )
                        try {
                            SignalSlingerFirmwareUpdate.performUpdate(
                                transport = transport,
                                release = selection.release,
                                hexText = hexText,
                                recoverAlreadyWaiting = recoverAlreadyWaitingForAttempt,
                                allowAppHardwareMismatch = allowHardwareMismatch,
                                progress = { progress ->
                                    recordFirmwareUpdateProgress("SignalSlinger", progress)
                                },
                            )
                        } finally {
                            transport.disconnect()
                        }
                    }
                    fun reloadRestoreAndVerify(): FirmwareUpdateReload? {
                        val initial = reloadSignalSlingerAfterFirmwareUpdate(
                            context = context,
                            deviceName = start.deviceName,
                            productLabel = "SignalSlinger",
                            appBaudRate = signalSlingerAppBaudRate,
                        ).onFailure { reloadFailure ->
                            updateLog += AndroidLogEntry(
                                "SignalSlinger update completed, but the visible device information could not be refreshed: " +
                                    reloadFailure.message.orEmpty(),
                                AndroidLogCategory.APP,
                            )
                        }.getOrNull()?.let { (reloadResult, clockAnchor) ->
                            FirmwareUpdateReload(reloadResult, clockAnchor)
                        } ?: return null
                        val savedFile = backupFile ?: return initial
                        val backup = backupStore.load(savedFile)
                        val initialSnapshot = initial.result.state.snapshot
                            ?: error("Updated SignalSlinger did not report settings.")
                        backup.requireMatches(initialSnapshot)
                        val initialDifferences = backup.restorationDifferences(initialSnapshot)
                        if (initialDifferences.isEmpty()) {
                            updateLog += AndroidLogEntry(
                                if (backup.canDeleteAfterSuccessfulVerification(initialSnapshot)) {
                                    backupStore.delete(savedFile)
                                    "Verified saved settings remained intact after the firmware update; no restore was needed. Removed the temporary backup."
                                } else {
                                    "Verified saved settings remained intact after the firmware update. Kept the temporary backup because this firmware does not report the unit identity; a later verified update will remove it."
                                },
                                AndroidLogCategory.APP,
                            )
                            return initial
                        }
                        updateLog += AndroidLogEntry(
                            "Settings requiring restoration after the firmware update: ${initialDifferences.joinToString("; ")}.",
                            AndroidLogCategory.APP,
                        )
                        runWithResolvedTransport(
                            context = context,
                            requestedDeviceName = start.deviceName,
                            requestedTarget = AndroidConnectionTarget.Usb(start.deviceName, signalSlingerAppBaudRate),
                            allowUsbAutoDetect = false,
                            missingMessage = "SignalSlinger is no longer connected.",
                            operationSnapshot = null,
                        ) { _, transport ->
                            DeviceSessionController.submitEdits(
                                state = initial.result.state,
                                editedSettings = EditableDeviceSettings.fromDeviceSettings(
                                    backup.settingsForRestore(initialSnapshot.settings),
                                ),
                                transport = transport,
                            )
                            val supplementalCommands = backup.supplementalRestoreCommands(initialSnapshot)
                            if (supplementalCommands.isNotEmpty()) {
                                transport.sendCommands(supplementalCommands)
                                transport.readAvailableLines()
                            }
                            transport.sendCommands(listOf("RST"))
                            runCatching { transport.readAvailableLines() }
                        }.getOrThrow()
                        updateLog += AndroidLogEntry(
                            "Restored and read back the saved settings after EEPROM migration.",
                            AndroidLogCategory.APP,
                        )
                        val verified = backup.verifyRestoredAfterReboot(
                            attempts = FIRMWARE_SETTINGS_REBOOT_VERIFICATION_ATTEMPTS,
                            beforeAttempt = { Thread.sleep(FIRMWARE_SETTINGS_REBOOT_RETRY_DELAY_MS) },
                            load = {
                                reloadSignalSlingerAfterFirmwareUpdate(
                                    context = context,
                                    deviceName = start.deviceName,
                                    productLabel = "SignalSlinger",
                                    appBaudRate = signalSlingerAppBaudRate,
                                ).getOrThrow().let { (reloadResult, clockAnchor) ->
                                    FirmwareUpdateReload(reloadResult, clockAnchor)
                                }
                            },
                            snapshotOf = { candidate ->
                                candidate.result.state.snapshot
                                    ?: error("SignalSlinger did not reload after settings restore.")
                            },
                            onRetry = { attempt, failure ->
                                updateLog += AndroidLogEntry(
                                    "Settings verification attempt $attempt did not match after reboot; " +
                                        "waiting and retrying: ${failure.message.orEmpty()}",
                                    AndroidLogCategory.APP,
                                )
                            },
                        )
                        val verifiedSnapshot = verified.result.state.snapshot
                            ?: error("SignalSlinger did not reload after settings restore.")
                        updateLog += AndroidLogEntry(
                            if (backup.canDeleteAfterSuccessfulVerification(verifiedSnapshot)) {
                                backupStore.delete(savedFile)
                                "Verified restored settings after reboot and removed the temporary backup."
                            } else {
                                "Verified restored settings after reboot. Kept the temporary backup because this firmware does not report the unit identity; a later verified update will remove it."
                            },
                            AndroidLogCategory.APP,
                        )
                        return verified
                    }
                    fun finishUpdatedFirmware(): FirmwareUpdateOutcome {
                        val reloadResult = reloadRestoreAndVerify()
                        val timeSyncAttempt = reloadResult?.let { reloaded ->
                            runCatching {
                                synchronizeTimeAfterFirmwareUpdate(
                                    context = context,
                                    deviceName = start.deviceName,
                                    reload = reloaded,
                                    manualTimeUpdatingEnabled = manualTimeUpdatingEnabled,
                                    confirmPower = confirmPower,
                                    updateLog = updateLog,
                                )
                            }
                        }
                        val timeSyncFailure = timeSyncAttempt?.exceptionOrNull()?.let(::rootMessage)
                        timeSyncFailure?.let { failure ->
                            updateLog += AndroidLogEntry(
                                "SignalSlinger firmware was updated, but its clock could not be synchronized: $failure",
                                AndroidLogCategory.APP,
                            )
                        }
                        return FirmwareUpdateOutcome(
                            release = selection.release,
                            reloadResult = timeSyncAttempt?.getOrNull() ?: reloadResult,
                            timeSyncFailure = timeSyncFailure,
                        )
                    }
                    try {
                        performSelectedUpdate(start.recoverAlreadyWaiting)
                    } catch (failure: Throwable) {
                        if (
                            !start.recoverAlreadyWaiting &&
                            start.overrideBoard == null &&
                            isHardwarePackageMismatchFailure(failure)
                        ) {
                            if (confirmHardwareMismatch?.invoke(rootMessage(failure)) != true) {
                                throw SignalSlingerUpdateCancelledException(friendlyUpdateFailureMessage(failure), failure)
                            }
                            updateLog += AndroidLogEntry(
                                "Connected firmware hardware did not match the selected update package; continuing at user request.",
                                AndroidLogCategory.APP,
                            )
                            performSelectedUpdate(
                                recoverAlreadyWaitingForAttempt = start.recoverAlreadyWaiting,
                                allowHardwareMismatch = true,
                            )
                            return@runCatching finishUpdatedFirmware()
                        }
                        if (
                            start.recoverAlreadyWaiting ||
                            start.overrideBoard != null ||
                            failure.isAlreadyCurrentUpdate() ||
                            !isRecoverableNormalUpdateEntryFailure(failure) ||
                            confirmRecoveryFallback?.invoke(rootMessage(failure)) != true
                        ) {
                            throw failure
                        }
                        updateLog += AndroidLogEntry(
                            "Normal update startup failed; retrying as Recovery Update at user request.",
                            AndroidLogCategory.APP,
                        )
                        performSelectedUpdate(recoverAlreadyWaitingForAttempt = true)
                    }
                    finishUpdatedFirmware()
                }
            val alreadyCurrent = result.exceptionOrNull()?.isAlreadyCurrentUpdate() == true
            val cancelledUpdate = result.exceptionOrNull() is SignalSlingerUpdateCancelledException
            val settingsVerificationFailed = result.exceptionOrNull()?.let(::isSettingsVerificationFailure) == true
            if (result.isFailure) {
                val message = friendlyUpdateFailureMessage(result.exceptionOrNull())
                updateLog += AndroidLogEntry(
                    if (alreadyCurrent) {
                        "No update needed: $message"
                    } else if (cancelledUpdate) {
                        message
                    } else if (settingsVerificationFailed) {
                        message
                    } else {
                        "Update failed: $message"
                    },
                    AndroidLogCategory.APP,
                )
            }
            if (updateLog.isNotEmpty()) {
                appendSessionLogEntries("Update SignalSlinger", updateLog)
            }

            synchronized(this) {
                signalSlingerReadInFlight = false
                if (result.isSuccess) {
                    val outcome = result.getOrThrow()
                    val release = outcome.release
                    pendingBootloaderVersion = PendingBootloaderVersion(
                        firmwareVersion = release.version,
                        board = release.board,
                        bootloaderVersion = release.serialSlinger.bootloaderVersion,
                        bootloaderProtocolVersion = release.serialSlinger.protocolVersion,
                    )
                    val displayedReloadResult = outcome.reloadResult?.result?.let(::applyPendingBootloaderVersion)
                    if (displayedReloadResult != null) {
                        latestSessionViewState = AndroidSessionViewState(
                            state = displayedReloadResult.state,
                            traceEntries = displayedReloadResult.traceEntries,
                        )
                        rememberLoadedTargetLocked(AndroidConnectionTarget.Usb(startState.getOrThrow().deviceName))
                        cloneTemplateMemory.seedIfEmpty(displayedReloadResult.state.snapshot)
                        applySnapshotDrafts(displayedReloadResult.state.snapshot, refreshClockDisplayAnchor = false)
                        outcome.reloadResult.clockAnchor?.let { anchor ->
                            applyClockDisplayAnchor(
                                currentTimeCompact = anchor.currentTimeCompact,
                                phaseErrorMillis = anchor.phaseErrorMillis,
                                referenceTime = anchor.referenceTime ?: LocalDateTime.now(),
                            )
                        }
                    } else {
                        latestSessionViewState = null
                    }
                    latestSubmitSummary = buildString {
                        append("SignalSlinger update completed: ${release.product} ${release.version} ${release.board}.")
                        outcome.timeSyncFailure?.let { failure ->
                            append("\nDevice time synchronization failed: $failure")
                        }
                    }
                    latestProbeSummary =
                        if (displayedReloadResult != null) {
                            "Reloaded SignalSlinger after update."
                        } else {
                            "Reload SignalSlinger after update."
                        }
                    statusText =
                        if (outcome.timeSyncFailure == null) {
                            "SignalSlinger update completed."
                        } else {
                            "Firmware updated; device time sync failed."
                        }
                    statusIsError = outcome.timeSyncFailure != null
                    firmwareUpdateProgress = null
                } else if (alreadyCurrent) {
                    val message = friendlyUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = message
                    statusText = "SignalSlinger is already up to date."
                    statusIsError = false
                    firmwareUpdateProgress = null
                } else if (cancelledUpdate) {
                    val message = friendlyUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = message
                    statusText = message.lineSequence().firstOrNull().orEmpty().ifBlank { "Update cancelled." }
                    statusIsError = true
                    firmwareUpdateProgress = null
                } else if (settingsVerificationFailed) {
                    val message = friendlyUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = message
                    statusText = "Firmware installed; settings verification failed."
                    statusIsError = true
                    firmwareUpdateProgress = null
                } else {
                    val message = friendlyUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = "SignalSlinger update failed.\n$message"
                    statusText = "SignalSlinger update failed."
                    statusIsError = true
                    firmwareUpdateProgress = null
                }
            }
            if (result.isSuccess) {
                playCompletionBeep()
            }
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(
                        result.fold(
                            onSuccess = { Result.success(Unit) },
                            onFailure = { failure ->
                                if (failure.isAlreadyCurrentUpdate() || failure is SignalSlingerUpdateCancelledException) {
                                    Result.success(Unit)
                                } else {
                                    Result.failure(IllegalStateException(friendlyUpdateFailureMessage(failure), failure))
                                }
                            },
                        ),
                    )
                }
            }
        }
    }

    fun runArduconFirmwareUpdate(
        context: Context,
        requestedVersion: String? = null,
        recoverAlreadyWaiting: Boolean = false,
        requestedDeviceName: String? = null,
        confirmResidentFallback: ((version: String, board: String, downloadFailure: String) -> Boolean)? = null,
        onComplete: ((Result<Unit>) -> Unit)? = null,
    ) {
        if (recoverAlreadyWaiting) {
            val error = IllegalStateException(
                "Arducon updates must be started from the running Arducon app with UPD. Hardware-reset recovery is not supported.",
            )
            synchronized(this) {
                latestSubmitSummary = "Arducon update failed. ${error.message}"
                statusText = "Arducon update failed."
                statusIsError = true
            }
            emitCommandLog("Update Arducon", "app", success = false, summary = error.message.orEmpty())
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(error)) } }
            return
        }
        val usbManager = context.applicationContext.getSystemService(UsbManager::class.java)
        val startState =
            synchronized(this) {
                val snapshot = latestSessionViewState?.state?.snapshot
                val target = latestLoadedTarget
                val requestedUsbDeviceName = requestedDeviceName?.trim()?.takeIf(String::isNotBlank)
                val recoveryUsbDeviceName =
                    if (recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb) {
                        resolveUsbDevice(usbManager, requestedUsbDeviceName)?.deviceName
                    } else {
                        null
                    }
                val firmwareVersion = snapshot?.info?.softwareVersion?.trim().orEmpty()
                val confirmedAppInfo =
                    if (!recoverAlreadyWaiting && snapshot != null) {
                        SignalSlingerAppInfo(
                            product = snapshot.info.productName,
                            softwareVersion = snapshot.info.softwareVersion,
                            hardwareBuild = snapshot.info.hardwareBuild,
                            appStartAddress = snapshot.info.appStartAddress,
                            appBaud = snapshot.info.appBaud,
                            updateBaud = snapshot.info.updateBaud,
                            appUpdateCommand = snapshot.info.appUpdateCommand,
                            bootloaderVersion = snapshot.info.bootloaderVersion,
                            bootloaderProtocolVersion = snapshot.info.bootloaderProtocolVersion,
                            bootloaderProtocol = snapshot.info.bootloaderProtocol,
                        )
                    } else {
                        null
                    }
                val updateBlockedByActiveRead = !recoverAlreadyWaiting && (signalSlingerReadInFlight || probeInFlight)
                if (recoverAlreadyWaiting) {
                    probeInFlight = false
                    signalSlingerReadInFlight = false
                }
                when {
                    updateBlockedByActiveRead -> Result.failure(IllegalStateException("Arducon is busy. Try the update again after the current operation finishes."))
                    recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb && recoveryUsbDeviceName == null -> Result.failure(IllegalStateException("Connect Arducon to the USB port before starting Recovery Update."))
                    !recoverAlreadyWaiting && snapshot == null -> Result.failure(IllegalStateException("Load the attached Arducon before starting an update."))
                    !recoverAlreadyWaiting && snapshot?.info?.productName?.equals("Arducon", ignoreCase = true) != true -> Result.failure(IllegalStateException("The attached device does not identify as Arducon."))
                    !recoverAlreadyWaiting && target !is AndroidConnectionTarget.Usb -> Result.failure(IllegalStateException("Android firmware update requires a USB-connected Arducon."))
                    else -> {
                        val deviceName =
                            if (recoverAlreadyWaiting) {
                                requestedUsbDeviceName ?: (target as? AndroidConnectionTarget.Usb)?.deviceName ?: recoveryUsbDeviceName
                            } else {
                                (target as AndroidConnectionTarget.Usb).deviceName
                            }
                        require(!deviceName.isNullOrBlank()) { "Android firmware update requires a USB-connected Arducon." }
                        signalSlingerReadInFlight = true
                        firmwareUpdateProgress = AndroidFirmwareUpdateProgress("Arducon", "Preparing update", 0, 0, null)
                        statusText = "Preparing update..."
                        statusIsError = false
                        latestSubmitSummary =
                            if (recoverAlreadyWaiting) {
                                "Preparing Arducon recovery update..."
                            } else {
                                "Preparing Arducon update..."
                            }
                        Result.success(
                            ArduconUpdateStart(
                                deviceName = deviceName,
                                firmwareVersion = if (recoverAlreadyWaiting) null else firmwareVersion,
                                confirmedAppInfo = confirmedAppInfo,
                                recoverAlreadyWaiting = recoverAlreadyWaiting,
                                requestedVersion = requestedVersion?.trim()?.removePrefix("v")?.takeIf(String::isNotBlank),
                            ),
                        )
                    }
                }
            }
        if (startState.isFailure) {
            notifyListeners()
            onComplete?.let { callback -> mainHandler.post { callback(Result.failure(startState.exceptionOrNull()!!)) } }
            return
        }
        notifyListeners()

        thread(name = "serialslinger-android-arducon-firmware-update") {
            val updateLog = mutableListOf<AndroidLogEntry>()
            val result =
                runCatching {
                    val start = startState.getOrThrow()
                    val cache = ArduconReleaseCache(context.applicationContext.filesDir.resolve("arducon-updates"))
                    val selection =
                        start.requestedVersion?.let { version ->
                            cache.selectGitHubReleaseForUpdate(version)
                        } ?: cache.selectLatestForUpdate(
                            currentFirmwareVersion = start.firmwareVersion,
                        )
                    val downloadFailure = selection.downloadFailure
                    if (selection.source == ArduconReleaseSelectionSource.RESIDENT && downloadFailure != null) {
                        val confirmed = confirmResidentFallback?.invoke(
                            selection.release.version,
                            selection.release.board,
                            downloadFailure,
                        ) ?: false
                        require(confirmed) { "Update cancelled." }
                    }
                    val updateFile = selection.release.updateFile()
                    val manifestDirectory = requireNotNull(selection.manifestFile.parentFile) {
                        "Arducon release manifest has no parent directory."
                    }
                    val hexFile = manifestDirectory.resolve(updateFile.fileName)
                    val hexBytes = hexFile.readBytes()
                    ArduconFirmwareUpdate.verifyReleaseFileHash(updateFile, hexBytes)
                    val usbDevice = resolveUsbDevice(usbManager, start.deviceName)
                        ?: error("Arducon is no longer connected.")
                    updateLog += AndroidLogEntry(selection.message, AndroidLogCategory.APP)
                    selection.downloadFailure?.let { failure ->
                        updateLog += AndroidLogEntry("GitHub update check failed: $failure", AndroidLogCategory.APP)
                    }
                    val transport = loggingFirmwareUpdateTransport(
                        AndroidFirmwareUpdateTransport(
                            usbManager,
                            usbDevice,
                            pollIntervalMs = 5L,
                            postBinaryWriteReadDelayMs = 5L,
                            binaryWriteChunkBytes = 64,
                            twoStopBitsBaudRate = arduconAppBaudRate,
                        ),
                        updateLog,
                    )
                    try {
                        ArduconFirmwareUpdate.performUpdate(
                            transport = transport,
                            release = selection.release,
                            hexText = hexBytes.decodeToString(),
                            recoverAlreadyWaiting = start.recoverAlreadyWaiting,
                            confirmedAppInfo = start.confirmedAppInfo,
                            stkCommandPaceMs = 20L,
                            verifyReadback = false,
                            progress = { progress ->
                                recordFirmwareUpdateProgress("Arducon", progress)
                            },
                        )
                    } finally {
                        transport.disconnect()
                    }
                    val reloadResult = reloadSignalSlingerAfterFirmwareUpdate(
                        context = context,
                        deviceName = start.deviceName,
                        productLabel = "Arducon",
                        appBaudRate = arduconAppBaudRate,
                    ).onFailure { failure ->
                        updateLog += AndroidLogEntry(
                            "Arducon update completed, but the visible device information could not be refreshed: ${failure.message ?: failure::class.simpleName}",
                            AndroidLogCategory.APP,
                        )
                    }.getOrNull()
                        ?.let { (reloadResult, clockAnchor) ->
                            FirmwareUpdateReload(reloadResult, clockAnchor)
                        }
                    ArduconFirmwareUpdateOutcome(
                        releaseVersion = selection.release.version,
                        board = selection.release.board,
                        reloadResult = reloadResult,
                    )
                }
            val alreadyCurrent = result.exceptionOrNull()?.isArduconAlreadyCurrentUpdate() == true
            if (result.isFailure) {
                val message = friendlyArduconUpdateFailureMessage(result.exceptionOrNull())
                updateLog += AndroidLogEntry(
                    if (alreadyCurrent) {
                        "No update needed: $message"
                    } else {
                        "Update failed: $message"
                    },
                    AndroidLogCategory.APP,
                )
            }
            if (updateLog.isNotEmpty()) {
                appendSessionLogEntries("Update Arducon", updateLog)
            }

            synchronized(this) {
                signalSlingerReadInFlight = false
                if (result.isSuccess) {
                    val outcome = result.getOrThrow()
                    val displayedReloadResult = outcome.reloadResult?.result
                    if (displayedReloadResult != null) {
                        latestSessionViewState = AndroidSessionViewState(
                            state = displayedReloadResult.state,
                            traceEntries = displayedReloadResult.traceEntries,
                        )
                        rememberLoadedTargetLocked(AndroidConnectionTarget.Usb(startState.getOrThrow().deviceName))
                        cloneTemplateMemory.seedIfEmpty(displayedReloadResult.state.snapshot)
                        applySnapshotDrafts(displayedReloadResult.state.snapshot, refreshClockDisplayAnchor = false)
                    } else {
                        latestSessionViewState = null
                    }
                    latestSubmitSummary = "Arducon update completed: ${outcome.releaseVersion} ${outcome.board}."
                    latestProbeSummary =
                        if (displayedReloadResult != null) {
                            "Reloaded Arducon after update."
                        } else {
                            "Reload Arducon after update."
                        }
                    statusText = "Arducon update completed."
                    statusIsError = false
                    firmwareUpdateProgress = null
                } else if (alreadyCurrent) {
                    val message = friendlyArduconUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = message
                    statusText = "Arducon is already up to date."
                    statusIsError = false
                    firmwareUpdateProgress = null
                } else {
                    val message = friendlyArduconUpdateFailureMessage(result.exceptionOrNull())
                    latestSubmitSummary = "Arducon update failed.\n$message"
                    statusText = "Arducon update failed."
                    statusIsError = true
                    firmwareUpdateProgress = null
                }
            }
            if (result.isSuccess) {
                playCompletionBeep()
            }
            notifyListeners()
            onComplete?.let { callback ->
                mainHandler.post {
                    callback(
                        result.fold(
                            onSuccess = { Result.success(Unit) },
                            onFailure = { failure ->
                                if (failure.isArduconAlreadyCurrentUpdate()) {
                                    Result.success(Unit)
                                } else {
                                    Result.failure(IllegalStateException(friendlyArduconUpdateFailureMessage(failure), failure))
                                }
                            },
                        ),
                    )
                }
            }
        }
    }

    private fun playCompletionBeep() {
        mainHandler.post {
            val toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            }.getOrNull() ?: return@post
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            mainHandler.postDelayed({ toneGenerator.release() }, 200)
        }
    }

    private fun reloadSignalSlingerAfterFirmwareUpdate(
        context: Context,
        deviceName: String,
        productLabel: String,
        appBaudRate: Int,
    ): Result<Pair<DeviceLoadResult, ClockDisplayAnchor?>> {
        synchronized(this) {
            statusText = "Reloading $productLabel..."
            statusIsError = false
            latestProbeSummary = "Reloading $productLabel after update..."
        }
        notifyListeners()
        return runWithResolvedTransport(
            context = context,
            requestedDeviceName = deviceName,
            requestedTarget = AndroidConnectionTarget.Usb(deviceName, appBaudRate),
            allowUsbAutoDetect = true,
            missingMessage = "$productLabel is no longer connected.",
            operationSnapshot = null,
        ) { _, transport ->
            val initialLoad = connectAndLoadAfterUsbStartupWarmup(
                transport = transport,
                onReportReceived = ::markSignalSlingerReadInFlight,
                afterCommand = { command, state, activeTransport ->
                    drainResidualStartupReportAfterVer(
                        command = command,
                        state = state,
                        transport = activeTransport,
                    )
                },
            )
            require(hasSignalSlingerReportLine(initialLoad.linesReceived)) {
                "No $productLabel response was received."
            }
            val postLoadClockSample = postLoadClockSample(transport, initialLoad)
            mergeLoadResults(initialLoad, postLoadClockSample?.first) to postLoadClockSample?.second
        }
    }

    private fun synchronizeTimeAfterFirmwareUpdate(
        context: Context,
        deviceName: String,
        reload: FirmwareUpdateReload,
        manualTimeUpdatingEnabled: Boolean,
        confirmPower: ((String) -> Boolean)?,
        updateLog: MutableList<AndroidLogEntry>,
    ): FirmwareUpdateReload {
        val snapshot = requireNotNull(reload.result.state.snapshot) {
            "Updated SignalSlinger did not report settings for device time synchronization."
        }
        when (FirmwareUpdateTimeSyncPolicy.decide(manualTimeUpdatingEnabled, snapshot)) {
            FirmwareUpdateTimeSyncDecision.SKIP_MANUAL_MODE -> {
                updateLog += AndroidLogEntry(
                    "Skipped post-update device time synchronization because Manual time updating is enabled.",
                    AndroidLogCategory.APP,
                )
                return reload
            }
            FirmwareUpdateTimeSyncDecision.SKIP_UNSUPPORTED -> {
                updateLog += AndroidLogEntry(
                    "Skipped post-update device time synchronization because this firmware does not report time-setting support.",
                    AndroidLogCategory.APP,
                )
                return reload
            }
            FirmwareUpdateTimeSyncDecision.SYNC -> Unit
        }

        if (!TargetPowerConfirmation.confirmClockWrite(snapshot, confirmPower)) {
            updateLog += AndroidLogEntry("Skipped post-update clock sync at the power check.", AndroidLogCategory.APP)
            return reload
        }
        val syncResult = runWithResolvedTransport(
            context = context,
            requestedDeviceName = deviceName,
            requestedTarget = AndroidConnectionTarget.Usb(deviceName, signalSlingerAppBaudRate),
            allowUsbAutoDetect = false,
            missingMessage = "SignalSlinger is no longer connected.",
            operationSnapshot = null,
        ) { target, transport ->
            // The updated snapshot has not yet been published to the ordinary session.
            DeviceSessionController.withVerifiedDevice(transport, snapshot.info.deviceIdentityObservation(), target.label, false) {
                performAlignedTimeSync(transport, reload.result.state, snapshot)
            }
        }.getOrThrow()
        val finalAttempt = syncResult.finalAttempt
        require(syncResult.succeeded) {
            finalAttempt.phaseErrorMillis?.let { phase ->
                "Device time sync remained outside tolerance (${JvmTimeSupport.formatSignedDurationMillis(phase)})."
            } ?: "Device time sync could not be verified."
        }
        updateLog += AndroidLogEntry(
            "Synchronized device time after firmware update.",
            AndroidLogCategory.APP,
        )
        updateLog += AndroidLogEntry(
            "Clock sync completed in ${syncResult.attempts.size} attempt(s)" +
                (finalAttempt.phaseErrorMillis?.let { phase ->
                    " with measured phase error ${JvmTimeSupport.formatSignedDurationMillis(phase)}."
                } ?: "."),
            AndroidLogCategory.APP,
        )
        buildSyncTraceEntries(syncResult).forEach { trace ->
            updateLog += AndroidLogEntry(
                message = "${trace.direction.label} ${trace.payload}",
                category = AndroidLogCategory.SERIAL,
                timestampMs = trace.timestampMs,
            )
        }
        return reload.copy(
            result = reload.result.copy(state = finalAttempt.state),
            clockAnchor = ClockDisplayAnchor(
                currentTimeCompact = finalAttempt.state.snapshot?.settings?.currentTimeCompact,
                referenceTime = finalAttempt.verificationSamples.lastOrNull()?.midpointAt,
                phaseErrorMillis = finalAttempt.phaseErrorMillis,
            ),
        )
    }

    private fun recordFirmwareUpdateProgress(
        productLabel: String,
        progress: SignalSlingerFirmwareUpdateProgress,
    ) {
        val androidProgress = AndroidFirmwareUpdateProgress(
            productLabel = productLabel,
            stage = progress.stage,
            completedPages = progress.completedPages,
            totalPages = progress.totalPages,
            detail = progress.detail,
        )
        synchronized(this) {
            firmwareUpdateProgress = androidProgress
            statusText = progress.stage
            statusIsError = false
            latestSubmitSummary =
                buildString {
                    append(progress.stage)
                    if (progress.totalPages > 0) {
                        append(" ")
                        append(progress.completedPages)
                        append("/")
                        append(progress.totalPages)
                    }
                    progress.detail?.let { append("\n").append(it) }
                }
        }
        notifyListeners()
    }

    private fun loggingFirmwareUpdateTransport(
        delegate: SignalSlingerFirmwareUpdateTransport,
        logEntries: MutableList<AndroidLogEntry>,
    ): SignalSlingerFirmwareUpdateTransport {
        fun log(message: String) {
            logEntries += AndroidLogEntry(message, AndroidLogCategory.SERIAL)
        }

        return object : SignalSlingerFirmwareUpdateTransport {
            override fun connect(baudRate: Int) {
                log("Opening update connection at $baudRate baud.")
                delegate.connect(baudRate)
            }

            override fun reconfigureBaudRate(baudRate: Int): Boolean {
                val changed = delegate.reconfigureBaudRate(baudRate)
                if (changed) {
                    log("Switching update connection to $baudRate baud.")
                }
                return changed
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
                log("TX ${text.toFirmwareLogFragment()}")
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
                lines.forEach { line -> log("RX ${line.toFirmwareLogFragment()}") }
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

    private fun String.toFirmwareLogFragment(): String {
        return buildString {
            append('"')
            this@toFirmwareLogFragment.forEach { ch ->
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

    private fun isRecoverableNormalUpdateEntryFailure(error: Throwable): Boolean {
        val details = rootMessage(error)
        return details.contains("could not confirm SignalSlinger firmware update support", ignoreCase = true) ||
            details.contains("did not enter update mode", ignoreCase = true) ||
            details.contains("did not respond in update mode", ignoreCase = true) ||
            details.contains("No SignalSlinger response", ignoreCase = true)
    }

    private fun isHardwarePackageMismatchFailure(error: Throwable): Boolean {
        val details = rootMessage(error)
        return details.contains("does not match package board", ignoreCase = true)
    }

    private fun rootMessage(error: Throwable?): String {
        return generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { it.isNotBlank() }
            ?: "Unknown error"
    }

    private fun friendlyUpdateFailureMessage(error: Throwable?): String {
        val details = rootMessage(error)
        return when {
            details.contains("does not support firmware updates", ignoreCase = true) ->
                "This SignalSlinger is too old to update automatically.\n\n$details"
            details.contains("does not match package board", ignoreCase = true) ||
                details.contains("correct hardware package", ignoreCase = true) ->
                "This update file is for different SignalSlinger hardware.\n\n$details"
            details.contains("hash mismatch", ignoreCase = true) ||
                details.contains("size mismatch", ignoreCase = true) ->
                "SerialSlinger could not verify the update file.\n\n$details"
            details.contains("could not confirm the updated firmware", ignoreCase = true) ||
                details.contains("did not enter update mode", ignoreCase = true) ||
                details.contains("did not respond in update mode", ignoreCase = true) ->
                "The update was interrupted or SignalSlinger did not restart as expected.\n\nReconnect the device and try again.\n\n$details"
            details.contains("USB connection was interrupted", ignoreCase = true) ||
                details.contains("Error writing", ignoreCase = true) ||
                details.contains("rc=-1", ignoreCase = true) ->
                "The USB connection was interrupted during the update.\n\nReconnect SignalSlinger and try Update Connected Device again.\n\n$details"
            isSettingsVerificationFailure(error) ->
                "SignalSlinger firmware was installed, but settings verification failed.\n\n" +
                    "The temporary settings backup was kept so the settings can be recovered.\n\n$details"
            else -> details
        }
    }

    private fun isSettingsVerificationFailure(error: Throwable?): Boolean =
        rootMessage(error).contains("did not survive reboot verification", ignoreCase = true)

    private fun friendlyArduconUpdateFailureMessage(error: Throwable?): String {
        val details = rootMessage(error)
        return when {
            details.contains("cannot be downgraded", ignoreCase = true) ||
                details.contains("bootloader that is not compatible", ignoreCase = true) ->
                "This Arducon cannot be downgraded to the selected firmware.\n\n$details"
            details.contains("hash mismatch", ignoreCase = true) ||
                details.contains("size mismatch", ignoreCase = true) ->
                "SerialSlinger could not verify the Arducon update file.\n\n$details"
            details.contains("does not match package", ignoreCase = true) ||
                details.contains("product", ignoreCase = true) ||
                details.contains("protocol", ignoreCase = true) ->
                "This update package is not compatible with the attached Arducon.\n\n$details"
            details.contains("could not confirm the updated firmware", ignoreCase = true) ||
                details.contains("did not enter update mode", ignoreCase = true) ||
                details.contains("did not respond", ignoreCase = true) ->
                "The update was interrupted or Arducon did not restart as expected.\n\nReconnect Arducon and try again.\n\n$details"
            details.contains("USB connection was interrupted", ignoreCase = true) ||
                details.contains("Error writing", ignoreCase = true) ||
                details.contains("rc=-1", ignoreCase = true) ->
                "The USB connection was interrupted during the update.\n\nReconnect Arducon and try Update Arducon Firmware again.\n\n$details"
            else -> details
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

    private data class UpdateStart(
        val deviceName: String,
        val hardwareBuild: String,
        val firmwareVersion: String?,
        val overrideBoard: String?,
        val recoverAlreadyWaiting: Boolean,
        val requestedVersion: String?,
        val backupSnapshot: DeviceSnapshot?,
    )

    private data class FirmwareUpdateOutcome(
        val release: SignalSlingerReleaseInfo,
        val reloadResult: FirmwareUpdateReload?,
        val timeSyncFailure: String?,
    )

    private data class ArduconUpdateStart(
        val deviceName: String,
        val firmwareVersion: String?,
        val confirmedAppInfo: SignalSlingerAppInfo?,
        val recoverAlreadyWaiting: Boolean,
        val requestedVersion: String?,
    )

    private data class ArduconFirmwareUpdateOutcome(
        val releaseVersion: String,
        val board: String,
        val reloadResult: FirmwareUpdateReload?,
    )

    private data class FirmwareUpdateReload(
        val result: DeviceLoadResult,
        val clockAnchor: ClockDisplayAnchor?,
    )

    private data class PendingBootloaderVersion(
        val firmwareVersion: String,
        val board: String,
        val bootloaderVersion: String,
        val bootloaderProtocolVersion: Int,
    )

    private fun effectivePatternText(
        eventType: EventType,
        foxRole: FoxRole?,
        storedPatternText: String?,
    ): String? {
        return EventProfileSupport.displayPatternText(eventType, foxRole, storedPatternText).ifBlank { null }
    }

    private fun parseEventTypeInput(raw: String): EventType? {
        return EventProfileSupport.parseEventTypeOrNull(raw)
    }

    private fun parseFoxRoleInput(raw: String, eventType: EventType): FoxRole? {
        return EventProfileSupport.parseFoxRoleOrNull(raw, eventType)
    }

    private fun foxRoleOptions(eventType: EventType): List<FoxRole> = EventProfileSupport.foxRoleOptions(eventType)

    private fun emitCommandLog(
        command: String,
        source: String,
        success: Boolean,
        summary: String,
        traceEntries: List<SerialTraceEntry> = emptyList(),
        warnOnMissingTimelyReplies: Boolean = true,
    ) {
        val normalizedSummary = summary.replace('\n', ' ').trim()
        Log.i(
            logTag,
            "source=$source command=$command success=$success summary=$normalizedSummary",
        )
        val persistedTraceEntries =
            when {
                traceEntries.isNotEmpty() -> traceEntries
                success -> snapshotUiState().sessionViewState?.traceEntries.orEmpty()
                else -> emptyList()
            }
        if (warnOnMissingTimelyReplies) {
            recordTimelyReplyWarningIfNeeded(persistedTraceEntries)
        }
        synchronized(this) {
            sessionLog
        }?.appendCommandSection(
            command = command,
            source = source,
            success = success,
            summary = summary,
            traceEntries = persistedTraceEntries,
        )
    }

    private fun recordTimelyReplyWarningIfNeeded(traceEntries: List<SerialTraceEntry>) {
        val productName =
            synchronized(this) {
                latestSessionViewState?.state?.snapshot?.info?.productName
            }
        if (!productName.equals("SignalSlinger", ignoreCase = true)) {
            return
        }
        val missedCommands = commandsWithoutTimelyReplies(traceEntries)
        if (missedCommands.isEmpty()) {
            return
        }
        val commandSummary = missedCommands.take(6).joinToString(", ")
        val suffix =
            if (missedCommands.size > 6) {
                ", and ${missedCommands.size - 6} more"
            } else {
                ""
            }
        synchronized(this) {
            pendingTimelyReplyWarning =
                "The attached SignalSlinger did not provide timely replies to: $commandSummary$suffix.\n\n" +
                    "Check that the SignalSlinger is awake, powered, and firmly connected. If this repeats, reload the device data before making changes."
        }
    }

    private fun commandsWithoutTimelyReplies(traceEntries: List<SerialTraceEntry>): List<String> {
        val missedCommands = linkedSetOf<String>()
        var activeCommand: String? = null
        var activeCommandHasReply = false

        fun closeActiveCommand() {
            val command = activeCommand
            if (command != null && !activeCommandHasReply && expectsTimelyReply(command)) {
                missedCommands += command
            }
        }

        traceEntries.forEach { entry ->
            when (entry.direction) {
                SerialTraceDirection.TX -> {
                    closeActiveCommand()
                    activeCommand = entry.payload
                    activeCommandHasReply = false
                }
                SerialTraceDirection.RX -> {
                    if (activeCommand != null && entry.payload.isNotBlank()) {
                        activeCommandHasReply = true
                    }
                }
            }
        }
        closeActiveCommand()
        return missedCommands.toList()
    }

    private fun expectsTimelyReply(command: String): Boolean {
        return !command.equals("RST", ignoreCase = true) &&
            !command.equals("MAS P", ignoreCase = true)
    }

    private fun notifyListeners() {
        val snapshotListeners =
            synchronized(this) {
                listeners.toList()
            }
        if (snapshotListeners.isEmpty()) {
            return
        }
        mainHandler.post {
            snapshotListeners.forEach { listener -> listener() }
        }
    }

}
