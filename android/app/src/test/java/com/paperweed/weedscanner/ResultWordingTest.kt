package com.paperweed.weedscanner

import com.paperweed.weedscanner.guidance.*
import java.io.StringReader
import org.junit.Assert.*
import org.junit.Test

class ResultWordingTest {
    @Test fun personalWeedLimitUsesConsistentNamesAndKeepsItsMonitoringScope() {
        assertEquals("Your weed area limit", ResultWording.text(ResultText.TakeawayHeading))
        assertEquals("Set weed limit", ResultWording.text(ResultText.SetCoverTarget))
        assertEquals("Edit weed limit", ResultWording.text(ResultText.EditCoverTarget))
        assertEquals("Maximum weed area (% of monitored ground)", ResultWording.text(ResultText.WeedAreaLimitInputLabel))
        assertTrue(ResultWording.text(ResultText.CoverTargetScope).contains("not a spraying threshold"))
    }

    private fun catalogSource(): String = requireNotNull(javaClass.getResourceAsStream("/wording/result_wording.properties")).bufferedReader(Charsets.UTF_8).use { it.readText() }

    @Test fun packagedCatalogIsCompleteAndEveryTemplateRenders() {
        assertTrue(ResultWording.isAvailable)
        val catalog = readResultWording(StringReader(catalogSource()))
        assertEquals(ResultText.entries.toSet(), catalog.keys)
        for (key in ResultText.entries) {
            val arguments = key.variables.associateWith { "example" }.toList().toTypedArray()
            val sentence = ResultWording.text(key, *arguments)
            assertFalse(key.id, sentence.isBlank())
            assertNotEquals(key.id, "Explanation unavailable.", sentence)
            assertFalse(key.id, sentence.contains('{') || sentence.contains('}'))
        }
    }

    @Test fun duplicateKeysMissingKeysUnknownKeysAndVersionsAreRejected() {
        val source = catalogSource()
        for (bad in listOf(source + "\ncatalog.version=1\n",
            source.lineSequence().filterNot { it.startsWith("label.monocot=") }.joinToString("\n"),
            source + "\nunknown.message=Unexpected text\n", source.replace("catalog.version=1", "catalog.version=2"))) {
            assertThrows(IllegalArgumentException::class.java) { readResultWording(StringReader(bad)) }
        }
    }

    @Test fun wrongMissingAndMalformedTemplateVariablesAreRejected() {
        val source = catalogSource()
        for (bad in listOf(source.replace("{limit}", "{percentage}"), source.replace("{limit}", ""),
            source.replace("{limit}", "{limit"), source.replace("{limit}", "{1}"))) {
            assertThrows(IllegalArgumentException::class.java) { readResultWording(StringReader(bad)) }
        }
    }

    @Test fun missingUnexpectedBlankAndDuplicateArgumentsHaveASafeFallback() {
        assertNull(renderResultWording("{group}: {area}", mapOf("group" to "Weeds")))
        assertNull(renderResultWording("{group}", mapOf("group" to "Weeds", "extra" to "value")))
        assertNull(renderResultWording("{group}", mapOf("group" to " ")))
        assertEquals("Explanation unavailable.", ResultWording.text(ResultText.ShareBelow, "group" to "Weeds"))
        assertEquals("Explanation unavailable.", ResultWording.text(ResultText.UnknownGroupReference,
            "group" to "First", "group" to "Second"))
    }

    @Test fun insertedValuesAreLiteralAndNeverTreatedAsAnotherTemplate() {
        val value = "Other {camera} \\ \$5"
        assertEquals("$value: suitability for this vineyard has not been verified.",
            ResultWording.text(ResultText.UnknownGroupReference, "group" to value))
    }

    @Test fun denominatorsAndSafetyLimitsRemainExplicit() {
        val volume = ResultWording.text(ResultText.VolumeAssumed)
        listOf("assumed weed height", "not a height measured", "not water or chemical", "not used to choose").forEach {
            assertTrue(it, volume.contains(it))
        }
    }

    @Test fun catalogDoesNotIntroduceUnvalidatedClassificationsOrDirections() {
        val text = readResultWording(StringReader(catalogSource())).values.joinToString(" ").lowercase()
        for (unsupported in listOf("high pressure", "moderate pressure", "low pressure", "medium-sized weeds",
            "tall weeds", "patchy weeds", "must spray", "treat now", "increase the rate")) {
            assertFalse(unsupported, unsupported in text)
        }
    }
}
