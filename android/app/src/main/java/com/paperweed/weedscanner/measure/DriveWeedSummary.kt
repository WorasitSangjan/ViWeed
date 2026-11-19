package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.*
import kotlin.math.ceil

/**
 * What one drive's per-weed records say beyond the totals (2026-11-14), used to narrow the herbicide references:
 *  - how the weed area splits between grass and broadleaf (only when every weed has an area), and
 *  - how much of the row had weeds, in [SegmentMeters] stretches. A weed's place along the row is its middle video
 *    time, assuming the ATV drove the recorded row length at a steady speed.
 */
internal data class DriveWeedSummary(
    val grassAreaM2: Double?,
    val broadleafAreaM2: Double?,
    val weedySegments: Int?,
    val totalSegments: Int?,
    val rowLengthM: Double?,
) {
    /** Share of the weed area that is grass (0..1); null when areas are incomplete or zero. */
    val grassAreaShare: Double?
        get() {
            val grass = grassAreaM2 ?: return null
            val broadleaf = broadleafAreaM2 ?: return null
            return (grass / (grass + broadleaf)).takeIf { grass + broadleaf > 0.0 && it.isFinite() }
        }

    /** Share of the row's stretches that had at least one weed (0..1). */
    val weedyShare: Double?
        get() = if (weedySegments != null && totalSegments != null && totalSegments > 0)
            weedySegments.toDouble() / totalSegments else null

    val weedyLengthM: Double?
        get() = weedyShare?.let { share -> rowLengthM?.let { it * share } }

    companion object {
        const val SegmentMeters = 1.0

        fun from(weeds: List<WeedRecord>, videoSeconds: Long, rowLengthMeters: Double?): DriveWeedSummary? {
            if (weeds.isEmpty()) return null
            val allAreas = weeds.all { it.areaM2 != null && it.areaM2.isFinite() && it.areaM2 >= 0.0 }
            val rowLength = rowLengthMeters?.takeIf { it.isFinite() && it > 0.0 }
            val times = weeds.mapNotNull { weed ->
                val first = weed.firstSeenSeconds ?: return@mapNotNull null
                (first + (weed.lastSeenSeconds ?: first)) / 2.0
            }
            val total = rowLength?.let { ceil(it / SegmentMeters).toInt().coerceAtLeast(1) }
            val weedy = if (total != null && videoSeconds > 0 && times.size == weeds.size) times.map { time ->
                ((time / videoSeconds).coerceIn(0.0, 1.0) * total).toInt().coerceAtMost(total - 1)
            }.toSet().size else null
            return DriveWeedSummary(
                grassAreaM2 = if (allAreas) weeds.filter { it.classIndex == 1 }.sumOf { it.areaM2!! } else null,
                broadleafAreaM2 = if (allAreas) weeds.filter { it.classIndex == 0 }.sumOf { it.areaM2!! } else null,
                weedySegments = weedy,
                totalSegments = total.takeIf { weedy != null },
                rowLengthM = rowLength,
            )
        }
    }
}
