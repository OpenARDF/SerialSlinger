package com.openardf.serialslinger.model

/** Passed only through one Clone action, never persisted with the race or the USB connection. */
class CloneSourceRestore private constructor(
    private val sourceUid: String,
    private val settings: DeviceSettings,
) {
    val message: String
        get() = with(settings) {
            val source = CloneWorkflowPresentationSupport.deviceIdentityLabel(settings, sourceUid, "the original source")
            "The attached transmitter is the original clone source ($source).\n\n" +
                "Cloning will overwrite changes to its timed event settings and may stop or restart the event. " +
                "The transmitter keeps its current fox role.\n\n" +
                "Station ID  ${stationId.ifBlank { "None" }}\n" +
                "Event  ${eventType.name}\n" +
                "Start  ${JvmTimeSupport.formatCompactTimestamp(startTimeCompact)}\n" +
                "Finish  ${JvmTimeSupport.formatCompactTimestamp(finishTimeCompact)}\n" +
                "Days to run  $daysToRun\n\nContinue with these clone settings?"
        }

    companion object {
        const val title = "Clone Back to Original Source?"
        const val action = "Restore to Source"

        fun forTarget(sourceUid: String?, settings: DeviceSettings, target: DeviceInfo): CloneSourceRestore? =
            if (CloneDeviceIdentitySupport.compare(sourceUid, target.deviceUniqueId) == CloneDeviceIdentityComparison.SAME) {
                CloneSourceRestore(requireNotNull(sourceUid), settings)
            } else {
                null
            }

        fun requireCompatibleTarget(
            sourceProduct: String?,
            sourceUid: String?,
            settings: DeviceSettings,
            target: DeviceInfo,
            approved: CloneSourceRestore? = null,
        ) {
            // Recheck the freshly read unit. Neither a USB swap nor a replaced template
            // can inherit consent from an earlier prompt, even on the same adapter.
            check(sourceProduct.equals(target.productName, ignoreCase = true)) {
                "The clone settings and target are for different products."
            }
            if (approved == null) {
                CloneDeviceIdentitySupport.requireDifferentDevice(sourceUid, target.deviceUniqueId)
                return
            }
            check(
                approved.settings == settings &&
                    CloneDeviceIdentitySupport.compare(approved.sourceUid, sourceUid) == CloneDeviceIdentityComparison.SAME &&
                    CloneDeviceIdentitySupport.compare(approved.sourceUid, target.deviceUniqueId) == CloneDeviceIdentityComparison.SAME
            ) { "The source or clone settings changed. Review the settings and select Clone again." }
        }
    }
}
