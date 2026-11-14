package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.ui.theme.WeedInfoText
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceContainer
import com.paperweed.weedscanner.ui.theme.WeedControlGuidanceMutedText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.paperweed.weedscanner.AnalysisResult
import com.paperweed.weedscanner.GrowerContext
import com.paperweed.weedscanner.ResultText
import com.paperweed.weedscanner.ResultWording
import com.paperweed.weedscanner.R
import com.paperweed.weedscanner.TreatmentRecommendation
import com.paperweed.weedscanner.TypeRecommendation
import com.paperweed.weedscanner.detectionGuidanceEvidence
import com.paperweed.weedscanner.ui.theme.WeedError
import com.paperweed.weedscanner.ui.theme.WeedMutedText
import com.paperweed.weedscanner.ui.theme.WeedPrimary
import com.paperweed.weedscanner.ui.theme.WeedText

@Composable
internal fun PreliminaryResultsCard(result: AnalysisResult, onDetailedGuidance: (() -> Unit)? = null,
    hasSavedGrowerContext: Boolean = false, growerContext: GrowerContext? = null,
    personalCoverTargetPercent: Double? = null, onSaveCoverTarget: ((Double?) -> Boolean)? = null) {
    if (result.treatment == null) return
    GuidanceCopyProvider {
        val evidence = remember(result) { result.detectionGuidanceEvidence() }
        val detectionProblem = when {
            !evidence.countsConsistent -> evidence.summary
            !evidence.savedCategoryMatches -> ResultWording.text(ResultText.CategoryMismatch)
            else -> null
        }
        Column(Modifier.fillMaxWidth().testTag("preliminary-results"), verticalArrangement = Arrangement.spacedBy(AppSpace.L)) {
            DetectionGuidanceSection(result, Modifier.fillMaxWidth(), personalCoverTargetPercent, onSaveCoverTarget)
            // Ingredients, precautions and rates live in Detailed guidance, where they are filtered for the vineyard.
            if (onDetailedGuidance != null) Column(
                Modifier.fillMaxWidth().testTag("preliminary-control-guidance")
                    .background(WeedControlGuidanceContainer, RoundedCornerShape(AppSpace.CardRadius)).padding(AppSpace.L),
                verticalArrangement = Arrangement.spacedBy(AppSpace.M)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_treatment_recommendation), contentDescription = null,
                        tint = WeedInfoText, modifier = Modifier.size(24.dp).testTag("guidance-heading-icon"))
                    Text("Basic control guidance", modifier = Modifier.weight(1f).semantics { heading() }, color = WeedText,
                        style = AppText.blockTitle, fontWeight = FontWeight.Bold)
                }
                // The button names the next step, so only a detection problem needs a sentence here.
                if (detectionProblem != null) Text(detectionProblem, color = WeedError,
                    style = MaterialTheme.typography.bodyLarge)
                AppPrimaryButton(ResultWording.text(if (hasSavedGrowerContext) ResultText.ViewDetailedGuidance else ResultText.GetDetailedGuidance),
                    onDetailedGuidance, Modifier.testTag("detailed-guidance-action"), container = WeedInfoText)
                Text(ResultWording.text(ResultText.SprayChecksNote), modifier = Modifier.testTag("spray-safety-note"),
                    color = WeedControlGuidanceMutedText, style = explainerStyle())
            }
        }
    }
}

internal fun recommendationOptions(treatment: TreatmentRecommendation): List<TypeRecommendation> {
    val overall = TypeRecommendation(
        typeLabel = if (treatment.typeBreakdown.isEmpty()) when (treatment.weedProfile) {
            "monocot" -> "Monocot (grass) weeds"
            "dicot" -> "Dicot (broadleaf) weeds"
            "mixed" -> "Mixed weeds"
            else -> "Detection review"
        } else "Combined alternative",
        weedCanopyAreaM2 = treatment.weedCanopyAreaM2,
        surveyedGroundAreaM2 = treatment.surveyedGroundAreaM2,
        percentGroundCover = treatment.percentGroundCover,
        coverageTier = treatment.coverageTier,
        coverageBasis = treatment.coverageBasis,
        category = treatment.category,
        outputWording = treatment.outputWording,
        activeIngredients = treatment.activeIngredients,
        requiredInputsBeforeProductOrRate = treatment.requiredInputsBeforeProductOrRate,
        safetyGate = treatment.safetyGate,
        estimatedCarrierVolumeLiters = treatment.estimatedCarrierVolumeLiters,
        carrierVolumeBasis = treatment.carrierVolumeBasis,
    )
    return treatment.typeBreakdown + overall
}

@Composable
internal fun GuidanceBullets(items: List<String>, color: Color = WeedText, weight: FontWeight = FontWeight.Normal,
    style: TextStyle = MaterialTheme.typography.bodyLarge) {
    items.forEach { item ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
            Text("\u2022", color = color, style = style)
            Text(item, modifier = Modifier.weight(1f), color = color, fontWeight = weight, style = style)
        }
    }
}

private val LocalGuidanceSummaries = staticCompositionLocalOf<Map<String, List<String>>> { emptyMap() }

@Composable
internal fun GuidanceCopyProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val summaries = remember(context) { loadGuidanceSummaries(context) }
    CompositionLocalProvider(LocalGuidanceSummaries provides summaries, content = content)
}

// The reviewed short bullets for a saved sentence, or the sentence itself when no summary matches it.
@Composable
internal fun guidanceBullets(text: String): List<String> {
    val summaries = LocalGuidanceSummaries.current
    return remember(text, summaries) { guidanceCopy(text, summaries).bullets }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuidanceDisclosure(title: String, subtitle: String = "", initiallyExpanded: Boolean = false,
    headingColor: Color = WeedPrimary, iconTint: Color = headingColor, prominent: Boolean = false,
    sectionHeading: Boolean = false, @DrawableRes iconRes: Int? = null, content: @Composable () -> Unit) {
    var expanded by remember(title) { mutableStateOf(initiallyExpanded) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
            .clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse" else "Expand") { expanded = !expanded }
            .padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) Icon(painterResource(iconRes), contentDescription = null,
                tint = iconTint, modifier = Modifier.size(24.dp).testTag("guidance-heading-icon"))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, modifier = Modifier.semantics { if (sectionHeading) heading() }, color = headingColor,
                    style = when {
                        sectionHeading -> MaterialTheme.typography.headlineMedium
                        prominent -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) Text(subtitle, color = WeedText, style = MaterialTheme.typography.bodySmall)
            }
            ExposedDropdownMenuDefaults.TrailingIcon(expanded)
        }
        if (expanded) {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
            }
        }
        HorizontalDivider(color = WeedMutedText.copy(alpha = 0.2f))
    }
}
