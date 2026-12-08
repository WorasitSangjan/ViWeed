package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.WeedRecord
import java.util.Locale
import kotlin.math.roundToInt

/**
 * One counted weed placed along a scanned row by its middle video time.
 * Distance is estimated from row length assuming steady ATV speed.
 */
internal data class RowWeedDot(
    val trackId: Int,
    /** 0 = broadleaf (dicot), 1 = grass (monocot), null = unknown. */
    val classIndex: Int?,
    /** Position along the row from 0.0 (start) to 1.0 (end). */
    val fraction: Float,
    val timeSeconds: Double,
    val estimatedDistanceMeters: Double?,
    val areaM2: Double?,
)

/** One stretch along the row with grass/broadleaf counts for quick inspection. */
internal data class RowWeedSection(
    val index: Int,
    val totalSections: Int,
    val startFraction: Float,
    val endFraction: Float,
    val startSeconds: Double,
    val endSeconds: Double,
    val startMeters: Double?,
    val endMeters: Double?,
    val monocotCount: Int,
    val dicotCount: Int,
    val unknownCount: Int,
) {
    val totalCount: Int
        get() = monocotCount + dicotCount + unknownCount
}

/**
 * Per-video top-down row strip derived from saved [WeedRecord] timestamps.
 * Null when no counted weeds have saved timestamps.
 */
internal data class RowWeedMap(
    val dots: List<RowWeedDot>,
    val sections: List<RowWeedSection>,
    val durationSeconds: Double,
    val rowLengthMeters: Double?,
) {
    /** Section with the most weeds, or the first section when counts tie at zero. */
    val busiestSection: RowWeedSection
        get() = sections.maxByOrNull { it.totalCount } ?: sections.first()

    companion object {
        const val DefaultSectionCount = 5

        fun from(
            weeds: List<WeedRecord>,
            videoSeconds: Long,
            rowLengthMeters: Double?,
            sectionCount: Int = DefaultSectionCount,
        ): RowWeedMap? {
            if (weeds.isEmpty() || sectionCount <= 0) return null
            val timed = weeds.mapNotNull { weed ->
                val first = weed.firstSeenSeconds?.takeIf { it.isFinite() && it >= 0.0 } ?: return@mapNotNull null
                val last = weed.lastSeenSeconds?.takeIf { it.isFinite() && it >= first } ?: first
                weed to ((first + last) / 2.0)
            }
            if (timed.isEmpty()) return null

            val maxSeen = timed.maxOf { it.second }
            val duration = when {
                videoSeconds > 0L -> maxOf(videoSeconds.toDouble(), maxSeen)
                maxSeen > 0.0 -> maxSeen
                else -> 1.0
            }
            val validRowLength = rowLengthMeters?.takeIf { it.isFinite() && it > 0.0 }

            val dots = timed
                .map { (weed, midTime) ->
                    val fraction = (midTime / duration).coerceIn(0.0, 1.0).toFloat()
                    RowWeedDot(
                        trackId = weed.trackId,
                        classIndex = weed.classIndex,
                        fraction = fraction,
                        timeSeconds = midTime,
                        estimatedDistanceMeters = validRowLength?.let { it * fraction },
                        areaM2 = weed.areaM2,
                    )
                }
                .sortedBy { it.fraction }

            val monocots = IntArray(sectionCount)
            val dicots = IntArray(sectionCount)
            val unknowns = IntArray(sectionCount)
            for (dot in dots) {
                val bucket = (dot.fraction * sectionCount).toInt().coerceIn(0, sectionCount - 1)
                when (dot.classIndex) {
                    1 -> monocots[bucket]++
                    0 -> dicots[bucket]++
                    else -> unknowns[bucket]++
                }
            }

            val sections = (0 until sectionCount).map { idx ->
                val startFrac = idx.toFloat() / sectionCount
                val endFrac = (idx + 1).toFloat() / sectionCount
                RowWeedSection(
                    index = idx,
                    totalSections = sectionCount,
                    startFraction = startFrac,
                    endFraction = endFrac,
                    startSeconds = duration * startFrac,
                    endSeconds = duration * endFrac,
                    startMeters = validRowLength?.let { it * startFrac },
                    endMeters = validRowLength?.let { it * endFrac },
                    monocotCount = monocots[idx],
                    dicotCount = dicots[idx],
                    unknownCount = unknowns[idx],
                )
            }

            return RowWeedMap(
                dots = dots,
                sections = sections,
                durationSeconds = duration,
                rowLengthMeters = validRowLength,
            )
        }

        fun formatTime(seconds: Double): String {
            val total = seconds.roundToInt().coerceAtLeast(0)
            val mins = total / 60
            val secs = total % 60
            return String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }
}
