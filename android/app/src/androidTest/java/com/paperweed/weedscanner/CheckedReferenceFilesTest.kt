package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.reference.HerbicideMatrix
import com.paperweed.weedscanner.reference.ReferenceData
import com.paperweed.weedscanner.ui.parseGuidanceSummaries
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The herbicide matrix and guidance summaries load only as sealed after the 2026-11-16 source check. */
class CheckedReferenceFilesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun asset(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }

    @Test fun allFourReferenceFilesLoad() {
        assertNotNull(ReferenceData.productCatalog(context))
        assertNotNull(ReferenceData.scenarioCatalog(context))
        ReferenceData.herbicideMatrix(context)
        assertEquals(39, ReferenceData.guidanceSummaries(context).size)
    }

    @Test fun handEditsAreRefused() {
        val matrix = JSONObject(asset("herbicide_rules.json")).put("regionScopeNote", "Edited without a check.")
        assertTrue(runCatching { HerbicideMatrix(matrix.toString()) }.isFailure)
        val summaries = JSONObject(asset("guidance_summaries.json"))
        summaries.getJSONArray("entries").getJSONObject(0).put("bullets", org.json.JSONArray(listOf("Edited.")))
        assertTrue(runCatching { parseGuidanceSummaries(summaries.toString()) }.isFailure)
    }

    @Test fun everyCitedSourceExistsAndHeaderNamesTheChecker() {
        val matrix = JSONObject(asset("herbicide_rules.json"))
        assertTrue(matrix.getString("reviewedBy").startsWith("Claude"))
        assertEquals(6, matrix.getJSONArray("sources").length())
        HerbicideMatrix(matrix.toString()) // validation includes every sourceIds reference
    }
}
