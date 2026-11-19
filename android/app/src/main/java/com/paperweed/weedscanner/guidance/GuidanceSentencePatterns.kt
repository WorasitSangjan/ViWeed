package com.paperweed.weedscanner.guidance

import com.paperweed.weedscanner.*
import com.paperweed.weedscanner.guidance.ResultWording.text
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.ml.volumeCm3ForArea
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

internal data class ResultMeasurement(val label: String, val value: String)

internal enum class CompositionBasis { WeedArea, Count }

internal data class WeedComposition(
    val basis: CompositionBasis,
    val grassFraction: Double,
    val grassPercent: String,
    val broadleafPercent: String,
)

internal fun AnalysisResult.weedComposition(): WeedComposition? {
    val evidence = detectionGuidanceEvidence()
    if (!evidence.countsConsistent || weedCount == 0) return null
    val area = evidence.estimatedWeedAreaM2?.takeIf { it > 0 && evidence.savedCategoryMatches }
    val grassArea = area?.let { total ->
        if (evidence.profile == DetectedWeedProfile.Mixed) checkedGroupAreas(total, MeasurementUnits.Metric)?.grassM2
        else if (treatment?.typeBreakdown.isNullOrEmpty()) {
            if (monocotCount > 0) total else 0.0
        } else null
    }
    val fraction = if (grassArea != null) grassArea / area!!
    else monocotCount.toDouble() / weedCount
    return WeedComposition(
        if (grassArea != null) CompositionBasis.WeedArea else CompositionBasis.Count,
        fraction, interpretationShare(fraction * 100), interpretationShare((1.0 - fraction) * 100),
    )
}

// One plain sentence for the first look. Group wording follows counts; cover is added only when validated.
// includeCover is false where weed cover is already shown as its own figure.
internal fun AnalysisResult.detectionHeadline(units: MeasurementUnits, includeCover: Boolean = true): String? {
    val evidence = detectionGuidanceEvidence()
    if (!evidence.countsConsistent || weedCount <= 0) return null
    val cover = if (!includeCover) null else
        measurementSentences(units).coverPercent?.let { if (it.startsWith("less")) it else "about $it" }
    if (monocotCount == dicotCount) return if (cover != null) text(ResultText.HeadlineEvenCover, "cover" to cover)
    else text(ResultText.HeadlineEven)
    val group = text(if (monocotCount > dicotCount) ResultText.HeadlineGroupMonocot else ResultText.HeadlineGroupDicot)
    return if (cover != null) text(ResultText.HeadlineMostlyCover, "group" to group, "cover" to cover)
    else text(ResultText.HeadlineMostly, "group" to group)
}

// Count per 100 units of monitored ground, so passes of different lengths can be compared. Not a cutoff.
internal fun AnalysisResult.weedsPer100Area(units: MeasurementUnits): String? {
    val evidence = detectionGuidanceEvidence()
    val ground = evidence.surveyedGroundAreaM2
    if (!evidence.countsConsistent || weedCount <= 0 || ground == null || areaUnavailableCauses.isNotEmpty()) return null
    val groundInUnits = if (units == MeasurementUnits.US) ground / (0.3048 * 0.3048) else ground
    val density = weedCount * 100.0 / groundInUnits
    if (!density.isFinite() || density <= 0) return null
    val shown = if (density >= 10) String.format(Locale.US, "%.0f", density) else String.format(Locale.US, "%.1f", density)
    return text(ResultText.CountDensity, "density" to shown, "unit" to if (units == MeasurementUnits.US) "ft²" else "m²")
}

internal data class MeasurementSentences(
    val measurements: List<String>,
    val areaWarning: String?,
    val volume: String?,
    val volumeExplanation: String,
    val observations: List<String> = emptyList(),
    val values: List<ResultMeasurement> = emptyList(),
    val volumeValue: String? = null,
    val coverPercent: String? = null,
    val groupValues: List<ResultMeasurement> = emptyList(),
    val groupComparison: String? = null,
    val groupVolumes: List<ResultMeasurement> = emptyList(),
) {
    val area: List<String> get() = measurements + observations
}

