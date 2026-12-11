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
        assertTrue(app.contains("cloneTimedEventSettings(selectedSnapshot, skipClockWarning = true)"))
        assertEquals(1, Regex("""FirmwareCloneSession\.cloneFromTemplate\(""").findAll(app).count())
        assertTrue(app.contains("DeviceSessionController.verifyCloneTarget("))
        assertTrue(app.contains("replacementIdentity = observedIdentity"))
        assertTrue(app.contains("DeviceSessionController.reloadReplacementSettings("))
    }
}
