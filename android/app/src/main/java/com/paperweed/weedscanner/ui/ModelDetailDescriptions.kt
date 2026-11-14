package com.paperweed.weedscanner.ui

import java.util.Locale

internal fun describeModelInput(shapeText: String): String {
    val shape = parseStoredShape(shapeText)
    if (shape == null || shape.size != 4 || shape[0] != 1) return unavailableShape(shapeText)
    val (height, width) = when {
        shape[1] == 3 -> shape[2] to shape[3]
        shape[3] == 3 -> shape[1] to shape[2]
        else -> return unavailableShape(shapeText)
    }
    return "$width x $height pixels; one RGB color frame resized for the model."
}

internal fun describeModelOutput(shapeText: String): String = when (parseStoredShape(shapeText)) {
    listOf(1, 18900, 6) -> "18,900 possible boxes per frame, before filtering; not a weed count."
    listOf(1, 300, 6) -> "Up to 300 possible boxes per frame, before filtering; not a weed count."
    else -> unavailableShape(shapeText)
}

internal fun describeCountingMethod(method: String): String = when (method) {
    "feature_motion_tracks_v19" -> "Follows weeds between frames to reduce repeat counting (v19)."
    else -> method.ifBlank { "Not recorded for this analysis." }
}

internal fun describeAreaMethod(method: String): String = when {
    method.startsWith("Estimated green ground-projected area v3:") ->
        "Uses green pixels and camera geometry; takes a median from up to five higher-confidence views away from image edges." +
            (if (method.contains("tilt per frame from the phone sensor")) " Uses the phone's tilt at each frame." else "") +
            (if (method.contains("camera height from paper reference")) " Camera height measured from paper in the video." else "") +
            (if (method.contains("weed outline from the segmentation model")) " Weed pixels from the outline model, not the colour rule." else "") +
            (if (method.contains("weed outline from the segmentation model")) "" else " May include non-weed greenery.")
    method.startsWith("Estimated green ground-projected area v2:") ->
        "Uses green pixels, camera height, tilt and field of view; may include non-weed greenery."
    else -> method.ifBlank { "Not recorded for this analysis." }
}

internal fun describeVolumeMethod(method: String): String = when (method) {
    "Estimated area times assumed weed height (not measured)" ->
        "Estimated area multiplied by an assumed weed height; not measured volume."
    "Weed area times weed height measured from ATV motion (experimental; not yet checked against ruler heights)" ->
        "Experimental: area times weed height measured from the ATV's movement; not yet checked against ruler heights."
    "Weed area times weed height measured from ATV motion, with similar-weed heights for unmeasured weeds (experimental; not yet checked against ruler heights)" ->
        "Experimental: area times weed height measured from the ATV's movement; weeds without a measured height use " +
            "the typical height of the most similar-sized measured weeds of the same type in this video. Not yet " +
            "checked against ruler heights."
    else -> method.ifBlank { "Not recorded for this analysis." }
}

internal fun describeAverageDetections(value: Float): String =
    if (value.isFinite() && value >= 0f) String.format(Locale.US, "%.1f per checked frame; not unique weeds.", value)
    else "Not recorded for this analysis."

// History stores tensor dimensions as a bracketed list of positive integers.
private fun parseStoredShape(text: String): List<Int>? {
    if (!Regex("\\[\\s*\\d+(?:\\s*,\\s*\\d+)*\\s*]").matches(text.trim())) return null
    return text.trim().removeSurrounding("[", "]").split(',').map {
        val dimension = it.trim().toIntOrNull() ?: return null
        if (dimension <= 0) return null
        dimension
    }
}

private fun unavailableShape(text: String): String = if (text.isBlank()) "Not recorded for this analysis."
    else "Technical dimensions: $text (format not recognized)."
