package com.paperweed.weedscanner.capture

import org.json.JSONArray

// Escape pasted control characters so a label cannot split the flat history records.
internal fun String.toStoredLocationLabel(): String = JSONArray().put(this).toString()

internal fun String.fromStoredLocationLabel(): String =
    runCatching { JSONArray(this).opt(0) as? String }.getOrNull().orEmpty()
