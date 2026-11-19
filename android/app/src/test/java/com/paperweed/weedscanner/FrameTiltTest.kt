package com.paperweed.weedscanner

import com.paperweed.weedscanner.measure.*
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FrameTiltTest {
    // The app no longer records tilt (videos come from the phone's camera app), but it still reads
    // the readings saved with older videos. These helpers write that saved format for the tests.
    private fun writeTiltSamples(videoPath: String, samples: List<Pair<Long, Double>>) {
        tiltSamplesFile(videoPath).bufferedWriter().use { out ->
            out.write("# downward rear-camera tilt in degrees; sensor=gravity\n")
            out.write("video_time_ms,tilt_deg\n")
            samples.forEach { (time, tilt) -> out.write("$time,$tilt\n") }
        }
    }

    private fun Double.oneDecimal(): String = String.format(Locale.US, "%.1f", this)

    private fun RowMetadata.withSensorTilt(summary: TiltSummary?): RowMetadata {
        if (summary == null) return copy(tiltSource = "")
        val measured = summary.medianDegrees.oneDecimal()
        val source = listOf(
            "sensor", measured, summary.lowDegrees.oneDecimal(), summary.highDegrees.oneDecimal(),
            summary.sampleCount.toString(), summary.sensorLabel, tiltDegrees.trim(),
        ).joinToString("|")
        return copy(tiltDegrees = measured, tiltSource = source)
    }

    /** Writes a readings file next to a fake video: 50 readings per second for [seconds]. */
    private fun videoWithReadings(seconds: Int, tiltAt: (Long) -> Double): String {
        val video = File.createTempFile("tilt", ".mp4").apply { deleteOnExit() }
        val samples = (0 until seconds * 50).map { i -> (i * 20L) to tiltAt(i * 20L) }
        writeTiltSamples(video.absolutePath, samples)
        tiltSamplesFile(video.absolutePath).deleteOnExit()
        return video.absolutePath
    }

    private fun sensorMetadata(path: String): RowMetadata {
        val timeline = TiltTimeline.load(path)!!
        val readings = (0 until 500).map { timeline.tiltAt(it * 20L) ?: 0.0 }
        return RowMetadata(cameraHeightMeters = "0.8", tiltDegrees = "70.0")
            .withSensorTilt(summarizeTiltSamples(readings, "gravity"))
    }

    @Test
    fun sensorTiltFollowsTheReadingAtEachFrame() {
        // 70 deg for the first 5 s, 74 deg after.
        val path = videoWithReadings(10) { if (it < 5000) 70.0 else 74.0 }
        val metadata = RowMetadata(cameraHeightMeters = "0.8", tiltDegrees = "70.0")
            .withSensorTilt(TiltSummary(70.0, 70.0, 74.0, 500, "gravity"))
        val provider = frameTiltProvider(metadata, TiltTimeline.load(path))!!
        assertEquals(70.0, provider(1000L), 1e-9)
        assertEquals(74.0, provider(8000L), 1e-9)
    }

    @Test
    fun typedTiltStaysTheBaseline() {
        // Sensor median 60, typed 65: frames follow the sensor's changes around 65.
        val path = videoWithReadings(10) { if (it < 6000) 60.0 else 62.0 }
        val metadata = RowMetadata(cameraHeightMeters = "0.8", tiltDegrees = "65")
        val provider = frameTiltProvider(metadata, TiltTimeline.load(path))!!
        assertEquals(65.0, provider(1000L), 1e-9)
        assertEquals(67.0, provider(8000L), 1e-9)
    }

    @Test
    fun paperReferenceWithSensorAnchorsAtThePaperFrame() {
        val path = videoWithReadings(10) { if (it < 2000) 68.0 else 72.0 }
        val base = sensorMetadata(path)
        val result = GroundReferenceResult(0.79, 68.0, tiltFromSensor = true, paperTiltDegrees = 67.5, shapeMismatchPercent = 1.0)
        val metadata = base.withPaperReference(result, LetterPaper, 1000L, List(4) { ImagePoint(it * 10.0, it * 5.0) }, 1080, 1920)
        val provider = frameTiltProvider(metadata, TiltTimeline.load(path))!!
        assertEquals(68.0, provider(1000L), 1e-9)
        assertEquals(72.0, provider(6000L), 1e-9)
    }

    @Test
    fun implausibleJumpsAndGapsUseTheSetupTilt() {
        val path = videoWithReadings(4) { if (it in 1000L..1999L) 20.0 else 70.0 }
        val metadata = RowMetadata(tiltDegrees = "70")
        val provider = frameTiltProvider(metadata, TiltTimeline.load(path))!!
        assertEquals(70.0, provider(1500L), 1e-9) // 50 deg away: ignored
        assertEquals(70.0, provider(60_000L), 1e-9) // after the readings end
    }

    @Test
    fun noReadingsOrNoSetupTiltMeansNoPerFrameTilt() {
        assertNull(frameTiltProvider(RowMetadata(tiltDegrees = "70"), null))
        val path = videoWithReadings(4) { 70.0 }
        assertNull(frameTiltProvider(RowMetadata(tiltDegrees = ""), TiltTimeline.load(path)))
        assertNotNull(frameTiltProvider(RowMetadata(tiltDegrees = "70"), TiltTimeline.load(path)))
    }

    @Test
    fun paperOnlyTiltIsNotMovedBySensor() {
        val path = videoWithReadings(4) { 70.0 }
        val result = GroundReferenceResult(0.79, 66.0, tiltFromSensor = false, paperTiltDegrees = 66.0, shapeMismatchPercent = 1.0)
        val metadata = RowMetadata(cameraHeightMeters = "0.8", tiltDegrees = "70")
            .withPaperReference(result, LetterPaper, 1000L, List(4) { ImagePoint(it * 10.0, it * 5.0) }, 1080, 1920)
        assertNull(frameTiltProvider(metadata, TiltTimeline.load(path)))
    }
}
