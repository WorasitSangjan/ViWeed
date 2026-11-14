package com.paperweed.weedscanner

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class CoverTargetPersistenceTest {
    // Instrumentation runs under the app UID: isolate real disk writes by name,
    // rather than using the test APK's differently owned data directory.
    private val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        override fun getSharedPreferences(name: String, mode: Int) =
            super.getSharedPreferences("cover_target_test_$name", mode)
    }
    private val preferences = context.getSharedPreferences("weedscanner_analysis_history", 0)
    private val result = AnalysisResult(10, 6, 4, framesScanned = 20, videoDurationSeconds = 10,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
    private fun record(id: Long) = SavedAnalysisRecord(id, 1, "same-source.mp4", 10,
        RowMetadata(fovSource = "Manual input"), result,
        GrowerContext(VineAge.TwoYears, VineGrowthStage.BeforeBudbreak, HarvestExpectation.No, 1000))

    @Test fun targetIsSavedForOneAnalysisAndOtherSavedDataIsPreserved() {
        try {
            val store = AnalysisHistoryStore(context)
            store.save(listOf(record(100), record(200)))
            val saved = store.saveCoverTarget(100, 10.0)!!
            assertEquals(record(100).copy(personalCoverTargetPercent = 10.0), saved.single { it.id == 100L })
            assertEquals(record(200), saved.single { it.id == 200L })
            assertEquals(saved, AnalysisHistoryStore(context).load())
            assertEquals(listOf(record(200), record(100)), store.saveCoverTarget(100, null))
        } finally { preferences.edit().clear().commit() }
    }

    @Test fun invalidOrMissingTargetsNeverReplaceTheExistingValueWithZero() {
        try {
            val store = AnalysisHistoryStore(context)
            store.save(listOf(record(100).copy(personalCoverTargetPercent = 10.0)))
            val before = preferences.getString("saved_analysis_records", "")
            for (value in listOf(-1.0, 100.1, Double.NaN, Double.POSITIVE_INFINITY)) {
                assertNull(store.saveCoverTarget(100, value))
                assertEquals(before, preferences.getString("saved_analysis_records", ""))
            }
            assertNull(store.saveCoverTarget(999, 20.0))
            assertEquals(before, preferences.getString("saved_analysis_records", ""))
        } finally { preferences.edit().clear().commit() }
    }

    @Test fun oldRecordsAndMalformedTargetsStayReadableAndUnset() {
        try {
            val store = AnalysisHistoryStore(context)
            store.save(listOf(record(100).copy(personalCoverTargetPercent = 10.0)))
            val parts = preferences.getString("saved_analysis_records", "")!!.split('\u001F')
            for (raw in listOf(parts.take(64).joinToString("\u001F"),
                (parts.take(64) + "NaN").joinToString("\u001F"),
                (parts.take(64) + "101").joinToString("\u001F"))) {
                preferences.edit().putString("saved_analysis_records", raw).commit()
                assertEquals(record(100), store.load().single())
            }
            for (target in listOf(0.0, 100.0)) {
                store.save(listOf(record(100).copy(personalCoverTargetPercent = target)))
                assertEquals(target, store.load().single().personalCoverTargetPercent!!, 0.0)
            }
        } finally { preferences.edit().clear().commit() }
    }
}
