package com.paperweed.weedscanner.guidance

import java.io.Reader
import java.util.Properties

internal enum class ResultText(val id: String, vararg variables: String) {
    ShareBelow("share.below", "limit"),
    ShareAbove("share.above", "limit"),
    WeedAreaLabel("label.weed_area"),
    GroundAreaLabel("label.ground_area"),
    GrassAreaLabel("label.grass_area"),
    BroadleafAreaLabel("label.broadleaf_area"),
    GrassVolumeLabel("label.grass_volume"),
    BroadleafVolumeLabel("label.broadleaf_volume"),
    VolumeLabel("label.volume"),
    GroundCoverLabel("label.ground_cover"),
    CompositionLabel("label.composition"),
    CompositionAreaBasis("composition.area_basis"),
    CompositionCountBasis("composition.count_basis"),
    CompositionAccessible("composition.accessible", "grass", "broadleaf", "basis"),
    MonocotLabel("label.monocot"),
    DicotLabel("label.dicot"),
    MonocotCountLabel("label.monocot_count"),
    DicotCountLabel("label.dicot_count"),
    TakeawayHeading("label.takeaway"),
    AreaSubsection("label.area_subsection"),
    VolumeSubsection("label.volume_subsection"),
    KeyFiguresHeading("label.key_figures"),
    CountedZone("label.counted_zone", "range"),
    CountedWholePicture("label.counted_whole"),
    CountedZoneFollowed("label.counted_zone_followed"),
    CountedZoneFixed("label.counted_zone_fixed"),
    WeedAreaShortLabel("label.weed_area_short"),
    WeedVolumeShortLabel("label.weed_volume_short"),
    WeedTypesSubsection("label.weed_types_subsection"),
    VolumeTileAssumed("volume.tile_assumed"),
    VolumeTileUnconfirmed("volume.tile_unconfirmed"),
    GroupAreaMissing("area.group_missing"),
    PersonalCoverTarget("target.label"),
    SetCoverTarget("target.set"),
    EditCoverTarget("target.edit"),
    CoverTargetUnset("target.unset"),
    CoverTargetLimitLabel("target.limit_label"),
    CoverTargetOverLabel("target.over_label"),
    CoverTargetUnderLabel("target.under_label"),
    CoverTargetScope("target.scope"),
    CoverTargetAbove("target.above"),
    CoverTargetBelow("target.below"),
    CoverTargetAt("target.at"),
    CoverTargetUnavailable("target.unavailable"),
    CoverTargetPercent("target.percent", "target"),
    CoverTargetAreaNote("target.area_note", "target", "area"),
    CoverTargetStatusRatio("target.status_ratio", "status", "ratio"),
    CoverTargetTimes("target.times", "times"),
    CoverTargetLower("target.lower", "relative"),
    WeedAreaLimitInputLabel("target.input_label"),
    WeedAreaLimitFieldLabel("target.field_label"),
    WeedAreaLimitRange("target.range"),
    SaveWeedAreaLimit("target.save"),
    RemoveWeedAreaLimit("target.remove"),
    WeedAreaLimitSaveFailed("target.save_failed"),
    AreaDisplayRounding("method.area_display_rounding"),
    EstimatesNote("method.estimates_note"),
    NoWeedsNote("method.no_weeds_note"),
    SprayChecksNote("guidance.spray_note"),
    CoverTargetNeedsMeasurements("target.needs_measurements"),
    TotalCountLabel("label.total_count"),
    CoverBasis("cover.basis"),
    AreaVariationNote("area.variation_note"),
    AreaHeightFromPaper("area.height_from_paper"),
    AreaHeightNotChecked("area.height_not_checked"),
    AreaAtLeast("area.at_least", "area"),
    AreaLowerBoundNote("area.lower_bound_note", "count"),
    AreaFilledNote("area.filled_note", "count", "total"),
    AreaEdgeUnknown("area.edge_unknown", "count"),
    TopicWeedCount("topic.weed_count"),
    GroupCount("group.count"),
    GroupArea("group.area"),
    GroupCover("group.cover"),
    GroupVolume("group.volume"),
    GroupGeneral("group.general"),
    TopicCameraHeight("topic.camera_height"),
    TopicEdgeWeeds("topic.edge_weeds"),
    TopicAreaAccuracy("topic.area_accuracy"),
    AreaError("area.error", "percent"),
    AreaErrorBasis("area.error_basis"),
    VolumeAtLeast("volume.at_least", "volume"),
    VolumeMotion("volume.motion"),
    VolumeMotionPartial("volume.motion_partial", "measured", "total"),
    VolumeMotionNone("volume.motion_none"),
    VolumeMotionFilled("volume.motion_filled", "measured", "estimated"),
    VolumeMotionFilledPartial("volume.motion_filled_partial", "measured", "estimated", "unmeasured"),
    EstimateVolumeMotionFilledMethod("method.volume_motion_filled"),
    EstimateVolumeMotionMethod("method.volume_motion"),
    UnavailableLabel("label.unavailable"),
    ShowUnavailableReason("action.show_unavailable_reason", "label"),
    HideUnavailableReason("action.hide_unavailable_reason", "label"),
    MeasurementsAndNotes("label.measurements_notes"),
    GetDetailedGuidance("action.detailed_guidance"),
    ViewDetailedGuidance("action.saved_guidance"),
    CountsAreaWarning("area.counts_disagree"),
    AreaWarningNoWeeds("area.no_weeds_positive_area"),
    AreaInconsistent("area.inconsistent"),
    AreaCalibration("area.calibration_failed"),
    AreaMissing("area.missing"),
    GroundMissing("area.ground_missing"),
    AreaVolumeLimits("area.volume_limits"),
    VolumeAreaMissing("volume.area_missing"),
    VolumeMissing("volume.missing"),
    VolumeAssumed("volume.assumed_height"),
    VolumeUnconfirmed("volume.height_unconfirmed"),
    CoverObservation("cover.observation", "percent"),
    GroupAreaObservation("area.group_observation", "grassArea", "broadleafArea", "comparison"),
    EqualAreas("comparison.equal"),
    GrassMoreDespiteCount("comparison.grass_fewer_counts"),
    BroadleafMoreDespiteCount("comparison.broadleaf_fewer_counts"),
    GrassMore("comparison.grass"),
    BroadleafMore("comparison.broadleaf"),
    CategoryMismatch("reference.category_mismatch"),
    EstimateAreaMethod("method.weed_area"),
    EstimateGroundMethod("method.ground_monitored"),
    EstimateCoverMethod("method.weed_cover"),
    EstimateVolumeAssumedMethod("method.volume_assumed"),
    EstimateVolumeUnknownMethod("method.volume_unknown"),
    ConfirmGrassSpecies("reference.confirm_grass"),
    ConfirmBroadleafSpecies("reference.confirm_broadleaf"),
    ConfirmMixedSpecies("reference.confirm_mixed"),
    NoWeedsReference("reference.no_weeds"),
    ReviewDetectedVideo("reference.review_video"),
    ReferenceUnverified("reference.unverified"),
    UnknownGroupReference("reference.unknown_group", "group"),
    HeadlineMostlyCover("headline.mostly_cover", "group", "cover"),
    HeadlineMostly("headline.mostly", "group"),
    HeadlineEvenCover("headline.even_cover", "cover"),
    HeadlineEven("headline.even"),
    HeadlineGroupMonocot("headline.group_monocot"),
    HeadlineGroupDicot("headline.group_dicot"),
    CountDensity("count.density", "density", "unit"),
    AreaNotCalculated("area.not_calculated");

