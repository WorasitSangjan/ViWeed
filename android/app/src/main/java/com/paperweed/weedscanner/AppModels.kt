package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.measure.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

// Shared types: a row video's setup (RowMetadata), a saved video and a saved analysis. (split from AppModels.kt on 2026-11-17)

data class RowMetadata(
    val block: String = "",
    val row: String = "",
    val cameraHeightMeters: String = "",
    val tiltDegrees: String = "",
    val tiltSource: String = "",
    /** Paper reference measured in this video (see GroundReference.kt); empty when none. */
    val referenceCalibration: String = "",
    val rowLengthMeters: String = "",
    val phoneModel: String = "",
    val cameraPosition: String = "Rear camera",
    val zoomProfile: String = "1x",
    val lensProfile: String = "Rear wide 1x",
    val recordingMode: String = RecordingVideoMode.StrongStabilization.label,
    val horizontalFovDegrees: String = "",
    val verticalFovDegrees: String = "",
    val fovSource: String = "",
    val gpsLocation: String = "GPS not captured yet",
    val gpsUpdatedAtMillis: Long? = null,
    val gpsAccuracyMeters: Float? = null,
    val locationLabel: String = "",
    /** Under-vine zone lines (UnderVineZone.encode()); empty = whole picture. */
    val underVineZone: String = "",
) {
    val title: String
        get() = displayTitle()

    internal fun displayTitle(savedAtMillis: Long? = null): String {
        locationLabel.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val parts = listOfNotNull(
            block.trim().takeIf { it.isNotEmpty() },
            row.trim().takeIf { it.isNotEmpty() }?.let { "Row $it" },
        )
        if (parts.isNotEmpty()) return parts.joinToString(" · ")
        if (savedAtMillis == null) return "New video"
        val time = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(Date(savedAtMillis))
        return "Video $time"
    }

    val cameraLine: String
        get() = "$setupLine · GPS: $gpsStatusLine"

    val setupLine: String
        get() = "Height: ${cameraHeightMeters.ifBlank { "Not set" }}${if (cameraHeightMeters.isBlank()) "" else " m"} · " +
            "Tilt: ${tiltDegrees.ifBlank { "Not set" }}${if (tiltDegrees.isBlank()) "" else "°"}"

    val fieldOfViewLabel: String
        get() = if (!hasFieldOfView) "Not set"
        else "$horizontalFovDegrees° × $verticalFovDegrees°"

    val hasFieldOfView: Boolean
        get() = horizontalFovDegrees.isNotBlank() && verticalFovDegrees.isNotBlank()

    val historyGpsLine: String
        get() {
            val accuracyLabel = gpsAccuracyMeters?.let { "Accuracy: ±${it.toInt()} m" } ?: "Accuracy: not available"
            return "GPS: ${gpsLocation.toHistoryGpsLabel()} ($accuracyLabel)"
        }

    val gpsStatusLine: String
        get() = gpsStatusLine(MeasurementUnits.Metric)

    fun gpsStatusLine(units: MeasurementUnits): String {
        val updatedAt = gpsUpdatedAtMillis ?: return when (gpsLocation) {
            "GPS not captured yet" -> "Not captured. Go to Setup and tap Refresh GPS."
            "Location permission needed" -> "Permission needed. Go to Setup and tap Refresh GPS."
            "Waiting for fresh GPS" -> "Waiting. Stay outside and tap Refresh GPS again."
            "GPS unavailable" -> "Unavailable. Turn on Location, then refresh in Setup."
            else -> gpsLocation
        }
        val ageSeconds = ((System.currentTimeMillis() - updatedAt) / 1000).coerceAtLeast(0)
        val ageLabel = if (ageSeconds < 60) {
            "${ageSeconds}s ago"
        } else {
            "${ageSeconds / 60}m ago"
        }
        val accuracyLabel = gpsAccuracyMeters?.let { " · ±${units.length(it.toDouble())}" }.orEmpty()
        return "$gpsLocation · updated $ageLabel$accuracyLabel"
    }

    fun hasFreshGps(
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = 100_000L,
        maxAccuracyMeters: Float = 20f,
    ): Boolean {
        val updatedAt = gpsUpdatedAtMillis ?: return false
        if (!gpsLocation.isCoordinateLabel()) return false
        if (nowMillis - updatedAt > maxAgeMillis) return false
        val accuracy = gpsAccuracyMeters ?: return true
        return accuracy <= maxAccuracyMeters
    }
}

internal fun String.toHistoryGpsLabel(): String = when (this) {
    "GPS not captured yet" -> "Not captured"
    "Location permission needed" -> "Not captured"
    "Waiting for fresh GPS" -> "Not captured"
    "GPS unavailable" -> "Not available"
    else -> this
}

data class SavedRowVideo(
    val id: Long,
    val filePath: String,
    val metadata: RowMetadata,
    val durationSeconds: Long,
) {
    val title: String
        get() = metadata.displayTitle(id)

    val fileName: String
        get() = filePath.substringAfterLast("/")
}

data class SavedAnalysisRecord(
    val id: Long,
    val sourceVideoId: Long,
    val sourceVideoPath: String,
    val sourceVideoDurationSeconds: Long,
    val metadata: RowMetadata,
    val result: AnalysisResult,
    val growerContext: GrowerContext? = null,
    val personalCoverTargetPercent: Double? = null,
) {
    val title: String
        get() = metadata.displayTitle(sourceVideoId)
}
