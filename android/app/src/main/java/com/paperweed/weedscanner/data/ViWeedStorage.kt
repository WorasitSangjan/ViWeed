package com.paperweed.weedscanner.data

import android.content.Context
import android.util.Log
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.AreaSource
import com.paperweed.weedscanner.HeightSource
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.SavedRowVideo
import com.paperweed.weedscanner.WeedRecord
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.GrowerContext
import com.paperweed.weedscanner.guidance.fromStoredGrowerContext
import com.paperweed.weedscanner.guidance.isValidCoverTarget
import com.paperweed.weedscanner.guidance.toStoredGrowerContext
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.AreaUnavailableCause
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.completeWith
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * The one place the app reads and saves videos, drives and weeds.
 *
 * Reads are suspend functions. Saves return at once. Every read and save goes through one queue and runs strictly
 * one after another in the order asked (a read sees every earlier save), on a scope that outlives the screen,
 * so a save is not lost when the screen closes.
 * Each save touches only its own row. The first use imports saves made before this database (LegacyImport).
 */
class ViWeedStorage internal constructor(
    private val database: ViWeedDatabase,
    private val importOldSaves: (suspend (ViWeedDatabase) -> Unit)?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private var imported = false

    init {
        scope.launch {
            for (job in queue) {
                if (!imported) {
                    imported = true
                    importOldSaves?.let { import ->
                        runCatching { import(database) }.onFailure { Log.e(Tag, "Import failed", it) }
                    }
                }
                job()
            }
        }
    }

    suspend fun loadVideos(): List<SavedRowVideo> = onQueue { database.videos().all().map { it.toVideo() } }

    suspend fun loadDrives(): List<SavedAnalysisRecord> = onQueue { database.drives().all().map { it.toRecord() } }

    /** Every counted weed of one drive, in the order the weeds were found. */
    suspend fun loadWeeds(driveId: Long): List<WeedRecord> =
        onQueue { database.drives().weeds(driveId).map { it.toWeed() } }

    fun saveVideo(video: SavedRowVideo) = save("video ${video.id}") { database.videos().save(video.toEntity()) }

    fun deleteVideo(id: Long) = save("delete video $id") { database.videos().delete(id) }

    /** Saves a drive; when its result carries weeds (a fresh analysis), they replace the saved weeds. */
    fun saveDrive(record: SavedAnalysisRecord) = save("drive ${record.id}") {
        database.drives().saveWithWeeds(record.toEntity(), record.result.weeds.map { it.toEntity(record.id) })
    }

    fun deleteDrive(id: Long) = save("delete drive $id") { database.drives().delete(id) }

    fun saveGrowerContext(driveId: Long, context: GrowerContext?) = save("answers $driveId") {
        database.drives().saveGrowerAnswers(driveId, context.toStoredGrowerContext().ifEmpty { null })
    }

    /** An invalid target (outside 0-100, NaN) is ignored and the saved one kept; null clears it. */
    fun saveCoverTarget(driveId: Long, percent: Double?) {
        if (percent != null && !percent.isValidCoverTarget()) return
        save("cover target $driveId") { database.drives().saveCoverTarget(driveId, percent) }
    }

    /** Waits until every save asked for so far is written (for tests). */
    suspend fun awaitSaves() = onQueue { }

    private fun save(what: String, block: suspend () -> Unit) {
        queue.trySend { runCatching { block() }.onFailure { Log.e(Tag, "Could not save $what", it) } }
    }

    private suspend fun <T> onQueue(block: suspend () -> T): T {
        val answer = CompletableDeferred<T>()
        queue.send { answer.completeWith(runCatching { block() }) }
        return answer.await()
    }

    companion object {
        private const val Tag = "ViWeedStorage"

        @Volatile private var instance: ViWeedStorage? = null

        fun get(context: Context): ViWeedStorage = instance ?: synchronized(this) {
            instance ?: run {
                val app = context.applicationContext
                ViWeedStorage(ViWeedDatabase.open(app)) { db -> LegacyImport(app).runOnce(db) }.also { instance = it }
            }
        }
    }
}

// ---- Rows <-> app objects ----

internal fun RowMetadata.toColumns() = SetupColumns(
    block = block, row = row, cameraHeightMeters = cameraHeightMeters, tiltDegrees = tiltDegrees,
    tiltSource = tiltSource, referenceCalibration = referenceCalibration, rowLengthMeters = rowLengthMeters,
    phoneModel = phoneModel, cameraPosition = cameraPosition, zoomProfile = zoomProfile, lensProfile = lensProfile,
    recordingMode = recordingMode, horizontalFovDegrees = horizontalFovDegrees, verticalFovDegrees = verticalFovDegrees,
    fovSource = fovSource, gpsLocation = gpsLocation, gpsUpdatedAtMillis = gpsUpdatedAtMillis,
    gpsAccuracyMeters = gpsAccuracyMeters, locationLabel = locationLabel, underVineZone = underVineZone,
)

internal fun SetupColumns.toMetadata() = RowMetadata(
    block = block, row = row, cameraHeightMeters = cameraHeightMeters, tiltDegrees = tiltDegrees,
    tiltSource = tiltSource, referenceCalibration = referenceCalibration, rowLengthMeters = rowLengthMeters,
    phoneModel = phoneModel, cameraPosition = cameraPosition, zoomProfile = zoomProfile, lensProfile = lensProfile,
    recordingMode = recordingMode, horizontalFovDegrees = horizontalFovDegrees, verticalFovDegrees = verticalFovDegrees,
    fovSource = fovSource, gpsLocation = gpsLocation, gpsUpdatedAtMillis = gpsUpdatedAtMillis,
    gpsAccuracyMeters = gpsAccuracyMeters, locationLabel = locationLabel, underVineZone = underVineZone,
)

