package com.paperweed.weedscanner

import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Detection runs in AnalysisService: progress is shown in a notification, a second start is refused, and Stop ends
 * the run with nothing saved and no half-written files. Only the Stop path is run, so the phone's saves are not
 * changed. Video: -e sourceVideoPath, or the row video import_20261113_152724.mp4.
 */
class BackgroundAnalysisTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test(timeout = 300_000)
    fun runsInTheBackgroundAndStopsCleanly() {
        val source = InstrumentationRegistry.getArguments().getString("sourceVideoPath")
            ?: File(context.getExternalFilesDir(null), "row_videos/import_20261113_152724.mp4").path
        val scanVideos = File(context.getExternalFilesDir(null), "scan_videos")
        val filesBefore = scanVideos.list()?.toSet().orEmpty()
        val runner = AnalysisRunner.get(context)
        val video = SavedRowVideo(1L, source, RowMetadata(cameraHeightMeters = "0.82", tiltDegrees = "-12"), 60L)

        assertTrue(runner.start(video, ScanQuality.Fast))
        assertFalse("Only one detection at a time", runner.start(video, ScanQuality.Fast))
        waitFor("progress") {
            check(runner.state.value.isRunning) { "Detection ended early: ${runner.state.value.message}" }
            (runner.progress.value ?: 0) >= 2
        }
        assertTrue(runner.state.value.isRunning)
        val notifications = context.getSystemService(NotificationManager::class.java)
        waitFor("progress notification") { notifications.activeNotifications.any { it.id == 4201 } }

        runner.stop()
        waitFor("stop") { runner.progress.value == null }
        assertEquals("Detection stopped", runner.lastOutcome?.message)
        assertEquals("Detection stopped", runner.state.value.message)
        assertNull("Nothing is saved", runner.lastSaved.value)
        assertEquals("No half-written files", filesBefore, scanVideos.list()?.toSet().orEmpty())
        waitFor("service ends") { notifications.activeNotifications.none { it.id == 4201 } }
        notifications.cancel(4202)
    }

    private fun waitFor(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 240_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for $what" }
            Thread.sleep(200)
        }
    }
}
