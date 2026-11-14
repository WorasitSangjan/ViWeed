package com.paperweed.weedscanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.GrowerContext
import com.paperweed.weedscanner.GrapeType
import com.paperweed.weedscanner.HarvestExpectation
import com.paperweed.weedscanner.SoilType
import com.paperweed.weedscanner.VineSleeve
import com.paperweed.weedscanner.VineyardLocation
import com.paperweed.weedscanner.WeedHeight
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.VineAge
import com.paperweed.weedscanner.VineGrowthStage
import com.paperweed.weedscanner.VineyardScenarioStore
import com.paperweed.weedscanner.VineyardAdviceTopic
import com.paperweed.weedscanner.assess
import com.paperweed.weedscanner.detectionGuidanceEvidence
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedPrimary

@Composable
internal fun GrowerQuestionsScreen(
    record: SavedAnalysisRecord?,
    onBack: () -> Unit,
    previousAnswers: GrowerContext? = null,
    onSave: (SavedAnalysisRecord, GrowerContext) -> Boolean,
) {
    // Same blue area, icon and title size as Basic control guidance, the block that leads here.
    GuidancePage("Vineyard conditions", R.drawable.ic_treatment_recommendation, onBack,
        titleStyle = MaterialTheme.typography.headlineMedium, blueBody = true, overline = "Analysis · Step 2 of 2") {
        if (record == null) {
            Text("This analysis is no longer available.", color = WeedError)
            return@GuidancePage
        }
        // A new analysis starts from the last saved vineyard's stable answers, filled in without comment; stage, harvest
        // and weed height change through the season, so they are always asked fresh.
        val stable = record.growerContext ?: previousAnswers
        var ageName by rememberSaveable(record.id) { mutableStateOf(stable?.vineAge?.name) }
        var stageName by rememberSaveable(record.id) { mutableStateOf(record.growerContext?.vineStage?.name) }
        var harvestName by rememberSaveable(record.id) { mutableStateOf(record.growerContext?.harvest?.name) }
        var locationName by rememberSaveable(record.id) {
            mutableStateOf(stable?.let { VineyardLocation.from(it.vineyardCountry, it.vineyardRegion) }?.name)
        }
        var soilName by rememberSaveable(record.id) { mutableStateOf((stable?.soil ?: SoilType.Unknown).name) }
        var sleeveName by rememberSaveable(record.id) { mutableStateOf((stable?.sleeve ?: VineSleeve.Unknown).name) }
        var grapeName by rememberSaveable(record.id) { mutableStateOf((stable?.grapeType ?: GrapeType.Unknown).name) }
        var saveError by remember(record.id) { mutableStateOf(false) }
        val age = VineAge.entries.firstOrNull { it.name == ageName }
        val stage = VineGrowthStage.entries.firstOrNull { it.name == stageName }
        val harvest = HarvestExpectation.entries.firstOrNull { it.name == harvestName }
        Text(record.title, modifier = Modifier.testTag("vineyard-analysis-context"),
            color = WeedMutedText, style = MaterialTheme.typography.bodyMedium)
        // Optional answers: "Not sure" or "Skip" keeps the matching reminder on the product cards instead of a firm answer.
        val soil = SoilType.entries.first { it.name == soilName }
        val grape = GrapeType.entries.first { it.name == grapeName }
        // Weed height is not asked: label height checks use the heights measured from the video. A saved value is kept as it is.
        val height = record.growerContext?.weedHeight ?: WeedHeight.Unknown
        // The fields sit on one white card in the blue area, like the result cards, so their labels read cleanly.
        val cardShape = RoundedCornerShape(12.dp)
        Column(Modifier.fillMaxWidth().testTag("vineyard-conditions-card").background(WeedSurface, cardShape)
            .border(1.dp, WeedOutlineVariant, cardShape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val location = VineyardLocation.entries.firstOrNull { it.name == locationName }
            SelectableOptionGroup("Vineyard location", VineyardLocation.entries.map { it.label }, location?.label ?: "Select",
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> locationName = VineyardLocation.entries.first { it.label == label }.name })
            SelectableOptionGroup("Vine age", VineAge.entries.map { it.label }, age?.label ?: "Select",
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> ageName = VineAge.entries.first { it.label == label }.name })
            SelectableOptionGroup("Vine growth stage", VineGrowthStage.entries.map { it.label }, stage?.label ?: "Select",
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> stageName = VineGrowthStage.entries.first { it.label == label }.name })
            SelectableOptionGroup("Harvest expected this season?", HarvestExpectation.entries.map { it.label }, harvest?.label ?: "Select",
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> harvestName = HarvestExpectation.entries.first { it.label == label }.name })
            SelectableOptionGroup("Soil under the vines", SoilType.entries.map { it.label }, soil.label,
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> soilName = SoilType.entries.first { it.label == label }.name })
            if (age == VineAge.ThreeYears) {
                val sleeve = VineSleeve.entries.first { it.name == sleeveName }
                SelectableOptionGroup("Protective sleeve on the vines?", VineSleeve.entries.map { it.label }, sleeve.label,
                    accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                    onSelected = { label -> sleeveName = VineSleeve.entries.first { it.label == label }.name })
            }
            SelectableOptionGroup("Grape type (optional)", GrapeType.entries.map { it.label }, grape.label,
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> grapeName = GrapeType.entries.first { it.label == label }.name })
        }
        if (saveError) Text("Could not save answers. Try again or return to Analysis.", color = WeedError,
            style = MaterialTheme.typography.bodyMedium)
        AppPrimaryButton(
            label = "Save & view guidance",
            onClick = {
                val location = VineyardLocation.entries.firstOrNull { it.name == locationName }
                if (location != null && age != null && stage != null && harvest != null) {
                    saveError = !onSave(record, GrowerContext(age, stage, harvest, System.currentTimeMillis(),
                        vineyardCountry = location.country, vineyardRegion = location.region,
                        soil = soil, sleeve = VineSleeve.entries.first { it.name == sleeveName },
                        grapeType = grape, weedHeight = height))
                }
            },
            enabled = locationName != null && age != null && stage != null && harvest != null,
            container = WeedInfoText,
        )
    }
}

