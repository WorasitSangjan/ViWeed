package com.paperweed.weedscanner.data

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import org.json.JSONArray
import org.json.JSONObject

/*
 * JSON with a name for every value. Used for the nested parts of a drive in the database (treatment references in
 * drives.references_json) and to read the JSON saves of 2026-11-16, before the Room database (LegacyImport.kt).
 * Those saves carried "format": 2; the writers are in androidTest (OldSaveWriters.kt).
 */

// ---- Drives ----

internal fun decodeRecordJson(text: String): SavedAnalysisRecord? = runCatching {
    val json = JSONObject(text)
    val r = json.getJSONObject("result")
    SavedAnalysisRecord(
        id = json.getLong("id"),
        sourceVideoId = json.getLong("sourceVideoId"),
        sourceVideoPath = json.str("sourceVideoPath"),
        sourceVideoDurationSeconds = json.optLong("sourceVideoDurationSeconds", 0L),
        metadata = rowMetadataFromJson(json.getJSONObject("metadata")),
        growerContext = json.optJSONObject("growerContext")?.toString()?.fromStoredGrowerContext(),
        personalCoverTargetPercent = json.doubleOrNull("personalCoverTargetPercent")?.takeIf { it.isValidCoverTarget() },
        result = AnalysisResult(
            weedCount = r.optInt("weedCount", 0),
            monocotCount = r.optInt("monocotCount", 0),
            dicotCount = r.optInt("dicotCount", 0),
            areaM2 = r.doubleOrNull("areaM2"),
            areaMethod = r.str("areaMethod"),
            volumeCm3 = r.longOrNull("volumeCm3"),
            volumeMethod = r.str("volumeMethod"),
            framesScanned = r.optInt("framesScanned", 0),
            videoDurationSeconds = r.optLong("videoDurationSeconds", 0L),
            avgDetectionsPerFrame = r.doubleOrNull("avgDetectionsPerFrame")?.toFloat() ?: 0f,
            countingMethod = r.str("countingMethod"),
            scanQuality = r.str("scanQuality"),
            samplingRate = r.str("samplingRate"),
            annotatedVideoPath = r.strOrNull("annotatedVideoPath")?.ifBlank { null },
            confidenceThreshold = r.doubleOrNull("confidenceThreshold")?.toFloat() ?: 0f,
            modelInput = r.str("modelInput"),
            modelOutput = r.str("modelOutput"),
            treatment = r.optJSONObject("treatment")?.let(::treatmentFromJson),
            areaUnavailableCauses = r.strings("areaUnavailableCauses")
                .mapNotNull { name -> AreaUnavailableCause.entries.firstOrNull { it.name == name } }.toSet(),
            areaLowerBoundM2 = r.doubleOrNull("areaLowerBoundM2")?.takeIf { it >= 0.0 },
            unmeasuredWeedCount = r.optInt("unmeasuredWeedCount", 0),
            volumeLowerBoundCm3 = r.longOrNull("volumeLowerBoundCm3")?.takeIf { it >= 0L },
            weedsWithVolume = r.optInt("weedsWithVolume", 0),
            weedsWithEstimatedHeight = r.optInt("weedsWithEstimatedHeight", 0),
            underVineZone = r.str("underVineZone"),
            underVineZoneFollowed = r.optBoolean("underVineZoneFollowed", false),
            underVineZoneMatch = r.doubleOrNull("underVineZoneMatch"),
            areaFilledWeeds = r.optInt("areaFilledWeeds", 0),
            areaErrorPercent = r.doubleOrNull("areaErrorPercent"),
        ),
    )
}.getOrNull()

internal fun TreatmentRecommendation.toJson(): JSONObject = JSONObject()
    .put("weedProfile", weedProfile)
    .putNumber("weedCanopyAreaM2", weedCanopyAreaM2)
    .putNumber("surveyedGroundAreaM2", surveyedGroundAreaM2)
    .putNumber("percentGroundCover", percentGroundCover)
    .put("coverageTier", coverageTier)
    .put("coverageBasis", coverageBasis)
    .put("category", category)
    .put("outputWording", outputWording)
    .put("activeIngredients", JSONArray(activeIngredients))
    .put("requiredInputsBeforeProductOrRate", JSONArray(requiredInputsBeforeProductOrRate))
    .put("safetyGate", safetyGate)
    .put("typeBreakdown", typeBreakdown.toJsonArray())

internal fun treatmentFromJson(t: JSONObject) = TreatmentRecommendation(
    weedProfile = t.str("weedProfile"),
    weedCanopyAreaM2 = t.doubleOrNull("weedCanopyAreaM2"),
    surveyedGroundAreaM2 = t.doubleOrNull("surveyedGroundAreaM2"),
    percentGroundCover = t.doubleOrNull("percentGroundCover"),
    coverageTier = t.str("coverageTier"),
    coverageBasis = t.str("coverageBasis"),
    category = t.str("category"),
    outputWording = t.str("outputWording"),
    activeIngredients = t.strings("activeIngredients"),
    requiredInputsBeforeProductOrRate = t.strings("requiredInputsBeforeProductOrRate"),
    safetyGate = t.str("safetyGate"),
    typeBreakdown = t.optJSONArray("typeBreakdown")?.toTypeRecommendations().orEmpty(),
)

