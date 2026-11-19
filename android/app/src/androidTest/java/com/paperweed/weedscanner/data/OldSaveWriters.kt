package com.paperweed.weedscanner.data

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.capture.*
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import org.json.JSONArray
import org.json.JSONObject

/*
 * Writers for the old save formats (numbered slots, named JSON). The app only reads these formats (LegacyImport);
 * tests use the writers to build old saves. Moved here from app code on 2026-11-17.
 */

/** The "format" value of the named JSON saves (2026-11-16). */
internal const val NamedRecordFormat = 2

/** Writes the old numbered-slot format. The app no longer saves it; tests use it to build old saves. */
internal fun encodeLegacyRecordText(record: SavedAnalysisRecord): String {
    val result = record.result
    val treatment = result.treatment
    return listOf(
        record.id.toString(),
        record.sourceVideoId.toString(),
        record.sourceVideoPath,
        record.sourceVideoDurationSeconds.toString(),
        record.metadata.block,
        record.metadata.row,
        record.metadata.cameraHeightMeters,
        record.metadata.tiltDegrees,
        record.metadata.lensProfile,
        record.metadata.gpsLocation,
        record.metadata.gpsUpdatedAtMillis?.toString().orEmpty(),
        record.metadata.gpsAccuracyMeters?.toString().orEmpty(),
        result.weedCount.toString(),
        result.monocotCount.toString(),
        result.dicotCount.toString(),
        result.framesScanned.toString(),
        result.videoDurationSeconds.toString(),
        result.avgDetectionsPerFrame.toString(),
        result.countingMethod,
        result.scanQuality,
        result.samplingRate,
        result.annotatedVideoPath.orEmpty(),
        result.confidenceThreshold.toString(),
        treatment?.weedProfile.orEmpty(),
        if (treatment != null) "-" else "", // slot kept: a blank slot 24 means no reference
        treatment?.category.orEmpty(),
        treatment?.outputWording.orEmpty(),
        treatment?.activeIngredients?.joinToString(ListSeparator).orEmpty(),
        treatment?.requiredInputsBeforeProductOrRate?.joinToString(ListSeparator).orEmpty(),
        treatment?.safetyGate.orEmpty(),
        "", // removed field, slot kept
        result.modelInput,
        result.modelOutput,
        result.volumeCm3?.toString().orEmpty(),
        result.volumeMethod,
        record.metadata.horizontalFovDegrees,
        record.metadata.verticalFovDegrees,
        record.metadata.recordingMode,
        record.metadata.phoneModel,
        record.metadata.cameraPosition,
        record.metadata.zoomProfile,
        record.metadata.fovSource,
        result.areaM2?.toString().orEmpty(),
        result.areaMethod,
        "", // removed field, slot kept
        "", // removed field, slot kept
        "", // removed field, slot kept
        "", // removed field, slot kept
        "", // removed field, slot kept
        record.metadata.rowLengthMeters,
        treatment?.percentGroundCover?.toString().orEmpty(),
        treatment?.coverageTier.orEmpty(),
        treatment?.coverageBasis.orEmpty(),
        "", // removed field, slot kept
        "", // removed field, slot kept
        treatment?.typeBreakdown.orEmpty().takeIf { it.isNotEmpty() }?.toJsonArray()?.toString().orEmpty(),
        "", // removed field, slot kept
        treatment?.weedCanopyAreaM2?.toString().orEmpty(),
        treatment?.surveyedGroundAreaM2?.toString().orEmpty(),
        "", // removed field, slot kept
        "", // removed field, slot kept
        result.areaUnavailableCauses.sortedBy { it.name }.joinToString(ListSeparator) { it.name },
        record.metadata.locationLabel.toStoredLocationLabel(),
        record.growerContext.toStoredGrowerContext(),
        record.personalCoverTargetPercent?.takeIf { it.isValidCoverTarget() }?.toString().orEmpty(),
        record.metadata.tiltSource,
        record.metadata.referenceCalibration,
        result.areaLowerBoundM2?.toString().orEmpty(),
        result.unmeasuredWeedCount.toString(),
        result.volumeLowerBoundCm3?.toString().orEmpty(),
        result.weedsWithVolume.toString(),
        result.weedsWithEstimatedHeight.toString(),
        record.metadata.underVineZone,
        if (result.underVineZoneFollowed) "1" else "0",
        result.underVineZoneMatch?.toString().orEmpty(),
        result.areaFilledWeeds.toString(),
        result.areaErrorPercent?.toString().orEmpty(),
    ).joinToString(Separator)
}

