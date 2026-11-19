package com.paperweed.weedscanner.data

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.capture.*
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import org.json.JSONArray

/*
 * The app's older save formats, kept only so LegacyImport can read saves made before the Room database
 * (2026-11-16) and so tests can build such saves. Nothing new is written in these formats.
 *
 *  - Numbered slots: values joined by \u001F, known only by position (77 slots for a drive, 23 for a video);
 *    records joined by \u001E. Used in shared preferences until 2026-11-13 and in weedscanner.db until 2026-11-16.
 *  - Named JSON (SavedRecordJson.kt): weedscanner.db drives and the saved-video list on 2026-11-16 only.
 */

internal const val Separator = "\u001F"
internal const val RecordSeparator = "\u001E"
internal const val ListSeparator = "\u001D"

/** Records in the pre-2026-11-13 shared-preferences text (kept so old saves still load). */
internal fun decodeLegacyRecords(raw: String): List<SavedAnalysisRecord> {
    if (raw.isBlank()) return emptyList()
    return raw.split(RecordSeparator).mapNotNull(::decodeRecord).sortedByDescending { it.id }
}

/** Reads a saved drive in either format: named-field JSON (from 2026-11-16) or the older numbered slots. */
internal fun decodeRecord(record: String): SavedAnalysisRecord? =
    if (record.isNamedRecordText()) decodeRecordJson(record) else decodeLegacyRecordText(record)

/** The pre-2026-11-16 format: values joined by \u001F and known only by their slot number (up to 77 slots). */
internal fun decodeLegacyRecordText(record: String): SavedAnalysisRecord? {
    val parts = record.split(Separator)
    if (parts.size < 30) return null

    val metadata = RowMetadata(
        block = parts[4],
        row = parts[5],
        cameraHeightMeters = parts[6],
        tiltDegrees = parts[7],
        lensProfile = parts[8],
        horizontalFovDegrees = parts.getOrNull(35).orEmpty(),
        verticalFovDegrees = parts.getOrNull(36).orEmpty(),
        recordingMode = parts.getOrNull(37).orEmpty().ifBlank { RecordingVideoMode.StrongStabilization.label },
        phoneModel = parts.getOrNull(38).orEmpty(),
        cameraPosition = parts.getOrNull(39).orEmpty().ifBlank { "Rear camera" },
        zoomProfile = parts.getOrNull(40).orEmpty().ifBlank { "1x" }.toZoomProfileLabel(),
        fovSource = parts.getOrNull(41).orEmpty().ifBlank { "Legacy/unknown" },
        gpsLocation = parts[9],
        gpsUpdatedAtMillis = parts[10].toLongOrNull(),
        gpsAccuracyMeters = parts[11].toFloatOrNull(),
        rowLengthMeters = parts.getOrNull(49).orEmpty(),
        locationLabel = parts.getOrNull(62).orEmpty().fromStoredLocationLabel(),
        tiltSource = parts.getOrNull(65).orEmpty(),
        referenceCalibration = parts.getOrNull(66).orEmpty(),
        underVineZone = parts.getOrNull(72).orEmpty(),
    )
    val treatment = if (parts[24].isBlank()) {
        null
    } else {
        TreatmentRecommendation(
            weedProfile = parts[23],
            weedCanopyAreaM2 = parts.getOrNull(57)?.toDoubleOrNull(),
            surveyedGroundAreaM2 = parts.getOrNull(58)?.toDoubleOrNull(),
            percentGroundCover = parts.getOrNull(50)?.toDoubleOrNull(),
            coverageTier = parts.getOrNull(51).orEmpty(),
            coverageBasis = parts.getOrNull(52).orEmpty(),
            category = parts[25],
            outputWording = parts[26],
            activeIngredients = parts[27].splitList(),
            requiredInputsBeforeProductOrRate = parts[28].splitList(),
            safetyGate = parts[29],
            typeBreakdown = parts.getOrNull(55).orEmpty().toTypeRecommendationList(),
        )
    }

    return SavedAnalysisRecord(
        id = parts[0].toLongOrNull() ?: return null,
        sourceVideoId = parts[1].toLongOrNull() ?: return null,
        sourceVideoPath = parts[2],
        sourceVideoDurationSeconds = parts[3].toLongOrNull() ?: 0L,
        metadata = metadata,
        growerContext = parts.getOrNull(63).orEmpty().fromStoredGrowerContext(),
        personalCoverTargetPercent = parts.getOrNull(64)?.toDoubleOrNull()?.takeIf { it.isValidCoverTarget() },
        result = AnalysisResult(
            weedCount = parts[12].toIntOrNull() ?: 0,
            monocotCount = parts[13].toIntOrNull() ?: 0,
            dicotCount = parts[14].toIntOrNull() ?: 0,
            areaM2 = parts.getOrNull(42)?.toDoubleOrNull(),
            areaMethod = parts.getOrNull(43).orEmpty(),
            volumeCm3 = parts.getOrNull(33)?.toLongOrNull(),
            volumeMethod = parts.getOrNull(34).orEmpty(),
            framesScanned = parts[15].toIntOrNull() ?: 0,
            videoDurationSeconds = parts[16].toLongOrNull() ?: 0L,
            avgDetectionsPerFrame = parts[17].toFloatOrNull() ?: 0f,
            countingMethod = parts[18],
            scanQuality = parts[19],
            samplingRate = parts[20],
            annotatedVideoPath = parts[21].ifBlank { null },
            confidenceThreshold = parts[22].toFloatOrNull() ?: 0f,
            modelInput = parts.getOrNull(31).orEmpty(),
            modelOutput = parts.getOrNull(32).orEmpty(),
            treatment = treatment,
            areaUnavailableCauses = parts.getOrNull(61).orEmpty().splitList()
                .mapNotNull { name -> AreaUnavailableCause.entries.firstOrNull { it.name == name } }.toSet(),
            areaLowerBoundM2 = parts.getOrNull(67)?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 },
            unmeasuredWeedCount = parts.getOrNull(68)?.toIntOrNull() ?: 0,
            volumeLowerBoundCm3 = parts.getOrNull(69)?.toLongOrNull()?.takeIf { it >= 0L },
            weedsWithVolume = parts.getOrNull(70)?.toIntOrNull() ?: 0,
            weedsWithEstimatedHeight = parts.getOrNull(71)?.toIntOrNull() ?: 0,
            underVineZone = parts.getOrNull(72).orEmpty(),
            underVineZoneFollowed = parts.getOrNull(73) == "1",
            underVineZoneMatch = parts.getOrNull(74)?.toDoubleOrNull(),
            areaFilledWeeds = parts.getOrNull(75)?.toIntOrNull() ?: 0,
            areaErrorPercent = parts.getOrNull(76)?.toDoubleOrNull(),
        ),
    )
}

