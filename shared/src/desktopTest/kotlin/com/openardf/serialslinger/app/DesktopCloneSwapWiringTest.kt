package com.openardf.serialslinger.app

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopCloneSwapWiringTest {
    @Test
    fun theSwingCloneButtonOwnsTheOnlyOperatorPathToCloneWrites() {
        val app = File(
            System.getProperty("serialslinger.repoRoot"),
            "shared/src/desktopMain/kotlin/com/openardf/serialslinger/app/SerialSlingerDesktopApp.kt",
        ).readText()

        // The shared fake-serial test covers the retry and the write guard. Keep the
        // production Swing wiring covered even on a headless test runner.
        assertEquals(3, Regex("""\bcloneTimedEventSettings\(""").findAll(app).count())
        assertTrue(app.contains("submitButton.addActionListener { loadedSnapshot?.let { cloneTimedEventSettings(it) } }"))
        assertTrue(app.contains("cloneTimedEventSettings(selectedSnapshot, skipClockWarning = true, approvedRestore = restore)"))
        // Same-source confirmation must precede clock adjustment and be verified again after the read.
        val clone = app.substringAfter("private fun cloneTimedEventSettings(")
        assertTrue(clone.substringBefore("maybeShowCloneClockReminder(").contains("CloneSourceRestore.action"))
        assertTrue(clone.substringAfter("val targetRefresh =").substringBefore("val editable =").contains("CloneSourceRestore.requireCompatibleTarget("))
        assertEquals(1, Regex("""FirmwareCloneSession\.cloneFromTemplate\(""").findAll(app).count())
        val beforeClone = app.substringAfter("val confirmed = DeviceSessionController.confirmCloneTarget(")
            .substringBefore("FirmwareCloneSession.cloneFromTemplate(")
        assertTrue(beforeClone.contains("confirmTargetPower(message,"))
        assertTrue(beforeClone.substringAfter("if (!confirmed)").contains("return@runInBackground"))
        for (operation in listOf("syncDeviceTimeToSystem", "setDeviceTimeToSelection")) {
            val preflight = app.substringAfter("private fun $operation(").substringBefore("runInBackground(")
            assertTrue(preflight.contains("if (!confirmClockPower(snapshot, transport))"))
        }
        assertTrue(app.contains("DeviceSessionController.verifyCloneTarget("))
        assertTrue(app.contains("replacementIdentity = observedIdentity"))
        assertTrue(app.contains("DeviceSessionController.reloadReplacementSettings("))
    }
}
