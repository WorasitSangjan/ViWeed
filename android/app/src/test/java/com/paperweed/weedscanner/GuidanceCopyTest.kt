package com.paperweed.weedscanner

import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.ui.guidanceCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuidanceCopyTest {
    @Test fun exactSummariesKeepOriginalTextAvailable() {
        val source = "Long saved note. A qualification must remain available."
        val bullets = listOf("Short explanation.", "The qualification is still important.")
        val copy = guidanceCopy(source, mapOf(source to bullets))
        assertTrue(copy.isSummary)
        assertEquals(bullets, copy.bullets)
        assertEquals(source, copy.original)
    }

    @Test fun changedOrHistoricalTextIsNeverGivenAnUnrelatedSummary() {
        val original = "Saved note."
        val changed = "Saved note. New safety restriction."
        val copy = guidanceCopy(changed, mapOf(original to listOf("Old summary")))
        assertFalse(copy.isSummary)
        assertEquals(changed, copy.bullets.joinToString(" "))
        assertEquals(changed, copy.original)
    }

    @Test fun fallbackKeepsDecimalRangesNegationsAndQualifications() {
        val source = "Use 0.5% to 1.5% as context only. This is not validated locally. It may not apply to young vines."
        val copy = guidanceCopy(source, emptyMap())
        assertEquals(source, copy.bullets.joinToString(" "))
        assertTrue(copy.bullets.any { "0.5% to 1.5%" in it })
        assertTrue(copy.bullets.any { "not validated" in it })
        assertTrue(copy.bullets.any { "may not apply" in it })
    }

    @Test fun emptyNotesDoNotCreateEmptyBullets() {
        assertTrue(guidanceCopy(" ", emptyMap()).bullets.isEmpty())
    }
}