/** Writes the old numbered-slot format. The app no longer saves it; tests use it to build old saves. */
internal fun encodeLegacyVideos(videos: List<SavedRowVideo>): String =
    videos.joinToString(RecordSeparator) { video ->
        listOf(
            video.id.toString(),
            video.filePath,
            video.metadata.block,
            video.metadata.row,
            video.metadata.cameraHeightMeters,
            video.metadata.tiltDegrees,
            video.metadata.lensProfile,
            video.durationSeconds.toString(),
            video.metadata.gpsLocation,
            video.metadata.gpsUpdatedAtMillis?.toString().orEmpty(),
            video.metadata.gpsAccuracyMeters?.toString().orEmpty(),
            video.metadata.horizontalFovDegrees,
            video.metadata.verticalFovDegrees,
            video.metadata.recordingMode,
            video.metadata.phoneModel,
            video.metadata.cameraPosition,
            video.metadata.zoomProfile,
            video.metadata.fovSource,
            video.metadata.rowLengthMeters,
            video.metadata.locationLabel.toStoredLocationLabel(),
            video.metadata.tiltSource,
            video.metadata.referenceCalibration,
            video.metadata.underVineZone,
        ).joinToString(Separator)
    }

internal fun encodeRecordJson(record: SavedAnalysisRecord): String {
    val result = record.result
    return JSONObject()
        .put("format", NamedRecordFormat)
        .put("id", record.id)
        .put("sourceVideoId", record.sourceVideoId)
        .put("sourceVideoPath", record.sourceVideoPath)
        .put("sourceVideoDurationSeconds", record.sourceVideoDurationSeconds)
        .put("metadata", record.metadata.toJson())
        .putOpt("growerContext", record.growerContext.toStoredGrowerContext().takeIf { it.isNotEmpty() }?.let(::JSONObject))
        .putNumber("personalCoverTargetPercent", record.personalCoverTargetPercent?.takeIf { it.isValidCoverTarget() })
        .put("result", JSONObject()
            .put("weedCount", result.weedCount)
            .put("monocotCount", result.monocotCount)
            .put("dicotCount", result.dicotCount)
            .putNumber("areaM2", result.areaM2)
            .put("areaMethod", result.areaMethod)
            .putOpt("volumeCm3", result.volumeCm3)
            .put("volumeMethod", result.volumeMethod)
            .put("framesScanned", result.framesScanned)
            .put("videoDurationSeconds", result.videoDurationSeconds)
            .putNumber("avgDetectionsPerFrame", result.avgDetectionsPerFrame.toDouble())
            .put("countingMethod", result.countingMethod)
            .put("scanQuality", result.scanQuality)
            .put("samplingRate", result.samplingRate)
            .putOpt("annotatedVideoPath", result.annotatedVideoPath)
            .putNumber("confidenceThreshold", result.confidenceThreshold.toDouble())
            .put("modelInput", result.modelInput)
            .put("modelOutput", result.modelOutput)
            .putOpt("treatment", result.treatment?.toJson())
            .put("areaUnavailableCauses", JSONArray(result.areaUnavailableCauses.map { it.name }.sorted()))
            .putNumber("areaLowerBoundM2", result.areaLowerBoundM2)
            .put("unmeasuredWeedCount", result.unmeasuredWeedCount)
            .putOpt("volumeLowerBoundCm3", result.volumeLowerBoundCm3)
            .put("weedsWithVolume", result.weedsWithVolume)
            .put("weedsWithEstimatedHeight", result.weedsWithEstimatedHeight)
            .put("underVineZone", result.underVineZone)
            .put("underVineZoneFollowed", result.underVineZoneFollowed)
            .putNumber("underVineZoneMatch", result.underVineZoneMatch)
            .put("areaFilledWeeds", result.areaFilledWeeds)
            .putNumber("areaErrorPercent", result.areaErrorPercent),
        )
        .toString()
}

internal fun encodeVideosJson(videos: List<SavedRowVideo>): String = JSONObject()
    .put("format", NamedRecordFormat)
    .put("videos", JSONArray().also { array ->
        videos.forEach { video ->
            array.put(
                JSONObject()
                    .put("id", video.id)
                    .put("filePath", video.filePath)
                    .put("durationSeconds", video.durationSeconds)
                    .put("metadata", video.metadata.toJson()),
            )
        }
    }
    )
    .toString()
