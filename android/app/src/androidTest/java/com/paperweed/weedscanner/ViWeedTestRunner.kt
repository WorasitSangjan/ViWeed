package com.paperweed.weedscanner

import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnitRunner
import java.io.File
import org.junit.runner.Description
import org.junit.runner.Result
import org.junit.runner.notification.RunListener

/**
 * Test runner for the phone tests. Adds [TestOutputCleanup], so a test run leaves no files behind on the phone.
 * Start a run with `-e keepTestOutputs true` to keep the screenshots and reports for a review
 * (pull them from cache/test_outputs, then run once more without the flag, or delete them by hand).
 */
class ViWeedTestRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle) {
        val listeners = listOfNotNull(arguments.getString("listener"), TestOutputCleanup::class.java.name)
        arguments.putString("listener", listeners.joinToString(","))
        super.onCreate(arguments)
    }
}

/** Every screenshot, report and temporary clip a phone test writes goes in this folder (cache/test_outputs). */
fun testOutputDir(): File =
    File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "test_outputs").apply { mkdirs() }

fun testOutput(name: String): File = File(testOutputDir(), name)

/**
 * After a run: empties cache/test_outputs, deletes detection videos (and their _tracking.jsonl) that tests
 * added to scan_videos during the run, and deletes test settings files (names with "_test_").
 * Videos that were there before the run and the app's own settings are never touched.
 */
class TestOutputCleanup : RunListener() {
    private var videosBefore: Set<String> = emptySet()

    private fun scanVideos(): File? =
        InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)?.let { File(it, "scan_videos") }

    override fun testRunStarted(description: Description?) {
        videosBefore = scanVideos()?.list()?.toSet().orEmpty()
    }

    override fun testRunFinished(result: Result?) {
        if (InstrumentationRegistry.getArguments().getString("keepTestOutputs") == "true") return
        testOutputDir().deleteRecursively()
        scanVideos()?.listFiles()?.filter { it.name !in videosBefore }?.forEach { it.delete() }
        // Settings files that tests make start with "<name>_test_"; the app's own files never contain "_test_".
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.applicationInfo.dataDir, "shared_prefs").list().orEmpty()
            .filter { "_test_" in it && it.endsWith(".xml") }
            .forEach { context.deleteSharedPreferences(it.removeSuffix(".xml")) }
    }
}
