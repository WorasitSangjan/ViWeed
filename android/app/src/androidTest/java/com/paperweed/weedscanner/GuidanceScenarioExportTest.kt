package com.paperweed.weedscanner

import androidx.test.platform.app.InstrumentationRegistry
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.guidanceCopy
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Exports illustrative inputs through production rules without saving analyses. */
class GuidanceScenarioExportTest {
    @Test fun exportCurrentGuidanceScenarios() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = ReferenceData.herbicideMatrix(context)
        val catalog = requireNotNull(ReferenceData.productCatalog(context))
        val scenarioCatalog = requireNotNull(ReferenceData.scenarioCatalog(context))
        val summaries = ReferenceData.guidanceSummaries(context)
        val scenarios = JSONArray()
        fun add(id: String, title: String, monocots: Int, dicots: Int, ground: Double?,
            grassArea: Double?, broadleafArea: Double?, age: VineAge, stage: VineGrowthStage,
            harvest: HarvestExpectation, country: String = "US", state: String = "CA") {
            val weedArea = if (grassArea == null || broadleafArea == null) null else grassArea + broadleafArea
            val recommendation = store.recommend(monocots, dicots, monocots + dicots,
                ground, weedArea, grassArea, broadleafArea)
            val answers = GrowerContext(age, stage, harvest, 1L, vineyardCountry = country, vineyardRegion = state)
            val profile = when {
                monocots > 0 && dicots > 0 -> DetectedWeedProfile.Mixed
                monocots > 0 -> DetectedWeedProfile.Grass
                dicots > 0 -> DetectedWeedProfile.Broadleaf
                else -> DetectedWeedProfile.None
            }
            val guidance = scenarioCatalog.assess(answers, profile, scenarioCatalog.reviewedOn)
            assertEquals(null, guidance.error)
            val report = catalog.assess(answers, monocots, dicots, catalog.reviewedOn)
            val options = recommendationOptions(recommendation).filterNot { it.typeLabel == "Combined alternative" }
            scenarios.put(JSONObject().put("id", id).put("title", title)
                .put("monocots", monocots).put("dicots", dicots)
                .put("area", MeasurementUnits.US.area(weedArea))
                .put("surveyedArea", MeasurementUnits.US.area(ground))
                .put("age", age.label).put("stage", stage.label).put("harvest", harvest.label)
                .put("country", country.ifBlank { "Not provided" }).put("region", state.ifBlank { "Not provided" })
                .put("options", JSONArray(options.map { option -> JSONObject()
                    .put("type", option.typeLabel).put("category", option.category)
                    .put("cover", formatPercent(option.percentGroundCover))
                    .put("areaIssue", option.coverageTier == "Check area inputs")
                    .put("wording", JSONArray(guidanceCopy(option.outputWording, summaries).bullets))
                    .put("ingredients", JSONArray(option.activeIngredients))
                    .put("precautions", JSONArray(guidanceCopy(option.safetyGate, summaries).bullets))
                }))
                .put("scenarioDatabaseVersion", scenarioCatalog.version)
                .put("scenarioRuleIds", JSONArray(guidance.rules.map { it.id }))
                .put("vineProtection", JSONArray(guidance.rules.filter {
                    it.topic in setOf(VineyardAdviceTopic.Age, VineyardAdviceTopic.Stage)
                }.map { it.text }))
                .put("weedChecks", guidance.rules.single { it.topic == VineyardAdviceTopic.Weed }.text)
                .put("localChecks", guidance.rules.single { it.topic == VineyardAdviceTopic.Location }.text)
                .put("areaReason", recommendation.coverageBasis)
                .put("harvestPrecaution", guidance.rules.single { it.topic == VineyardAdviceTopic.Harvest }.text)
                .put("productMessage", report.message)
                .put("products", JSONArray(report.assessments.groupBy { it.product }.map { (product, assessments) ->
                    JSONObject().put("name", product.name).put("ingredient", product.ingredient)
                        .put("labelUrl", product.labelUrl).put("reviewedOn", catalog.reviewedOn.toString())
                        .put("uses", JSONArray(assessments.map { assessment -> JSONObject()
                            .put("title", assessment.use.title).put("status", assessment.status.label)
                            .put("reasons", JSONArray(assessment.reasons))
                        }))
                })))
        }
        add("grass", "Grass weeds · established vines", 40, 0, 100.0, 3.0, 0.0,
            VineAge.FiveOrMore, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes)
        add("young", "Broadleaf weeds · first-year vines", 0, 30, 100.0, 0.0, 4.0,
            VineAge.FirstYear, VineGrowthStage.BudbreakToFlowering, HarvestExpectation.No)
        add("dormant", "Mixed weeds · before budbreak", 20, 30, 100.0, 2.0, 4.0,
            VineAge.FiveOrMore, VineGrowthStage.BeforeBudbreak, HarvestExpectation.Yes, state = "OR")
        add("mixed", "Mixed weeds · fruit development", 20, 30, 100.0, 2.0, 4.0,
            VineAge.FiveOrMore, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes)
        add("missing", "Missing area and vineyard information", 20, 30, null, null, null,
            VineAge.Unknown, VineGrowthStage.Unknown, HarvestExpectation.Unknown, country = "", state = "")
        add("outside", "Vineyard outside the United States", 0, 30, 100.0, 0.0, 4.0,
            VineAge.FiveOrMore, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes, country = "Canada", state = "Ontario")
        add("none", "No weeds counted", 0, 0, 100.0, 0.0, 0.0,
            VineAge.FiveOrMore, VineGrowthStage.AfterHarvest, HarvestExpectation.No, state = "WA")
        add("area", "Inconsistent area estimates", 40, 0, 100.0, 160.0, 0.0,
            VineAge.FiveOrMore, VineGrowthStage.FruitDevelopment, HarvestExpectation.Yes)
        assertEquals(8, scenarios.length())
        assertNotNull(catalog)
        instrumentation.sendStatus(2, android.os.Bundle().apply { putString("scenario_json", scenarios.toString()) })
    }
}

/** Each weed-type option plus the overall one, as the old result card listed them (copied from app code, 2026-11-17). */
private fun recommendationOptions(treatment: TreatmentRecommendation): List<TypeRecommendation> = treatment.typeBreakdown +
    TypeRecommendation(
        typeLabel = if (treatment.typeBreakdown.isEmpty()) when (treatment.weedProfile) {
            "monocot" -> "Monocot (grass) weeds"
            "dicot" -> "Dicot (broadleaf) weeds"
            "mixed" -> "Mixed weeds"
            else -> "Detection review"
        } else "Combined alternative",
        weedCanopyAreaM2 = treatment.weedCanopyAreaM2,
        surveyedGroundAreaM2 = treatment.surveyedGroundAreaM2,
        percentGroundCover = treatment.percentGroundCover,
        coverageTier = treatment.coverageTier,
        coverageBasis = treatment.coverageBasis,
        category = treatment.category,
        outputWording = treatment.outputWording,
        activeIngredients = treatment.activeIngredients,
        requiredInputsBeforeProductOrRate = treatment.requiredInputsBeforeProductOrRate,
        safetyGate = treatment.safetyGate,
    )

private fun formatPercent(percent: Double?): String =
    if (percent == null || !percent.isFinite()) "Unavailable" else "%.2f%%".format(Locale.US, percent)