internal fun List<TypeRecommendation>.toJsonArray(): JSONArray = JSONArray().also { array ->
    forEach { type ->
        array.put(
            JSONObject()
                .put("typeLabel", type.typeLabel)
                .put("weedCanopyAreaM2", type.weedCanopyAreaM2 ?: JSONObject.NULL)
                .put("surveyedGroundAreaM2", type.surveyedGroundAreaM2 ?: JSONObject.NULL)
                .put("percentGroundCover", type.percentGroundCover ?: JSONObject.NULL)
                .put("coverageTier", type.coverageTier)
                .put("coverageBasis", type.coverageBasis)
                .put("category", type.category)
                .put("outputWording", type.outputWording)
                .put("activeIngredients", JSONArray(type.activeIngredients))
                .put("requiredInputsBeforeProductOrRate", JSONArray(type.requiredInputsBeforeProductOrRate))
                .put("safetyGate", type.safetyGate)
        )
    }
}

internal fun JSONArray.toTypeRecommendations(): List<TypeRecommendation> = List(length()) { index ->
    val obj = getJSONObject(index)
    TypeRecommendation(
        typeLabel = obj.optString("typeLabel"),
        weedCanopyAreaM2 = obj.doubleOrNull("weedCanopyAreaM2"),
        surveyedGroundAreaM2 = obj.doubleOrNull("surveyedGroundAreaM2"),
        percentGroundCover = obj.doubleOrNull("percentGroundCover"),
        coverageTier = obj.optString("coverageTier"),
        coverageBasis = obj.optString("coverageBasis"),
        category = obj.optString("category"),
        outputWording = obj.optString("outputWording"),
        activeIngredients = obj.strings("activeIngredients"),
        requiredInputsBeforeProductOrRate = obj.strings("requiredInputsBeforeProductOrRate"),
        safetyGate = obj.optString("safetyGate"),
    )
}

// ---- Camera/row setup (shared by drives and videos) ----

internal fun RowMetadata.toJson(): JSONObject = JSONObject()
    .put("block", block)
    .put("row", row)
    .put("cameraHeightMeters", cameraHeightMeters)
    .put("tiltDegrees", tiltDegrees)
    .put("tiltSource", tiltSource)
    .put("referenceCalibration", referenceCalibration)
    .put("rowLengthMeters", rowLengthMeters)
    .put("phoneModel", phoneModel)
    .put("cameraPosition", cameraPosition)
    .put("zoomProfile", zoomProfile)
    .put("lensProfile", lensProfile)
    .put("recordingMode", recordingMode)
    .put("horizontalFovDegrees", horizontalFovDegrees)
    .put("verticalFovDegrees", verticalFovDegrees)
    .put("fovSource", fovSource)
    .put("gpsLocation", gpsLocation)
    .putOpt("gpsUpdatedAtMillis", gpsUpdatedAtMillis)
    .putNumber("gpsAccuracyMeters", gpsAccuracyMeters?.toDouble())
    .put("locationLabel", locationLabel)
    .put("underVineZone", underVineZone)

internal fun rowMetadataFromJson(m: JSONObject): RowMetadata {
    val defaults = RowMetadata()
    return RowMetadata(
        block = m.str("block"),
        row = m.str("row"),
        cameraHeightMeters = m.str("cameraHeightMeters"),
        tiltDegrees = m.str("tiltDegrees"),
        tiltSource = m.str("tiltSource"),
        referenceCalibration = m.str("referenceCalibration"),
        rowLengthMeters = m.str("rowLengthMeters"),
        phoneModel = m.str("phoneModel"),
        cameraPosition = m.str("cameraPosition", defaults.cameraPosition),
        zoomProfile = m.str("zoomProfile", defaults.zoomProfile),
        lensProfile = m.str("lensProfile", defaults.lensProfile),
        recordingMode = m.str("recordingMode", defaults.recordingMode),
        horizontalFovDegrees = m.str("horizontalFovDegrees"),
        verticalFovDegrees = m.str("verticalFovDegrees"),
        fovSource = m.str("fovSource"),
        gpsLocation = m.str("gpsLocation", defaults.gpsLocation),
        gpsUpdatedAtMillis = m.longOrNull("gpsUpdatedAtMillis"),
        gpsAccuracyMeters = m.doubleOrNull("gpsAccuracyMeters")?.toFloat(),
        locationLabel = m.str("locationLabel"),
        underVineZone = m.str("underVineZone"),
    )
}

// ---- Saved videos ----

/** Null when [text] is not the named format (or is damaged), so the caller can try the old format. */
internal fun decodeVideosJson(text: String): List<SavedRowVideo>? = runCatching {
    val array = JSONObject(text).getJSONArray("videos")
    List(array.length()) { i ->
        val v = array.getJSONObject(i)
        SavedRowVideo(
            id = v.getLong("id"),
            filePath = v.str("filePath"),
            metadata = rowMetadataFromJson(v.getJSONObject("metadata")),
            durationSeconds = v.optLong("durationSeconds", 0L),
        )
    }
}.getOrNull()

internal fun String.isNamedRecordText(): Boolean = trimStart().startsWith("{")

// ---- JSON helpers: absent and null read as "no value"; non-finite numbers are not written ----

internal fun JSONObject.putNumber(key: String, value: Double?): JSONObject =
    if (value != null && value.isFinite()) put(key, value) else this

private fun JSONObject.str(key: String, default: String = ""): String =
    if (has(key) && !isNull(key)) optString(key, default) else default

private fun JSONObject.strOrNull(key: String): String? = if (has(key) && !isNull(key)) optString(key) else null

private fun JSONObject.doubleOrNull(key: String): Double? =
    if (has(key) && !isNull(key)) optDouble(key).takeIf { it.isFinite() } else null

private fun JSONObject.longOrNull(key: String): Long? =
    if (has(key) && !isNull(key)) runCatching { getLong(key) }.getOrNull() else null

private fun JSONObject.strings(key: String): List<String> =
    optJSONArray(key)?.let { array -> List(array.length()) { array.optString(it) } }.orEmpty()
