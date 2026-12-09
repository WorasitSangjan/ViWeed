package com.paperweed.weedscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.WeedRecord
import com.paperweed.weedscanner.data.ViWeedStorage
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.GrowerContext
import com.paperweed.weedscanner.guidance.VineyardScenarioCatalog
import com.paperweed.weedscanner.guidance.VineyardScenarioReport
import com.paperweed.weedscanner.guidance.assess
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.reference.IngredientAmount
import com.paperweed.weedscanner.reference.LabelRates
import com.paperweed.weedscanner.reference.MeasuredWeedHeights
import com.paperweed.weedscanner.reference.OlderLabelYears
import com.paperweed.weedscanner.reference.ProductCheckStatus
import com.paperweed.weedscanner.reference.ProductReference
import com.paperweed.weedscanner.reference.ProductReferenceCatalog
import com.paperweed.weedscanner.reference.ProductReferenceSection
import com.paperweed.weedscanner.reference.ProductUseAssessment
import com.paperweed.weedscanner.reference.ReferenceData
import com.paperweed.weedscanner.reference.ReferenceFit
import com.paperweed.weedscanner.reference.ReferencePurpose
import com.paperweed.weedscanner.reference.ReferenceWeedGroup
import com.paperweed.weedscanner.reference.TreatedArea
import com.paperweed.weedscanner.reference.coveredCount
import com.paperweed.weedscanner.reference.coveredWeight
import com.paperweed.weedscanner.reference.explanation
import com.paperweed.weedscanner.reference.fit
import com.paperweed.weedscanner.reference.format
import com.paperweed.weedscanner.reference.ingredientAmount
import com.paperweed.weedscanner.reference.ingredientName
import com.paperweed.weedscanner.reference.isOlderLabel
import com.paperweed.weedscanner.reference.presentationSection
import com.paperweed.weedscanner.reference.prominentReasonCount
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import java.time.LocalDate

@Composable
internal fun ProductReferencesSection(answers: GrowerContext, monocots: Int, dicots: Int,
    groundAreaM2: Double? = null, weedAreaM2: Double? = null, vineyardChecks: List<Pair<String, String>> = emptyList(),
    vineyardChecksError: String? = null, scenarioCatalog: VineyardScenarioCatalog? = null,
    scenarioReport: VineyardScenarioReport? = null, driveId: Long? = null, videoSeconds: Long = 0L,
    rowLengthMeters: Double? = null) {
    val context = LocalContext.current.applicationContext
    val catalog = remember(context) { ReferenceData.productCatalog(context) }
    // Plant heights measured in this drive (saved per weed since 2026-11-13); older drives have none.
    val weeds by produceState(emptyList<WeedRecord>(), context, driveId) {
        value = driveId?.let { id -> runCatching { ViWeedStorage.get(context).loadWeeds(id) }.getOrNull() }.orEmpty()
    }
    val measuredHeights = remember(weeds) { MeasuredWeedHeights.from(weeds) }
    val heightsByType = remember(weeds) { MeasuredWeedHeights.from(weeds, 1) to MeasuredWeedHeights.from(weeds, 0) }
    val weedSummary = remember(weeds, videoSeconds, rowLengthMeters) {
        com.paperweed.weedscanner.measure.DriveWeedSummary.from(weeds, videoSeconds, rowLengthMeters)
    }
    ProductReferenceContent(catalog, answers, monocots, dicots, LocalDate.now(), groundAreaM2, weedAreaM2,
        vineyardChecks, vineyardChecksError, scenarioCatalog, scenarioReport, measuredHeights, weedSummary,
        heightsByType.first, heightsByType.second)
}

