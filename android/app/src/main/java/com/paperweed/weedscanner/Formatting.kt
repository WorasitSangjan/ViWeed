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

// Number, time and place formats shown on screens. (split from AppModels.kt on 2026-11-17)

fun formatDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

fun formatVolumeCm3(volumeCm3: Long?): String {
    if (volumeCm3 == null) return "Pending"
    if (volumeCm3 <= 0L) return "0 m³"
    return when {
        volumeCm3 < 500L -> "<0.001 m³"
        else -> "%.3f m³".format(Locale.US, volumeCm3 / 1_000_000.0)
    }
}

fun formatAreaM2(areaM2: Double?): String {
    if (areaM2 == null || !areaM2.isFinite()) return "Unavailable"
    if (areaM2 <= 0.0) return "0 m²"
    return when {
        areaM2 >= 0.01 -> "%.2f m²".format(Locale.US, areaM2)
        else -> "%.1f cm²".format(Locale.US, areaM2 * 10_000.0)
    }
}

fun formatLiters(liters: Double?): String {
    if (liters == null || !liters.isFinite()) return "Unavailable"
    return "%.2f L".format(Locale.US, liters)
}

fun formatSavedTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.US)
    return formatter.format(Date(timestampMillis))
}

fun String.isCoordinateLabel(): Boolean {
    val parts = split(",").map { it.trim().toDoubleOrNull() }
    if (parts.size != 2 || parts.any { it == null }) return false
    val latitude = parts[0] ?: return false
    val longitude = parts[1] ?: return false
    return latitude in -90.0..90.0 && longitude in -180.0..180.0
}