@Composable
internal fun FieldGuidanceScreen(record: SavedAnalysisRecord?, onBack: () -> Unit, onEdit: () -> Unit) = GuidanceCopyProvider {
    val context = LocalContext.current.applicationContext
    val scenarioCatalog = remember(context) { VineyardScenarioStore(context).catalog }
    GuidancePage("Detailed guidance", R.drawable.ic_treatment_recommendation, onBack,
        titleStyle = MaterialTheme.typography.headlineMedium, blueBody = true) {
        val answers = record?.growerContext
        if (record == null || answers == null) {
            Text("No saved answers for this analysis.", color = WeedError)
            return@GuidancePage
        }

        if (answers.guidanceVersion != 1) {
            Text("This guidance version is not supported. Review and save your answers again.", color = WeedError)
            return@GuidancePage
        }
        val evidence = record.result.detectionGuidanceEvidence()
        GuidanceBasisCard(record, answers, evidence.countsConsistent, evidence.summary, onEdit)
        if (!evidence.savedCategoryMatches) Text(
            "The saved preliminary category does not match these counts. Run detection again to update it.",
            color = WeedError, style = MaterialTheme.typography.bodyMedium)

        val today = LocalDate.now()
        val scenarioReport = remember(scenarioCatalog, answers, evidence.profile, today) {
            scenarioCatalog?.assess(answers, evidence.profile, today)
        }
        // Age and stage first, then harvest, then the state check: the order a grower confirms them in.
        val checks = scenarioReport?.rules.orEmpty().sortedBy { it.topic.ordinal }.mapNotNull { rule ->
            when (rule.topic) {
                VineyardAdviceTopic.Age -> "Vine age"
                VineyardAdviceTopic.Stage -> "Growth stage"
                VineyardAdviceTopic.Harvest -> "Harvest"
                VineyardAdviceTopic.Location -> "State"
                VineyardAdviceTopic.Weed -> null
            }?.let { it to rule.text }
        }
        val checksError = if (scenarioReport == null) "Vineyard checks could not be loaded. Update or reopen ViWeed."
            else scenarioReport.error
        if (evidence.countsConsistent && evidence.savedCategoryMatches) {
            ProductReferencesSection(answers, record.result.monocotCount, record.result.dicotCount,
                // Validated areas only, so an amount never appears where Detection results says area was not calculated.
                evidence.surveyedGroundAreaM2, evidence.estimatedWeedAreaM2,
                vineyardChecks = checks, vineyardChecksError = checksError,
                scenarioCatalog = scenarioCatalog, scenarioReport = scenarioReport, driveId = record.id,
                videoSeconds = record.result.videoDurationSeconds,
                rowLengthMeters = record.metadata.rowLengthMeters.toDoubleOrNull())
        } else {
            GuidanceSourcesAndNotes(null, false, checks, checksError, scenarioCatalog, scenarioReport)
        }
    }
}