// Same order as Detection results: numbered white cards for what to review, then one fold for sources and notes.
@Composable
internal fun ProductReferenceContent(
    catalog: ProductReferenceCatalog?,
    answers: GrowerContext,
    monocots: Int,
    dicots: Int,
    today: LocalDate,
    groundAreaM2: Double? = null,
    weedAreaM2: Double? = null,
    vineyardChecks: List<Pair<String, String>> = emptyList(),
    vineyardChecksError: String? = null,
    scenarioCatalog: VineyardScenarioCatalog? = null,
    scenarioReport: VineyardScenarioReport? = null,
    measuredHeights: MeasuredWeedHeights? = null,
    weedSummary: com.paperweed.weedscanner.measure.DriveWeedSummary? = null,
    grassHeights: MeasuredWeedHeights? = null,
    broadleafHeights: MeasuredWeedHeights? = null,
) {
    var treatedArea by rememberSaveable { mutableStateOf(TreatedArea.WholeStrip) }
    Column(Modifier.fillMaxWidth().testTag("product-references"), verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
        var number = 0
        if (catalog == null) {
            GuidanceCard(++number, stringResource(R.string.product_references_herbicide_options)) {
                Text(stringResource(R.string.product_references_product_references_could_not_be),
                    color = WeedError, style = AppText.body)
            }
            GuidanceSourcesAndNotes(null, false, vineyardChecks, vineyardChecksError, scenarioCatalog, scenarioReport)
            return@Column
        }
        val report = remember(catalog, answers, monocots, dicots, today, measuredHeights, grassHeights, broadleafHeights) {
            catalog.assess(answers, monocots, dicots, today, measuredHeights, grassHeights, broadleafHeights)
        }
        val sections = report.assessments.groupBy { it.presentationSection() }
        val existing = sections[ProductReferenceSection.ExistingWeeds].orEmpty()
        val prevention = sections[ProductReferenceSection.Prevention].orEmpty()
        val conflicts = sections[ProductReferenceSection.Conflicts].orEmpty()

        GuidanceCard(++number, stringResource(R.string.product_references_herbicide_options_for_these_weeds), Modifier.testTag("existing-weed-options")) {
            when {
                report.assessments.isEmpty() -> Text(report.message, color = WeedError, style = AppText.body)
                existing.isEmpty() -> ExplainerText(stringResource(R.string.product_references_no_option_for_weeds_already))
                else -> {
                    if (existing.any { it.use.labelRates != null }) TreatedAreaSwitch(treatedArea, weedSummary) { treatedArea = it }
                    // Only the closest fit shows; equally good fits all show, since picking one would be a recommendation.
                    // Fit is by weed area per type when every weed has an area, otherwise by count.
                    val grassShare = weedSummary?.grassAreaShare
                    val weight: (ProductReference) -> Double = { product ->
                        if (grassShare != null) product.coveredWeight(grassShare, 1.0 - grassShare)
                        else product.coveredCount(monocots, dicots).toDouble()
                    }
                    val bestCover = existing.maxOf { weight(it.product) }
                    val (best, others) = existing.partition { weight(it.product) >= bestCover - 1e-9 }
                    val bestCount = best.map { it.product }.distinct().size
                    // Second group, same heading style as "Area to treat": what the list is, then the list.
                    // One row per ingredient; tapping a row opens its full card (2026-11-14).
                    Column(Modifier.padding(top = AppSpace.S).testTag("fit-list-heading"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                        Text(if (bestCount > 1) "$bestCount potential options" else stringResource(R.string.product_references_potential_option),
                            Modifier.semantics { heading() }, color = WeedText, style = AppText.subheading)
                        ExplainerText(if (bestCount > 1) stringResource(R.string.product_references_listed_in_catalog_order_not)
                        else stringResource(R.string.product_references_tap_it_for_its_warnings))
                    }
                    ReferenceAssessmentList(best, monocots, dicots, catalog.version, treatedArea, groundAreaM2, weedAreaM2,
                        today, rankByFit = true, weight = weight, weedyShare = weedSummary?.weedyShare)
                    if (others.isNotEmpty()) {
                        var showOthers by rememberSaveable(catalog.version) { mutableStateOf(false) }
                        HorizontalDivider(color = WeedOutlineVariant)
                        val count = others.map { it.product }.distinct().size
                        AppToggleLink(if (showOthers) stringResource(R.string.product_references_hide_other_options) else "Other options ($count)",
                            { showOthers = !showOthers }, Modifier.testTag("other-options"))
                        if (showOthers) ReferenceAssessmentList(others, monocots, dicots, catalog.version, treatedArea,
                            groundAreaM2, weedAreaM2, today, rankByFit = true, weight = weight,
                            weedyShare = weedSummary?.weedyShare)
                    }
                }
            }
        }
        if (prevention.isNotEmpty()) GuidanceCard(++number, stringResource(R.string.product_references_to_prevent_new_weeds), Modifier.testTag("prevention-options")) {
            ExplainerText(stringResource(R.string.product_references_not_for_the_weeds_detected),
                Modifier.testTag("prevention-whole-strip-note"))
            ReferenceAssessmentList(prevention, monocots, dicots, catalog.version, TreatedArea.WholeStrip, groundAreaM2, weedAreaM2,
                today)
        }
        if (conflicts.isNotEmpty()) GuidanceCard(++number, stringResource(R.string.product_references_not_shown_for_your_vineyard), Modifier.testTag("conflicting-uses")) {
            var open by rememberSaveable(catalog.version) { mutableStateOf(false) }
            ExplainerText("${conflicts.map { it.product }.distinct().size} ingredients do not fit your answers, so they are not options.")
            AppToggleLink(if (open) stringResource(R.string.product_references_hide_reasons) else stringResource(R.string.product_references_show_reasons), { open = !open }, Modifier.testTag("show-conflicts"))
            if (open) ConflictList(conflicts)
        }
        GuidanceSourcesAndNotes(catalog, report.assessments.isNotEmpty(), vineyardChecks, vineyardChecksError,
            scenarioCatalog, scenarioReport)
    }
}

@Composable
internal fun GuidanceCard(number: Int, title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    NumberedResultCard(number, title, modifier, accent = WeedInfoText, badge = WeedControlGuidanceContainer,
        gap = 8.dp, content = content)

@Composable
private fun ConflictList(rows: List<ProductUseAssessment>) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        rows.groupBy { it.product }.forEach { (product, uses) ->
            HorizontalDivider(color = WeedOutlineVariant)
            Column(Modifier.testTag("conflict-${product.id}"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                Text(product.ingredientHeading, color = WeedText, style = AppText.value)
                uses.flatMap { it.reasons.take(it.warningCount) }.distinct().forEach {
                    Text(ingredientReferenceText(it), color = WeedText, style = AppText.body)
                }
            }
        }
    }
}

// Everything general lives here once: what to do before spraying, what the app cannot check, the sources and the
// review dates. Product-specific labels stay in each ingredient's own Details and sources.
@Composable
internal fun GuidanceSourcesAndNotes(productCatalog: ProductReferenceCatalog?, hasOptions: Boolean,
    vineyardChecks: List<Pair<String, String>>, vineyardChecksError: String?, scenarioCatalog: VineyardScenarioCatalog?,
    scenarioReport: VineyardScenarioReport?) {
    Column(Modifier.fillMaxWidth().testTag("guidance-sources-and-notes")) {
        GuidanceDisclosure(stringResource(R.string.product_references_sources_and_notes), headingColor = WeedInfoText) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                // Reminders from your vineyard answers. Anything that rules a use out already hides it under Not shown.
                if (vineyardChecks.isNotEmpty() || vineyardChecksError != null) {
                    NotesHeading(stringResource(R.string.product_references_checks_for_your_vineyard))
                    if (vineyardChecksError != null) Text(vineyardChecksError, color = WeedError, style = AppText.label)
                    vineyardChecks.forEach { (topic, text) ->
                        Column(Modifier.testTag("vineyard-check-$topic").padding(top = AppSpace.Xxs)) {
                            Text(topic, color = WeedText, style = AppText.sectionLabel)
                            GuidanceBullets(guidanceBullets(text), color = AppMuted, style = explainerStyle())
                        }
                    }
                }
                if (hasOptions) {
                    NotesHeading(stringResource(R.string.product_references_before_you_spray))
                    GuidanceBullets(listOf(
                        stringResource(R.string.product_references_these_are_options_to_review),
                        stringResource(R.string.product_references_amounts_are_active_ingredient_only),
                        stringResource(R.string.product_references_each_card_s_conditions_come),
                    ), color = AppMuted, style = explainerStyle())
                }
                if (scenarioCatalog != null) {
                    NotesHeading(stringResource(R.string.product_references_not_checked_by_this_app))
                    // A harvest check already says the harvest date is unconfirmed, and each card says not stated is not zero.
                    val hasHarvestCheck = vineyardChecks.any { it.first == "Harvest" }
                    GuidanceBullets(scenarioCatalog.unresolvedFacts.filterNot { hasHarvestCheck && it.id == "harvest-dates" }
                        .map { it.text }, color = AppMuted, style = explainerStyle())
                }
                NotesHeading(stringResource(R.string.product_references_sources))
                if (hasOptions) {
                    ExplainerText(stringResource(R.string.product_references_herbicide_figures_are_from_the))
                    AppSourceLink(stringResource(R.string.product_references_oregon_state_university_wine_grape), OsuGuideUrl)
                    AppSourceLink(stringResource(R.string.product_references_pnw_weed_management_handbook_orchard), PnwUrl)
                    AppSourceLink(stringResource(R.string.product_references_uc_ipm_grape_herbicide_table), UcIpmUrl)
                }
                if (scenarioCatalog != null) {
                    ExplainerText(stringResource(R.string.product_references_vineyard_checks))
                    val sourceIds = (scenarioReport?.rules.orEmpty().flatMap { it.sourceIds } +
                        scenarioCatalog.unresolvedFacts.flatMap { it.sourceIds }).toSet()
                    scenarioCatalog.sources.filter { it.id in sourceIds }.forEach { AppSourceLink(it.title, it.url) }
                } else Text(stringResource(R.string.product_references_vineyard_check_sources_are_unavailable),
                    color = WeedError, style = AppText.label)
                NotesHeading(stringResource(R.string.product_references_review_dates))
                ExplainerText(listOfNotNull(
                    productCatalog?.let { "Herbicide catalog ${it.version}: reviewed ${it.reviewedOn}, recheck by ${it.reviewAfter}. " +
                        "${it.products.size} products; an omitted product is not ruled out." },
                    scenarioCatalog?.let { "Vineyard checks: reviewed ${it.reviewedOn}, recheck by ${it.reviewAfter}." },
                    stringResource(R.string.product_references_these_are_maintenance_dates_not),
                ).joinToString(" "))
            }
        }
    }
}

