package com.openardf.serialslinger.model

import com.openardf.serialslinger.protocol.SignalSlingerProtocolCodec

class CloneClockReadback private constructor(
    private val timeWasWritten: Boolean,
    private val wallClockSet: Boolean?,
    val phaseErrorMillis: Long?,
    private val fineAdjustmentAttempts: Int,
) {
    val alignmentVerified: Boolean
        get() = wallClockSet == true && phaseErrorMillis != null &&
            phaseErrorMillis in -alignmentToleranceMillis..alignmentToleranceMillis

    val cloneStatus: String
        get() = when {
            alignmentVerified -> "Clone succeeded."
            wallClockSet == false -> "Clone completed, but the device clock is unset."
            phaseErrorMillis == null -> "Clone completed, but clock alignment could not be verified."
            else -> "Clone completed, but the device clock is outside the sync tolerance."
        }

    val summaryLines: List<String>
        get() = listOf(
            "Clock write during clone: ${if (timeWasWritten) "acknowledged" else "not part of this clone protocol"}.",
            when (wallClockSet) {
                true -> "Clock readback: device time is set."
                false -> "Clock readback: device time is unset."
                null -> "Clock readback: unavailable."
            },
            when {
                phaseErrorMillis == null -> "Clock alignment: unverified (no phase measurement)."
                else -> "Clock alignment: ${JvmTimeSupport.formatSignedDurationMillis(phaseErrorMillis)} " +
                    if (alignmentVerified) "(within ±0.500s)." else "(outside ±0.500s)."
            },
            "Post-clone fine adjustment attempts: $fineAdjustmentAttempts.",
        )

    companion object {
        private const val alignmentToleranceMillis = 500L

        fun from(
            timeWasWritten: Boolean,
            lines: List<String>,
            phaseErrorMillis: Long?,
            fineAdjustmentAttempts: Int,
        ): CloneClockReadback {
            // A refresh can retain the previous clock in its snapshot when the device is
            // silent. Only a clock readback from this operation can verify the result.
            val clock = lines.asReversed().firstNotNullOfOrNull { line ->
                SignalSlingerProtocolCodec.parseReportLine(line)?.settingsPatch?.takeIf { it.currentTimeObserved }
            }
            val wallClockSet = clock?.let { JvmTimeSupport.normalizeCurrentTimeCompactForDisplay(it.currentTimeCompact) != null }
            return CloneClockReadback(timeWasWritten, wallClockSet, phaseErrorMillis.takeIf { wallClockSet == true }, fineAdjustmentAttempts)
        }
    }
}