private fun String.splitList(): List<String> {
    if (isBlank()) return emptyList()
    return split(ListSeparator).filter { it.isNotBlank() }
}

private fun String.toZoomProfileLabel(): String = if (this == "1x recommended") "1x" else this

private fun String.toTypeRecommendationList(): List<TypeRecommendation> {
    if (isBlank()) return emptyList()
    return runCatching { JSONArray(this).toTypeRecommendations() }.getOrElse { emptyList() }
}

/** The pre-2026-11-16 format: values joined by \u001F and known only by their slot number. */
internal fun decodeLegacyVideos(raw: String): List<SavedRowVideo> =
    raw.split(RecordSeparator)
        .mapNotNull { record ->
            val parts = record.split(Separator)
            if (parts.size !in 8..23) return@mapNotNull null

            SavedRowVideo(
                id = parts[0].toLongOrNull() ?: return@mapNotNull null,
                filePath = parts[1],
                metadata = RowMetadata(
                    block = parts[2],
                    row = parts[3],
                    cameraHeightMeters = parts[4],
                    tiltDegrees = parts[5],
                    lensProfile = parts[6],
                    horizontalFovDegrees = parts.getOrNull(11).orEmpty(),
                    verticalFovDegrees = parts.getOrNull(12).orEmpty(),
                    recordingMode = parts.getOrNull(13).orEmpty().ifBlank { RecordingVideoMode.StrongStabilization.label },
                    gpsLocation = parts.getOrNull(8) ?: "GPS not captured yet",
                    gpsUpdatedAtMillis = parts.getOrNull(9)?.toLongOrNull(),
                    gpsAccuracyMeters = parts.getOrNull(10)?.toFloatOrNull(),
                    phoneModel = parts.getOrNull(14).orEmpty(),
                    cameraPosition = parts.getOrNull(15).orEmpty().ifBlank { "Rear camera" },
                    zoomProfile = parts.getOrNull(16).orEmpty().ifBlank { "1x" }.toZoomProfileLabel(),
                    fovSource = parts.getOrNull(17).orEmpty().ifBlank { "Legacy/unknown" },
                    rowLengthMeters = parts.getOrNull(18).orEmpty(),
                    locationLabel = parts.getOrNull(19).orEmpty().fromStoredLocationLabel(),
                    tiltSource = parts.getOrNull(20).orEmpty(),
                    referenceCalibration = parts.getOrNull(21).orEmpty(),
                    underVineZone = parts.getOrNull(22).orEmpty(),
                ),
                durationSeconds = parts[7].toLongOrNull() ?: 0L,
            )
        }
        .sortedByDescending { it.id }