@Composable
internal fun NotesHeading(text: String) {
    Text(text, Modifier.padding(top = AppSpace.S).semantics { heading() }, color = WeedText, style = AppText.subheading)
}

// Visible: what a grower needs to compare options, each fact once. The fold keeps the full label wording,
// including what repeats the figures above, so nothing from the review is dropped.
@Composable
private fun ReferenceAssessmentList(rows: List<ProductUseAssessment>, monocots: Int, dicots: Int, catalogVersion: String,
    treatedArea: TreatedArea, groundAreaM2: Double?, weedAreaM2: Double?, today: LocalDate, rankByFit: Boolean = false,
    showRates: Boolean = true,
    weight: (ProductReference) -> Double = { it.coveredCount(monocots, dicots).toDouble() }, weedyShare: Double? = null) {
    // One closed row per ingredient, read as one tight list of names; tapping a row opens its card.
    Column {
        // sortedByDescending is stable, so equal fits keep catalog order.
        val products = rows.groupBy { it.product }.entries.let { entries ->
            if (rankByFit) entries.sortedByDescending { weight(it.key) } else entries.toList()
        }
        products.forEach { (product, assessments) ->
            HorizontalDivider(color = WeedOutlineVariant)
            var open by rememberSaveable(product.id, catalogVersion) { mutableStateOf(false) }
            Column(Modifier.padding(bottom = if (open) AppSpace.M else 0.dp),
                verticalArrangement = Arrangement.spacedBy(if (open) AppSpace.S else 0.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = AppSpace.MinTouch)
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .clickable(role = Role.Button, onClickLabel = if (open) stringResource(R.string.product_references_collapse) else stringResource(R.string.product_references_expand)) { open = !open }
                    .testTag("reference-row-${product.id}"),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
                    Text(product.ingredientHeading, Modifier.weight(1f), color = WeedText, style = AppText.value)
                    if (rankByFit) FitChip(product.fit(monocots, dicots), Modifier.testTag("reference-fit-${product.id}"))
                    Text(if (open) stringResource(R.string.analysis_hide) else stringResource(R.string.analysis_show), color = AppLink, style = AppText.button)
                }
                if (open) {
                    if (rankByFit) product.missedGroups(monocots, dicots)?.let { ExplainerText(it) }
                    assessments.forEach { assessment ->
                        Column(Modifier.testTag("product-use-${product.id}-${assessment.use.type}"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
                            if (assessments.size > 1) Text(assessment.use.title, color = WeedText,
                                style = AppText.bodyStrong)
                            // Every option is unverified; the label is shown only when it says something more.
                            if (assessment.status != ProductCheckStatus.NeedsChecks) Text(assessment.status.label,
                                style = AppText.bodyStrong,
                                color = if (assessment.status == ProductCheckStatus.ConflictsWithAnswers) WeedError else WeedWarning)
                            val warnings = assessment.prominentReasonCount()
                            if (warnings > 0) {
                                GuidanceBullets(assessment.reasons.take(warnings).map(::ingredientReferenceText),
                                    color = if (product.activeIngredientKey == "paraquat") WeedError else WeedText,
                                    style = AppText.body)
                            }
                            // Weed-size checks (measured height against the label's size range) stay visible on the card.
                            if (assessment.sizeWarnings.isNotEmpty()) Column(Modifier.testTag("size-warning-${product.id}")) {
                                Text(stringResource(R.string.product_references_weed_size), color = WeedWarning, style = AppText.bodyStrong)
                                GuidanceBullets(assessment.sizeWarnings.map(::ingredientReferenceText), color = WeedText,
                                    style = AppText.body)
                            }
                            // A use that conflicts with the answers shows no amount, so it never reads as permission.
                            val rates = assessment.use.labelRates
                            if (showRates) {
                                if (rates != null) LabelRatesBlock(product, rates, treatedArea, groundAreaM2, weedAreaM2, today, weedyShare)
                                else ExplainerText(stringResource(R.string.product_references_label_rates_for_this_ingredient),
                                    Modifier.testTag("no-label-rates-${product.id}"))
                            }
                        }
                    }
                    var expanded by rememberSaveable(product.id, catalogVersion) { mutableStateOf(false) }
                    AppToggleLink(if (expanded) stringResource(R.string.product_references_hide_details_and_sources) else stringResource(R.string.product_references_details_and_sources), { expanded = !expanded },
                        Modifier.testTag("reference-sources-${product.id}"))
                    if (expanded) ReferenceDetails(product, assessments, monocots, dicots)
                }
            }
        }
    }
}

