package com.paperweed.weedscanner.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.SavedAnalysisRecord
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.guidance.GrapeType
import com.paperweed.weedscanner.guidance.GrowerContext
import com.paperweed.weedscanner.guidance.HarvestExpectation
import com.paperweed.weedscanner.guidance.SoilType
import com.paperweed.weedscanner.guidance.VineAge
import com.paperweed.weedscanner.guidance.VineGrowthStage
import com.paperweed.weedscanner.guidance.VineSleeve
import com.paperweed.weedscanner.guidance.VineyardAdviceTopic
import com.paperweed.weedscanner.guidance.VineyardLocation
import com.paperweed.weedscanner.guidance.WeedHeight
import com.paperweed.weedscanner.guidance.assess
import com.paperweed.weedscanner.guidance.detectionGuidanceEvidence
import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.reference.ReferenceData
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceMutedText
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedOutlineVariant
import com.paperweed.weedscanner.ui.theme.WeedSurface
import com.paperweed.weedscanner.ui.theme.WeedText
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

@Composable
internal fun GrowerQuestionsScreen(
    record: SavedAnalysisRecord?,
    onBack: () -> Unit,
    previousAnswers: GrowerContext? = null,
    onSave: (SavedAnalysisRecord, GrowerContext) -> Boolean,
) {
    // Same blue area, icon and title size as Basic control guidance, the block that leads here.
    GuidancePage(stringResource(R.string.grower_guidance_vineyard_conditions), R.drawable.ic_treatment_recommendation, onBack,
        overline = stringResource(R.string.grower_guidance_analysis_step_2_of_2)) {
        if (record == null) {
            Text(stringResource(R.string.grower_guidance_this_analysis_is_no_longer), color = WeedError, style = AppText.body)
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
            color = AppMuted, style = AppText.body)
        // Optional answers: "Not sure" or "Skip" keeps the matching reminder on the product cards instead of a firm answer.
        val soil = SoilType.entries.first { it.name == soilName }
        val grape = GrapeType.entries.first { it.name == grapeName }
        // Weed height is not asked: label height checks use the heights measured from the video. A saved value is kept as it is.
        val height = record.growerContext?.weedHeight ?: WeedHeight.Unknown
        // The fields sit on one white card in the blue area, like the result cards, so their labels read cleanly.
        AppCard(Modifier.testTag("vineyard-conditions-card")) {
            val location = VineyardLocation.entries.firstOrNull { it.name == locationName }
            SelectableOptionGroup(stringResource(R.string.grower_guidance_vineyard_location), VineyardLocation.entries.map { it.label }, location?.label ?: stringResource(R.string.grower_guidance_select),
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> locationName = VineyardLocation.entries.first { it.label == label }.name })
            SelectableOptionGroup(stringResource(R.string.grower_guidance_vine_age), VineAge.entries.map { it.label }, age?.label ?: stringResource(R.string.grower_guidance_select),
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> ageName = VineAge.entries.first { it.label == label }.name })
            SelectableOptionGroup(stringResource(R.string.grower_guidance_vine_growth_stage), VineGrowthStage.entries.map { it.label }, stage?.label ?: stringResource(R.string.grower_guidance_select),
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> stageName = VineGrowthStage.entries.first { it.label == label }.name })
            SelectableOptionGroup(stringResource(R.string.grower_guidance_harvest_expected_this_season), HarvestExpectation.entries.map { it.label }, harvest?.label ?: stringResource(R.string.grower_guidance_select),
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> harvestName = HarvestExpectation.entries.first { it.label == label }.name })
            SelectableOptionGroup(stringResource(R.string.grower_guidance_soil_under_the_vines), SoilType.entries.map { it.label }, soil.label,
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> soilName = SoilType.entries.first { it.label == label }.name })
            if (age == VineAge.ThreeYears) {
                val sleeve = VineSleeve.entries.first { it.name == sleeveName }
                SelectableOptionGroup(stringResource(R.string.grower_guidance_protective_sleeve_on_the_vines), VineSleeve.entries.map { it.label }, sleeve.label,
                    accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                    onSelected = { label -> sleeveName = VineSleeve.entries.first { it.label == label }.name })
            }
            SelectableOptionGroup(stringResource(R.string.grower_guidance_grape_type_optional), GrapeType.entries.map { it.label }, grape.label,
                accentColor = WeedInfoText, selectedContainerColor = WeedControlGuidanceContainer,
                onSelected = { label -> grapeName = GrapeType.entries.first { it.label == label }.name })
        }
        if (saveError) Text(stringResource(R.string.grower_guidance_could_not_save_answers_try), color = WeedError,
            style = AppText.body)
        AppPrimaryButton(
            label = stringResource(R.string.grower_guidance_save_view_guidance),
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
    val scenarioCatalog = remember(context) { ReferenceData.scenarioCatalog(context) }
    GuidancePage(stringResource(R.string.grower_guidance_detailed_guidance), R.drawable.ic_treatment_recommendation, onBack) {
        val answers = record?.growerContext
        if (record == null || answers == null) {
            Text(stringResource(R.string.grower_guidance_no_saved_answers_for_this), color = WeedError, style = AppText.body)
            return@GuidancePage
        }

        if (answers.guidanceVersion != 1) {
            Text(stringResource(R.string.grower_guidance_this_guidance_version_is_not), color = WeedError, style = AppText.body)
            return@GuidancePage
        }
        val evidence = record.result.detectionGuidanceEvidence()
        GuidanceBasisCard(record, answers, evidence.countsConsistent, evidence.summary, onEdit)
        if (!evidence.savedCategoryMatches) Text(
            stringResource(R.string.grower_guidance_the_saved_preliminary_category_does),
            color = WeedError, style = AppText.body)

        val today = LocalDate.now()
        val scenarioReport = remember(scenarioCatalog, answers, evidence.profile, today) {
            scenarioCatalog?.assess(answers, evidence.profile, today)
        }
        // Age and stage first, then harvest, then the state check: the order a grower confirms them in.
        val checks = scenarioReport?.rules.orEmpty().sortedBy { it.topic.ordinal }.mapNotNull { rule ->
            when (rule.topic) {
                VineyardAdviceTopic.Age -> stringResource(R.string.grower_guidance_vine_age)
                VineyardAdviceTopic.Stage -> stringResource(R.string.grower_guidance_growth_stage)
                VineyardAdviceTopic.Harvest -> stringResource(R.string.grower_guidance_harvest)
                VineyardAdviceTopic.Location -> stringResource(R.string.grower_guidance_state)
                VineyardAdviceTopic.Weed -> null
            }?.let { it to rule.text }
        }
        val checksError = if (scenarioReport == null) stringResource(R.string.grower_guidance_vineyard_checks_could_not_be)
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
    val shape = RoundedCornerShape(AppSpace.CardRadius)
    // A summary card: tighter than AppCard (8dp between its lines) so it stays small above the numbered results.
    Column(Modifier.fillMaxWidth().testTag("guidance-basis").background(WeedSurface, shape)
        .border(1.dp, WeedOutlineVariant, shape).padding(horizontal = AppSpace.CardInset, vertical = AppSpace.M),
        verticalArrangement = Arrangement.spacedBy(AppSpace.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.S),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.grower_guidance_your_vineyard), Modifier.weight(1f), color = AppMuted,
                style = AppText.sectionLabel)
            AppPillButton(stringResource(R.string.grower_guidance_edit), onEdit, Modifier.testTag("edit-answers"))
        }
        val location = VineyardLocation.from(answers.vineyardCountry, answers.vineyardRegion)?.label ?: stringResource(R.string.grower_guidance_not_provided)
        AppValuePairs(stringResource(R.string.grower_guidance_location), location, stringResource(R.string.grower_guidance_vine_age), answers.vineAge.label)
        AppValuePairs(stringResource(R.string.grower_guidance_growth_stage), answers.vineStage.label, stringResource(R.string.grower_guidance_harvest_this_season), answers.harvest.label)
        HorizontalDivider(color = WeedOutlineVariant)
        Text(stringResource(R.string.grower_guidance_detected_weeds), color = AppMuted, style = AppText.sectionLabel)
        if (countsConsistent) AppValuePairs(stringResource(R.string.grower_guidance_monocot_grass), record.result.monocotCount.toString(),
            stringResource(R.string.grower_guidance_dicot_broadleaf), record.result.dicotCount.toString())
        else Text(countsProblem, color = WeedError, style = AppText.body)
        ExplainerText("Detected ${guidanceTime(record.id)}. Check that the video still reflects current weed conditions.")
    }
}

