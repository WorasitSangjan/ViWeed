package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaEstimationStatusTest {
    @Test
    fun realZeroAreaHasNoErrorMessage() {
        assertNull(result().copy(areaM2 = 0.0).areaUnavailableExplanation())
    }

    @Test
    fun missingMountingFieldsExplainWhereToFixThem() {
        val explanation = result().copy(areaUnavailableCauses = setOf(
            AreaUnavailableCause.CameraHeight, AreaUnavailableCause.CameraTilt,
        )).areaUnavailableExplanation()!!
        assertTrue(explanation.contains("Camera height and tilt"))
        assertTrue(explanation.contains("Edit setup"))
        assertTrue(explanation.contains("original mounting data"))
        assertTrue(explanation.contains("detect again"))
    }

    @Test
    fun horizonFailureDoesNotClaimCameraDataIsMissing() {
        val explanation = result().copy(areaUnavailableCauses = setOf(AreaUnavailableCause.NearHorizon))
            .areaUnavailableExplanation()!!
        assertTrue(explanation.contains("horizon"))
        assertEquals(false, explanation.contains("missing"))
    }

    @Test
    fun incompleteViewExplainsMissingAreaWithoutAskingForInventedCalibration() {
        val explanation = result().copy(areaUnavailableCauses = setOf(AreaUnavailableCause.IncompleteView))
            .areaUnavailableExplanation()!!
        assertTrue(explanation.contains("picture edge"))
        assertTrue(explanation.contains("could not be measured"))
        assertEquals(false, explanation.contains("Edit setup"))
    }

    @Test
    fun oldResultsAskForNewDetectionRatherThanGuessing() {
        assertTrue(result().areaUnavailableExplanation()!!.contains("no recorded area failure reason"))
    }

    @Test
    fun allInvalidCalibrationFieldsAreReported() {
        assertEquals(setOf(AreaUnavailableCause.CameraHeight, AreaUnavailableCause.CameraTilt, AreaUnavailableCause.FieldOfView),
            areaCalibrationIssues(RowMetadata(cameraHeightMeters = "NaN", tiltDegrees = "91", horizontalFovDegrees = "")))
    }

    @Test
    fun signedLegacyTiltNeedsConfirmationNotAnAbsoluteValue() {
        val valid = RowMetadata(cameraHeightMeters = "1", tiltDegrees = "58",
            horizontalFovDegrees = "60", verticalFovDegrees = "40", fovSource = "Manual input")
        assertTrue(areaCalibrationIssues(valid).isEmpty())
        assertEquals(setOf(AreaUnavailableCause.CameraTilt), areaCalibrationIssues(valid.copy(tiltDegrees = "-58")))
        assertEquals(setOf(AreaUnavailableCause.CameraHeight), areaCalibrationIssues(valid.copy(cameraHeightMeters = "1e200")))
    }

    @Test
    fun newSetupHasNoPlaceholderTiltOrFieldOfView() {
        val empty = RowMetadata()
        assertEquals("", empty.cameraHeightMeters)
        assertEquals("", empty.tiltDegrees)
        assertEquals("", empty.horizontalFovDegrees)
        assertEquals("", empty.verticalFovDegrees)
        assertEquals(setOf(AreaUnavailableCause.CameraHeight, AreaUnavailableCause.CameraTilt, AreaUnavailableCause.FieldOfView),
            areaCalibrationIssues(empty))
    }

    private fun result() = AnalysisResult(
        weedCount = 1, monocotCount = 1, dicotCount = 0, framesScanned = 2, videoDurationSeconds = 1,
        avgDetectionsPerFrame = 1f, countingMethod = "test", scanQuality = "Standard", samplingRate = "3 fps",
        annotatedVideoPath = null, confidenceThreshold = 0.1f, modelInput = "", modelOutput = "",
    )
}