@Composable
private fun ReferenceDetails(product: ProductReference, assessments: List<ProductUseAssessment>, monocots: Int, dicots: Int) {
    Column(Modifier.testTag("reference-details-${product.id}"), verticalArrangement = Arrangement.spacedBy(AppSpace.Xs)) {
        assessments.forEach { assessment ->
            val use = assessment.use
            NotesHeading(use.title)
            // The card heading already says control or prevention; only the dual-purpose case adds something.
            if (use.purpose == ReferencePurpose.BeforeAndAfterEmergence) Text("Purpose: ${use.purpose.plainDescription()}.",
                color = WeedText, style = AppText.body)
            use.labelRates?.let { rates ->
                NotesHeading(stringResource(R.string.product_references_rate_and_limits))
                GuidanceBullets(listOfNotNull(rates.rateNote, rates.ingredientBasis.explanation(), rates.limitsText),
                    color = WeedText, style = AppText.body)
            }
            // The harvest-interval check repeats the Days before harvest row whenever label figures are shown.
            val checks = assessment.reasons.drop(assessment.prominentReasonCount())
                .filterNot { use.labelRates != null && use.preharvestDays != null && it.isHarvestIntervalCheck(use.preharvestDays) }
                .filterNot { it in assessment.sizeWarnings } // already shown on the card
            if (checks.isNotEmpty()) {
                NotesHeading(stringResource(R.string.product_references_conditions_to_check))
                GuidanceBullets(checks.map(::ingredientReferenceText), color = WeedText, style = AppText.body)
            }
            NotesHeading(stringResource(R.string.product_references_precautions_label_summary))
            GuidanceBullets(use.applicationNotes.map { ingredientReferenceText(it.text) },
                color = WeedText, style = AppText.body)
            if (use.labelRates == null) use.restrictedEntryHours?.let { hours ->
                Text("Restricted-entry interval (REI): $hours hours. Check worker-protection requirements and any exceptions on the label.",
                    color = WeedText, style = AppText.body)
            }
        }
        NotesHeading(stringResource(R.string.product_references_reviewed_label))
        ExplainerText("${product.ingredient}. EPA Reg. No. ${product.epaRegistration}, ${ingredientReferenceText(product.formulation)}, accepted ${product.labelAcceptedOn}.")
        assessments.forEach { assessment ->
            val sections = (listOf(assessment.use.labelSection) + assessment.use.applicationNotes.map { it.sourceSection }).distinct()
            val rates = assessment.use.labelRates
            ExplainerText(buildString {
                if (assessments.size > 1) append("${assessment.use.title}: ")
                append(sections.joinToString("; "))
                if (rates != null) {
                    append(". Label rates: ${rates.source}. ")
                    append(if (rates.crossChecks.isEmpty()) stringResource(R.string.product_references_only_the_epa_label_was)
                    else "Also checked against: ${rates.crossChecks.joinToString("; ")}.")
                }
            }, Modifier.testTag("cross-checks-${product.id}"))
        }
        AppSourceLink(stringResource(R.string.product_references_open_the_reviewed_epa_label), product.labelUrl)
    }
}