    val variables: Set<String> = variables.toSet()
}

private val WordingVariable = Regex("\\{([a-zA-Z][a-zA-Z0-9]*)\\}")

internal fun readResultWording(reader: Reader): Map<ResultText, String> {
    val properties = object : Properties() {
        override fun put(key: Any, value: Any): Any? {
            require(!containsKey(key)) { "Duplicate wording key: $key" }
            return super.put(key, value)
        }
    }.apply { load(reader) }
    require(properties.getProperty("catalog.version") == "1") { "Unsupported wording catalog version" }
    val expectedKeys = ResultText.entries.map { it.id }.toSet() + "catalog.version"
    require(properties.stringPropertyNames() == expectedKeys) { "Missing or unknown wording keys" }
    return ResultText.entries.associateWith { key ->
        properties.getProperty(key.id).also { template ->
            require(template.isNotBlank()) { "Empty wording: ${key.id}" }
            require(WordingVariable.findAll(template).map { it.groupValues[1] }.toSet() == key.variables) {
                "Wrong variables: ${key.id}"
            }
            require(WordingVariable.replace(template, "").none { it == '{' || it == '}' }) {
                "Malformed variable: ${key.id}"
            }
        }
    }
}

internal fun renderResultWording(template: String, variables: Map<String, String>): String? {
    val expected = WordingVariable.findAll(template).map { it.groupValues[1] }.toSet()
    if (variables.keys != expected || variables.values.any(String::isBlank)) return null
    return WordingVariable.replace(template) { variables.getValue(it.groupValues[1]) }
}

// Java resources keep one offline catalog available to both the Android app and JVM tests.
internal object ResultWording {
    private val templates by lazy {
        runCatching {
            val stream = requireNotNull(ResultWording::class.java.getResourceAsStream("/wording/result_wording.properties"))
            stream.bufferedReader(Charsets.UTF_8).use(::readResultWording)
        }.onFailure { error ->
            System.err.println("ViWeed wording catalog could not load: $error")
        }.getOrDefault(emptyMap())
    }

    val isAvailable: Boolean get() = templates.size == ResultText.entries.size

    fun text(key: ResultText, vararg variables: Pair<String, String>): String {
        val template = templates[key] ?: return "Explanation unavailable."
        val values = variables.toMap()
        if (values.size != variables.size) return "Explanation unavailable."
        return renderResultWording(template, values) ?: "Explanation unavailable."
    }
}
