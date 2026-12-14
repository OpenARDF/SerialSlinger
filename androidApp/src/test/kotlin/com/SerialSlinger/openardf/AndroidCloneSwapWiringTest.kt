@file:Suppress("PackageName")

package com.SerialSlinger.openardf

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidCloneSwapWiringTest {
    @Test
    fun debugClockEditsUseTheForegroundPowerDialog() {
        val source = File(System.getProperty("serialslinger.repoRoot"), "androidApp/src/main/kotlin/com/SerialSlinger/openardf")
        val activity = source.resolve("MainActivity.kt").readText()
        val receiver = source.resolve("AndroidDebugCommandReceiver.kt").readText()
        val clockEdit = receiver.substringAfter("ACTION_SET_CURRENT_TIME ->").substringBefore("ACTION_SET_START_TIME ->")
        assertEquals(2, Regex("confirmPower = clockPowerPrompt").findAll(clockEdit).count())
        assertTrue(activity.substringAfter("override fun onResume()").substringBefore("override fun onPause()")
            .contains("AndroidDebugCommandReceiver.clockPowerPrompt = ::confirmClockPower"))
        assertTrue(activity.substringAfter("override fun onPause()").substringBefore("override fun onDestroy()")
            .contains("AndroidDebugCommandReceiver.clockPowerPrompt = null"))
    }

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
        // Only the foreground operator can authorize the original source, never a debug command.
        assertTrue(actions.contains("confirmSourceRestore(restore, uiState, ::proceed)"))
        assertTrue(actions.contains("approved && activityResumed"))
        assertTrue(controller.substringAfter("val targetRefresh =").substringBefore("val editable =").contains("CloneSourceRestore.requireCompatibleTarget("))
        assertEquals(1, Regex("""AndroidSessionController\.runCloneTimedEventSettings\(""").findAll(activity).count())
        assertTrue(activity.substringAfter("private fun runCloneWithStatusModal(").contains("selectedSnapshot = selectedSnapshot"))
        assertEquals(1, Regex("""\brunCloneTimedEventSettings\(""").findAll(controller).count())
        assertEquals(1, Regex("""FirmwareCloneSession\.cloneFromTemplate\(""").findAll(controller).count())
        val beforeClone = controller.substringAfter("val confirmed = DeviceSessionController.confirmCloneTarget(")
            .substringBefore("FirmwareCloneSession.cloneFromTemplate(")
        assertTrue(beforeClone.contains("if (!confirmed) throw ClonePowerDeclined()"))
        assertTrue(activity.contains("confirmPower = { message -> confirmTargetPower("))
        val clockChoice = activity.substringAfter("private fun maybeRunCloneWithClockWarning(").substringAfter("if (isSignalSlinger) {")
            .substringBefore("} else {")
        assertTrue(clockChoice.contains("syncClockToSystem = true"))
        assertFalse(clockChoice.contains("runCurrentTimeSystemSync("))
        for (operation in listOf("runCurrentTimeSystemSync", "runCurrentTimeSubmit")) {
            val preflight = controller.substringAfter("fun $operation(").substringBefore("val result = runWithResolvedTransport(")
            assertTrue(preflight.contains("if (!allowClockWrite("))
        }
        assertTrue(controller.contains("DeviceSessionController.reloadReplacementSettings("))

        val rendering = activity.substringAfter("private fun renderContent(").substringBefore("val mainRow = tabletRow()")
        assertTrue(rendering.contains("val timedEventSettings = loadedSettings"))
        assertFalse(rendering.contains("uiState.cloneTemplateSettings"))
    }
}
