@file:Suppress("PackageName")

package com.SerialSlinger.openardf

import com.openardf.serialslinger.model.*
import kotlin.test.*

class AndroidCloneTemplateMemoryTest {
    private val fox4 = DeviceSnapshot(
        info = DeviceInfo(deviceUniqueId = "42348279800081200106014200000000"),
        settings = DeviceSettings.empty().copy(startTimeCompact = "260916071000", finishTimeCompact = "260916072000"),
        status = DeviceStatus(daysRemaining = 1),
    )
    private val fox2 = fox4.copy(
        info = DeviceInfo(deviceUniqueId = "42348279800053200112011900000000"),
        settings = fox4.settings.copy(startTimeCompact = "260912122000", finishTimeCompact = "260912132000"),
        status = DeviceStatus(daysRemaining = 0),
    )

    @Test fun restoredSourceSurvivesTargetProbesAndFirmwareReloads() {
        val source = fox4.copy(
            info = fox4.info.copy(productName = "SignalSlinger"),
            settings = fox4.settings.copy(
                eventType = EventType.CLASSIC, foxRole = FoxRole.CLASSIC_4,
                idCodeSpeedWpm = 12, patternCodeSpeedWpm = 10,
                lowFrequencyHz = 3_520_000, beaconFrequencyHz = 3_600_000,
            ),
        )
        val saved = SavedCloneSettings.decode(SavedCloneSettings.encode(source))
        for (connectFirst in listOf(false, true)) {
            val memory = AndroidCloneTemplateMemory()
            if (connectFirst) memory.seedIfEmpty(fox2)
            memory.useSaved(saved)
            memory.seedIfEmpty(fox2)
            assertEquals(source.settings, memory.settings)
            assertEquals(fox4.info.deviceUniqueId, memory.sourceDeviceUniqueId)
            assertEquals("SignalSlinger", memory.sourceProduct)
            assertNull(memory.daysRemaining)
            assertTrue(memory.timedEventEditsLocked)
            memory.load(fox2)
            assertEquals(fox2.info.deviceUniqueId, memory.sourceDeviceUniqueId)
            assertEquals(fox2.settings, memory.settings)
        }
    }

    @Test fun updatingTheNextFoxPreservesTheSourceScheduleAndAllowsCloning() {
        val template = AndroidCloneTemplateMemory()
        template.seedIfEmpty(fox4)
        template.timedEventEditsLocked = true
        template.seedIfEmpty(fox2)

        assertEquals(fox4.settings, template.settings)
        assertEquals(fox4.info.deviceUniqueId, template.sourceDeviceUniqueId)
        assertEquals(1, template.daysRemaining)
        assertTrue(template.timedEventEditsLocked)
        CloneDeviceIdentitySupport.requireDifferentDevice(template.sourceDeviceUniqueId, fox2.info.deviceUniqueId)
        assertFailsWith<IllegalStateException> {
            CloneDeviceIdentitySupport.requireDifferentDevice(template.sourceDeviceUniqueId, fox4.info.deviceUniqueId)
        }
    }

    @Test fun updatingTheSourceOrFailingToReloadCannotDiscardTemplateEdits() {
        val template = AndroidCloneTemplateMemory()
        template.seedIfEmpty(fox4)
        val edited = fox4.settings.copy(finishTimeCompact = "260916082000")
        template.settings = edited
        template.seedIfEmpty(fox4)
        template.seedIfEmpty(null)
        assertEquals(edited, template.settings)
        assertEquals(fox4.info.deviceUniqueId, template.sourceDeviceUniqueId)
    }

    @Test fun firstSuccessfulReloadCanSeedALegacyTemplateWithoutAUid() {
        val template = AndroidCloneTemplateMemory()
        template.seedIfEmpty(null)
        assertNull(template.settings)
        template.seedIfEmpty(fox4.copy(info = DeviceInfo()))
        template.seedIfEmpty(fox2)
        assertEquals(fox4.settings, template.settings)
        assertNull(template.sourceDeviceUniqueId)
        assertEquals(1, template.daysRemaining)
    }
}
