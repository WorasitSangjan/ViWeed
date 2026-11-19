package com.paperweed.weedscanner

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixed screen text in strings.xml (2026-11-18). */
class ScreenTextResourcesTest {
    private val strings = listOf(File("src/main/res/values/strings.xml"), File("app/src/main/res/values/strings.xml"))
        .first { it.isFile }.readText()

    /**
     * Android drops spaces at the start or end of an unquoted string, so a sentence built from two pieces lost its
     * space ("counted,not"). Such strings must be wrapped in quotes: "Amounts are …: about ".
     */
    @Test fun edgeSpacesAreQuoted() {
        val unquoted = Regex("""<string name="([^"]+)">([^<]*)</string>""").findAll(strings)
            .filter { m -> val v = m.groupValues[2]; !v.startsWith("\"") && v.isNotEmpty() && (v.first().isWhitespace() || v.last().isWhitespace()) }
            .map { it.groupValues[1] }.toList()
        assertTrue("Wrap in quotes to keep the space: $unquoted", unquoted.isEmpty())
    }
}
