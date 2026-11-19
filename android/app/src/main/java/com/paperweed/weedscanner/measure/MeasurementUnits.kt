package com.paperweed.weedscanner.measure

import com.paperweed.weedscanner.*
import java.math.BigDecimal
import java.util.Locale

private const val MetersPerFoot = 0.3048
private const val LitersPerUsGallon = 3.785411784

enum class MeasurementUnits(val label: String, val lengthSymbol: String) {
    US("US", "ft"), Metric("Metric", "m");

    fun lengthInput(meters: String): String {
        if (this == Metric || meters.isBlank()) return meters
        val value = meters.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return meters
        return String.format(Locale.US, "%.4f", value / MetersPerFoot).trimEnd('0').trimEnd('.')
    }

    fun lengthToMeters(input: String): String {
        if (this == Metric || input.isBlank()) return input
        val value = input.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return input
        return input.trim().toBigDecimalOrNull()?.multiply(BigDecimal("0.3048"))
            ?.stripTrailingZeros()?.toPlainString() ?: input
    }

    fun length(meters: Double?): String {
        if (meters == null || !meters.isFinite()) return "Not set"
        val value = if (this == US) meters / MetersPerFoot else meters
        return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.') + " $lengthSymbol"
    }

    fun area(squareMeters: Double?, decimalPlaces: Int = 2): String {
        require(decimalPlaces in 2..6)
        if (decimalPlaces > 2) {
            if (squareMeters == null || !squareMeters.isFinite()) return "Unavailable"
            val value = if (this == US) squareMeters / (MetersPerFoot * MetersPerFoot) else squareMeters
            val symbol = if (this == US) "ft\u00b2" else "m\u00b2"
            if (value <= 0) return "0 $symbol"
            val smallest = Math.pow(10.0, -decimalPlaces.toDouble())
            if (value < smallest / 2) return "<${String.format(Locale.US, "%.$decimalPlaces" + "f", smallest)} $symbol"
            return String.format(Locale.US, "%.$decimalPlaces" + "f %s", value, symbol)
        }
        if (this == Metric) return formatAreaM2(squareMeters)
        if (squareMeters == null || !squareMeters.isFinite()) return "Unavailable"
        val value = squareMeters / (MetersPerFoot * MetersPerFoot)
        return when {
            value <= 0 -> "0 ft\u00b2"
            value < 0.005 -> "<0.01 ft\u00b2"
            else -> String.format(Locale.US, "%.2f ft\u00b2", value)
        }
    }

    fun volume(cubicCentimeters: Long?): String {
        if (this == Metric) return formatVolumeCm3(cubicCentimeters)
        if (cubicCentimeters == null) return "Pending"
        val value = cubicCentimeters / (1_000_000.0 * MetersPerFoot * MetersPerFoot * MetersPerFoot)
        return when {
            value <= 0 -> "0 ft\u00b3"
            value < 0.0005 -> "<0.001 ft\u00b3"
            else -> String.format(Locale.US, "%.3f ft\u00b3", value)
        }
    }

    fun liquid(liters: Double?): String {
        if (this == Metric) return formatLiters(liters)
        if (liters == null || !liters.isFinite()) return "Unavailable"
        return String.format(Locale.US, "%.2f US gal", liters / LitersPerUsGallon)
    }
}

fun RowMetadata.setupLine(units: MeasurementUnits): String =
    "Height: ${units.length(cameraHeightMeters.toDoubleOrNull())} \u00b7 " +
        "Tilt: ${tiltDegrees.ifBlank { "Not set" }}${if (tiltDegrees.isBlank()) "" else "\u00b0"}" +
        when {
            usesPaperReference() -> " (paper reference)"
            sensorTiltInfo() != null -> " (phone sensor)"
            else -> ""
        }

fun RowMetadata.historyGpsLine(units: MeasurementUnits): String {
    val accuracy = gpsAccuracyMeters?.let { "Accuracy: \u00b1${units.length(it.toDouble())}" }
        ?: "Accuracy: not available"
    return "GPS: ${gpsLocation.toHistoryGpsLabel()} ($accuracy)"
}
