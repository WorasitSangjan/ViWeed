package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

class GrowerContextPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val preferences = context.getSharedPreferences("weedscanner_analysis_history", 0)
    private val result = AnalysisResult(12, 7, 5, framesScanned = 20, videoDurationSeconds = 10,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
    private val answers = GrowerContext(VineAge.Mixed, VineGrowthStage.AfterHarvest, HarvestExpectation.No, 1000,
        vineyardCountry = "United States", vineyardRegion = "California")
    private fun record(id: Long) = SavedAnalysisRecord(id, 1, "same_source.mp4", 10,
        RowMetadata(locationLabel = "North vineyard", fovSource = "Manual input"), result)

    @Test fun allAnswerCombinationsRoundTripAndUnsupportedDataDoesNotInventAnswers() {
        for (age in VineAge.entries) for (stage in VineGrowthStage.entries) for (harvest in HarvestExpectation.entries) {
            val value = GrowerContext(age, stage, harvest, 1234)
            assertEquals(value, value.toStoredGrowerContext().fromStoredGrowerContext())
        }
        assertNull("".fromStoredGrowerContext())
        assertNull("{bad json}".fromStoredGrowerContext())
        assertNull(answers.toStoredGrowerContext().replace("Mixed", "Unrecognized").fromStoredGrowerContext())
        assertNull(answers.toStoredGrowerContext().replace("\"schemaVersion\":1", "\"schemaVersion\":99").fromStoredGrowerContext())
        assertEquals(999, answers.copy(guidanceVersion = 999).toStoredGrowerContext().fromStoredGrowerContext()!!.guidanceVersion)
    }

    @Test fun savingTargetsAnalysisIdNotSharedSourceVideoAndPreservesResults() {
        try {
            val store = AnalysisHistoryStore(context)
            store.save(listOf(record(100), record(200)))
            val saved = store.saveGrowerContext(100, answers)!!
            assertEquals(answers, saved.single { it.id == 100L }.growerContext)
            assertNull(saved.single { it.id == 200L }.growerContext)
            assertTrue(saved.all { it.result == result })
            assertEquals(saved, AnalysisHistoryStore(context).load())
            val before = preferences.getString("saved_analysis_records", "")
            assertNull(store.saveGrowerContext(999, answers))
            assertEquals(before, preferences.getString("saved_analysis_records", ""))
        } finally { preferences.edit().clear().commit() }
    }

    @Test fun locationRoundTripsWithoutLosingLegacyOrUnknownAnswers() {
        assertEquals(answers, answers.toStoredGrowerContext().fromStoredGrowerContext())
        val legacy = JSONObject(answers.toStoredGrowerContext()).apply {
            remove("vineyardCountry")
            remove("vineyardRegion")
        }.toString()
        assertEquals(answers.copy(vineyardCountry = "", vineyardRegion = ""), legacy.fromStoredGrowerContext())
        val malformedLocation = JSONObject(answers.toStoredGrowerContext())
            .put("vineyardCountry", JSONObject.NULL).put("vineyardRegion", 123).toString()
        assertEquals(answers.copy(vineyardCountry = "", vineyardRegion = ""), malformedLocation.fromStoredGrowerContext())
        val imported = answers.copy(vineyardCountry = " New Zealand ", vineyardRegion = " Marlborough ")
        assertEquals(imported.copy(vineyardCountry = "New Zealand", vineyardRegion = "Marlborough"),
            imported.toStoredGrowerContext().fromStoredGrowerContext())
        val unusual = answers.copy(vineyardCountry = "C\u00f4te d'Ivoire", vineyardRegion = "A|B\u001F\"C\"")
        assertEquals(unusual, unusual.toStoredGrowerContext().fromStoredGrowerContext())
    }

    @Test fun oldMalformedAndFutureContextsDoNotLoseAnalysisHistory() {
        try {
            val store = AnalysisHistoryStore(context)
            store.save(listOf(record(100).copy(growerContext = answers)))
            val parts = preferences.getString("saved_analysis_records", "")!!.split('\u001F')
            for (raw in listOf(parts.take(63).joinToString("\u001F"),
                (parts.take(63) + "broken").joinToString("\u001F"))) {
                preferences.edit().putString("saved_analysis_records", raw).commit()
                val loaded = store.load().single()
                assertEquals(record(100), loaded)
                assertNull(loaded.growerContext)
            }
        } finally { preferences.edit().clear().commit() }
    }
}