private fun guidanceTime(timestampMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.US).format(Date(timestampMillis))

// A guidance page is one blue block on the standard screen: Back, then the block with its step line, title and cards.
// Links, text buttons and grey text take the blue tint here.
@Composable
private fun GuidancePage(title: String, @DrawableRes iconRes: Int?, onBack: () -> Unit, overline: String? = null,
    content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppLinkColor provides WeedInfoText,
        LocalAppMutedColor provides WeedControlGuidanceMutedText) {
        AppScreen {
            AppBackButton(onBack)
            AppTintedBox(WeedControlGuidanceContainer) {
                // Same step line and title pairing as AppScreenTitle, with the guidance icon beside the title.
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Xxs)) {
                    overline?.let { Text(it, color = AppMuted, style = AppText.sectionLabel) }
                    Row(Modifier.fillMaxWidth().testTag("guidance-page-heading"),
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.S), verticalAlignment = Alignment.CenterVertically) {
                        if (iconRes != null) Icon(painterResource(iconRes), contentDescription = null, tint = WeedInfoText,
                            modifier = Modifier.size(AppSpace.Icon).testTag("guidance-heading-icon"))
                        Text(title, Modifier.weight(1f).semantics { heading() }, color = WeedText, style = AppText.screenTitle)
                    }
                }
                content()
            }
        }
    }
}
