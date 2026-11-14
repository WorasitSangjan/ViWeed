package com.paperweed.weedscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import com.paperweed.weedscanner.ReferenceFit
import com.paperweed.weedscanner.VineyardScenarioCatalog
import com.paperweed.weedscanner.VineyardScenarioReport
import com.paperweed.weedscanner.ReferenceWeedGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.GrowerContext
import com.paperweed.weedscanner.IngredientAmount
import com.paperweed.weedscanner.LabelRates
import com.paperweed.weedscanner.OlderLabelYears
import com.paperweed.weedscanner.ProductCheckStatus
import com.paperweed.weedscanner.ProductReference
import com.paperweed.weedscanner.ProductReferenceCatalog
import com.paperweed.weedscanner.ProductReferenceStore
import com.paperweed.weedscanner.AnalysisHistoryStore
import com.paperweed.weedscanner.MeasuredWeedHeights
import com.paperweed.weedscanner.ProductReferenceSection
import com.paperweed.weedscanner.ProductUseAssessment
import com.paperweed.weedscanner.ReferencePurpose
import com.paperweed.weedscanner.TreatedArea
import com.paperweed.weedscanner.assess
import com.paperweed.weedscanner.coveredCount
import com.paperweed.weedscanner.explanation
import com.paperweed.weedscanner.fit
import com.paperweed.weedscanner.format
import com.paperweed.weedscanner.ingredientAmount
import com.paperweed.weedscanner.ingredientName
import com.paperweed.weedscanner.isOlderLabel
import com.paperweed.weedscanner.presentationSection
import com.paperweed.weedscanner.prominentReasonCount
import com.paperweed.weedscanner.coveredWeight
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedWarning
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import java.time.LocalDate

