package com.paperweed.weedscanner

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

private const val StoreName = "weedscanner_analysis_history"
private const val RecordsKey = "saved_analysis_records"
private const val Separator = "\u001F"
private const val RecordSeparator = "\u001E"
private const val ListSeparator = "\u001D"
private const val MigratedKey = "copied_from_shared_preferences"

/**
 * Saved drive analyses, kept in the app's SQLite database (weedscanner.db, from 2026-11-13):
 *  - drives: one row per analysed drive, with searchable columns (block, row, date, counts, area, volume, cover)
 *    plus the full record text in the same field format as before;
 *  - weeds: one row per counted weed (type, video time = place along the row, area, height and its source).
 * Records saved before 2026-11-13 in shared preferences are copied in once; that old copy is left untouched.
 */
class AnalysisHistoryStore(context: Context, databaseName: String = WeedDatabase.DefaultName) {
    private val preferences = context.getSharedPreferences(StoreName, Context.MODE_PRIVATE)
    private val database = WeedDatabase.open(context, databaseName)

    init {
        copyPreferenceRecordsOnce()
    }

    fun saveCoverTarget(recordId: Long, targetPercent: Double?): List<SavedAnalysisRecord>? {
        if (targetPercent != null && !targetPercent.isValidCoverTarget()) return null
        return updateOne(recordId) { it.copy(personalCoverTargetPercent = targetPercent) }
    }

    fun saveGrowerContext(recordId: Long, context: GrowerContext): List<SavedAnalysisRecord>? =
        updateOne(recordId) { it.copy(growerContext = context) }

    fun load(): List<SavedAnalysisRecord> = database.readableDatabase
        .rawQuery("SELECT record_text FROM drives ORDER BY id DESC", null).use { cursor ->
            buildList { while (cursor.moveToNext()) decodeRecord(cursor.getString(0))?.let(::add) }
        }
        .sortedByDescending { it.id }

    /** Replaces the saved list: drives not in [records] are deleted with their weeds. */
    fun save(records: List<SavedAnalysisRecord>) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            val keep = records.map { it.id }.toSet()
            val existing = db.rawQuery("SELECT id FROM drives", null).use { c ->
                buildList { while (c.moveToNext()) add(c.getLong(0)) }
            }
            existing.filter { it !in keep }.forEach { id -> deleteDrive(db, id) }
            records.forEach { writeDrive(db, it) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Every counted weed of one drive, in the order the weeds were found. */
    fun loadWeeds(driveId: Long): List<WeedRecord> = database.readableDatabase.rawQuery(
        "SELECT track_id, class_index, first_seen_s, last_seen_s, area_m2, height_cm, height_source, top_cm, area_source " +
            "FROM weeds WHERE drive_id = ? ORDER BY track_id",
        arrayOf(driveId.toString()),
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(
                WeedRecord(
                    trackId = c.getInt(0),
                    classIndex = c.intOrNull(1),
                    firstSeenSeconds = c.doubleOrNull(2),
                    lastSeenSeconds = c.doubleOrNull(3),
                    areaM2 = c.doubleOrNull(4),
                    heightCm = c.doubleOrNull(5),
                    heightSource = c.getString(6)?.let { name -> HeightSource.entries.firstOrNull { it.name == name } },
                    topCm = c.doubleOrNull(7),
                    areaSource = c.getString(8)?.let { name -> AreaSource.entries.firstOrNull { it.name == name } },
                ),
            )
        }
    }

