package com.paperweed.weedscanner.ui

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.text.BreakIterator
import java.util.Locale

internal data class GuidanceCopy(val bullets: List<String>, val original: String, val isSummary: Boolean)

internal fun loadGuidanceSummaries(context: Context): Map<String, List<String>> = runCatching {
    val data = context.assets.open("guidance_summaries.json").bufferedReader().use { JSONObject(it.readText()) }
    val entries = data.getJSONArray("entries")
    (0 until entries.length()).associate { index ->
        val entry = entries.getJSONObject(index)
        val bullets = entry.getJSONArray("bullets")
        entry.getString("sourceText").trim() to (0 until bullets.length()).map { bullets.getString(it) }
            .also { require(it.isNotEmpty() && it.all(String::isNotBlank)) }
    }
}.getOrElse {
    Log.w("GuidanceCopy", "Summary copy unavailable; displaying saved text", it)
    emptyMap()
}

internal fun guidanceCopy(text: String, summaries: Map<String, List<String>>): GuidanceCopy {
    val original = text.trim()
    summaries[original]?.let { return GuidanceCopy(it, original, true) }
    if (original.isEmpty()) return GuidanceCopy(emptyList(), original, false)
    // Use sentence boundaries, not periods: decimal ranges and abbreviations must survive.
    val iterator = BreakIterator.getSentenceInstance(Locale.US).apply { setText(original) }
    val bullets = mutableListOf<String>()
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        original.substring(start, end).trim().takeIf(String::isNotEmpty)?.let(bullets::add)
        start = end
        end = iterator.next()
    }
    return GuidanceCopy(bullets, original, false)
}