@Composable
internal fun ProductReferencesSection(answers: GrowerContext, monocots: Int, dicots: Int,
    groundAreaM2: Double? = null, weedAreaM2: Double? = null, vineyardChecks: List<Pair<String, String>> = emptyList(),
    vineyardChecksError: String? = null, scenarioCatalog: VineyardScenarioCatalog? = null,
    scenarioReport: VineyardScenarioReport? = null, driveId: Long? = null, videoSeconds: Long = 0L,
    rowLengthMeters: Double? = null) {
    val context = LocalContext.current.applicationContext
    val catalog = remember(context) { ProductReferenceStore(context).catalog }
    // Plant heights measured in this drive (saved per weed since 2026-11-13); older drives have none.
    val weeds = remember(context, driveId) {
        driveId?.let { id -> runCatching { AnalysisHistoryStore(context).loadWeeds(id) }.getOrNull() }.orEmpty()
    }
    val measuredHeights = remember(weeds) { MeasuredWeedHeights.from(weeds) }
    val heightsByType = remember(weeds) { MeasuredWeedHeights.from(weeds, 1) to MeasuredWeedHeights.from(weeds, 0) }
    val weedSummary = remember(weeds, videoSeconds, rowLengthMeters) {
        com.paperweed.weedscanner.DriveWeedSummary.from(weeds, videoSeconds, rowLengthMeters)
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
    weedSummary: com.paperweed.weedscanner.DriveWeedSummary? = null,
    grassHeights: MeasuredWeedHeights? = null,
    broadleafHeights: MeasuredWeedHeights? = null,
) {
    var treatedArea by rememberSaveable { mutableStateOf(TreatedArea.WholeStrip) }
    Column(Modifier.fillMaxWidth().testTag("product-references"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var number = 0
        if (catalog == null) {
            GuidanceCard(++number, "Herbicide options") {
                Text("Product references could not be loaded. Reopen ViWeed or update the app; no product has been verified.",
                    color = WeedError, style = MaterialTheme.typography.bodyMedium)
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

        GuidanceCard(++number, "Herbicide options for these weeds", Modifier.testTag("existing-weed-options")) {
            when {
                report.assessments.isEmpty() -> Text(report.message, color = WeedError, style = MaterialTheme.typography.bodyMedium)
                existing.isEmpty() -> ExplainerText(
                    "No option for weeds already growing fits your answers. No treatment has been selected.")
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
                    Column(Modifier.padding(top = 8.dp).testTag("fit-list-heading"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (bestCount > 1) "$bestCount ingredients fit equally" else "Closest fit", color = WeedText,
                            style = AppText.body, fontWeight = FontWeight.Bold)
                        ExplainerText(if (bestCount > 1) "Listed in catalog order, not ranked. Tap one for its warnings and label figures."
                            else "Tap it for its warnings and label figures.")
                    }
                    ReferenceAssessmentList(best, monocots, dicots, catalog.version, treatedArea, groundAreaM2, weedAreaM2,
                        today, rankByFit = true, collapsible = true, weight = weight, weedyShare = weedSummary?.weedyShare)
                    if (others.isNotEmpty()) {
                        var showOthers by rememberSaveable(catalog.version) { mutableStateOf(false) }
                        HorizontalDivider(color = WeedOutlineVariant)
                        val count = others.map { it.product }.distinct().size
                        AppToggleLink(if (showOthers) "Hide other options" else "Other options ($count)",
                            { showOthers = !showOthers }, Modifier.testTag("other-options"))
                        if (showOthers) ReferenceAssessmentList(others, monocots, dicots, catalog.version, treatedArea,
                            groundAreaM2, weedAreaM2, today, rankByFit = true, collapsible = true, weight = weight,
                            weedyShare = weedSummary?.weedyShare)
                    }
                }
            }
        }
        if (prevention.isNotEmpty()) GuidanceCard(++number, "To prevent new weeds", Modifier.testTag("prevention-options")) {
            ExplainerText("Not for the weeds detected. Tap an ingredient for its label figures.",
                Modifier.testTag("prevention-whole-strip-note"))
            ReferenceAssessmentList(prevention, monocots, dicots, catalog.version, TreatedArea.WholeStrip, groundAreaM2, weedAreaM2,
                today, collapsible = true)
        }
        if (conflicts.isNotEmpty()) GuidanceCard(++number, "Not shown for your vineyard", Modifier.testTag("conflicting-uses")) {
            var open by rememberSaveable(catalog.version) { mutableStateOf(false) }
            ExplainerText("${conflicts.map { it.product }.distinct().size} ingredients do not fit your answers, so they are not options.")
            AppToggleLink(if (open) "Hide reasons" else "Show reasons", { open = !open }, Modifier.testTag("show-conflicts"))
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.groupBy { it.product }.forEach { (product, uses) ->
            HorizontalDivider(color = WeedOutlineVariant)
            Column(Modifier.testTag("conflict-${product.id}"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(product.ingredientHeading, color = WeedText, style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold)
                uses.flatMap { it.reasons.take(it.warningCount) }.distinct().forEach {
                    Text(ingredientReferenceText(it), color = WeedText, style = MaterialTheme.typography.bodyMedium)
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
        GuidanceDisclosure("Sources and notes", headingColor = WeedInfoText) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Reminders from your vineyard answers. Anything that rules a use out already hides it under Not shown.
                if (vineyardChecks.isNotEmpty() || vineyardChecksError != null) {
                    NotesHeading("Checks for your vineyard")
                    if (vineyardChecksError != null) Text(vineyardChecksError, color = WeedError, style = MaterialTheme.typography.bodySmall)
                    vineyardChecks.forEach { (topic, text) ->
                        Column(Modifier.testTag("vineyard-check-$topic").padding(top = 2.dp)) {
                            Text(topic, color = WeedText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            GuidanceBullets(guidanceBullets(text), color = WeedMutedText, style = explainerStyle())
                        }
                    }
                }
                if (hasOptions) {
                    NotesHeading("Before you spray")
                    GuidanceBullets(listOf(
                        "These are options to review, not instructions to apply or combine products. Rates are printed label rates, not a recommendation.",
                        "Amounts are active ingredient only, not product or tank-mix amounts.",
                        "Each card's conditions come from one reviewed label. Your container's label, your state's rules and a licensed advisor or applicator take precedence.",
                    ), color = WeedMutedText, style = explainerStyle())
                }
                if (scenarioCatalog != null) {
                    NotesHeading("Not checked by this app")
                    // A harvest check already says the harvest date is unconfirmed, and each card says not stated is not zero.
                    val hasHarvestCheck = vineyardChecks.any { it.first == "Harvest" }
                    GuidanceBullets(scenarioCatalog.unresolvedFacts.filterNot { hasHarvestCheck && it.id == "harvest-dates" }
                        .map { it.text }, color = WeedMutedText, style = explainerStyle())
                }
                NotesHeading("Sources")
                if (hasOptions) {
                    ExplainerText("Herbicide figures are from the EPA-accepted label for each ingredient (open it from the ingredient's Details and sources), cross-checked against these guides. US only.")
                    AppSourceLink("Oregon State University wine grape guide", OsuGuideUrl)
                    AppSourceLink("PNW Weed Management Handbook, orchard and vineyard", PnwUrl)
                    AppSourceLink("UC IPM grape herbicide table", UcIpmUrl)
                }
                if (scenarioCatalog != null) {
                    ExplainerText("Vineyard checks:")
                    val sourceIds = (scenarioReport?.rules.orEmpty().flatMap { it.sourceIds } +
                        scenarioCatalog.unresolvedFacts.flatMap { it.sourceIds }).toSet()
                    scenarioCatalog.sources.filter { it.id in sourceIds }.forEach { AppSourceLink(it.title, it.url) }
                } else Text("Vineyard check sources are unavailable. Update ViWeed before relying on vineyard checks.",
                    color = WeedError, style = MaterialTheme.typography.bodySmall)
                NotesHeading("Review dates")
                ExplainerText(listOfNotNull(
                    productCatalog?.let { "Herbicide catalog ${it.version}: reviewed ${it.reviewedOn}, recheck by ${it.reviewAfter}. " +
                        "${it.products.size} products; an omitted product is not ruled out." },
                    scenarioCatalog?.let { "Vineyard checks: reviewed ${it.reviewedOn}, recheck by ${it.reviewAfter}." },
                    "These are maintenance dates, not label expirations. Checks use your saved answers, not the rules when the video was recorded.",
                ).joinToString(" "))
            }
        }
    }
}

@Composable
internal fun NotesHeading(text: String) {
    Text(text, Modifier.padding(top = 8.dp), color = WeedText, style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold)
}

// Visible: what a grower needs to compare options, each fact once. The fold keeps the full label wording,
// including what repeats the figures above, so nothing from the review is dropped.
@Composable
private fun ReferenceAssessmentList(rows: List<ProductUseAssessment>, monocots: Int, dicots: Int, catalogVersion: String,
    treatedArea: TreatedArea, groundAreaM2: Double?, weedAreaM2: Double?, today: LocalDate, rankByFit: Boolean = false,
    showRates: Boolean = true, collapsible: Boolean = false,
    weight: (ProductReference) -> Double = { it.coveredCount(monocots, dicots).toDouble() }, weedyShare: Double? = null) {
    // A collapsible list reads as one tight list of names; full cards keep room between them.
    Column(verticalArrangement = Arrangement.spacedBy(if (collapsible) 0.dp else 10.dp)) {
        // sortedByDescending is stable, so equal fits keep catalog order.
        val products = rows.groupBy { it.product }.entries.let { entries ->
            if (rankByFit) entries.sortedByDescending { weight(it.key) } else entries.toList()
        }
        products.forEach { (product, assessments) ->
            HorizontalDivider(color = WeedOutlineVariant)
            var open by rememberSaveable(product.id, catalogVersion, collapsible) { mutableStateOf(!collapsible) }
            Column(Modifier.padding(bottom = if (collapsible && open) 8.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(if (collapsible && !open) 0.dp else 6.dp)) {
                Row(Modifier.fillMaxWidth().then(if (collapsible) Modifier.heightIn(min = 40.dp)
                    .clickable(role = Role.Button, onClickLabel = if (open) "Collapse" else "Expand") { open = !open }
                    .testTag("reference-row-${product.id}") else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(product.ingredientHeading, Modifier.weight(1f), color = WeedText,
                        style = if (collapsible) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = if (collapsible) FontWeight.SemiBold else FontWeight.Bold)
                    if (rankByFit) FitChip(product.fit(monocots, dicots), Modifier.testTag("reference-fit-${product.id}"))
                    if (collapsible) Text(if (open) "Hide" else "Show", color = WeedInfoText,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                if (open) {
                if (rankByFit) product.missedGroups(monocots, dicots)?.let { ExplainerText(it) }
                assessments.forEach { assessment ->
                    Column(Modifier.testTag("product-use-${product.id}-${assessment.use.type}"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (assessments.size > 1) Text(assessment.use.title, color = WeedText,
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        // Every option is unverified; the label is shown only when it says something more.
                        if (assessment.status != ProductCheckStatus.NeedsChecks) Text(assessment.status.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (assessment.status == ProductCheckStatus.ConflictsWithAnswers) WeedError else WeedWarning,
                            fontWeight = FontWeight.Bold)
                        val warnings = assessment.prominentReasonCount()
                        if (warnings > 0) {
                            GuidanceBullets(assessment.reasons.take(warnings).map(::ingredientReferenceText),
                                color = if (product.activeIngredientKey == "paraquat") WeedError else WeedText,
                                style = AppText.body)
                        }
                        // Weed-size checks (measured height against the label's size range) stay visible on the card.
                        if (assessment.sizeWarnings.isNotEmpty()) Column(Modifier.testTag("size-warning-${product.id}")) {
                            Text("Weed size", color = WeedWarning, style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold)
                            GuidanceBullets(assessment.sizeWarnings.map(::ingredientReferenceText), color = WeedText,
                                style = AppText.body)
                        }
                        // A use that conflicts with the answers shows no amount, so it never reads as permission.
                        val rates = assessment.use.labelRates
                        if (showRates) {
                            if (rates != null) LabelRatesBlock(product, rates, treatedArea, groundAreaM2, weedAreaM2, today, weedyShare)
                            else ExplainerText("Label rates for this ingredient are not included in this version. Read them on the label.",
                                Modifier.testTag("no-label-rates-${product.id}"))
                        }
                    }
                }
                var expanded by rememberSaveable(product.id, catalogVersion) { mutableStateOf(false) }
                AppToggleLink(if (expanded) "Hide details and sources" else "Details and sources", { expanded = !expanded },
                    Modifier.testTag("reference-sources-${product.id}"))
                if (expanded) ReferenceDetails(product, assessments, monocots, dicots)
                }
            }
        }
    }
}

@Composable
private fun ReferenceDetails(product: ProductReference, assessments: List<ProductUseAssessment>, monocots: Int, dicots: Int) {
    Column(Modifier.testTag("reference-details-${product.id}"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        assessments.forEach { assessment ->
            val use = assessment.use
            NotesHeading(use.title)
            // The card heading already says control or prevention; only the dual-purpose case adds something.
            if (use.purpose == ReferencePurpose.BeforeAndAfterEmergence) Text("Purpose: ${use.purpose.plainDescription()}.",
                color = WeedText, style = MaterialTheme.typography.bodyMedium)
            use.labelRates?.let { rates ->
                NotesHeading("Rate and limits")
                GuidanceBullets(listOfNotNull(rates.rateNote, rates.ingredientBasis.explanation(), rates.limitsText),
                    color = WeedText, style = MaterialTheme.typography.bodyMedium)
            }
            // The harvest-interval check repeats the Days before harvest row whenever label figures are shown.
            val checks = assessment.reasons.drop(assessment.prominentReasonCount())
                .filterNot { use.labelRates != null && use.preharvestDays != null && it.isHarvestIntervalCheck(use.preharvestDays) }
                .filterNot { it in assessment.sizeWarnings } // already shown on the card
            if (checks.isNotEmpty()) {
                NotesHeading("Conditions to check")
                GuidanceBullets(checks.map(::ingredientReferenceText), color = WeedText, style = MaterialTheme.typography.bodyMedium)
            }
            NotesHeading("Precautions (label summary)")
            GuidanceBullets(use.applicationNotes.map { ingredientReferenceText(it.text) },
                color = WeedText, style = MaterialTheme.typography.bodyMedium)
            if (use.labelRates == null) use.restrictedEntryHours?.let { hours ->
                Text("Restricted-entry interval (REI): $hours hours. Check worker-protection requirements and any exceptions on the label.",
                    color = WeedText, style = MaterialTheme.typography.bodyMedium)
            }
        }
        NotesHeading("Reviewed label")
        ExplainerText("${product.ingredient}. EPA Reg. No. ${product.epaRegistration}, ${ingredientReferenceText(product.formulation)}, accepted ${product.labelAcceptedOn}.")
        assessments.forEach { assessment ->
            val sections = (listOf(assessment.use.labelSection) + assessment.use.applicationNotes.map { it.sourceSection }).distinct()
            val rates = assessment.use.labelRates
            ExplainerText(buildString {
                if (assessments.size > 1) append("${assessment.use.title}: ")
                append(sections.joinToString("; "))
                if (rates != null) {
                    append(". Label rates: ${rates.source}. ")
                    append(if (rates.crossChecks.isEmpty()) "Only the EPA label was checked for these figures."
                        else "Also checked against: ${rates.crossChecks.joinToString("; ")}.")
                }
            }, Modifier.testTag("cross-checks-${product.id}"))
        }
        AppSourceLink("Open the reviewed EPA label (PDF)", product.labelUrl)
    }
}

@Composable
private fun FitChip(fit: ReferenceFit, modifier: Modifier = Modifier) {
    val best = fit == ReferenceFit.Best
    Text(fit.label, modifier.background(if (best) WeedControlGuidanceContainer else WeedSurface, RoundedCornerShape(50))
        .border(1.dp, if (best) WeedInfoText else WeedOutlineVariant, RoundedCornerShape(50))
        .padding(horizontal = 10.dp, vertical = 3.dp),
        color = if (best) WeedInfoText else WeedMutedText, style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold)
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
private fun TreatedAreaSwitch(selected: TreatedArea, summary: com.paperweed.weedscanner.DriveWeedSummary?,
    onSelect: (TreatedArea) -> Unit) {
    val units = LocalMeasurementUnits.current
    Column(Modifier.fillMaxWidth().testTag("treated-area-switch"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Area to treat", color = WeedText, style = AppText.body, fontWeight = FontWeight.Bold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TreatedArea.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, TreatedArea.entries.size, RoundedCornerShape(8.dp)),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = AppLink,
                        activeContentColor = WeedSurface,
                        activeBorderColor = AppLink,
                        inactiveContainerColor = WeedSurface,
                        inactiveContentColor = WeedText,
                        inactiveBorderColor = AppLink,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("treated-area-${option.name}"),
                    icon = {},
                ) {
                    Text(when (option) {
                        TreatedArea.WholeStrip -> "Whole strip"
                        TreatedArea.WeedyStretches -> "Weedy parts"
                        TreatedArea.WeedPatches -> "Weeds only"
                    }, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
        ExplainerText(when (selected) {
            TreatedArea.WholeStrip -> "Amounts are for all the ground monitored in this scan."
            TreatedArea.WeedyStretches -> {
                val weedy = summary?.weedyLengthM
                val row = summary?.rowLengthM
                if (weedy != null && row != null) "Amounts are for the parts of the row that had weeds: about " +
                    "${units.length(kotlin.math.round(weedy))} of ${units.length(row)}, assuming a steady driving speed."
                else "Amounts are for the parts of the row that had weeds."
            }
            TreatedArea.WeedPatches -> "Amounts are for the estimated weed area only."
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
        .background(WeedControlGuidanceContainer, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)) {
        RateRow("Label rate", rates.rateText)
        val amountLabel = "${rates.ingredientName().replaceFirstChar { it.uppercaseChar() }} for your area"
        when (amount) {
            is IngredientAmount.Shown -> RateRow(amountLabel, amount.format(units))
            is IngredientAmount.Unavailable -> ResultValueRow(amountLabel, "Not shown", unavailableExplanation = amount.reason,
                labelColor = WeedMutedText)
        }
        RateRow("Days before harvest", rates.harvestText)
        if (rates.harvestText.startsWith("Not stated")) ExplainerText(
            "Not stated is not the same as none required.")
        RateRow("Re-entry interval", rates.entryText)
        if (product.isOlderLabel(today)) ExplainerText(
            "Label accepted over $OlderLabelYears years ago; your container's label may differ.",
            Modifier.testTag("older-label-${product.id}"))
    }
}

@Composable
private fun RateRow(label: String, value: String) {
    // Muted label, bold value, so the heading never blends into the figure.
    Box(Modifier.testTag("rate-row-$label")) { ResultValueRow(label, value, labelColor = WeedMutedText) }
}

private fun ReferencePurpose.plainDescription(): String = when (this) {
    ReferencePurpose.EmergedWeeds -> "Control of existing weeds"
    ReferencePurpose.BeforeAndAfterEmergence -> "Prevention and control of existing weeds"
    ReferencePurpose.BeforeEmergence -> "Prevention only, not control of the weeds detected"
}

