package com.openardf.serialslinger.model

import com.openardf.serialslinger.session.SerialTraceDirection
import com.openardf.serialslinger.session.SerialTraceEntry
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JvmTimeSupportTest {
    @Test
    fun clockAnchorUsesFinalReadbackQueryAndIgnoresWritesAndEchoes() {
        val writes = listOf(
            SerialTraceEntry(1L, SerialTraceDirection.TX, "CLK T 1797192737"),
            SerialTraceEntry(2L, SerialTraceDirection.RX, "CLK"),
        )
        assertEquals(null, JvmTimeSupport.clockSampleTime(writes))
        val trace = writes + listOf(
            SerialTraceEntry(50L, SerialTraceDirection.TX, "CLK"),
            SerialTraceEntry(2000L, SerialTraceDirection.TX, "CLK"),
            SerialTraceEntry(9000L, SerialTraceDirection.TX, "BAT"),
        )
        assertEquals(2000L, JvmTimeSupport.clockSampleTime(trace)?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli())
    }

    @Test
    fun `scheduling fields are editable when device time is valid`() {
        assertTrue(
            JvmTimeSupport.areSchedulingFieldsEditable(
                currentTimeCompact = "260421115500",
            ),
        )
    }

    @Test
    fun `scheduling fields are not editable when device time is invalid`() {
        assertFalse(
            JvmTimeSupport.areSchedulingFieldsEditable(
                currentTimeCompact = null,
            ),
        )
    }

    @Test
    fun `finish time is editable when start time is valid and not in the past`() {
        assertTrue(
            JvmTimeSupport.isFinishTimeEditable(
                startTimeCompact = "260421120000",
                currentTimeCompact = "260421115500",
            ),
        )
    }

    @Test
    fun `finish time is not editable when start time is earlier than current time`() {
        assertFalse(
            JvmTimeSupport.isFinishTimeEditable(
                startTimeCompact = "260421115000",
                currentTimeCompact = "260421115500",
            ),
        )
    }

    @Test
    fun `finish time is not editable when start time is invalid`() {
        assertFalse(
            JvmTimeSupport.isFinishTimeEditable(
                startTimeCompact = null,
                currentTimeCompact = "260421115500",
            ),
        )
    }

    @Test
    fun `clone schedule is eligible when start and finish are equal`() {
        assertTrue(
            JvmTimeSupport.isCloneScheduleEligible(
                startTimeCompact = "000101000000",
                finishTimeCompact = "000101000000",
                currentTimeCompact = "260430071211",
                daysToRun = 1,
                daysRemaining = null,
            ),
        )
    }

    @Test
    fun `clone schedule is eligible for past multi day window with days remaining`() {
        assertTrue(
            JvmTimeSupport.isCloneScheduleEligible(
                startTimeCompact = "260428233000",
                finishTimeCompact = "260428234500",
                currentTimeCompact = "260430071211",
                daysToRun = 7,
                daysRemaining = 5,
            ),
        )
    }

    @Test
    fun `clone schedule is not eligible for completed single day window`() {
        assertFalse(
            JvmTimeSupport.isCloneScheduleEligible(
                startTimeCompact = "260428233000",
                finishTimeCompact = "260428234500",
                currentTimeCompact = "260430071211",
                daysToRun = 1,
                daysRemaining = null,
            ),
        )
    }

    @Test
    fun `clone schedule is not already running when start and finish are equal`() {
        assertFalse(
            JvmTimeSupport.isCloneScheduleAlreadyRunning(
                startTimeCompact = "260430120000",
                finishTimeCompact = "260430120000",
                cloneClockCompact = "260430130000",
                daysToRun = 1,
            ),
        )
    }

    @Test
    fun `clone schedule is already running when clone clock is inside event window`() {
        assertTrue(
            JvmTimeSupport.isCloneScheduleAlreadyRunning(
                startTimeCompact = "260430120000",
                finishTimeCompact = "260430140000",
                cloneClockCompact = "260430130000",
                daysToRun = 1,
            ),
        )
    }

    @Test
    fun `clone schedule is already running when clone clock equals event start`() {
        assertTrue(
            JvmTimeSupport.isCloneScheduleAlreadyRunning(
                startTimeCompact = "260430120000",
                finishTimeCompact = "260430140000",
                cloneClockCompact = "260430120000",
                daysToRun = 1,
            ),
        )
    }

    @Test
    fun `clone schedule uses days remaining when checking multi day running window`() {
        assertTrue(
            JvmTimeSupport.isCloneScheduleAlreadyRunning(
                startTimeCompact = "260428120000",
                finishTimeCompact = "260428140000",
                cloneClockCompact = "260430130000",
                daysToRun = 5,
                daysRemaining = 3,
            ),
        )
    }

    @Test
    fun `normalize start time for change snaps past selection to minimum boundary`() {
        val normalized =
            JvmTimeSupport.normalizeStartTimeForChange(
                startTimeCompact = "260421115000",
                currentTimeCompact = "260421115542",
            )

        assertEquals("260421120000", normalized.startTimeCompact)
        assertTrue(normalized.wasAdjustedToMinimum)
    }

    @Test
    fun `normalize start time for change keeps valid future selection unchanged`() {
        val normalized =
            JvmTimeSupport.normalizeStartTimeForChange(
                startTimeCompact = "260421120500",
                currentTimeCompact = "260421115542",
            )

        assertEquals("260421120500", normalized.startTimeCompact)
        assertFalse(normalized.wasAdjustedToMinimum)
    }

    @Test
    fun `normalize start time for change rounds future selection up to five minute boundary`() {
        val normalized =
            JvmTimeSupport.normalizeStartTimeForChange(
                startTimeCompact = "260421120401",
                currentTimeCompact = "260421115542",
            )

        assertEquals("260421120500", normalized.startTimeCompact)
        assertFalse(normalized.wasAdjustedToMinimum)
    }
}
