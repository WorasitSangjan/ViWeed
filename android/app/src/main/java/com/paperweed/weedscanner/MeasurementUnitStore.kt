package com.paperweed.weedscanner

import android.content.Context

class MeasurementUnitStore(context: Context) {
    private val preferences = context.getSharedPreferences("viweed_measurement_units", Context.MODE_PRIVATE)

    fun load(): MeasurementUnits = MeasurementUnits.entries
        .firstOrNull { it.name == preferences.getString("units", null) } ?: MeasurementUnits.US

    fun save(units: MeasurementUnits) {
        preferences.edit().putString("units", units.name).apply()
    }
}
