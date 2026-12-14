package com.openardf.serialslinger.model

import java.io.StringWriter
import java.time.LocalDateTime
import java.util.Properties
import java.util.zip.CRC32
import kotlin.io.encoding.Base64

/** A missing, unreadable, incompatible or finished race can never enable the use action. */
class SavedCloneReview(
    val message: String,
    val editable: SavedCloneSettings? = null,
    val usable: SavedCloneSettings? = null,
)

/** A read-only race record. Opening it never selects a transmitter or changes the active template. */
class SavedCloneSettings private constructor(
    val settings: DeviceSettings,
    val sourceProduct: String,
    val sourceUid: String?,
    val savedAt: LocalDateTime,
    val editedLocally: Boolean,
) {
    val sourceLabel = CloneWorkflowPresentationSupport.deviceIdentityLabel(settings, sourceUid, sourceProduct)

    fun unavailableReason(product: String?, now: LocalDateTime = LocalDateTime.now()): String? = when {
        !CloneClock().scheduleAvailable(settings, now) -> "All scheduled days have ended. Edit the schedule to use this race again."
        product != null && !sourceProduct.equals(product, ignoreCase = true) ->
            "These settings can only be used with $sourceProduct."
        else -> null
    }

    private fun details(formatFrequency: (Long) -> String): String = with(settings) {
        buildList {
            val action = if (editedLocally) "Edited locally" else "Saved"
            add("$action  ${JvmTimeSupport.formatSystemTimestamp(savedAt)}")
            add("Source  $sourceProduct · $sourceLabel")
            add("Station ID  ${stationId.ifBlank { "None" }}")
            add("Event  ${eventType.name}")
            add("")
            if (startTimeCompact == finishTimeCompact) add("Timed schedule disabled")
            add("Start  ${JvmTimeSupport.formatCompactTimestamp(startTimeCompact)}")
            add("Finish  ${JvmTimeSupport.formatCompactTimestamp(finishTimeCompact)}")
            add("Days to run  $daysToRun")
            add("")
            add("ID speed  $idCodeSpeedWpm WPM")
            if (sourceProduct.equals("Arducon", ignoreCase = true)) {
                amToneFrequency?.let { add("AM tone  ${if (it == 0) "OFF" else it.toString()}") }
            } else {
                if (EventProfileSupport.patternSpeedBelongsToTimedEventSettings(eventType)) {
                    add("Pattern speed  $patternCodeSpeedWpm WPM")
                }
                FrequencySupport.describeFrequencies(settings).banks.forEach { bank ->
                    bank.frequencyHz?.let { hz ->
                        // The regular kHz/MHz display rounds to whole kHz. Preserve exact
                        // values for a field check if a unit reports a finer frequency.
                        val value = if (hz % 1_000L == 0L) formatFrequency(hz) else "$hz Hz"
                        add("${bank.bankId.label}  $value")
                    }
                }
            }
        }.joinToString("\n")
    }

    // An edit changes the race, never the source UID used by the restore warning.
    internal fun encodeEdit(revised: DeviceSettings, now: LocalDateTime): String {
        require(CloneTemplateEligibility.hasCompleteTimedEventSettings(revised, null, sourceProduct)) {
            "Check the event settings and required frequencies."
        }
        return encode(revised, sourceProduct, sourceUid, now, editedLocally = true)
    }

    companion object {
        const val key = "savedCloneSettings"
        const val title = "Saved Clone Settings"
        const val useLabel = "Use for Cloning"
        const val emptyMessage = "Select Load Clone Settings on a configured transmitter to save a race here."
        const val unreadableMessage = "The saved record could not be read. Load clone settings from a configured transmitter again."
        const val useHint = "Select these settings, then use Clone to configure the spare. It keeps its own fox role."
        const val saveFailedMessage = "Clone settings loaded for this session, but could not be saved for later."

        fun review(
            encoded: String?,
            product: String?,
            now: LocalDateTime = LocalDateTime.now(),
            formatFrequency: (Long) -> String = FrequencySupport::formatFrequencyMhz,
        ): SavedCloneReview {
            if (encoded == null) return SavedCloneReview(emptyMessage)
            val record = runCatching { decode(encoded) }.getOrNull() ?: return SavedCloneReview(unreadableMessage)
            val reason = record.unavailableReason(product, now)
            // Even a finished race or one for a different product can be edited offline.
            return SavedCloneReview(
                record.details(formatFrequency) + "\n\n" + (reason ?: useHint),
                editable = record,
                usable = record.takeIf { reason == null },
            )
        }

        private fun requireProduct(product: String): String {
            require(product.equals("SignalSlinger", true) || product.equals("Arducon", true))
            return product
        }

        // Use one versioned preference so an interrupted save cannot pair one race with
        // another unit's identity. The checksum also catches a lost optional field.
        fun encode(snapshot: DeviceSnapshot, now: LocalDateTime = LocalDateTime.now()): String {
            val product = requireProduct(requireNotNull(snapshot.info.productName))
            require(CloneTemplateEligibility.hasCompleteTimedEventSettings(snapshot.settings, snapshot.status.daysRemaining, product))
            return encode(snapshot.settings, product, snapshot.info.deviceUniqueId, now, editedLocally = false)
        }

        private fun encode(
            settings: DeviceSettings,
            product: String,
            sourceUid: String?,
            now: LocalDateTime,
            editedLocally: Boolean,
        ): String {
            val values = Properties().apply {
                setProperty("format", "1")
                setProperty("product", product)
                setProperty("savedAt", now.withNano(0).toString())
                if (editedLocally) setProperty("editedLocally", "true")
                sourceUid?.let { setProperty("uid", it) }
                putTimedEventSettings(settings)
                settings.amToneFrequency?.let { setProperty("amToneFrequency", it.toString()) }
            }
            // Android's XML preference writer can indent the closing tag after a
            // trailing newline. A single-line envelope preserves the exact bytes.
            val payload = StringWriter().also { values.store(it, null) }.toString().encodeToByteArray()
            return "${checksum(payload)}.${Base64.encode(payload)}"
        }

        fun decode(encoded: String): SavedCloneSettings {
            val payload = Base64.decode(encoded.substringAfter('.'))
            require(encoded.substringBefore('.') == checksum(payload))
            val values = Properties().apply { load(payload.decodeToString().reader()) }
            require(values.getProperty("format") == "1")
            val product = requireProduct(requireNotNull(values.getProperty("product")))
            // Do not persist or reconstruct a captured clock or daysRemaining. An ended
            // race must still be readable, and a live clone must use the chosen clock.
            val settings = values.timedEventSettings().copy(
                amToneFrequency = values.getProperty("amToneFrequency")?.toInt(),
            )
            require(CloneTemplateEligibility.hasCompleteTimedEventSettings(settings, null, product))
            return SavedCloneSettings(
                settings, product, values.getProperty("uid"), LocalDateTime.parse(values.getProperty("savedAt")),
                editedLocally = values.getProperty("editedLocally").toBoolean(),
            )
        }

        private fun checksum(payload: ByteArray) = CRC32().apply { update(payload) }.value.toString(16)
    }
}
