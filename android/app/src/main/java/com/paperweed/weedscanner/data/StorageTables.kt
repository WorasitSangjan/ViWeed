package com.paperweed.weedscanner.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*

/*
 * Tables of the app database (viweed.db). One column per value, named in snake_case with the unit as a suffix
 * (_m, _m2, _cm, _cm3, _s, _ms, _deg, _pct). The layout of every version is exported to app/schemas/.
 *
 *  videos  one row per row video kept by the app (the .mp4 itself stays in app storage)
 *  drives  one row per analysis of a video: counts, area, volume, methods, setup used, references
 *  weeds   one row per counted weed of a drive (type, place along the row, area, height)
 *  info    app bookkeeping, e.g. when old saves were imported
 */

/** Camera and row setup of a video; stored in videos as is and in drives with the prefix setup_. */
data class SetupColumns(
    val block: String,
    @ColumnInfo(name = "row_name") val row: String,
    /** Setup values stay as typed text (e.g. "0.82"), as the setup screens show them. */
    @ColumnInfo(name = "camera_height_m") val cameraHeightMeters: String,
    @ColumnInfo(name = "tilt_deg") val tiltDegrees: String,
    @ColumnInfo(name = "tilt_source") val tiltSource: String,
    @ColumnInfo(name = "paper_reference") val referenceCalibration: String,
    @ColumnInfo(name = "row_length_m") val rowLengthMeters: String,
    @ColumnInfo(name = "phone_model") val phoneModel: String,
    @ColumnInfo(name = "camera_position") val cameraPosition: String,
    @ColumnInfo(name = "zoom") val zoomProfile: String,
    @ColumnInfo(name = "lens") val lensProfile: String,
    @ColumnInfo(name = "recording_mode") val recordingMode: String,
    @ColumnInfo(name = "fov_horizontal_deg") val horizontalFovDegrees: String,
    @ColumnInfo(name = "fov_vertical_deg") val verticalFovDegrees: String,
    @ColumnInfo(name = "fov_source") val fovSource: String,
    @ColumnInfo(name = "gps_location") val gpsLocation: String,
    @ColumnInfo(name = "gps_updated_at_ms") val gpsUpdatedAtMillis: Long?,
    @ColumnInfo(name = "gps_accuracy_m") val gpsAccuracyMeters: Float?,
    @ColumnInfo(name = "location_label") val locationLabel: String,
    @ColumnInfo(name = "under_vine_zone") val underVineZone: String,
)

@Entity(tableName = "videos")
data class VideoEntity(
    /** Time the video was saved (ms since 1970); also its id. */
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "duration_s") val durationSeconds: Long,
    @Embedded val setup: SetupColumns,
)

@Entity(
    tableName = "drives",
    indices = [Index("video_id"), Index(value = ["setup_block", "setup_row_name", "id"])],
)
data class DriveEntity(
    /** Time the analysis was saved (ms since 1970); also its id. */
    @PrimaryKey val id: Long,
    /** The analysed video; kept when the video itself is deleted. */
    @ColumnInfo(name = "video_id") val videoId: Long,
    @ColumnInfo(name = "video_path") val videoPath: String,
    @ColumnInfo(name = "video_duration_s") val videoDurationSeconds: Long,
    @Embedded(prefix = "setup_") val setup: SetupColumns,

    // Counts
    @ColumnInfo(name = "weeds") val weedCount: Int,
    @ColumnInfo(name = "grasses") val monocotCount: Int,
    @ColumnInfo(name = "broadleaves") val dicotCount: Int,

    // Area
    @ColumnInfo(name = "area_m2") val areaM2: Double?,
    @ColumnInfo(name = "area_lower_m2") val areaLowerBoundM2: Double?,
    @ColumnInfo(name = "area_error_pct") val areaErrorPercent: Double?,
    @ColumnInfo(name = "area_method") val areaMethod: String,
    /** Names of AreaUnavailableCause, comma-separated. */
    @ColumnInfo(name = "area_unavailable_causes") val areaUnavailableCauses: String,
    @ColumnInfo(name = "unmeasured_weeds") val unmeasuredWeedCount: Int,
    @ColumnInfo(name = "area_filled_weeds") val areaFilledWeeds: Int,

    // Volume (experimental)
    @ColumnInfo(name = "volume_cm3") val volumeCm3: Long?,
    @ColumnInfo(name = "volume_lower_cm3") val volumeLowerBoundCm3: Long?,
    @ColumnInfo(name = "volume_method") val volumeMethod: String,
    @ColumnInfo(name = "weeds_with_volume") val weedsWithVolume: Int,
    @ColumnInfo(name = "weeds_with_estimated_height") val weedsWithEstimatedHeight: Int,

    // How the video was analysed
    @ColumnInfo(name = "detection_mode") val scanQuality: String,
    @ColumnInfo(name = "sampling_rate") val samplingRate: String,
    @ColumnInfo(name = "frames_scanned") val framesScanned: Int,
    @ColumnInfo(name = "video_s") val videoDurationAnalysedSeconds: Long,
    @ColumnInfo(name = "avg_detections_per_frame") val avgDetectionsPerFrame: Float,
    @ColumnInfo(name = "confidence_threshold") val confidenceThreshold: Float,
    @ColumnInfo(name = "counting_method") val countingMethod: String,
    @ColumnInfo(name = "model_input") val modelInput: String,
    @ColumnInfo(name = "model_output") val modelOutput: String,
    @ColumnInfo(name = "detected_video_path") val annotatedVideoPath: String?,
    @ColumnInfo(name = "counted_zone") val underVineZone: String,
    @ColumnInfo(name = "counted_zone_followed") val underVineZoneFollowed: Boolean,
    @ColumnInfo(name = "counted_zone_match") val underVineZoneMatch: Double?,

    // Grower answers and references
    /** GrowerContext as JSON (GrowerContext.kt); null = not answered. */
    @ColumnInfo(name = "grower_answers_json") val growerAnswersJson: String?,
    @ColumnInfo(name = "cover_target_pct") val coverTargetPercent: Double?,
    /** TreatmentRecommendation as JSON (SavedRecordJson.kt); null = none. */
    @ColumnInfo(name = "references_json") val referencesJson: String?,
)

@Entity(
    tableName = "weeds",
    primaryKeys = ["drive_id", "track_id"],
    foreignKeys = [ForeignKey(DriveEntity::class, ["id"], ["drive_id"], onDelete = ForeignKey.CASCADE)],
)
data class WeedEntity(
    @ColumnInfo(name = "drive_id") val driveId: Long,
    @ColumnInfo(name = "track_id") val trackId: Int,
    /** 0 = broadleaf (dicot), 1 = grass (monocot), null = unknown. */
    @ColumnInfo(name = "class_index") val classIndex: Int?,
    /** Video time = place along the row. */
    @ColumnInfo(name = "first_seen_s") val firstSeenSeconds: Double?,
    @ColumnInfo(name = "last_seen_s") val lastSeenSeconds: Double?,
    @ColumnInfo(name = "area_m2") val areaM2: Double?,
    /** Measured or Filled. */
    @ColumnInfo(name = "area_source") val areaSource: String?,
    @ColumnInfo(name = "height_cm") val heightCm: Double?,
    /** Measured or Filled. */
    @ColumnInfo(name = "height_source") val heightSource: String?,
    /** Measured plant top, experimental. */
    @ColumnInfo(name = "top_cm") val topCm: Double?,
)

@Entity(tableName = "info")
data class InfoEntity(
    @PrimaryKey val key: String,
    val value: String,
)
