package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import org.junit.Assert.*
import org.junit.Test

class GuidanceSentencePatternsTest {
    private fun group(label: String, area: Double?) = TypeRecommendation(label, weedCanopyAreaM2 = area,
        category = "Saved category", outputWording = "Saved wording", activeIngredients = emptyList(),
        safetyGate = "Saved safety check")
    private fun result(grass: Double? = 1.0, broadleaf: Double? = 3.0): AnalysisResult {
        val treatment = TreatmentRecommendation("mixed", weedCanopyAreaM2 = 4.0,
            surveyedGroundAreaM2 = 100.0, category = "Saved category", outputWording = "Saved wording",
            activeIngredients = listOf("unchanged ingredient"), safetyGate = "Saved safety check", typeBreakdown = listOf(group("Monocot (grass) weeds", grass), group("Dicot (broadleaf) weeds", broadleaf)))
        return AnalysisResult(100, 70, 30, areaM2 = 4.0, volumeCm3 = 600_000,
            volumeMethod = "Estimated area times assumed weed height (not measured)",
            framesScanned = 100, videoDurationSeconds = 20, avgDetectionsPerFrame = 1f,
            countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
            annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output",
            treatment = treatment)
    }

    @Test fun groupVolumesSplitTheSavedTotalByAreaTimesClassHeight() {
        // Old assumed heights (volumeCm3ForArea): dicot 16 cm, monocot 13 cm. 1 m2 monocot and 3 m2 dicot weigh
        // 130,000 and 480,000; the saved 600,000 cm3 total splits 127,869 and 472,131, which add back to the total.
        val volumes = result().measurementSentences(MeasurementUnits.Metric).groupVolumes
        assertEquals(listOf(ResultMeasurement("Monocot weed volume", MeasurementUnits.Metric.volume(127_869)),
            ResultMeasurement("Dicot weed volume", MeasurementUnits.Metric.volume(472_131))), volumes)
        assertTrue(result().copy(volumeCm3 = null).measurementSentences(MeasurementUnits.Metric).groupVolumes.isEmpty())
    }

    @Test fun headlineNamesTheMajorityGroupAndValidatedCover() {
        // The fixture counts 70 monocot and 30 dicot weeds.
        assertEquals("Mostly monocot (grass-type) weeds, covering about 4.0% of the ground monitored.",
            result().detectionHeadline(MeasurementUnits.Metric))
        assertEquals("Mostly dicot (broadleaf) weeds, covering about 4.0% of the ground monitored.",
            result().copy(monocotCount = 30, dicotCount = 70).detectionHeadline(MeasurementUnits.US))
        assertEquals("An even mix of monocot (grass-type) and dicot (broadleaf) weeds, covering about 4.0% of the ground monitored.",
            result().copy(monocotCount = 50, dicotCount = 50).detectionHeadline(MeasurementUnits.US))
    }

