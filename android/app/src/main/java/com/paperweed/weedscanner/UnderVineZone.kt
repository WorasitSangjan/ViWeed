package com.paperweed.weedscanner

import android.content.Context
import java.util.Locale

/**
 * The under-vine strip in the upright (portrait) picture, set once in mounting setup with two lines (2026-11-13):
 * [top] = the vine / drip line, [bottom] = the edge of the strip where the driving lane starts, both as a share of
 * the picture height (0 = top edge, 1 = bottom edge). The row runs left to right in the picture, so a weed keeps
 * about the same height while it passes, and only weeds rooted between the lines are counted.
 * Anything above the top line (beyond the row) or below the bottom line (the driving lane) is ignored.
 */
data class UnderVineZone(
    val top: Float,
    val bottom: Float,
    /** Profile of the frame the lines were drawn on (ZoneFollower.encode); empty = lines cannot follow the zone. */
    val referenceProfile: String = "",
) {
    val isValid: Boolean
        get() = top.isFinite() && bottom.isFinite() && top >= 0f && bottom <= 1f && bottom - top >= MinHeightShare

    /** A weed counts when its root point (bottom-centre of its box) lies between the lines. */
    fun containsRoot(rootY: Float, frameHeight: Int): Boolean =
        frameHeight > 0 && rootY >= top * frameHeight && rootY <= bottom * frameHeight

    fun encode(): String = if (referenceProfile.isEmpty()) String.format(Locale.US, "v1;%.4f;%.4f", top, bottom)
        else String.format(Locale.US, "v2;%.4f;%.4f;%s", top, bottom, referenceProfile)

    val percentText: String
        get() = "${(top * 100).toInt()}% to ${(bottom * 100).toInt()}% of the picture height"

    companion object {
        const val MinHeightShare = 0.1f
        /** Starting lines before the operator moves them (typical rear-ATV portrait view). */
        val Default = UnderVineZone(0.10f, 0.65f)

        fun parse(text: String): UnderVineZone? {
            val parts = text.split(";")
            val ok = (parts.size == 3 && parts[0] == "v1") || (parts.size == 4 && parts[0] == "v2")
            if (!ok) return null
            val zone = UnderVineZone(parts[1].toFloatOrNull() ?: return null, parts[2].toFloatOrNull() ?: return null,
                parts.getOrNull(3).orEmpty())
            return zone.takeIf { it.isValid }
        }
    }
}

/** The zone saved in this video's details; null = whole picture (videos from before 2026-11-13, or no lines set). */
val RowMetadata.underVineZoneOrNull: UnderVineZone?
    get() = UnderVineZone.parse(underVineZone)

/** The lines set in mounting setup; kept until the operator changes them (they belong to the mount, not a drive). */
class UnderVineZoneStore(context: Context) {
    private val preferences = context.getSharedPreferences("viweed_under_vine_zone", Context.MODE_PRIVATE)

    fun load(): UnderVineZone? = UnderVineZone.parse(preferences.getString(Key, null).orEmpty())

    fun save(zone: UnderVineZone?): Boolean =
        preferences.edit().putString(Key, zone?.takeIf { it.isValid }?.encode().orEmpty()).commit()

    private companion object {
        const val Key = "zone"
    }
}
