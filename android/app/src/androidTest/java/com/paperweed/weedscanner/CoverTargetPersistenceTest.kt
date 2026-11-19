package com.paperweed.weedscanner

import com.paperweed.weedscanner.data.encodeLegacyRecordText
import com.paperweed.weedscanner.guidance.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoverTargetPersistenceTest {
    private val result = AnalysisResult(10, 6, 4, framesScanned = 20, videoDurationSeconds = 10,
        avgDetectionsPerFrame = 1f, countingMethod = "unchanged", scanQuality = "Standard", samplingRate = "5 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "input", modelOutput = "output")
    private fun record(id: Long) = SavedAnalysisRecord(id, 1, "same-source.mp4", 10,
        RowMetadata(fovSource = "Manual input"), result,
        GrowerContext(VineAge.TwoYears, VineGrowthStage.BeforeBudbreak, HarvestExpectation.No, 1000))

    @Test fun targetIsSavedForOneAnalysisAndOtherSavedDataIsPreserved() {
        val storage = testStorage()
        storage.saveDrive(record(100))
        storage.saveDrive(record(200))
        storage.saveCoverTarget(100, 10.0)
        val saved = storage.blocking { loadDrives() }
        assertEquals(record(100).copy(personalCoverTargetPercent = 10.0), saved.single { it.id == 100L })
        assertEquals(record(200), saved.single { it.id == 200L })
        storage.saveCoverTarget(100, null)
        assertEquals(listOf(record(200), record(100)), storage.blocking { loadDrives() })
    }

    @Test fun invalidOrMissingTargetsNeverReplaceTheExistingValue() {
        val storage = testStorage()
        val kept = record(100).copy(personalCoverTargetPercent = 10.0)
        storage.saveDrive(kept)
        for (value in listOf(-1.0, 100.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            storage.saveCoverTarget(100, value)
            assertEquals(listOf(kept), storage.blocking { loadDrives() })
        }
        storage.saveCoverTarget(999, 20.0)
        assertEquals(listOf(kept), storage.blocking { loadDrives() })
    }

    @Test fun oldRecordsAndMalformedTargetsStayReadableAndUnset() {
        val parts = encodeLegacyRecordText(record(100).copy(personalCoverTargetPercent = 10.0)).split('\u001F')
        for (raw in listOf(parts.take(64).joinToString("\u001F"),
            (parts.take(64) + "NaN").joinToString("\u001F"),
            (parts.take(64) + "101").joinToString("\u001F"))) {
            assertEquals(record(100), importedOldSaves(drivesText = raw).blocking { loadDrives() }.single())
        }
        val storage = testStorage()
        for (target in listOf(0.0, 100.0)) {
            storage.saveDrive(record(100).copy(personalCoverTargetPercent = target))
            assertEquals(target, storage.blocking { loadDrives() }.single().personalCoverTargetPercent!!, 0.0)
        }
    }
}