    @Test fun headlineOmitsCoverWhenAreaIsNotValidatedAndIsAbsentForUnusableCounts() {
        val original = result().copy(monocotCount = 30, dicotCount = 70)
        assertEquals("Mostly dicot (broadleaf) weeds.",
            original.copy(areaM2 = Double.NaN).detectionHeadline(MeasurementUnits.Metric))
        assertEquals("Mostly dicot (broadleaf) weeds.",
            original.copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)).detectionHeadline(MeasurementUnits.US))
        assertNull(original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0).detectionHeadline(MeasurementUnits.US))
        assertNull(original.copy(weedCount = 101).detectionHeadline(MeasurementUnits.US))
    }

    @Test fun densityComparesCountPerHundredUnitsOfMonitoredGroundWithoutACutoff() {
        assertEquals("About 100 weeds per 100 m\u00b2 of ground monitored.", result().weedsPer100Area(MeasurementUnits.Metric))
        assertEquals("About 9.3 weeds per 100 ft\u00b2 of ground monitored.", result().weedsPer100Area(MeasurementUnits.US))
        val original = result()
        assertNull(original.copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)).weedsPer100Area(MeasurementUnits.US))
        assertNull(original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0).weedsPer100Area(MeasurementUnits.US))
        assertNull(original.copy(treatment = original.treatment!!.copy(surveyedGroundAreaM2 = null)).weedsPer100Area(MeasurementUnits.US))
    }

    @Test fun areaExplainsCoverAndDistinguishesCountFromSize() {
        val sentences = result().measurementSentences(MeasurementUnits.Metric)
        assertTrue(sentences.area.any { it.startsWith("Estimated weed area:") })
        assertTrue(sentences.area.any { it.contains("about 4.0%") && it.contains("does not tell you whether to treat") })
        assertTrue(sentences.area.any { it.contains("Broadleaf weeds cover more estimated area, even though fewer were counted") })
        assertNull(sentences.areaWarning)
    }

    @Test fun equalAndGrassLargerAreasDoNotReuseBroadleafMajorityText() {
        assertTrue(result(2.0, 2.0).measurementSentences(MeasurementUnits.US).area
            .any { it.contains("same estimated area") })
        assertTrue(result(3.0, 1.0).measurementSentences(MeasurementUnits.US).area
            .any { it.contains("Grass-type weeds cover more estimated area.") })
        val reversedCounts = result(3.0, 1.0).copy(monocotCount = 30, dicotCount = 70)
        assertTrue(reversedCounts.measurementSentences(MeasurementUnits.Metric).area
            .any { it.contains("Grass-type weeds cover more estimated area, even though fewer were counted") })
    }

    @Test fun invalidMissingDuplicateAndConflictingClassAreasAreNotCompared() {
        for ((grass, broadleaf) in listOf(null to 3.0, Double.NaN to 3.0, -1.0 to 5.0,
            3.0 to 3.0, Double.MAX_VALUE to Double.MAX_VALUE, 0.0 to 5.0)) {
            assertFalse(result(grass, broadleaf).measurementSentences(MeasurementUnits.US).area
                .any { it.startsWith("Grass-type weed area:") })
        }
        val original = result()
        val duplicate = original.copy(treatment = original.treatment!!.copy(typeBreakdown = original.treatment.typeBreakdown + group("Monocot (grass) weeds", 1.0)))
        assertFalse(duplicate.measurementSentences(MeasurementUnits.US).area.any { it.startsWith("Grass-type weed area:") })
        val stale = original.copy(treatment = original.treatment.copy(weedProfile = "monocot"))
        assertFalse(stale.measurementSentences(MeasurementUnits.US).area.any { it.startsWith("Grass-type weed area:") })
    }

    @Test fun impossibleTotalsOrFailedCalibrationNeverProduceNumericalCoverOrVolume() {
        val original = result()
        for (value in listOf(original.copy(areaM2 = 101.0), original.copy(areaM2 = Double.NaN),
            original.copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)),
            original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0),
            original.copy(weedCount = 101))) {
            val sentences = value.measurementSentences(MeasurementUnits.Metric)
            assertFalse(sentences.area.any { it.contains("%") })
            assertNull(sentences.volume)
            assertNotNull(sentences.areaWarning)
        }
    }

    @Test fun missingGroundKeepsKnownWeedAreaWithoutInventingCover() {
        val original = result()
        val sentences = original.copy(treatment = original.treatment!!.copy(surveyedGroundAreaM2 = null))
            .measurementSentences(MeasurementUnits.US)
        assertTrue(sentences.area.any { it.startsWith("Estimated weed area:") })
        assertFalse(sentences.area.any { it.contains("%") })
        assertTrue(sentences.areaWarning!!.contains("row length"))
        assertNotNull(sentences.volume)
    }

    @Test fun smallNonzeroCoverIsNotRoundedToZero() {
        val original = result()
        val value = original.copy(areaM2 = 0.01, treatment = original.treatment!!.copy(weedCanopyAreaM2 = 0.01))
        assertTrue(value.measurementSentences(MeasurementUnits.Metric).area.any { it.contains("less than 0.1%") })
    }

    @Test fun volumeUsesSavedValueAndExplainsAssumptionNotSprayerOutput() {
        val original = result()
        for (units in MeasurementUnits.entries) {
            val sentences = original.measurementSentences(units)
            assertEquals("Estimated weed volume: ${units.volume(600_000)}.", sentences.volume)
            assertTrue(sentences.volumeExplanation.contains("assumed weed height"))
            assertTrue(sentences.volumeExplanation.contains("not water or chemical volume"))
            assertTrue(sentences.volumeExplanation.contains("not used to choose a herbicide or rate"))
        }
        assertTrue(original.copy(volumeMethod = "").measurementSentences(MeasurementUnits.US)
            .volumeExplanation.contains("not confirmed"))
        for (volume in listOf(null, -1L, 0L)) {
            assertNull(original.copy(volumeCm3 = volume).measurementSentences(MeasurementUnits.US).volume)
        }
    }

    @Test fun zeroWeedAreaAndVolumeStayZeroRatherThanMissing() {
        val original = result()
        val zero = original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0, areaM2 = 0.0, volumeCm3 = 0,
            treatment = original.treatment!!.copy(weedProfile = "no_weeds_detected", weedCanopyAreaM2 = 0.0,
                typeBreakdown = emptyList()))
        val sentences = zero.measurementSentences(MeasurementUnits.US)
        assertTrue(sentences.area.any { it.contains("about 0.0%") })
        assertEquals("Estimated weed volume: 0 ft\u00b3.", sentences.volume)
        assertEquals(listOf(ResultMeasurement("Estimated monocot area", MeasurementUnits.US.area(0.0)),
            ResultMeasurement("Estimated dicot area", MeasurementUnits.US.area(0.0))), sentences.groupValues)
    }

    @Test fun singleGroupAreasDoNotInventAnAreaSplitFromCounts() {
        val original = result()
        val grass = original.copy(weedCount = 10, monocotCount = 10, dicotCount = 0,
            treatment = original.treatment!!.copy(weedProfile = "monocot", typeBreakdown = emptyList()))
        assertEquals(listOf(ResultMeasurement("Estimated monocot area", "4.00 m\u00b2"),
            ResultMeasurement("Estimated dicot area", "0 m\u00b2")),
            grass.measurementSentences(MeasurementUnits.Metric).groupValues)
        val mixedWithoutAreas = original.copy(treatment = original.treatment.copy(typeBreakdown = emptyList()))
        assertTrue(mixedWithoutAreas.measurementSentences(MeasurementUnits.Metric).groupValues.isEmpty())
    }

    @Test fun wordingCannotMutateSavedDataOrSelectAnIngredientOrRate() {
        val original = result()
        val snapshot = original.copy()
        val treatment = original.treatment!!.copy()
        original.measurementSentences(MeasurementUnits.US)
        original.measurementSentences(MeasurementUnits.Metric)
        assertEquals(snapshot, original)
        assertEquals(treatment, original.treatment)
        assertEquals(listOf("unchanged ingredient"), original.treatment.activeIngredients)
    }

    @Test fun reportValuesUseTheSameValidatedMeasurementsInBothUnits() {
        for (units in MeasurementUnits.entries) {
            val sentences = result().measurementSentences(units)
            assertEquals(listOf(ResultMeasurement("Ground monitored", units.area(100.0)),
                ResultMeasurement("Estimated weed area", units.area(4.0))), sentences.values)
            assertEquals("4.0%", sentences.coverPercent)
            assertEquals(units.volume(600_000), sentences.volumeValue)
            assertEquals(listOf(ResultMeasurement("Estimated monocot area", units.area(1.0)),
                ResultMeasurement("Estimated dicot area", units.area(3.0))), sentences.groupValues)
            assertTrue(sentences.groupComparison!!.contains("even though fewer were counted"))
        }
        val invalid = result().copy(weedCount = 101).measurementSentences(MeasurementUnits.US)
        assertTrue(invalid.values.isEmpty())
        assertTrue(invalid.groupValues.isEmpty())
        assertNull(invalid.coverPercent)
        assertNull(invalid.volumeValue)
        assertNull(invalid.groupComparison)
        val badGroups = result(3.0, 3.0).measurementSentences(MeasurementUnits.US)
        assertTrue(badGroups.groupValues.isEmpty())
        assertNull(badGroups.groupComparison)
    }

    @Test fun nearlyEqualTotalAndClassAreaRemainDistinctWithoutChangingStoredValues() {
        val total = 0.6328374157164093
        val grass = 0.0007761436050322578
        val broadleaf = 0.6320612721113771
        val original = result(grass, broadleaf).let { value -> value.copy(areaM2 = total,
            treatment = value.treatment!!.copy(weedCanopyAreaM2 = total)) }
        val sentences = original.measurementSentences(MeasurementUnits.Metric)
        assertEquals("0.633 m\u00b2", sentences.values.last().value)
        assertEquals("0.632 m\u00b2", sentences.groupValues[1].value)
        assertEquals("0.001 m\u00b2", sentences.groupValues[0].value)
        assertEquals(total, original.areaM2!!, 0.0)
        assertEquals(total, grass + broadleaf, 1e-12)
        val single = original.copy(weedCount = 10, monocotCount = 0, dicotCount = 10,
            treatment = original.treatment!!.copy(weedProfile = "dicot", typeBreakdown = emptyList()))
            .measurementSentences(MeasurementUnits.Metric)
        assertEquals(single.values.last().value, single.groupValues[1].value)
        val invalid = original.copy(treatment = original.treatment.copy(typeBreakdown =
            original.treatment.typeBreakdown.map { it.copy(weedCanopyAreaM2 = total) }))
        assertTrue(invalid.measurementSentences(MeasurementUnits.Metric).groupValues.isEmpty())
    }

    @Test fun compositionUsesAreaWhenValidEvenWhenCountMajorityIsOpposite() {
        val composition = result().weedComposition()!!
        assertEquals(CompositionBasis.WeedArea, composition.basis)
        assertEquals(0.25, composition.grassFraction, 0.0)
        assertEquals("25.0%", composition.grassPercent)
        assertEquals("75.0%", composition.broadleafPercent)
    }

    @Test fun compositionFallsBackToCountsWithoutInventingArea() {
        val original = result()
        for (value in listOf(result(null, 3.0), result(3.0, 3.0),
            original.copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon)),
            original.copy(treatment = original.treatment!!.copy(weedProfile = "dicot")))) {
            val composition = value.weedComposition()!!
            assertEquals(CompositionBasis.Count, composition.basis)
            assertEquals(0.7, composition.grassFraction, 0.0)
            assertEquals("70.0%", composition.grassPercent)
            assertEquals("30.0%", composition.broadleafPercent)
        }
    }

    @Test fun noCompositionForZeroOrInvalidCounts() {
        val original = result()
        for (value in listOf(original.copy(weedCount = 101), original.copy(monocotCount = -1),
            original.copy(weedCount = 0, monocotCount = 0, dicotCount = 0))) {
            assertNull(value.weedComposition())
        }
    }

    @Test fun singleGroupCompositionAndTinySharesAreExplicit() {
        val original = result()
        val grassOnly = original.copy(monocotCount = 100, dicotCount = 0,
            treatment = original.treatment!!.copy(weedProfile = "monocot", typeBreakdown = emptyList()))
        assertEquals(CompositionBasis.WeedArea, grassOnly.weedComposition()!!.basis)
        assertEquals("100.0%", grassOnly.weedComposition()!!.grassPercent)
        assertEquals("0.0%", grassOnly.weedComposition()!!.broadleafPercent)
        val broadleafOnly = grassOnly.copy(monocotCount = 0, dicotCount = 100,
            treatment = grassOnly.treatment!!.copy(weedProfile = "dicot"))
        assertEquals("0.0%", broadleafOnly.weedComposition()!!.grassPercent)
        assertEquals("100.0%", broadleafOnly.weedComposition()!!.broadleafPercent)
        val tiny = result(0.00001, 3.99999).weedComposition()!!
        assertEquals("less than 0.1%", tiny.grassPercent)
        assertEquals("more than 99.9%", tiny.broadleafPercent)
    }

    private fun conditions(age: VineAge) = GrowerContext(age, VineGrowthStage.BeforeBudbreak,
        HarvestExpectation.Unknown, 1000)
}
