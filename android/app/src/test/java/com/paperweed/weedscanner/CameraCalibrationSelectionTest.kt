package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCalibrationSelectionTest {
    private val preset = PhoneCameraPreset("Original phone", 60.7f, 47.4f, "Measured")
    private val lens = LensProfile("Rear wide 1x", "0", 4f, 85f, 65f)
    private val current = CameraStatus(phoneModel = "Current phone", lensProfiles = listOf(lens))
    private val metadata = RowMetadata(cameraHeightMeters = "1", tiltDegrees = "58",
        phoneModel = preset.modelName, recordingMode = RecordingVideoMode.Normal.label,
        horizontalFovDegrees = "60.7", verticalFovDegrees = "47.4", fovSource = preset.sourceLabel)

    @Test
    fun importedPresetNeverUsesCurrentPhoneLensWhenModeChanges() {
        val changed = metadata.withRecordingMode(RecordingVideoMode.StrongStabilization, current, listOf(preset))
        assertEquals(formatFovDegrees(preset.effectiveHorizontalFovDeg(RecordingVideoMode.StrongStabilization)), changed.horizontalFovDegrees)
        assertNotEquals(formatFovDegrees(lens.effectiveHorizontalFovDeg(RecordingVideoMode.StrongStabilization)), changed.horizontalFovDegrees)
        assertEquals(metadata.phoneModel, changed.phoneModel)
        assertEquals(metadata.cameraHeightMeters, changed.cameraHeightMeters)
    }

    @Test
    fun autoCheckRecomputesOnlyForTheMatchingRecordingPhone() {
        val auto = metadata.copy(phoneModel = current.phoneModel, fovSource = "Auto checked from this phone")
        val changed = auto.withRecordingMode(RecordingVideoMode.Stabilized, current)
        assertEquals(formatFovDegrees(lens.effectiveHorizontalFovDeg(RecordingVideoMode.Stabilized)), changed.horizontalFovDegrees)
        assertEquals("Auto checked from this phone", changed.fovSource)
        val other = auto.copy(phoneModel = "Another phone").withRecordingMode(RecordingVideoMode.Stabilized, current)
        assertEquals("", other.horizontalFovDegrees)
        assertEquals("", other.verticalFovDegrees)
    }

    @Test
    fun manualEffectiveFovMustBeConfirmedAgainAfterChangingMode() {
        val manual = metadata.copy(fovSource = "Manual input")
        val changed = manual.withRecordingMode(RecordingVideoMode.Stabilized, current)
        assertEquals("", changed.horizontalFovDegrees)
        assertEquals("", changed.verticalFovDegrees)
        assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(changed))
    }

    @Test
    fun selectingTheSameModeDoesNotEraseManualValues() {
        val manual = metadata.copy(fovSource = "Manual input")
        assertEquals(manual, manual.withRecordingMode(RecordingVideoMode.Normal, current))
    }

    @Test
    fun rearPresetIsNotUsedForAnUnknownCameraOrAnotherZoom() {
        for (nonstandard in listOf(metadata.copy(cameraPosition = "Other / unknown"), metadata.copy(zoomProfile = "0.5x"))) {
            val changed = nonstandard.withRecordingMode(RecordingVideoMode.StrongStabilization, current, listOf(preset))
            assertEquals("", changed.horizontalFovDegrees)
            assertEquals(nonstandard.cameraPosition, changed.cameraPosition)
            assertEquals(nonstandard.zoomProfile, changed.zoomProfile)
        }
    }

    @Test
    fun genericOrUnconfirmedFovCannotBecomeCalibratedArea() {
        for (source in listOf("", "Default estimate", "Camera default estimate", "Legacy/unknown", "Manual input needed")) {
            assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(metadata.copy(fovSource = source)))
        }
        assertEquals(setOf(AreaUnavailableCause.FieldOfView), areaCalibrationIssues(metadata.copy(zoomProfile = "3x")))
        assertTrue(areaCalibrationIssues(metadata.copy(zoomProfile = "3x", fovSource = "Manual input")).isEmpty())
    }

    @Test
    fun fovFormattingPreservesFractionsAndRejectsInvalidNumbers() {
        assertEquals("75.7", formatFovDegrees(75.7f))
        assertEquals("60", formatFovDegrees(60f))
        assertEquals("61.24", formatFovDegrees(61.235f))
        for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, 0f, 180f)) assertEquals("", formatFovDegrees(invalid))
    }

    @Test
    fun autoCheckUsesTheEditedVideosModeAndPreservesMountingData() {
        val original = metadata.copy(recordingMode = RecordingVideoMode.StrongStabilization.label,
            gpsLocation = "44, -120", rowLengthMeters = "30")
        val checked = original.withAutoCheckedCamera(current)
        assertEquals(formatFovDegrees(lens.effectiveHorizontalFovDeg(RecordingVideoMode.StrongStabilization)), checked.horizontalFovDegrees)
        assertEquals(formatFovDegrees(lens.effectiveVerticalFovDeg(RecordingVideoMode.StrongStabilization)), checked.verticalFovDegrees)
        assertEquals("Auto checked from this phone", checked.fovSource)
        assertEquals(original.cameraHeightMeters, checked.cameraHeightMeters)
        assertEquals(original.tiltDegrees, checked.tiltDegrees)
        assertEquals(original.gpsLocation, checked.gpsLocation)
        assertEquals(original.rowLengthMeters, checked.rowLengthMeters)
        assertEquals("Original phone", original.phoneModel)
    }

    @Test
    fun autoCheckDoesNotSilentlyReplaceCameraOrZoom() {
        for (nonstandard in listOf(metadata.copy(cameraPosition = "Other / unknown"), metadata.copy(zoomProfile = "3x"))) {
            val checked = nonstandard.withAutoCheckedCamera(current)
            assertEquals(nonstandard.cameraPosition, checked.cameraPosition)
            assertEquals(nonstandard.zoomProfile, checked.zoomProfile)
            assertEquals("", checked.horizontalFovDegrees)
            assertEquals("", checked.verticalFovDegrees)
            assertEquals("Manual input", checked.fovSource)
        }
    }

    @Test
    fun unavailableAutoCheckDoesNotLeaveOldPhonesFovInPlace() {
        val checked = metadata.withAutoCheckedCamera(current.copy(lensProfiles = emptyList()))
        assertEquals("", checked.horizontalFovDegrees)
        assertEquals("", checked.verticalFovDegrees)
        assertEquals("Auto check unavailable", checked.fovSource)
        assertEquals(metadata.cameraHeightMeters, checked.cameraHeightMeters)
    }
}
