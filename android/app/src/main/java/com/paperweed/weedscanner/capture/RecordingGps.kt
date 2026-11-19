package com.paperweed.weedscanner.capture

sealed interface GpsRefreshResult {
    data object Ready : GpsRefreshResult
    data class Error(val message: String, val needsAppSettings: Boolean = false) : GpsRefreshResult
}

// Cached fixes from before the tap must not open the camera.
internal fun isRecordingGpsFixUsable(
    fixElapsedNanos: Long,
    requestElapsedNanos: Long,
    nowElapsedNanos: Long,
    accuracyMeters: Float?,
): Boolean = fixElapsedNanos >= requestElapsedNanos &&
    fixElapsedNanos <= nowElapsedNanos &&
    nowElapsedNanos - fixElapsedNanos <= 100_000_000_000L &&
    accuracyMeters != null && accuracyMeters.isFinite() && accuracyMeters in 0f..20f