@Composable
private fun FitChip(fit: ReferenceFit, modifier: Modifier = Modifier) {
    val best = fit == ReferenceFit.Best
    Text(fit.label, modifier.background(if (best) WeedControlGuidanceContainer else WeedSurface, RoundedCornerShape(50))
        .border(1.dp, if (best) WeedInfoText else WeedOutlineVariant, RoundedCornerShape(50))
        .padding(horizontal = AppSpace.S, vertical = AppSpace.Xxs),
        color = if (best) WeedInfoText else AppMuted, style = AppText.sectionLabel)
}

private fun String.isHarvestIntervalCheck(days: Int): Boolean =
    startsWith("At least $days days before harvest") || startsWith("The $days-day harvest interval") ||
        startsWith("Harvest plans are unknown; the $days-day")

// Only a partial fit needs a line: which detected weeds it leaves uncovered.
private fun ProductReference.missedGroups(monocots: Int, dicots: Int): String? = when {
    fit(monocots, dicots) == ReferenceFit.Best -> null
    weedGroup == ReferenceWeedGroup.Grass -> "Grass (monocot) only. Does not cover the $dicots broadleaf (dicot) weeds."
    weedGroup == ReferenceWeedGroup.Broadleaf -> "Broadleaf (dicot) only. Does not cover the $monocots grass (monocot) weeds."
    else -> null
}

