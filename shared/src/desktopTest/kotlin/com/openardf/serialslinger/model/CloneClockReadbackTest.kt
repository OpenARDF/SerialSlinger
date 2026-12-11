package com.openardf.serialslinger.model

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloneClockReadbackTest {
    private val timeSet = listOf("* Time:Thu 10-Dec-2026 10:14:11")

    @Test
    fun firmwareClockWriteCanBeVerifiedWithZeroFineAdjustments() {
        val result = CloneClockReadback.from(true, timeSet, 220, 0)
        assertTrue(result.alignmentVerified)
        assertContains(result.summaryLines, "Clock write during clone: acknowledged.")
        assertContains(result.summaryLines, "Clock readback: device time is set.")
        assertContains(result.summaryLines, "Clock alignment: +0.220s (within ±0.500s).")
        assertContains(result.summaryLines, "Post-clone fine adjustment attempts: 0.")
    }

    @Test
    fun missingPhaseMeasurementCannotBeReportedAsAligned() {
        val result = CloneClockReadback.from(true, timeSet, null, 1)
        assertFalse(result.alignmentVerified)
        assertContains(result.summaryLines, "Clock alignment: unverified (no phase measurement).")
        assertContains(result.cloneStatus, "could not be verified")
    }

    @Test
    fun acknowledgementAndAnOldMeasurementCannotReplaceClockReadback() {
        val noReply = CloneClockReadback.from(true, listOf("MAS ACK"), 100, 0)
        assertFalse(noReply.alignmentVerified)
        assertContains(noReply.summaryLines, "Clock readback: unavailable.")
        val unset = CloneClockReadback.from(true, timeSet + "* Time:not set", 100, 1)
        assertFalse(unset.alignmentVerified)
        assertContains(unset.summaryLines, "Clock readback: device time is unset.")
    }

    @Test
    fun phaseOutsideToleranceStillNeedsAttentionAfterFineAdjustment() {
        val result = CloneClockReadback.from(false, timeSet, -650, 2)
        assertFalse(result.alignmentVerified)
        assertContains(result.summaryLines, "Clock alignment: -0.650s (outside ±0.500s).")
        assertContains(result.summaryLines, "Post-clone fine adjustment attempts: 2.")
    }
}
