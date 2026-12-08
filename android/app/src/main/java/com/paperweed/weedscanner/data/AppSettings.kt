package com.paperweed.weedscanner.data

import android.content.Context
import com.paperweed.weedscanner.RowMetadata
import com.paperweed.weedscanner.measure.*
import com.paperweed.weedscanner.measure.MeasurementUnits
import com.paperweed.weedscanner.measure.UnderVineZone
import com.paperweed.weedscanner.reference.*
import org.json.JSONObject

/**
 * The app's small settings, in one preferences file (viweed_settings). Saved videos and drives are in the
 * database (ViWeedStorage); reference data is in ReferenceData.
 *
 *  measurement_units  US or Metric (default US)
 *  under_vine_zone    the mount's under-vine lines (UnderVineZone.encode()); new videos start with them
 *
 * Until 2026-11-16 these were two files (viweed_measurement_units, viweed_under_vine_zone); their values are
 * copied in once and the old files are left as they are.
 */
class AppSettings(context: Context) {
    private val preferences = context.getSharedPreferences(FileName, Context.MODE_PRIVATE)

    init {
        if (!preferences.contains(VersionKey)) copyOldSettings(context)
    }

    var measurementUnits: MeasurementUnits
        get() = MeasurementUnits.entries.firstOrNull { it.name == preferences.getString(UnitsKey, null) } ?: MeasurementUnits.US
        set(value) { preferences.edit().putString(UnitsKey, value.name).apply() }

    val underVineZone: UnderVineZone?
        get() = UnderVineZone.parse(preferences.getString(ZoneKey, null).orEmpty())

    /** Saves valid lines, or clears them for null/invalid lines (whole picture). */
    fun saveUnderVineZone(zone: UnderVineZone?): Boolean =
        preferences.edit().putString(ZoneKey, zone?.takeIf { it.isValid }?.encode().orEmpty()).commit()

    /** Loads the last saved Setup fields (never stale GPS); defaults cleanly on first run or bad JSON. */
    fun loadSetupMetadata(): RowMetadata {
        val zone = underVineZone?.encode().orEmpty()
        val raw = preferences.getString(SetupKey, null).orEmpty()
        if (raw.isBlank()) return RowMetadata(underVineZone = zone)
        return runCatching {
            val json = JSONObject(raw)
            val defaults = RowMetadata()
            RowMetadata(
                block = json.optString("block", defaults.block),
                row = json.optString("row", defaults.row),
                cameraHeightMeters = json.optString("cameraHeightMeters", defaults.cameraHeightMeters),
                tiltDegrees = json.optString("tiltDegrees", defaults.tiltDegrees),
                tiltSource = json.optString("tiltSource", defaults.tiltSource),
                referenceCalibration = json.optString("referenceCalibration", defaults.referenceCalibration),
                rowLengthMeters = json.optString("rowLengthMeters", defaults.rowLengthMeters),
                phoneModel = json.optString("phoneModel", defaults.phoneModel),
                cameraPosition = json.optString("cameraPosition", defaults.cameraPosition),
                zoomProfile = json.optString("zoomProfile", defaults.zoomProfile),
                lensProfile = json.optString("lensProfile", defaults.lensProfile),
                recordingMode = json.optString("recordingMode", defaults.recordingMode),
                horizontalFovDegrees = json.optString("horizontalFovDegrees", defaults.horizontalFovDegrees),
                verticalFovDegrees = json.optString("verticalFovDegrees", defaults.verticalFovDegrees),
                fovSource = json.optString("fovSource", defaults.fovSource),
                locationLabel = json.optString("locationLabel", defaults.locationLabel),
                underVineZone = zone,
            )
        }.getOrElse { RowMetadata(underVineZone = zone) }
    }

    /** Persists Setup fields between app starts; GPS fields are intentionally not saved here. */
    fun saveSetupMetadata(metadata: RowMetadata) {
        val json = JSONObject().apply {
            put("block", metadata.block)
            put("row", metadata.row)
            put("cameraHeightMeters", metadata.cameraHeightMeters)
            put("tiltDegrees", metadata.tiltDegrees)
            put("tiltSource", metadata.tiltSource)
            put("referenceCalibration", metadata.referenceCalibration)
            put("rowLengthMeters", metadata.rowLengthMeters)
            put("phoneModel", metadata.phoneModel)
            put("cameraPosition", metadata.cameraPosition)
            put("zoomProfile", metadata.zoomProfile)
            put("lensProfile", metadata.lensProfile)
            put("recordingMode", metadata.recordingMode)
            put("horizontalFovDegrees", metadata.horizontalFovDegrees)
            put("verticalFovDegrees", metadata.verticalFovDegrees)
            put("fovSource", metadata.fovSource)
            put("locationLabel", metadata.locationLabel)
        }
        preferences.edit().putString(SetupKey, json.toString()).apply()
    }

    private fun copyOldSettings(context: Context) {
        val units = context.getSharedPreferences("viweed_measurement_units", Context.MODE_PRIVATE).getString("units", null)
        val zone = context.getSharedPreferences("viweed_under_vine_zone", Context.MODE_PRIVATE).getString("zone", null)
        preferences.edit().apply {
            units?.let { putString(UnitsKey, it) }
            zone?.let { putString(ZoneKey, it) }
            putInt(VersionKey, 1)
        }.commit()
    }

    companion object {
        const val FileName = "viweed_settings"
        private const val VersionKey = "settings_version"
        private const val UnitsKey = "measurement_units"
        private const val ZoneKey = "under_vine_zone"
        private const val SetupKey = "setup_metadata"
    }
}
