@file:Suppress("PackageName")

package com.SerialSlinger.openardf

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidCloneSwapWiringTest {
    @Test
    fun theAndroidCloneButtonOwnsTheOnlyOperatorPathToCloneWrites() {
        val source = File(System.getProperty("serialslinger.repoRoot"), "androidApp/src/main/kotlin/com/SerialSlinger/openardf")
        val activity = source.resolve("MainActivity.kt").readText()
        val controller = source.resolve("AndroidSessionController.kt").readText()

        // The shared fake-serial test exercises command behavior. This check will also fail
        // if an Android listener or automatic reload is wired directly to the clone path.
        assertEquals(2, Regex("""\bmaybeRunCloneWithClockWarning\(""").findAll(activity).count())
        val actions = activity.substringAfter("private fun headerCloneControls(").substringBefore("private fun confirmCloneTemplateReplacement(")
        assertTrue(actions.substringAfter("weightedButton(presentation.cloneLabel").contains("maybeRunCloneWithClockWarning("))
        assertEquals(1, Regex("""AndroidSessionController\.runCloneTimedEventSettings\(""").findAll(activity).count())
        assertTrue(activity.substringAfter("private fun runCloneWithStatusModal(").contains("selectedSnapshot = selectedSnapshot"))
        assertEquals(1, Regex("""\brunCloneTimedEventSettings\(""").findAll(controller).count())
        assertEquals(1, Regex("""FirmwareCloneSession\.cloneFromTemplate\(""").findAll(controller).count())
        assertTrue(controller.contains("DeviceSessionController.verifyCloneTarget(transport, expectedSnapshot, targetSnapshot"))
        assertTrue(controller.contains("DeviceSessionController.reloadReplacementSettings("))

        val rendering = activity.substringAfter("private fun renderContent(").substringBefore("val mainRow = tabletRow()")
        assertTrue(rendering.contains("val timedEventSettings = loadedSettings"))
        assertFalse(rendering.contains("uiState.cloneTemplateSettings"))
    }
}