// Presentation only: use the selected result without changing measurements or treatment rules.
internal fun AnalysisResult.measurementSentences(units: MeasurementUnits): MeasurementSentences {
    val evidence = detectionGuidanceEvidence()
    if (!evidence.countsConsistent) return MeasurementSentences(emptyList(),
        text(ResultText.CountsAreaWarning), null, text(ResultText.AreaVolumeLimits))
    val area = evidence.estimatedWeedAreaM2
    val ground = evidence.surveyedGroundAreaM2
    if (weedCount == 0 && area != null && area > 0) return MeasurementSentences(emptyList(),
        text(ResultText.AreaWarningNoWeeds), null, text(ResultText.AreaVolumeLimits))
    val rawGroups = if (area != null && area > 0 && evidence.savedCategoryMatches)
        checkedGroupAreas(area, units) else null
    // Avoid displaying a rounded class subtotal as identical to the combined total.
    val areaPrecision = if (area != null && rawGroups != null) (2..6).firstOrNull { digits ->
        listOf(rawGroups.grassM2, rawGroups.broadleafM2).filter { it > 0 && it < area }
            .none { units.area(it, digits) == units.area(area, digits) }
    } ?: 6 else 2
    val groupAreas = rawGroups?.copy(values = listOf(
        ResultMeasurement(text(ResultText.GrassAreaLabel), units.area(rawGroups.grassM2, areaPrecision)),
        ResultMeasurement(text(ResultText.BroadleafAreaLabel), units.area(rawGroups.broadleafM2, areaPrecision))))
    val values = buildList {
        if (ground != null) add(ResultMeasurement(text(ResultText.GroundAreaLabel), units.area(ground)))
        if (area != null) add(ResultMeasurement(text(ResultText.WeedAreaLabel), units.area(area, areaPrecision)))
        else areaLowerBound()?.let { add(ResultMeasurement(text(ResultText.WeedAreaLabel),
            text(ResultText.AreaAtLeast, "area" to units.area(it)))) }
    }
    val measurements = values.map { "${it.label}: ${it.value}." }
    val coverPercent = if (area != null && ground != null) {
        val percent = area / ground * 100.0
        if (percent > 0 && percent < 0.1) text(ResultText.ShareBelow, "limit" to "0.1%")
        else String.format(Locale.US, "%.1f%%", percent)
    } else null
    val observations = buildList {
        if (coverPercent != null) {
            add(text(ResultText.CoverObservation, "percent" to coverPercent))
        }
        groupAreas?.let { add(text(ResultText.GroupAreaObservation, "grassArea" to it.values[0].value,
            "broadleafArea" to it.values[1].value, "comparison" to it.comparison)) }
    }
    val warning = when {
        evidence.measurementsInconsistent ->
            text(ResultText.AreaInconsistent)
        area == null && areaLowerBound() != null ->
            text(ResultText.AreaLowerBoundNote, "count" to unmeasuredWeedCount.toString())
        area == null && areaUnavailableCauses.isNotEmpty() ->
            text(ResultText.AreaCalibration)
        area == null -> text(ResultText.AreaMissing)
        ground == null -> text(ResultText.GroundMissing)
        else -> null
    }
    val motionVolume = volumeMethod.contains("ATV motion")
    val volume = volumeCm3?.takeIf { it >= 0 && area != null &&
        ((area == 0.0 && it == 0L) || (area > 0.0 && it > 0L)) }
    val volumeLowerBound = volumeLowerBoundCm3?.takeIf { motionVolume && volume == null && it > 0L && weedsWithVolume in 1 until weedCount }
    val volumeExplanation = when {
        motionVolume && volume != null && weedsWithEstimatedHeight > 0 -> text(ResultText.VolumeMotionFilled,
            "measured" to weedsWithVolume.toString(), "estimated" to weedsWithEstimatedHeight.toString())
        motionVolume && volumeLowerBound != null && weedsWithEstimatedHeight > 0 -> text(ResultText.VolumeMotionFilledPartial,
            "measured" to weedsWithVolume.toString(), "estimated" to weedsWithEstimatedHeight.toString(),
            "unmeasured" to unmeasuredWeedCount.toString())
        motionVolume && volume != null -> text(ResultText.VolumeMotion)
        motionVolume && volumeLowerBound != null -> text(ResultText.VolumeMotionPartial,
            "measured" to weedsWithVolume.toString(), "total" to weedCount.toString())
        motionVolume && weedCount > 0 && (area != null || areaLowerBound() != null) -> text(ResultText.VolumeMotionNone)
        volume == null && area == null -> text(ResultText.VolumeAreaMissing)
        volume == null -> text(ResultText.VolumeMissing)
        volumeMethod.contains("assumed", ignoreCase = true) ->
            text(ResultText.VolumeAssumed)
        else -> text(ResultText.VolumeUnconfirmed)
    }
    val volumeValue = volume?.let(units::volume)
        ?: volumeLowerBound?.let { text(ResultText.VolumeAtLeast, "volume" to units.volume(it)) }
    val groupValues = groupAreas?.values ?: if (area != null && evidence.savedCategoryMatches &&
        treatment?.typeBreakdown.isNullOrEmpty() && (evidence.profile == DetectedWeedProfile.Grass ||
            evidence.profile == DetectedWeedProfile.Broadleaf || (weedCount == 0 && area == 0.0))) {
        listOf(ResultMeasurement(text(ResultText.GrassAreaLabel), units.area(if (monocotCount > 0) area else 0.0)),
            ResultMeasurement(text(ResultText.BroadleafAreaLabel), units.area(if (dicotCount > 0) area else 0.0)))
    } else emptyList()
    // Per-type volume splits the saved total by each type's area times its height, so the two always add up to
    // the total. Today the heights are the assumed class heights; a measured per-type volume can replace this.
    // Per-type split only for the old assumed-height volume; measured volume is shown as one total.
    val groupVolumes = if (motionVolume || volume == null || area == null) emptyList() else {
        val grassArea = rawGroups?.grassM2 ?: if (groupValues.isNotEmpty() && monocotCount > 0) area else 0.0
        val broadleafArea = rawGroups?.broadleafM2 ?: if (groupValues.isNotEmpty() && dicotCount > 0) area else 0.0
        val grassWeight = volumeCm3ForArea(grassArea, 1).toDouble() // class 1 = grass (monocot), 0 = broadleaf
        val weightSum = grassWeight + volumeCm3ForArea(broadleafArea, 0)
        if (groupValues.isEmpty() || weightSum <= 0.0) emptyList() else {
            val grassVolume = (volume * grassWeight / weightSum).roundToLong()
            listOf(ResultMeasurement(text(ResultText.GrassVolumeLabel), units.volume(grassVolume)),
                ResultMeasurement(text(ResultText.BroadleafVolumeLabel), units.volume(volume - grassVolume)))
        }
    }
    return MeasurementSentences(measurements, warning, volumeValue?.let { "${text(ResultText.VolumeLabel)}: $it." },
        volumeExplanation, observations, values, volumeValue, coverPercent, groupValues, groupAreas?.comparison, groupVolumes)
}

