package com.openardf.serialslinger.model

import java.time.Duration
import java.time.LocalDateTime
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavedCloneSettingsTest {
    private val dayOne = LocalDateTime.of(2026, 12, 12, 9, 18)
    private val source = DeviceSnapshot(
        info = DeviceInfo(productName = "SignalSlinger", deviceUniqueId = "ABC123"),
        status = DeviceStatus(daysRemaining = 2, externalBatteryVolts = 13.8),
        settings = DeviceSettings.empty().copy(
            stationId = "W8UM", eventType = EventType.CLASSIC, foxRole = FoxRole.CLASSIC_1,
            startTimeCompact = "261212080000", finishTimeCompact = "261212120000", daysToRun = 2,
            currentTimeCompact = "261212091800", idCodeSpeedWpm = 15, patternCodeSpeedWpm = 10,
            lowFrequencyHz = 3_530_000, mediumFrequencyHz = 3_550_000,
            highFrequencyHz = 3_570_000, beaconFrequencyHz = 3_600_000,
            dtmfPassword = "91234567", lowBatteryThresholdVolts = 3.8, temperatureCalibration = 1234,
        ),
    )

    @Test
    fun disconnectedReviewShowsTheRaceWithoutCapturingLiveOrPrivateFields() {
        val stored = SavedCloneSettings.encode(source, dayOne)
        val review = SavedCloneSettings.review(stored, product = null, now = dayOne)
        val record = assertNotNull(review.usable)
        // Reserve “program” for firmware updates. Cloning changes settings.
        assertContains(review.message, "configure the spare")
        assertEquals(dayOne, record.savedAt)
        assertEquals(source.info.deviceUniqueId, record.sourceUid)
        assertEquals(
            source.settings.copy(currentTimeCompact = null, dtmfPassword = null, lowBatteryThresholdVolts = null, temperatureCalibration = null),
            record.settings,
        )
        // XML preferences must not add indentation to the checksummed payload on restart.
        assertFalse(stored.any { it.isWhitespace() })
        val payload = Base64.decode(stored.substringAfter('.')).decodeToString()
        for (value in listOf("91234567", "daysRemaining", "currentTimeCompact", "externalBatteryVolts", "temperatureCalibration")) {
            assertFalse(payload.contains(value))
        }
        for (value in listOf("ABC123", "FOX 1", "CLASSIC", "W8UM", "15 WPM", "10 WPM",
            "3.530 MHz", "3.550 MHz", "3.570 MHz", "3.600 MHz", "Days to run  2",
            JvmTimeSupport.formatCompactTimestamp(source.settings.startTimeCompact),
            JvmTimeSupport.formatCompactTimestamp(source.settings.finishTimeCompact))) {
            assertContains(review.message, value)
        }
    }

    @Test
    fun reviewHonorsTheDisplayUnitWithoutRoundingAwaySubKilohertzValues() {
        val precise = source.copy(settings = source.settings.copy(beaconFrequencyHz = 3_600_250))
        val review = SavedCloneSettings.review(SavedCloneSettings.encode(precise, dayOne), null, dayOne) { "${it / 1000} kHz" }
        assertContains(review.message, "3530 kHz")
        assertContains(review.message, "3600250 Hz")
    }

    @Test
    fun restoringTheOriginalSourceRequiresConsentForThatExactUnitAndRace() {
        val record = SavedCloneSettings.decode(SavedCloneSettings.encode(source, dayOne))
        val target = source.info.copy(deviceUniqueId = " abc123 ")
        val approval = assertNotNull(CloneSourceRestore.forTarget(record.sourceUid, record.settings, target))
        assertContains(approval.message, "ABC123")
        assertContains(approval.message, "W8UM")
        assertContains(approval.message, "2026-12-12 08:00:00")
        assertContains(approval.message, "overwrite")
        fun verify(
            approved: CloneSourceRestore?,
            info: DeviceInfo = target,
            uid: String? = record.sourceUid,
            settings: DeviceSettings = record.settings,
        ) = CloneSourceRestore.requireCompatibleTarget(record.sourceProduct, uid, settings, info, approved)

        // Cancel and the debug receiver both have no approval. A previous successful
        // operation must not turn the next unconfirmed request into a write.
        assertFailsWith<IllegalStateException> { verify(null) }
        verify(approval)
        assertFailsWith<IllegalStateException> { verify(null) }
        assertFailsWith<IllegalStateException> { verify(approval, target.copy(deviceUniqueId = "different")) }
        assertFailsWith<IllegalStateException> { verify(approval, target.copy(deviceUniqueId = null)) }
        assertFailsWith<IllegalStateException> { verify(approval, target.copy(productName = "Arducon")) }
        assertFailsWith<IllegalStateException> { verify(approval, uid = "new source") }
        assertFailsWith<IllegalStateException> { verify(approval, settings = record.settings.copy(daysToRun = 3)) }
    }

    @Test
    fun aDifferentSpareNeedsNoSourceWarningAndRetainsItsRoleAndClock() {
        val record = SavedCloneSettings.decode(SavedCloneSettings.encode(source, dayOne))
        val info = source.info.copy(deviceUniqueId = "different")
        assertNull(CloneSourceRestore.forTarget(record.sourceUid, record.settings, info))
        CloneSourceRestore.requireCompatibleTarget(record.sourceProduct, record.sourceUid, record.settings, info)
        val spare = DeviceSettings.empty().copy(foxRole = FoxRole.CLASSIC_3, currentTimeCompact = "261213091800")
        val edits = CloneSettingsSupport.buildEditableSettings(
            spare, record.settings, DeviceCapabilities(supportsScheduling = true, supportsFrequencyProfiles = true),
        )
        assertEquals(FoxRole.CLASSIC_3, edits.foxRole.editedValue)
        assertEquals(spare.currentTimeCompact, edits.currentTimeCompact.editedValue)
        assertEquals(source.settings.startTimeCompact, edits.startTimeCompact.editedValue)
        assertEquals(source.settings.finishTimeCompact, edits.finishTimeCompact.editedValue)
        assertEquals(2, edits.daysToRun.editedValue)
        assertEquals(source.settings.lowFrequencyHz, edits.lowFrequencyHz.editedValue)
    }

    @Test
    fun secondDayRemainsUsableButTheFinalFinishMakesTheRecordReadOnly() {
        val saved = SavedCloneSettings.encode(source, dayOne)
        val dayTwo = dayOne.plusDays(1)
        val finalFinish = dayTwo.withHour(12).withMinute(0)
        assertNotNull(SavedCloneSettings.review(saved, null, dayOne.plusHours(5)).usable)
        val record = assertNotNull(SavedCloneSettings.review(saved, "SignalSlinger", dayTwo).usable)
        assertTrue(CloneClock().eventInProgress(record.settings, now = dayTwo))
        assertFalse(CloneClock(Duration.ofHours(3)).scheduleAvailable(record.settings, dayTwo))
        assertTrue(CloneClock().scheduleAvailable(record.settings, finalFinish.minusSeconds(2)))
        assertFalse(CloneClock().scheduleAvailable(record.settings, finalFinish.minusSeconds(1)))
        val expired = SavedCloneSettings.review(saved, null, finalFinish)
        assertNull(expired.usable)
        assertContains(expired.message, "W8UM")
        assertContains(expired.message, "ended")
    }

    @Test
    fun unavailableAndDamagedRecordsCannotBeUsedAndInvalidLoadsCannotBeSaved() {
        val saved = SavedCloneSettings.encode(source, dayOne)
        val payload = Base64.decode(saved.substringAfter('.')).decodeToString().replace("ABC123", "ABC124")
        val modified = saved.substringBefore('.') + "." + Base64.encode(payload.encodeToByteArray())
        for (bad in listOf(null, "", "unrecognized", saved.dropLast(1), modified)) {
            assertNull(SavedCloneSettings.review(bad, null, dayOne).usable)
        }
        val incomplete = source.copy(settings = source.settings.copy(startTimeCompact = null))
        assertFailsWith<IllegalArgumentException> { SavedCloneSettings.encode(incomplete, dayOne) }
        val mismatch = SavedCloneSettings.review(saved, "Arducon", dayOne)
        assertNull(mismatch.usable)
        assertContains(mismatch.message, "SignalSlinger")
    }

    @Test
    fun legacyArduconAndDisabledSchedulesCanBeReviewedWithoutInventingAnIdentity() {
        val legacy = source.copy(
            info = DeviceInfo(productName = "Arducon"),
            settings = source.settings.copy(
                foxRole = null, arduconFoxRoleCode = 3, amToneFrequency = 6,
                finishTimeCompact = source.settings.startTimeCompact, patternCodeSpeedWpm = 0,
                lowFrequencyHz = null, mediumFrequencyHz = null, highFrequencyHz = null, beaconFrequencyHz = null,
            ),
        )
        val saved = SavedCloneSettings.encode(legacy, dayOne)
        val review = SavedCloneSettings.review(saved, "Arducon", dayOne.plusYears(1))
        val record = assertNotNull(review.usable)
        assertNull(record.sourceUid)
        assertEquals(3, record.settings.arduconFoxRoleCode)
        assertEquals(6, record.settings.amToneFrequency)
        assertContains(review.message, "Timed schedule disabled")
        assertContains(review.message, "AM tone  6")
        assertNull(SavedCloneSettings.review(saved, "SignalSlinger", dayOne).usable)
    }

    @Test
    fun editReschedulesAnExpiredRecordWithoutLosingTheSourceWarning() {
        val stored = SavedCloneSettings.encode(source, dayOne)
        val now = dayOne.plusDays(8)
        val old = SavedCloneSettings.review(stored, null, now)
        assertNull(old.usable)
        val record = assertNotNull(old.editable)
        assertFalse(record.editedLocally)
        val editor = SavedCloneEditor(record, useKhz = false)
        val input = editor.initial + mapOf(
            CloneField.START to "2026-12-21 08:00", CloneField.FINISH to "2026-12-21 12:00:25",
            CloneField.DAYS to "3", CloneField.STATION to " w4test ", CloneField.EVENT to "SPRINT",
            CloneField.ID_SPEED to "18", CloneField.PATTERN_SPEED to "8",
            CloneField.LOW to "3.505", CloneField.MEDIUM to "3.552",
            CloneField.HIGH to "3.560", CloneField.BEACON to "3.61125",
        )
        val draft = editor.prepare(input, now)
        assertNull(draft.warning)
        // The original remains a valid, unmodified record if the dialog is cancelled.
        assertEquals("W8UM", record.settings.stationId)
        assertEquals(record.settings, SavedCloneSettings.decode(stored).settings)
        val review = SavedCloneSettings.review(draft.encoded, null, now)
        assertContains(review.message, "Edited locally")
        val edited = assertNotNull(review.usable)
        assertEquals(now, edited.savedAt)
        assertEquals("ABC123", edited.sourceUid)
        assertEquals("SignalSlinger", edited.sourceProduct)
        assertEquals(record.settings.copy(
            startTimeCompact = "261221080000", finishTimeCompact = "261221120025", daysToRun = 3,
            stationId = "W4TEST", eventType = EventType.SPRINT, idCodeSpeedWpm = 18, patternCodeSpeedWpm = 8,
            lowFrequencyHz = 3_505_000, mediumFrequencyHz = 3_552_000, highFrequencyHz = 3_560_000,
            beaconFrequencyHz = 3_611_250,
        ), edited.settings)
        val approval = assertNotNull(CloneSourceRestore.forTarget(record.sourceUid, record.settings, source.info))
        assertFailsWith<IllegalStateException> {
            CloneSourceRestore.requireCompatibleTarget(edited.sourceProduct, edited.sourceUid, edited.settings, source.info, approval)
        }
        assertNotNull(CloneSourceRestore.forTarget(edited.sourceUid, edited.settings, source.info))
        assertNotNull(SavedCloneSettings.review(draft.encoded, "Arducon", now).editable)
        assertNull(SavedCloneSettings.review(draft.encoded, "Arducon", now).usable)
    }

    @Test
    fun editsRejectBadDatesSpeedsFrequenciesAndUnrepresentableIds() {
        val record = SavedCloneSettings.decode(SavedCloneSettings.encode(source, dayOne))
        val editor = SavedCloneEditor(record, useKhz = true)
        for ((field, bad) in listOf(
            CloneField.STATION to "ID\nGO 1", CloneField.STATION to "A B C",
            CloneField.STATION to "01234567890123456789", CloneField.EVENT to "UNKNOWN",
            CloneField.START to "2026-02-30 11:00", CloneField.START to "2126-12-12 07:00",
            CloneField.FINISH to "2026-12-12 07:30", CloneField.FINISH to "2026-12-13 08:00",
            CloneField.DAYS to "0", CloneField.DAYS to "101", CloneField.DAYS to "3.1",
            CloneField.ID_SPEED to "4", CloneField.PATTERN_SPEED to "21",
            CloneField.LOW to "3499", CloneField.MEDIUM to "3.550", CloneField.HIGH to "3701", CloneField.BEACON to "",
        )) {
            assertFailsWith<IllegalArgumentException>("$field $bad") {
                editor.prepare(editor.initial + (field to bad), dayOne)
            }
        }
        assertFailsWith<IllegalArgumentException> { editor.prepare(editor.initial, dayOne) }
        assertNull(SavedCloneSettings.review("invalid", null).editable)
    }

    @Test
    fun editingAScheduleWarnsBeforePastDisabledOrCompletedTimes() {
        val editor = SavedCloneEditor(SavedCloneSettings.decode(SavedCloneSettings.encode(source, dayOne)), false)
        fun editStart(value: String, now: LocalDateTime = dayOne) =
            editor.prepare(editor.initial + (CloneField.START to value), now)
        val earlier = editStart("2026-12-12 07:30")
        assertContains(assertNotNull(earlier.warning), "past")
        assertEquals("261212073000", assertNotNull(SavedCloneSettings.review(earlier.encoded, null, dayOne).usable).settings.startTimeCompact)
        assertContains(assertNotNull(editStart("2026-12-12 12:00").warning), "disable")
        val finished = editStart("2026-12-12 07:30", dayOne.plusDays(3))
        assertContains(assertNotNull(finished.warning), "ended")
        assertNull(SavedCloneSettings.review(finished.encoded, null, dayOne.plusDays(3)).usable)
    }

    @Test
    fun changingProfilesRequiresNewBanksAndKeepsExactFrequencyAndRoleSpecificSpeed() {
        val classic = source.copy(settings = source.settings.copy(
            mediumFrequencyHz = null, highFrequencyHz = null, beaconFrequencyHz = 3_600_251,
        ))
        val editor = SavedCloneEditor(SavedCloneSettings.decode(SavedCloneSettings.encode(classic, dayOne)), true)
        assertEquals("3600.251", editor.initial[CloneField.BEACON])
        val edited = editor.prepare(editor.initial + (CloneField.STATION to ""), dayOne)
        val settings = SavedCloneSettings.decode(edited.encoded).settings
        assertNull(settings.mediumFrequencyHz)
        assertEquals("", settings.stationId)
        assertEquals(3_600_251, settings.beaconFrequencyHz)
        val foxoring = editor.initial + (CloneField.EVENT to "FOXORING")
        assertFailsWith<IllegalArgumentException> { editor.prepare(foxoring, dayOne) }
        val complete = foxoring + mapOf(
            CloneField.MEDIUM to "3550", CloneField.HIGH to "3570", CloneField.PATTERN_SPEED to "",
        )
        val changed = SavedCloneSettings.decode(editor.prepare(complete, dayOne).encoded)
        assertEquals(EventType.FOXORING, changed.settings.eventType)
        assertEquals(classic.settings.patternCodeSpeedWpm, changed.settings.patternCodeSpeedWpm)
    }

    @Test
    fun editingArduconLeavesTheRoleAndToneAlone() {
        val legacy = source.copy(info = DeviceInfo(productName = "Arducon"), settings = source.settings.copy(
            foxRole = null, arduconFoxRoleCode = 3, amToneFrequency = 6, patternCodeSpeedWpm = 0,
            lowFrequencyHz = null, mediumFrequencyHz = null, highFrequencyHz = null, beaconFrequencyHz = null,
        ))
        val record = SavedCloneSettings.decode(SavedCloneSettings.encode(legacy, dayOne))
        val editor = SavedCloneEditor(record, false)
        assertEquals(setOf(CloneField.STATION, CloneField.START, CloneField.FINISH, CloneField.DAYS, CloneField.ID_SPEED), editor.initial.keys)
        val edit = editor.prepare(editor.initial + (CloneField.ID_SPEED to "12"), dayOne)
        val updated = SavedCloneSettings.decode(edit.encoded)
        assertNull(updated.sourceUid)
        assertEquals(record.settings.copy(idCodeSpeedWpm = 12), updated.settings)
    }
}