private const val OsuGuideUrl = "https://extension.oregonstate.edu/sites/extd8/files/documents/donnelja/pest-management-guide-for-wine-grapes-in-oregon-2026.pdf"
private const val PnwUrl = "https://pnwhandbooks.org/sites/pnwhandbooks/files/weed/chapterpdf/orchards-vineyards.pdf"
private const val UcIpmUrl = "https://ipm.ucanr.edu/agriculture/grape/herbicide-treatment-table/"

@Composable
private fun TreatedAreaSwitch(selected: TreatedArea, summary: com.paperweed.weedscanner.measure.DriveWeedSummary?,
    onSelect: (TreatedArea) -> Unit) {
    val units = LocalMeasurementUnits.current
    Column(Modifier.fillMaxWidth().testTag("treated-area-switch"), verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        Text(stringResource(R.string.product_references_area_to_treat), Modifier.semantics { heading() }, color = WeedText, style = AppText.subheading)
        AppSegmentedChoice(TreatedArea.entries, selected, { option ->
            when (option) {
                TreatedArea.WholeStrip -> "Whole strip"
                TreatedArea.WeedyStretches -> "Weedy parts"
                TreatedArea.WeedPatches -> "Weeds only"
            }
        }, onSelect, Modifier.fillMaxWidth(), tag = { "treated-area-${it.name}" })
        ExplainerText(when (selected) {
            TreatedArea.WholeStrip -> stringResource(R.string.product_references_amounts_are_for_all_the)
            TreatedArea.WeedyStretches -> {
                val weedy = summary?.weedyLengthM
                val row = summary?.rowLengthM
                if (weedy != null && row != null) stringResource(R.string.product_references_amounts_are_for_the_parts) +
                    "${units.length(kotlin.math.round(weedy))} of ${units.length(row)}, assuming a steady driving speed."
                else stringResource(R.string.product_references_amounts_are_for_the_parts_2)
            }
            TreatedArea.WeedPatches -> stringResource(R.string.product_references_amounts_are_for_the_estimated)
        })
    }
}