// The answers and detection this guidance is based on, kept to one small card above the numbered results.
@Composable
private fun GuidanceBasisCard(record: SavedAnalysisRecord, answers: GrowerContext, countsConsistent: Boolean,
    countsProblem: String, onEdit: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().testTag("guidance-basis").background(WeedSurface, shape)
        .border(1.dp, WeedOutlineVariant, shape).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Your vineyard", Modifier.weight(1f), color = WeedMutedText,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            AppPillButton("Edit", onEdit, Modifier.testTag("edit-answers"))
        }
        val location = VineyardLocation.from(answers.vineyardCountry, answers.vineyardRegion)?.label ?: "Not provided"
        AppValuePairs("Location", location, "Vine age", answers.vineAge.label)
        AppValuePairs("Growth stage", answers.vineStage.label, "Harvest this season", answers.harvest.label)
        HorizontalDivider(color = WeedOutlineVariant)
        Text("Detected weeds", color = WeedMutedText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        if (countsConsistent) AppValuePairs("Monocot (grass)", record.result.monocotCount.toString(),
            "Dicot (broadleaf)", record.result.dicotCount.toString())
        else Text(countsProblem, color = WeedError, style = MaterialTheme.typography.bodyMedium)
        ExplainerText("Detected ${guidanceTime(record.id)}. Check that the video still reflects current weed conditions.")
    }
}

private fun guidanceTime(timestampMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.US).format(Date(timestampMillis))

@Composable
private fun GuidancePage(title: String, @DrawableRes iconRes: Int?, onBack: () -> Unit,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge, highlightHeading: Boolean = true,
    blueBody: Boolean = false, overline: String? = null, content: @Composable () -> Unit) {
    // Guidance pages are blue, so their links and text buttons are blue too.
    CompositionLocalProvider(LocalAppLinkColor provides WeedInfoText) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(0.dp)) {
            Text("Back", color = if (highlightHeading) WeedInfoText else WeedPrimary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        // Same step line as Setup and Detection setup.
        overline?.let { Text(it, color = WeedMutedText, style = AppText.sectionLabel) }
        // A blue body puts the heading and the content in one blue block instead of a separate heading band.
        if (blueBody) Column(Modifier.fillMaxWidth().background(WeedControlGuidanceContainer, RoundedCornerShape(AppSpace.CardRadius)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            GuidancePageHeading(title, iconRes, titleStyle, highlightHeading, banded = false, titleColor = WeedText)
            content()
        } else {
            GuidancePageHeading(title, iconRes, titleStyle, highlightHeading, banded = highlightHeading)
            content()
        }
    }
}
}

@Composable
private fun GuidancePageHeading(title: String, @DrawableRes iconRes: Int?, titleStyle: TextStyle,
    highlightHeading: Boolean, banded: Boolean, titleColor: Color = if (highlightHeading) WeedInfoText else WeedText) {
    Row(Modifier.fillMaxWidth().testTag("guidance-page-heading")
        .then(if (banded) Modifier.background(WeedControlGuidanceContainer).padding(16.dp) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (iconRes != null) {
            Icon(painterResource(iconRes), contentDescription = null, tint = WeedInfoText,
                modifier = Modifier.size(26.dp).testTag("guidance-heading-icon"))
        }
        Text(title, modifier = Modifier.weight(1f).semantics { heading() },
            color = titleColor, style = titleStyle, fontWeight = FontWeight.Bold)
    }
}