internal fun SavedRowVideo.toEntity() = VideoEntity(id, filePath, durationSeconds, metadata.toColumns())

internal fun VideoEntity.toVideo() = SavedRowVideo(id, filePath, setup.toMetadata(), durationSeconds)

internal fun SavedAnalysisRecord.toEntity(): DriveEntity {
    val r = result
    return DriveEntity(
        id = id, videoId = sourceVideoId, videoPath = sourceVideoPath, videoDurationSeconds = sourceVideoDurationSeconds,
        setup = metadata.toColumns(),
        weedCount = r.weedCount, monocotCount = r.monocotCount, dicotCount = r.dicotCount,
        areaM2 = r.areaM2.finite(), areaLowerBoundM2 = r.areaLowerBoundM2.finite(),
        areaErrorPercent = r.areaErrorPercent.finite(), areaMethod = r.areaMethod,
        areaUnavailableCauses = r.areaUnavailableCauses.map { it.name }.sorted().joinToString(","),
        unmeasuredWeedCount = r.unmeasuredWeedCount, areaFilledWeeds = r.areaFilledWeeds,
        volumeCm3 = r.volumeCm3, volumeLowerBoundCm3 = r.volumeLowerBoundCm3, volumeMethod = r.volumeMethod,
        weedsWithVolume = r.weedsWithVolume, weedsWithEstimatedHeight = r.weedsWithEstimatedHeight,
        scanQuality = r.scanQuality, samplingRate = r.samplingRate, framesScanned = r.framesScanned,
        videoDurationAnalysedSeconds = r.videoDurationSeconds, avgDetectionsPerFrame = r.avgDetectionsPerFrame,
        confidenceThreshold = r.confidenceThreshold, countingMethod = r.countingMethod,
        modelInput = r.modelInput, modelOutput = r.modelOutput, annotatedVideoPath = r.annotatedVideoPath,
        underVineZone = r.underVineZone, underVineZoneFollowed = r.underVineZoneFollowed,
        underVineZoneMatch = r.underVineZoneMatch.finite(),
        growerAnswersJson = growerContext.toStoredGrowerContext().ifEmpty { null },
        coverTargetPercent = personalCoverTargetPercent?.takeIf { it.isValidCoverTarget() },
        referencesJson = r.treatment?.toJson()?.toString(),
    )
}

internal fun DriveEntity.toRecord() = SavedAnalysisRecord(
    id = id, sourceVideoId = videoId, sourceVideoPath = videoPath, sourceVideoDurationSeconds = videoDurationSeconds,
    metadata = setup.toMetadata(),
    growerContext = growerAnswersJson?.fromStoredGrowerContext(),
    personalCoverTargetPercent = coverTargetPercent?.takeIf { it.isValidCoverTarget() },
    result = AnalysisResult(
        weedCount = weedCount, monocotCount = monocotCount, dicotCount = dicotCount,
        areaM2 = areaM2, areaMethod = areaMethod, volumeCm3 = volumeCm3, volumeMethod = volumeMethod,
        framesScanned = framesScanned, videoDurationSeconds = videoDurationAnalysedSeconds,
        avgDetectionsPerFrame = avgDetectionsPerFrame, countingMethod = countingMethod, scanQuality = scanQuality,
        samplingRate = samplingRate, annotatedVideoPath = annotatedVideoPath, confidenceThreshold = confidenceThreshold,
        modelInput = modelInput, modelOutput = modelOutput,
        treatment = referencesJson?.let { runCatching { treatmentFromJson(JSONObject(it)) }.getOrNull() },
        areaUnavailableCauses = areaUnavailableCauses.split(',')
            .mapNotNull { name -> AreaUnavailableCause.entries.firstOrNull { it.name == name } }.toSet(),
        areaLowerBoundM2 = areaLowerBoundM2, unmeasuredWeedCount = unmeasuredWeedCount,
        volumeLowerBoundCm3 = volumeLowerBoundCm3, weedsWithVolume = weedsWithVolume,
        weedsWithEstimatedHeight = weedsWithEstimatedHeight, underVineZone = underVineZone,
        underVineZoneFollowed = underVineZoneFollowed, underVineZoneMatch = underVineZoneMatch,
        areaFilledWeeds = areaFilledWeeds, areaErrorPercent = areaErrorPercent,
    ),
)

internal fun WeedRecord.toEntity(driveId: Long) = WeedEntity(
    driveId = driveId, trackId = trackId, classIndex = classIndex, firstSeenSeconds = firstSeenSeconds,
    lastSeenSeconds = lastSeenSeconds, areaM2 = areaM2, areaSource = areaSource?.name, heightCm = heightCm,
    heightSource = heightSource?.name, topCm = topCm,
)

internal fun WeedEntity.toWeed() = WeedRecord(
    trackId = trackId, classIndex = classIndex, firstSeenSeconds = firstSeenSeconds, lastSeenSeconds = lastSeenSeconds,
    areaM2 = areaM2, heightCm = heightCm,
    heightSource = heightSource?.let { name -> HeightSource.entries.firstOrNull { it.name == name } },
    topCm = topCm,
    areaSource = areaSource?.let { name -> AreaSource.entries.firstOrNull { it.name == name } },
)

private fun Double?.finite(): Double? = this?.takeIf { it.isFinite() }