    private fun updateOne(recordId: Long, change: (SavedAnalysisRecord) -> SavedAnalysisRecord): List<SavedAnalysisRecord>? {
        val records = load()
        val target = records.firstOrNull { it.id == recordId } ?: return null
        val updated = change(target)
        val ok = runCatching {
            val db = database.writableDatabase
            db.beginTransaction()
            try {
                writeDrive(db, updated)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }.isSuccess
        if (!ok) return null
        return records.map { if (it.id == recordId) updated else it }
    }

    private fun writeDrive(db: SQLiteDatabase, record: SavedAnalysisRecord) {
        val result = record.result
        val treatment = result.treatment
        val values = ContentValues().apply {
            put("id", record.id)
            put("video_id", record.sourceVideoId)
            put("video_path", record.sourceVideoPath)
            put("block_name", record.metadata.block.trim())
            put("row_name", record.metadata.row.trim())
            put("analysed_at_ms", record.id)
            put("video_s", result.videoDurationSeconds)
            put("row_length_m", record.metadata.rowLengthMeters.toDoubleOrNull())
            put("weeds", result.weedCount)
            put("monocots", result.monocotCount)
            put("dicots", result.dicotCount)
            put("area_m2", result.areaM2)
            put("area_lower_m2", result.areaLowerBoundM2)
            put("volume_cm3", result.volumeCm3)
            put("volume_lower_cm3", result.volumeLowerBoundCm3)
            put("cover_percent", treatment?.percentGroundCover)
            put("surveyed_m2", treatment?.surveyedGroundAreaM2)
            put("scan_quality", result.scanQuality)
            put("record_text", encodeRecord(record))
        }
        db.insertWithOnConflict("drives", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        values.remove("id")
        db.update("drives", values, "id = ?", arrayOf(record.id.toString()))
        // Weeds are only in a fresh analysis result (loaded records do not carry them); never wipe saved weeds.
        if (result.weeds.isNotEmpty()) {
            db.delete("weeds", "drive_id = ?", arrayOf(record.id.toString()))
            result.weeds.forEach { weed ->
                db.insert("weeds", null, ContentValues().apply {
                    put("drive_id", record.id)
                    put("track_id", weed.trackId)
                    put("class_index", weed.classIndex)
                    put("first_seen_s", weed.firstSeenSeconds)
                    put("last_seen_s", weed.lastSeenSeconds)
                    put("area_m2", weed.areaM2)
                    put("height_cm", weed.heightCm)
                    put("height_source", weed.heightSource?.name)
                    put("volume_cm3", weed.volumeCm3)
                    put("top_cm", weed.topCm)
                    put("area_source", weed.areaSource?.name)
                })
            }
        }
    }

    private fun deleteDrive(db: SQLiteDatabase, id: Long) {
        db.delete("weeds", "drive_id = ?", arrayOf(id.toString()))
        db.delete("drives", "id = ?", arrayOf(id.toString()))
    }

    private fun copyPreferenceRecordsOnce() {
        val db = database.writableDatabase
        val done = db.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(MigratedKey)).use { it.moveToFirst() }
        if (done) return
        val old = decodeLegacyRecords(preferences.getString(RecordsKey, null).orEmpty())
        db.beginTransaction()
        try {
            old.forEach { writeDrive(db, it) }
            db.insert("meta", null, ContentValues().apply {
                put("key", MigratedKey)
                put("value", "${old.size} records copied at ${System.currentTimeMillis()}")
            })
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

/** Records in the pre-2026-11-13 shared-preferences text (kept so old saves still load). */
internal fun decodeLegacyRecords(raw: String): List<SavedAnalysisRecord> {
    if (raw.isBlank()) return emptyList()
    return raw.split(RecordSeparator).mapNotNull(::decodeRecord).sortedByDescending { it.id }
}

internal fun decodeRecord(record: String): SavedAnalysisRecord? {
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
            pressure = parts[24],
            weedDensityPerM2 = parts.getOrNull(44)?.toDoubleOrNull(),
            pressureBasis = parts.getOrNull(45).orEmpty(),
            weedCanopyAreaM2 = parts.getOrNull(57)?.toDoubleOrNull(),
            surveyedGroundAreaM2 = parts.getOrNull(58)?.toDoubleOrNull(),
            percentGroundCover = parts.getOrNull(50)?.toDoubleOrNull(),
            coverageTier = parts.getOrNull(51).orEmpty(),
            coverageBasis = parts.getOrNull(52).orEmpty(),
            estimatedCarrierVolumeLiters = parts.getOrNull(53)?.toDoubleOrNull(),
            carrierVolumeBasis = parts.getOrNull(54).orEmpty(),
            category = parts[25],
            detectionSummary = parts.getOrNull(47).orEmpty(),
            outputWording = parts[26],
            activeIngredients = parts[27].splitList(),
            requiredInputsBeforeProductOrRate = parts[28].splitList(),
            safetyGate = parts[29],
            globalSafetyNote = parts.getOrNull(30).orEmpty(),
            densityAssessmentNote = parts.getOrNull(48).orEmpty(),
            regionScopeNote = parts.getOrNull(59).orEmpty(),
            vineAgeCaveat = parts.getOrNull(60).orEmpty(),
            typeBreakdown = parts.getOrNull(55).orEmpty().toTypeRecommendationList(),
            multiTypeTreatmentNote = parts.getOrNull(56).orEmpty(),
            databaseVersion = parts.getOrNull(46)?.toIntOrNull() ?: 0,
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

internal fun encodeRecord(record: SavedAnalysisRecord): String {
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
        treatment?.pressure.orEmpty(),
        treatment?.category.orEmpty(),
        treatment?.outputWording.orEmpty(),
        treatment?.activeIngredients?.joinToString(ListSeparator).orEmpty(),
        treatment?.requiredInputsBeforeProductOrRate?.joinToString(ListSeparator).orEmpty(),
        treatment?.safetyGate.orEmpty(),
        treatment?.globalSafetyNote.orEmpty(),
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
        treatment?.weedDensityPerM2?.toString().orEmpty(),
        treatment?.pressureBasis.orEmpty(),
        treatment?.databaseVersion?.toString().orEmpty(),
        treatment?.detectionSummary.orEmpty(),
        treatment?.densityAssessmentNote.orEmpty(),
        record.metadata.rowLengthMeters,
        treatment?.percentGroundCover?.toString().orEmpty(),
        treatment?.coverageTier.orEmpty(),
        treatment?.coverageBasis.orEmpty(),
        treatment?.estimatedCarrierVolumeLiters?.toString().orEmpty(),
        treatment?.carrierVolumeBasis.orEmpty(),
        treatment?.typeBreakdown.orEmpty().toEncodedJson(),
        treatment?.multiTypeTreatmentNote.orEmpty(),
        treatment?.weedCanopyAreaM2?.toString().orEmpty(),
        treatment?.surveyedGroundAreaM2?.toString().orEmpty(),
        treatment?.regionScopeNote.orEmpty(),
        treatment?.vineAgeCaveat.orEmpty(),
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

private fun Cursor.doubleOrNull(i: Int): Double? = if (isNull(i)) null else getDouble(i)
private fun Cursor.intOrNull(i: Int): Int? = if (isNull(i)) null else getInt(i)

private fun String.splitList(): List<String> {
    if (isBlank()) return emptyList()
    return split(ListSeparator).filter { it.isNotBlank() }
}

private fun String.toZoomProfileLabel(): String = if (this == "1x recommended") "1x" else this

// The per-type (monocot/dicot) breakdown is a list of structured records, which doesn't fit
// the flat pipe-delimited scheme used for every other field. It's encoded as a JSON array
// string and stored in a single field slot instead, so it survives save/reload like everything
// else in this record.
private fun List<TypeRecommendation>.toEncodedJson(): String {
    if (isEmpty()) return ""
    val array = JSONArray()
    forEach { type ->
        val obj = JSONObject()
        obj.put("typeLabel", type.typeLabel)
        obj.put("weedCanopyAreaM2", type.weedCanopyAreaM2 ?: JSONObject.NULL)
        obj.put("surveyedGroundAreaM2", type.surveyedGroundAreaM2 ?: JSONObject.NULL)
        obj.put("percentGroundCover", type.percentGroundCover ?: JSONObject.NULL)
        obj.put("coverageTier", type.coverageTier)
        obj.put("coverageBasis", type.coverageBasis)
        obj.put("category", type.category)
        obj.put("outputWording", type.outputWording)
        obj.put("activeIngredients", JSONArray(type.activeIngredients))
        obj.put("requiredInputsBeforeProductOrRate", JSONArray(type.requiredInputsBeforeProductOrRate))
        obj.put("safetyGate", type.safetyGate)
        obj.put("estimatedCarrierVolumeLiters", type.estimatedCarrierVolumeLiters ?: JSONObject.NULL)
        obj.put("carrierVolumeBasis", type.carrierVolumeBasis)
        array.put(obj)
    }
    return array.toString()
}

private fun String.toTypeRecommendationList(): List<TypeRecommendation> {
    if (isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(this)
        List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            TypeRecommendation(
                typeLabel = obj.optString("typeLabel"),
                weedCanopyAreaM2 = if (obj.isNull("weedCanopyAreaM2")) null else obj.optDouble("weedCanopyAreaM2"),
                surveyedGroundAreaM2 = if (obj.isNull("surveyedGroundAreaM2")) null else obj.optDouble("surveyedGroundAreaM2"),
                percentGroundCover = if (obj.isNull("percentGroundCover")) null else obj.optDouble("percentGroundCover"),
                coverageTier = obj.optString("coverageTier"),
                coverageBasis = obj.optString("coverageBasis"),
                category = obj.optString("category"),
                outputWording = obj.optString("outputWording"),
                activeIngredients = obj.optJSONArray("activeIngredients")?.let { ingredients ->
                    List(ingredients.length()) { i -> ingredients.optString(i) }
                }.orEmpty(),
                requiredInputsBeforeProductOrRate = obj.optJSONArray("requiredInputsBeforeProductOrRate")?.let { inputs ->
                    List(inputs.length()) { i -> inputs.optString(i) }
                }.orEmpty(),
                safetyGate = obj.optString("safetyGate"),
                estimatedCarrierVolumeLiters = if (obj.isNull("estimatedCarrierVolumeLiters")) {
                    null
                } else {
                    obj.optDouble("estimatedCarrierVolumeLiters")
                },
                carrierVolumeBasis = obj.optString("carrierVolumeBasis"),
            )
        }
    }.getOrElse { emptyList() }
}