@Composable
private fun LabelRatesBlock(product: ProductReference, rates: LabelRates, area: TreatedArea,
    groundAreaM2: Double?, weedAreaM2: Double?, today: LocalDate, weedyShare: Double? = null) {
    val units = LocalMeasurementUnits.current
    val amount = remember(rates, area, groundAreaM2, weedAreaM2, weedyShare) {
        rates.ingredientAmount(area, groundAreaM2, weedAreaM2, weedyShare)
    }
    // Label figures sit in their own tinted box so they read apart from the warnings above them.
    Column(Modifier.fillMaxWidth().testTag("label-rates-${product.id}")
        .background(WeedControlGuidanceContainer, RoundedCornerShape(AppSpace.InnerRadius))
        .padding(horizontal = AppSpace.M, vertical = AppSpace.S),
        verticalArrangement = Arrangement.spacedBy(0.dp)) {
        RateRow(stringResource(R.string.product_references_label_rate), rates.rateText)
        val amountLabel = "${rates.ingredientName().replaceFirstChar { it.uppercaseChar() }} for your area"
        when (amount) {
            is IngredientAmount.Shown -> RateRow(amountLabel, amount.format(units))
            is IngredientAmount.Unavailable -> ResultValueRow(amountLabel, stringResource(R.string.product_references_not_shown), unavailableExplanation = amount.reason,
                labelColor = AppMuted)
        }
        RateRow(stringResource(R.string.product_references_days_before_harvest), rates.harvestText)
        if (rates.harvestText.startsWith("Not stated")) ExplainerText(stringResource(R.string.product_references_not_stated_is_not_the))
        RateRow(stringResource(R.string.product_references_re_entry_interval), rates.entryText)
        if (product.isOlderLabel(today)) ExplainerText(
            "Label accepted over $OlderLabelYears years ago; your container's label may differ.",
            Modifier.testTag("older-label-${product.id}"))
    }
}

@Composable
private fun RateRow(label: String, value: String) {
    // Muted label, bold value, so the heading never blends into the figure.
    Box(Modifier.testTag("rate-row-$label")) { ResultValueRow(label, value, labelColor = AppMuted) }
}

private fun ReferencePurpose.plainDescription(): String = when (this) {
    ReferencePurpose.EmergedWeeds -> "Control of existing weeds"
    ReferencePurpose.BeforeAndAfterEmergence -> "Prevention and control of existing weeds"
    ReferencePurpose.BeforeEmergence -> "Prevention only, not control of the weeds detected"
}
