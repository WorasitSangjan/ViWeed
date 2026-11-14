package com.paperweed.weedscanner

import android.content.Context

private const val StoreName = "weedscanner_history"
private const val VideosKey = "saved_videos"
private const val Separator = "\u001F"
private const val RecordSeparator = "\u001E"

class VideoHistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(StoreName, Context.MODE_PRIVATE)

    fun load(): List<SavedRowVideo> {
        val raw = preferences.getString(VideosKey, null).orEmpty()
        if (raw.isBlank()) return emptyList()

        return raw.split(RecordSeparator)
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
    }

    fun save(videos: List<SavedRowVideo>) {
        val raw = videos.joinToString(RecordSeparator) { video ->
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
        preferences.edit().putString(VideosKey, raw).apply()
    }
}

private fun String.toZoomProfileLabel(): String = if (this == "1x recommended") "1x" else this
