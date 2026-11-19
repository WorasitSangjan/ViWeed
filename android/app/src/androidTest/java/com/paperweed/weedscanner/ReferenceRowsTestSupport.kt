package com.paperweed.weedscanner

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/**
 * Since 2026-11-14 each herbicide ingredient is a closed row that opens its card when tapped. Opens every closed row
 * under "Herbicide options for these weeds", as a grower would, so tests can check the cards. Prevention rows stay
 * folded (tests open those themselves).
 */
fun openReferenceRows(compose: ComposeTestRule) {
    val closedRow = SemanticsMatcher("closed reference row") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("reference-row-") == true &&
            node.config.getOrNull(SemanticsProperties.StateDescription) == "Collapsed"
    } and hasAnyAncestor(hasTestTag("existing-weed-options"))
    repeat(100) {
        if (compose.onAllNodes(closedRow).fetchSemanticsNodes().isEmpty()) return
        compose.onAllNodes(closedRow)[0].performScrollTo().performClick()
        compose.waitForIdle()
    }
}