private fun interpretationShare(percent: Double): String = when {
    percent > 0 && percent < 0.1 -> text(ResultText.ShareBelow, "limit" to "0.1%")
    percent > 99.9 && percent < 100 -> text(ResultText.ShareAbove, "limit" to "99.9%")
    else -> String.format(Locale.US, "%.1f%%", percent)
}

private data class GroupAreas(val values: List<ResultMeasurement>, val comparison: String,
    val grassM2: Double, val broadleafM2: Double)

private fun AnalysisResult.checkedGroupAreas(totalArea: Double, units: MeasurementUnits): GroupAreas? {
    val groups = treatment?.typeBreakdown ?: return null
    val grass = groups.singleOrNull { it.typeLabel == "Monocot (grass) weeds" }?.weedCanopyAreaM2 ?: return null
    val broadleaf = groups.singleOrNull { it.typeLabel == "Dicot (broadleaf) weeds" }?.weedCanopyAreaM2 ?: return null
    if (monocotCount <= 0 || dicotCount <= 0 || !grass.isFinite() || !broadleaf.isFinite() ||
        grass < 0 || broadleaf < 0 || grass > totalArea || broadleaf > totalArea ||
        !sameArea(grass + broadleaf, totalArea)) return null
    val comparison = when {
        sameArea(grass, broadleaf) -> text(ResultText.EqualAreas)
        grass > broadleaf && monocotCount < dicotCount ->
            text(ResultText.GrassMoreDespiteCount)
        broadleaf > grass && dicotCount < monocotCount ->
            text(ResultText.BroadleafMoreDespiteCount)
        grass > broadleaf -> text(ResultText.GrassMore)
        else -> text(ResultText.BroadleafMore)
    }
    return GroupAreas(listOf(ResultMeasurement(text(ResultText.GrassAreaLabel), units.area(grass)),
        ResultMeasurement(text(ResultText.BroadleafAreaLabel), units.area(broadleaf))), comparison, grass, broadleaf)
}

private fun sameArea(first: Double, second: Double): Boolean =
    first.isFinite() && second.isFinite() &&
        abs(first - second) <= maxOf(0.000001, maxOf(abs(first), abs(second)) * 0.000001)

/** The measured weeds' total when only edge-only/unmeasured weeds are missing; null otherwise. */
internal fun AnalysisResult.areaLowerBound(): Double? =
    areaLowerBoundM2?.takeIf { areaM2 == null && it.isFinite() && it >= 0.0 && unmeasuredWeedCount in 1 until weedCount }
