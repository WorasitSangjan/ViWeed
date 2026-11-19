package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeasurementUnitsTest {
    @Test
    fun feetAreConvertedToCanonicalMeters() {
        assertEquals(0.9144, MeasurementUnits.US.lengthToMeters("3").toDouble(), 1e-12)
        assertEquals(30.48, MeasurementUnits.US.lengthToMeters("100").toDouble(), 1e-12)
        assertEquals("1.20", MeasurementUnits.Metric.lengthToMeters("1.20"))
    }

    @Test
    fun displayConversionDoesNotModifySavedMetadata() {
        val original = RowMetadata(cameraHeightMeters = "1.2", rowLengthMeters = "30", tiltDegrees = "58",
            gpsLocation = "44.0, -120.0", gpsAccuracyMeters = 20f)
        assertEquals("Height: 3.94 ft \u00b7 Tilt: 58\u00b0", original.setupLine(MeasurementUnits.US))
        assertEquals("Height: 1.2 m \u00b7 Tilt: 58\u00b0", original.setupLine(MeasurementUnits.Metric))
        assertTrue(original.historyGpsLine(MeasurementUnits.US).contains("65.62 ft"))
        assertEquals("1.2", original.cameraHeightMeters)
        assertEquals("30", original.rowLengthMeters)
        assertEquals(20f, original.gpsAccuracyMeters)
    }

    @Test
    fun areaAndVolumeUseUsSquareAndCubicFeet() {
        assertEquals("10.76 ft\u00b2", MeasurementUnits.US.area(1.0))
        assertEquals("1.000 ft\u00b3", MeasurementUnits.US.volume(28_317L))
        assertEquals("0 ft\u00b2", MeasurementUnits.US.area(0.0))
        assertEquals("0 ft\u00b3", MeasurementUnits.US.volume(0L))
        assertEquals("Unavailable", MeasurementUnits.US.area(null))
        assertEquals("Pending", MeasurementUnits.US.volume(null))
        assertEquals("<0.01 ft\u00b2", MeasurementUnits.US.area(0.0001))
        assertEquals("<0.001 ft\u00b3", MeasurementUnits.US.volume(1L))
    }

    @Test
    fun liquidVolumeUsesUsNotImperialGallons() {
        assertEquals("1.00 US gal", MeasurementUnits.US.liquid(3.785411784))
        assertEquals("3.79 L", MeasurementUnits.Metric.liquid(3.785411784))
        assertEquals("Unavailable", MeasurementUnits.US.liquid(Double.NaN))
    }

    @Test
    fun invalidOrIncompleteInputIsNotReplacedWithZero() {
        for (value in listOf("", ".", "bad", "NaN", "Infinity")) {
            assertEquals(value, MeasurementUnits.US.lengthToMeters(value))
        }
        assertEquals("Not set", MeasurementUnits.US.length(Double.NaN))
        assertEquals("Unavailable", MeasurementUnits.US.area(Double.POSITIVE_INFINITY))
    }

    @Test
    fun metricOutputsKeepExistingFormatting() {
        assertEquals(formatAreaM2(1.0), MeasurementUnits.Metric.area(1.0))
        assertEquals(formatVolumeCm3(1500L), MeasurementUnits.Metric.volume(1500L))
        assertEquals("3.937", MeasurementUnits.US.lengthInput("1.2"))
    }

    @Test fun extraAreaDecimalsDistinguishSubtotalsAndKeepSmallPositiveValuesVisible() {
        assertEquals("0.633 m\u00b2", MeasurementUnits.Metric.area(0.6328374157164093, 3))
        assertEquals("0.632 m\u00b2", MeasurementUnits.Metric.area(0.6320612721113771, 3))
        assertEquals("10.764 ft\u00b2", MeasurementUnits.US.area(1.0, 3))
        assertEquals("<0.001 m\u00b2", MeasurementUnits.Metric.area(0.00001, 3))
        assertEquals("0 m\u00b2", MeasurementUnits.Metric.area(0.0, 3))
        assertEquals("Unavailable", MeasurementUnits.Metric.area(Double.NaN, 3))
    }

    @Test fun weedVolumeUsesCubicUnitsAndLiquidVolumeStaysSeparate() {
        assertEquals("0.600 m\u00b3", MeasurementUnits.Metric.volume(600_000))
        assertEquals("1.500 m\u00b3", MeasurementUnits.Metric.volume(1_500_000))
        assertEquals("0.001 m\u00b3", MeasurementUnits.Metric.volume(1000))
        assertEquals("<0.001 m\u00b3", MeasurementUnits.Metric.volume(1))
        assertEquals("0 m\u00b3", MeasurementUnits.Metric.volume(0))
        assertEquals("Pending", MeasurementUnits.Metric.volume(null))
        assertEquals("600.00 L", MeasurementUnits.Metric.liquid(600.0))
    }
}
